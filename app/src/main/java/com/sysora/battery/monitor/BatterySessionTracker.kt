package com.sysora.battery.monitor

import com.sysora.battery.data.local.BatterySessionDao
import com.sysora.battery.data.local.ChargeSessionEntity
import com.sysora.battery.data.local.DailyBatterySummaryEntity
import com.sysora.battery.data.local.DischargeSessionEntity
import com.sysora.battery.data.model.BatteryChargeStatus
import com.sysora.battery.data.model.BatteryTelemetry
import com.sysora.battery.data.model.PluggedSource
import com.sysora.battery.data.repository.SettingsRepository
import com.sysora.battery.data.source.TelemetryNormalizer
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max

/**
 * Coordinates ChargeSessionEntity, DischargeSessionEntity, and DailyBatterySummaryEntity
 * updates from event-driven receivers and WorkManager snapshots.
 */
class BatterySessionTracker(
    private val sessionDao: BatterySessionDao,
    private val stateStore: SessionStateStore,
    private val alertManager: BatteryAlertManager? = null,
    private val settingsRepository: SettingsRepository? = null
) {
    private val mutex = Mutex()

    suspend fun processSnapshot(
        telemetry: BatteryTelemetry,
        isScreenOn: Boolean
    ) = mutex.withLock {
        val now = telemetry.timestampMillis
        val isPlugged = telemetry.pluggedSource != PluggedSource.BATTERY ||
            telemetry.status == BatteryChargeStatus.CHARGING ||
            telemetry.status == BatteryChargeStatus.FULL

        val prevState = stateStore.read()

        if (isPlugged) {
            finalizeActiveDischargeIfAny(now, telemetry, prevState)
            upsertActiveCharge(now, telemetry)
        } else {
            finalizeActiveChargeIfAny(now, telemetry)
            upsertActiveDischarge(now, telemetry, prevState)
        }

        stateStore.write(
            SessionSampleState(
                lastSampleTimeMillis = now,
                lastSampleLevelPercent = telemetry.levelPercent,
                lastSampleWasScreenOn = isScreenOn,
                lastSampleWasPlugged = isPlugged
            )
        )

        updateDailySummaryForDate(now)
        pruneOldHistory(now)

        val prefs = settingsRepository?.preferences?.value
        if (alertManager != null && prefs != null) {
            alertManager.evaluateAndNotify(telemetry, prefs)
        }
    }

    private suspend fun upsertActiveCharge(now: Long, telemetry: BatteryTelemetry) {
        val active = sessionDao.getActiveChargeSession()
        val watts = telemetry.powerWatts?.takeIf { it > 0.0 }

        if (active == null) {
            val initialWatts = watts
            val speed = TelemetryNormalizer.classifyChargerSpeed(
                status = telemetry.status,
                pluggedSource = telemetry.pluggedSource,
                powerWatts = initialWatts
            )
            sessionDao.insertChargeSession(
                ChargeSessionEntity(
                    startTimeMillis = now,
                    endTimeMillis = now,
                    startLevelPercent = telemetry.levelPercent,
                    endLevelPercent = telemetry.levelPercent,
                    startChargeCounterMah = telemetry.chargeCounterMah,
                    endChargeCounterMah = telemetry.chargeCounterMah,
                    mahAddedEstimated = 0.0,
                    peakTemperatureCelsius = telemetry.temperatureCelsius,
                    averageWatts = initialWatts,
                    peakWatts = initialWatts,
                    wattSamplesCount = if (initialWatts != null) 1 else 0,
                    wattsSum = initialWatts ?: 0.0,
                    pluggedSource = telemetry.pluggedSource.name,
                    chargerSpeed = speed.name,
                    isActive = true,
                    isMockData = telemetry.isMockData
                )
            )
        } else {
            val newSamples = if (watts != null) active.wattSamplesCount + 1 else active.wattSamplesCount
            val newSum = if (watts != null) active.wattsSum + watts else active.wattsSum
            val avgWatts = if (newSamples > 0) newSum / newSamples else active.averageWatts
            val peakWatts = SessionRateCalculator.maxNullable(active.peakWatts, watts)
            val peakTemp = SessionRateCalculator.maxNullable(
                active.peakTemperatureCelsius,
                telemetry.temperatureCelsius
            )
            val startCounter = active.startChargeCounterMah ?: telemetry.chargeCounterMah
            val endCounter = telemetry.chargeCounterMah ?: active.endChargeCounterMah
            val mahAdded = SessionRateCalculator.estimateMahAdded(
                startCounterMah = startCounter,
                endCounterMah = endCounter,
                startLevelPercent = active.startLevelPercent,
                endLevelPercent = telemetry.levelPercent
            )
            val resolvedSource = if (telemetry.pluggedSource != PluggedSource.BATTERY) {
                telemetry.pluggedSource
            } else {
                runCatching { PluggedSource.valueOf(active.pluggedSource) }
                    .getOrDefault(PluggedSource.AC)
            }
            val speed = TelemetryNormalizer.classifyChargerSpeed(
                status = BatteryChargeStatus.CHARGING,
                pluggedSource = resolvedSource,
                powerWatts = avgWatts ?: peakWatts
            )

            sessionDao.updateChargeSession(
                active.copy(
                    endTimeMillis = max(now, active.startTimeMillis),
                    endLevelPercent = telemetry.levelPercent,
                    startChargeCounterMah = startCounter,
                    endChargeCounterMah = endCounter,
                    mahAddedEstimated = mahAdded ?: active.mahAddedEstimated,
                    peakTemperatureCelsius = peakTemp,
                    averageWatts = avgWatts,
                    peakWatts = peakWatts,
                    wattSamplesCount = newSamples,
                    wattsSum = newSum,
                    pluggedSource = resolvedSource.name,
                    chargerSpeed = speed.name
                )
            )
        }
    }

    private suspend fun finalizeActiveChargeIfAny(now: Long, telemetry: BatteryTelemetry) {
        val active = sessionDao.getActiveChargeSession() ?: return
        val durationMs = max(0L, now - active.startTimeMillis)
        val levelGained = telemetry.levelPercent - active.startLevelPercent

        if (durationMs < SessionRateCalculator.MIN_SESSION_DURATION_MS && levelGained <= 0) {
            sessionDao.deleteChargeSessionById(active.id)
            return
        }

        val endCounter = telemetry.chargeCounterMah ?: active.endChargeCounterMah
        val mahAdded = SessionRateCalculator.estimateMahAdded(
            startCounterMah = active.startChargeCounterMah,
            endCounterMah = endCounter,
            startLevelPercent = active.startLevelPercent,
            endLevelPercent = telemetry.levelPercent
        ) ?: active.mahAddedEstimated

        sessionDao.updateChargeSession(
            active.copy(
                endTimeMillis = max(now, active.startTimeMillis),
                endLevelPercent = telemetry.levelPercent,
                endChargeCounterMah = endCounter,
                mahAddedEstimated = mahAdded,
                peakTemperatureCelsius = SessionRateCalculator.maxNullable(
                    active.peakTemperatureCelsius,
                    telemetry.temperatureCelsius
                ),
                isActive = false
            )
        )
    }

    private suspend fun upsertActiveDischarge(
        now: Long,
        telemetry: BatteryTelemetry,
        prevState: SessionSampleState?
    ) {
        val active = sessionDao.getActiveDischargeSession()
        if (active == null) {
            sessionDao.insertDischargeSession(
                DischargeSessionEntity(
                    startTimeMillis = now,
                    endTimeMillis = now,
                    startLevelPercent = telemetry.levelPercent,
                    endLevelPercent = telemetry.levelPercent,
                    durationMillis = 0L,
                    screenOnDurationMillis = 0L,
                    screenOffDurationMillis = 0L,
                    screenOnLevelDropPercent = 0.0,
                    screenOffLevelDropPercent = 0.0,
                    screenOnDrainRatePerHour = null,
                    screenOffDrainRatePerHour = null,
                    peakTemperatureCelsius = telemetry.temperatureCelsius,
                    isActive = true,
                    isMockData = telemetry.isMockData
                )
            )
        } else {
            val updated = applyDischargeDelta(active, now, telemetry, prevState)
            sessionDao.updateDischargeSession(updated)
        }
    }

    private suspend fun finalizeActiveDischargeIfAny(
        now: Long,
        telemetry: BatteryTelemetry,
        prevState: SessionSampleState?
    ) {
        val active = sessionDao.getActiveDischargeSession() ?: return
        val updated = applyDischargeDelta(active, now, telemetry, prevState)
        val levelDrop = updated.startLevelPercent - updated.endLevelPercent

        if (updated.durationMillis < SessionRateCalculator.MIN_SESSION_DURATION_MS && levelDrop <= 0) {
            sessionDao.deleteDischargeSessionById(active.id)
            return
        }

        sessionDao.updateDischargeSession(updated.copy(isActive = false))
    }

    private fun applyDischargeDelta(
        session: DischargeSessionEntity,
        now: Long,
        telemetry: BatteryTelemetry,
        prevState: SessionSampleState?
    ): DischargeSessionEntity {
        val lastCheckTime = prevState?.lastSampleTimeMillis?.coerceAtLeast(session.startTimeMillis)
            ?: session.endTimeMillis
            ?: session.startTimeMillis
        val elapsedMs = max(0L, now - lastCheckTime)

        val prevLevel = prevState?.lastSampleLevelPercent?.takeIf { it in 0..100 }
            ?: session.endLevelPercent
        val dropDelta = max(0, prevLevel - telemetry.levelPercent).toDouble()

        val attributeToScreenOn = prevState?.lastSampleWasScreenOn ?: true
        val newScreenOnMs = session.screenOnDurationMillis + if (attributeToScreenOn) elapsedMs else 0L
        val newScreenOffMs = session.screenOffDurationMillis + if (!attributeToScreenOn) elapsedMs else 0L
        val newScreenOnDrop = session.screenOnLevelDropPercent + if (attributeToScreenOn) dropDelta else 0.0
        val newScreenOffDrop = session.screenOffLevelDropPercent + if (!attributeToScreenOn) dropDelta else 0.0

        val totalDuration = max(0L, now - session.startTimeMillis)

        return session.copy(
            endTimeMillis = max(now, session.startTimeMillis),
            endLevelPercent = telemetry.levelPercent,
            durationMillis = totalDuration,
            screenOnDurationMillis = newScreenOnMs,
            screenOffDurationMillis = newScreenOffMs,
            screenOnLevelDropPercent = newScreenOnDrop,
            screenOffLevelDropPercent = newScreenOffDrop,
            screenOnDrainRatePerHour = SessionRateCalculator.calculateDrainRatePerHour(
                newScreenOnDrop,
                newScreenOnMs
            ),
            screenOffDrainRatePerHour = SessionRateCalculator.calculateDrainRatePerHour(
                newScreenOffDrop,
                newScreenOffMs
            ),
            peakTemperatureCelsius = SessionRateCalculator.maxNullable(
                session.peakTemperatureCelsius,
                telemetry.temperatureCelsius
            )
        )
    }

    private suspend fun updateDailySummaryForDate(nowMillis: Long) {
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val dayStartMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()

        val chargeToday = sessionDao.getChargeSessionsSince(dayStartMillis)
            .filter { session ->
                Instant.ofEpochMilli(session.startTimeMillis).atZone(zone).toLocalDate() == today
            }
        val dischargeToday = sessionDao.getDischargeSessionsSince(dayStartMillis)
            .filter { session ->
                Instant.ofEpochMilli(session.startTimeMillis).atZone(zone).toLocalDate() == today
            }

        val totalPctCharged = chargeToday.sumOf { max(0, it.endLevelPercent - it.startLevelPercent) }
        val totalPctDischarged = dischargeToday.sumOf { max(0, it.startLevelPercent - it.endLevelPercent) }
        val totalMahAdded = chargeToday.sumOf { it.mahAddedEstimated ?: 0.0 }

        val peakTemp = (chargeToday.mapNotNull { it.peakTemperatureCelsius } +
            dischargeToday.mapNotNull { it.peakTemperatureCelsius }).maxOrNull()

        val avgWatts = chargeToday.mapNotNull { it.averageWatts }
            .takeIf { it.isNotEmpty() }
            ?.average()

        val (avgScreenOn, _) = SessionRateCalculator.computeWeightedDrainSummary(dischargeToday, screenOn = true)
        val (avgScreenOff, _) = SessionRateCalculator.computeWeightedDrainSummary(dischargeToday, screenOn = false)

        sessionDao.upsertDailySummary(
            DailyBatterySummaryEntity(
                dateEpochDay = today.toEpochDay(),
                chargeSessionsCount = chargeToday.size,
                dischargeSessionsCount = dischargeToday.size,
                totalPercentCharged = totalPctCharged,
                totalPercentDischarged = totalPctDischarged,
                totalMahAddedEstimated = totalMahAdded,
                peakTemperatureCelsius = peakTemp,
                avgScreenOnDrainPerHour = avgScreenOn,
                avgScreenOffDrainPerHour = avgScreenOff,
                avgChargeWatts = avgWatts,
                updatedAtMillis = nowMillis
            )
        )
    }

    private suspend fun pruneOldHistory(nowMillis: Long) {
        val cutoffMillis = nowMillis - RETENTION_MILLIS
        val cutoffEpochDay = LocalDate.now().minusDays(RETENTION_DAYS).toEpochDay()
        sessionDao.deleteChargeSessionsOlderThan(cutoffMillis)
        sessionDao.deleteDischargeSessionsOlderThan(cutoffMillis)
        sessionDao.deleteDailySummariesOlderThan(cutoffEpochDay)
    }

    private companion object {
        const val RETENTION_DAYS = 35L
        const val RETENTION_MILLIS = RETENTION_DAYS * 24L * 60L * 60L * 1000L
    }
}

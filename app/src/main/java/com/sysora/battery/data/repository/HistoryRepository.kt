package com.sysora.battery.data.repository

import com.sysora.battery.data.local.BatterySessionDao
import com.sysora.battery.data.local.ChargeSessionEntity
import com.sysora.battery.data.local.DailyBatterySummaryEntity
import com.sysora.battery.data.local.DischargeSessionEntity
import com.sysora.battery.data.model.ChargerSpeed
import com.sysora.battery.data.model.PluggedSource
import com.sysora.battery.monitor.SessionRateCalculator
import com.sysora.battery.monitor.SessionStateStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

data class HistoryData(
    val chargeSessions: List<ChargeSessionEntity> = emptyList(),
    val dischargeSessions: List<DischargeSessionEntity> = emptyList(),
    val dailySummaries: List<DailyBatterySummaryEntity> = emptyList(),
    val avgScreenOnDrainPerHour: Double? = null,
    val avgScreenOffDrainPerHour: Double? = null,
    val totalScreenOnMillis: Long = 0L,
    val totalScreenOffMillis: Long = 0L,
    val totalMahAdded30d: Double = 0.0
)

interface HistoryRepository {
    fun observeHistory(days: Long = 30L): Flow<HistoryData>
    suspend fun seedSampleHistory()
    suspend fun clearHistory()
}

class DefaultHistoryRepository(
    private val sessionDao: BatterySessionDao,
    private val stateStore: SessionStateStore
) : HistoryRepository {

    override fun observeHistory(days: Long): Flow<HistoryData> {
        val now = System.currentTimeMillis()
        val sinceMillis = now - days * 24L * 60L * 60L * 1000L
        val sinceEpochDay = LocalDate.now().minusDays(days).toEpochDay()

        return combine(
            sessionDao.observeChargeSessionsSince(sinceMillis),
            sessionDao.observeDischargeSessionsSince(sinceMillis),
            sessionDao.observeDailySummariesSince(sinceEpochDay)
        ) { charges, discharges, summaries ->
            val (screenOnRate, screenOnMs) = SessionRateCalculator.computeWeightedDrainSummary(
                discharges,
                screenOn = true
            )
            val (screenOffRate, screenOffMs) = SessionRateCalculator.computeWeightedDrainSummary(
                discharges,
                screenOn = false
            )
            val totalMah = charges.sumOf { it.mahAddedEstimated ?: 0.0 }

            HistoryData(
                chargeSessions = charges,
                dischargeSessions = discharges,
                dailySummaries = summaries,
                avgScreenOnDrainPerHour = screenOnRate,
                avgScreenOffDrainPerHour = screenOffRate,
                totalScreenOnMillis = screenOnMs,
                totalScreenOffMillis = screenOffMs,
                totalMahAdded30d = totalMah
            )
        }
    }

    override suspend fun seedSampleHistory() {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val min = 60_000L

        val sampleCharges = listOf(
            ChargeSessionEntity(
                startTimeMillis = now - 3 * hour,
                endTimeMillis = now - 2 * hour - 12 * min,
                startLevelPercent = 24,
                endLevelPercent = 88,
                startChargeCounterMah = 1130.0,
                endChargeCounterMah = 4140.0,
                mahAddedEstimated = 3010.0,
                peakTemperatureCelsius = 38.4,
                averageWatts = 27.6,
                peakWatts = 33.0,
                wattSamplesCount = 12,
                wattsSum = 331.2,
                pluggedSource = PluggedSource.AC.name,
                chargerSpeed = ChargerSpeed.FAST.name,
                isActive = false,
                isMockData = true
            ),
            ChargeSessionEntity(
                startTimeMillis = now - 26 * hour,
                endTimeMillis = now - 25 * hour - 28 * min,
                startLevelPercent = 15,
                endLevelPercent = 100,
                startChargeCounterMah = 705.0,
                endChargeCounterMah = 4715.0,
                mahAddedEstimated = 4010.0,
                peakTemperatureCelsius = 41.2,
                averageWatts = 52.4,
                peakWatts = 64.8,
                wattSamplesCount = 18,
                wattsSum = 943.2,
                pluggedSource = PluggedSource.AC.name,
                chargerSpeed = ChargerSpeed.SUPER_FAST.name,
                isActive = false,
                isMockData = true
            ),
            ChargeSessionEntity(
                startTimeMillis = now - 49 * hour,
                endTimeMillis = now - 47 * hour - 45 * min,
                startLevelPercent = 52,
                endLevelPercent = 94,
                startChargeCounterMah = 2440.0,
                endChargeCounterMah = 4425.0,
                mahAddedEstimated = 1985.0,
                peakTemperatureCelsius = 35.1,
                averageWatts = 11.8,
                peakWatts = 14.5,
                wattSamplesCount = 10,
                wattsSum = 118.0,
                pluggedSource = PluggedSource.WIRELESS.name,
                chargerSpeed = ChargerSpeed.STANDARD.name,
                isActive = false,
                isMockData = true
            ),
            ChargeSessionEntity(
                startTimeMillis = now - 75 * hour,
                endTimeMillis = now - 74 * hour - 10 * min,
                startLevelPercent = 30,
                endLevelPercent = 82,
                startChargeCounterMah = 1410.0,
                endChargeCounterMah = 3860.0,
                mahAddedEstimated = 2450.0,
                peakTemperatureCelsius = 36.7,
                averageWatts = 24.5,
                peakWatts = 29.0,
                wattSamplesCount = 11,
                wattsSum = 269.5,
                pluggedSource = PluggedSource.AC.name,
                chargerSpeed = ChargerSpeed.FAST.name,
                isActive = false,
                isMockData = true
            ),
            ChargeSessionEntity(
                startTimeMillis = now - 99 * hour,
                endTimeMillis = now - 98 * hour - 25 * min,
                startLevelPercent = 20,
                endLevelPercent = 90,
                startChargeCounterMah = 940.0,
                endChargeCounterMah = 4230.0,
                mahAddedEstimated = 3290.0,
                peakTemperatureCelsius = 37.9,
                averageWatts = 26.2,
                peakWatts = 31.5,
                wattSamplesCount = 14,
                wattsSum = 366.8,
                pluggedSource = PluggedSource.AC.name,
                chargerSpeed = ChargerSpeed.FAST.name,
                isActive = false,
                isMockData = true
            )
        )

        val sampleDischarges = listOf(
            DischargeSessionEntity(
                startTimeMillis = now - 14 * hour,
                endTimeMillis = now - 3 * hour - 5 * min,
                startLevelPercent = 98,
                endLevelPercent = 24,
                durationMillis = 10 * hour + 55 * min,
                screenOnDurationMillis = 5 * hour + 10 * min,
                screenOffDurationMillis = 5 * hour + 45 * min,
                screenOnLevelDropPercent = 66.0,
                screenOffLevelDropPercent = 8.0,
                screenOnDrainRatePerHour = 12.77,
                screenOffDrainRatePerHour = 1.39,
                peakTemperatureCelsius = 36.2,
                isActive = false,
                isMockData = true
            ),
            DischargeSessionEntity(
                startTimeMillis = now - 40 * hour,
                endTimeMillis = now - 26 * hour - 10 * min,
                startLevelPercent = 94,
                endLevelPercent = 15,
                durationMillis = 13 * hour + 50 * min,
                screenOnDurationMillis = 6 * hour + 20 * min,
                screenOffDurationMillis = 7 * hour + 30 * min,
                screenOnLevelDropPercent = 70.0,
                screenOffLevelDropPercent = 9.0,
                screenOnDrainRatePerHour = 11.05,
                screenOffDrainRatePerHour = 1.20,
                peakTemperatureCelsius = 34.8,
                isActive = false,
                isMockData = true
            )
        )

        sampleCharges.forEach { sessionDao.insertChargeSession(it) }
        sampleDischarges.forEach { sessionDao.insertDischargeSession(it) }

        val today = LocalDate.now().toEpochDay()
        val summaries = listOf(
            DailyBatterySummaryEntity(today - 4, 1, 1, 70, 68, 3290.0, 37.9, 11.2, 1.2, 26.2, now),
            DailyBatterySummaryEntity(today - 3, 1, 1, 52, 56, 2450.0, 36.7, 10.8, 1.1, 24.5, now),
            DailyBatterySummaryEntity(today - 2, 1, 1, 42, 48, 1985.0, 35.1, 11.05, 1.2, 11.8, now),
            DailyBatterySummaryEntity(today - 1, 1, 1, 85, 79, 4010.0, 41.2, 12.1, 1.3, 52.4, now),
            DailyBatterySummaryEntity(today, 1, 1, 64, 74, 3010.0, 38.4, 12.77, 1.39, 27.6, now)
        )
        summaries.forEach { sessionDao.upsertDailySummary(it) }
    }

    override suspend fun clearHistory() {
        sessionDao.clearAllChargeSessions()
        sessionDao.clearAllDischargeSessions()
        sessionDao.clearAllDailySummaries()
        stateStore.clear()
    }
}

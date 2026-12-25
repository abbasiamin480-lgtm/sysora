package com.sysora.battery.analytics

import com.sysora.battery.data.local.ChargeSessionEntity
import com.sysora.battery.data.local.DailyBatterySummaryEntity
import com.sysora.battery.data.local.DischargeSessionEntity
import java.time.Instant
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.roundToInt

enum class ConfidenceLevel {
    UNCALIBRATED,
    LOW,
    MEDIUM,
    GOOD,
    HIGH
}

data class DailyTrendPoint(
    val dateEpochDay: Long,
    val peakTempCelsius: Double?,
    val chargeCycles: Double,
    val percentCharged: Int
)

data class LifespanPrediction(
    val currentHealthPercent: Double,
    val estimatedMonthsTo80Percent: Int,
    val optimizedMonthsTo80Percent: Int,
    val bonusMonthsIfOptimized: Int,
    val monthlyWearPercent: Double,
    val isAlreadyBelow80: Boolean
)

data class BatteryHealthAnalysis(
    val designCapacityMah: Int,
    val isDualCellApplied: Boolean,
    val estimatedCapacityMah: Int?,
    val estimatedHealthPercent: Double?,
    val validCalibrationSessions: Int,
    val targetCalibrationSessions: Int,
    val historySpanDays: Int,
    val confidenceLevel: ConfidenceLevel,
    val avgDailyChargeCycles: Double?,
    val avgChargingTempCelsius: Double?,
    val highChargeEndSharePercent: Int?,
    val highTempSessionsCount: Int,
    val trendPoints: List<DailyTrendPoint>,
    val lifespanPrediction: LifespanPrediction?
)

/**
 * Pure Kotlin battery health & probabilistic 30-day lifespan prediction engine.
 * All predictions are statistical estimates, never hardware guarantees.
 */
object BatteryHealthEngine {

    const val TARGET_CALIBRATION_SESSIONS = 5
    private const val MIN_CALIBRATION_DELTA_PCT = 20
    private const val CHARGE_EFFICIENCY_FALLBACK = 0.93
    private const val ASSUMED_CHARGE_CELL_VOLTAGE = 4.15
    private const val BASE_WEAR_PCT_PER_100_CYCLES = 3.2

    fun analyze(
        chargeSessions: List<ChargeSessionEntity>,
        dischargeSessions: List<DischargeSessionEntity>,
        dailySummaries: List<DailyBatterySummaryEntity>,
        designCapacityMah: Int,
        isDualCellBattery: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): BatteryHealthAnalysis {
        val safeDesignMah = designCapacityMah.coerceIn(800, 20_000)
        val validEstimates = mutableListOf<Pair<Double, Int>>() // (fullCapacityMah, weightDeltaPct)

        val completedCharges = chargeSessions.filter { !it.isActive }
        for (session in completedCharges) {
            val deltaPct = session.endLevelPercent - session.startLevelPercent
            if (deltaPct < MIN_CALIBRATION_DELTA_PCT) continue

            val multiplier = if (isDualCellBattery && !session.isMockData) 2.0 else 1.0
            val mahAdded = estimateSessionMahAdded(session)?.times(multiplier) ?: continue
            if (!mahAdded.isFinite() || mahAdded <= 0.0) continue

            val fullCapacity = mahAdded / (deltaPct / 100.0)
            // Reject extreme sensor outliers
            if (fullCapacity.isFinite() &&
                fullCapacity in (safeDesignMah * 0.45)..(safeDesignMah * 1.15)
            ) {
                validEstimates.add(fullCapacity to deltaPct)
            }
        }

        val estimatedCapacityMah: Int? = if (validEstimates.isNotEmpty()) {
            val totalWeight = validEstimates.sumOf { it.second }.toDouble()
            val weightedSum = validEstimates.sumOf { (cap, weight) -> cap * weight }
            if (totalWeight > 0.0 && weightedSum.isFinite()) {
                (weightedSum / totalWeight).roundToInt()
            } else {
                null
            }
        } else {
            null
        }

        val estimatedHealthPercent: Double? = estimatedCapacityMah?.let { est ->
            ((est.toDouble() / safeDesignMah.toDouble()) * 100.0).coerceIn(40.0, 100.0)
        }

        val spanDays = computeHistorySpanDays(chargeSessions, dischargeSessions, nowMillis)
        val confidence = determineConfidence(
            validSessionCount = validEstimates.size,
            historySpanDays = spanDays
        )

        // 30-day behavioral metrics
        val totalPctCharged = chargeSessions.sumOf { max(0, it.endLevelPercent - it.startLevelPercent) }
        val avgDailyCycles = if (chargeSessions.isNotEmpty()) {
            (totalPctCharged / 100.0) / max(1, spanDays).toDouble()
        } else {
            null
        }

        val temps = chargeSessions.mapNotNull { it.peakTemperatureCelsius }
        val avgChargingTemp = temps.takeIf { it.isNotEmpty() }?.average()

        val highChargeCount = completedCharges.count { it.endLevelPercent >= 85 }
        val highChargeSharePct = if (completedCharges.isNotEmpty()) {
            ((highChargeCount * 100.0) / completedCharges.size).roundToInt()
        } else {
            null
        }

        val highTempCount = (chargeSessions.mapNotNull { it.peakTemperatureCelsius } +
            dischargeSessions.mapNotNull { it.peakTemperatureCelsius })
            .count { it >= 40.0 }

        val trendPoints = buildTrendPoints(chargeSessions, dailySummaries)

        val lifespanPrediction = buildLifespanPrediction(
            currentHealthPercent = estimatedHealthPercent,
            avgDailyCycles = avgDailyCycles,
            avgChargingTemp = avgChargingTemp,
            highChargeSharePct = highChargeSharePct
        )

        return BatteryHealthAnalysis(
            designCapacityMah = designCapacityMah,
            isDualCellApplied = isDualCellBattery,
            estimatedCapacityMah = estimatedCapacityMah,
            estimatedHealthPercent = estimatedHealthPercent,
            validCalibrationSessions = validEstimates.size,
            targetCalibrationSessions = TARGET_CALIBRATION_SESSIONS,
            historySpanDays = spanDays,
            confidenceLevel = confidence,
            avgDailyChargeCycles = avgDailyCycles,
            avgChargingTempCelsius = avgChargingTemp,
            highChargeEndSharePercent = highChargeSharePct,
            highTempSessionsCount = highTempCount,
            trendPoints = trendPoints,
            lifespanPrediction = lifespanPrediction
        )
    }

    private fun estimateSessionMahAdded(session: ChargeSessionEntity): Double? {
        val startC = session.startChargeCounterMah
        val endC = session.endChargeCounterMah
        if (startC != null && endC != null && endC > startC) {
            return endC - startC
        }
        session.mahAddedEstimated?.takeIf { it > 0.0 }?.let { return it }

        // Current integration fallback: mA ≈ (Watts / 4.15V) * 1000 * efficiency
        val avgWatts = session.averageWatts ?: return null
        val endMs = session.endTimeMillis ?: return null
        val durationHours = max(0L, endMs - session.startTimeMillis) / 3_600_000.0
        if (durationHours <= 0.0) return null

        val estimatedAvgMa = (avgWatts / ASSUMED_CHARGE_CELL_VOLTAGE) * 1000.0
        return estimatedAvgMa * durationHours * CHARGE_EFFICIENCY_FALLBACK
    }

    private fun computeHistorySpanDays(
        chargeSessions: List<ChargeSessionEntity>,
        dischargeSessions: List<DischargeSessionEntity>,
        nowMillis: Long
    ): Int {
        val allTimes = chargeSessions.map { it.startTimeMillis } +
            dischargeSessions.map { it.startTimeMillis }
        val earliest = allTimes.minOrNull() ?: return 0
        val days = ((nowMillis - earliest) / (24L * 60L * 60L * 1000L)).toInt() + 1
        return days.coerceIn(1, 30)
    }

    fun determineConfidence(
        validSessionCount: Int,
        historySpanDays: Int
    ): ConfidenceLevel = when {
        validSessionCount == 0 -> ConfidenceLevel.UNCALIBRATED
        validSessionCount <= 2 -> ConfidenceLevel.LOW
        validSessionCount <= 4 -> ConfidenceLevel.MEDIUM
        historySpanDays >= 14 -> ConfidenceLevel.HIGH
        else -> ConfidenceLevel.GOOD
    }

    private fun buildTrendPoints(
        chargeSessions: List<ChargeSessionEntity>,
        dailySummaries: List<DailyBatterySummaryEntity>
    ): List<DailyTrendPoint> {
        if (dailySummaries.size >= 2) {
            return dailySummaries
                .sortedBy { it.dateEpochDay }
                .takeLast(14)
                .map { summary ->
                    DailyTrendPoint(
                        dateEpochDay = summary.dateEpochDay,
                        peakTempCelsius = summary.peakTemperatureCelsius,
                        chargeCycles = summary.totalPercentCharged / 100.0,
                        percentCharged = summary.totalPercentCharged
                    )
                }
        }

        // Group directly by session day if summaries haven't spanned multiple days yet
        val zone = ZoneId.systemDefault()
        return chargeSessions
            .groupBy { Instant.ofEpochMilli(it.startTimeMillis).atZone(zone).toLocalDate().toEpochDay() }
            .entries
            .sortedBy { it.key }
            .takeLast(14)
            .map { (epochDay, daySessions) ->
                val pct = daySessions.sumOf { max(0, it.endLevelPercent - it.startLevelPercent) }
                DailyTrendPoint(
                    dateEpochDay = epochDay,
                    peakTempCelsius = daySessions.mapNotNull { it.peakTemperatureCelsius }.maxOrNull(),
                    chargeCycles = pct / 100.0,
                    percentCharged = pct
                )
            }
    }

    private fun buildLifespanPrediction(
        currentHealthPercent: Double?,
        avgDailyCycles: Double?,
        avgChargingTemp: Double?,
        highChargeSharePct: Int?
    ): LifespanPrediction? {
        if (currentHealthPercent == null || avgDailyCycles == null || avgDailyCycles <= 0.05) {
            return null
        }

        val thermalMultiplier = when {
            avgChargingTemp == null -> 1.05
            avgChargingTemp <= 35.0 -> 1.0
            avgChargingTemp <= 40.0 -> 1.25
            else -> 1.65
        }

        val socMultiplier = when {
            highChargeSharePct == null -> 1.05
            highChargeSharePct >= 70 -> 1.22
            highChargeSharePct >= 40 -> 1.10
            else -> 1.0
        }

        val monthlyCycles = avgDailyCycles * 30.0
        val currentMonthlyWear =
            (monthlyCycles / 100.0) * BASE_WEAR_PCT_PER_100_CYCLES * thermalMultiplier * socMultiplier
        val optimizedMonthlyWear =
            (monthlyCycles / 100.0) * BASE_WEAR_PCT_PER_100_CYCLES * 1.0 * 0.85

        if (currentHealthPercent <= 80.0) {
            return LifespanPrediction(
                currentHealthPercent = currentHealthPercent,
                estimatedMonthsTo80Percent = 0,
                optimizedMonthsTo80Percent = 0,
                bonusMonthsIfOptimized = 0,
                monthlyWearPercent = currentMonthlyWear,
                isAlreadyBelow80 = true
            )
        }

        val margin = currentHealthPercent - 80.0
        val currentMonths = (margin / max(0.15, currentMonthlyWear)).roundToInt().coerceIn(1, 72)
        val optimizedMonths = (margin / max(0.15, optimizedMonthlyWear)).roundToInt().coerceIn(1, 84)
        val bonus = max(0, optimizedMonths - currentMonths)

        return LifespanPrediction(
            currentHealthPercent = currentHealthPercent,
            estimatedMonthsTo80Percent = currentMonths,
            optimizedMonthsTo80Percent = optimizedMonths,
            bonusMonthsIfOptimized = bonus,
            monthlyWearPercent = currentMonthlyWear,
            isAlreadyBelow80 = false
        )
    }
}

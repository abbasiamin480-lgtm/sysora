package com.sysora.battery.monitor

import com.sysora.battery.data.local.DischargeSessionEntity
import kotlin.math.max

/**
 * Pure calculation helpers for charge/discharge session metrics and drain rates.
 */
object SessionRateCalculator {

    const val MIN_DURATION_FOR_RATE_MS = 120_000L // 2 minutes
    const val MIN_SESSION_DURATION_MS = 15_000L  // 15 seconds to ignore cable bounce

    fun calculateDrainRatePerHour(
        levelDropPercent: Double,
        durationMillis: Long
    ): Double? {
        if (durationMillis < MIN_DURATION_FOR_RATE_MS || levelDropPercent < 0.0) {
            return null
        }
        val hours = durationMillis / 3_600_000.0
        return if (hours > 0.0) levelDropPercent / hours else null
    }

    fun estimateMahAdded(
        startCounterMah: Double?,
        endCounterMah: Double?,
        startLevelPercent: Int,
        endLevelPercent: Int
    ): Double? {
        if (startCounterMah != null && endCounterMah != null && endCounterMah >= startCounterMah) {
            return endCounterMah - startCounterMah
        }
        val levelDelta = endLevelPercent - startLevelPercent
        if (levelDelta <= 0) return null
        val referenceCounter = endCounterMah ?: startCounterMah ?: return null
        val referenceLevel = if (endCounterMah != null) endLevelPercent else startLevelPercent
        if (referenceLevel <= 0 || referenceCounter <= 0.0) return null
        val estimatedFullMah = referenceCounter / (referenceLevel / 100.0)
        return estimatedFullMah * (levelDelta / 100.0)
    }

    fun computeWeightedDrainSummary(
        sessions: List<DischargeSessionEntity>,
        screenOn: Boolean
    ): Pair<Double?, Long> {
        var totalDrop = 0.0
        var totalDurationMs = 0L

        for (session in sessions) {
            val dur = if (screenOn) session.screenOnDurationMillis else session.screenOffDurationMillis
            val drop = if (screenOn) session.screenOnLevelDropPercent else session.screenOffLevelDropPercent
            totalDurationMs += max(0L, dur)
            if (dur >= MIN_DURATION_FOR_RATE_MS && drop >= 0.0) {
                totalDrop += drop
            }
        }

        val qualifiedDurationMs = sessions.sumOf { session ->
            val dur = if (screenOn) session.screenOnDurationMillis else session.screenOffDurationMillis
            if (dur >= MIN_DURATION_FOR_RATE_MS) dur else 0L
        }

        val rate = calculateDrainRatePerHour(totalDrop, qualifiedDurationMs)
        return rate to totalDurationMs
    }

    fun maxNullable(first: Double?, second: Double?): Double? = when {
        first == null -> second
        second == null -> first
        else -> max(first, second)
    }
}

package com.sysora.battery.analytics

import com.sysora.battery.data.model.UserPreferences
import com.sysora.battery.data.repository.HistoryData

enum class RecommendationSeverity {
    WARNING,
    TIP,
    POSITIVE
}

enum class RecommendationType {
    HIGH_CHARGING_TEMP,
    FREQUENT_FULL_CHARGES,
    HIGH_IDLE_DRAIN,
    HIGH_SOT_DRAIN,
    NEEDS_CALIBRATION,
    OPTIMAL_HABITS
}

enum class RecommendationAction {
    ENABLE_80_ALARM
}

data class BatteryRecommendation(
    val type: RecommendationType,
    val severity: RecommendationSeverity,
    val metricValue: Double? = null,
    val remainingCalibrationCount: Int = 0,
    val action: RecommendationAction? = null
)

/**
 * Generates personalized, data-driven battery care recommendations from 30-day Room DB stats.
 */
object RecommendationEngine {

    private const val HIGH_TEMP_THRESHOLD_C = 40.0
    private const val HIGH_IDLE_DRAIN_PER_HR = 2.0
    private const val HIGH_SOT_DRAIN_PER_HR = 15.0

    fun generate(
        history: HistoryData,
        analysis: BatteryHealthAnalysis,
        preferences: UserPreferences
    ): List<BatteryRecommendation> {
        val recommendations = mutableListOf<BatteryRecommendation>()
        val completedCharges = history.chargeSessions.filter { !it.isActive }

        // 1. Frequent high charging temperatures
        val hotChargesCount = completedCharges.count {
            (it.peakTemperatureCelsius ?: 0.0) >= HIGH_TEMP_THRESHOLD_C
        }
        val avgChargeTemp = analysis.avgChargingTempCelsius
        if (hotChargesCount >= 2 || (avgChargeTemp != null && avgChargeTemp >= 39.0)) {
            recommendations.add(
                BatteryRecommendation(
                    type = RecommendationType.HIGH_CHARGING_TEMP,
                    severity = RecommendationSeverity.WARNING,
                    metricValue = avgChargeTemp ?: HIGH_TEMP_THRESHOLD_C
                )
            )
        }

        // 2. Frequent 90%+ / 100% charges without Charge Limit Alarm
        if (completedCharges.size >= 3 && !preferences.chargeLimitAlertEnabled) {
            val fullChargeRatio = completedCharges.count { it.endLevelPercent >= 90 }.toDouble() /
                completedCharges.size.toDouble()
            if (fullChargeRatio >= 0.5) {
                recommendations.add(
                    BatteryRecommendation(
                        type = RecommendationType.FREQUENT_FULL_CHARGES,
                        severity = RecommendationSeverity.WARNING,
                        metricValue = fullChargeRatio * 100.0,
                        action = RecommendationAction.ENABLE_80_ALARM
                    )
                )
            }
        }

        // 3. Elevated screen-off idle drain
        val idleDrain = history.avgScreenOffDrainPerHour
        if (idleDrain != null && idleDrain > HIGH_IDLE_DRAIN_PER_HR) {
            recommendations.add(
                BatteryRecommendation(
                    type = RecommendationType.HIGH_IDLE_DRAIN,
                    severity = RecommendationSeverity.WARNING,
                    metricValue = idleDrain
                )
            )
        }

        // 4. Elevated screen-on drain
        val sotDrain = history.avgScreenOnDrainPerHour
        if (sotDrain != null && sotDrain > HIGH_SOT_DRAIN_PER_HR) {
            recommendations.add(
                BatteryRecommendation(
                    type = RecommendationType.HIGH_SOT_DRAIN,
                    severity = RecommendationSeverity.TIP,
                    metricValue = sotDrain
                )
            )
        }

        // 5. Calibration guidance
        if (analysis.confidenceLevel == ConfidenceLevel.UNCALIBRATED ||
            analysis.confidenceLevel == ConfidenceLevel.LOW
        ) {
            val remaining = (analysis.targetCalibrationSessions - analysis.validCalibrationSessions)
                .coerceAtLeast(1)
            recommendations.add(
                BatteryRecommendation(
                    type = RecommendationType.NEEDS_CALIBRATION,
                    severity = RecommendationSeverity.TIP,
                    remainingCalibrationCount = remaining
                )
            )
        }

        // 6. Positive reinforcement if no warnings and data exists
        val hasWarnings = recommendations.any { it.severity == RecommendationSeverity.WARNING }
        if (!hasWarnings && (completedCharges.isNotEmpty() || history.dischargeSessions.isNotEmpty())) {
            recommendations.add(
                BatteryRecommendation(
                    type = RecommendationType.OPTIMAL_HABITS,
                    severity = RecommendationSeverity.POSITIVE
                )
            )
        }

        return recommendations
    }
}

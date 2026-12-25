package com.sysora.battery.optimizer

import androidx.compose.runtime.Immutable

enum class AppImpactLevel {
    HIGH,
    MEDIUM,
    LOW
}

@Immutable
data class BackgroundAppInfo(
    val packageName: String,
    val appName: String,
    val foregroundMinutes24h: Int,
    val lastUsedMillis: Long,
    val isCurrentlyRunning: Boolean,
    val impactScore: Int,
    val impactLevel: AppImpactLevel
)

enum class SystemDrainCheckType {
    HIGH_TEMPERATURE,
    SCREEN_TIMEOUT_LONG,
    HIGH_BRIGHTNESS,
    POWER_SAVER_OFF
}

@Immutable
data class SystemDrainCheck(
    val type: SystemDrainCheckType,
    val isIssue: Boolean,
    val detailText: String = ""
)

@Immutable
data class OptimizationScanResult(
    val scorePercent: Int = 100,
    val hasUsageAccess: Boolean = false,
    val heavyApps: List<BackgroundAppInfo> = emptyList(),
    val systemChecks: List<SystemDrainCheck> = emptyList(),
    val cleanedCachedProcessesCount: Int = 0,
    val isScanning: Boolean = false,
    val isOptimizing: Boolean = false,
    val lastOptimizedTimestampMillis: Long? = null
)

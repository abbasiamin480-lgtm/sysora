package com.sysora.battery.optimizer

import android.app.ActivityManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings
import com.sysora.battery.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure Kotlin optimization scoring & background app ranking logic.
 */
object BatteryOptimizerScorer {

    fun calculateOptimizationScore(
        apps: List<BackgroundAppInfo>,
        tempCelsius: Double?,
        isPowerSaveMode: Boolean,
        screenTimeoutMs: Int?,
        brightness: Int?
    ): Int {
        var score = 100
        val highCount = apps.count { it.impactLevel == AppImpactLevel.HIGH }
        val medCount = apps.count { it.impactLevel == AppImpactLevel.MEDIUM }
        val appPenalty = min(35, highCount * 10 + medCount * 4)
        score -= appPenalty

        if (tempCelsius != null) {
            when {
                tempCelsius >= 42.0 -> score -= 16
                tempCelsius >= 39.0 -> score -= 8
            }
        }
        if (screenTimeoutMs != null && screenTimeoutMs > 120_000) {
            score -= 8
        }
        if (brightness != null && brightness > 205) {
            score -= 7
        }
        if (isPowerSaveMode) {
            score += 4
        }

        return score.coerceIn(20, 100)
    }

    fun classifyImpact(score: Int): AppImpactLevel = when {
        score >= 60 -> AppImpactLevel.HIGH
        score >= 30 -> AppImpactLevel.MEDIUM
        else -> AppImpactLevel.LOW
    }
}

/**
 * Scans running & recently active user applications and system drain flags off the main thread.
 */
class AppScannerDataSource(private val context: Context) {

    suspend fun scan(
        isMockMode: Boolean,
        tempCelsius: Double?
    ): OptimizationScanResult = withContext(Dispatchers.IO) {
        val hasUsage = PermissionHelper.hasUsageAccessPermission(context)
        val systemChecks = collectSystemChecks(tempCelsius)
        val pm = context.packageManager
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

        val runningPackages = runCatching {
            am?.runningAppProcesses
                ?.flatMap { it.pkgList?.toList().orEmpty() }
                ?.toSet()
                .orEmpty()
        }.getOrDefault(emptySet())

        val scannedApps: List<BackgroundAppInfo> = if (hasUsage) {
            scanViaUsageStats(pm, runningPackages)
        } else {
            scanRunningUserAppsFallback(pm, runningPackages)
        }

        val finalApps = if (scannedApps.isEmpty() && isMockMode) {
            mockHeavyApps()
        } else {
            scannedApps
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = runCatching { powerManager?.isPowerSaveMode ?: false }.getOrDefault(false)
        val timeoutMs = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT)
        }.getOrNull()
        val brightness = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrNull()

        val score = BatteryOptimizerScorer.calculateOptimizationScore(
            apps = finalApps,
            tempCelsius = tempCelsius,
            isPowerSaveMode = isPowerSave,
            screenTimeoutMs = timeoutMs,
            brightness = brightness
        )

        OptimizationScanResult(
            scorePercent = score,
            hasUsageAccess = hasUsage,
            heavyApps = finalApps,
            systemChecks = systemChecks,
            isScanning = false,
            isOptimizing = false
        )
    }

    suspend fun optimizeNow(
        currentApps: List<BackgroundAppInfo>,
        isMockMode: Boolean,
        tempCelsius: Double?
    ): OptimizationScanResult = withContext(Dispatchers.IO) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        var cleaned = 0

        for (app in currentApps) {
            if (app.packageName != context.packageName && !isProtectedPackage(app.packageName)) {
                val killed = runCatching {
                    am?.killBackgroundProcesses(app.packageName)
                    true
                }.getOrDefault(false)
                if (killed) cleaned++
            }
        }

        delay(350L)
        val refreshed = scan(isMockMode = isMockMode, tempCelsius = tempCelsius)
        val boostedScore = (refreshed.scorePercent + min(12, cleaned * 3)).coerceAtMost(98)

        refreshed.copy(
            scorePercent = boostedScore,
            cleanedCachedProcessesCount = cleaned,
            isOptimizing = false,
            lastOptimizedTimestampMillis = System.currentTimeMillis()
        )
    }

    private fun scanViaUsageStats(
        pm: PackageManager,
        runningPackages: Set<String>
    ): List<BackgroundAppInfo> {
        val now = System.currentTimeMillis()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyList()

        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - DAY_MS, now)
        }.getOrDefault(emptyList()).orEmpty()

        val mergedByPkg = stats
            .filter { it.packageName != null && it.packageName != context.packageName }
            .groupBy { it.packageName }

        val results = mutableListOf<BackgroundAppInfo>()
        for ((pkg, entries) in mergedByPkg) {
            if (isProtectedPackage(pkg)) continue
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: continue
            if (!isUserRelevantApp(appInfo)) continue

            val totalFgMs = entries.sumOf { it.totalTimeInForeground }
            val lastUsed = entries.maxOfOrNull { it.lastTimeUsed } ?: 0L
            val isRunning = pkg in runningPackages
            if (totalFgMs < 60_000L && !isRunning && (now - lastUsed > TWO_HOURS_MS)) continue

            val fgMinutes = (totalFgMs / 60_000.0).roundToInt()
            val recencyBonus = if (now - lastUsed < TWO_HOURS_MS) 28 else 8
            val runningBonus = if (isRunning) 25 else 0
            val fgBonus = min(45, fgMinutes / 2)
            val impactScore = (recencyBonus + runningBonus + fgBonus).coerceIn(10, 100)

            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrDefault(pkg)

            results.add(
                BackgroundAppInfo(
                    packageName = pkg,
                    appName = label,
                    foregroundMinutes24h = fgMinutes,
                    lastUsedMillis = lastUsed,
                    isCurrentlyRunning = isRunning,
                    impactScore = impactScore,
                    impactLevel = BatteryOptimizerScorer.classifyImpact(impactScore)
                )
            )
        }

        return results
            .sortedByDescending { it.impactScore }
            .take(15)
    }

    private fun scanRunningUserAppsFallback(
        pm: PackageManager,
        runningPackages: Set<String>
    ): List<BackgroundAppInfo> {
        val now = System.currentTimeMillis()
        val results = mutableListOf<BackgroundAppInfo>()
        for (pkg in runningPackages) {
            if (pkg == context.packageName || isProtectedPackage(pkg)) continue
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: continue
            if (!isUserRelevantApp(appInfo)) continue

            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(pkg)
            results.add(
                BackgroundAppInfo(
                    packageName = pkg,
                    appName = label,
                    foregroundMinutes24h = 0,
                    lastUsedMillis = now,
                    isCurrentlyRunning = true,
                    impactScore = 45,
                    impactLevel = AppImpactLevel.MEDIUM
                )
            )
        }
        return results.take(10)
    }

    private fun collectSystemChecks(tempCelsius: Double?): List<SystemDrainCheck> {
        val checks = mutableListOf<SystemDrainCheck>()

        checks.add(
            SystemDrainCheck(
                type = SystemDrainCheckType.HIGH_TEMPERATURE,
                isIssue = (tempCelsius ?: 0.0) >= 39.0,
                detailText = tempCelsius?.let { String.format(java.util.Locale.US, "%.1f°C", it) }.orEmpty()
            )
        )

        val timeoutMs = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT)
        }.getOrNull()
        checks.add(
            SystemDrainCheck(
                type = SystemDrainCheckType.SCREEN_TIMEOUT_LONG,
                isIssue = timeoutMs != null && timeoutMs > 120_000,
                detailText = timeoutMs?.let { "${it / 1000}s" }.orEmpty()
            )
        )

        val brightness = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrNull()
        checks.add(
            SystemDrainCheck(
                type = SystemDrainCheckType.HIGH_BRIGHTNESS,
                isIssue = brightness != null && brightness > 205,
                detailText = brightness?.let { "${(it * 100) / 255}%" }.orEmpty()
            )
        )

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val powerSave = runCatching { pm?.isPowerSaveMode ?: false }.getOrDefault(false)
        checks.add(
            SystemDrainCheck(
                type = SystemDrainCheckType.POWER_SAVER_OFF,
                isIssue = !powerSave
            )
        )

        return checks
    }

    private fun isUserRelevantApp(info: ApplicationInfo): Boolean {
        val isPureSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
            (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
        return !isPureSystem
    }

    private fun isProtectedPackage(pkg: String): Boolean =
        pkg.startsWith("com.android.") ||
            pkg == "android" ||
            pkg == "com.google.android.gms" ||
            pkg == "com.google.android.gsf"

    private fun mockHeavyApps(): List<BackgroundAppInfo> {
        val now = System.currentTimeMillis()
        return listOf(
            BackgroundAppInfo(
                packageName = "com.instagram.android",
                appName = "Instagram (Demo)",
                foregroundMinutes24h = 74,
                lastUsedMillis = now - 12 * 60_000L,
                isCurrentlyRunning = true,
                impactScore = 88,
                impactLevel = AppImpactLevel.HIGH
            ),
            BackgroundAppInfo(
                packageName = "com.google.android.youtube",
                appName = "YouTube (Demo)",
                foregroundMinutes24h = 52,
                lastUsedMillis = now - 25 * 60_000L,
                isCurrentlyRunning = true,
                impactScore = 76,
                impactLevel = AppImpactLevel.HIGH
            ),
            BackgroundAppInfo(
                packageName = "org.telegram.messenger",
                appName = "Telegram (Demo)",
                foregroundMinutes24h = 31,
                lastUsedMillis = now - 40 * 60_000L,
                isCurrentlyRunning = false,
                impactScore = 44,
                impactLevel = AppImpactLevel.MEDIUM
            )
        )
    }

    private companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
        const val TWO_HOURS_MS = 2L * 60L * 60L * 1000L
    }
}

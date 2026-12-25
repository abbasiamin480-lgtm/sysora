package com.sysora.battery.monitor

import android.content.Context
import android.os.PowerManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sysora.battery.SysoraApplication

/**
 * Periodic WorkManager fallback (15-min minimum interval) to capture temperature peaks,
 * wattage averages, and screen-on/off drain even if the process was previously terminated.
 */
class BatteryMonitorWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SysoraApplication ?: return Result.failure()
        val snapshot = app.container.systemBatteryDataSource.readCurrentSnapshot()
        val powerManager = applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isScreenOn = powerManager?.isInteractive ?: true

        app.container.batterySessionTracker.processSnapshot(
            telemetry = snapshot,
            isScreenOn = isScreenOn
        )

        return Result.success()
    }
}

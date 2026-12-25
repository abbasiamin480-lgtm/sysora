package com.sysora.battery.monitor

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object BatteryMonitorScheduler {

    private const val PERIODIC_WORK_NAME = "sysora_battery_periodic_monitor"

    fun ensurePeriodicScheduled(context: Context) {
        val request = PeriodicWorkRequestBuilder<BatteryMonitorWorker>(
            15L,
            TimeUnit.MINUTES
        ).build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}

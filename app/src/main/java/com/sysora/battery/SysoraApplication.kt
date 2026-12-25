package com.sysora.battery

import android.app.Application
import android.content.Context
import android.os.PowerManager
import com.sysora.battery.di.AppContainer
import com.sysora.battery.monitor.BatteryMonitorScheduler
import com.sysora.battery.monitor.ScreenStateReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SysoraApplication : Application() {

    lateinit var container: AppContainer
        private set

    private var screenStateReceiver: ScreenStateReceiver? = null

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // Ensure notification channels exist
        container.batteryAlertManager.ensureChannels()

        // Lightweight event-driven screen tracking while process is active
        screenStateReceiver = ScreenStateReceiver.register(this)

        // Schedule 15-min WorkManager fallback monitor (zero persistent service)
        BatteryMonitorScheduler.ensurePeriodicScheduled(this)

        // Seed initial session checkpoint if needed
        container.applicationScope.launch(Dispatchers.IO) {
            val snapshot = container.systemBatteryDataSource.readCurrentSnapshot()
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            container.batterySessionTracker.processSnapshot(
                telemetry = snapshot,
                isScreenOn = pm?.isInteractive ?: true
            )
        }
    }
}

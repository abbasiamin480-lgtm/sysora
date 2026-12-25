package com.sysora.battery.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.sysora.battery.SysoraApplication
import com.sysora.battery.data.model.BatteryChargeStatus
import com.sysora.battery.data.model.PluggedSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Manifest-registered receiver for power connect/disconnect and boot events.
 * Zero persistent service required.
 */
class PowerConnectionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val app = context.applicationContext as? SysoraApplication ?: return
        val pendingResult = goAsync()

        BatteryMonitorScheduler.ensurePeriodicScheduled(context.applicationContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Allow BatteryService sticky intent a brief moment to reflect plug state
                if (action == Intent.ACTION_POWER_CONNECTED ||
                    action == Intent.ACTION_POWER_DISCONNECTED
                ) {
                    delay(150L)
                }

                val rawSnapshot = app.container.systemBatteryDataSource.readCurrentSnapshot()
                val correctedSnapshot = when (action) {
                    Intent.ACTION_POWER_CONNECTED -> {
                        if (rawSnapshot.pluggedSource == PluggedSource.BATTERY) {
                            rawSnapshot.copy(
                                status = BatteryChargeStatus.CHARGING,
                                pluggedSource = PluggedSource.AC
                            )
                        } else {
                            rawSnapshot
                        }
                    }

                    Intent.ACTION_POWER_DISCONNECTED -> {
                        if (rawSnapshot.pluggedSource != PluggedSource.BATTERY) {
                            rawSnapshot.copy(
                                status = BatteryChargeStatus.DISCHARGING,
                                pluggedSource = PluggedSource.BATTERY
                            )
                        } else {
                            rawSnapshot
                        }
                    }

                    else -> rawSnapshot
                }

                val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                val isScreenOn = powerManager?.isInteractive ?: true

                app.container.batterySessionTracker.processSnapshot(
                    telemetry = correctedSnapshot,
                    isScreenOn = isScreenOn
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
    }
}

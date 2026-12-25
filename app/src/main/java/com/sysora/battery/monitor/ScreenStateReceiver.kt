package com.sysora.battery.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import com.sysora.battery.SysoraApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Lightweight dynamically registered receiver tracking Screen On / Off transitions
 * while the app process is alive, feeding exact SoT vs Idle time to BatterySessionTracker.
 */
class ScreenStateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val isScreenOn = when (intent?.action) {
            Intent.ACTION_SCREEN_ON -> true
            Intent.ACTION_SCREEN_OFF -> false
            else -> return
        }

        val app = context.applicationContext as? SysoraApplication ?: return
        app.container.applicationScope.launch(Dispatchers.IO) {
            val snapshot = app.container.systemBatteryDataSource.readCurrentSnapshot()
            app.container.batterySessionTracker.processSnapshot(
                telemetry = snapshot,
                isScreenOn = isScreenOn
            )
        }
    }

    companion object {
        fun register(context: Context): ScreenStateReceiver {
            val receiver = ScreenStateReceiver()
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(receiver, filter)
            }
            return receiver
        }
    }
}

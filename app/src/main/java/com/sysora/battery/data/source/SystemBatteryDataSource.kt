package com.sysora.battery.data.source

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.sysora.battery.data.model.BatteryTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Event-driven live battery telemetry reader.
 * Only registers ACTION_BATTERY_CHANGED and performs foreground current refreshes
 * while actively collected by the UI.
 */
class SystemBatteryDataSource(private val context: Context) {

    private val batteryManager: BatteryManager? =
        context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    fun observeTelemetry(): Flow<BatteryTelemetry> = callbackFlow {
        var latestIntent: Intent? = null

        fun emitSnapshot(intent: Intent?) {
            trySend(buildTelemetry(intent))
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent != null) {
                    latestIntent = intent
                    emitSnapshot(intent)
                }
            }
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        latestIntent = sticky
        emitSnapshot(sticky)

        // Lightweight foreground-only ticker to refresh BatteryManager instantaneous current & counter
        val tickerJob = launch {
            while (isActive) {
                delay(FOREGROUND_REFRESH_INTERVAL_MS)
                emitSnapshot(latestIntent)
            }
        }

        awaitClose {
            tickerJob.cancel()
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Reads the current sticky ACTION_BATTERY_CHANGED intent and BatteryManager properties once
     * without leaving any receiver registered. Ideal for receivers and WorkManager.
     */
    fun readCurrentSnapshot(): BatteryTelemetry {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(null, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(null, filter)
        }
        return buildTelemetry(sticky)
    }

    private fun buildTelemetry(intent: Intent?): BatteryTelemetry {
        val rawLevel = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val rawScale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val levelPercent = if (rawLevel >= 0 && rawScale > 0) {
            ((rawLevel * 100f) / rawScale).toInt().coerceIn(0, 100)
        } else {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                ?.takeIf { it in 0..100 } ?: 0
        }

        val statusInt = intent?.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            BatteryManager.BATTERY_STATUS_UNKNOWN
        ) ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val status = TelemetryNormalizer.mapStatus(statusInt)

        val pluggedInt = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val pluggedSource = TelemetryNormalizer.mapPlugged(pluggedInt)

        val rawTemp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?: Int.MIN_VALUE
        val tempCelsius = TelemetryNormalizer.normalizeTemperatureCelsius(rawTemp)

        val rawVoltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val voltageVolts = TelemetryNormalizer.normalizeVoltageVolts(rawVoltage)

        val rawCurrent = batteryManager?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?: Long.MIN_VALUE
        val currentMa = TelemetryNormalizer.normalizeCurrentMa(rawCurrent, status)

        val rawCounter = batteryManager?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            ?: Long.MIN_VALUE
        val chargeCounterMah = TelemetryNormalizer.normalizeChargeCounterMah(rawCounter)

        val powerWatts = TelemetryNormalizer.calculatePowerWatts(voltageVolts, currentMa)
        val chargerSpeed = TelemetryNormalizer.classifyChargerSpeed(status, pluggedSource, powerWatts)

        val healthInt = intent?.getIntExtra(
            BatteryManager.EXTRA_HEALTH,
            BatteryManager.BATTERY_HEALTH_UNKNOWN
        ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val healthStatus = TelemetryNormalizer.mapHealth(healthInt)

        val technology = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
            ?.takeIf { it.isNotBlank() }

        val cycleCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            intent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)?.takeIf { it >= 0 }
        } else {
            null
        }

        return BatteryTelemetry(
            levelPercent = levelPercent,
            status = status,
            pluggedSource = pluggedSource,
            temperatureCelsius = tempCelsius,
            voltageVolts = voltageVolts,
            currentMa = currentMa,
            chargeCounterMah = chargeCounterMah,
            powerWatts = powerWatts,
            chargerSpeed = chargerSpeed,
            healthStatus = healthStatus,
            technology = technology,
            cycleCount = cycleCount,
            isMockData = false,
            timestampMillis = System.currentTimeMillis()
        )
    }

    private companion object {
        const val FOREGROUND_REFRESH_INTERVAL_MS = 2_500L
    }
}

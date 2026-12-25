package com.sysora.battery.data.source

import android.os.BatteryManager
import android.os.Build
import com.sysora.battery.data.model.BatteryChargeStatus
import com.sysora.battery.data.model.BatteryHealthStatus
import com.sysora.battery.data.model.ChargerSpeed
import com.sysora.battery.data.model.PluggedSource
import kotlin.math.abs

/**
 * Normalizes raw Android BatteryManager & Intent extras across OEM unit quirks.
 */
object TelemetryNormalizer {

    private const val MICRO_TO_MILLI_THRESHOLD = 20_000L

    /**
     * Normalizes BATTERY_PROPERTY_CURRENT_NOW into signed milliamperes (mA).
     * Positive = charging current entering the battery; negative = system discharge draw.
     */
    fun normalizeCurrentMa(rawCurrent: Long, status: BatteryChargeStatus): Double? {
        if (rawCurrent == Long.MIN_VALUE || rawCurrent == Int.MIN_VALUE.toLong()) {
            return null
        }

        // Most Android devices report microamperes (µA); some OEMs report milliamperes (mA).
        val magnitudeMa = if (abs(rawCurrent) > MICRO_TO_MILLI_THRESHOLD) {
            abs(rawCurrent) / 1000.0
        } else {
            abs(rawCurrent).toDouble()
        }

        return when (status) {
            BatteryChargeStatus.CHARGING -> magnitudeMa
            BatteryChargeStatus.DISCHARGING -> -magnitudeMa
            BatteryChargeStatus.FULL -> if (rawCurrent == 0L) 0.0 else magnitudeMa
            else -> if (abs(rawCurrent) > MICRO_TO_MILLI_THRESHOLD) rawCurrent / 1000.0 else rawCurrent.toDouble()
        }
    }

    /**
     * Normalizes BatteryManager EXTRA_VOLTAGE (usually mV, occasionally V or µV) into Volts.
     */
    fun normalizeVoltageVolts(rawVoltage: Int): Double? {
        if (rawVoltage <= 0) return null
        return when {
            rawVoltage < 100 -> rawVoltage.toDouble()
            rawVoltage < 100_000 -> rawVoltage / 1000.0
            else -> rawVoltage / 1_000_000.0
        }
    }

    /**
     * Normalizes EXTRA_TEMPERATURE (tenths of °C) into °C.
     */
    fun normalizeTemperatureCelsius(rawTemperatureTenths: Int): Double? {
        if (rawTemperatureTenths == Int.MIN_VALUE || rawTemperatureTenths <= -1000) return null
        return rawTemperatureTenths / 10.0
    }

    /**
     * Normalizes BATTERY_PROPERTY_CHARGE_COUNTER (µAh) into mAh.
     */
    fun normalizeChargeCounterMah(rawChargeCounterMicroAh: Long): Double? {
        if (rawChargeCounterMicroAh <= 0L || rawChargeCounterMicroAh == Int.MIN_VALUE.toLong()) {
            return null
        }
        return rawChargeCounterMicroAh / 1000.0
    }

    fun calculatePowerWatts(voltageVolts: Double?, currentMa: Double?): Double? {
        if (voltageVolts == null || currentMa == null) return null
        return voltageVolts * (abs(currentMa) / 1000.0)
    }

    fun classifyChargerSpeed(
        status: BatteryChargeStatus,
        pluggedSource: PluggedSource,
        powerWatts: Double?
    ): ChargerSpeed {
        if (pluggedSource == PluggedSource.BATTERY ||
            status == BatteryChargeStatus.DISCHARGING ||
            status == BatteryChargeStatus.NOT_CHARGING ||
            status == BatteryChargeStatus.FULL
        ) {
            return ChargerSpeed.IDLE
        }

        if (powerWatts == null) {
            return when (pluggedSource) {
                PluggedSource.USB -> ChargerSpeed.SLOW
                PluggedSource.AC, PluggedSource.WIRELESS, PluggedSource.DOCK -> ChargerSpeed.STANDARD
                PluggedSource.BATTERY -> ChargerSpeed.IDLE
            }
        }

        return when {
            powerWatts < 7.5 -> ChargerSpeed.SLOW
            powerWatts < 18.0 -> ChargerSpeed.STANDARD
            powerWatts < 40.0 -> ChargerSpeed.FAST
            else -> ChargerSpeed.SUPER_FAST
        }
    }

    fun mapStatus(statusInt: Int): BatteryChargeStatus = when (statusInt) {
        BatteryManager.BATTERY_STATUS_CHARGING -> BatteryChargeStatus.CHARGING
        BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryChargeStatus.DISCHARGING
        BatteryManager.BATTERY_STATUS_FULL -> BatteryChargeStatus.FULL
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryChargeStatus.NOT_CHARGING
        else -> BatteryChargeStatus.UNKNOWN
    }

    fun mapPlugged(pluggedInt: Int): PluggedSource = when {
        pluggedInt == BatteryManager.BATTERY_PLUGGED_AC -> PluggedSource.AC
        pluggedInt == BatteryManager.BATTERY_PLUGGED_USB -> PluggedSource.USB
        pluggedInt == BatteryManager.BATTERY_PLUGGED_WIRELESS -> PluggedSource.WIRELESS
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            pluggedInt == BatteryManager.BATTERY_PLUGGED_DOCK -> PluggedSource.DOCK
        else -> PluggedSource.BATTERY
    }

    fun mapHealth(healthInt: Int): BatteryHealthStatus = when (healthInt) {
        BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealthStatus.GOOD
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealthStatus.OVERHEAT
        BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealthStatus.DEAD
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealthStatus.OVER_VOLTAGE
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealthStatus.UNSPECIFIED_FAILURE
        BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealthStatus.COLD
        else -> BatteryHealthStatus.UNKNOWN
    }

    fun isEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        val product = Build.PRODUCT.lowercase()
        val manufacturer = Build.MANUFACTURER.lowercase()
        val brand = Build.BRAND.lowercase()

        return fingerprint.startsWith("generic") ||
            fingerprint.startsWith("unknown") ||
            model.contains("google_sdk") ||
            model.contains("emulator") ||
            model.contains("android sdk built for") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu") ||
            product.contains("sdk") ||
            product.contains("emulator") ||
            manufacturer.contains("genymotion") ||
            (brand.startsWith("generic") && Build.DEVICE.startsWith("generic"))
    }
}

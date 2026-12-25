package com.sysora.battery.data.model

import androidx.compose.runtime.Immutable

enum class BatteryChargeStatus {
    CHARGING,
    DISCHARGING,
    FULL,
    NOT_CHARGING,
    UNKNOWN
}

enum class PluggedSource {
    AC,
    USB,
    WIRELESS,
    DOCK,
    BATTERY
}

enum class BatteryHealthStatus {
    GOOD,
    OVERHEAT,
    DEAD,
    OVER_VOLTAGE,
    UNSPECIFIED_FAILURE,
    COLD,
    UNKNOWN
}

enum class ChargerSpeed {
    IDLE,
    SLOW,
    STANDARD,
    FAST,
    SUPER_FAST
}

enum class MockScenario {
    FAST_CHARGE,
    SUPER_FAST,
    DISCHARGING,
    THERMAL_STRESS
}

@Immutable
data class BatteryTelemetry(
    val levelPercent: Int = 0,
    val status: BatteryChargeStatus = BatteryChargeStatus.UNKNOWN,
    val pluggedSource: PluggedSource = PluggedSource.BATTERY,
    val temperatureCelsius: Double? = null,
    val voltageVolts: Double? = null,
    val currentMa: Double? = null,
    val chargeCounterMah: Double? = null,
    val powerWatts: Double? = null,
    val chargerSpeed: ChargerSpeed = ChargerSpeed.IDLE,
    val healthStatus: BatteryHealthStatus = BatteryHealthStatus.UNKNOWN,
    val technology: String? = null,
    val cycleCount: Int? = null,
    val isMockData: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

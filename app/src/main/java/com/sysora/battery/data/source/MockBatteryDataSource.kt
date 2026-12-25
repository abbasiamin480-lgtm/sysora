package com.sysora.battery.data.source

import com.sysora.battery.data.model.BatteryChargeStatus
import com.sysora.battery.data.model.BatteryHealthStatus
import com.sysora.battery.data.model.BatteryTelemetry
import com.sysora.battery.data.model.MockScenario
import com.sysora.battery.data.model.PluggedSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlin.math.sin

/**
 * Generates realistic animated battery sensor telemetry for Android Emulators and Demo previews.
 */
class MockBatteryDataSource {

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeTelemetry(scenarioFlow: Flow<MockScenario>): Flow<BatteryTelemetry> =
        scenarioFlow.flatMapLatest { scenario ->
            flow {
                var tick = 0
                while (true) {
                    emit(generateSnapshot(scenario, tick))
                    tick++
                    delay(1_500L)
                }
            }
        }

    private fun generateSnapshot(scenario: MockScenario, tick: Int): BatteryTelemetry {
        val wave = sin(tick * 0.45)

        return when (scenario) {
            MockScenario.FAST_CHARGE -> {
                val level = (68 + (tick / 6) % 12).coerceAtMost(99)
                val voltage = 4.31 + wave * 0.02
                val currentMa = 6250.0 + wave * 180.0
                val watts = TelemetryNormalizer.calculatePowerWatts(voltage, currentMa)
                BatteryTelemetry(
                    levelPercent = level,
                    status = BatteryChargeStatus.CHARGING,
                    pluggedSource = PluggedSource.AC,
                    temperatureCelsius = 34.4 + wave * 0.3,
                    voltageVolts = voltage,
                    currentMa = currentMa,
                    chargeCounterMah = level * 49.5,
                    powerWatts = watts,
                    chargerSpeed = TelemetryNormalizer.classifyChargerSpeed(
                        BatteryChargeStatus.CHARGING,
                        PluggedSource.AC,
                        watts
                    ),
                    healthStatus = BatteryHealthStatus.GOOD,
                    technology = "Li-poly",
                    cycleCount = 142,
                    isMockData = true
                )
            }

            MockScenario.SUPER_FAST -> {
                val level = (42 + (tick / 4) % 25).coerceAtMost(95)
                val voltage = 4.42 + wave * 0.015
                val currentMa = 14500.0 + wave * 320.0
                val watts = TelemetryNormalizer.calculatePowerWatts(voltage, currentMa)
                BatteryTelemetry(
                    levelPercent = level,
                    status = BatteryChargeStatus.CHARGING,
                    pluggedSource = PluggedSource.AC,
                    temperatureCelsius = 38.7 + wave * 0.4,
                    voltageVolts = voltage,
                    currentMa = currentMa,
                    chargeCounterMah = level * 50.0,
                    powerWatts = watts,
                    chargerSpeed = TelemetryNormalizer.classifyChargerSpeed(
                        BatteryChargeStatus.CHARGING,
                        PluggedSource.AC,
                        watts
                    ),
                    healthStatus = BatteryHealthStatus.GOOD,
                    technology = "Li-ion",
                    cycleCount = 89,
                    isMockData = true
                )
            }

            MockScenario.DISCHARGING -> {
                val level = (81 - (tick / 10) % 15).coerceAtLeast(20)
                val voltage = 3.94 - wave * 0.015
                val currentMa = -(710.0 + wave * 95.0)
                val watts = TelemetryNormalizer.calculatePowerWatts(voltage, currentMa)
                BatteryTelemetry(
                    levelPercent = level,
                    status = BatteryChargeStatus.DISCHARGING,
                    pluggedSource = PluggedSource.BATTERY,
                    temperatureCelsius = 29.6 + wave * 0.25,
                    voltageVolts = voltage,
                    currentMa = currentMa,
                    chargeCounterMah = level * 48.2,
                    powerWatts = watts,
                    chargerSpeed = TelemetryNormalizer.classifyChargerSpeed(
                        BatteryChargeStatus.DISCHARGING,
                        PluggedSource.BATTERY,
                        watts
                    ),
                    healthStatus = BatteryHealthStatus.GOOD,
                    technology = "Li-ion",
                    cycleCount = 142,
                    isMockData = true
                )
            }

            MockScenario.THERMAL_STRESS -> {
                val level = 54 + (tick / 12) % 5
                val voltage = 4.18 + wave * 0.01
                val currentMa = 2650.0 + wave * 110.0
                val watts = TelemetryNormalizer.calculatePowerWatts(voltage, currentMa)
                BatteryTelemetry(
                    levelPercent = level,
                    status = BatteryChargeStatus.CHARGING,
                    pluggedSource = PluggedSource.WIRELESS,
                    temperatureCelsius = 44.3 + wave * 0.35,
                    voltageVolts = voltage,
                    currentMa = currentMa,
                    chargeCounterMah = level * 47.8,
                    powerWatts = watts,
                    chargerSpeed = TelemetryNormalizer.classifyChargerSpeed(
                        BatteryChargeStatus.CHARGING,
                        PluggedSource.WIRELESS,
                        watts
                    ),
                    healthStatus = BatteryHealthStatus.OVERHEAT,
                    technology = "Li-poly",
                    cycleCount = 318,
                    isMockData = true
                )
            }
        }
    }
}

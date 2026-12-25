package com.sysora.battery.data.repository

import com.sysora.battery.data.model.BatteryTelemetry
import com.sysora.battery.data.source.MockBatteryDataSource
import com.sysora.battery.data.source.SystemBatteryDataSource
import com.sysora.battery.data.source.TelemetryNormalizer
import com.sysora.battery.monitor.BatteryAlertManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

interface BatteryRepository {
    val telemetry: StateFlow<BatteryTelemetry>
}

class DefaultBatteryRepository(
    private val systemBatteryDataSource: SystemBatteryDataSource,
    private val mockBatteryDataSource: MockBatteryDataSource,
    private val settingsRepository: SettingsRepository,
    private val alertManager: BatteryAlertManager? = null,
    applicationScope: CoroutineScope
) : BatteryRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rawTelemetry = settingsRepository.preferences
        .map { it.isMockModeEnabled }
        .distinctUntilChanged()
        .flatMapLatest { isMockEnabled ->
            if (isMockEnabled) {
                mockBatteryDataSource.observeTelemetry(
                    settingsRepository.preferences.map { it.mockScenario }.distinctUntilChanged()
                )
            } else {
                systemBatteryDataSource.observeTelemetry()
            }
        }

    override val telemetry: StateFlow<BatteryTelemetry> = combine(
        rawTelemetry,
        settingsRepository.preferences
    ) { snapshot, prefs ->
        val scaled = if (prefs.isDualCellBattery && !snapshot.isMockData) {
            val scaledCurrent = snapshot.currentMa?.times(2.0)
            val scaledCounter = snapshot.chargeCounterMah?.times(2.0)
            val scaledWatts = TelemetryNormalizer.calculatePowerWatts(snapshot.voltageVolts, scaledCurrent)
            val scaledSpeed = TelemetryNormalizer.classifyChargerSpeed(
                status = snapshot.status,
                pluggedSource = snapshot.pluggedSource,
                powerWatts = scaledWatts
            )
            snapshot.copy(
                currentMa = scaledCurrent,
                chargeCounterMah = scaledCounter,
                powerWatts = scaledWatts,
                chargerSpeed = scaledSpeed
            )
        } else {
            snapshot
        }
        scaled to prefs
    }
        .onEach { (telemetry, prefs) ->
            alertManager?.evaluateAndNotify(telemetry, prefs)
        }
        .map { (telemetry, _) -> telemetry }
        .stateIn(
            scope = applicationScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
            initialValue = BatteryTelemetry()
        )
}

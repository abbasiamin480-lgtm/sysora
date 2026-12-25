package com.sysora.battery.ui.dashboard

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sysora.battery.data.model.BatteryTelemetry
import com.sysora.battery.data.model.MockScenario
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.data.repository.BatteryRepository
import com.sysora.battery.data.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@Immutable
data class DashboardUiState(
    val telemetry: BatteryTelemetry = BatteryTelemetry(),
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val isMockModeEnabled: Boolean = false,
    val mockScenario: MockScenario = MockScenario.FAST_CHARGE,
    val isEmulatorDevice: Boolean = false
)

class DashboardViewModel(
    batteryRepository: BatteryRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = combine(
        batteryRepository.telemetry,
        settingsRepository.preferences
    ) { telemetry, prefs ->
        DashboardUiState(
            telemetry = telemetry,
            temperatureUnit = prefs.temperatureUnit,
            isMockModeEnabled = prefs.isMockModeEnabled,
            mockScenario = prefs.mockScenario,
            isEmulatorDevice = prefs.isEmulatorDevice
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
        initialValue = DashboardUiState()
    )

    companion object {
        fun factory(
            batteryRepository: BatteryRepository,
            settingsRepository: SettingsRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(batteryRepository, settingsRepository) as T
            }
        }
    }
}

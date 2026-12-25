package com.sysora.battery.ui.optimizer

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sysora.battery.data.repository.BatteryRepository
import com.sysora.battery.data.repository.OptimizerRepository
import com.sysora.battery.data.repository.SettingsRepository
import com.sysora.battery.optimizer.OptimizationScanResult
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class OptimizerUiState(
    val scanResult: OptimizationScanResult = OptimizationScanResult(),
    val isMockModeEnabled: Boolean = false,
    val temperatureCelsius: Double? = null
)

class OptimizerViewModel(
    private val optimizerRepository: OptimizerRepository,
    private val batteryRepository: BatteryRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<OptimizerUiState> = combine(
        optimizerRepository.scanResult,
        batteryRepository.telemetry,
        settingsRepository.preferences
    ) { scan, telemetry, prefs ->
        OptimizerUiState(
            scanResult = scan,
            isMockModeEnabled = prefs.isMockModeEnabled,
            temperatureCelsius = telemetry.temperatureCelsius
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
        initialValue = OptimizerUiState()
    )

    fun refreshScan() {
        viewModelScope.launch {
            val prefs = settingsRepository.preferences.value
            val temp = batteryRepository.telemetry.value.temperatureCelsius
            optimizerRepository.refreshScan(isMockMode = prefs.isMockModeEnabled, tempCelsius = temp)
        }
    }

    fun optimizeNow() {
        viewModelScope.launch {
            val prefs = settingsRepository.preferences.value
            val temp = batteryRepository.telemetry.value.temperatureCelsius
            optimizerRepository.runOptimizeNow(isMockMode = prefs.isMockModeEnabled, tempCelsius = temp)
        }
    }

    companion object {
        fun factory(
            optimizerRepository: OptimizerRepository,
            batteryRepository: BatteryRepository,
            settingsRepository: SettingsRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return OptimizerViewModel(
                    optimizerRepository = optimizerRepository,
                    batteryRepository = batteryRepository,
                    settingsRepository = settingsRepository
                ) as T
            }
        }
    }
}

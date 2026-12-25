package com.sysora.battery.ui.hub

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sysora.battery.analytics.BatteryHealthAnalysis
import com.sysora.battery.analytics.BatteryHealthEngine
import com.sysora.battery.data.model.BatteryTelemetry
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.data.model.UserPreferences
import com.sysora.battery.data.repository.BatteryRepository
import com.sysora.battery.data.repository.HistoryRepository
import com.sysora.battery.data.repository.OptimizerRepository
import com.sysora.battery.data.repository.SettingsRepository
import com.sysora.battery.optimizer.OptimizationScanResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class HubUiState(
    val telemetry: BatteryTelemetry = BatteryTelemetry(),
    val optimization: OptimizationScanResult = OptimizationScanResult(),
    val healthAnalysis: BatteryHealthAnalysis = BatteryHealthAnalysis(
        designCapacityMah = UserPreferences.DEFAULT_DESIGN_CAPACITY_MAH,
        isDualCellApplied = false,
        estimatedCapacityMah = null,
        estimatedHealthPercent = null,
        validCalibrationSessions = 0,
        targetCalibrationSessions = BatteryHealthEngine.TARGET_CALIBRATION_SESSIONS,
        historySpanDays = 0,
        confidenceLevel = com.sysora.battery.analytics.ConfidenceLevel.UNCALIBRATED,
        avgDailyChargeCycles = null,
        avgChargingTempCelsius = null,
        highChargeEndSharePercent = null,
        highTempSessionsCount = 0,
        trendPoints = emptyList(),
        lifespanPrediction = null
    ),
    val avgScreenOnDrainPerHour: Double? = null,
    val avgScreenOffDrainPerHour: Double? = null,
    val totalSessionsCount: Int = 0,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val isMockModeEnabled: Boolean = false
)

class HubViewModel(
    private val batteryRepository: BatteryRepository,
    private val optimizerRepository: OptimizerRepository,
    historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<HubUiState> = combine(
        batteryRepository.telemetry,
        optimizerRepository.scanResult,
        historyRepository.observeHistory(days = 30L),
        settingsRepository.preferences
    ) { telemetry, optimization, history, prefs ->
        val analysis = runCatching {
            BatteryHealthEngine.analyze(
                chargeSessions = history.chargeSessions,
                dischargeSessions = history.dischargeSessions,
                dailySummaries = history.dailySummaries,
                designCapacityMah = prefs.effectiveDesignCapacityMah,
                isDualCellBattery = prefs.isDualCellBattery
            )
        }.getOrElse { HubUiState().healthAnalysis }

        HubUiState(
            telemetry = telemetry,
            optimization = optimization,
            healthAnalysis = analysis,
            avgScreenOnDrainPerHour = history.avgScreenOnDrainPerHour,
            avgScreenOffDrainPerHour = history.avgScreenOffDrainPerHour,
            totalSessionsCount = history.chargeSessions.size + history.dischargeSessions.size,
            temperatureUnit = prefs.temperatureUnit,
            isMockModeEnabled = prefs.isMockModeEnabled
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
            initialValue = HubUiState()
        )

    fun refreshOptimizationScan() {
        viewModelScope.launch {
            val prefs = settingsRepository.preferences.value
            val temp = batteryRepository.telemetry.value.temperatureCelsius
            optimizerRepository.refreshScan(isMockMode = prefs.isMockModeEnabled, tempCelsius = temp)
        }
    }

    companion object {
        fun factory(
            batteryRepository: BatteryRepository,
            optimizerRepository: OptimizerRepository,
            historyRepository: HistoryRepository,
            settingsRepository: SettingsRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HubViewModel(
                    batteryRepository = batteryRepository,
                    optimizerRepository = optimizerRepository,
                    historyRepository = historyRepository,
                    settingsRepository = settingsRepository
                ) as T
            }
        }
    }
}

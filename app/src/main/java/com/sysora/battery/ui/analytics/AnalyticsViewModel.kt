package com.sysora.battery.ui.analytics

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sysora.battery.analytics.BatteryHealthAnalysis
import com.sysora.battery.analytics.BatteryHealthEngine
import com.sysora.battery.analytics.BatteryRecommendation
import com.sysora.battery.analytics.ConfidenceLevel
import com.sysora.battery.analytics.RecommendationEngine
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.data.model.UserPreferences
import com.sysora.battery.data.repository.HistoryRepository
import com.sysora.battery.data.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class AnalyticsUiState(
    val analysis: BatteryHealthAnalysis = BatteryHealthAnalysis(
        designCapacityMah = UserPreferences.DEFAULT_DESIGN_CAPACITY_MAH,
        isDualCellApplied = false,
        estimatedCapacityMah = null,
        estimatedHealthPercent = null,
        validCalibrationSessions = 0,
        targetCalibrationSessions = BatteryHealthEngine.TARGET_CALIBRATION_SESSIONS,
        historySpanDays = 0,
        confidenceLevel = ConfidenceLevel.UNCALIBRATED,
        avgDailyChargeCycles = null,
        avgChargingTempCelsius = null,
        highChargeEndSharePercent = null,
        highTempSessionsCount = 0,
        trendPoints = emptyList(),
        lifespanPrediction = null
    ),
    val recommendations: List<BatteryRecommendation> = emptyList(),
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val isManualDesignCapacity: Boolean = false
)

class AnalyticsViewModel(
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<AnalyticsUiState> = combine(
        historyRepository.observeHistory(days = 30L),
        settingsRepository.preferences
    ) { history, prefs ->
        val analysis = runCatching {
            BatteryHealthEngine.analyze(
                chargeSessions = history.chargeSessions,
                dischargeSessions = history.dischargeSessions,
                dailySummaries = history.dailySummaries,
                designCapacityMah = prefs.effectiveDesignCapacityMah,
                isDualCellBattery = prefs.isDualCellBattery
            )
        }.getOrElse { AnalyticsUiState().analysis }

        val recommendations = runCatching {
            RecommendationEngine.generate(
                history = history,
                analysis = analysis,
                preferences = prefs
            )
        }.getOrDefault(emptyList())

        AnalyticsUiState(
            analysis = analysis,
            recommendations = recommendations,
            temperatureUnit = prefs.temperatureUnit,
            isManualDesignCapacity = prefs.isManualDesignCapacity
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
            initialValue = AnalyticsUiState()
        )

    fun loadSampleHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { historyRepository.seedSampleHistory() }
        }
    }

    fun enableChargeLimit80Alarm() {
        viewModelScope.launch {
            runCatching {
                settingsRepository.setChargeLimitPercent(80)
                settingsRepository.setChargeLimitAlertEnabled(true)
            }
        }
    }

    companion object {
        fun factory(
            historyRepository: HistoryRepository,
            settingsRepository: SettingsRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AnalyticsViewModel(historyRepository, settingsRepository) as T
            }
        }
    }
}

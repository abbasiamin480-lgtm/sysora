package com.sysora.battery.ui.settings

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sysora.battery.data.export.BatteryReportExporter
import com.sysora.battery.data.model.AppLanguage
import com.sysora.battery.data.model.AppThemeMode
import com.sysora.battery.data.model.MockScenario
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.data.model.UserPreferences
import com.sysora.battery.data.repository.HistoryRepository
import com.sysora.battery.data.repository.SettingsRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val historyRepository: HistoryRepository,
    private val reportExporter: BatteryReportExporter
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = settingsRepository.preferences

    fun setMockModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setMockModeEnabled(enabled)
        }
    }

    fun setMockScenario(scenario: MockScenario) {
        viewModelScope.launch {
            settingsRepository.setMockScenario(scenario)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
        }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch {
            settingsRepository.setTemperatureUnit(unit)
        }
    }

    fun setDesignCapacityMah(capacityMah: Int?) {
        viewModelScope.launch {
            settingsRepository.setDesignCapacityMah(capacityMah)
        }
    }

    fun setDualCellBattery(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDualCellBattery(enabled)
        }
    }

    fun setChargeLimitAlertEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setChargeLimitAlertEnabled(enabled)
        }
    }

    fun setChargeLimitPercent(percent: Int) {
        viewModelScope.launch {
            settingsRepository.setChargeLimitPercent(percent)
        }
    }

    fun setHighTempAlertEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setHighTempAlertEnabled(enabled)
        }
    }

    fun setHighTempThresholdCelsius(thresholdCelsius: Double) {
        viewModelScope.launch {
            settingsRepository.setHighTempThresholdCelsius(thresholdCelsius)
        }
    }

    fun setHasCompletedOnboarding(completed: Boolean) {
        viewModelScope.launch {
            runCatching { settingsRepository.setHasCompletedOnboarding(completed) }
        }
    }

    fun exportReport(onShareIntentReady: (Intent) -> Unit) {
        viewModelScope.launch {
            runCatching { reportExporter.createShareIntent() }
                .onSuccess { intent -> onShareIntentReady(intent) }
        }
    }

    fun resetAllHistory() {
        viewModelScope.launch {
            runCatching { historyRepository.clearHistory() }
        }
    }

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            historyRepository: HistoryRepository,
            reportExporter: BatteryReportExporter
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(
                        settingsRepository = settingsRepository,
                        historyRepository = historyRepository,
                        reportExporter = reportExporter
                    ) as T
                }
            }
    }
}

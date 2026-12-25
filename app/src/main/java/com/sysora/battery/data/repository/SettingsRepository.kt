package com.sysora.battery.data.repository

import com.sysora.battery.data.model.AppLanguage
import com.sysora.battery.data.model.AppThemeMode
import com.sysora.battery.data.model.MockScenario
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.data.model.UserPreferences
import com.sysora.battery.data.source.AppPreferencesDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn

interface SettingsRepository {
    val preferences: StateFlow<UserPreferences>
    suspend fun awaitLoaded()
    suspend fun setMockModeEnabled(enabled: Boolean)
    suspend fun setMockScenario(scenario: MockScenario)
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setTemperatureUnit(unit: TemperatureUnit)
    suspend fun setDesignCapacityMah(capacityMah: Int?)
    suspend fun setDualCellBattery(enabled: Boolean)
    suspend fun setChargeLimitAlertEnabled(enabled: Boolean)
    suspend fun setChargeLimitPercent(percent: Int)
    suspend fun setHighTempAlertEnabled(enabled: Boolean)
    suspend fun setHighTempThresholdCelsius(thresholdCelsius: Double)
    suspend fun setHasCompletedOnboarding(completed: Boolean)
}

class DefaultSettingsRepository(
    private val preferencesDataSource: AppPreferencesDataSource,
    applicationScope: CoroutineScope
) : SettingsRepository {

    override val preferences: StateFlow<UserPreferences> = preferencesDataSource.preferences
        .stateIn(
            scope = applicationScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferences()
        )

    override suspend fun awaitLoaded() {
        preferencesDataSource.preferences.first()
    }

    override suspend fun setMockModeEnabled(enabled: Boolean) {
        preferencesDataSource.setMockModeEnabled(enabled)
    }

    override suspend fun setMockScenario(scenario: MockScenario) {
        preferencesDataSource.setMockScenario(scenario)
    }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        preferencesDataSource.setThemeMode(mode)
    }

    override suspend fun setLanguage(language: AppLanguage) {
        preferencesDataSource.setLanguage(language)
    }

    override suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        preferencesDataSource.setTemperatureUnit(unit)
    }

    override suspend fun setDesignCapacityMah(capacityMah: Int?) {
        preferencesDataSource.setDesignCapacityMah(capacityMah)
    }

    override suspend fun setDualCellBattery(enabled: Boolean) {
        preferencesDataSource.setDualCellBattery(enabled)
    }

    override suspend fun setChargeLimitAlertEnabled(enabled: Boolean) {
        preferencesDataSource.setChargeLimitAlertEnabled(enabled)
    }

    override suspend fun setChargeLimitPercent(percent: Int) {
        preferencesDataSource.setChargeLimitPercent(percent)
    }

    override suspend fun setHighTempAlertEnabled(enabled: Boolean) {
        preferencesDataSource.setHighTempAlertEnabled(enabled)
    }

    override suspend fun setHighTempThresholdCelsius(thresholdCelsius: Double) {
        preferencesDataSource.setHighTempThresholdCelsius(thresholdCelsius)
    }

    override suspend fun setHasCompletedOnboarding(completed: Boolean) {
        preferencesDataSource.setHasCompletedOnboarding(completed)
    }
}

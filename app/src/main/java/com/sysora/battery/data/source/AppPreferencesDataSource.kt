package com.sysora.battery.data.source

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sysora.battery.data.model.AppLanguage
import com.sysora.battery.data.model.AppThemeMode
import com.sysora.battery.data.model.MockScenario
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.data.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sysora_settings")

class AppPreferencesDataSource(private val context: Context) {

    private val isEmulator: Boolean by lazy { TelemetryNormalizer.isEmulator() }

    private val detectedCapacityFlow: Flow<Int?> = flow {
        emit(DesignCapacityDetector.detectDesignCapacityMah(context))
    }.flowOn(Dispatchers.IO)

    val preferences: Flow<UserPreferences> = combine(
        context.dataStore.data,
        detectedCapacityFlow
    ) { prefs, detectedCapacity ->
        UserPreferences(
            isMockModeEnabled = prefs[KEY_MOCK_MODE] ?: isEmulator,
            mockScenario = prefs[KEY_MOCK_SCENARIO]?.let { name ->
                runCatching { MockScenario.valueOf(name) }.getOrNull()
            } ?: MockScenario.FAST_CHARGE,
            themeMode = prefs[KEY_THEME_MODE]?.let { name ->
                runCatching { AppThemeMode.valueOf(name) }.getOrNull()
            } ?: AppThemeMode.SYSTEM,
            language = prefs[KEY_LANGUAGE]?.let { tag ->
                AppLanguage.entries.firstOrNull { it.tag == tag }
            } ?: AppLanguage.ENGLISH,
            temperatureUnit = prefs[KEY_TEMP_UNIT]?.let { name ->
                runCatching { TemperatureUnit.valueOf(name) }.getOrNull()
            } ?: TemperatureUnit.CELSIUS,
            isEmulatorDevice = isEmulator,
            designCapacityMah = prefs[KEY_DESIGN_CAPACITY_MAH]?.takeIf { it in 800..20_000 },
            detectedDesignCapacityMah = detectedCapacity,
            isDualCellBattery = prefs[KEY_DUAL_CELL_BATTERY] ?: false,
            chargeLimitAlertEnabled = prefs[KEY_CHARGE_LIMIT_ENABLED] ?: false,
            chargeLimitPercent = (prefs[KEY_CHARGE_LIMIT_PCT]
                ?: UserPreferences.DEFAULT_CHARGE_LIMIT_PERCENT).coerceIn(60, 100),
            highTempAlertEnabled = prefs[KEY_HIGH_TEMP_ALERT_ENABLED] ?: true,
            highTempThresholdCelsius = (prefs[KEY_HIGH_TEMP_THRESHOLD_C]
                ?: UserPreferences.DEFAULT_HIGH_TEMP_THRESHOLD_C).coerceIn(35.0, 55.0),
            hasCompletedOnboarding = prefs[KEY_ONBOARDING_DONE] ?: false
        )
    }

    suspend fun setMockModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_MOCK_MODE] = enabled }
    }

    suspend fun setMockScenario(scenario: MockScenario) {
        context.dataStore.edit { it[KEY_MOCK_SCENARIO] = scenario.name }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[KEY_LANGUAGE] = language.tag }
    }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        context.dataStore.edit { it[KEY_TEMP_UNIT] = unit.name }
    }

    suspend fun setDesignCapacityMah(capacityMah: Int?) {
        context.dataStore.edit { prefs ->
            if (capacityMah == null) {
                prefs.remove(KEY_DESIGN_CAPACITY_MAH)
            } else {
                prefs[KEY_DESIGN_CAPACITY_MAH] = capacityMah.coerceIn(800, 20_000)
            }
        }
    }

    suspend fun setDualCellBattery(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DUAL_CELL_BATTERY] = enabled }
    }

    suspend fun setChargeLimitAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_CHARGE_LIMIT_ENABLED] = enabled }
    }

    suspend fun setChargeLimitPercent(percent: Int) {
        context.dataStore.edit { it[KEY_CHARGE_LIMIT_PCT] = percent.coerceIn(60, 100) }
    }

    suspend fun setHighTempAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HIGH_TEMP_ALERT_ENABLED] = enabled }
    }

    suspend fun setHighTempThresholdCelsius(thresholdCelsius: Double) {
        context.dataStore.edit {
            it[KEY_HIGH_TEMP_THRESHOLD_C] = thresholdCelsius.coerceIn(35.0, 55.0)
        }
    }

    suspend fun setHasCompletedOnboarding(completed: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = completed }
    }

    private companion object {
        val KEY_MOCK_MODE = booleanPreferencesKey("mock_mode_enabled")
        val KEY_MOCK_SCENARIO = stringPreferencesKey("mock_scenario")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_TEMP_UNIT = stringPreferencesKey("temperature_unit")
        val KEY_DESIGN_CAPACITY_MAH = intPreferencesKey("design_capacity_mah")
        val KEY_DUAL_CELL_BATTERY = booleanPreferencesKey("dual_cell_battery")
        val KEY_CHARGE_LIMIT_ENABLED = booleanPreferencesKey("charge_limit_alert_enabled")
        val KEY_CHARGE_LIMIT_PCT = intPreferencesKey("charge_limit_percent")
        val KEY_HIGH_TEMP_ALERT_ENABLED = booleanPreferencesKey("high_temp_alert_enabled")
        val KEY_HIGH_TEMP_THRESHOLD_C = doublePreferencesKey("high_temp_threshold_celsius")
        val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
    }
}

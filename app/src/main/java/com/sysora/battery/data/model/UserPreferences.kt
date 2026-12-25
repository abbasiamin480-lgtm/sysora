package com.sysora.battery.data.model

import androidx.compose.runtime.Immutable

enum class AppThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

enum class AppLanguage(val tag: String) {
    ENGLISH("en"),
    PERSIAN("fa")
}

enum class TemperatureUnit {
    CELSIUS,
    FAHRENHEIT
}

@Immutable
data class UserPreferences(
    val isMockModeEnabled: Boolean = false,
    val mockScenario: MockScenario = MockScenario.FAST_CHARGE,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val isEmulatorDevice: Boolean = false,
    val designCapacityMah: Int? = null,
    val detectedDesignCapacityMah: Int? = null,
    val isDualCellBattery: Boolean = false,
    val chargeLimitAlertEnabled: Boolean = false,
    val chargeLimitPercent: Int = DEFAULT_CHARGE_LIMIT_PERCENT,
    val highTempAlertEnabled: Boolean = true,
    val highTempThresholdCelsius: Double = DEFAULT_HIGH_TEMP_THRESHOLD_C,
    val hasCompletedOnboarding: Boolean = false
) {
    val effectiveDesignCapacityMah: Int
        get() = designCapacityMah ?: detectedDesignCapacityMah ?: DEFAULT_DESIGN_CAPACITY_MAH

    val isManualDesignCapacity: Boolean
        get() = designCapacityMah != null

    companion object {
        const val DEFAULT_DESIGN_CAPACITY_MAH = 5000
        const val DEFAULT_CHARGE_LIMIT_PERCENT = 80
        const val DEFAULT_HIGH_TEMP_THRESHOLD_C = 42.0
    }
}

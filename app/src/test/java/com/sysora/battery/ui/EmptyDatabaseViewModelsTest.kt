package com.sysora.battery.ui

import com.sysora.battery.data.model.AppLanguage
import com.sysora.battery.data.model.AppThemeMode
import com.sysora.battery.data.model.BatteryTelemetry
import com.sysora.battery.data.model.MockScenario
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.data.model.UserPreferences
import com.sysora.battery.data.repository.BatteryRepository
import com.sysora.battery.data.repository.HistoryData
import com.sysora.battery.data.repository.HistoryRepository
import com.sysora.battery.data.repository.OptimizerRepository
import com.sysora.battery.data.repository.SettingsRepository
import com.sysora.battery.optimizer.OptimizationScanResult
import com.sysora.battery.ui.analytics.AnalyticsViewModel
import com.sysora.battery.ui.dashboard.DashboardViewModel
import com.sysora.battery.ui.history.HistoryViewModel
import com.sysora.battery.ui.hub.HubViewModel
import com.sysora.battery.ui.optimizer.OptimizerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EmptyDatabaseViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `all ViewModels emit safe default states with empty database`() = runTest {
        val batteryRepo = object : BatteryRepository {
            override val telemetry: StateFlow<BatteryTelemetry> = MutableStateFlow(BatteryTelemetry())
        }
        val historyRepo = object : HistoryRepository {
            override fun observeHistory(days: Long): Flow<HistoryData> = flowOf(HistoryData())
            override suspend fun seedSampleHistory() = Unit
            override suspend fun clearHistory() = Unit
        }
        val optimizerRepo = object : OptimizerRepository {
            override val scanResult: StateFlow<OptimizationScanResult> =
                MutableStateFlow(OptimizationScanResult())
            override suspend fun refreshScan(isMockMode: Boolean, tempCelsius: Double?) = Unit
            override suspend fun runOptimizeNow(isMockMode: Boolean, tempCelsius: Double?) = Unit
        }
        val settingsRepo = object : SettingsRepository {
            override val preferences: StateFlow<UserPreferences> = MutableStateFlow(UserPreferences())
            override suspend fun awaitLoaded() = Unit
            override suspend fun setMockModeEnabled(enabled: Boolean) = Unit
            override suspend fun setMockScenario(scenario: MockScenario) = Unit
            override suspend fun setThemeMode(mode: AppThemeMode) = Unit
            override suspend fun setLanguage(language: AppLanguage) = Unit
            override suspend fun setTemperatureUnit(unit: TemperatureUnit) = Unit
            override suspend fun setDesignCapacityMah(capacityMah: Int?) = Unit
            override suspend fun setDualCellBattery(enabled: Boolean) = Unit
            override suspend fun setChargeLimitAlertEnabled(enabled: Boolean) = Unit
            override suspend fun setChargeLimitPercent(percent: Int) = Unit
            override suspend fun setHighTempAlertEnabled(enabled: Boolean) = Unit
            override suspend fun setHighTempThresholdCelsius(thresholdCelsius: Double) = Unit
            override suspend fun setHasCompletedOnboarding(completed: Boolean) = Unit
        }

        val dashboardVm = DashboardViewModel(batteryRepo, settingsRepo)
        val historyVm = HistoryViewModel(historyRepo, settingsRepo)
        val analyticsVm = AnalyticsViewModel(historyRepo, settingsRepo)
        val hubVm = HubViewModel(batteryRepo, optimizerRepo, historyRepo, settingsRepo)
        val optimizerVm = OptimizerViewModel(optimizerRepo, batteryRepo, settingsRepo)

        val analyticsState = analyticsVm.uiState.first()
        assertNull(analyticsState.analysis.estimatedHealthPercent)
        assertTrue(analyticsState.analysis.trendPoints.isEmpty())
        assertTrue(analyticsState.recommendations.isEmpty())

        val historyState = historyVm.uiState.first()
        assertTrue(historyState.timelineItems.isEmpty())
        assertNull(historyState.avgScreenOnDrainPerHour)

        val hubState = hubVm.uiState.first()
        assertEquals(0, hubState.totalSessionsCount)
        assertEquals(100, hubState.optimization.scorePercent)

        val optState = optimizerVm.uiState.first()
        assertEquals(100, optState.scanResult.scorePercent)
        assertEquals(0, dashboardVm.uiState.first().telemetry.levelPercent)
    }
}

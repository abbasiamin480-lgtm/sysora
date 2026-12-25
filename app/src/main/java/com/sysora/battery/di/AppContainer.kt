package com.sysora.battery.di

import android.content.Context
import androidx.room.Room
import com.sysora.battery.data.export.BatteryReportExporter
import com.sysora.battery.data.local.SysoraDatabase
import com.sysora.battery.data.repository.BatteryRepository
import com.sysora.battery.data.repository.DefaultBatteryRepository
import com.sysora.battery.data.repository.DefaultHistoryRepository
import com.sysora.battery.data.repository.DefaultOptimizerRepository
import com.sysora.battery.data.repository.DefaultSettingsRepository
import com.sysora.battery.data.repository.HistoryRepository
import com.sysora.battery.data.repository.OptimizerRepository
import com.sysora.battery.data.repository.SettingsRepository
import com.sysora.battery.data.source.AppPreferencesDataSource
import com.sysora.battery.data.source.MockBatteryDataSource
import com.sysora.battery.data.source.SystemBatteryDataSource
import com.sysora.battery.monitor.BatteryAlertManager
import com.sysora.battery.monitor.BatterySessionTracker
import com.sysora.battery.monitor.SessionStateStore
import com.sysora.battery.optimizer.AppScannerDataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: SysoraDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            SysoraDatabase::class.java,
            SysoraDatabase.DATABASE_NAME
        )
            .addMigrations(SysoraDatabase.MIGRATION_1_2)
            .build()
    }

    private val preferencesDataSource by lazy {
        AppPreferencesDataSource(appContext)
    }

    val systemBatteryDataSource by lazy {
        SystemBatteryDataSource(appContext)
    }

    private val mockBatteryDataSource by lazy {
        MockBatteryDataSource()
    }

    val sessionStateStore by lazy {
        SessionStateStore(appContext)
    }

    val settingsRepository: SettingsRepository by lazy {
        DefaultSettingsRepository(
            preferencesDataSource = preferencesDataSource,
            applicationScope = applicationScope
        )
    }

    val batteryAlertManager by lazy {
        BatteryAlertManager(
            context = appContext,
            stateStore = sessionStateStore
        )
    }

    val batterySessionTracker by lazy {
        BatterySessionTracker(
            sessionDao = database.batterySessionDao(),
            stateStore = sessionStateStore,
            alertManager = batteryAlertManager,
            settingsRepository = settingsRepository
        )
    }

    val batteryRepository: BatteryRepository by lazy {
        DefaultBatteryRepository(
            systemBatteryDataSource = systemBatteryDataSource,
            mockBatteryDataSource = mockBatteryDataSource,
            settingsRepository = settingsRepository,
            alertManager = batteryAlertManager,
            applicationScope = applicationScope
        )
    }

    val historyRepository: HistoryRepository by lazy {
        DefaultHistoryRepository(
            sessionDao = database.batterySessionDao(),
            stateStore = sessionStateStore
        )
    }

    val batteryReportExporter by lazy {
        BatteryReportExporter(
            context = appContext,
            historyRepository = historyRepository,
            settingsRepository = settingsRepository
        )
    }

    private val appScannerDataSource by lazy {
        AppScannerDataSource(appContext)
    }

    val optimizerRepository: OptimizerRepository by lazy {
        DefaultOptimizerRepository(scannerDataSource = appScannerDataSource)
    }
}

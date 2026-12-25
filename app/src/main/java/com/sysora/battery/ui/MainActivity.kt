package com.sysora.battery.ui

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sysora.battery.SysoraApplication
import com.sysora.battery.data.model.AppLanguage
import com.sysora.battery.data.model.UserPreferences
import com.sysora.battery.di.AppContainer
import com.sysora.battery.ui.analytics.AnalyticsScreen
import com.sysora.battery.ui.analytics.AnalyticsViewModel
import com.sysora.battery.ui.dashboard.DashboardScreen
import com.sysora.battery.ui.dashboard.DashboardViewModel
import com.sysora.battery.ui.history.HistoryScreen
import com.sysora.battery.ui.history.HistoryViewModel
import com.sysora.battery.ui.navigation.SysoraNavDestination
import com.sysora.battery.ui.settings.SettingsScreen
import com.sysora.battery.ui.settings.SettingsViewModel
import com.sysora.battery.ui.splash.SysoraSplashOverlay
import com.sysora.battery.ui.theme.SysoraTheme
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as SysoraApplication).container
        var isReady = false
        lifecycleScope.launch {
            appContainer.settingsRepository.awaitLoaded()
            isReady = true
        }
        splashScreen.setKeepOnScreenCondition { !isReady }

        setContent {
            SysoraRoot(container = appContainer)
        }
    }
}

@Composable
private fun SysoraRoot(container: AppContainer) {
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.factory(
            settingsRepository = container.settingsRepository,
            historyRepository = container.historyRepository,
            reportExporter = container.batteryReportExporter
        )
    )
    val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()

    val localizedContext = rememberLocalizedContext(
        baseContext = LocalContext.current,
        language = preferences.language
    )
    val layoutDirection = if (preferences.language == AppLanguage.PERSIAN) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    var showSplashOverlay by rememberSaveable { mutableStateOf(true) }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        LocalLayoutDirection provides layoutDirection
    ) {
        SysoraTheme(themeMode = preferences.themeMode) {
            Box(modifier = Modifier.fillMaxSize()) {
                SysoraMainScaffold(
                    container = container,
                    preferences = preferences,
                    settingsViewModel = settingsViewModel
                )

                if (showSplashOverlay) {
                    SysoraSplashOverlay(
                        onFinished = { showSplashOverlay = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun SysoraMainScaffold(
    container: AppContainer,
    preferences: UserPreferences,
    settingsViewModel: SettingsViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: SysoraNavDestination.DASHBOARD.route

    val dashboardViewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModel.factory(
            batteryRepository = container.batteryRepository,
            settingsRepository = container.settingsRepository
        )
    )
    val dashboardUiState by dashboardViewModel.uiState.collectAsStateWithLifecycle()

    val historyViewModel: HistoryViewModel = viewModel(
        factory = HistoryViewModel.factory(
            historyRepository = container.historyRepository,
            settingsRepository = container.settingsRepository
        )
    )
    val historyUiState by historyViewModel.uiState.collectAsStateWithLifecycle()

    val analyticsViewModel: AnalyticsViewModel = viewModel(
        factory = AnalyticsViewModel.factory(
            historyRepository = container.historyRepository,
            settingsRepository = container.settingsRepository
        )
    )
    val analyticsUiState by analyticsViewModel.uiState.collectAsStateWithLifecycle()

    val navigateTo: (SysoraNavDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                SysoraNavDestination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateTo(destination) },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = stringResource(destination.labelRes)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(destination.labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = SysoraNavDestination.DASHBOARD.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(SysoraNavDestination.DASHBOARD.route) {
                DashboardScreen(
                    uiState = dashboardUiState,
                    onOpenSettings = { navigateTo(SysoraNavDestination.SETTINGS) }
                )
            }
            composable(SysoraNavDestination.HISTORY.route) {
                HistoryScreen(
                    uiState = historyUiState,
                    onSelectFilter = historyViewModel::setFilter,
                    onLoadSampleHistory = historyViewModel::loadSampleHistory,
                    onClearHistory = historyViewModel::clearHistory
                )
            }
            composable(SysoraNavDestination.ANALYTICS.route) {
                AnalyticsScreen(
                    uiState = analyticsUiState,
                    onOpenSettings = { navigateTo(SysoraNavDestination.SETTINGS) },
                    onLoadSampleHistory = analyticsViewModel::loadSampleHistory,
                    onEnable80Alarm = analyticsViewModel::enableChargeLimit80Alarm
                )
            }
            composable(SysoraNavDestination.SETTINGS.route) {
                val activityContext = LocalContext.current
                SettingsScreen(
                    preferences = preferences,
                    onToggleMockMode = settingsViewModel::setMockModeEnabled,
                    onSelectMockScenario = settingsViewModel::setMockScenario,
                    onSetDesignCapacity = settingsViewModel::setDesignCapacityMah,
                    onToggleDualCell = settingsViewModel::setDualCellBattery,
                    onToggleChargeLimitAlert = settingsViewModel::setChargeLimitAlertEnabled,
                    onSelectChargeLimitPercent = settingsViewModel::setChargeLimitPercent,
                    onToggleHighTempAlert = settingsViewModel::setHighTempAlertEnabled,
                    onSelectHighTempThreshold = settingsViewModel::setHighTempThresholdCelsius,
                    onSelectTheme = settingsViewModel::setThemeMode,
                    onSelectLanguage = settingsViewModel::setLanguage,
                    onSelectTemperatureUnit = settingsViewModel::setTemperatureUnit,
                    onExportReport = {
                        settingsViewModel.exportReport { shareIntent ->
                            activityContext.startActivity(shareIntent)
                        }
                    },
                    onResetHistory = settingsViewModel::resetAllHistory
                )
            }
        }
    }
}

@Composable
private fun rememberLocalizedContext(
    baseContext: Context,
    language: AppLanguage
): Context = remember(baseContext, language) {
    val locale = Locale(language.tag)
    val config = Configuration(baseContext.resources.configuration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }
    baseContext.createConfigurationContext(config)
}

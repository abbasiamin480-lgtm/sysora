package com.sysora.battery.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sysora.battery.R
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
import com.sysora.battery.ui.hub.HubScreen
import com.sysora.battery.ui.hub.HubViewModel
import com.sysora.battery.ui.navigation.SysoraRoutes
import com.sysora.battery.ui.navigation.SysoraTopLevelDestination
import com.sysora.battery.ui.onboarding.OnboardingScreen
import com.sysora.battery.ui.optimizer.OptimizerScreen
import com.sysora.battery.ui.optimizer.OptimizerViewModel
import com.sysora.battery.ui.settings.SettingsScreen
import com.sysora.battery.ui.settings.SettingsViewModel
import com.sysora.battery.ui.splash.SysoraSplashOverlay
import com.sysora.battery.ui.theme.SysoraTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as SysoraApplication).container
        var isReady = false
        lifecycleScope.launch {
            withTimeoutOrNull(800L) {
                appContainer.settingsRepository.awaitLoaded()
            }
            isReady = true
        }
        splashScreen.setKeepOnScreenCondition { !isReady }

        setContent {
            SysoraRoot(
                activity = this,
                container = appContainer
            )
        }
    }
}

/**
 * Preserves the Activity baseContext (so ActivityResultRegistryOwner, OnBackPressedDispatcher,
 * and startActivity work cleanly) while swapping Resources/Configuration for instant EN/FA switching.
 */
private class LocalizedActivityContextWrapper(
    base: Context,
    private val localizedResources: Resources
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
    override fun getAssets(): AssetManager = localizedResources.assets
}

@Composable
private fun SysoraRoot(
    activity: ComponentActivity,
    container: AppContainer
) {
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.factory(
            settingsRepository = container.settingsRepository,
            historyRepository = container.historyRepository,
            reportExporter = container.batteryReportExporter
        )
    )
    val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()

    val localizedContext = rememberLocalizedActivityContext(
        activity = activity,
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
        LocalLayoutDirection provides layoutDirection,
        LocalActivityResultRegistryOwner provides activity,
        LocalLifecycleOwner provides activity,
        LocalOnBackPressedDispatcherOwner provides activity
    ) {
        SysoraTheme(themeMode = preferences.themeMode) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!preferences.hasCompletedOnboarding) {
                    OnboardingScreen(
                        onComplete = { settingsViewModel.setHasCompletedOnboarding(true) }
                    )
                } else {
                    SysoraMainScaffold(
                        activity = activity,
                        container = container,
                        preferences = preferences,
                        settingsViewModel = settingsViewModel
                    )
                }

                if (showSplashOverlay) {
                    SysoraSplashOverlay(
                        onFinished = { showSplashOverlay = false }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SysoraMainScaffold(
    activity: ComponentActivity,
    container: AppContainer,
    preferences: UserPreferences,
    settingsViewModel: SettingsViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: SysoraRoutes.HUB

    val hubViewModel: HubViewModel = viewModel(
        factory = HubViewModel.factory(
            batteryRepository = container.batteryRepository,
            optimizerRepository = container.optimizerRepository,
            historyRepository = container.historyRepository,
            settingsRepository = container.settingsRepository
        )
    )
    val hubUiState by hubViewModel.uiState.collectAsStateWithLifecycle()

    val optimizerViewModel: OptimizerViewModel = viewModel(
        factory = OptimizerViewModel.factory(
            optimizerRepository = container.optimizerRepository,
            batteryRepository = container.batteryRepository,
            settingsRepository = container.settingsRepository
        )
    )
    val optimizerUiState by optimizerViewModel.uiState.collectAsStateWithLifecycle()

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

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navigateSubScreen: (String) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val isTopLevel = currentRoute in setOf(
        SysoraRoutes.HUB,
        SysoraRoutes.OPTIMIZE,
        SysoraRoutes.SETTINGS
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (!isTopLevel) {
                val titleRes = when (currentRoute) {
                    SysoraRoutes.TELEMETRY -> R.string.hub_mod_telemetry
                    SysoraRoutes.ANALYTICS -> R.string.analytics_title
                    SysoraRoutes.HISTORY -> R.string.history_title
                    SysoraRoutes.ONBOARDING -> R.string.settings_permissions_wizard
                    else -> R.string.app_name
                }
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(titleRes),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_back)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        bottomBar = {
            if (isTopLevel) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    SysoraTopLevelDestination.entries.forEach { destination ->
                        val selected = currentRoute == destination.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(destination.route) },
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
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = SysoraRoutes.HUB,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(SysoraRoutes.HUB) {
                HubScreen(
                    uiState = hubUiState,
                    onRefreshScan = hubViewModel::refreshOptimizationScan,
                    onOpenOptimize = { navigateTopLevel(SysoraRoutes.OPTIMIZE) },
                    onOpenTelemetry = { navigateSubScreen(SysoraRoutes.TELEMETRY) },
                    onOpenAnalytics = { navigateSubScreen(SysoraRoutes.ANALYTICS) },
                    onOpenHistory = { navigateSubScreen(SysoraRoutes.HISTORY) },
                    onOpenSettings = { navigateTopLevel(SysoraRoutes.SETTINGS) }
                )
            }
            composable(SysoraRoutes.OPTIMIZE) {
                OptimizerScreen(
                    uiState = optimizerUiState,
                    onRefreshScan = optimizerViewModel::refreshScan,
                    onOptimizeNow = optimizerViewModel::optimizeNow
                )
            }
            composable(SysoraRoutes.TELEMETRY) {
                DashboardScreen(
                    uiState = dashboardUiState,
                    onOpenSettings = { navigateTopLevel(SysoraRoutes.SETTINGS) }
                )
            }
            composable(SysoraRoutes.HISTORY) {
                HistoryScreen(
                    uiState = historyUiState,
                    onSelectFilter = historyViewModel::setFilter,
                    onLoadSampleHistory = historyViewModel::loadSampleHistory,
                    onClearHistory = historyViewModel::clearHistory
                )
            }
            composable(SysoraRoutes.ANALYTICS) {
                AnalyticsScreen(
                    uiState = analyticsUiState,
                    onOpenSettings = { navigateTopLevel(SysoraRoutes.SETTINGS) },
                    onLoadSampleHistory = analyticsViewModel::loadSampleHistory,
                    onEnable80Alarm = analyticsViewModel::enableChargeLimit80Alarm
                )
            }
            composable(SysoraRoutes.SETTINGS) {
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
                            runCatching { activity.startActivity(shareIntent) }
                        }
                    },
                    onResetHistory = settingsViewModel::resetAllHistory,
                    onOpenPermissionsWizard = { navigateSubScreen(SysoraRoutes.ONBOARDING) }
                )
            }
            composable(SysoraRoutes.ONBOARDING) {
                OnboardingScreen(
                    onComplete = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun rememberLocalizedActivityContext(
    activity: ComponentActivity,
    language: AppLanguage
): Context = remember(activity, language) {
    val locale = Locale(language.tag)
    val config = Configuration(activity.resources.configuration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }
    val localizedConfigContext = activity.createConfigurationContext(config)
    LocalizedActivityContextWrapper(activity, localizedConfigContext.resources)
}

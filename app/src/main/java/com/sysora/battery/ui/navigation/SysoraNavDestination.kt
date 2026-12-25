package com.sysora.battery.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.sysora.battery.R

enum class SysoraTopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    HUB(
        route = "hub",
        labelRes = R.string.nav_hub,
        icon = Icons.Rounded.Dashboard
    ),
    OPTIMIZE(
        route = "optimize",
        labelRes = R.string.nav_optimize,
        icon = Icons.Rounded.RocketLaunch
    ),
    SETTINGS(
        route = "settings",
        labelRes = R.string.nav_settings,
        icon = Icons.Rounded.Settings
    )
}

object SysoraRoutes {
    const val HUB = "hub"
    const val OPTIMIZE = "optimize"
    const val TELEMETRY = "telemetry"
    const val ANALYTICS = "analytics"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ONBOARDING = "onboarding"
}

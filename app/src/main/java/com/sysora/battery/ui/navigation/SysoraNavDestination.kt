package com.sysora.battery.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.sysora.battery.R

enum class SysoraNavDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    DASHBOARD(
        route = "dashboard",
        labelRes = R.string.nav_dashboard,
        icon = Icons.Rounded.Bolt
    ),
    HISTORY(
        route = "history",
        labelRes = R.string.nav_history,
        icon = Icons.Rounded.History
    ),
    ANALYTICS(
        route = "analytics",
        labelRes = R.string.nav_analytics,
        icon = Icons.Rounded.QueryStats
    ),
    SETTINGS(
        route = "settings",
        labelRes = R.string.nav_settings,
        icon = Icons.Rounded.Settings
    )
}

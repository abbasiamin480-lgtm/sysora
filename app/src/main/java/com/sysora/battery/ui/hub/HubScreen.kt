package com.sysora.battery.ui.hub

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.sysora.battery.R
import com.sysora.battery.data.model.BatteryChargeStatus
import com.sysora.battery.data.model.ChargerSpeed
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.ui.theme.LocalSysoraStatusColors
import com.sysora.battery.util.PermissionHelper
import java.util.Locale

@Composable
fun HubScreen(
    uiState: HubUiState,
    onRefreshScan: () -> Unit,
    onOpenOptimize: () -> Unit,
    onOpenTelemetry: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetry = uiState.telemetry
    val analysis = uiState.healthAnalysis
    val optimization = uiState.optimization
    val statusColors = LocalSysoraStatusColors.current
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        onRefreshScan()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onRefreshScan()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_splash_logo),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.size(34.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.hub_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val optScore = optimization.scorePercent
                    val scoreColor = when {
                        optScore >= 85 -> statusColors.healthy
                        optScore >= 65 -> MaterialTheme.colorScheme.primary
                        else -> statusColors.warning
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = scoreColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenOptimize)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = scoreColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$optScore%",
                                style = MaterialTheme.typography.labelSmall,
                                color = scoreColor
                            )
                        }
                    }

                    if (uiState.isMockModeEnabled) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusColors.warning.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenSettings)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Science,
                                    contentDescription = null,
                                    tint = statusColors.warning,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.badge_demo_mode),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColors.warning
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Hero Battery Card
        item {
            val heroAccent = when {
                telemetry.status == BatteryChargeStatus.CHARGING -> statusColors.charging
                telemetry.levelPercent <= 20 -> statusColors.critical
                else -> statusColors.healthy
            }

            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenTelemetry),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, statusColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${telemetry.levelPercent}%",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 38.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = heroAccent.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (telemetry.status == BatteryChargeStatus.CHARGING) {
                                                Icons.Rounded.BatteryChargingFull
                                            } else {
                                                Icons.Rounded.BatteryStd
                                            },
                                            contentDescription = null,
                                            tint = heroAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = stringResource(statusRes(telemetry.status)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = heroAccent
                                        )
                                    }
                                }
                            }

                            val estHealth = analysis.estimatedHealthPercent?.let {
                                String.format(Locale.US, "%.0f%%", it)
                            } ?: stringResource(R.string.analytics_calibrating_short)
                            Text(
                                text = stringResource(R.string.hub_hero_health_line, estHealth),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = telemetry.powerWatts?.let {
                                    String.format(Locale.US, "%.1f W", it)
                                } ?: stringResource(R.string.value_unavailable),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(speedRes(telemetry.chargerSpeed)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (telemetry.levelPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = heroAccent,
                        trackColor = statusColors.gaugeTrack
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val tempStr = formatTemp(telemetry.temperatureCelsius, uiState.temperatureUnit)
                        val voltStr = telemetry.voltageVolts?.let {
                            String.format(Locale.US, "%.2f V", it)
                        } ?: stringResource(R.string.value_unavailable)
                        val sotStr = uiState.avgScreenOnDrainPerHour?.let {
                            String.format(Locale.US, "%.1f%%/h", it)
                        } ?: stringResource(R.string.value_unavailable)

                        MiniHeroStat(
                            icon = Icons.Rounded.Thermostat,
                            label = tempStr,
                            color = MaterialTheme.colorScheme.primary
                        )
                        MiniHeroStat(
                            icon = Icons.Rounded.Bolt,
                            label = voltStr,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        MiniHeroStat(
                            icon = Icons.Rounded.PhoneAndroid,
                            label = "${stringResource(R.string.history_metric_sot_rate)}: $sotStr",
                            color = statusColors.healthy
                        )
                    }
                }
            }
        }

        // Branching Hub Menu
        item {
            Text(
                text = stringResource(R.string.hub_section_modules),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Featured Full-Width One-Tap Optimizer Card
                HubModuleCard(
                    title = stringResource(R.string.hub_mod_optimizer),
                    subtitle = stringResource(
                        R.string.hub_mod_optimizer_sub,
                        optimization.scorePercent,
                        optimization.heavyApps.size
                    ),
                    icon = Icons.Rounded.RocketLaunch,
                    accent = statusColors.healthy,
                    onClick = onOpenOptimize,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HubModuleCard(
                        title = stringResource(R.string.hub_mod_telemetry),
                        subtitle = stringResource(R.string.hub_mod_telemetry_sub),
                        icon = Icons.Rounded.Bolt,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onOpenTelemetry,
                        modifier = Modifier.weight(1f)
                    )
                    HubModuleCard(
                        title = stringResource(R.string.hub_mod_analytics),
                        subtitle = analysis.estimatedHealthPercent?.let {
                            String.format(Locale.US, "%.1f%%", it)
                        } ?: stringResource(R.string.analytics_calibrating_short),
                        icon = Icons.Rounded.QueryStats,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenAnalytics,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HubModuleCard(
                        title = stringResource(R.string.hub_mod_history),
                        subtitle = stringResource(
                            R.string.hub_mod_history_sub,
                            uiState.totalSessionsCount
                        ),
                        icon = Icons.Rounded.History,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onOpenHistory,
                        modifier = Modifier.weight(1f)
                    )
                    HubModuleCard(
                        title = stringResource(R.string.hub_mod_settings),
                        subtitle = stringResource(R.string.hub_mod_settings_sub),
                        icon = Icons.Rounded.Settings,
                        accent = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // System Hardware & Top Background Apps Card
        item {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, statusColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.hub_system_info_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    HorizontalDivider(color = statusColors.cardBorder)

                    if (!optimization.hasUsageAccess && !uiState.isMockModeEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.hub_grant_usage_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { PermissionHelper.openUsageAccessSettings(context) }) {
                                Text(text = stringResource(R.string.action_grant))
                            }
                        }
                    } else if (optimization.heavyApps.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.hub_top_apps_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = onOpenOptimize) {
                                Text(text = stringResource(R.string.hub_open_optimizer))
                            }
                        }

                        optimization.heavyApps.take(3).forEach { app ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Apps,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (app.foregroundMinutes24h > 0) {
                                        "${app.foregroundMinutes24h}m"
                                    } else {
                                        stringResource(R.string.optimizer_app_running)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubModuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalSysoraStatusColors.current
    OutlinedCard(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, statusColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniHeroStat(
    icon: ImageVector,
    label: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun formatTemp(tempCelsius: Double?, unit: TemperatureUnit): String {
    if (tempCelsius == null) return stringResource(R.string.value_unavailable)
    return when (unit) {
        TemperatureUnit.CELSIUS -> String.format(Locale.US, "%.1f °C", tempCelsius)
        TemperatureUnit.FAHRENHEIT -> String.format(Locale.US, "%.1f °F", tempCelsius * 9.0 / 5.0 + 32.0)
    }
}

@StringRes
private fun statusRes(status: BatteryChargeStatus): Int = when (status) {
    BatteryChargeStatus.CHARGING -> R.string.status_charging
    BatteryChargeStatus.DISCHARGING -> R.string.status_discharging
    BatteryChargeStatus.FULL -> R.string.status_full
    BatteryChargeStatus.NOT_CHARGING -> R.string.status_not_charging
    BatteryChargeStatus.UNKNOWN -> R.string.status_unknown
}

@StringRes
private fun speedRes(speed: ChargerSpeed): Int = when (speed) {
    ChargerSpeed.SLOW -> R.string.speed_slow
    ChargerSpeed.STANDARD -> R.string.speed_standard
    ChargerSpeed.FAST -> R.string.speed_fast
    ChargerSpeed.SUPER_FAST -> R.string.speed_super_fast
    ChargerSpeed.IDLE -> R.string.speed_idle
}

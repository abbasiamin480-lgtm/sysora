package com.sysora.battery.ui.optimizer

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.sysora.battery.R
import com.sysora.battery.optimizer.AppImpactLevel
import com.sysora.battery.optimizer.BackgroundAppInfo
import com.sysora.battery.optimizer.OptimizationScanResult
import com.sysora.battery.optimizer.SystemDrainCheck
import com.sysora.battery.optimizer.SystemDrainCheckType
import com.sysora.battery.ui.theme.LocalSysoraStatusColors
import com.sysora.battery.util.PermissionHelper

@Composable
fun OptimizerScreen(
    uiState: OptimizerUiState,
    onRefreshScan: () -> Unit,
    onOptimizeNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scan = uiState.scanResult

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
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.optimizer_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.optimizer_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefreshScan,
                    enabled = !scan.isScanning && !scan.isOptimizing
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_refresh),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            OptimizerHeroCard(
                scan = scan,
                onOptimizeNow = onOptimizeNow
            )
        }

        if (!scan.hasUsageAccess && !uiState.isMockModeEnabled) {
            item {
                UsageAccessBanner(
                    onGrantClick = { PermissionHelper.openUsageAccessSettings(context) }
                )
            }
        }

        if (scan.systemChecks.isNotEmpty()) {
            item {
                SystemDrainChecksCard(checks = scan.systemChecks)
            }
        }

        item {
            Text(
                text = stringResource(
                    R.string.optimizer_heavy_apps_header,
                    scan.heavyApps.size
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp)
            )
        }

        if (scan.heavyApps.isEmpty()) {
            item {
                EmptyAppsCleanCard()
            }
        } else {
            items(
                items = scan.heavyApps,
                key = { it.packageName }
            ) { app ->
                BackgroundAppCard(
                    app = app,
                    onForceStopClick = {
                        PermissionHelper.openAppDetailsSettings(context, app.packageName)
                    }
                )
            }
        }
    }
}

@Composable
private fun OptimizerHeroCard(
    scan: OptimizationScanResult,
    onOptimizeNow: () -> Unit
) {
    val statusColors = LocalSysoraStatusColors.current
    val scoreColor = when {
        scan.scorePercent >= 85 -> statusColors.healthy
        scan.scorePercent >= 65 -> MaterialTheme.colorScheme.primary
        else -> statusColors.warning
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(scoreColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = null,
                            tint = scoreColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.optimizer_score_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                when {
                                    scan.scorePercent >= 85 -> R.string.optimizer_status_optimal
                                    scan.scorePercent >= 65 -> R.string.optimizer_status_moderate
                                    else -> R.string.optimizer_status_heavy
                                }
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = scoreColor
                        )
                    }
                }

                Text(
                    text = "${scan.scorePercent}%",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = scoreColor
                )
            }

            LinearProgressIndicator(
                progress = { (scan.scorePercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = scoreColor,
                trackColor = statusColors.gaugeTrack
            )

            if (scan.lastOptimizedTimestampMillis != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusColors.healthy.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = statusColors.healthy,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.optimizer_cleaned_summary,
                                scan.cleanedCachedProcessesCount
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColors.healthy
                        )
                    }
                }
            }

            Button(
                onClick = onOptimizeNow,
                enabled = !scan.isOptimizing,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (scan.isOptimizing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.optimizer_optimizing))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.optimizer_optimize_now),
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UsageAccessBanner(onGrantClick: () -> Unit) {
    val statusColors = LocalSysoraStatusColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = statusColors.warning.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, statusColors.warning.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.QueryStats,
                    contentDescription = null,
                    tint = statusColors.warning
                )
                Column {
                    Text(
                        text = stringResource(R.string.optimizer_usage_banner_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.optimizer_usage_banner_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(onClick = onGrantClick) {
                Text(text = stringResource(R.string.action_grant))
            }
        }
    }
}

@Composable
private fun SystemDrainChecksCard(checks: List<SystemDrainCheck>) {
    val statusColors = LocalSysoraStatusColors.current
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
            Text(
                text = stringResource(R.string.optimizer_system_checks_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            checks.forEachIndexed { idx, check ->
                if (idx > 0) HorizontalDivider(color = statusColors.cardBorder)
                val (labelRes, icon) = checkMeta(check.type)
                val tint = if (check.isIssue) statusColors.warning else statusColors.healthy

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tint.copy(alpha = 0.14f)
                    ) {
                        val badgeText = if (check.detailText.isNotEmpty()) {
                            check.detailText
                        } else {
                            stringResource(if (check.isIssue) R.string.check_tip else R.string.check_ok)
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundAppCard(
    app: BackgroundAppInfo,
    onForceStopClick: () -> Unit
) {
    val statusColors = LocalSysoraStatusColors.current
    val impactColor = when (app.impactLevel) {
        AppImpactLevel.HIGH -> statusColors.critical
        AppImpactLevel.MEDIUM -> statusColors.warning
        AppImpactLevel.LOW -> statusColors.healthy
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, statusColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(impactColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = impactColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = impactColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = stringResource(impactLabelRes(app.impactLevel)),
                                style = MaterialTheme.typography.labelSmall,
                                color = impactColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = if (app.foregroundMinutes24h > 0) {
                            stringResource(
                                R.string.optimizer_app_usage_minutes,
                                app.foregroundMinutes24h
                            )
                        } else {
                            stringResource(
                                if (app.isCurrentlyRunning) R.string.optimizer_app_running
                                else R.string.optimizer_app_recent
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FilledTonalButton(
                onClick = onForceStopClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.optimizer_force_stop),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun EmptyAppsCleanCard() {
    val statusColors = LocalSysoraStatusColors.current
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, statusColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = statusColors.healthy,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = stringResource(R.string.optimizer_no_heavy_apps),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@StringRes
private fun impactLabelRes(level: AppImpactLevel): Int = when (level) {
    AppImpactLevel.HIGH -> R.string.impact_high
    AppImpactLevel.MEDIUM -> R.string.impact_medium
    AppImpactLevel.LOW -> R.string.impact_low
}

private fun checkMeta(type: SystemDrainCheckType): Pair<Int, ImageVector> = when (type) {
    SystemDrainCheckType.HIGH_TEMPERATURE ->
        R.string.check_temp to Icons.Rounded.Thermostat
    SystemDrainCheckType.SCREEN_TIMEOUT_LONG ->
        R.string.check_screen_timeout to Icons.Rounded.Timer
    SystemDrainCheckType.HIGH_BRIGHTNESS ->
        R.string.check_brightness to Icons.Rounded.BrightnessHigh
    SystemDrainCheckType.POWER_SAVER_OFF ->
        R.string.check_power_saver to Icons.Rounded.BatterySaver
}

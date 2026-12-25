package com.sysora.battery.ui.analytics

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysora.battery.R
import com.sysora.battery.analytics.BatteryHealthAnalysis
import com.sysora.battery.analytics.BatteryRecommendation
import com.sysora.battery.analytics.ConfidenceLevel
import com.sysora.battery.analytics.DailyTrendPoint
import com.sysora.battery.analytics.LifespanPrediction
import com.sysora.battery.analytics.RecommendationAction
import com.sysora.battery.analytics.RecommendationSeverity
import com.sysora.battery.analytics.RecommendationType
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.monitor.BatteryAlertManager
import com.sysora.battery.ui.theme.LocalSysoraStatusColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

@Composable
fun AnalyticsScreen(
    uiState: AnalyticsUiState,
    onOpenSettings: () -> Unit,
    onLoadSampleHistory: () -> Unit,
    onEnable80Alarm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val analysis = uiState.analysis
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onEnable80Alarm()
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
                        text = stringResource(R.string.analytics_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.analytics_estimate_badge),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            HealthHeroCard(
                analysis = analysis,
                isManualCapacity = uiState.isManualDesignCapacity,
                onEditCapacity = onOpenSettings
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val statusColors = LocalSysoraStatusColors.current
                HabitStatCard(
                    title = stringResource(R.string.analytics_daily_cycles),
                    value = analysis.avgDailyChargeCycles?.let {
                        String.format(Locale.US, "%.2f", it)
                    } ?: stringResource(R.string.value_unavailable),
                    icon = Icons.Rounded.Loop,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                HabitStatCard(
                    title = stringResource(R.string.analytics_avg_temp),
                    value = formatTemperature(analysis.avgChargingTempCelsius, uiState.temperatureUnit),
                    icon = Icons.Rounded.Thermostat,
                    accent = if ((analysis.avgChargingTempCelsius ?: 0.0) >= 40.0) {
                        statusColors.critical
                    } else {
                        statusColors.healthy
                    },
                    modifier = Modifier.weight(1f)
                )
                HabitStatCard(
                    title = stringResource(R.string.analytics_high_soc_share),
                    value = analysis.highChargeEndSharePercent?.let { "$it%" }
                        ?: stringResource(R.string.value_unavailable),
                    icon = Icons.Rounded.BatteryChargingFull,
                    accent = statusColors.warning,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            WearTrendChartCard(
                points = analysis.trendPoints,
                highTempSessionsCount = analysis.highTempSessionsCount,
                temperatureUnit = uiState.temperatureUnit,
                onLoadSampleHistory = onLoadSampleHistory
            )
        }

        item {
            LifespanPredictionCard(
                prediction = analysis.lifespanPrediction,
                onLoadSampleHistory = onLoadSampleHistory
            )
        }

        if (uiState.recommendations.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.analytics_recommendations_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp)
                )
            }
            items(
                items = uiState.recommendations,
                key = { it.type.name }
            ) { rec ->
                RecommendationCard(
                    recommendation = rec,
                    temperatureUnit = uiState.temperatureUnit,
                    onActionClick = { action ->
                        if (action == RecommendationAction.ENABLE_80_ALARM) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !BatteryAlertManager.hasNotificationPermission(context)
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onEnable80Alarm()
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun HealthHeroCard(
    analysis: BatteryHealthAnalysis,
    isManualCapacity: Boolean,
    onEditCapacity: () -> Unit
) {
    val statusColors = LocalSysoraStatusColors.current
    val healthPct = analysis.estimatedHealthPercent

    val healthTint = when {
        healthPct == null -> MaterialTheme.colorScheme.primary
        healthPct >= 88.0 -> statusColors.healthy
        healthPct >= 80.0 -> MaterialTheme.colorScheme.primary
        else -> statusColors.critical
    }

    val confidenceColor = when (analysis.confidenceLevel) {
        ConfidenceLevel.UNCALIBRATED -> MaterialTheme.colorScheme.onSurfaceVariant
        ConfidenceLevel.LOW -> statusColors.warning
        ConfidenceLevel.MEDIUM -> MaterialTheme.colorScheme.primary
        ConfidenceLevel.GOOD -> statusColors.charging
        ConfidenceLevel.HIGH -> statusColors.healthy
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(healthTint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = healthTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.analytics_estimated_health),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = confidenceLabel(analysis),
                            style = MaterialTheme.typography.labelSmall,
                            color = confidenceColor
                        )
                    }
                }

                Text(
                    text = healthPct?.let {
                        String.format(Locale.US, "%.1f%%", it)
                    } ?: stringResource(R.string.analytics_calibrating_short),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = healthTint
                )
            }

            // Capacity ratio bar
            val ratio = if (analysis.estimatedCapacityMah != null && analysis.designCapacityMah > 0) {
                (analysis.estimatedCapacityMah.toFloat() / analysis.designCapacityMah.toFloat())
                    .coerceIn(0f, 1f)
            } else {
                0f
            }

            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = healthTint,
                trackColor = statusColors.gaugeTrack
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.analytics_est_vs_design),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val estStr = analysis.estimatedCapacityMah?.let {
                        String.format(Locale.US, "%,d mAh", it)
                    } ?: stringResource(R.string.value_unavailable)
                    val designStr = String.format(Locale.US, "%,d mAh", analysis.designCapacityMah)
                    Text(
                        text = "$estStr / $designStr",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (analysis.isDualCellApplied) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = stringResource(R.string.analytics_dual_cell_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onEditCapacity)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (isManualCapacity) R.string.analytics_capacity_manual
                                    else R.string.analytics_capacity_auto
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalSysoraStatusColors.current
    OutlinedCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, statusColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WearTrendChartCard(
    points: List<DailyTrendPoint>,
    highTempSessionsCount: Int,
    temperatureUnit: TemperatureUnit,
    onLoadSampleHistory: () -> Unit
) {
    val statusColors = LocalSysoraStatusColors.current

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, statusColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timeline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.analytics_trend_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (highTempSessionsCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColors.critical.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.analytics_high_temp_count,
                                highTempSessionsCount
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColors.critical,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (points.size < 2) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.analytics_trend_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = onLoadSampleHistory) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.history_load_sample))
                    }
                }
            } else {
                val barColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                val lineColor = statusColors.charging
                val thresholdColor = statusColors.critical.copy(alpha = 0.6f)
                val gridColor = statusColors.cardBorder

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val width = size.width
                    val height = size.height
                    val padH = 12.dp.toPx()
                    val padV = 12.dp.toPx()
                    val plotW = width - padH * 2
                    val plotH = height - padV * 2
                    if (plotW <= 0f || plotH <= 0f || points.isEmpty()) return@Canvas

                    val minTemp = 20.0
                    val maxTemp = 50.0
                    val rawMaxCycles = points.maxOfOrNull {
                        if (it.chargeCycles.isFinite()) it.chargeCycles else 0.0
                    } ?: 1.5
                    val maxCycles = max(1.5, rawMaxCycles)

                    // 40°C warning threshold line
                    val threshY = (padV + plotH * (1f - ((40.0 - minTemp) / (maxTemp - minTemp)).toFloat()))
                        .coerceIn(padV, height - padV)
                    drawLine(
                        color = thresholdColor,
                        start = Offset(padH, threshY),
                        end = Offset(width - padH, threshY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                    drawLine(
                        color = gridColor,
                        start = Offset(padH, height - padV),
                        end = Offset(width - padH, height - padV),
                        strokeWidth = 1.dp.toPx()
                    )

                    val stepX = if (points.size > 1) plotW / (points.size - 1) else plotW
                    val barW = (stepX * 0.42f).coerceIn(6.dp.toPx(), 18.dp.toPx())

                    val tempPath = Path()
                    var hasTempStarted = false

                    points.forEachIndexed { index, pt ->
                        val x = (padH + index * stepX).coerceIn(padH, width - padH)

                        // Charge cycles bar
                        val safeCycles = if (pt.chargeCycles.isFinite()) pt.chargeCycles else 0.0
                        val barRatio = (safeCycles / maxCycles).toFloat()
                            .takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
                        val barH = plotH * barRatio * 0.85f
                        if (barH > 1f && barH.isFinite()) {
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset((x - barW / 2f).coerceAtLeast(0f), height - padV - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }

                        // Peak temp line
                        pt.peakTempCelsius?.takeIf { it.isFinite() }?.let { temp ->
                            val norm = ((temp - minTemp) / (maxTemp - minTemp)).toFloat()
                                .takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
                            val y = (padV + plotH * (1f - norm)).coerceIn(padV, height - padV)
                            if (!hasTempStarted) {
                                tempPath.moveTo(x, y)
                                hasTempStarted = true
                            } else {
                                tempPath.lineTo(x, y)
                            }
                            drawCircle(
                                color = if (temp >= 40.0) statusColors.critical else lineColor,
                                radius = 4.dp.toPx(),
                                center = Offset(x, y)
                            )
                        }
                    }

                    if (hasTempStarted) {
                        drawPath(
                            path = tempPath,
                            color = lineColor,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Legend + date range
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LegendDot(
                            color = statusColors.charging,
                            label = stringResource(R.string.analytics_legend_temp)
                        )
                        LegendDot(
                            color = MaterialTheme.colorScheme.primary,
                            label = stringResource(R.string.analytics_legend_cycles)
                        )
                    }

                    val dateRangeText = runCatching {
                        val firstDay = LocalDate.ofEpochDay(points.first().dateEpochDay)
                        val lastDay = LocalDate.ofEpochDay(points.last().dateEpochDay)
                        val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
                        "${firstDay.format(fmt)}–${lastDay.format(fmt)}"
                    }.getOrDefault("")
                    val thresholdText = if (temperatureUnit == TemperatureUnit.FAHRENHEIT) "104°F" else "40°C"
                    Text(
                        text = if (dateRangeText.isNotEmpty()) "$dateRangeText • ⚠ $thresholdText" else "⚠ $thresholdText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LifespanPredictionCard(
    prediction: LifespanPrediction?,
    onLoadSampleHistory: () -> Unit
) {
    val statusColors = LocalSysoraStatusColors.current

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, statusColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoGraph,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.analytics_lifespan_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = stringResource(R.string.analytics_estimate_pill),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (prediction == null) {
                Text(
                    text = stringResource(R.string.analytics_lifespan_needs_data),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onLoadSampleHistory) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.history_load_sample))
                }
            } else if (prediction.isAlreadyBelow80) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = statusColors.warning
                    )
                    Text(
                        text = stringResource(R.string.analytics_below_80_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.analytics_current_habits),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(
                                    R.string.analytics_months_value,
                                    prediction.estimatedMonthsTo80Percent
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(
                                    R.string.analytics_monthly_wear,
                                    String.format(Locale.US, "%.2f", prediction.monthlyWearPercent)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = statusColors.healthy.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, statusColors.healthy.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = statusColors.healthy,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.analytics_what_if_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColors.healthy
                                )
                            }
                            Text(
                                text = stringResource(
                                    R.string.analytics_months_value,
                                    prediction.optimizedMonthsTo80Percent
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                color = statusColors.healthy
                            )
                            Text(
                                text = if (prediction.bonusMonthsIfOptimized > 0) {
                                    stringResource(
                                        R.string.analytics_bonus_months,
                                        prediction.bonusMonthsIfOptimized
                                    )
                                } else {
                                    stringResource(R.string.analytics_already_optimal)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColors.healthy
                            )
                        }
                    }
                }

                HorizontalDivider(color = statusColors.cardBorder)

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.analytics_disclaimer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    recommendation: BatteryRecommendation,
    temperatureUnit: TemperatureUnit,
    onActionClick: (RecommendationAction) -> Unit
) {
    val statusColors = LocalSysoraStatusColors.current
    val (accent, icon) = when (recommendation.severity) {
        RecommendationSeverity.WARNING -> statusColors.warning to Icons.Rounded.WarningAmber
        RecommendationSeverity.TIP -> MaterialTheme.colorScheme.secondary to Icons.Rounded.Lightbulb
        RecommendationSeverity.POSITIVE -> statusColors.healthy to Icons.Rounded.Verified
    }

    val (title, description) = recommendationText(recommendation, temperatureUnit)

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            recommendation.action?.let { action ->
                if (action == RecommendationAction.ENABLE_80_ALARM) {
                    FilledTonalButton(
                        onClick = { onActionClick(action) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.rec_action_enable_80))
                    }
                }
            }
        }
    }
}

@Composable
private fun recommendationText(
    rec: BatteryRecommendation,
    temperatureUnit: TemperatureUnit
): Pair<String, String> = when (rec.type) {
    RecommendationType.HIGH_CHARGING_TEMP -> {
        val tempStr = formatTemperature(rec.metricValue, temperatureUnit)
        stringResource(R.string.rec_high_temp_title) to
            stringResource(R.string.rec_high_temp_desc, tempStr)
    }

    RecommendationType.FREQUENT_FULL_CHARGES -> {
        val pct = String.format(Locale.US, "%.0f", rec.metricValue ?: 50.0)
        stringResource(R.string.rec_full_charges_title) to
            stringResource(R.string.rec_full_charges_desc, pct)
    }

    RecommendationType.HIGH_IDLE_DRAIN -> {
        val rate = String.format(Locale.US, "%.1f", rec.metricValue ?: 2.0)
        stringResource(R.string.rec_idle_drain_title) to
            stringResource(R.string.rec_idle_drain_desc, rate)
    }

    RecommendationType.HIGH_SOT_DRAIN -> {
        val rate = String.format(Locale.US, "%.1f", rec.metricValue ?: 15.0)
        stringResource(R.string.rec_sot_drain_title) to
            stringResource(R.string.rec_sot_drain_desc, rate)
    }

    RecommendationType.NEEDS_CALIBRATION -> {
        stringResource(R.string.rec_calibration_title) to
            stringResource(R.string.rec_calibration_desc, rec.remainingCalibrationCount)
    }

    RecommendationType.OPTIMAL_HABITS -> {
        stringResource(R.string.rec_optimal_title) to
            stringResource(R.string.rec_optimal_desc)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun confidenceLabel(analysis: BatteryHealthAnalysis): String = when (analysis.confidenceLevel) {
    ConfidenceLevel.UNCALIBRATED -> stringResource(
        R.string.confidence_uncalibrated,
        analysis.validCalibrationSessions,
        analysis.targetCalibrationSessions
    )

    ConfidenceLevel.LOW -> stringResource(
        R.string.confidence_low,
        analysis.validCalibrationSessions,
        analysis.targetCalibrationSessions
    )

    ConfidenceLevel.MEDIUM -> stringResource(
        R.string.confidence_medium,
        analysis.validCalibrationSessions,
        analysis.targetCalibrationSessions
    )

    ConfidenceLevel.GOOD -> stringResource(
        R.string.confidence_good,
        analysis.validCalibrationSessions
    )

    ConfidenceLevel.HIGH -> stringResource(R.string.confidence_high)
}

@Composable
private fun formatTemperature(tempCelsius: Double?, unit: TemperatureUnit): String {
    if (tempCelsius == null) return stringResource(R.string.value_unavailable)
    return when (unit) {
        TemperatureUnit.CELSIUS -> String.format(Locale.US, "%.1f °C", tempCelsius)
        TemperatureUnit.FAHRENHEIT -> String.format(Locale.US, "%.1f °F", tempCelsius * 9.0 / 5.0 + 32.0)
    }
}

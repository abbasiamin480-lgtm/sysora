package com.sysora.battery.ui.dashboard

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ElectricMeter
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysora.battery.R
import com.sysora.battery.data.model.BatteryChargeStatus
import com.sysora.battery.data.model.BatteryHealthStatus
import com.sysora.battery.data.model.BatteryTelemetry
import com.sysora.battery.data.model.ChargerSpeed
import com.sysora.battery.data.model.PluggedSource
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.ui.theme.LocalSysoraStatusColors
import java.util.Locale
import kotlin.math.abs

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val telemetry = uiState.telemetry
    val statusColors = LocalSysoraStatusColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DashboardHeader(
                isMockData = telemetry.isMockData,
                isEmulatorDevice = uiState.isEmulatorDevice,
                onBadgeClick = onOpenSettings
            )
        }

        item {
            BatteryHeroGaugeCard(
                telemetry = telemetry
            )
        }

        item {
            val tempValue = formatTemperature(telemetry.temperatureCelsius, uiState.temperatureUnit)
            val tempTint = when {
                telemetry.temperatureCelsius == null -> MaterialTheme.colorScheme.onSurfaceVariant
                telemetry.temperatureCelsius >= 43.0 -> statusColors.critical
                telemetry.temperatureCelsius >= 38.0 -> statusColors.warning
                else -> statusColors.healthy
            }

            val voltageValue = telemetry.voltageVolts?.let {
                String.format(Locale.US, "%.2f V", it)
            } ?: stringResource(R.string.value_unavailable)

            val currentValue = telemetry.currentMa?.let { ma ->
                val sign = if (ma > 0.5) "+" else if (ma < -0.5) "-" else ""
                String.format(Locale.US, "%s%.0f mA", sign, abs(ma))
            } ?: stringResource(R.string.value_unavailable)

            val currentHint = when {
                telemetry.currentMa == null -> null
                telemetry.status == BatteryChargeStatus.CHARGING || telemetry.currentMa > 0.5 ->
                    stringResource(R.string.hint_current_charging)
                else -> stringResource(R.string.hint_current_discharging)
            }

            val currentTint = when {
                telemetry.currentMa == null -> MaterialTheme.colorScheme.onSurfaceVariant
                telemetry.currentMa > 0.5 -> statusColors.charging
                else -> MaterialTheme.colorScheme.primary
            }

            val healthTint = when (telemetry.healthStatus) {
                BatteryHealthStatus.GOOD -> statusColors.healthy
                BatteryHealthStatus.OVERHEAT,
                BatteryHealthStatus.DEAD,
                BatteryHealthStatus.OVER_VOLTAGE,
                BatteryHealthStatus.UNSPECIFIED_FAILURE -> statusColors.critical
                BatteryHealthStatus.COLD -> statusColors.charging
                BatteryHealthStatus.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            val cycleValue = telemetry.cycleCount?.toString()
                ?: stringResource(R.string.value_unavailable)
            val cycleHint = if (telemetry.cycleCount == null) {
                stringResource(R.string.hint_cycles_android14)
            } else {
                null
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TelemetryMetricCard(
                        title = stringResource(R.string.metric_temperature),
                        value = tempValue,
                        icon = Icons.Rounded.Thermostat,
                        accentColor = tempTint,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMetricCard(
                        title = stringResource(R.string.metric_voltage),
                        value = voltageValue,
                        icon = Icons.Rounded.ElectricMeter,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TelemetryMetricCard(
                        title = stringResource(R.string.metric_current),
                        value = currentValue,
                        subtitle = currentHint,
                        icon = Icons.Rounded.Bolt,
                        accentColor = currentTint,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMetricCard(
                        title = stringResource(R.string.metric_health),
                        value = stringResource(healthLabelRes(telemetry.healthStatus)),
                        icon = Icons.Rounded.FavoriteBorder,
                        accentColor = healthTint,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TelemetryMetricCard(
                        title = stringResource(R.string.metric_technology),
                        value = telemetry.technology ?: stringResource(R.string.value_unavailable),
                        icon = Icons.Rounded.Memory,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMetricCard(
                        title = stringResource(R.string.metric_cycle_count),
                        value = cycleValue,
                        subtitle = cycleHint,
                        icon = Icons.Rounded.Loop,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    isMockData: Boolean,
    isEmulatorDevice: Boolean,
    onBadgeClick: () -> Unit
) {
    val statusColors = LocalSysoraStatusColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.dashboard_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isEmulatorDevice) {
                Text(
                    text = stringResource(R.string.badge_emulator_detected),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val badgeBg = if (isMockData) {
            statusColors.warning.copy(alpha = 0.16f)
        } else {
            statusColors.healthy.copy(alpha = 0.16f)
        }
        val badgeFg = if (isMockData) statusColors.warning else statusColors.healthy

        Surface(
            shape = RoundedCornerShape(50),
            color = badgeBg,
            border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.35f)),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onBadgeClick)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isMockData) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(badgeFg)
                    )
                }
                Text(
                    text = stringResource(
                        if (isMockData) R.string.badge_demo_mode else R.string.badge_live_sensor
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeFg
                )
            }
        }
    }
}

@Composable
private fun BatteryHeroGaugeCard(
    telemetry: BatteryTelemetry
) {
    val statusColors = LocalSysoraStatusColors.current

    val primaryAccent by animateColorAsState(
        targetValue = when {
            telemetry.healthStatus == BatteryHealthStatus.OVERHEAT -> statusColors.critical
            telemetry.chargerSpeed == ChargerSpeed.SUPER_FAST -> statusColors.superFastCharge
            telemetry.chargerSpeed == ChargerSpeed.FAST -> statusColors.fastCharge
            telemetry.status == BatteryChargeStatus.CHARGING -> statusColors.charging
            telemetry.levelPercent <= 20 -> statusColors.critical
            else -> statusColors.healthy
        },
        animationSpec = tween(450),
        label = "gaugeAccent"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = (telemetry.levelPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "batterySweep"
    )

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
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(204.dp),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = statusColors.gaugeTrack
                val secondaryGlow = MaterialTheme.colorScheme.primary

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 16.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(diameter, diameter)

                    // Background arc (260 degrees)
                    drawArc(
                        color = trackColor,
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    if (animatedProgress > 0f) {
                        drawArc(
                            brush = Brush.linearGradient(
                                colors = listOf(primaryAccent, secondaryGlow, primaryAccent)
                            ),
                            startAngle = 140f,
                            sweepAngle = 260f * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = when (telemetry.status) {
                            BatteryChargeStatus.CHARGING -> Icons.Rounded.BatteryChargingFull
                            BatteryChargeStatus.FULL -> Icons.Rounded.BatteryFull
                            else -> Icons.Rounded.BatteryStd
                        },
                        contentDescription = null,
                        tint = primaryAccent,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "${telemetry.levelPercent}%",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 42.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primaryAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = stringResource(statusLabelRes(telemetry.status)),
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = statusColors.cardBorder)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroStatItem(
                    icon = Icons.Rounded.Bolt,
                    label = stringResource(R.string.label_power_wattage),
                    value = telemetry.powerWatts?.let {
                        String.format(Locale.US, "%.1f W", it)
                    } ?: stringResource(R.string.value_unavailable),
                    accentColor = primaryAccent,
                    modifier = Modifier.weight(1f)
                )
                HeroStatItem(
                    icon = Icons.Rounded.Speed,
                    label = stringResource(R.string.label_charger_speed),
                    value = stringResource(chargerSpeedLabelRes(telemetry.chargerSpeed)),
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                HeroStatItem(
                    icon = Icons.Rounded.Power,
                    label = stringResource(R.string.label_plugged_source),
                    value = stringResource(pluggedSourceLabelRes(telemetry.pluggedSource)),
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }

            telemetry.chargeCounterMah?.let { counterMah ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.label_charge_counter),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = String.format(Locale.US, "%.0f mAh", counterMah),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatItem(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TelemetryMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val statusColors = LocalSysoraStatusColors.current

    OutlinedCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (subtitle != null) {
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
}

@Composable
private fun formatTemperature(tempCelsius: Double?, unit: TemperatureUnit): String {
    if (tempCelsius == null) return stringResource(R.string.value_unavailable)
    return when (unit) {
        TemperatureUnit.CELSIUS -> String.format(Locale.US, "%.1f °C", tempCelsius)
        TemperatureUnit.FAHRENHEIT -> {
            val f = tempCelsius * 9.0 / 5.0 + 32.0
            String.format(Locale.US, "%.1f °F", f)
        }
    }
}

@StringRes
private fun statusLabelRes(status: BatteryChargeStatus): Int = when (status) {
    BatteryChargeStatus.CHARGING -> R.string.status_charging
    BatteryChargeStatus.DISCHARGING -> R.string.status_discharging
    BatteryChargeStatus.FULL -> R.string.status_full
    BatteryChargeStatus.NOT_CHARGING -> R.string.status_not_charging
    BatteryChargeStatus.UNKNOWN -> R.string.status_unknown
}

@StringRes
private fun pluggedSourceLabelRes(source: PluggedSource): Int = when (source) {
    PluggedSource.AC -> R.string.source_ac
    PluggedSource.USB -> R.string.source_usb
    PluggedSource.WIRELESS -> R.string.source_wireless
    PluggedSource.DOCK -> R.string.source_dock
    PluggedSource.BATTERY -> R.string.source_battery
}

@StringRes
private fun chargerSpeedLabelRes(speed: ChargerSpeed): Int = when (speed) {
    ChargerSpeed.SLOW -> R.string.speed_slow
    ChargerSpeed.STANDARD -> R.string.speed_standard
    ChargerSpeed.FAST -> R.string.speed_fast
    ChargerSpeed.SUPER_FAST -> R.string.speed_super_fast
    ChargerSpeed.IDLE -> R.string.speed_idle
}

@StringRes
private fun healthLabelRes(health: BatteryHealthStatus): Int = when (health) {
    BatteryHealthStatus.GOOD -> R.string.health_good
    BatteryHealthStatus.OVERHEAT -> R.string.health_overheat
    BatteryHealthStatus.DEAD -> R.string.health_dead
    BatteryHealthStatus.OVER_VOLTAGE -> R.string.health_over_voltage
    BatteryHealthStatus.UNSPECIFIED_FAILURE -> R.string.health_unspecified_failure
    BatteryHealthStatus.COLD -> R.string.health_cold
    BatteryHealthStatus.UNKNOWN -> R.string.health_unknown
}

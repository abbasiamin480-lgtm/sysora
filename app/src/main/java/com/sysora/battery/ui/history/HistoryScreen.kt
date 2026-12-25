package com.sysora.battery.ui.history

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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sysora.battery.R
import com.sysora.battery.data.local.ChargeSessionEntity
import com.sysora.battery.data.local.DischargeSessionEntity
import com.sysora.battery.data.model.ChargerSpeed
import com.sysora.battery.data.model.PluggedSource
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.ui.theme.LocalSysoraStatusColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    onSelectFilter: (HistoryFilter) -> Unit,
    onLoadSampleHistory: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HistoryHeader(
                hasItems = uiState.timelineItems.isNotEmpty(),
                isMockModeEnabled = uiState.isMockModeEnabled,
                onLoadSampleHistory = onLoadSampleHistory,
                onClearHistory = onClearHistory
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val statusColors = LocalSysoraStatusColors.current
                DrainSummaryCard(
                    title = stringResource(R.string.history_screen_on_drain),
                    ratePerHour = uiState.avgScreenOnDrainPerHour,
                    trackedDurationMillis = uiState.totalScreenOnMillis,
                    icon = Icons.Rounded.PhoneAndroid,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                DrainSummaryCard(
                    title = stringResource(R.string.history_screen_off_drain),
                    ratePerHour = uiState.avgScreenOffDrainPerHour,
                    trackedDurationMillis = uiState.totalScreenOffMillis,
                    icon = Icons.Rounded.Bedtime,
                    accentColor = statusColors.charging,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = uiState.filter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(stringResource(filterLabelRes(filter))) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        if (uiState.timelineItems.isEmpty()) {
            item {
                EmptyHistoryCard(
                    onLoadSampleHistory = onLoadSampleHistory
                )
            }
        } else {
            items(
                items = uiState.timelineItems,
                key = { it.itemKey }
            ) { item ->
                when (item) {
                    is HistoryTimelineItem.ChargeItem -> ChargeSessionCard(
                        session = item.session,
                        temperatureUnit = uiState.temperatureUnit
                    )

                    is HistoryTimelineItem.DischargeItem -> DischargeSessionCard(
                        session = item.session,
                        temperatureUnit = uiState.temperatureUnit
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryHeader(
    hasItems: Boolean,
    isMockModeEnabled: Boolean,
    onLoadSampleHistory: () -> Unit,
    onClearHistory: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.history_retention_30d),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isMockModeEnabled || !hasItems) {
                IconButton(onClick = onLoadSampleHistory) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = stringResource(R.string.history_load_sample),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (hasItems) {
                IconButton(onClick = onClearHistory) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.history_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DrainSummaryCard(
    title: String,
    ratePerHour: Double?,
    trackedDurationMillis: Long,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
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
                text = ratePerHour?.let {
                    String.format(Locale.US, "%.1f %%/hr", it)
                } ?: stringResource(R.string.value_unavailable),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = stringResource(
                    R.string.history_tracked_duration,
                    formatDuration(trackedDurationMillis)
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChargeSessionCard(
    session: ChargeSessionEntity,
    temperatureUnit: TemperatureUnit
) {
    val statusColors = LocalSysoraStatusColors.current
    val source = runCatching { PluggedSource.valueOf(session.pluggedSource) }
        .getOrDefault(PluggedSource.AC)
    val speed = runCatching { ChargerSpeed.valueOf(session.chargerSpeed) }
        .getOrDefault(ChargerSpeed.STANDARD)

    val accent = when (speed) {
        ChargerSpeed.SUPER_FAST -> statusColors.superFastCharge
        ChargerSpeed.FAST -> statusColors.fastCharge
        else -> statusColors.healthy
    }

    val durationMs = max(0L, (session.endTimeMillis ?: session.startTimeMillis) - session.startTimeMillis)
    val delta = session.endLevelPercent - session.startLevelPercent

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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(pluggedLabelRes(source)),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            SessionBadge(
                                text = stringResource(speedLabelRes(speed)),
                                color = accent
                            )
                            if (session.isActive) {
                                SessionBadge(
                                    text = stringResource(R.string.history_active_badge),
                                    color = statusColors.charging
                                )
                            }
                        }
                        Text(
                            text = formatTimestamp(session.startTimeMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LevelDeltaPill(
                    startPct = session.startLevelPercent,
                    endPct = session.endLevelPercent,
                    deltaText = if (delta >= 0) "+$delta%" else "$delta%",
                    accent = statusColors.healthy
                )
            }

            HorizontalDivider(color = statusColors.cardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SessionStatColumn(
                    label = stringResource(R.string.history_metric_duration),
                    value = formatDuration(durationMs),
                    modifier = Modifier.weight(1f)
                )
                SessionStatColumn(
                    label = stringResource(R.string.history_metric_mah_added),
                    value = session.mahAddedEstimated?.let {
                        String.format(Locale.US, "+%.0f mAh", it)
                    } ?: stringResource(R.string.value_unavailable),
                    modifier = Modifier.weight(1f)
                )
                SessionStatColumn(
                    label = stringResource(R.string.history_metric_avg_watts),
                    value = session.averageWatts?.let {
                        String.format(Locale.US, "%.1f W", it)
                    } ?: stringResource(R.string.value_unavailable),
                    modifier = Modifier.weight(1f)
                )
                SessionStatColumn(
                    label = stringResource(R.string.history_metric_peak_temp),
                    value = formatTemperature(session.peakTemperatureCelsius, temperatureUnit),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DischargeSessionCard(
    session: DischargeSessionEntity,
    temperatureUnit: TemperatureUnit
) {
    val statusColors = LocalSysoraStatusColors.current
    val delta = session.startLevelPercent - session.endLevelPercent
    val accent = statusColors.charging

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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryStd,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.history_discharge_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (session.isActive) {
                                SessionBadge(
                                    text = stringResource(R.string.history_active_badge),
                                    color = statusColors.charging
                                )
                            }
                        }
                        Text(
                            text = formatTimestamp(session.startTimeMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LevelDeltaPill(
                    startPct = session.startLevelPercent,
                    endPct = session.endLevelPercent,
                    deltaText = if (delta >= 0) "-$delta%" else "+${-delta}%",
                    accent = statusColors.warning
                )
            }

            HorizontalDivider(color = statusColors.cardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SessionStatColumn(
                    label = stringResource(R.string.history_metric_duration),
                    value = formatDuration(session.durationMillis),
                    modifier = Modifier.weight(1f)
                )
                SessionStatColumn(
                    label = stringResource(R.string.history_metric_sot_rate),
                    value = session.screenOnDrainRatePerHour?.let {
                        String.format(Locale.US, "%.1f %%/h", it)
                    } ?: stringResource(R.string.value_unavailable),
                    modifier = Modifier.weight(1f)
                )
                SessionStatColumn(
                    label = stringResource(R.string.history_metric_idle_rate),
                    value = session.screenOffDrainRatePerHour?.let {
                        String.format(Locale.US, "%.1f %%/h", it)
                    } ?: stringResource(R.string.value_unavailable),
                    modifier = Modifier.weight(1f)
                )
                SessionStatColumn(
                    label = stringResource(R.string.history_metric_peak_temp),
                    value = formatTemperature(session.peakTemperatureCelsius, temperatureUnit),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard(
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
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.history_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.history_empty_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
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
    }
}

@Composable
private fun SessionBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun LevelDeltaPill(
    startPct: Int,
    endPct: Int,
    deltaText: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = "$startPct% → $endPct%",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        SessionBadge(text = deltaText, color = accent)
    }
}

@Composable
private fun SessionStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(end = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun formatTemperature(tempCelsius: Double?, unit: TemperatureUnit): String {
    if (tempCelsius == null) return stringResource(R.string.value_unavailable)
    return when (unit) {
        TemperatureUnit.CELSIUS -> String.format(Locale.US, "%.1f °C", tempCelsius)
        TemperatureUnit.FAHRENHEIT -> String.format(Locale.US, "%.1f °F", tempCelsius * 9.0 / 5.0 + 32.0)
    }
}

private fun formatDuration(durationMillis: Long): String {
    val totalMinutes = max(0L, durationMillis / 60_000L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L -> String.format(Locale.US, "%dh %dm", hours, minutes)
        else -> String.format(Locale.US, "%dm", minutes)
    }
}

private fun formatTimestamp(epochMillis: Long): String {
    val formatter = DateTimeFormatter.ofPattern("MMM d • HH:mm", Locale.US)
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(formatter)
}

@StringRes
private fun filterLabelRes(filter: HistoryFilter): Int = when (filter) {
    HistoryFilter.ALL -> R.string.history_filter_all
    HistoryFilter.CHARGING -> R.string.history_filter_charging
    HistoryFilter.DISCHARGING -> R.string.history_filter_discharging
}

@StringRes
private fun pluggedLabelRes(source: PluggedSource): Int = when (source) {
    PluggedSource.AC -> R.string.source_ac
    PluggedSource.USB -> R.string.source_usb
    PluggedSource.WIRELESS -> R.string.source_wireless
    PluggedSource.DOCK -> R.string.source_dock
    PluggedSource.BATTERY -> R.string.source_battery
}

@StringRes
private fun speedLabelRes(speed: ChargerSpeed): Int = when (speed) {
    ChargerSpeed.SLOW -> R.string.speed_slow
    ChargerSpeed.STANDARD -> R.string.speed_standard
    ChargerSpeed.FAST -> R.string.speed_fast
    ChargerSpeed.SUPER_FAST -> R.string.speed_super_fast
    ChargerSpeed.IDLE -> R.string.speed_idle
}

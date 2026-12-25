package com.sysora.battery.ui.history

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sysora.battery.data.local.ChargeSessionEntity
import com.sysora.battery.data.local.DischargeSessionEntity
import com.sysora.battery.data.model.TemperatureUnit
import com.sysora.battery.data.repository.HistoryRepository
import com.sysora.battery.data.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistoryFilter {
    ALL,
    CHARGING,
    DISCHARGING
}

sealed interface HistoryTimelineItem {
    val startTimeMillis: Long
    val itemKey: String

    data class ChargeItem(val session: ChargeSessionEntity) : HistoryTimelineItem {
        override val startTimeMillis: Long get() = session.startTimeMillis
        override val itemKey: String get() = "charge_${session.id}"
    }

    data class DischargeItem(val session: DischargeSessionEntity) : HistoryTimelineItem {
        override val startTimeMillis: Long get() = session.startTimeMillis
        override val itemKey: String get() = "discharge_${session.id}"
    }
}

@Immutable
data class HistoryUiState(
    val filter: HistoryFilter = HistoryFilter.ALL,
    val timelineItems: List<HistoryTimelineItem> = emptyList(),
    val avgScreenOnDrainPerHour: Double? = null,
    val avgScreenOffDrainPerHour: Double? = null,
    val totalScreenOnMillis: Long = 0L,
    val totalScreenOffMillis: Long = 0L,
    val chargeCount30d: Int = 0,
    val totalMahAdded30d: Double = 0.0,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val isMockModeEnabled: Boolean = false
)

class HistoryViewModel(
    private val historyRepository: HistoryRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(HistoryFilter.ALL)

    val uiState: StateFlow<HistoryUiState> = combine(
        historyRepository.observeHistory(days = 30L),
        settingsRepository.preferences,
        selectedFilter
    ) { history, prefs, filter ->
        val items = when (filter) {
            HistoryFilter.ALL -> {
                (history.chargeSessions.map { HistoryTimelineItem.ChargeItem(it) } +
                    history.dischargeSessions.map { HistoryTimelineItem.DischargeItem(it) })
                    .sortedByDescending { it.startTimeMillis }
            }

            HistoryFilter.CHARGING -> {
                history.chargeSessions
                    .map { HistoryTimelineItem.ChargeItem(it) }
                    .sortedByDescending { it.startTimeMillis }
            }

            HistoryFilter.DISCHARGING -> {
                history.dischargeSessions
                    .map { HistoryTimelineItem.DischargeItem(it) }
                    .sortedByDescending { it.startTimeMillis }
            }
        }

        HistoryUiState(
            filter = filter,
            timelineItems = items,
            avgScreenOnDrainPerHour = history.avgScreenOnDrainPerHour,
            avgScreenOffDrainPerHour = history.avgScreenOffDrainPerHour,
            totalScreenOnMillis = history.totalScreenOnMillis,
            totalScreenOffMillis = history.totalScreenOffMillis,
            chargeCount30d = history.chargeSessions.size,
            totalMahAdded30d = history.totalMahAdded30d,
            temperatureUnit = prefs.temperatureUnit,
            isMockModeEnabled = prefs.isMockModeEnabled
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
            initialValue = HistoryUiState()
        )

    fun setFilter(filter: HistoryFilter) {
        selectedFilter.value = filter
    }

    fun loadSampleHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { historyRepository.seedSampleHistory() }
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { historyRepository.clearHistory() }
        }
    }

    companion object {
        fun factory(
            historyRepository: HistoryRepository,
            settingsRepository: SettingsRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HistoryViewModel(historyRepository, settingsRepository) as T
            }
        }
    }
}

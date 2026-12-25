package com.sysora.battery.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "discharge_sessions")
data class DischargeSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val startTimeMillis: Long,
    val endTimeMillis: Long?,
    val startLevelPercent: Int,
    val endLevelPercent: Int,
    val durationMillis: Long,
    val screenOnDurationMillis: Long,
    val screenOffDurationMillis: Long,
    val screenOnLevelDropPercent: Double,
    val screenOffLevelDropPercent: Double,
    val screenOnDrainRatePerHour: Double?,
    val screenOffDrainRatePerHour: Double?,
    val peakTemperatureCelsius: Double?,
    val isActive: Boolean,
    val isMockData: Boolean = false
)

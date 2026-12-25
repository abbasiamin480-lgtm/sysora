package com.sysora.battery.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "charge_sessions")
data class ChargeSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val startTimeMillis: Long,
    val endTimeMillis: Long?,
    val startLevelPercent: Int,
    val endLevelPercent: Int,
    val startChargeCounterMah: Double?,
    val endChargeCounterMah: Double?,
    val mahAddedEstimated: Double?,
    val peakTemperatureCelsius: Double?,
    val averageWatts: Double?,
    val peakWatts: Double?,
    val wattSamplesCount: Int = 0,
    val wattsSum: Double = 0.0,
    val pluggedSource: String,
    val chargerSpeed: String,
    val isActive: Boolean,
    val isMockData: Boolean = false
)

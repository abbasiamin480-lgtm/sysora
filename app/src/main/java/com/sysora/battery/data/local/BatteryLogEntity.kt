package com.sysora.battery.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "battery_logs")
data class BatteryLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestampMillis: Long,
    val levelPercent: Int,
    val status: String,
    val pluggedSource: String,
    val temperatureCelsius: Double?,
    val voltageVolts: Double?,
    val currentMa: Double?,
    val powerWatts: Double?,
    val chargeCounterMah: Double?,
    val healthStatus: String,
    val isMockData: Boolean
)

package com.sysora.battery.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_battery_summaries")
data class DailyBatterySummaryEntity(
    @PrimaryKey
    val dateEpochDay: Long,
    val chargeSessionsCount: Int,
    val dischargeSessionsCount: Int,
    val totalPercentCharged: Int,
    val totalPercentDischarged: Int,
    val totalMahAddedEstimated: Double,
    val peakTemperatureCelsius: Double?,
    val avgScreenOnDrainPerHour: Double?,
    val avgScreenOffDrainPerHour: Double?,
    val avgChargeWatts: Double?,
    val updatedAtMillis: Long
)

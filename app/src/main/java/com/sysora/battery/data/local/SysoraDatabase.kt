package com.sysora.battery.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BatteryLogEntity::class,
        ChargeSessionEntity::class,
        DischargeSessionEntity::class,
        DailyBatterySummaryEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class SysoraDatabase : RoomDatabase() {
    abstract fun batteryLogDao(): BatteryLogDao
    abstract fun batterySessionDao(): BatterySessionDao

    companion object {
        const val DATABASE_NAME = "sysora_battery.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `charge_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `startTimeMillis` INTEGER NOT NULL,
                        `endTimeMillis` INTEGER,
                        `startLevelPercent` INTEGER NOT NULL,
                        `endLevelPercent` INTEGER NOT NULL,
                        `startChargeCounterMah` REAL,
                        `endChargeCounterMah` REAL,
                        `mahAddedEstimated` REAL,
                        `peakTemperatureCelsius` REAL,
                        `averageWatts` REAL,
                        `peakWatts` REAL,
                        `wattSamplesCount` INTEGER NOT NULL,
                        `wattsSum` REAL NOT NULL,
                        `pluggedSource` TEXT NOT NULL,
                        `chargerSpeed` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `isMockData` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `discharge_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `startTimeMillis` INTEGER NOT NULL,
                        `endTimeMillis` INTEGER,
                        `startLevelPercent` INTEGER NOT NULL,
                        `endLevelPercent` INTEGER NOT NULL,
                        `durationMillis` INTEGER NOT NULL,
                        `screenOnDurationMillis` INTEGER NOT NULL,
                        `screenOffDurationMillis` INTEGER NOT NULL,
                        `screenOnLevelDropPercent` REAL NOT NULL,
                        `screenOffLevelDropPercent` REAL NOT NULL,
                        `screenOnDrainRatePerHour` REAL,
                        `screenOffDrainRatePerHour` REAL,
                        `peakTemperatureCelsius` REAL,
                        `isActive` INTEGER NOT NULL,
                        `isMockData` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_battery_summaries` (
                        `dateEpochDay` INTEGER PRIMARY KEY NOT NULL,
                        `chargeSessionsCount` INTEGER NOT NULL,
                        `dischargeSessionsCount` INTEGER NOT NULL,
                        `totalPercentCharged` INTEGER NOT NULL,
                        `totalPercentDischarged` INTEGER NOT NULL,
                        `totalMahAddedEstimated` REAL NOT NULL,
                        `peakTemperatureCelsius` REAL,
                        `avgScreenOnDrainPerHour` REAL,
                        `avgScreenOffDrainPerHour` REAL,
                        `avgChargeWatts` REAL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }
}

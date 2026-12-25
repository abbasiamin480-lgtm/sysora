package com.sysora.battery.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BatteryLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: BatteryLogEntity)

    @Query("SELECT * FROM battery_logs ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 200): Flow<List<BatteryLogEntity>>

    @Query("SELECT COUNT(*) FROM battery_logs")
    fun observeLogCount(): Flow<Int>

    @Query("DELETE FROM battery_logs WHERE timestampMillis < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)
}

package com.sysora.battery.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BatterySessionDao {

    // Charge sessions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChargeSession(session: ChargeSessionEntity): Long

    @Update
    suspend fun updateChargeSession(session: ChargeSessionEntity)

    @Query("SELECT * FROM charge_sessions WHERE isActive = 1 ORDER BY startTimeMillis DESC LIMIT 1")
    suspend fun getActiveChargeSession(): ChargeSessionEntity?

    @Query("SELECT * FROM charge_sessions WHERE startTimeMillis >= :sinceMillis ORDER BY startTimeMillis DESC")
    fun observeChargeSessionsSince(sinceMillis: Long): Flow<List<ChargeSessionEntity>>

    @Query("SELECT * FROM charge_sessions WHERE startTimeMillis >= :sinceMillis ORDER BY startTimeMillis DESC")
    suspend fun getChargeSessionsSince(sinceMillis: Long): List<ChargeSessionEntity>

    @Query("DELETE FROM charge_sessions WHERE id = :id")
    suspend fun deleteChargeSessionById(id: Long)

    @Query("DELETE FROM charge_sessions WHERE startTimeMillis < :cutoffMillis AND isActive = 0")
    suspend fun deleteChargeSessionsOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM charge_sessions")
    suspend fun clearAllChargeSessions()

    // Discharge sessions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDischargeSession(session: DischargeSessionEntity): Long

    @Update
    suspend fun updateDischargeSession(session: DischargeSessionEntity)

    @Query("SELECT * FROM discharge_sessions WHERE isActive = 1 ORDER BY startTimeMillis DESC LIMIT 1")
    suspend fun getActiveDischargeSession(): DischargeSessionEntity?

    @Query("SELECT * FROM discharge_sessions WHERE startTimeMillis >= :sinceMillis ORDER BY startTimeMillis DESC")
    fun observeDischargeSessionsSince(sinceMillis: Long): Flow<List<DischargeSessionEntity>>

    @Query("SELECT * FROM discharge_sessions WHERE startTimeMillis >= :sinceMillis ORDER BY startTimeMillis DESC")
    suspend fun getDischargeSessionsSince(sinceMillis: Long): List<DischargeSessionEntity>

    @Query("DELETE FROM discharge_sessions WHERE id = :id")
    suspend fun deleteDischargeSessionById(id: Long)

    @Query("DELETE FROM discharge_sessions WHERE startTimeMillis < :cutoffMillis AND isActive = 0")
    suspend fun deleteDischargeSessionsOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM discharge_sessions")
    suspend fun clearAllDischargeSessions()

    // Daily summaries
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailySummary(summary: DailyBatterySummaryEntity)

    @Query("SELECT * FROM daily_battery_summaries WHERE dateEpochDay >= :sinceEpochDay ORDER BY dateEpochDay DESC")
    fun observeDailySummariesSince(sinceEpochDay: Long): Flow<List<DailyBatterySummaryEntity>>

    @Query("DELETE FROM daily_battery_summaries WHERE dateEpochDay < :cutoffEpochDay")
    suspend fun deleteDailySummariesOlderThan(cutoffEpochDay: Long)

    @Query("DELETE FROM daily_battery_summaries")
    suspend fun clearAllDailySummaries()
}

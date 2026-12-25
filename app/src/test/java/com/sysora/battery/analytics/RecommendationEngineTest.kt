package com.sysora.battery.analytics

import com.sysora.battery.data.local.ChargeSessionEntity
import com.sysora.battery.data.model.ChargerSpeed
import com.sysora.battery.data.model.PluggedSource
import com.sysora.battery.data.model.UserPreferences
import com.sysora.battery.data.repository.HistoryData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineTest {

    @Test
    fun `generate recommends 80 percent alarm and temp tip when hot full charges dominate`() {
        val charges = (1..4).map { idx ->
            ChargeSessionEntity(
                startTimeMillis = idx * 10_000_000L,
                endTimeMillis = idx * 10_000_000L + 2_000_000L,
                startLevelPercent = 20,
                endLevelPercent = 96,
                startChargeCounterMah = 900.0,
                endChargeCounterMah = 4500.0,
                mahAddedEstimated = 3600.0,
                peakTemperatureCelsius = 41.5,
                averageWatts = 30.0,
                peakWatts = 35.0,
                wattSamplesCount = 10,
                wattsSum = 300.0,
                pluggedSource = PluggedSource.AC.name,
                chargerSpeed = ChargerSpeed.FAST.name,
                isActive = false
            )
        }

        val history = HistoryData(
            chargeSessions = charges,
            avgScreenOffDrainPerHour = 2.6
        )
        val analysis = BatteryHealthEngine.analyze(
            chargeSessions = charges,
            dischargeSessions = emptyList(),
            dailySummaries = emptyList(),
            designCapacityMah = 5000,
            isDualCellBattery = false
        )
        val prefs = UserPreferences(chargeLimitAlertEnabled = false)

        val recs = RecommendationEngine.generate(history, analysis, prefs)
        val types = recs.map { it.type }

        assertTrue(RecommendationType.HIGH_CHARGING_TEMP in types)
        assertTrue(RecommendationType.FREQUENT_FULL_CHARGES in types)
        assertTrue(RecommendationType.HIGH_IDLE_DRAIN in types)
        val fullChargeRec = recs.first { it.type == RecommendationType.FREQUENT_FULL_CHARGES }
        assertEquals(RecommendationAction.ENABLE_80_ALARM, fullChargeRec.action)
    }

    @Test
    fun `generate returns optimal habits when sessions are cool and balanced`() {
        val charges = (1..5).map { idx ->
            ChargeSessionEntity(
                startTimeMillis = idx * 86_400_000L,
                endTimeMillis = idx * 86_400_000L + 2_000_000L,
                startLevelPercent = 25,
                endLevelPercent = 80,
                startChargeCounterMah = 1200.0,
                endChargeCounterMah = 3900.0,
                mahAddedEstimated = 2700.0,
                peakTemperatureCelsius = 33.5,
                averageWatts = 20.0,
                peakWatts = 22.0,
                wattSamplesCount = 10,
                wattsSum = 200.0,
                pluggedSource = PluggedSource.AC.name,
                chargerSpeed = ChargerSpeed.FAST.name,
                isActive = false
            )
        }
        val history = HistoryData(
            chargeSessions = charges,
            avgScreenOffDrainPerHour = 0.8,
            avgScreenOnDrainPerHour = 9.5
        )
        val analysis = BatteryHealthEngine.analyze(
            chargeSessions = charges,
            dischargeSessions = emptyList(),
            dailySummaries = emptyList(),
            designCapacityMah = 5000,
            isDualCellBattery = false
        )
        val prefs = UserPreferences(chargeLimitAlertEnabled = true)

        val recs = RecommendationEngine.generate(history, analysis, prefs)
        assertEquals(1, recs.size)
        assertEquals(RecommendationType.OPTIMAL_HABITS, recs.first().type)
    }
}

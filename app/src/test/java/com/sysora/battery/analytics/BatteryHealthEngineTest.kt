package com.sysora.battery.analytics

import com.sysora.battery.data.local.ChargeSessionEntity
import com.sysora.battery.data.model.ChargerSpeed
import com.sysora.battery.data.model.PluggedSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryHealthEngineTest {

    @Test
    fun `analyze ignores sessions under 20 percent delta`() {
        val now = 1_700_000_000_000L
        val smallSession = chargeSession(
            startMs = now - 3_600_000L,
            endMs = now - 1_800_000L,
            startPct = 50,
            endPct = 65, // +15% < 20%
            mahAdded = 700.0,
            peakTemp = 34.0
        )

        val result = BatteryHealthEngine.analyze(
            chargeSessions = listOf(smallSession),
            dischargeSessions = emptyList(),
            dailySummaries = emptyList(),
            designCapacityMah = 5000,
            isDualCellBattery = false,
            nowMillis = now
        )

        assertNull(result.estimatedCapacityMah)
        assertNull(result.estimatedHealthPercent)
        assertEquals(0, result.validCalibrationSessions)
        assertEquals(ConfidenceLevel.UNCALIBRATED, result.confidenceLevel)
    }

    @Test
    fun `analyze computes weighted capacity health and dual-cell 2x scaling`() {
        val now = 1_700_000_000_000L
        val session1 = chargeSession(
            startMs = now - 5 * 86_400_000L,
            endMs = now - 5 * 86_400_000L + 2_400_000L,
            startPct = 20,
            endPct = 80, // +60%
            mahAdded = 1380.0, // single-cell raw -> 2760 scaled for 60% => 4600 mAh full
            peakTemp = 36.0,
            isMock = false
        )
        val session2 = chargeSession(
            startMs = now - 86_400_000L,
            endMs = now - 86_400_000L + 1_800_000L,
            startPct = 30,
            endPct = 70, // +40%
            mahAdded = 940.0, // single-cell raw -> 1880 scaled for 40% => 4700 mAh full
            peakTemp = 35.0,
            isMock = false
        )

        val result = BatteryHealthEngine.analyze(
            chargeSessions = listOf(session1, session2),
            dischargeSessions = emptyList(),
            dailySummaries = emptyList(),
            designCapacityMah = 5000,
            isDualCellBattery = true,
            nowMillis = now
        )

        // Weighted avg: (4600*60 + 4700*40) / 100 = 4640 mAh -> 92.8%
        assertEquals(4640, result.estimatedCapacityMah)
        assertEquals(92.8, result.estimatedHealthPercent!!, 0.1)
        assertEquals(2, result.validCalibrationSessions)
        assertEquals(ConfidenceLevel.LOW, result.confidenceLevel)
    }

    @Test
    fun `analyze assigns HIGH confidence for 5+ sessions over 14+ days and generates what-if prediction`() {
        val now = 1_700_000_000_000L
        val day = 86_400_000L
        val sessions = listOf(
            chargeSession(now - 20 * day, now - 20 * day + 2_000_000L, 15, 95, 3680.0, 41.5),
            chargeSession(now - 15 * day, now - 15 * day + 2_000_000L, 20, 92, 3312.0, 40.5),
            chargeSession(now - 10 * day, now - 10 * day + 2_000_000L, 25, 90, 2990.0, 39.2),
            chargeSession(now - 5 * day, now - 5 * day + 2_000_000L, 20, 88, 3128.0, 40.8),
            chargeSession(now - 1 * day, now - 1 * day + 2_000_000L, 30, 95, 2990.0, 41.0)
        )

        val result = BatteryHealthEngine.analyze(
            chargeSessions = sessions,
            dischargeSessions = emptyList(),
            dailySummaries = emptyList(),
            designCapacityMah = 5000,
            isDualCellBattery = false,
            nowMillis = now
        )

        assertEquals(5, result.validCalibrationSessions)
        assertEquals(ConfidenceLevel.HIGH, result.confidenceLevel)
        assertNotNull(result.lifespanPrediction)
        val pred = result.lifespanPrediction!!
        assertTrue(pred.optimizedMonthsTo80Percent > pred.estimatedMonthsTo80Percent)
        assertTrue(pred.bonusMonthsIfOptimized > 0)
    }

    private fun chargeSession(
        startMs: Long,
        endMs: Long,
        startPct: Int,
        endPct: Int,
        mahAdded: Double,
        peakTemp: Double,
        isMock: Boolean = true
    ) = ChargeSessionEntity(
        startTimeMillis = startMs,
        endTimeMillis = endMs,
        startLevelPercent = startPct,
        endLevelPercent = endPct,
        startChargeCounterMah = 500.0,
        endChargeCounterMah = 500.0 + mahAdded,
        mahAddedEstimated = mahAdded,
        peakTemperatureCelsius = peakTemp,
        averageWatts = 25.0,
        peakWatts = 30.0,
        wattSamplesCount = 5,
        wattsSum = 125.0,
        pluggedSource = PluggedSource.AC.name,
        chargerSpeed = ChargerSpeed.FAST.name,
        isActive = false,
        isMockData = isMock
    )
}

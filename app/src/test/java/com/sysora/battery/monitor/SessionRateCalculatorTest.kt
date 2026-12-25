package com.sysora.battery.monitor

import com.sysora.battery.data.local.DischargeSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionRateCalculatorTest {

    @Test
    fun `calculateDrainRatePerHour returns null below minimum duration threshold`() {
        assertNull(
            SessionRateCalculator.calculateDrainRatePerHour(
                levelDropPercent = 2.0,
                durationMillis = 60_000L
            )
        )
    }

    @Test
    fun `calculateDrainRatePerHour computes exact hourly rate`() {
        val rate = SessionRateCalculator.calculateDrainRatePerHour(
            levelDropPercent = 12.0,
            durationMillis = 5_400_000L // 1.5 hours
        )
        assertEquals(8.0, rate!!, 0.01)
    }

    @Test
    fun `estimateMahAdded uses counter delta when both counters are valid`() {
        val mah = SessionRateCalculator.estimateMahAdded(
            startCounterMah = 1200.0,
            endCounterMah = 3700.0,
            startLevelPercent = 24,
            endLevelPercent = 74
        )
        assertEquals(2500.0, mah!!, 0.01)
    }

    @Test
    fun `estimateMahAdded falls back to level delta proportion when one counter is missing`() {
        val mah = SessionRateCalculator.estimateMahAdded(
            startCounterMah = null,
            endCounterMah = 4000.0,
            startLevelPercent = 30,
            endLevelPercent = 80
        )
        // 4000 / 0.8 = 5000 full capacity; +50% = 2500 mAh
        assertEquals(2500.0, mah!!, 0.01)
    }

    @Test
    fun `computeWeightedDrainSummary weights across multiple discharge sessions`() {
        val sessions = listOf(
            DischargeSessionEntity(
                startTimeMillis = 0L,
                endTimeMillis = 3_600_000L,
                startLevelPercent = 90,
                endLevelPercent = 78,
                durationMillis = 3_600_000L,
                screenOnDurationMillis = 3_600_000L,
                screenOffDurationMillis = 0L,
                screenOnLevelDropPercent = 12.0,
                screenOffLevelDropPercent = 0.0,
                screenOnDrainRatePerHour = 12.0,
                screenOffDrainRatePerHour = null,
                peakTemperatureCelsius = 35.0,
                isActive = false
            ),
            DischargeSessionEntity(
                startTimeMillis = 10_000_000L,
                endTimeMillis = 20_800_000L,
                startLevelPercent = 80,
                endLevelPercent = 62,
                durationMillis = 10_800_000L,
                screenOnDurationMillis = 3_600_000L,
                screenOffDurationMillis = 7_200_000L,
                screenOnLevelDropPercent = 8.0,
                screenOffLevelDropPercent = 2.0,
                screenOnDrainRatePerHour = 8.0,
                screenOffDrainRatePerHour = 1.0,
                peakTemperatureCelsius = 33.0,
                isActive = false
            )
        )

        val (screenOnRate, screenOnMs) = SessionRateCalculator.computeWeightedDrainSummary(
            sessions,
            screenOn = true
        )
        assertEquals(10.0, screenOnRate!!, 0.01) // (12 + 8) / 2 hours
        assertEquals(7_200_000L, screenOnMs)

        val (screenOffRate, screenOffMs) = SessionRateCalculator.computeWeightedDrainSummary(
            sessions,
            screenOn = false
        )
        assertEquals(1.0, screenOffRate!!, 0.01) // 2 / 2 hours
        assertEquals(7_200_000L, screenOffMs)
    }
}

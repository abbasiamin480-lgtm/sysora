package com.sysora.battery.optimizer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryOptimizerEngineTest {

    @Test
    fun `calculateOptimizationScore decreases with heavy apps and high temp`() {
        val apps = listOf(
            BackgroundAppInfo("a", "A", 60, 0L, true, 85, AppImpactLevel.HIGH),
            BackgroundAppInfo("b", "B", 45, 0L, true, 70, AppImpactLevel.HIGH),
            BackgroundAppInfo("c", "C", 20, 0L, false, 40, AppImpactLevel.MEDIUM)
        )
        val score = BatteryOptimizerScorer.calculateOptimizationScore(
            apps = apps,
            tempCelsius = 43.0,
            isPowerSaveMode = false,
            screenTimeoutMs = 300_000,
            brightness = 240
        )
        // 100 - (20+4=24) - 16 - 8 - 7 = 45
        assertEquals(45, score)
    }

    @Test
    fun `calculateOptimizationScore stays high when clean and cool`() {
        val score = BatteryOptimizerScorer.calculateOptimizationScore(
            apps = emptyList(),
            tempCelsius = 30.0,
            isPowerSaveMode = true,
            screenTimeoutMs = 30_000,
            brightness = 120
        )
        assertTrue(score == 100)
    }

    @Test
    fun `classifyImpact maps thresholds accurately`() {
        assertEquals(AppImpactLevel.HIGH, BatteryOptimizerScorer.classifyImpact(75))
        assertEquals(AppImpactLevel.MEDIUM, BatteryOptimizerScorer.classifyImpact(45))
        assertEquals(AppImpactLevel.LOW, BatteryOptimizerScorer.classifyImpact(15))
    }
}

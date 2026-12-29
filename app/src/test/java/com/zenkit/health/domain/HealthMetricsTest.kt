package com.zenkit.health.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HealthMetricsTest {
    @Test
    fun `stride and distance follow height based walking estimate`() {
        assertEquals(0.7055, HealthMetrics.strideMeters(170), 0.0001)
        assertEquals(7.055, HealthMetrics.distanceKm(10_000, 170), 0.001)
        assertEquals(0.0, HealthMetrics.distanceKm(-50, 170))
    }

    @Test
    fun `calories scale with weight distance and walking factor`() {
        // 65kg × 7.055km × 0.708 ≈ 324.67 kcal
        assertEquals(325, HealthMetrics.caloriesKcal(10_000, 170, 65))
        assertEquals(0, HealthMetrics.caloriesKcal(0, 170, 65))
        assertTrue(HealthMetrics.caloriesKcal(10_000, 170, 80) > HealthMetrics.caloriesKcal(10_000, 170, 65))
    }

    @Test
    fun `estimate reports progress remaining and goal reached`() {
        val half = HealthMetrics.estimate(steps = 4000, targetSteps = 8000, heightCm = 170, weightKg = 65)
        assertEquals(4000, half.steps)
        assertEquals(0.5f, half.progress)
        assertEquals(50, half.progressPercent)
        assertEquals(4000, half.remainingSteps)
        assertFalse(half.goalReached)

        val exceeded = HealthMetrics.estimate(steps = 10_000, targetSteps = 8000, heightCm = 170, weightKg = 65)
        assertEquals(1f, exceeded.progress)
        assertEquals(125, exceeded.progressPercent)
        assertEquals(0, exceeded.remainingSteps)
        assertTrue(exceeded.goalReached)
        assertEquals(7.055, exceeded.distanceKm, 0.001)
    }

    @Test
    fun `bmi follows chinese adult categories and clamps inputs`() {
        assertEquals(22.49, HealthMetrics.bmi(170, 65), 0.01)
        assertEquals(24.22, HealthMetrics.bmi(160, 62), 0.01)
        assertEquals(BmiCategory.UNDERWEIGHT, HealthMetrics.bmiCategory(18.49))
        assertEquals(BmiCategory.NORMAL, HealthMetrics.bmiCategory(18.5))
        assertEquals(BmiCategory.NORMAL, HealthMetrics.bmiCategory(23.9))
        assertEquals(BmiCategory.OVERWEIGHT, HealthMetrics.bmiCategory(24.0))
        assertEquals(BmiCategory.OVERWEIGHT, HealthMetrics.bmiCategory(27.9))
        assertEquals(BmiCategory.OBESE, HealthMetrics.bmiCategory(28.0))
        // 越界输入按规则范围截断：身高 100cm、体重 300kg 得到上限 300；身高 250cm、体重 30kg 得到 4.8
        assertEquals(300.0, HealthMetrics.bmi(10, 999), 0.001)
        assertEquals(4.8, HealthMetrics.bmi(250, 10), 0.001)
    }

    @Test
    fun `rules validate target height and weight ranges`() {
        assertTrue(HealthSettings().isValid)
        assertTrue(HealthRules.isValidTarget(6000))
        assertTrue(HealthRules.isValidTarget(1000))
        assertTrue(HealthRules.isValidTarget(100_000))
        assertFalse(HealthRules.isValidTarget(999))
        assertFalse(HealthRules.isValidTarget(100_001))
        assertTrue(HealthRules.isValidHeight(100))
        assertFalse(HealthRules.isValidHeight(99))
        assertFalse(HealthRules.isValidHeight(251))
        assertTrue(HealthRules.isValidWeight(30))
        assertFalse(HealthRules.isValidWeight(29))
        assertFalse(HealthRules.isValidWeight(301))
        assertFalse(HealthSettings(targetSteps = 10).isValid)
        assertEquals(listOf(6000, 8000, 10000), HealthRules.TARGET_PRESETS)
    }
}

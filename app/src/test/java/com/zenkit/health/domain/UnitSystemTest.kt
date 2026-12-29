package com.zenkit.health.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UnitSystemTest {
    @Test
    fun `distance conversions use exact statute mile and foot factors`() {
        assertEquals(1.0, HealthUnits.milesFromKm(HealthUnits.KM_PER_MILE), 0.000001)
        assertEquals(3.106856, HealthUnits.milesFromKm(5.0), 0.000001)
        assertEquals(0.0, HealthUnits.milesFromKm(0.0), 0.0)
        // 170cm 步幅 0.7055m ≈ 2.3146 英尺
        assertEquals(2.3146, HealthUnits.feetFromMeters(HealthMetrics.strideMeters(170)), 0.0001)
    }

    @Test
    fun `height weight round trip through imperial units`() {
        assertEquals(67, HealthUnits.inchesFromCm(170))
        assertEquals(170, HealthUnits.cmFromInches(67))
        assertEquals(143, HealthUnits.poundsFromKg(65))
        assertEquals(65, HealthUnits.kgFromPounds(143))
        assertEquals(HealthRules.DEFAULT_HEIGHT_CM, HealthUnits.cmFromInches(HealthUnits.inchesFromCm(HealthRules.DEFAULT_HEIGHT_CM)))
        assertEquals(HealthRules.DEFAULT_WEIGHT_KG, HealthUnits.kgFromPounds(HealthUnits.poundsFromKg(HealthRules.DEFAULT_WEIGHT_KG)))
    }

    @Test
    fun `imperial input ranges map onto metric validity bounds`() {
        assertTrue(HealthRules.isValidHeight(HealthUnits.cmFromInches(40)))
        assertFalse(HealthRules.isValidHeight(HealthUnits.cmFromInches(39)))
        assertTrue(HealthRules.isValidHeight(HealthUnits.cmFromInches(98)))
        assertFalse(HealthRules.isValidHeight(HealthUnits.cmFromInches(99)))
        assertTrue(HealthRules.isValidWeight(HealthUnits.kgFromPounds(66)))
        assertFalse(HealthRules.isValidWeight(HealthUnits.kgFromPounds(65)))
        assertTrue(HealthRules.isValidWeight(HealthUnits.kgFromPounds(662)))
        assertFalse(HealthRules.isValidWeight(HealthUnits.kgFromPounds(663)))
    }
}

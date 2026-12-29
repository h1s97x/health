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

    @Test
    fun `unchanged imperial inputs keep the stored metric value without round trip drift`() {
        // 200 cm 显示为 79 in，直接换算回来是 201 cm；输入框没改时必须沿用 200 cm。
        assertEquals(79, HealthUnits.inchesFromCm(200))
        assertEquals(201, HealthUnits.cmFromInches(79))
        assertEquals(200, HealthUnits.heightCmFromInput("79", "79", storedCm = 200, imperial = true))
        assertEquals(200, HealthUnits.heightCmFromInput(" 79 ", "79", storedCm = 200, imperial = true))
        assertEquals(203, HealthUnits.heightCmFromInput("80", "79", storedCm = 200, imperial = true))
        assertTrue(HealthUnits.heightCmFromInput("39", "79", storedCm = 200, imperial = true) == null)
        assertTrue(HealthUnits.heightCmFromInput("", "79", storedCm = 200, imperial = true) == null)

        assertEquals(170, HealthUnits.heightCmFromInput("170", "170", storedCm = 170, imperial = false))
        assertEquals(180, HealthUnits.heightCmFromInput("180", "170", storedCm = 170, imperial = false))
        assertTrue(HealthUnits.heightCmFromInput("99", "170", storedCm = 170, imperial = false) == null)

        assertEquals(70, HealthUnits.weightKgFromInput("154", "154", storedKg = 70, imperial = true))
        assertEquals(68, HealthUnits.weightKgFromInput("150", "154", storedKg = 70, imperial = true))
        assertTrue(HealthUnits.weightKgFromInput("65", "154", storedKg = 70, imperial = true) == null)
        assertEquals(65, HealthUnits.weightKgFromInput("65", "65", storedKg = 65, imperial = false))
        assertTrue(HealthUnits.weightKgFromInput("301", "65", storedKg = 65, imperial = false) == null)
    }
}

package com.zenkit.health.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class HealthTextTest {
    @Test
    fun `step counts use grouped digits and zero stays plain`() {
        assertEquals("0", formatSteps(0))
        assertEquals("999", formatSteps(999))
        assertEquals("1,000", formatSteps(1_000))
        assertEquals("12,345", formatSteps(12_345))
        assertEquals("2,147,483,647", formatSteps(Int.MAX_VALUE))
    }

    @Test
    fun `distance stride and bmi keep two or one decimals`() {
        assertEquals("0.00", formatDistance(0.0))
        assertEquals("7.06", formatDistance(7.056))
        assertEquals("1234.57", formatDistance(1234.5678))
        assertEquals("0.71", formatStride(0.7055))
        assertEquals("22.5", formatBmi(22.49))
        assertEquals("28.0", formatBmi(27.96))
    }

    @Test
    fun `compact steps switch to wan at ten thousand and drop trailing zero decimals`() {
        assertEquals("0", formatCompactSteps(0))
        assertEquals("9,999", formatCompactSteps(9_999))
        assertEquals("1万", formatCompactSteps(10_000))
        assertEquals("1.5万", formatCompactSteps(15_000))
        assertEquals("2万", formatCompactSteps(20_000))
        assertEquals("12.3万", formatCompactSteps(123_456))
        assertEquals("100万", formatCompactSteps(999_999))
        assertEquals("100万", formatCompactSteps(1_000_000))
        assertEquals("214748万", formatCompactSteps(Int.MAX_VALUE))
    }
}

package com.zenkit.health.ui

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HealthMotionTest {
    @Test
    fun `reduce motion is detected only when animator duration scale is zero`() {
        assertTrue(isReduceMotion(0f))
        assertFalse(isReduceMotion(1f))
        assertFalse(isReduceMotion(0.5f))
        assertFalse(isReduceMotion(2f))
        assertFalse(isReduceMotion(-1f))
    }
}

package com.zenkit.health.ui

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertSame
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

    @Test
    fun `motion tokens keep the documented duration ladder and stagger steps`() {
        assertEquals(160, HealthMotion.FAST_MS)
        assertEquals(260, HealthMotion.MEDIUM_MS)
        assertEquals(380, HealthMotion.SLOW_MS)
        assertEquals(560, HealthMotion.EMPHASIZED_MS)
        assertEquals(28, HealthMotion.STAGGER_STEP_MS)
        assertEquals(320, HealthMotion.STAGGER_DURATION_MS)
        assertTrue(HealthMotion.FAST_MS < HealthMotion.MEDIUM_MS)
        assertTrue(HealthMotion.MEDIUM_MS < HealthMotion.SLOW_MS)
        assertTrue(HealthMotion.SLOW_MS < HealthMotion.EMPHASIZED_MS)
    }

    @Test
    fun `easings pin both endpoints stay monotonic and differ from each other`() {
        assertNotEquals(HealthMotion.StandardEasing, HealthMotion.EmphasizedEasing)
        for (easing in listOf(HealthMotion.StandardEasing, HealthMotion.EmphasizedEasing)) {
            assertTrue(abs(easing.transform(0f)) < 1e-4f)
            assertTrue(abs(easing.transform(1f) - 1f) < 1e-4f)
            val samples = listOf(0.25f, 0.5f, 0.75f).map(easing::transform)
            assertTrue(samples.zipWithNext().all { (a, b) -> a < b })
            assertTrue(samples.all { it in 0f..1f })
        }
    }

    @Test
    fun `tween factories apply token durations easing and delay`() {
        val fast: TweenSpec<Float> = HealthMotion.fastTween()
        assertEquals(HealthMotion.FAST_MS, fast.durationMillis)
        assertEquals(0, fast.delay)
        assertSame(HealthMotion.StandardEasing, fast.easing)
        assertEquals(40, HealthMotion.fastTween<Float>(delayMs = 40).delay)

        val medium: TweenSpec<Float> = HealthMotion.mediumTween(delayMs = 12)
        assertEquals(HealthMotion.MEDIUM_MS, medium.durationMillis)
        assertEquals(12, medium.delay)
        assertSame(HealthMotion.StandardEasing, medium.easing)

        val enter: TweenSpec<Float> = HealthMotion.enterTween()
        assertEquals(HealthMotion.SLOW_MS, enter.durationMillis)
        assertEquals(0, enter.delay)
        assertSame(HealthMotion.EmphasizedEasing, enter.easing)
    }

    @Test
    fun `spring presets and spatial spring expose configured damping and stiffness`() {
        val press: SpringSpec<Float> = HealthMotion.PressSpring
        assertEquals(0.55f, press.dampingRatio)
        assertEquals(700f, press.stiffness)

        val settle: SpringSpec<Float> = HealthMotion.SettleSpring
        assertEquals(0.82f, settle.dampingRatio)
        assertEquals(360f, settle.stiffness)

        val defaultSpatial: SpringSpec<Float> = HealthMotion.spatialSpring()
        assertEquals(0.78f, defaultSpatial.dampingRatio)
        assertEquals(420f, defaultSpatial.stiffness)

        val custom: SpringSpec<Float> = HealthMotion.spatialSpring(dampingRatio = 0.9f, stiffness = 200f)
        assertEquals(0.9f, custom.dampingRatio)
        assertEquals(200f, custom.stiffness)
    }
}

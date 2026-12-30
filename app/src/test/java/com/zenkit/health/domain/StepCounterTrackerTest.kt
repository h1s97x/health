package com.zenkit.health.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class StepCounterTrackerTest {
    private val day = 20_000L

    @Test
    fun `first reading only sets baseline and next readings add deltas`() {
        val tracker = StepCounterTracker()
        val first = tracker.onRawValue(12_000f, day)
        assertNotNull(first)
        assertEquals(0, first.deltaSteps)
        assertEquals(SensorBaselineEvent.FIRST_BASELINE, first.event)
        assertEquals(SensorAnchor(12_000, day), tracker.anchor)

        val second = tracker.onRawValue(12_050f, day)!!
        assertEquals(50, second.deltaSteps)
        assertNull(second.event)

        val third = tracker.onRawValue(12_080f, day)!!
        assertEquals(30, third.deltaSteps)
        assertEquals(12_080L, tracker.anchor?.lastRawSteps)

        val unchanged = tracker.onRawValue(12_080f, day)!!
        assertEquals(0, unchanged.deltaSteps)
        assertNull(unchanged.event)
    }

    @Test
    fun `reboot reset on same day credits steps since reboot without negative delta`() {
        val tracker = StepCounterTracker()
        tracker.onRawValue(5_000f, day)

        val reboot = tracker.onRawValue(3f, day)!!
        assertEquals(3, reboot.deltaSteps)
        assertEquals(SensorBaselineEvent.REBOOT_RESET, reboot.event)
        assertEquals(3L, tracker.anchor?.lastRawSteps)

        val next = tracker.onRawValue(25f, day)!!
        assertEquals(22, next.deltaSteps)
        assertNull(next.event)
    }

    @Test
    fun `day change resets baseline so today starts from zero`() {
        val tracker = StepCounterTracker()
        tracker.onRawValue(5_000f, day)

        val newDay = tracker.onRawValue(5_120f, day + 1)!!
        assertEquals(0, newDay.deltaSteps)
        assertEquals(SensorBaselineEvent.DAY_CHANGED, newDay.event)
        assertEquals(SensorAnchor(5_120, day + 1), tracker.anchor)

        val later = tracker.onRawValue(5_150f, day + 1)!!
        assertEquals(30, later.deltaSteps)
    }

    @Test
    fun `day change with lower raw value rebuilds baseline without crediting multi-day reboot steps`() {
        val tracker = StepCounterTracker()
        tracker.onRawValue(8_000f, day)

        val result = tracker.onRawValue(4_000f, day + 1)!!
        assertEquals(0, result.deltaSteps)
        assertEquals(SensorBaselineEvent.REBOOT_RESET, result.event)
        assertEquals(SensorAnchor(4_000, day + 1), tracker.anchor)

        val later = tracker.onRawValue(4_030f, day + 1)!!
        assertEquals(30, later.deltaSteps)
        assertNull(later.event)
        assertEquals(SensorAnchor(4_030, day + 1), tracker.anchor)
    }

    @Test
    fun `multi-day gap with reboot since last reading never dumps all raw steps into today`() {
        val tracker = StepCounterTracker(SensorAnchor(lastRawSteps = 12_000, epochDay = day))

        val result = tracker.onRawValue(5_000f, day + 3)!!
        assertEquals(0, result.deltaSteps)
        assertEquals(SensorBaselineEvent.REBOOT_RESET, result.event)
        assertEquals(SensorAnchor(5_000, day + 3), tracker.anchor)
    }

    @Test
    fun `clock rollback rebuilds baseline instead of recording future steps`() {
        val tracker = StepCounterTracker()
        tracker.onRawValue(3_000f, day)

        val result = tracker.onRawValue(3_100f, day - 1)!!
        assertEquals(0, result.deltaSteps)
        assertEquals(SensorBaselineEvent.DAY_CHANGED, result.event)
        assertEquals(SensorAnchor(3_100, day - 1), tracker.anchor)
    }

    @Test
    fun `invalid readings are ignored and do not move baseline`() {
        val tracker = StepCounterTracker()
        assertNull(tracker.onRawValue(-1f, day))
        assertNull(tracker.onRawValue(Float.NaN, day))
        assertNull(tracker.onRawValue(Float.POSITIVE_INFINITY, day))
        assertNull(tracker.anchor)

        tracker.onRawValue(100f, day)
        assertNull(tracker.onRawValue(-5f, day))
        assertNull(tracker.onRawValue(Float.NaN, day))
        assertEquals(SensorAnchor(100, day), tracker.anchor)
    }

    @Test
    fun `restored anchor counts same day deltas across process restarts`() {
        val tracker = StepCounterTracker()
        tracker.restore(SensorAnchor(lastRawSteps = 700, epochDay = day))

        val result = tracker.onRawValue(760f, day)!!
        assertEquals(60, result.deltaSteps)
        assertNull(result.event)
        assertEquals(760L, tracker.anchor?.lastRawSteps)
    }

    @Test
    fun `invalid saved anchor is discarded and huge delta is clamped`() {
        val tracker = StepCounterTracker(SensorAnchor(-10, day))
        assertNull(tracker.anchor)

        tracker.onRawValue(0f, day)
        val huge = tracker.onRawValue(3_000_000_000f, day)!!
        assertEquals(Int.MAX_VALUE, huge.deltaSteps)
        assertEquals(3_000_000_000L, huge.anchor.lastRawSteps)
    }

    @Test
    fun `fractional readings truncate and reboot to zero still reports reboot`() {
        val tracker = StepCounterTracker()
        assertEquals(SensorAnchor(100, day), tracker.onRawValue(100.9f, day)?.anchor)
        val next = tracker.onRawValue(101.5f, day)!!
        assertEquals(1, next.deltaSteps)
        assertEquals(SensorAnchor(101, day), tracker.anchor)

        val rebootToZero = tracker.onRawValue(0f, day)!!
        assertEquals(0, rebootToZero.deltaSteps)
        assertEquals(SensorBaselineEvent.REBOOT_RESET, rebootToZero.event)
        assertEquals(SensorAnchor(0, day), tracker.anchor)

        val afterReboot = tracker.onRawValue(12.9f, day)!!
        assertEquals(12, afterReboot.deltaSteps)
        assertNull(afterReboot.event)
        assertEquals(SensorAnchor(12, day), tracker.anchor)
    }

    @Test
    fun `reset and restore control the baseline explicitly`() {
        val tracker = StepCounterTracker(SensorAnchor(500, day))
        assertEquals(SensorAnchor(500, day), tracker.anchor)

        tracker.restore(null)
        assertNull(tracker.anchor)
        assertEquals(SensorBaselineEvent.FIRST_BASELINE, tracker.onRawValue(50f, day)?.event)

        tracker.restore(SensorAnchor(-1, day))
        assertNull(tracker.anchor)

        tracker.restore(SensorAnchor(9, day))
        assertEquals(9L, tracker.anchor?.lastRawSteps)
        tracker.reset()
        assertNull(tracker.anchor)
    }

    @Test
    fun `clock rollback with lower raw value rebuilds baseline without crediting steps`() {
        val tracker = StepCounterTracker()
        tracker.onRawValue(5_000f, day)

        val result = tracker.onRawValue(20f, day - 1)!!
        assertEquals(0, result.deltaSteps)
        assertEquals(SensorBaselineEvent.DAY_CHANGED, result.event)
        assertEquals(SensorAnchor(20, day - 1), tracker.anchor)
    }

    @Test
    fun `huge first reading is stored and float precision limits later delta`() {
        val tracker = StepCounterTracker()
        val first = tracker.onRawValue(3_000_000_000f, day)!!
        assertEquals(0, first.deltaSteps)
        assertEquals(3_000_000_000L, first.anchor.lastRawSteps)

        val later = tracker.onRawValue(3_000_000_256f, day)!!
        assertEquals(256, later.deltaSteps)
        assertNull(later.event)
        assertEquals(3_000_000_256L, tracker.anchor?.lastRawSteps)
    }
}

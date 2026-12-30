package com.zenkit.health.widget

import kotlin.test.Test
import kotlin.test.assertEquals

class WidgetFormatterTest {
    @Test
    fun `progress percent handles normal reached and partial values`() {
        assertEquals(0, WidgetFormatter.progressPercent(0, 8_000))
        assertEquals(50, WidgetFormatter.progressPercent(4_000, 8_000))
        assertEquals(125, WidgetFormatter.progressPercent(10_000, 8_000))
        assertEquals(100, WidgetFormatter.progressBarValue(10_000, 8_000))
    }

    @Test
    fun `progress clamps invalid input and avoids overflow`() {
        assertEquals(0, WidgetFormatter.progressPercent(-50, 0))
        assertEquals(Int.MAX_VALUE, WidgetFormatter.progressPercent(Int.MAX_VALUE, 1))
        assertEquals(100, WidgetFormatter.progressBarValue(Int.MAX_VALUE, 1))
        assertEquals(0, WidgetFormatter.progressBarValue(0, Int.MAX_VALUE))
    }
}

package com.zenkit.health.domain

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StepStatisticsTest {
    private val today = LocalDate.of(2026, 12, 28) // 周一

    private fun day(month: Int, dayOfMonth: Int, year: Int = 2026, steps: Int = 0) =
        DailySteps(LocalDate.of(year, month, dayOfMonth).toEpochDay(), steps)

    private val records = listOf(
        day(12, 28, steps = 3000),
        day(12, 27, steps = 5000),
        day(12, 22, steps = 2500),
        day(12, 21, steps = 1000),
        day(12, 14, steps = 9000),
        day(12, 1, steps = 4000),
        day(11, 30, steps = 6000),
        day(12, 29, steps = 7777), // 未来日期（异常数据）不计入
    )

    @Test
    fun `daily summary covers seven days ending today`() {
        val summary = StepStatistics.summarize(records, today, StatsRange.DAY)

        assertEquals(7, summary.points.size)
        assertEquals("12/22", summary.points.first().label)
        assertEquals("12/28", summary.points.last().label)
        assertEquals(2500, summary.points.first().steps)
        assertEquals(3000, summary.points.last().steps)
        assertTrue(summary.points.last().isCurrent)
        assertEquals(1, summary.points.count { it.isCurrent })
        assertEquals(10_500, summary.totalSteps)
        assertEquals(1500, summary.averageSteps)
        assertEquals(5000, summary.bestSteps)
        assertEquals("12月27日 周日", summary.bestLabel)
        assertTrue(summary.hasData)
    }

    @Test
    fun `weekly summary aggregates monday based weeks including current partial week`() {
        val summary = StepStatistics.summarize(records, today, StatsRange.WEEK)

        assertEquals(6, summary.points.size)
        assertEquals(listOf("11/23", "11/30", "12/7", "12/14", "12/21", "12/28"), summary.points.map { it.label })
        assertEquals(listOf(0, 10_000, 0, 9000, 8500, 3000), summary.points.map { it.steps })
        assertEquals("11月30日–12月6日", summary.points[1].fullLabel)
        assertEquals("12月28日–1月3日", summary.points.last().fullLabel)
        assertTrue(summary.points.last().isCurrent)
        assertEquals(30_500, summary.totalSteps)
        assertEquals(5083, summary.averageSteps)
        assertEquals(10_000, summary.bestSteps)
        assertEquals("11月30日–12月6日", summary.bestLabel)
    }

    @Test
    fun `monthly summary aggregates calendar months across year boundary`() {
        val summary = StepStatistics.summarize(records, today, StatsRange.MONTH)

        assertEquals(6, summary.points.size)
        assertEquals(listOf("7月", "8月", "9月", "10月", "11月", "12月"), summary.points.map { it.label })
        assertEquals("2026年12月", summary.points.last().fullLabel)
        assertEquals(listOf(0, 0, 0, 0, 6000, 24_500), summary.points.map { it.steps })
        assertEquals(30_500, summary.totalSteps)
        assertEquals(5083, summary.averageSteps)
        assertEquals("2026年12月", summary.bestLabel)

        val feb = LocalDate.of(2026, 2, 10)
        val crossYear = listOf(
            DailySteps(LocalDate.of(2025, 8, 31).toEpochDay(), 999),
            DailySteps(LocalDate.of(2025, 9, 5).toEpochDay(), 100),
            DailySteps(LocalDate.of(2026, 2, 10).toEpochDay(), 200),
        )
        val result = StepStatistics.summarize(crossYear, feb, StatsRange.MONTH)
        assertEquals(listOf("9月", "10月", "11月", "12月", "1月", "2月"), result.points.map { it.label })
        assertEquals(listOf(100, 0, 0, 0, 0, 200), result.points.map { it.steps })
        assertEquals(300, result.totalSteps)
    }

    @Test
    fun `empty records produce zero summary without best label`() {
        val summary = StepStatistics.summarize(emptyList(), today, StatsRange.DAY)
        assertEquals(7, summary.points.size)
        assertEquals(0, summary.totalSteps)
        assertEquals(0, summary.averageSteps)
        assertEquals(0, summary.bestSteps)
        assertNull(summary.bestLabel)
        assertFalse(summary.hasData)
    }

    @Test
    fun `week comparison reports current versus previous week and weekly goal`() {
        val comparison = StepStatistics.compareWeeks(records, today, dailyTargetSteps = 8000)

        // 本周（12/28 周一起）只有 12/28 的 3000 步；上周 12/21–12/27 共 1000 + 2500 + 5000 步
        assertEquals(3000, comparison.currentWeekSteps)
        assertEquals(8500, comparison.previousWeekSteps)
        assertEquals(-5500, comparison.deltaSteps)
        assertEquals(-65, comparison.deltaPercent)
        assertEquals(56_000, comparison.weeklyGoalSteps)
        assertEquals(5, comparison.goalPercent)
        assertEquals(3000f / 56_000f, comparison.goalProgress, 0.0001f)
    }

    @Test
    fun `week comparison handles missing previous week and exceeded weekly goal`() {
        val onlyCurrent = listOf(
            DailySteps(today.toEpochDay(), 10_000),
            DailySteps(today.minusDays(-1).toEpochDay(), 9999), // 未来日期不计入
        )
        val comparison = StepStatistics.compareWeeks(onlyCurrent, today, dailyTargetSteps = 1000)

        assertEquals(10_000, comparison.currentWeekSteps)
        assertEquals(0, comparison.previousWeekSteps)
        assertEquals(10_000, comparison.deltaSteps)
        assertNull(comparison.deltaPercent)
        assertEquals(7_000, comparison.weeklyGoalSteps)
        assertEquals(143, comparison.goalPercent)
        assertEquals(1f, comparison.goalProgress)
    }

    @Test
    fun `history keeps non zero days newest first`() {
        val history = StepStatistics.history(
            listOf(
                DailySteps(today.toEpochDay(), 100),
                DailySteps(today.minusDays(1).toEpochDay(), 0),
                DailySteps(today.minusDays(2).toEpochDay(), 300),
                DailySteps(today.minusDays(3).toEpochDay(), 200),
            ),
        )
        assertEquals(listOf(100, 300, 200), history.map { it.steps })
        assertTrue(history.zipWithNext().all { (a, b) -> a.epochDay > b.epochDay })
    }

    @Test
    fun `date labels use chinese weekday and relative day names`() {
        assertEquals("周一", StepStatistics.weekdayZh(today.dayOfWeek))
        assertEquals("12月28日 周一", StepStatistics.formatDate(today.toEpochDay()))
        assertEquals("今天", StepStatistics.relativeDate(today.toEpochDay(), today))
        assertEquals("昨天", StepStatistics.relativeDate(today.minusDays(1).toEpochDay(), today))
        assertEquals("12月26日 周六", StepStatistics.relativeDate(today.minusDays(2).toEpochDay(), today))
    }
}

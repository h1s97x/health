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
    fun `week comparison reports catch up steps per remaining day including today`() {
        // today 是周一：本周 3000 步，周目标 56,000，还差 53,000，剩余 7 天（含今天），每天需 7,572 步。
        val monday = StepStatistics.compareWeeks(records, today, dailyTargetSteps = 8_000)
        assertEquals(53_000, monday.remainingSteps)
        assertEquals(7, monday.remainingDays)
        assertEquals(7_572, monday.requiredDailySteps)

        // 周日：本周累计 3000 步，周目标 7000，还差 4000，只剩今天，需 4000 步。
        val sunday = LocalDate.of(2026, 12, 27)
        val sundayRecords = listOf(
            DailySteps(LocalDate.of(2026, 12, 21).toEpochDay(), 1_000),
            DailySteps(LocalDate.of(2026, 12, 27).toEpochDay(), 2_000),
        )
        val onSunday = StepStatistics.compareWeeks(sundayRecords, sunday, dailyTargetSteps = 1_000)
        assertEquals(4_000, onSunday.remainingSteps)
        assertEquals(1, onSunday.remainingDays)
        assertEquals(4_000, onSunday.requiredDailySteps)

        // 周四：剩余 4 天，还差 10,000，向上取整为 2,500；已经达标时剩余与每日需求都为 0。
        val thursday = LocalDate.of(2026, 12, 24)
        val partial = StepStatistics.compareWeeks(
            listOf(DailySteps(LocalDate.of(2026, 12, 24).toEpochDay(), 4_000)),
            thursday,
            dailyTargetSteps = 2_000,
        )
        assertEquals(10_000, partial.remainingSteps)
        assertEquals(4, partial.remainingDays)
        assertEquals(2_500, partial.requiredDailySteps)

        val reached = StepStatistics.compareWeeks(
            listOf(DailySteps(sunday.toEpochDay(), 9_000)),
            sunday,
            dailyTargetSteps = 1_000,
        )
        assertEquals(0, reached.remainingSteps)
        assertEquals(1, reached.remainingDays)
        assertEquals(0, reached.requiredDailySteps)
    }

    @Test
    fun `week catch up suggestion clamps extreme remaining steps without overflow`() {
        val huge = listOf(
            DailySteps(today.toEpochDay(), Int.MAX_VALUE),
            DailySteps(today.minusDays(1).toEpochDay(), Int.MAX_VALUE),
        )
        val comparison = StepStatistics.compareWeeks(huge, today, dailyTargetSteps = Int.MAX_VALUE)
        assertEquals(0, comparison.remainingSteps)
        assertEquals(0, comparison.requiredDailySteps)

        // 目标截断后的周目标大于本周累计时，向上取整结果不能溢出为负数。
        val small = StepStatistics.compareWeeks(
            listOf(DailySteps(today.toEpochDay(), 1)),
            today,
            dailyTargetSteps = Int.MAX_VALUE,
        )
        assertEquals(comparison.weeklyGoalSteps - 1, small.remainingSteps)
        assertEquals(((comparison.weeklyGoalSteps - 1).toLong() + 6) / 7, small.requiredDailySteps.toLong())
        assertTrue(small.requiredDailySteps > 0)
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
    fun `history drops future days when an upper bound is given`() {
        val records = listOf(
            DailySteps(today.toEpochDay(), 100),
            DailySteps(today.minusDays(1).toEpochDay(), 200),
            DailySteps(today.plusDays(1).toEpochDay(), 300),
        )
        assertEquals(listOf(100, 200), StepStatistics.history(records, upToEpochDay = today.toEpochDay()).map { it.steps })
        assertEquals(listOf(300, 100, 200), StepStatistics.history(records).map { it.steps })
    }

    @Test
    fun `date labels use chinese weekday and relative day names`() {
        assertEquals("周一", StepStatistics.weekdayZh(today.dayOfWeek))
        assertEquals("12月28日 周一", StepStatistics.formatDate(today.toEpochDay()))
        assertEquals("今天", StepStatistics.relativeDate(today.toEpochDay(), today))
        assertEquals("昨天", StepStatistics.relativeDate(today.minusDays(1).toEpochDay(), today))
        assertEquals("12月26日 周六", StepStatistics.relativeDate(today.minusDays(2).toEpochDay(), today))
    }

    @Test
    fun `duplicate and negative records are handled defensively`() {
        val dup = listOf(
            DailySteps(today.toEpochDay(), 100),
            DailySteps(today.toEpochDay(), 400),
            DailySteps(today.minusDays(1).toEpochDay(), -50),
        )
        val summary = StepStatistics.summarize(dup, today, StatsRange.DAY)
        assertEquals(400, summary.points.last().steps)
        assertEquals(0, summary.points[5].steps)
        assertEquals(400, summary.totalSteps)
        assertEquals(400, summary.bestSteps)
        assertEquals("12月28日 周一", summary.bestLabel)
    }

    @Test
    fun `week comparison works on sunday and clamps non positive daily target`() {
        val sunday = LocalDate.of(2026, 12, 27)
        val records = listOf(
            DailySteps(LocalDate.of(2026, 12, 21).toEpochDay(), 1_000),
            DailySteps(LocalDate.of(2026, 12, 27).toEpochDay(), 2_000),
            DailySteps(LocalDate.of(2026, 12, 20).toEpochDay(), 5_000),
            DailySteps(LocalDate.of(2026, 12, 14).toEpochDay(), 1_000),
        )
        val comparison = StepStatistics.compareWeeks(records, sunday, dailyTargetSteps = 0)
        assertEquals(3_000, comparison.currentWeekSteps)
        assertEquals(6_000, comparison.previousWeekSteps)
        assertEquals(-3_000, comparison.deltaSteps)
        assertEquals(-50, comparison.deltaPercent)
        assertEquals(7, comparison.weeklyGoalSteps)
        assertEquals(42_857, comparison.goalPercent)
        assertEquals(1f, comparison.goalProgress)

        val negativeTarget = StepStatistics.compareWeeks(records, sunday, dailyTargetSteps = -100)
        assertEquals(7, negativeTarget.weeklyGoalSteps)

        val flat = StepStatistics.compareWeeks(
            listOf(
                DailySteps(LocalDate.of(2026, 12, 21).toEpochDay(), 500),
                DailySteps(LocalDate.of(2026, 12, 20).toEpochDay(), 500),
            ),
            sunday,
            dailyTargetSteps = 1_000,
        )
        assertEquals(500, flat.currentWeekSteps)
        assertEquals(500, flat.previousWeekSteps)
        assertEquals(0, flat.deltaSteps)
        assertEquals(0, flat.deltaPercent)
    }

    @Test
    fun `summaries clamp extreme totals instead of overflowing`() {
        val huge = listOf(
            DailySteps(today.toEpochDay(), Int.MAX_VALUE),
            DailySteps(today.minusDays(1).toEpochDay(), Int.MAX_VALUE),
        )
        val summary = StepStatistics.summarize(huge, today, StatsRange.DAY)
        assertEquals(Int.MAX_VALUE, summary.totalSteps)
        assertEquals(Int.MAX_VALUE, summary.bestSteps)
        assertEquals(Int.MAX_VALUE / 7, summary.averageSteps)

        val comparison = StepStatistics.compareWeeks(huge, today, dailyTargetSteps = 8_000)
        assertEquals(Int.MAX_VALUE, comparison.currentWeekSteps)
        assertEquals(Int.MAX_VALUE, comparison.previousWeekSteps)
        assertEquals(0, comparison.deltaSteps)
        assertEquals(0, comparison.deltaPercent)
        assertEquals(1f, comparison.goalProgress)

        val hugeMonth = StepStatistics.summarize(huge, today, StatsRange.MONTH)
        assertEquals(Int.MAX_VALUE, hugeMonth.totalSteps)

        val hugeTarget = StepStatistics.compareWeeks(huge, today, dailyTargetSteps = Int.MAX_VALUE)
        assertEquals((Int.MAX_VALUE / 7) * 7, hugeTarget.weeklyGoalSteps)
        assertTrue(hugeTarget.weeklyGoalSteps > 0)
        // 极端目标下累计值被截断到 Int.MAX_VALUE，仍高于截断后的周目标，完成度取 100%。
        assertEquals(100, hugeTarget.goalPercent)
        assertEquals(1f, hugeTarget.goalProgress)
    }

    @Test
    fun `out of range epoch days are ignored instead of crashing date conversion`() {
        val weird = listOf(
            DailySteps(Long.MAX_VALUE, 5_000),
            DailySteps(StepStatistics.MAX_SUPPORTED_EPOCH_DAY + 1, 4_000),
            DailySteps(-1L, 3_000),
            DailySteps(today.toEpochDay(), 2_000),
        )
        val summary = StepStatistics.summarize(weird, today, StatsRange.MONTH)
        assertEquals(2_000, summary.totalSteps)
        assertEquals(2_000, summary.bestSteps)
        val fields = StepStatistics.summarize(weird, today, StatsRange.DAY)
        assertEquals(2_000, fields.totalSteps)
        val comparison = StepStatistics.compareWeeks(weird, today, dailyTargetSteps = 8_000)
        assertEquals(2_000, comparison.currentWeekSteps)
        assertEquals(listOf(today.toEpochDay()), StepStatistics.history(weird).map { it.epochDay })
        assertEquals(emptyList(), StepStatistics.history(weird, upToEpochDay = today.toEpochDay() - 1))
    }

    @Test
    fun `insights computes current streak best streak and goal rate`() {
        val day = today.toEpochDay()
        val records = listOf(
            DailySteps(day - 5, 10_000),
            DailySteps(day - 4, 9_000),
            DailySteps(day - 3, 4_000),
            DailySteps(day - 2, 8_000),
            DailySteps(day - 1, 8_500),
            DailySteps(day, 3_000),
            DailySteps(day + 1, 20_000),
            DailySteps(day - 10, 0),
        )
        val insights = StepStatistics.insights(records, today, dailyTargetSteps = 8_000)
        assertEquals(2, insights.currentStreak)
        assertEquals(2, insights.bestStreak)
        assertEquals(4, insights.onTargetDays)
        assertEquals(6, insights.trackedDays)
        assertEquals(67, insights.goalRatePercent)

        val reachedToday = StepStatistics.insights(
            records.filterNot { it.epochDay == day } + DailySteps(day, 8_000),
            today,
            dailyTargetSteps = 8_000,
        )
        assertEquals(3, reachedToday.currentStreak)
        assertEquals(3, reachedToday.bestStreak)
        assertEquals(5, reachedToday.onTargetDays)
        assertEquals(83, reachedToday.goalRatePercent)
    }

    @Test
    fun `insights keeps streak alive before today is reached and handles empty or extreme input`() {
        val day = today.toEpochDay()
        val yesterdayOnly = listOf(
            DailySteps(day - 2, 8_000),
            DailySteps(day - 1, 8_000),
        )
        val ongoing = StepStatistics.insights(yesterdayOnly, today, dailyTargetSteps = 8_000)
        assertEquals(2, ongoing.currentStreak)
        assertEquals(2, ongoing.bestStreak)
        assertEquals(100, ongoing.goalRatePercent)

        val empty = StepStatistics.insights(emptyList(), today, dailyTargetSteps = 8_000)
        assertEquals(GoalInsights(0, 0, 0, 0, 0), empty)

        val weird = listOf(
            DailySteps(Long.MAX_VALUE, 20_000),
            DailySteps(day, 5_000),
        )
        val clampedTarget = StepStatistics.insights(weird, today, dailyTargetSteps = 0)
        assertEquals(1, clampedTarget.trackedDays)
        assertEquals(1, clampedTarget.onTargetDays)
        assertEquals(1, clampedTarget.currentStreak)
        assertEquals(100, clampedTarget.goalRatePercent)
    }

    @Test
    fun `achievements unlock milestones and report capped progress`() {
        val day = today.toEpochDay()
        val records = listOf(
            DailySteps(day - 2, 8_000),
            DailySteps(day - 1, 8_000),
            DailySteps(day, 10_500),
            DailySteps(day + 1, 50_000), // 未来日期不计入
        )
        val achievements = StepStatistics.achievements(records, today, dailyTargetSteps = 8_000).associateBy { it.achievement }
        assertEquals(
            listOf(
                Achievement.FIRST_GOAL,
                Achievement.STREAK_3,
                Achievement.STREAK_7,
                Achievement.SINGLE_DAY_10K,
                Achievement.TOTAL_100_000,
                Achievement.TRACKED_30_DAYS,
            ),
            achievements.keys.toList(),
        )
        assertTrue(achievements.getValue(Achievement.FIRST_GOAL).unlocked)
        assertTrue(achievements.getValue(Achievement.STREAK_3).unlocked)
        assertEquals(3, achievements.getValue(Achievement.STREAK_3).progress)
        val streak7 = achievements.getValue(Achievement.STREAK_7)
        assertFalse(streak7.unlocked)
        assertEquals(3, streak7.progress)
        assertEquals(7, streak7.target)
        assertTrue(achievements.getValue(Achievement.SINGLE_DAY_10K).unlocked)
        assertEquals(10_000, achievements.getValue(Achievement.SINGLE_DAY_10K).progress)
        val total = achievements.getValue(Achievement.TOTAL_100_000)
        assertFalse(total.unlocked)
        assertEquals(26_500, total.progress)
        assertEquals(100_000, total.target)
        val tracked = achievements.getValue(Achievement.TRACKED_30_DAYS)
        assertFalse(tracked.unlocked)
        assertEquals(3, tracked.progress)
        assertEquals(30, tracked.target)
    }

    @Test
    fun `achievements handle empty extreme and target changes defensively`() {
        val empty = StepStatistics.achievements(emptyList(), today, dailyTargetSteps = 8_000)
        assertEquals(6, empty.size)
        assertTrue(empty.none { it.unlocked })
        assertTrue(empty.all { it.progress == 0 })

        // 每日目标调高后，10,500 步不再算达标，首次达标与连续成就会回到未解锁。
        val records = listOf(
            DailySteps(today.toEpochDay(), 10_500),
            DailySteps(Long.MAX_VALUE, 99_999),
        )
        val raised = StepStatistics.achievements(records, today, dailyTargetSteps = 20_000).associateBy { it.achievement }
        assertFalse(raised.getValue(Achievement.FIRST_GOAL).unlocked)
        assertFalse(raised.getValue(Achievement.STREAK_3).unlocked)
        assertTrue(raised.getValue(Achievement.SINGLE_DAY_10K).unlocked)
        assertEquals(1, raised.getValue(Achievement.TRACKED_30_DAYS).progress)

        // 目标为 0 时按 1 处理，极端步数封顶在目标上限内不溢出。
        val huge = StepStatistics.achievements(
            listOf(DailySteps(today.toEpochDay(), Int.MAX_VALUE)),
            today,
            dailyTargetSteps = 0,
        ).associateBy { it.achievement }
        assertTrue(huge.getValue(Achievement.FIRST_GOAL).unlocked)
        assertTrue(huge.getValue(Achievement.SINGLE_DAY_10K).unlocked)
        assertTrue(huge.getValue(Achievement.TOTAL_100_000).unlocked)
        assertEquals(100_000, huge.getValue(Achievement.TOTAL_100_000).progress)
    }

    @Test
    fun `target recommendation uses recent tracked days rounded to nearest 500`() {
        val day = today.toEpochDay()
        val records = listOf(
            DailySteps(day, 6_000),
            DailySteps(day - 13, 8_000), // 窗口最早一天（含）
            DailySteps(day - 14, 100_000), // 窗口外，不计入
            DailySteps(day - 5, 10_000),
            DailySteps(day - 4, 0), // 无步数记录不计入
            DailySteps(day + 1, 9_999), // 未来日期不计入
        )
        val recommendation = StepStatistics.recommendTarget(records, today)
        assertEquals(TargetRecommendation(suggestedSteps = 8_000, averageSteps = 8_000, sampleDays = 3), recommendation)

        // 7,260 四舍五入到 500 的倍数应为 7,500；7,240 应为 7,000。
        val high = listOf(day - 2, day - 1, day).map { DailySteps(it, 7_260) }
        assertEquals(7_500, StepStatistics.recommendTarget(high, today)?.suggestedSteps)
        val low = listOf(day - 2, day - 1, day).map { DailySteps(it, 7_240) }
        assertEquals(7_000, StepStatistics.recommendTarget(low, today)?.suggestedSteps)
    }

    @Test
    fun `target recommendation needs three tracked days and clamps extremes`() {
        val day = today.toEpochDay()
        assertNull(StepStatistics.recommendTarget(emptyList(), today))
        // 同一日期去重后仍只有 2 天记录，不生成推荐。
        val duplicated = listOf(
            DailySteps(day, 8_000),
            DailySteps(day, 8_000),
            DailySteps(day, 8_000),
            DailySteps(day - 1, 8_000),
        )
        assertNull(StepStatistics.recommendTarget(duplicated, today))

        // 日均低于下限时钳到 1,000；极高值不会溢出并钳到 100,000。
        val low = listOf(day - 2, day - 1, day).map { DailySteps(it, 200) }
        assertEquals(1_000, StepStatistics.recommendTarget(low, today)?.suggestedSteps)
        val high = listOf(day - 2, day - 1, day).map { DailySteps(it, Int.MAX_VALUE) }
        val clampedHigh = StepStatistics.recommendTarget(high, today)
        assertEquals(100_000, clampedHigh?.suggestedSteps)
        assertEquals(Int.MAX_VALUE, clampedHigh?.averageSteps)
        assertEquals(3, clampedHigh?.sampleDays)
    }

    @Test
    fun `weekday and month day labels cover every enum value`() {
        assertEquals(
            listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日"),
            java.time.DayOfWeek.entries.map { StepStatistics.weekdayZh(it) },
        )
        assertEquals("1月1日", StepStatistics.formatMonthDay(LocalDate.of(2027, 1, 1)))
        val future = today.plusDays(3)
        assertEquals("12月31日 周四", StepStatistics.relativeDate(future.toEpochDay(), today))
        assertEquals("11月23日–11月29日", StepStatistics.summarize(records, today, StatsRange.WEEK).points.first().fullLabel)
    }
}

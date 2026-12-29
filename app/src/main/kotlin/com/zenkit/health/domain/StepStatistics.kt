package com.zenkit.health.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

enum class StatsRange { DAY, WEEK, MONTH }

data class StatsPoint(
    val key: String,
    val label: String,
    val fullLabel: String,
    val steps: Int,
    val isCurrent: Boolean,
)

data class StatsSummary(
    val range: StatsRange,
    val points: List<StatsPoint>,
    val totalSteps: Int,
    val averageSteps: Int,
    val bestSteps: Int,
    val bestLabel: String?,
    val hasData: Boolean,
)

/** 本周与上周的步数对比，以及相对每周目标（每日目标 × 7）的完成情况。 */
data class WeekComparison(
    val currentWeekSteps: Int,
    val previousWeekSteps: Int,
    /** 本周累计减上周累计。 */
    val deltaSteps: Int,
    /** 相对上周的变化百分比；上周为 0 时无法计算，为 null。 */
    val deltaPercent: Int?,
    /** 每周目标 = 每日目标 × 7。 */
    val weeklyGoalSteps: Int,
    /** 本周累计完成每周目标的百分比，可超过 100。 */
    val goalPercent: Int,
    /** 进度条用的完成比例，限定在 0..1。 */
    val goalProgress: Float,
)

/** 按日 / 周 / 月聚合每日记录，供统计页柱状图与摘要使用。 */
object StepStatistics {
    const val DAY_COUNT = 7
    const val WEEK_COUNT = 6
    const val MONTH_COUNT = 6
    const val DAYS_PER_WEEK = 7

    /** LocalDate 支持的最大 epochDay；超出会让日期换算抛异常，聚合与列表统一过滤掉这类异常记录。 */
    val MAX_SUPPORTED_EPOCH_DAY: Long = LocalDate.MAX.toEpochDay()

    fun summarize(records: List<DailySteps>, today: LocalDate, range: StatsRange): StatsSummary {
        val usable = records
            .filter { it.steps > 0 && it.epochDay in 0L..MAX_SUPPORTED_EPOCH_DAY && it.epochDay <= today.toEpochDay() }
            .associate { it.epochDay to it.steps }
        val points = when (range) {
            StatsRange.DAY -> dailyPoints(usable, today)
            StatsRange.WEEK -> weeklyPoints(usable, today)
            StatsRange.MONTH -> monthlyPoints(usable, today)
        }
        val total = points.sumSteps()
        val best = points.maxOfOrNull { it.steps } ?: 0
        val bestPoint = points.firstOrNull { it.steps == best && best > 0 }
        return StatsSummary(
            range = range,
            points = points,
            totalSteps = total,
            averageSteps = total / points.size.coerceAtLeast(1),
            bestSteps = best,
            bestLabel = bestPoint?.fullLabel,
            hasData = best > 0,
        )
    }

    /** 按周一起算的「本周 vs 上周」对比：本周只统计到今天，未来日期不计入。 */
    fun compareWeeks(records: List<DailySteps>, today: LocalDate, dailyTargetSteps: Int): WeekComparison {
        val usable = records
            .filter { it.steps > 0 && it.epochDay in 0L..MAX_SUPPORTED_EPOCH_DAY && it.epochDay <= today.toEpochDay() }
            .associate { it.epochDay to it.steps }
        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val previousWeekStart = currentWeekStart.minusWeeks(1)
        val current = sumRange(usable, currentWeekStart.toEpochDay(), today.toEpochDay())
        val previous = sumRange(usable, previousWeekStart.toEpochDay(), currentWeekStart.minusDays(1).toEpochDay())
        val delta = current - previous
        // 先按 7 的倍数上限截断，避免异常大的每日目标乘 7 溢出成负数。
        val weeklyGoal = dailyTargetSteps.coerceIn(1, Int.MAX_VALUE / DAYS_PER_WEEK) * DAYS_PER_WEEK
        return WeekComparison(
            currentWeekSteps = current,
            previousWeekSteps = previous,
            deltaSteps = delta,
            deltaPercent = if (previous > 0) Math.round(delta * 100.0 / previous).toInt() else null,
            weeklyGoalSteps = weeklyGoal,
            goalPercent = Math.round(current * 100.0 / weeklyGoal).toInt(),
            goalProgress = (current.toDouble() / weeklyGoal).coerceIn(0.0, 1.0).toFloat(),
        )
    }

    /**
     * 历史列表：只保留有步数的日期，按日期倒序。
     * 传入 [upToEpochDay] 时同时忽略未来日期，与统计页保持一致（备份导入可能带进未来日期）。
     */
    fun history(records: List<DailySteps>, upToEpochDay: Long? = null): List<DailySteps> =
        records
            .filter {
                it.steps > 0 &&
                    it.epochDay in 0L..MAX_SUPPORTED_EPOCH_DAY &&
                    (upToEpochDay == null || it.epochDay <= upToEpochDay)
            }
            .sortedByDescending { it.epochDay }

    fun weekdayZh(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.MONDAY -> "周一"
        DayOfWeek.TUESDAY -> "周二"
        DayOfWeek.WEDNESDAY -> "周三"
        DayOfWeek.THURSDAY -> "周四"
        DayOfWeek.FRIDAY -> "周五"
        DayOfWeek.SATURDAY -> "周六"
        DayOfWeek.SUNDAY -> "周日"
    }

    fun formatDate(epochDay: Long): String {
        val date = LocalDate.ofEpochDay(epochDay)
        return "${formatMonthDay(date)} ${weekdayZh(date.dayOfWeek)}"
    }

    fun formatMonthDay(date: LocalDate): String = "${date.monthValue}月${date.dayOfMonth}日"

    fun relativeDate(epochDay: Long, today: LocalDate): String = when (epochDay) {
        today.toEpochDay() -> "今天"
        today.minusDays(1).toEpochDay() -> "昨天"
        else -> formatDate(epochDay)
    }

    private fun dailyPoints(byDay: Map<Long, Int>, today: LocalDate): List<StatsPoint> {
        val start = today.minusDays((DAY_COUNT - 1).toLong())
        return (0 until DAY_COUNT).map { offset ->
            val date = start.plusDays(offset.toLong())
            val epochDay = date.toEpochDay()
            StatsPoint(
                key = epochDay.toString(),
                label = "${date.monthValue}/${date.dayOfMonth}",
                fullLabel = formatMonthDay(date) + " " + weekdayZh(date.dayOfWeek),
                steps = byDay[epochDay] ?: 0,
                isCurrent = date == today,
            )
        }
    }

    private fun weeklyPoints(byDay: Map<Long, Int>, today: LocalDate): List<StatsPoint> {
        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (WEEK_COUNT - 1 downTo 0).map { weeksAgo ->
            val start = currentWeekStart.minusWeeks(weeksAgo.toLong())
            val end = start.plusDays(6)
            val sum = sumRange(byDay, start.toEpochDay(), minOf(end.toEpochDay(), today.toEpochDay()))
            StatsPoint(
                key = "week-${start.toEpochDay()}",
                label = "${start.monthValue}/${start.dayOfMonth}",
                fullLabel = "${formatMonthDay(start)}–${formatMonthDay(end)}",
                steps = sum,
                isCurrent = weeksAgo == 0,
            )
        }
    }

    private fun monthlyPoints(byDay: Map<Long, Int>, today: LocalDate): List<StatsPoint> {
        val currentMonth = YearMonth.from(today)
        val totals = mutableMapOf<YearMonth, Int>()
        byDay.forEach { (epochDay, steps) ->
            val month = YearMonth.from(LocalDate.ofEpochDay(epochDay))
            totals[month] = ((totals[month] ?: 0).toLong() + steps).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        }
        return (MONTH_COUNT - 1 downTo 0).map { monthsAgo ->
            val month = currentMonth.minusMonths(monthsAgo.toLong())
            StatsPoint(
                key = month.toString(),
                label = "${month.monthValue}月",
                fullLabel = "${month.year}年${month.monthValue}月",
                steps = totals[month] ?: 0,
                isCurrent = monthsAgo == 0,
            )
        }
    }

    private fun sumRange(byDay: Map<Long, Int>, startEpochDay: Long, endEpochDay: Long): Int {
        var total = 0L
        byDay.forEach { (epochDay, steps) ->
            if (epochDay in startEpochDay..endEpochDay) total += steps
        }
        return total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    private fun List<StatsPoint>.sumSteps(): Int {
        var total = 0L
        forEach { total += it.steps }
        return total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }
}

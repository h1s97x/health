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

/** 按日 / 周 / 月聚合每日记录，供统计页柱状图与摘要使用。 */
object StepStatistics {
    const val DAY_COUNT = 7
    const val WEEK_COUNT = 6
    const val MONTH_COUNT = 6

    fun summarize(records: List<DailySteps>, today: LocalDate, range: StatsRange): StatsSummary {
        val usable = records
            .filter { it.steps > 0 && it.epochDay <= today.toEpochDay() }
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

    /** 历史列表：只保留有步数的日期，按日期倒序。 */
    fun history(records: List<DailySteps>): List<DailySteps> =
        records.filter { it.steps > 0 }.sortedByDescending { it.epochDay }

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

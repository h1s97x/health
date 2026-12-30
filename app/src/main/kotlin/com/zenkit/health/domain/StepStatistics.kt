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
    /** 距离本周目标还差的步数；已达成时为 0。 */
    val remainingSteps: Int,
    /** 本周剩余可计步的自然日数（含今天，周一为 7、周日为 1）。 */
    val remainingDays: Int,
    /** 若要在本周内达成周目标，剩余天数里平均每天至少还需走的步数；已达成时为 0。 */
    val requiredDailySteps: Int,
)

/** 基于已存记录聚合的每日目标洞察：连续达标天数与整体达标率。 */
data class GoalInsights(
    /** 截至今天（今天尚未达标时从昨天起算）的连续达标天数。 */
    val currentStreak: Int,
    /** 历史最长连续达标天数。 */
    val bestStreak: Int,
    /** 有步数记录且达到每日目标的天数。 */
    val onTargetDays: Int,
    /** 有步数记录（步数 > 0 且日期不晚于今天）的天数。 */
    val trackedDays: Int,
    /** 达标天数占已记录天数的百分比（四舍五入，0–100）。 */
    val goalRatePercent: Int,
)

/** 可解锁的成就徽章，全部基于本机已存步数记录与当前每日目标聚合。 */
enum class Achievement {
    FIRST_GOAL,
    STREAK_3,
    STREAK_7,
    SINGLE_DAY_10K,
    TOTAL_100_000,
    TRACKED_30_DAYS,
}

/** 单个成就的解锁状态与进度；[progress] 不会超过 [target]。 */
data class AchievementProgress(
    val achievement: Achievement,
    val unlocked: Boolean,
    val progress: Int,
    val target: Int,
)

/** 基于近期记录推算的每日目标建议。 */
data class TargetRecommendation(
    /** 四舍五入到 500 步并限制在 1,000–100,000 步后的建议目标。 */
    val suggestedSteps: Int,
    /** 窗口内记录日的日均步数（四舍五入）。 */
    val averageSteps: Int,
    /** 参与统计的记录天数。 */
    val sampleDays: Int,
)

/** 按日 / 周 / 月聚合每日记录，供统计页柱状图与摘要使用。 */
object StepStatistics {
    const val DAY_COUNT = 7
    const val WEEK_COUNT = 6
    const val MONTH_COUNT = 6
    const val DAYS_PER_WEEK = 7
    const val RECOMMENDATION_WINDOW_DAYS = 14
    const val RECOMMENDATION_MIN_DAYS = 3
    const val RECOMMENDATION_ROUND_STEP = 500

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
        val remainingSteps = (weeklyGoal - current).coerceAtLeast(0)
        val remainingDays = DAYS_PER_WEEK - (today.dayOfWeek.value - 1)
        val requiredDailySteps = if (remainingSteps == 0) {
            0
        } else {
            ((remainingSteps.toLong() + remainingDays - 1) / remainingDays)
                .coerceAtMost(Int.MAX_VALUE.toLong())
                .toInt()
        }
        return WeekComparison(
            currentWeekSteps = current,
            previousWeekSteps = previous,
            deltaSteps = delta,
            deltaPercent = if (previous > 0) Math.round(delta * 100.0 / previous).toInt() else null,
            weeklyGoalSteps = weeklyGoal,
            goalPercent = Math.round(current * 100.0 / weeklyGoal).toInt(),
            goalProgress = (current.toDouble() / weeklyGoal).coerceIn(0.0, 1.0).toFloat(),
            remainingSteps = remainingSteps,
            remainingDays = remainingDays,
            requiredDailySteps = requiredDailySteps,
        )
    }

    /**
     * 每日目标洞察：只统计有步数（> 0）且日期不晚于今天的记录；目标值按至少 1 处理，避免除零。
     * 当前连续天数在今天尚未达标时从昨天往前数，避免进行中的一天提前中断已有连击；
     * 历史最长连续天数按自然日连续计算，缺记录或未达标都会中断。
     */
    fun insights(records: List<DailySteps>, today: LocalDate, dailyTargetSteps: Int): GoalInsights {
        val target = dailyTargetSteps.coerceAtLeast(1)
        val todayEpoch = today.toEpochDay()
        val usable = records
            .filter { it.steps > 0 && it.epochDay in 0L..MAX_SUPPORTED_EPOCH_DAY && it.epochDay <= todayEpoch }
            .associate { it.epochDay to it.steps }
        val reachedDays = usable.filterValues { it >= target }.keys.sorted()
        var bestStreak = 0
        var running = 0
        var previousDay: Long? = null
        reachedDays.forEach { day ->
            val prev = previousDay
            running = if (prev != null && day == prev + 1L) running + 1 else 1
            if (running > bestStreak) bestStreak = running
            previousDay = day
        }
        var currentStreak = 0
        var cursor = if ((usable[todayEpoch] ?: 0) >= target) todayEpoch else todayEpoch - 1
        while ((usable[cursor] ?: 0) >= target) {
            currentStreak++
            cursor--
        }
        val onTargetDays = reachedDays.size
        return GoalInsights(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            onTargetDays = onTargetDays,
            trackedDays = usable.size,
            goalRatePercent = if (usable.isEmpty()) 0 else Math.round(onTargetDays * 100.0 / usable.size).toInt(),
        )
    }

    /**
     * 按最近 [RECOMMENDATION_WINDOW_DAYS] 天（含今天）内有步数的记录推算每日目标：
     * 记录天数不足 [RECOMMENDATION_MIN_DAYS] 时返回 null；否则取日均步数四舍五入到最近的 500 步，
     * 并限制在 [HealthRules.MIN_TARGET_STEPS]–[HealthRules.MAX_TARGET_STEPS] 之间。
     */
    fun recommendTarget(records: List<DailySteps>, today: LocalDate): TargetRecommendation? {
        val todayEpoch = today.toEpochDay()
        val startEpoch = todayEpoch - (RECOMMENDATION_WINDOW_DAYS - 1)
        val recent = records
            .filter {
                it.steps > 0 &&
                    it.epochDay in 0L..MAX_SUPPORTED_EPOCH_DAY &&
                    it.epochDay in startEpoch..todayEpoch
            }
            .associate { it.epochDay to it.steps }
        if (recent.size < RECOMMENDATION_MIN_DAYS) return null
        val sum = recent.values.fold(0L) { acc, steps -> acc + steps }
        val average = ((sum + recent.size / 2) / recent.size)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        val suggested = ((average.toLong() + RECOMMENDATION_ROUND_STEP / 2) / RECOMMENDATION_ROUND_STEP * RECOMMENDATION_ROUND_STEP)
            .coerceIn(HealthRules.MIN_TARGET_STEPS.toLong(), HealthRules.MAX_TARGET_STEPS.toLong())
            .toInt()
        return TargetRecommendation(
            suggestedSteps = suggested,
            averageSteps = average,
            sampleDays = recent.size,
        )
    }

    /**
     * 成就徽章进度：只统计有步数（> 0）且日期不晚于今天的记录，目标值按至少 1 处理。
     * 连续类与「首次达标」成就按当前每日目标计算；单日万步、累计步数与记录天数与目标无关。
     */
    fun achievements(
        records: List<DailySteps>,
        today: LocalDate,
        dailyTargetSteps: Int,
    ): List<AchievementProgress> {
        val todayEpoch = today.toEpochDay()
        val usable = records
            .filter { it.steps > 0 && it.epochDay in 0L..MAX_SUPPORTED_EPOCH_DAY && it.epochDay <= todayEpoch }
            .associate { it.epochDay to it.steps }
        val insights = insights(records, today, dailyTargetSteps)
        val bestDaySteps = usable.values.maxOrNull() ?: 0
        val totalSteps = usable.values
            .fold(0L) { acc, steps -> acc + steps }
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        fun status(achievement: Achievement, progress: Int, target: Int): AchievementProgress {
            val clamped = progress.coerceIn(0, target)
            return AchievementProgress(
                achievement = achievement,
                unlocked = clamped >= target,
                progress = clamped,
                target = target,
            )
        }
        return listOf(
            status(Achievement.FIRST_GOAL, insights.onTargetDays, 1),
            status(Achievement.STREAK_3, insights.bestStreak, 3),
            status(Achievement.STREAK_7, insights.bestStreak, 7),
            status(Achievement.SINGLE_DAY_10K, bestDaySteps, 10_000),
            status(Achievement.TOTAL_100_000, totalSteps, 100_000),
            status(Achievement.TRACKED_30_DAYS, usable.size, 30),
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

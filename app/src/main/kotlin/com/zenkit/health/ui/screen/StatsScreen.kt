package com.zenkit.health.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zenkit.health.R
import com.zenkit.health.domain.Achievement
import com.zenkit.health.domain.AchievementProgress
import com.zenkit.health.domain.GoalInsights
import com.zenkit.health.domain.StatsRange
import com.zenkit.health.domain.StatsSummary
import com.zenkit.health.domain.StepStatistics
import com.zenkit.health.domain.WeekComparison
import com.zenkit.health.ui.HealthMotion
import com.zenkit.health.ui.HealthUiState
import com.zenkit.health.ui.ShimmerBox
import com.zenkit.health.ui.components.EmptyState
import com.zenkit.health.ui.components.HealthCard
import com.zenkit.health.ui.components.HealthGlyph
import com.zenkit.health.ui.components.HealthIcon
import com.zenkit.health.ui.components.MiniProgressBar
import com.zenkit.health.ui.components.SegmentedControl
import com.zenkit.health.ui.components.StepBarChart
import com.zenkit.health.ui.formatSteps
import com.zenkit.health.ui.staggeredAppear
import com.zenkit.health.ui.theme.HealthDesign
import com.zenkit.health.ui.theme.HealthPillShape
import java.time.LocalDate

private fun StatsRange.labelRes(): Int = when (this) {
    StatsRange.DAY -> R.string.stats_range_day
    StatsRange.WEEK -> R.string.stats_range_week
    StatsRange.MONTH -> R.string.stats_range_month
}

private fun StatsRange.chartTagRes(): Int = when (this) {
    StatsRange.DAY -> R.string.stats_chart_tag_day
    StatsRange.WEEK -> R.string.stats_chart_tag_week
    StatsRange.MONTH -> R.string.stats_chart_tag_month
}

private fun StatsRange.averageLabelRes(): Int = when (this) {
    StatsRange.DAY -> R.string.stats_average_day
    StatsRange.WEEK -> R.string.stats_average_week
    StatsRange.MONTH -> R.string.stats_average_month
}

private fun Achievement.titleRes(): Int = when (this) {
    Achievement.FIRST_GOAL -> R.string.achievement_first_goal_title
    Achievement.STREAK_3 -> R.string.achievement_streak_3_title
    Achievement.STREAK_7 -> R.string.achievement_streak_7_title
    Achievement.SINGLE_DAY_10K -> R.string.achievement_single_day_10k_title
    Achievement.TOTAL_100_000 -> R.string.achievement_total_100k_title
    Achievement.TRACKED_30_DAYS -> R.string.achievement_tracked_30_days_title
}

private fun Achievement.descriptionRes(): Int = when (this) {
    Achievement.FIRST_GOAL -> R.string.achievement_first_goal_desc
    Achievement.STREAK_3 -> R.string.achievement_streak_3_desc
    Achievement.STREAK_7 -> R.string.achievement_streak_7_desc
    Achievement.SINGLE_DAY_10K -> R.string.achievement_single_day_10k_desc
    Achievement.TOTAL_100_000 -> R.string.achievement_total_100k_desc
    Achievement.TRACKED_30_DAYS -> R.string.achievement_tracked_30_days_desc
}

private fun Achievement.glyph(): HealthGlyph = when (this) {
    Achievement.FIRST_GOAL -> HealthGlyph.TARGET
    Achievement.STREAK_3, Achievement.STREAK_7 -> HealthGlyph.FLAME
    Achievement.SINGLE_DAY_10K -> HealthGlyph.STEPS
    Achievement.TOTAL_100_000 -> HealthGlyph.ROUTE
    Achievement.TRACKED_30_DAYS -> HealthGlyph.HISTORY
}

/** 统计页：日 / 周 / 月切换，总累计与均值/最高摘要，以及步数趋势柱状图（无数据时展示空状态）。 */
@Composable
fun StatsScreen(state: HealthUiState) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val ranges = StatsRange.entries
    var rangeIndex by rememberSaveable { mutableIntStateOf(0) }
    val range = ranges[rangeIndex]
    val rangeLabels = ranges.map { stringResource(it.labelRes()) }
    val today = remember(state.todayEpochDay) { LocalDate.ofEpochDay(state.todayEpochDay) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            Column(modifier = Modifier.staggeredAppear(0)) {
                Text(
                    text = stringResource(R.string.stats_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onBackground,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.stats_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                )
            }
        }
        item(key = "range") {
            SegmentedControl(
                options = rangeLabels,
                selectedIndex = rangeIndex,
                onSelect = { rangeIndex = it },
                modifier = Modifier.staggeredAppear(1),
            )
        }
        item(key = "content") {
            AnimatedContent(
                targetState = state.loaded,
                modifier = Modifier.staggeredAppear(2),
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(120)) },
                label = "statsLoaded",
            ) { loaded ->
                if (!loaded) {
                    StatsSkeleton()
                } else {
                    AnimatedContent(
                        targetState = range,
                        transitionSpec = {
                            (fadeIn(HealthMotion.mediumTween()) + slideInVertically(HealthMotion.mediumTween()) { it / 20 }) togetherWith
                                fadeOut(HealthMotion.fastTween())
                        },
                        label = "statsContent",
                    ) { target ->
                        val summary = remember(state.days, today, target) {
                            StepStatistics.summarize(state.days, today, target)
                        }
                        val weekComparison = remember(state.days, today, state.settings.targetSteps) {
                            StepStatistics.compareWeeks(state.days, today, state.settings.targetSteps)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SummaryCard(summary)
                            if (target == StatsRange.WEEK) {
                                WeekCompareCard(weekComparison)
                            }
                            ChartCard(summary)
                        }
                    }
                }
            }
        }
        item(key = "insights") {
            if (state.loaded) {
                val insights = remember(state.days, today, state.settings.targetSteps) {
                    StepStatistics.insights(state.days, today, state.settings.targetSteps)
                }
                GoalInsightsCard(insights)
            }
        }
        item(key = "achievements") {
            if (state.loaded) {
                val achievements = remember(state.days, today, state.settings.targetSteps) {
                    StepStatistics.achievements(state.days, today, state.settings.targetSteps)
                }
                AchievementsCard(achievements)
            }
        }
    }
}

/** 成就徽章：基于已存每日记录与当前目标展示 6 个里程碑的解锁状态和进度。 */
@Composable
private fun AchievementsCard(achievements: List<AchievementProgress>) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    HealthCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.stats_achievements_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(
                    R.string.stats_achievements_count,
                    achievements.count { it.unlocked },
                    achievements.size,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = palette.mutedText,
                maxLines = 1,
            )
        }
        achievements.forEachIndexed { index, item ->
            if (index > 0) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = palette.divider, thickness = 1.dp)
            }
            Spacer(Modifier.height(10.dp))
            AchievementRow(item)
        }
    }
}

@Composable
private fun AchievementRow(item: AchievementProgress) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (item.unlocked) palette.successContainer else palette.surfaceAlt),
            contentAlignment = Alignment.Center,
        ) {
            HealthIcon(
                glyph = item.achievement.glyph(),
                modifier = Modifier.size(18.dp),
                tint = if (item.unlocked) palette.successContent else palette.mutedText,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(item.achievement.titleRes()),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (item.unlocked) colors.onSurface else palette.mutedText,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(item.achievement.descriptionRes()),
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (item.unlocked) {
            Box(
                modifier = Modifier
                    .clip(HealthPillShape)
                    .background(palette.successContainer)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.stats_achievements_unlocked),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.successContent,
                    maxLines = 1,
                )
            }
        } else {
            Text(
                text = stringResource(
                    R.string.stats_achievements_progress,
                    formatSteps(item.progress),
                    formatSteps(item.target),
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = palette.mutedText,
                maxLines = 1,
            )
        }
    }
}

/** 每日目标洞察：当前连续达标、最长连续达标与整体达标率（基于已存每日步数聚合）。 */
@Composable
private fun GoalInsightsCard(insights: GoalInsights) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    HealthCard {
        Text(
            text = stringResource(R.string.stats_insights_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
        )
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            InsightMetric(
                label = stringResource(R.string.stats_insights_current),
                value = stringResource(R.string.stats_insights_days_value, insights.currentStreak),
                modifier = Modifier.weight(1f),
            )
            InsightMetric(
                label = stringResource(R.string.stats_insights_best),
                value = stringResource(R.string.stats_insights_days_value, insights.bestStreak),
                modifier = Modifier.weight(1f),
            )
            InsightMetric(
                label = stringResource(R.string.stats_insights_rate),
                value = stringResource(R.string.stats_insights_rate_value, insights.goalRatePercent),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))
        MiniProgressBar(
            progress = insights.goalRatePercent / 100f,
            tint = if (insights.goalRatePercent >= 100) palette.goalEnd else colors.primary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(
                R.string.stats_insights_summary,
                insights.onTargetDays,
                insights.trackedDays,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedText,
        )
    }
}

@Composable
private fun InsightMetric(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.mutedText,
            maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun SummaryCard(summary: StatsSummary) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    HealthCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.stats_total),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedText,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatSteps(summary.totalSteps),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.stats_unit_steps),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(palette.successContainer),
                contentAlignment = Alignment.Center,
            ) {
                HealthIcon(glyph = HealthGlyph.CHART, modifier = Modifier.size(22.dp), tint = palette.successContent)
            }
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = palette.divider, thickness = 1.dp)
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(summary.range.averageLabelRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedText,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatSteps(summary.averageSteps),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.stats_best),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedText,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (summary.bestSteps > 0) formatSteps(summary.bestSteps) else "—",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                )
                if (summary.bestSteps > 0 && summary.bestLabel != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = summary.bestLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedText,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** 周视图专属：本周累计与上周对比、相对每周目标（每日目标 × 7）的完成进度。 */
@Composable
private fun WeekCompareCard(comparison: WeekComparison) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val percent = comparison.deltaPercent
    val deltaText = when {
        percent == null -> stringResource(R.string.stats_week_no_previous)
        percent > 0 -> stringResource(R.string.stats_week_delta_up, percent)
        percent < 0 -> stringResource(R.string.stats_week_delta_down, -percent)
        else -> stringResource(R.string.stats_week_delta_flat)
    }
    val deltaColor = when {
        percent == null || percent == 0 -> palette.mutedText
        percent > 0 -> palette.successContent
        else -> colors.error
    }
    HealthCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.stats_week_compare_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(HealthPillShape)
                    .background(palette.surfaceAlt)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = deltaColor,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.stats_week_current),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedText,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatSteps(comparison.currentWeekSteps),
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.stats_week_previous),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedText,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = formatSteps(comparison.previousWeekSteps),
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = palette.mutedText,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        MiniProgressBar(
            progress = comparison.goalProgress,
            tint = if (comparison.goalPercent >= 100) palette.goalEnd else colors.primary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(
                R.string.stats_week_goal,
                formatSteps(comparison.weeklyGoalSteps),
                comparison.goalPercent,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedText,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (comparison.remainingSteps == 0) {
                stringResource(R.string.stats_week_catchup_done)
            } else {
                stringResource(
                    R.string.stats_week_catchup,
                    formatSteps(comparison.remainingSteps),
                    comparison.remainingDays,
                    formatSteps(comparison.requiredDailySteps),
                )
            },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = if (comparison.remainingSteps == 0) palette.successContent else colors.primary,
        )
    }
}

@Composable
private fun ChartCard(summary: StatsSummary) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    HealthCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.stats_chart_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(HealthPillShape)
                    .background(palette.surfaceAlt)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = stringResource(summary.range.chartTagRes()),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = palette.mutedText,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        if (summary.hasData) {
            StepBarChart(points = summary.points)
        } else {
            EmptyState(
                glyph = HealthGlyph.STEPS,
                title = stringResource(R.string.stats_empty_title),
                description = stringResource(R.string.stats_empty_desc),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
            )
        }
    }
}

/** 统计页首次加载骨架：摘要卡 + 柱状图卡占位。 */
@Composable
private fun StatsSkeleton() {
    val palette = HealthDesign.palette
    val description = stringResource(R.string.loading_steps)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HealthCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    ShimmerBox(modifier = Modifier.width(64.dp).height(12.dp), shape = HealthPillShape)
                    Spacer(Modifier.height(10.dp))
                    ShimmerBox(modifier = Modifier.width(150.dp).height(30.dp), shape = RoundedCornerShape(8.dp))
                }
                ShimmerBox(modifier = Modifier.size(44.dp), shape = CircleShape)
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = palette.divider, thickness = 1.dp)
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                repeat(2) {
                    Column(modifier = Modifier.weight(1f)) {
                        ShimmerBox(modifier = Modifier.width(48.dp).height(12.dp), shape = HealthPillShape)
                        Spacer(Modifier.height(8.dp))
                        ShimmerBox(modifier = Modifier.width(84.dp).height(18.dp), shape = RoundedCornerShape(6.dp))
                    }
                }
            }
        }
        HealthCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShimmerBox(modifier = Modifier.width(96.dp).height(18.dp), shape = RoundedCornerShape(6.dp))
                Spacer(Modifier.weight(1f))
                ShimmerBox(modifier = Modifier.width(64.dp).height(24.dp), shape = HealthPillShape)
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(186.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                listOf(0.42f, 0.66f, 0.34f, 0.9f, 0.58f, 0.74f, 0.5f).forEach { fraction ->
                    ShimmerBox(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(fraction),
                        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(7) {
                    ShimmerBox(
                        modifier = Modifier.weight(1f).height(10.dp),
                        shape = HealthPillShape,
                    )
                }
            }
        }
    }
}

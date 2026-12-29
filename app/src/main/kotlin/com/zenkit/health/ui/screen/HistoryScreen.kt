package com.zenkit.health.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zenkit.health.R
import com.zenkit.health.domain.DailySteps
import com.zenkit.health.domain.HealthMetrics
import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.domain.HealthUnits
import com.zenkit.health.domain.StepStatistics
import com.zenkit.health.domain.UnitSystem
import com.zenkit.health.ui.HealthUiState
import com.zenkit.health.ui.ShimmerBox
import com.zenkit.health.ui.components.EmptyState
import com.zenkit.health.ui.components.HealthCard
import com.zenkit.health.ui.components.HealthGlyph
import com.zenkit.health.ui.components.HealthIcon
import com.zenkit.health.ui.components.MiniProgressBar
import com.zenkit.health.ui.formatDistance
import com.zenkit.health.ui.formatSteps
import com.zenkit.health.ui.staggeredAppear
import com.zenkit.health.ui.theme.HealthDesign
import com.zenkit.health.ui.theme.HealthPillShape
import com.zenkit.health.ui.theme.HealthRowShape
import java.time.LocalDate

/** 历史页：按日期倒序展示每一天的步数、估算距离热量与目标完成情况；无记录时展示空状态。 */
@Composable
fun HistoryScreen(state: HealthUiState) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val today = remember(state.todayEpochDay) { LocalDate.ofEpochDay(state.todayEpochDay) }
    val records = remember(state.days, state.todayEpochDay) {
        StepStatistics.history(state.days, upToEpochDay = state.todayEpochDay)
    }
    val totalSteps = remember(records) {
        records.fold(0L) { acc, day -> acc + day.steps }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column(modifier = Modifier.staggeredAppear(0)) {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onBackground,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = when {
                        !state.loaded -> stringResource(R.string.loading_steps)
                        records.isEmpty() -> stringResource(R.string.history_subtitle_empty)
                        else -> stringResource(R.string.history_subtitle, records.size, formatSteps(totalSteps))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                )
            }
        }
        if (!state.loaded) {
            items(count = 3) { index ->
                HistorySkeletonRow(modifier = Modifier.staggeredAppear(index + 1, key = "history-skeleton-$index"))
            }
        } else if (records.isEmpty()) {
            item(key = "empty") {
                HealthCard(modifier = Modifier.staggeredAppear(1, key = "history-empty"), contentPadding = 24.dp) {
                    EmptyState(
                        glyph = HealthGlyph.STEPS,
                        title = stringResource(R.string.history_empty_title),
                        description = stringResource(R.string.history_empty_desc),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    )
                }
            }
        } else {
            itemsIndexed(records, key = { _, day -> day.epochDay }) { index, day ->
                HistoryRow(
                    day = day,
                    today = today,
                    settings = state.settings,
                    modifier = Modifier.staggeredAppear(index + 1, key = day.epochDay),
                )
            }
        }
    }
}

@Composable
private fun HistoryRow(
    day: DailySteps,
    today: LocalDate,
    settings: HealthSettings,
    modifier: Modifier = Modifier,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val estimate = remember(day, settings) {
        HealthMetrics.estimate(day.steps, settings.targetSteps, settings.heightCm, settings.weightKg)
    }
    val isToday = day.epochDay == today.toEpochDay()
    val imperial = settings.unitSystem == UnitSystem.IMPERIAL

    HealthCard(modifier = modifier, contentPadding = 16.dp, shape = HealthRowShape) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = StepStatistics.relativeDate(day.epochDay, today),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isToday) colors.primary else colors.onSurface,
                    maxLines = 1,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatSteps(day.steps),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.history_unit),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
            }
            if (estimate.goalReached) {
                Row(
                    modifier = Modifier
                        .clip(HealthPillShape)
                        .background(palette.successContainer)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HealthIcon(glyph = HealthGlyph.CHECK, modifier = Modifier.size(13.dp), tint = palette.successContent)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.history_goal_reached),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.successContent,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        MiniProgressBar(
            progress = estimate.progress,
            tint = if (estimate.goalReached) palette.goalEnd else colors.primary,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    if (imperial) R.string.history_meta_imperial else R.string.history_meta,
                    formatDistance(if (imperial) HealthUnits.milesFromKm(estimate.distanceKm) else estimate.distanceKm),
                    estimate.caloriesKcal,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(
                    R.string.history_goal_progress,
                    formatSteps(settings.targetSteps),
                    estimate.progressPercent,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** 历史页首次加载骨架：三行 20dp 圆角卡片占位。 */
@Composable
private fun HistorySkeletonRow(modifier: Modifier = Modifier) {
    HealthCard(modifier = modifier, contentPadding = 16.dp, shape = HealthRowShape) {
        ShimmerBox(modifier = Modifier.width(88.dp).height(14.dp), shape = HealthPillShape)
        Spacer(Modifier.height(10.dp))
        ShimmerBox(modifier = Modifier.width(132.dp).height(26.dp), shape = RoundedCornerShape(8.dp))
        Spacer(Modifier.height(14.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(8.dp), shape = HealthPillShape)
        Spacer(Modifier.height(10.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.7f).height(11.dp), shape = HealthPillShape)
    }
}

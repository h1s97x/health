package com.zenkit.health.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zenkit.health.R
import com.zenkit.health.domain.DailySteps
import com.zenkit.health.domain.HealthMetrics
import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.domain.StepStatistics
import com.zenkit.health.ui.HealthUiState
import com.zenkit.health.ui.components.HealthCard
import com.zenkit.health.ui.components.HealthGlyph
import com.zenkit.health.ui.components.HealthIcon
import com.zenkit.health.ui.components.MiniProgressBar
import com.zenkit.health.ui.formatDistance
import com.zenkit.health.ui.formatSteps
import com.zenkit.health.ui.theme.HealthDesign
import com.zenkit.health.ui.theme.HealthPillShape
import java.time.LocalDate

/** 历史页：按日期倒序展示每一天的步数、估算距离热量与目标完成情况；无记录时展示空状态。 */
@Composable
fun HistoryScreen(state: HealthUiState) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val today = remember(state.todayEpochDay) { LocalDate.ofEpochDay(state.todayEpochDay) }
    val records = remember(state.days) { StepStatistics.history(state.days) }
    val totalSteps = remember(records) {
        records.fold(0L) { acc, day -> acc + day.steps }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onBackground,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (records.isEmpty()) {
                        stringResource(R.string.history_subtitle_empty)
                    } else {
                        stringResource(R.string.history_subtitle, records.size, formatSteps(totalSteps))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                )
            }
        }
        if (records.isEmpty()) {
            item(key = "empty") {
                HealthCard(contentPadding = 24.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(palette.innerTile),
                            contentAlignment = Alignment.Center,
                        ) {
                            HealthIcon(glyph = HealthGlyph.STEPS, modifier = Modifier.size(30.dp), tint = palette.mutedText)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.history_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.history_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            itemsIndexed(records, key = { _, day -> day.epochDay }) { _, day ->
                HistoryRow(day = day, today = today, settings = state.settings)
            }
        }
    }
}

@Composable
private fun HistoryRow(
    day: DailySteps,
    today: LocalDate,
    settings: HealthSettings,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val estimate = remember(day, settings) {
        HealthMetrics.estimate(day.steps, settings.targetSteps, settings.heightCm, settings.weightKg)
    }
    val isToday = day.epochDay == today.toEpochDay()

    HealthCard(contentPadding = 16.dp) {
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
                    R.string.history_meta,
                    formatDistance(estimate.distanceKm),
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

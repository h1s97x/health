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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zenkit.health.R
import com.zenkit.health.domain.StatsRange
import com.zenkit.health.domain.StatsSummary
import com.zenkit.health.domain.StepStatistics
import com.zenkit.health.ui.HealthMotion
import com.zenkit.health.ui.HealthUiState
import com.zenkit.health.ui.components.HealthCard
import com.zenkit.health.ui.components.HealthGlyph
import com.zenkit.health.ui.components.HealthIcon
import com.zenkit.health.ui.components.SegmentedControl
import com.zenkit.health.ui.components.StepBarChart
import com.zenkit.health.ui.formatSteps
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
            Column {
                Text(
                    text = stringResource(R.string.stats_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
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
            )
        }
        item(key = "content") {
            AnimatedContent(
                targetState = range,
                transitionSpec = {
                    (fadeIn(tween(HealthMotion.MEDIUM_MS)) + slideInVertically(tween(HealthMotion.MEDIUM_MS)) { it / 20 }) togetherWith
                        fadeOut(tween(HealthMotion.FAST_MS))
                },
                label = "statsContent",
            ) { target ->
                val summary = remember(state.days, today, target) {
                    StepStatistics.summarize(state.days, today, target)
                }
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SummaryCard(summary)
                    ChartCard(summary)
                }
            }
        }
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
                    .background(palette.innerTile)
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
            EmptyChartPlaceholder()
        }
    }
}

@Composable
private fun EmptyChartPlaceholder() {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(palette.innerTile),
            contentAlignment = Alignment.Center,
        ) {
            HealthIcon(glyph = HealthGlyph.STEPS, modifier = Modifier.size(28.dp), tint = palette.mutedText)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.stats_empty_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = stringResource(R.string.stats_empty_desc),
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedText,
            textAlign = TextAlign.Center,
        )
    }
}

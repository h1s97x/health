package com.zenkit.health.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zenkit.health.R
import com.zenkit.health.domain.HealthRules
import com.zenkit.health.domain.HealthUnits
import com.zenkit.health.domain.StepStatistics
import com.zenkit.health.domain.UnitSystem
import com.zenkit.health.ui.HealthMotion
import com.zenkit.health.ui.HealthUiState
import com.zenkit.health.ui.SensorStatus
import com.zenkit.health.ui.ShimmerBox
import com.zenkit.health.ui.staggeredAppear
import com.zenkit.health.ui.components.GoalChip
import com.zenkit.health.ui.components.HealthCard
import com.zenkit.health.ui.components.HealthGlyph
import com.zenkit.health.ui.components.HealthIcon
import com.zenkit.health.ui.components.MetricTile
import com.zenkit.health.ui.components.NoticeCard
import com.zenkit.health.ui.components.NoticeTone
import com.zenkit.health.ui.components.SensorStatusPill
import com.zenkit.health.ui.components.StepRing
import com.zenkit.health.ui.components.TextAction
import com.zenkit.health.ui.formatDistance
import com.zenkit.health.ui.formatSteps
import com.zenkit.health.ui.theme.HealthDesign
import com.zenkit.health.ui.theme.HealthPillShape

private data class SensorNotice(
    val titleRes: Int,
    val descRes: Int,
    val tone: NoticeTone,
    val glyph: HealthGlyph,
    val actionRes: Int? = null,
)

private fun sensorNotice(status: SensorStatus): SensorNotice? = when (status) {
    SensorStatus.UNSUPPORTED -> SensorNotice(
        titleRes = R.string.sensor_unsupported_title,
        descRes = R.string.sensor_unsupported_desc,
        tone = NoticeTone.WARNING,
        glyph = HealthGlyph.WARNING,
    )
    SensorStatus.PERMISSION_REQUIRED -> SensorNotice(
        titleRes = R.string.sensor_permission_title,
        descRes = R.string.sensor_permission_desc,
        tone = NoticeTone.WARNING,
        glyph = HealthGlyph.WARNING,
        actionRes = R.string.action_grant_permission,
    )
    SensorStatus.PERMISSION_DENIED -> SensorNotice(
        titleRes = R.string.sensor_permission_denied_title,
        descRes = R.string.sensor_permission_denied_desc,
        tone = NoticeTone.WARNING,
        glyph = HealthGlyph.WARNING,
        actionRes = R.string.action_open_system_settings,
    )
    SensorStatus.START_FAILED -> SensorNotice(
        titleRes = R.string.sensor_start_failed_title,
        descRes = R.string.sensor_start_failed_desc,
        tone = NoticeTone.WARNING,
        glyph = HealthGlyph.WARNING,
        actionRes = R.string.action_retry,
    )
    SensorStatus.TRACKING -> null
}

/** 今日页：日期与传感器状态、降级/权限提示、今日步数大环、目标快捷设置、距离热量估算与隐私说明。 */
@Composable
fun HomeScreen(
    state: HealthUiState,
    onRequestPermission: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onRetrySensor: () -> Unit,
    onSelectTarget: (Int) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val settings = state.settings
    val estimate = state.estimate
    val todayDate = remember(state.todayEpochDay) { StepStatistics.formatDate(state.todayEpochDay) }
    val notice = sensorNotice(state.sensorStatus)
    val customSelected = settings.targetSteps !in HealthRules.TARGET_PRESETS
    val imperial = settings.unitSystem == UnitSystem.IMPERIAL
    val noticeAction: (() -> Unit)? = when (state.sensorStatus) {
        SensorStatus.PERMISSION_REQUIRED -> onRequestPermission
        SensorStatus.PERMISSION_DENIED -> onOpenSystemSettings
        SensorStatus.START_FAILED -> onRetrySensor
        SensorStatus.UNSUPPORTED, SensorStatus.TRACKING -> null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth().staggeredAppear(0),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.onBackground,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.home_date_today, todayDate),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedText,
                    )
                }
                SensorStatusPill(status = state.sensorStatus)
            }
        }

        if (notice != null) {
            item(key = "notice") {
                NoticeCard(
                    title = stringResource(notice.titleRes),
                    description = stringResource(notice.descRes),
                    tone = notice.tone,
                    glyph = notice.glyph,
                    actionText = notice.actionRes?.let { stringResource(it) },
                    onAction = noticeAction,
                    modifier = Modifier.staggeredAppear(1),
                )
            }
        }

        item(key = "ring") {
            AnimatedContent(
                targetState = state.loaded,
                modifier = Modifier.staggeredAppear(2),
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(120)) },
                label = "homeRingLoaded",
            ) { loaded ->
                if (!loaded) {
                    RingSkeleton()
                } else {
                    HealthCard(contentPadding = 20.dp) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            StepRing(
                                steps = estimate.steps,
                                targetSteps = settings.targetSteps,
                                progress = estimate.progress,
                                progressPercent = estimate.progressPercent,
                                goalReached = estimate.goalReached,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AnimatedContent(
                                targetState = estimate.goalReached,
                                transitionSpec = {
                                    (fadeIn(HealthMotion.mediumTween()) + scaleIn(HealthMotion.mediumTween(), initialScale = 0.94f)) togetherWith
                                        fadeOut(HealthMotion.fastTween())
                                },
                                label = "goalTitle",
                            ) { reached ->
                                Text(
                                    text = if (reached) {
                                        stringResource(R.string.home_goal_reached_title)
                                    } else {
                                        stringResource(R.string.home_goal_remaining_title, formatSteps(estimate.remainingSteps))
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (reached) palette.successContent else colors.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(
                                    R.string.home_goal_detail,
                                    formatSteps(settings.targetSteps),
                                    estimate.progressPercent,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }

        item(key = "targets") {
            HealthCard(modifier = Modifier.staggeredAppear(3)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.home_goal_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    TextAction(text = stringResource(R.string.home_goal_more), onClick = onOpenSettings)
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HealthRules.TARGET_PRESETS.forEach { preset ->
                        GoalChip(
                            label = formatSteps(preset),
                            selected = settings.targetSteps == preset,
                            onClick = { onSelectTarget(preset) },
                            modifier = Modifier.weight(1f),
                            contentDescription = stringResource(R.string.home_goal_preset_desc, formatSteps(preset)),
                        )
                    }
                    GoalChip(
                        label = stringResource(R.string.home_goal_custom),
                        selected = customSelected,
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                        contentDescription = stringResource(R.string.home_goal_custom_desc, formatSteps(settings.targetSteps)),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.home_goal_current, formatSteps(settings.targetSteps)),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                )
            }
        }

        item(key = "metrics") {
            AnimatedContent(
                targetState = state.loaded,
                modifier = Modifier.staggeredAppear(4),
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(120)) },
                label = "homeMetricsLoaded",
            ) { loaded ->
                if (!loaded) {
                    MetricsSkeleton()
                } else {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MetricTile(
                                glyph = HealthGlyph.ROUTE,
                                label = stringResource(R.string.home_metric_distance),
                                value = formatDistance(
                                    if (imperial) HealthUnits.milesFromKm(estimate.distanceKm) else estimate.distanceKm,
                                ),
                                unit = stringResource(if (imperial) R.string.home_metric_mi else R.string.home_metric_km),
                                tint = palette.distanceTint,
                                container = palette.distanceContainer,
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                glyph = HealthGlyph.FLAME,
                                label = stringResource(R.string.home_metric_calories),
                                value = estimate.caloriesKcal.toString(),
                                unit = stringResource(R.string.home_metric_kcal),
                                tint = palette.calorieTint,
                                container = palette.calorieContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (imperial) {
                                val totalInches = HealthUnits.inchesFromCm(settings.heightCm)
                                stringResource(
                                    R.string.home_metrics_caption_imperial,
                                    totalInches / HealthUnits.INCHES_PER_FOOT,
                                    totalInches % HealthUnits.INCHES_PER_FOOT,
                                    HealthUnits.poundsFromKg(settings.weightKg),
                                )
                            } else {
                                stringResource(R.string.home_metrics_caption, settings.heightCm, settings.weightKg)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        item(key = "footer") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .staggeredAppear(5),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HealthIcon(glyph = HealthGlyph.SHIELD, modifier = Modifier.size(14.dp), tint = palette.mutedText)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.home_privacy_footer),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText,
                )
            }
        }
    }
}

/** 首次加载骨架：与步数大环同尺寸的圆形占位 + 两行文字占位，斜向流光扫过。 */
@Composable
private fun RingSkeleton() {
    val description = stringResource(R.string.loading_steps)
    HealthCard(contentPadding = 20.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = description },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ShimmerBox(modifier = Modifier.size(236.dp), shape = CircleShape)
            Spacer(Modifier.height(18.dp))
            ShimmerBox(modifier = Modifier.width(132.dp).height(18.dp), shape = HealthPillShape)
            Spacer(Modifier.height(12.dp))
            ShimmerBox(modifier = Modifier.width(196.dp).height(12.dp), shape = HealthPillShape)
        }
    }
}

/** 估算小卡片加载骨架。 */
@Composable
private fun MetricsSkeleton() {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            repeat(2) {
                HealthCard(modifier = Modifier.weight(1f), contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ShimmerBox(modifier = Modifier.size(36.dp), shape = CircleShape)
                        Spacer(Modifier.width(8.dp))
                        ShimmerBox(modifier = Modifier.width(56.dp).height(12.dp), shape = HealthPillShape)
                    }
                    Spacer(Modifier.height(12.dp))
                    ShimmerBox(
                        modifier = Modifier.width(84.dp).height(28.dp),
                        shape = RoundedCornerShape(8.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .height(10.dp)
                .align(Alignment.CenterHorizontally),
            shape = HealthPillShape,
        )
    }
}

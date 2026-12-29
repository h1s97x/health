package com.zenkit.health.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.health.domain.StatsPoint
import com.zenkit.health.ui.HealthMotion
import com.zenkit.health.ui.formatCompactSteps
import com.zenkit.health.ui.theme.HealthDesign

/**
 * 步数趋势柱状图：每个点一列（顶部数值 + 圆角柱），当前周期用主色渐变高亮，
 * 柱子按顺序带延迟生长动画。外部在无数据时展示空状态，不直接调用本组件。
 */
@Composable
fun StepBarChart(
    points: List<StatsPoint>,
    modifier: Modifier = Modifier,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val maxSteps = points.maxOfOrNull { it.steps } ?: 0
    val safeMax = if (maxSteps <= 0) 1 else maxSteps
    val highlight = listOf(palette.ringStart, palette.ringEnd)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(186.dp)) {
            // 背景网格线
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 1.dp.toPx()
                for (i in 0..3) {
                    val y = size.height * i / 3f
                    drawLine(
                        color = palette.divider,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = stroke,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                points.forEachIndexed { index, point ->
                    val target = if (point.steps <= 0) 0f else (point.steps.toFloat() / safeMax).coerceIn(0.05f, 1f)
                    val fraction by animateFloatAsState(
                        targetValue = target,
                        animationSpec = tween(
                            durationMillis = 560,
                            delayMillis = index * HealthMotion.STAGGER_STEP_MS,
                            easing = HealthMotion.EmphasizedEasing,
                        ),
                        label = "barFraction",
                    )
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Text(
                            text = if (point.steps > 0) formatCompactSteps(point.steps) else "",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (point.isCurrent) colors.primary else palette.mutedText,
                            fontWeight = if (point.isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(Modifier.height(6.dp))
                        Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            val corner = CornerRadius(minOf(size.width / 2f, 8.dp.toPx()), minOf(size.width / 2f, 8.dp.toPx()))
                            // 柱槽
                            drawRoundRect(
                                color = palette.track,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = corner,
                            )
                            // 柱体
                            val barHeight = size.height * fraction
                            if (barHeight > 0f) {
                                val top = size.height - barHeight
                                if (point.isCurrent) {
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = highlight,
                                            startY = top,
                                            endY = size.height,
                                        ),
                                        topLeft = Offset(0f, top),
                                        size = Size(size.width, barHeight),
                                        cornerRadius = corner,
                                    )
                                } else {
                                    drawRoundRect(
                                        color = colors.primary.copy(alpha = 0.30f),
                                        topLeft = Offset(0f, top),
                                        size = Size(size.width, barHeight),
                                        cornerRadius = corner,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            points.forEach { point ->
                Text(
                    text = point.label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (point.isCurrent) colors.onSurface else palette.mutedText,
                    fontWeight = if (point.isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

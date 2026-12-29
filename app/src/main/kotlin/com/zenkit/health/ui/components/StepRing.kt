package com.zenkit.health.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.health.R
import com.zenkit.health.ui.HealthMotion
import com.zenkit.health.ui.formatSteps
import com.zenkit.health.ui.theme.HealthDesign
import com.zenkit.health.ui.theme.HealthPillShape

/**
 * 今日步数大环：底轨 + 渐变进度弧 + 柔和光晕；达标后弧线切换为金橙渐变并做呼吸扩散。
 * 步数与进度变化均带缓动动画，中心数字滚动到最新值，整环只对读屏暴露一句摘要。
 */
@Composable
fun StepRing(
    steps: Int,
    targetSteps: Int,
    progress: Float,
    progressPercent: Int,
    goalReached: Boolean,
    modifier: Modifier = Modifier,
    ringSize: Dp = 268.dp,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 820, easing = HealthMotion.EmphasizedEasing),
        label = "stepRingProgress",
    )
    val animatedSteps by animateIntAsState(
        targetValue = steps.coerceAtLeast(0),
        animationSpec = tween(durationMillis = 620, easing = HealthMotion.StandardEasing),
        label = "stepRingSteps",
    )
    val pulseTransition = rememberInfiniteTransition(label = "stepRingPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = HealthMotion.StandardEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "stepRingPulseValue",
    )
    val ringDescription = stringResource(
        R.string.ring_content_desc,
        formatSteps(steps),
        formatSteps(targetSteps),
        progressPercent,
    )

    Box(
        modifier = modifier
            .size(ringSize)
            .clearAndSetSemantics { contentDescription = ringDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 22.dp.toPx()
            val radius = (size.minDimension - strokeWidth) / 2f - 14.dp.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            // 达标后的金色呼吸外圈
            if (goalReached) {
                val expand = 3.dp.toPx() + pulse * 9.dp.toPx()
                drawCircle(
                    color = palette.goalGlow.copy(alpha = (1f - pulse) * 0.5f),
                    radius = radius + strokeWidth * 0.5f + expand,
                    center = center,
                    style = Stroke(width = strokeWidth * 0.9f),
                )
            }

            // 底轨
            drawCircle(
                color = palette.ringTrack,
                radius = radius,
                center = center,
                style = Stroke(width = strokeWidth),
            )

            // 进度弧 + 光晕
            val sweep = animatedProgress * 360f
            if (sweep > 0.2f) {
                val brush = Brush.linearGradient(
                    colors = if (goalReached) {
                        listOf(palette.goalStart, palette.goalEnd)
                    } else {
                        listOf(palette.ringStart, palette.ringEnd)
                    },
                    start = Offset(center.x - radius, center.y - radius),
                    end = Offset(center.x + radius, center.y + radius),
                )
                drawArc(
                    brush = brush,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    alpha = 0.22f,
                    style = Stroke(width = strokeWidth * 1.9f, cap = StrokeCap.Round),
                )
                drawArc(
                    brush = brush,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (goalReached) {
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
                        text = stringResource(R.string.ring_badge_reached),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.successContent,
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.ring_label_today),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedText,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formatSteps(animatedSteps),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 46.sp,
                        lineHeight = 52.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        letterSpacing = (-1).sp,
                    ),
                    color = colors.onSurface,
                    maxLines = 1,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.ring_unit),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.mutedText,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.ring_goal_short, formatSteps(targetSteps)),
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
            )
        }
    }
}

package com.zenkit.health.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.health.R
import com.zenkit.health.ui.HealthHaptic
import com.zenkit.health.ui.HealthMotion
import com.zenkit.health.ui.LocalReduceMotion
import com.zenkit.health.ui.SensorStatus
import com.zenkit.health.ui.pressBounce
import com.zenkit.health.ui.rememberHealthHaptics
import com.zenkit.health.ui.rememberPressedScale
import com.zenkit.health.ui.theme.HealthCardShape
import com.zenkit.health.ui.theme.HealthDesign
import com.zenkit.health.ui.theme.HealthPillShape
import com.zenkit.health.ui.theme.HealthSmallShape

/** 大圆角卡片：24dp 圆角 + 1dp 发丝描边，浅色与深色均不使用投影，靠 tonal 底色区分层次。 */
@Composable
fun HealthCard(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 18.dp,
    shape: Shape = HealthCardShape,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = HealthDesign.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = palette.card,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = HealthDesign.palette.mutedText,
        modifier = modifier.padding(start = 4.dp, top = 12.dp, bottom = 2.dp),
    )
}

/** 分段选择器：surfaceAlt 内槽 + 16dp 圆角，选中块主色填充并带按压回弹。 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val haptics = rememberHealthHaptics()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(HealthSmallShape)
            .background(palette.surfaceAlt)
            .border(1.dp, palette.hairline, HealthSmallShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val interaction = remember { MutableInteractionSource() }
            val background by animateColorAsState(
                targetValue = if (selected) colors.primary else Color.Transparent,
                animationSpec = HealthMotion.mediumTween(),
                label = "segmentBackground",
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) colors.onPrimary else palette.mutedText,
                animationSpec = HealthMotion.mediumTween(),
                label = "segmentContent",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .pressBounce(interactionSource = interaction, pressedScale = 0.94f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(background)
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(
                            bounded = true,
                            color = if (selected) {
                                colors.onPrimary.copy(alpha = 0.18f)
                            } else {
                                colors.primary.copy(alpha = 0.18f)
                            },
                        ),
                        role = Role.Tab,
                    ) {
                        if (!selected) {
                            haptics(HealthHaptic.TICK)
                            onSelect(index)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

/** 主操作药丸按钮，带按压回弹与触感反馈。 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: HealthGlyph? = null,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressedScale(interaction, enabled = enabled, pressedScale = 0.95f)
    val haptics = rememberHealthHaptics()
    Button(
        onClick = {
            haptics(HealthHaptic.CLICK)
            onClick()
        },
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        enabled = enabled,
        shape = HealthPillShape,
        contentPadding = PaddingValues(horizontal = 22.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.onSurface.copy(alpha = 0.10f),
            disabledContentColor = colors.onSurface.copy(alpha = 0.36f),
        ),
        interactionSource = interaction,
    ) {
        if (icon != null) {
            HealthIcon(glyph = icon, modifier = Modifier.size(18.dp), tint = LocalContentColor.current)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** 次要操作药丸按钮：surfaceAlt 填充 + 发丝描边，用于导出 / 导入等非主操作，带按压回弹与触感反馈。 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: HealthGlyph? = null,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val haptics = rememberHealthHaptics()
    Box(
        modifier = modifier
            .height(48.dp)
            .pressBounce(interactionSource = interaction, enabled = enabled, pressedScale = 0.95f)
            .clip(HealthPillShape)
            .background(palette.surfaceAlt)
            .border(1.dp, palette.hairline, HealthPillShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = colors.primary.copy(alpha = 0.18f)),
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptics(HealthHaptic.CLICK)
                    onClick()
                },
            )
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                HealthIcon(
                    glyph = icon,
                    modifier = Modifier.size(18.dp),
                    tint = if (enabled) colors.onSurface else palette.mutedText,
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) colors.onSurface else palette.mutedText,
                maxLines = 1,
            )
        }
    }
}

/** 目标快捷胶囊：单选语义（RadioButton），选中时主色填充，未选中时 surfaceAlt + 发丝描边。 */
@Composable
fun GoalChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val haptics = rememberHealthHaptics()
    val interaction = remember { MutableInteractionSource() }
    val container by animateColorAsState(
        targetValue = if (selected) colors.primary else palette.surfaceAlt,
        animationSpec = HealthMotion.mediumTween(),
        label = "goalChipContainer",
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.onSurface.copy(alpha = 0.82f),
        animationSpec = HealthMotion.mediumTween(),
        label = "goalChipContent",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color.Transparent else palette.hairline,
        animationSpec = HealthMotion.mediumTween(),
        label = "goalChipBorder",
    )
    Box(
        modifier = modifier
            .height(40.dp)
            .pressBounce(interactionSource = interaction, pressedScale = 0.92f)
            .clip(HealthPillShape)
            .background(container)
            .border(1.dp, borderColor, HealthPillShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = colors.primary.copy(alpha = 0.2f)),
                role = Role.RadioButton,
                onClick = {
                    haptics(HealthHaptic.TICK)
                    onClick()
                },
            )
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = content,
            maxLines = 1,
        )
    }
}

/** 文字链动作：主色文字 + 右箭头，带按压回弹与轻触感。 */
@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberHealthHaptics()
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .pressBounce(interactionSource = interaction, pressedScale = 0.92f)
            .clip(HealthPillShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = colors.primary.copy(alpha = 0.18f)),
                role = Role.Button,
                onClick = {
                    haptics(HealthHaptic.TICK)
                    onClick()
                },
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.primary,
        )
        HealthIcon(glyph = HealthGlyph.CHEVRON_RIGHT, modifier = Modifier.size(14.dp), tint = colors.primary)
    }
}

enum class NoticeTone { WARNING, INFO, SUCCESS }

/** 降级 / 权限 / 启动失败提示条，可附带一个操作按钮。 */
@Composable
fun NoticeCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    tone: NoticeTone = NoticeTone.WARNING,
    glyph: HealthGlyph = HealthGlyph.WARNING,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val palette = HealthDesign.palette
    val containerColor = when (tone) {
        NoticeTone.WARNING -> palette.warningContainer
        NoticeTone.INFO -> palette.distanceContainer
        NoticeTone.SUCCESS -> palette.successContainer
    }
    val contentColor = when (tone) {
        NoticeTone.WARNING -> palette.warningContent
        NoticeTone.INFO -> palette.distanceTint
        NoticeTone.SUCCESS -> palette.successContent
    }
    val haptics = rememberHealthHaptics()
    val actionInteraction = remember { MutableInteractionSource() }
    val actionScale = rememberPressedScale(actionInteraction, pressedScale = 0.95f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(HealthCardShape)
            .background(containerColor)
            .border(1.dp, contentColor.copy(alpha = 0.14f), HealthCardShape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                HealthIcon(glyph = glyph, modifier = Modifier.size(18.dp), tint = contentColor)
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.86f),
                )
            }
        }
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    haptics(HealthHaptic.CLICK)
                    onAction()
                },
                modifier = Modifier
                    .align(Alignment.End)
                    .height(38.dp)
                    .graphicsLayer {
                        scaleX = actionScale
                        scaleY = actionScale
                    },
                shape = HealthPillShape,
                contentPadding = PaddingValues(horizontal = 18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = contentColor,
                    contentColor = palette.card,
                ),
                interactionSource = actionInteraction,
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** 顶部传感器状态小胶囊：一眼看出计步是否在运行；运行中的状态点带呼吸。 */
@Composable
fun SensorStatusPill(
    status: SensorStatus,
    modifier: Modifier = Modifier,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    val labelRes: Int
    val dot: Color
    val container: Color
    val content: Color
    when (status) {
        SensorStatus.TRACKING -> {
            labelRes = R.string.sensor_pill_tracking
            dot = colors.primary
            container = palette.successContainer
            content = palette.successContent
        }
        SensorStatus.UNSUPPORTED -> {
            labelRes = R.string.sensor_pill_unsupported
            dot = palette.warningContent
            container = palette.warningContainer
            content = palette.warningContent
        }
        SensorStatus.PERMISSION_REQUIRED, SensorStatus.PERMISSION_DENIED -> {
            labelRes = R.string.sensor_pill_permission
            dot = palette.warningContent
            container = palette.warningContainer
            content = palette.warningContent
        }
        SensorStatus.START_FAILED -> {
            labelRes = R.string.sensor_pill_start_failed
            dot = colors.error
            container = palette.warningContainer
            content = palette.warningContent
        }
    }
    val reduceMotion = LocalReduceMotion.current
    val breathing = status == SensorStatus.TRACKING && !reduceMotion
    val dotAlpha = if (breathing) {
        val transition = rememberInfiniteTransition(label = "sensorDotPulse")
        val animated by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "sensorDotAlpha",
        )
        animated
    } else {
        1f
    }
    Row(
        modifier = modifier
            .clip(HealthPillShape)
            .background(container)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .graphicsLayer { alpha = if (breathing) dotAlpha else 1f }
                .clip(CircleShape)
                .background(dot),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = content,
            maxLines = 1,
        )
    }
}

/** 首页估算小卡片：图标 + 标签 + 数值 + 单位。 */
@Composable
fun MetricTile(
    glyph: HealthGlyph,
    label: String,
    value: String,
    unit: String,
    tint: Color,
    container: Color,
    modifier: Modifier = Modifier,
) {
    val palette = HealthDesign.palette
    val colors = MaterialTheme.colorScheme
    HealthCard(modifier = modifier, contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(container),
                contentAlignment = Alignment.Center,
            ) {
                HealthIcon(glyph = glyph, modifier = Modifier.size(20.dp), tint = tint)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = palette.mutedText,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    fontFeatureSettings = "tnum",
                ),
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 1,
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = unit,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
    }
}

/** 细进度条，用于历史记录卡片的达标进度。 */
@Composable
fun MiniProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    track: Color = HealthDesign.palette.track,
    height: Dp = 8.dp,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 620, easing = HealthMotion.EmphasizedEasing),
        label = "miniProgress",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(HealthPillShape)
            .background(track),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(HealthPillShape)
                .background(tint),
        )
    }
}

/** 设置 / 关于页的键值信息行。 */
@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val palette = HealthDesign.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            modifier = Modifier.width(84.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.mutedText,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** 空状态：双层强调底色圆环 + 图标 + 标题 + 说明，出现时轻微弹入（与首批 v2 升级一致）。 */
@Composable
fun EmptyState(
    glyph: HealthGlyph,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val palette = HealthDesign.palette
    val reduceMotion = LocalReduceMotion.current
    var appeared by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) appeared = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = HealthMotion.mediumTween(),
        label = "emptyAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.92f,
        animationSpec = HealthMotion.SettleSpring,
        label = "emptyScale",
    )
    Column(
        modifier = modifier
            .padding(horizontal = 24.dp)
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(108.dp)
                .background(palette.accentSoft.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .background(palette.accentSoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                HealthIcon(
                    glyph = glyph,
                    modifier = Modifier.size(38.dp),
                    tint = palette.onAccentSoft,
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.mutedText,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 280.dp),
        )
    }
}

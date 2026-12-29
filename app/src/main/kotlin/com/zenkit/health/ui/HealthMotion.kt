package com.zenkit.health.ui

import android.content.Context
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.zenkit.health.ui.theme.HealthDesign
import kotlinx.coroutines.delay

/** 动效令牌：统一时长、缓动与弹簧参数，沿用 ColorOS 17 的动效节奏。 */
object HealthMotion {
    const val FAST_MS = 160
    const val MEDIUM_MS = 260
    const val SLOW_MS = 380
    const val EMPHASIZED_MS = 560

    /** 列表错峰入场步进与单项时长。 */
    const val STAGGER_STEP_MS = 28
    const val STAGGER_DURATION_MS = 320

    /** 标准减速曲线：起步快、收尾柔。 */
    val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** 强调曲线：用于入场与转场，尾部更慢。 */
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

    /** 按压缩放弹簧。 */
    val PressSpring = spring<Float>(dampingRatio = 0.55f, stiffness = 700f)

    /** 空状态、内容落位时的回弹。 */
    val SettleSpring = spring<Float>(dampingRatio = 0.82f, stiffness = 360f)

    fun <T> fastTween(delayMs: Int = 0): TweenSpec<T> = tween(FAST_MS, delayMs, easing = StandardEasing)

    fun <T> mediumTween(delayMs: Int = 0): TweenSpec<T> = tween(MEDIUM_MS, delayMs, easing = StandardEasing)

    fun <T> enterTween(delayMs: Int = 0): TweenSpec<T> = tween(SLOW_MS, delayMs, easing = EmphasizedEasing)

    fun <T> spatialSpring(dampingRatio: Float = 0.78f, stiffness: Float = 420f) =
        spring<T>(dampingRatio = dampingRatio, stiffness = stiffness)
}

/** 轻触感档位：TICK 用于切换/选中，CLICK 用于按钮确认。 */
enum class HealthHaptic { TICK, CLICK }

@Composable
fun rememberHealthHaptics(): (HealthHaptic) -> Unit {
    val view = LocalView.current
    return remember(view) { { kind -> view.performHealthHaptic(kind) } }
}

private fun View.performHealthHaptic(kind: HealthHaptic) {
    val constant = when (kind) {
        HealthHaptic.TICK -> HapticFeedbackConstants.CLOCK_TICK
        HealthHaptic.CLICK -> HapticFeedbackConstants.CONTEXT_CLICK
    }
    runCatching { performHapticFeedback(constant) }
}

/**
 * 系统「移除动画」（无障碍 / 开发者选项中动画时长比例为 0）的判定。
 * 为 0 时所有自绘动效直接落到终态，不再缩放、错峰或呼吸。
 */
fun isReduceMotion(animatorDurationScale: Float): Boolean = animatorDurationScale == 0f

/** 减弱动画开关：由 [rememberReduceMotion] 读取系统设置后经主题下发，默认 false。 */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** 读取系统动画时长比例并在回到前台时刷新，返回是否减弱动画。 */
@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var reduceMotion by remember(context) { mutableStateOf(readReduceMotion(context)) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reduceMotion = readReduceMotion(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return reduceMotion
}

private fun readReduceMotion(context: Context): Boolean = runCatching {
    isReduceMotion(
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f),
    )
}.getOrDefault(false)

/** 按压回弹：按住时弹簧缩小、松手回弹；减弱动画时保持原尺寸。 */
@Composable
fun Modifier.pressBounce(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) pressedScale else 1f,
        animationSpec = HealthMotion.PressSpring,
        label = "healthPressBounce",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** 由交互源直接换取弹簧缩放值，供自定义绘制节点（如导航项、通知按钮）使用；减弱动画时恒为 1。 */
@Composable
fun rememberPressedScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
): Float {
    val reduceMotion = LocalReduceMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) pressedScale else 1f,
        animationSpec = HealthMotion.PressSpring,
        label = "healthPressedScale",
    )
    return scale
}

/**
 * 列表错峰入场：按 [index] 依次延迟 28ms，淡入并上移 28dp。
 * 超过 [maxAnimated] 的项直接显示，快速滚动不会拖慢体验。
 */
@Composable
fun Modifier.staggeredAppear(
    index: Int,
    key: Any? = index,
    maxAnimated: Int = 10,
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val progress = remember(key, reduceMotion) {
        Animatable(if (reduceMotion || index >= maxAnimated) 1f else 0f)
    }
    LaunchedEffect(key, reduceMotion) {
        if (!reduceMotion && index < maxAnimated && progress.value < 1f) {
            delay(index.coerceAtLeast(0) * HealthMotion.STAGGER_STEP_MS.toLong())
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = HealthMotion.STAGGER_DURATION_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
    }
    return graphicsLayer {
        val value = progress.value
        alpha = value
        translationY = (1f - value) * 28.dp.toPx()
    }
}

/** 流光占位块：基础底色 + 斜向扫过的高光，用于首次加载时的骨架；减弱动画时只画静态底色。 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
) {
    val palette = HealthDesign.palette
    val reduceMotion = LocalReduceMotion.current
    val progress = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "healthShimmerBox")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
            label = "healthShimmerBoxProgress",
        )
        animated
    }
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                drawRect(color = palette.placeholder)
                if (reduceMotion) return@drawBehind
                val span = maxOf(size.width, size.height).coerceAtLeast(1f) * 1.25f
                val startX = -span + progress * (size.width + span)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(palette.placeholder, palette.highlight, palette.placeholder),
                        start = Offset(startX, 0f),
                        end = Offset(startX + span, span * 0.6f),
                    ),
                )
            },
    )
}

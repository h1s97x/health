package com.zenkit.health.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/** 动效时长与弹簧参数，保证全应用动画节奏统一（沿用 clock / flashlight 的约定）。 */
object HealthMotion {
    const val FAST_MS = 150
    const val MEDIUM_MS = 260
    const val SLOW_MS = 420
    const val EMPHASIZED_MS = 560

    fun <T> spatialSpring(dampingRatio: Float = 0.78f, stiffness: Float = 420f) =
        spring<T>(dampingRatio = dampingRatio, stiffness = stiffness)
}

enum class HealthHaptic { TICK, CLICK, CONFIRM }

@Composable
fun rememberHealthHaptics(): (HealthHaptic) -> Unit {
    val view = LocalView.current
    return remember(view) { { kind -> view.performHealthHaptic(kind) } }
}

private fun View.performHealthHaptic(kind: HealthHaptic) {
    val constant = when (kind) {
        HealthHaptic.TICK -> HapticFeedbackConstants.CLOCK_TICK
        HealthHaptic.CLICK -> HapticFeedbackConstants.CONTEXT_CLICK
        HealthHaptic.CONFIRM -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
    }
    runCatching { performHapticFeedback(constant) }
}

/** 按压回弹缩放系数：配合 MutableInteractionSource 使用。 */
@Composable
fun rememberPressedScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 760f),
        label = "healthPressedScale",
    )
    return scale
}

package com.zenkit.health.widget

import com.zenkit.health.domain.HealthMetrics
import com.zenkit.health.domain.HealthUnits
import com.zenkit.health.domain.UnitSystem
import java.util.Locale

/** 小组件上的距离 / 热量摘要（距离已按单位制换算并格式化为两位小数）。 */
data class WidgetSummary(
    val distanceText: String,
    val caloriesKcal: Int,
    val imperial: Boolean,
)

/** 桌面小组件的纯逻辑：进度、目标解析与距离热量摘要，便于 JVM 单测。 */
object WidgetFormatter {
    /** 实际完成百分比（可超过 100），目标按至少 1 处理。 */
    fun progressPercent(steps: Int, targetSteps: Int): Int {
        val safeSteps = steps.coerceAtLeast(0).toLong()
        val safeTarget = targetSteps.coerceAtLeast(1).toLong()
        return (safeSteps * 100L / safeTarget).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    /** 进度条使用的 0–100 整数。 */
    fun progressBarValue(steps: Int, targetSteps: Int): Int =
        progressPercent(steps, targetSteps).coerceIn(0, 100)

    /** 小组件生效目标：自定义目标优先，否则跟随应用每日目标（至少 1）。 */
    fun effectiveTarget(config: WidgetConfig, appTargetSteps: Int): Int =
        config.targetSteps ?: appTargetSteps.coerceAtLeast(1)

    /** 复用应用的步幅与热量估算公式，按当前单位制生成距离 / 热量摘要。 */
    fun summary(steps: Int, heightCm: Int, weightKg: Int, unitSystem: UnitSystem): WidgetSummary {
        val safeSteps = steps.coerceAtLeast(0)
        val distanceKm = HealthMetrics.distanceKm(safeSteps, heightCm)
        val imperial = unitSystem == UnitSystem.IMPERIAL
        val distance = if (imperial) HealthUnits.milesFromKm(distanceKm) else distanceKm
        return WidgetSummary(
            distanceText = String.format(Locale.CHINA, "%.2f", distance),
            caloriesKcal = HealthMetrics.caloriesKcal(safeSteps, heightCm, weightKg),
            imperial = imperial,
        )
    }
}

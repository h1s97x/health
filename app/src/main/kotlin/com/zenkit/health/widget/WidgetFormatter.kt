package com.zenkit.health.widget

/** 桌面小组件的纯逻辑：把今日步数与目标换算成百分比和进度条数值，便于 JVM 单测。 */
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
}

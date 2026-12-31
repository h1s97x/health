package com.zenkit.health.widget

import com.zenkit.health.domain.HealthRules

/** 小组件背景外观：跟随系统深浅色、固定浅色或固定深色。 */
enum class WidgetBackground { SYSTEM, LIGHT, DARK }

/** 小组件字号档位：步数、标题 / 百分比与说明文字使用同一档位的相对比例。 */
enum class WidgetFontSize(val stepsSp: Float, val headerSp: Float, val detailSp: Float) {
    SMALL(22f, 10f, 10f),
    STANDARD(26f, 11f, 11f),
    LARGE(32f, 13f, 13f),
}

/**
 * 单个桌面小组件的配置。
 * [targetSteps] 为 null 表示跟随应用每日目标；非空时只覆盖该小组件的进度目标，不修改应用设置。
 */
data class WidgetConfig(
    val targetSteps: Int? = null,
    val background: WidgetBackground = WidgetBackground.SYSTEM,
    val fontSize: WidgetFontSize = WidgetFontSize.STANDARD,
)

/** 小组件配置的文本编解码；任何损坏、版本不符或越界记录都回退为默认配置。 */
object WidgetConfigCodec {
    private const val VERSION = "1"
    private const val FOLLOW_APP = "APP"
    private const val PARTS = 4

    fun encode(config: WidgetConfig): String = listOf(
        VERSION,
        config.targetSteps?.toString() ?: FOLLOW_APP,
        config.background.name,
        config.fontSize.name,
    ).joinToString("|")

    fun decodeOrNull(raw: String?): WidgetConfig? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split("|")
        if (parts.size != PARTS || parts[0] != VERSION) return null
        val target = if (parts[1] == FOLLOW_APP) {
            null
        } else {
            val parsed = parts[1].toIntOrNull() ?: return null
            if (!HealthRules.isValidTarget(parsed)) return null
            parsed
        }
        val background = runCatching { WidgetBackground.valueOf(parts[2]) }.getOrNull() ?: return null
        val fontSize = runCatching { WidgetFontSize.valueOf(parts[3]) }.getOrNull() ?: return null
        return WidgetConfig(targetSteps = target, background = background, fontSize = fontSize)
    }

    fun decode(raw: String?): WidgetConfig = decodeOrNull(raw) ?: WidgetConfig()
}

package com.zenkit.health.data

import com.zenkit.health.domain.DailySteps
import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.domain.SensorAnchor
import com.zenkit.health.domain.StepStatistics

/** 本地备份内容：一份设置 + 可选的计步基线 + 全部每日步数。 */
data class HealthBackup(
    val settings: HealthSettings,
    val days: List<DailySteps>,
    val anchor: SensorAnchor? = null,
)

/**
 * 本地备份的纯文本编解码：头部 + 版本 + 一行设置（复用 [HealthStateCodec]）+ 可选一行计步基线 + 每天一行记录。
 * 版本 2 新增 `ANCHOR=` 行；版本 1 旧备份仍可读取，基线视为缺失（导入时保留当前基线）。
 * 不依赖 Android，便于单测；解析严格，任何一行不合法都视为无效备份，避免半套数据覆盖现有记录。
 */
object HealthBackupCodec {
    const val HEADER = "ZENKIT-HEALTH-BACKUP"
    private const val VERSION_LINE_V1 = "VERSION=1"
    private const val VERSION_LINE_V2 = "VERSION=2"
    private const val KEY_SETTINGS = "SETTINGS="
    private const val KEY_ANCHOR = "ANCHOR="
    private const val KEY_DAY = "DAY="

    fun encode(
        settings: HealthSettings,
        days: List<DailySteps>,
        anchor: SensorAnchor? = null,
    ): String = buildString {
        appendLine(HEADER)
        appendLine(VERSION_LINE_V2)
        appendLine(KEY_SETTINGS + HealthStateCodec.encodeSettings(settings))
        anchor?.let { appendLine(KEY_ANCHOR + HealthStateCodec.encodeAnchor(it)) }
        days.sortedBy { it.epochDay }.forEach { day ->
            appendLine("$KEY_DAY${day.epochDay},${day.steps},${day.updatedAt}")
        }
    }

    fun decode(raw: String?): HealthBackup? {
        if (raw.isNullOrBlank()) return null
        // 容忍部分编辑器写入的 UTF-8 BOM，避免合法备份因首行开头多一个不可见字符被拒绝。
        val normalized = raw.removePrefix("\uFEFF")
        val lines = normalized.split("\r\n", "\n", "\r").map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 3) return null
        if (lines[0] != HEADER) return null
        val legacyV1 = when (lines[1]) {
            VERSION_LINE_V1 -> true
            VERSION_LINE_V2 -> false
            else -> return null
        }
        if (!lines[2].startsWith(KEY_SETTINGS)) return null
        val settings = HealthStateCodec.decodeSettingsOrNull(lines[2].removePrefix(KEY_SETTINGS)) ?: return null
        var anchor: SensorAnchor? = null
        var index = 3
        if (!legacyV1 && index < lines.size && lines[index].startsWith(KEY_ANCHOR)) {
            anchor = HealthStateCodec.decodeAnchor(lines[index].removePrefix(KEY_ANCHOR))
                ?.takeIf { it.epochDay in 0L..StepStatistics.MAX_SUPPORTED_EPOCH_DAY }
                ?: return null
            index++
        }
        val days = LinkedHashMap<Long, DailySteps>()
        while (index < lines.size) {
            val line = lines[index]
            if (!line.startsWith(KEY_DAY)) return null
            val parts = line.removePrefix(KEY_DAY).split(",")
            if (parts.size != 3) return null
            // 超出 LocalDate 范围的日期会让历史 / 统计页换算日期时抛异常，按无效备份整体拒绝。
            val epochDay = parts[0].toLongOrNull()
                ?.takeIf { it in 0L..StepStatistics.MAX_SUPPORTED_EPOCH_DAY } ?: return null
            val steps = parts[1].toIntOrNull()?.takeIf { it >= 0 } ?: return null
            val updatedAt = parts[2].toLongOrNull()?.takeIf { it >= 0 } ?: return null
            days[epochDay] = DailySteps(epochDay = epochDay, steps = steps, updatedAt = updatedAt)
            index++
        }
        return HealthBackup(settings = settings, days = days.values.toList(), anchor = anchor)
    }
}

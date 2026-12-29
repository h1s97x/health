package com.zenkit.health.data

import com.zenkit.health.domain.HealthRules
import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.domain.SensorAnchor
import com.zenkit.health.domain.ThemeMode
import com.zenkit.health.domain.UnitSystem

/** 设置与计步基线的文本编解码；任何损坏或越界记录都安全回退，不影响启动。 */
object HealthStateCodec {
    private const val VERSION_V1 = "1"

    /** 设置格式 v2 比 v1 多一个单位制字段；v1 记录仍可读取，单位制按公制处理。 */
    private const val VERSION = "2"
    private const val SETTINGS_PARTS_V1 = 5
    private const val SETTINGS_PARTS = 6

    /** 计步基线格式未变，继续保持 v1，已保存的基线升级后仍可读取、不会触发重置。 */
    private const val ANCHOR_VERSION = "1"
    private const val ANCHOR_PARTS = 3

    fun encodeSettings(settings: HealthSettings): String = listOf(
        VERSION,
        settings.targetSteps.toString(),
        settings.heightCm.toString(),
        settings.weightKg.toString(),
        settings.themeMode.name,
        settings.unitSystem.name,
    ).joinToString("|")

    fun decodeSettings(raw: String?): HealthSettings = decodeSettingsOrNull(raw) ?: HealthSettings()

    /** 严格解析：版本、字段数、数值范围或枚举任一不合法都返回 null；用于区分损坏记录与默认设置。 */
    fun decodeSettingsOrNull(raw: String?): HealthSettings? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split("|")
        val version = parts[0]
        val expectedParts = when (version) {
            VERSION_V1 -> SETTINGS_PARTS_V1
            VERSION -> SETTINGS_PARTS
            else -> return null
        }
        if (parts.size != expectedParts) return null
        val target = parts[1].toIntOrNull() ?: return null
        val height = parts[2].toIntOrNull() ?: return null
        val weight = parts[3].toIntOrNull() ?: return null
        val theme = runCatching { ThemeMode.valueOf(parts[4]) }.getOrNull() ?: return null
        val units = if (version == VERSION) {
            runCatching { UnitSystem.valueOf(parts[5]) }.getOrNull() ?: return null
        } else {
            UnitSystem.METRIC
        }
        if (
            !HealthRules.isValidTarget(target) ||
            !HealthRules.isValidHeight(height) ||
            !HealthRules.isValidWeight(weight)
        ) {
            return null
        }
        return HealthSettings(
            targetSteps = target,
            heightCm = height,
            weightKg = weight,
            themeMode = theme,
            unitSystem = units,
        )
    }

    fun encodeAnchor(anchor: SensorAnchor): String = listOf(
        ANCHOR_VERSION,
        anchor.epochDay.toString(),
        anchor.lastRawSteps.toString(),
    ).joinToString("|")

    fun decodeAnchor(raw: String?): SensorAnchor? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split("|")
        if (parts.size != ANCHOR_PARTS || parts[0] != ANCHOR_VERSION) return null
        val epochDay = parts[1].toLongOrNull() ?: return null
        val lastRaw = parts[2].toLongOrNull() ?: return null
        if (epochDay < 0L || lastRaw < 0L) return null
        return SensorAnchor(lastRawSteps = lastRaw, epochDay = epochDay)
    }
}

package com.zenkit.health.data

import com.zenkit.health.domain.HealthRules
import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.domain.SensorAnchor
import com.zenkit.health.domain.ThemeMode

/** 设置与计步基线的文本编解码；任何损坏或越界记录都安全回退，不影响启动。 */
object HealthStateCodec {
    private const val VERSION = "1"
    private const val SETTINGS_PARTS = 5
    private const val ANCHOR_PARTS = 3

    fun encodeSettings(settings: HealthSettings): String = listOf(
        VERSION,
        settings.targetSteps.toString(),
        settings.heightCm.toString(),
        settings.weightKg.toString(),
        settings.themeMode.name,
    ).joinToString("|")

    fun decodeSettings(raw: String?): HealthSettings {
        if (raw.isNullOrBlank()) return HealthSettings()
        val parts = raw.split("|")
        if (parts.size != SETTINGS_PARTS || parts[0] != VERSION) return HealthSettings()
        val target = parts[1].toIntOrNull() ?: return HealthSettings()
        val height = parts[2].toIntOrNull() ?: return HealthSettings()
        val weight = parts[3].toIntOrNull() ?: return HealthSettings()
        val theme = runCatching { ThemeMode.valueOf(parts[4]) }.getOrNull() ?: return HealthSettings()
        val settings = HealthSettings(targetSteps = target, heightCm = height, weightKg = weight, themeMode = theme)
        return if (
            HealthRules.isValidTarget(target) &&
            HealthRules.isValidHeight(height) &&
            HealthRules.isValidWeight(weight)
        ) {
            settings
        } else {
            HealthSettings()
        }
    }

    fun encodeAnchor(anchor: SensorAnchor): String = listOf(
        VERSION,
        anchor.epochDay.toString(),
        anchor.lastRawSteps.toString(),
    ).joinToString("|")

    fun decodeAnchor(raw: String?): SensorAnchor? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split("|")
        if (parts.size != ANCHOR_PARTS || parts[0] != VERSION) return null
        val epochDay = parts[1].toLongOrNull() ?: return null
        val lastRaw = parts[2].toLongOrNull() ?: return null
        if (lastRaw < 0L) return null
        return SensorAnchor(lastRawSteps = lastRaw, epochDay = epochDay)
    }
}

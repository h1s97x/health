package com.zenkit.health.ui

import com.zenkit.health.R
import java.util.Locale

fun HealthMessage.textRes(): Int = when (this) {
    HealthMessage.GOAL_UPDATED -> R.string.message_goal_updated
    HealthMessage.GOAL_INVALID -> R.string.message_goal_invalid
    HealthMessage.BODY_UPDATED -> R.string.message_body_updated
    HealthMessage.BODY_INVALID -> R.string.message_body_invalid
    HealthMessage.REBOOT_RESET -> R.string.message_reboot_reset
    HealthMessage.DAY_CHANGED -> R.string.message_day_changed
    HealthMessage.SENSOR_START_FAILED -> R.string.message_sensor_start_failed
    HealthMessage.BACKUP_EXPORTED -> R.string.message_backup_exported
    HealthMessage.BACKUP_EXPORT_FAILED -> R.string.message_backup_export_failed
    HealthMessage.BACKUP_IMPORTED -> R.string.message_backup_imported
    HealthMessage.BACKUP_INVALID -> R.string.message_backup_invalid
}

fun formatSteps(steps: Int): String = String.format(Locale.CHINA, "%,d", steps)

fun formatDistance(km: Double): String = String.format(Locale.CHINA, "%.2f", km)

fun formatStride(meters: Double): String = String.format(Locale.CHINA, "%.2f", meters)

fun formatBmi(bmi: Double): String = String.format(Locale.CHINA, "%.1f", bmi)

/** 柱状图顶部的紧凑步数：不足一万显示千分位，超过一万显示「x.x万」。 */
fun formatCompactSteps(steps: Int): String {
    if (steps < 10_000) return formatSteps(steps)
    val wan = steps / 10_000.0
    val formatted = if (wan >= 100.0) {
        String.format(Locale.CHINA, "%.0f", wan)
    } else {
        String.format(Locale.CHINA, "%.1f", wan).let { if (it.endsWith(".0")) it.dropLast(2) else it }
    }
    return "${formatted}万"
}

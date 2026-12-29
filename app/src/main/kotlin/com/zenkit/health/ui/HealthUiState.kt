package com.zenkit.health.ui

import com.zenkit.health.domain.DailySteps
import com.zenkit.health.domain.HealthEstimate
import com.zenkit.health.domain.HealthMetrics
import com.zenkit.health.domain.HealthSettings

enum class SensorStatus {
    /** 设备没有 TYPE_STEP_COUNTER 传感器，使用降级提示界面。 */
    UNSUPPORTED,

    /** 有传感器但尚未获得「身体活动」运行时权限。 */
    PERMISSION_REQUIRED,

    /** 用户拒绝了权限，需要引导到系统设置。 */
    PERMISSION_DENIED,

    /** 已授权并正在监听计步传感器。 */
    TRACKING,

    /** 权限与传感器都具备，但系统注册监听失败。 */
    START_FAILED,
}

enum class HealthMessage {
    GOAL_UPDATED,
    GOAL_INVALID,
    BODY_UPDATED,
    BODY_INVALID,
    REBOOT_RESET,
    DAY_CHANGED,
    SENSOR_START_FAILED,
    BACKUP_EXPORTED,
    BACKUP_EXPORT_FAILED,
    BACKUP_IMPORTED,
    BACKUP_INVALID,
}

data class HealthUiState(
    val settings: HealthSettings = HealthSettings(),
    val todayEpochDay: Long = 0L,
    val days: List<DailySteps> = emptyList(),
    val sensorStatus: SensorStatus = SensorStatus.UNSUPPORTED,
    val message: HealthMessage? = null,
    val messageId: Long = 0L,
    /** 仓库首次发出数据后置为 true，界面据此结束骨架加载状态。 */
    val loaded: Boolean = false,
) {
    val todaySteps: Int
        get() = days.firstOrNull { it.epochDay == todayEpochDay }?.steps ?: 0

    val estimate: HealthEstimate
        get() = HealthMetrics.estimate(
            steps = todaySteps,
            targetSteps = settings.targetSteps,
            heightCm = settings.heightCm,
            weightKg = settings.weightKg,
        )
}

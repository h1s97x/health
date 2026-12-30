package com.zenkit.health.domain

/** 持久化的计步基线：上一次读取到的开机累计原始值，以及它所属的本地日期。 */
data class SensorAnchor(
    val lastRawSteps: Long,
    val epochDay: Long,
)

/** 需要向用户说明的基线重置事件。 */
enum class SensorBaselineEvent {
    /** 首次建立基线，不代表异常。 */
    FIRST_BASELINE,

    /** 本地日期变化，今日步数从新的一天重新累计。 */
    DAY_CHANGED,

    /** 原始累计值变小，判定为设备重启后传感器归零，已建立新基线。 */
    REBOOT_RESET,
}

data class StepCounterResult(
    val deltaSteps: Int,
    val anchor: SensorAnchor,
    val event: SensorBaselineEvent? = null,
)

/**
 * `TYPE_STEP_COUNTER` 原始值处理器（原创实现）。
 *
 * 硬件返回的是“开机以来累计步数”，应用不能把它直接当成今日步数。处理规则：
 * 1. 首次收到事件只记录基线，不记步；
 * 2. 同一天内按当前值与上次基线的差值累加；
 * 3. 同一天内当前值小于上次基线，说明设备重启归零，把当前值（开机后今天已走的步数）计入今日并重建基线；
 * 4. 跨入新的一天：若未重启则从当前值为新起点（跨界步数无法精确拆分）；若同时发生归零则把当前值计入新的一天；
 * 5. 日期回退（用户手动改时间）或非法数值：重置基线或直接忽略，绝不产生负步数。
 */
class StepCounterTracker(initialAnchor: SensorAnchor? = null) {

    var anchor: SensorAnchor? = initialAnchor?.takeIf { it.isValid() }
        private set

    fun restore(saved: SensorAnchor?) {
        anchor = saved?.takeIf { it.isValid() }
    }

    fun reset() {
        anchor = null
    }

    fun onRawValue(rawValue: Float, epochDay: Long): StepCounterResult? {
        if (!rawValue.isFinite() || rawValue < 0f) return null
        val raw = rawValue.toLong()
        val previous = anchor
        if (previous == null) {
            val fresh = SensorAnchor(raw, epochDay)
            anchor = fresh
            return StepCounterResult(0, fresh, SensorBaselineEvent.FIRST_BASELINE)
        }

        val result = when {
            epochDay > previous.epochDay && raw < previous.lastRawSteps -> {
                // 跨天且累计值变小：只确定发生了重启，无法确认重启是在零点之前还是之后，
                // raw 可能包含重启后跨越多天的步数，全部记到新一天会造成重复 / 夸大计数；
                // 因此仅把当前值作为新一天基线（与正常跨天一致，不补记步数）。
                StepCounterResult(0, SensorAnchor(raw, epochDay), SensorBaselineEvent.REBOOT_RESET)
            }

            epochDay > previous.epochDay -> {
                // 正常跨天：无法拆分零点前后的步数，以当前原始值作为新一天基线。
                StepCounterResult(0, SensorAnchor(raw, epochDay), SensorBaselineEvent.DAY_CHANGED)
            }

            epochDay < previous.epochDay -> {
                // 系统日期被往回调：按新的日期重新建立基线，避免步数记到未来日期。
                StepCounterResult(0, SensorAnchor(raw, epochDay), SensorBaselineEvent.DAY_CHANGED)
            }

            raw >= previous.lastRawSteps -> {
                StepCounterResult((raw - previous.lastRawSteps).toDelta(), SensorAnchor(raw, epochDay), null)
            }

            else -> {
                // 同一天内累计值变小：设备重启归零，重启后走的 raw 步仍属于今天。
                StepCounterResult(raw.toDelta(), SensorAnchor(raw, epochDay), SensorBaselineEvent.REBOOT_RESET)
            }
        }
        anchor = result.anchor
        return result
    }

    private fun Long.toDelta(): Int = coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()

    private fun SensorAnchor.isValid(): Boolean = lastRawSteps >= 0L
}

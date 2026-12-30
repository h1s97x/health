package com.zenkit.health.notifications

/**
 * 每日步数目标达成通知的抽象，便于在 JVM 单测中替换为假实现。
 * 仅在用户实际跨过目标时调用一次（同一天同一目标去重由 ViewModel 负责）。
 */
fun interface GoalNotifier {
    fun notifyGoalReached(epochDay: Long, steps: Int, targetSteps: Int)

    companion object {
        /** 默认实现：不做任何事，用于测试或未接入通知的场景。 */
        val NONE = GoalNotifier { _, _, _ -> }
    }
}

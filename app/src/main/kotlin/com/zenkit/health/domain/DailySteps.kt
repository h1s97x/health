package com.zenkit.health.domain

/** 某一天的步数记录，epochDay 为本地日期对应的纪元日。 */
data class DailySteps(
    val epochDay: Long,
    val steps: Int,
    val updatedAt: Long = 0L,
)

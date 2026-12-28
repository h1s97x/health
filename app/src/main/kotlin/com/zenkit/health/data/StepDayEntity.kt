package com.zenkit.health.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.zenkit.health.domain.DailySteps

/** Room 每日步数表：以本地日期纪元日为主键，一天一行。 */
@Entity(tableName = "step_days")
data class StepDayEntity(
    @PrimaryKey val epochDay: Long,
    val steps: Int,
    val updatedAt: Long,
)

internal fun StepDayEntity.toDomain(): DailySteps = DailySteps(
    epochDay = epochDay,
    steps = steps.coerceAtLeast(0),
    updatedAt = updatedAt,
)

internal fun DailySteps.toEntity(): StepDayEntity = StepDayEntity(
    epochDay = epochDay,
    steps = steps.coerceAtLeast(0),
    updatedAt = updatedAt,
)

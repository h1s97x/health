package com.zenkit.health.data

import com.zenkit.health.domain.DailySteps
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 每日步数仓库：界面只依赖该接口，Room 与测试替身可以自由替换。 */
interface StepRepository {
    val days: Flow<List<DailySteps>>
    suspend fun getDay(epochDay: Long): DailySteps?
    suspend fun addSteps(epochDay: Long, deltaSteps: Int, updatedAt: Long): DailySteps

    /** 用给定记录整体替换现有每日步数（本地备份导入使用）。 */
    suspend fun replaceAll(days: List<DailySteps>)
}

class RoomStepRepository(
    private val dao: StepDao,
) : StepRepository {
    private val writeLock = Mutex()

    override val days: Flow<List<DailySteps>> = dao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    override suspend fun getDay(epochDay: Long): DailySteps? = dao.findByDay(epochDay)?.toDomain()

    override suspend fun addSteps(epochDay: Long, deltaSteps: Int, updatedAt: Long): DailySteps =
        writeLock.withLock {
            val current = dao.findByDay(epochDay)
            val delta = deltaSteps.coerceAtLeast(0)
            val newSteps = ((current?.steps ?: 0).toLong() + delta)
                .coerceIn(0L, Int.MAX_VALUE.toLong())
                .toInt()
            val entity = StepDayEntity(
                epochDay = epochDay,
                steps = newSteps,
                updatedAt = updatedAt,
            )
            dao.upsert(entity)
            entity.toDomain()
        }

    override suspend fun replaceAll(days: List<DailySteps>) {
        writeLock.withLock {
            dao.clear()
            dao.upsertAll(days.map { it.toEntity() })
        }
    }
}

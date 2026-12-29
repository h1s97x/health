package com.zenkit.health.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class StepDao {
    @Query("SELECT * FROM step_days ORDER BY epochDay DESC")
    abstract fun observeAll(): Flow<List<StepDayEntity>>

    @Query("SELECT * FROM step_days WHERE epochDay = :epochDay LIMIT 1")
    abstract suspend fun findByDay(epochDay: Long): StepDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(entity: StepDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAll(entities: List<StepDayEntity>)

    @Query("DELETE FROM step_days")
    abstract suspend fun clear()

    /** 清空后整体写入导入记录；同一事务内执行，写入失败时保留原有数据。 */
    @Transaction
    open suspend fun replaceAll(entities: List<StepDayEntity>) {
        clear()
        upsertAll(entities)
    }
}

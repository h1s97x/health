package com.zenkit.health.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StepDao {
    @Query("SELECT * FROM step_days ORDER BY epochDay DESC")
    fun observeAll(): Flow<List<StepDayEntity>>

    @Query("SELECT * FROM step_days WHERE epochDay = :epochDay LIMIT 1")
    suspend fun findByDay(epochDay: Long): StepDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StepDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<StepDayEntity>)

    @Query("DELETE FROM step_days")
    suspend fun clear()
}

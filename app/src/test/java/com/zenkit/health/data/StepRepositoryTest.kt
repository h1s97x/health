package com.zenkit.health.data

import com.zenkit.health.domain.DailySteps
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StepRepositoryTest {
    private class FakeStepDao : StepDao() {
        private val state = MutableStateFlow<Map<Long, StepDayEntity>>(emptyMap())

        override fun observeAll(): Flow<List<StepDayEntity>> =
            state.map { map -> map.values.sortedByDescending { it.epochDay } }

        override suspend fun findByDay(epochDay: Long): StepDayEntity? = state.value[epochDay]

        override suspend fun upsert(entity: StepDayEntity) {
            state.value = state.value + (entity.epochDay to entity)
        }

        override suspend fun upsertAll(entities: List<StepDayEntity>) {
            state.value = state.value + entities.associateBy { it.epochDay }
        }

        override suspend fun clear() {
            state.value = emptyMap()
        }
    }

    @Test
    fun `add steps accumulates per day and keeps days separate`() = runTest {
        val repository = RoomStepRepository(FakeStepDao())
        assertEquals(emptyList(), repository.days.first())
        assertNull(repository.getDay(100L))

        assertEquals(120, repository.addSteps(100L, 120, 1_000L).steps)
        assertEquals(150, repository.addSteps(100L, 30, 2_000L).steps)
        assertEquals(40, repository.addSteps(101L, 40, 3_000L).steps)

        assertEquals(listOf(101L, 100L), repository.days.first().map { it.epochDay })
        assertEquals(150, repository.getDay(100L)?.steps)
        assertEquals(2_000L, repository.getDay(100L)?.updatedAt)
        assertEquals(40, repository.getDay(101L)?.steps)
    }

    @Test
    fun `negative delta never lowers steps and overflow is clamped`() = runTest {
        val repository = RoomStepRepository(FakeStepDao())
        repository.addSteps(5L, 80, 1L)
        assertEquals(80, repository.addSteps(5L, -20, 2L).steps)
        assertEquals(80, repository.getDay(5L)?.steps)

        repository.addSteps(6L, Int.MAX_VALUE, 3L)
        assertEquals(Int.MAX_VALUE, repository.addSteps(6L, 500, 4L).steps)
    }

    @Test
    fun `replaceAll swaps every stored day for the imported records`() = runTest {
        val repository = RoomStepRepository(FakeStepDao())
        repository.addSteps(100L, 500, 1L)
        repository.addSteps(101L, 600, 2L)

        val imported = listOf(
            DailySteps(epochDay = 100L, steps = 9_999, updatedAt = 99L),
            DailySteps(epochDay = 200L, steps = 4_321, updatedAt = 88L),
        )
        repository.replaceAll(imported)

        assertEquals(listOf(200L, 100L), repository.days.first().map { it.epochDay })
        assertEquals(9_999, repository.getDay(100L)?.steps)
        assertEquals(99L, repository.getDay(100L)?.updatedAt)
        assertEquals(4_321, repository.getDay(200L)?.steps)
        assertNull(repository.getDay(101L))

        repository.replaceAll(emptyList())
        assertEquals(emptyList(), repository.days.first())
    }
}

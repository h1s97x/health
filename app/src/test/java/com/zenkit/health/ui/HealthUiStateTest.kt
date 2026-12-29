package com.zenkit.health.ui

import com.zenkit.health.domain.DailySteps
import com.zenkit.health.domain.HealthSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HealthUiStateTest {
    @Test
    fun `default state has no steps defaults estimate and is not loaded`() {
        val state = HealthUiState()
        assertEquals(0, state.todaySteps)
        assertEquals(0, state.estimate.steps)
        assertEquals(0f, state.estimate.progress)
        assertEquals(0, state.estimate.progressPercent)
        assertEquals(HealthSettings().targetSteps, state.estimate.remainingSteps)
        assertFalse(state.estimate.goalReached)
        assertFalse(state.loaded)
        assertNull(state.message)
        assertEquals(0L, state.messageId)
        assertEquals(SensorStatus.UNSUPPORTED, state.sensorStatus)
    }

    @Test
    fun `today steps pick only the matching day and estimate follows settings`() {
        val state = HealthUiState(
            settings = HealthSettings(targetSteps = 10_000, heightCm = 170, weightKg = 65),
            todayEpochDay = 200L,
            days = listOf(
                DailySteps(epochDay = 199L, steps = 9_000),
                DailySteps(epochDay = 200L, steps = 5_000),
                DailySteps(epochDay = 201L, steps = 7_777),
            ),
            loaded = true,
        )

        assertEquals(5_000, state.todaySteps)
        val estimate = state.estimate
        assertEquals(5_000, estimate.steps)
        assertEquals(0.5f, estimate.progress)
        assertEquals(50, estimate.progressPercent)
        assertEquals(5_000, estimate.remainingSteps)
        assertFalse(estimate.goalReached)
        assertEquals(3.5275, estimate.distanceKm, 0.0001)
        assertEquals(162, estimate.caloriesKcal)
        assertTrue(state.loaded)
    }

    @Test
    fun `every health message maps to its own string resource`() {
        val resources = HealthMessage.entries.map { it.textRes() }
        assertEquals(HealthMessage.entries.size, resources.toSet().size)
    }
}

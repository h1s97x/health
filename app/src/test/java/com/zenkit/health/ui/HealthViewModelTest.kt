package com.zenkit.health.ui

import com.zenkit.health.data.HealthBackupCodec
import com.zenkit.health.data.HealthStore
import com.zenkit.health.data.StepRepository
import com.zenkit.health.domain.DailySteps
import com.zenkit.health.domain.HealthRules
import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.domain.SensorAnchor
import com.zenkit.health.domain.ThemeMode
import com.zenkit.health.domain.UnitSystem
import com.zenkit.health.hardware.StepSensor
import com.zenkit.health.notifications.GoalNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HealthViewModelTest {

    private class FakeStepSensor(
        override var isAvailable: Boolean = true,
        var startResult: Boolean = true,
        var throwOnStart: Boolean = false,
    ) : StepSensor {
        var startCount = 0
        var stopCount = 0
        var callback: ((Float) -> Unit)? = null

        override fun start(onRawValue: (Float) -> Unit): Boolean {
            startCount++
            if (throwOnStart) throw IllegalStateException("sensor boom")
            if (startResult) callback = onRawValue
            return startResult
        }

        override fun stop() {
            stopCount++
            callback = null
        }

        /** 模拟传感器推来一条开机累计步数。 */
        fun emit(rawValue: Float) {
            val listener = callback ?: error("sensor is not started")
            listener(rawValue)
        }
    }

    private class FakeStepRepository(initial: List<DailySteps> = emptyList()) : StepRepository {
        private val state = MutableStateFlow(initial.sortedBy { it.epochDay })
        val addCalls = mutableListOf<Triple<Long, Int, Long>>()

        override val days: Flow<List<DailySteps>> = state

        override suspend fun getDay(epochDay: Long): DailySteps? =
            state.value.firstOrNull { it.epochDay == epochDay }

        override suspend fun addSteps(epochDay: Long, deltaSteps: Int, updatedAt: Long): DailySteps {
            addCalls += Triple(epochDay, deltaSteps, updatedAt)
            if (failAdd) throw IllegalStateException("add failed")
            val current = state.value.firstOrNull { it.epochDay == epochDay }
            val updated = DailySteps(
                epochDay = epochDay,
                steps = (current?.steps ?: 0) + deltaSteps,
                updatedAt = updatedAt,
            )
            state.value = (state.value.filterNot { it.epochDay == epochDay } + updated)
                .sortedBy { it.epochDay }
            return updated
        }

        var replaceCalls = 0
        var failReplace = false
        var failAdd = false

        override suspend fun replaceAll(days: List<DailySteps>) {
            replaceCalls++
            if (failReplace) throw IllegalStateException("replace failed")
            state.value = days.sortedBy { it.epochDay }
        }
    }

    private class FakeHealthStore(
        var settings: HealthSettings = HealthSettings(),
        var anchor: SensorAnchor? = null,
    ) : HealthStore {
        var settingsWrites = 0
        var anchorWrites = 0

        override fun loadSettings(): HealthSettings = settings

        override fun saveSettings(settings: HealthSettings) {
            settingsWrites++
            this.settings = settings
        }

        override fun loadAnchor(): SensorAnchor? = anchor

        override fun saveAnchor(anchor: SensorAnchor) {
            anchorWrites++
            this.anchor = anchor
        }
    }

    private class FakeGoalNotifier : GoalNotifier {
        val calls = mutableListOf<Triple<Long, Int, Int>>()

        override fun notifyGoalReached(epochDay: Long, steps: Int, targetSteps: Int) {
            calls += Triple(epochDay, steps, targetSteps)
        }
    }

    private val day = LocalDate.of(2026, 12, 29).toEpochDay()
    private val dayStartMillis = LocalDate.of(2026, 12, 29)
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()

    private var now = dayStartMillis + 9 * 60 * 60 * 1000L
    private lateinit var sensor: FakeStepSensor
    private lateinit var repository: FakeStepRepository
    private lateinit var store: FakeHealthStore
    private lateinit var goalNotifier: FakeGoalNotifier

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        now = dayStartMillis + 9 * 60 * 60 * 1000L
        sensor = FakeStepSensor()
        repository = FakeStepRepository()
        store = FakeHealthStore()
        goalNotifier = FakeGoalNotifier()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(notifier: GoalNotifier = goalNotifier): HealthViewModel = HealthViewModel(
        sensor = sensor,
        repository = repository,
        store = store,
        clock = { now },
        zoneId = { ZoneOffset.UTC },
        goalNotifier = notifier,
    )

    @Test
    fun `unsupported device degrades to UNSUPPORTED without touching sensor`() {
        sensor.isAvailable = false
        val viewModel = createViewModel()

        assertEquals(SensorStatus.UNSUPPORTED, viewModel.uiState.value.sensorStatus)
        viewModel.onAppForegrounded(hasPermission = true)
        viewModel.onPermissionResult(true)

        assertEquals(SensorStatus.UNSUPPORTED, viewModel.uiState.value.sensorStatus)
        assertEquals(0, sensor.startCount)
        assertEquals(0, sensor.stopCount)
        assertEquals(0, viewModel.uiState.value.todaySteps)
    }

    @Test
    fun `available sensor starts with PERMISSION_REQUIRED and tracks only after permission and foreground`() {
        val viewModel = createViewModel()
        assertEquals(SensorStatus.PERMISSION_REQUIRED, viewModel.uiState.value.sensorStatus)

        viewModel.onAppForegrounded(hasPermission = false)
        assertEquals(SensorStatus.PERMISSION_REQUIRED, viewModel.uiState.value.sensorStatus)
        assertEquals(0, sensor.startCount)

        viewModel.onPermissionResult(true)
        assertEquals(SensorStatus.TRACKING, viewModel.uiState.value.sensorStatus)
        assertEquals(1, sensor.startCount)

        // 已经启动时再次进入前台不会重复注册监听
        viewModel.onAppForegrounded(hasPermission = true)
        assertEquals(1, sensor.startCount)
        assertEquals(SensorStatus.TRACKING, viewModel.uiState.value.sensorStatus)
    }

    @Test
    fun `denied permission switches to PERMISSION_DENIED and granting again recovers`() {
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)
        assertEquals(SensorStatus.TRACKING, viewModel.uiState.value.sensorStatus)

        viewModel.onPermissionResult(false)
        assertEquals(SensorStatus.PERMISSION_DENIED, viewModel.uiState.value.sensorStatus)
        assertEquals(1, sensor.stopCount)

        viewModel.onPermissionResult(true)
        assertEquals(SensorStatus.TRACKING, viewModel.uiState.value.sensorStatus)
        assertEquals(2, sensor.startCount)
    }

    @Test
    fun `background stops sensor and foreground restarts it`() {
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)
        viewModel.onAppBackgrounded()

        assertEquals(1, sensor.stopCount)
        assertNull(sensor.callback)

        viewModel.onAppForegrounded(hasPermission = true)
        assertEquals(2, sensor.startCount)
        assertNotNull(sensor.callback)
        assertEquals(SensorStatus.TRACKING, viewModel.uiState.value.sensorStatus)
    }

    @Test
    fun `start failure reports START_FAILED with message and retrySensor recovers`() {
        sensor.startResult = false
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)

        assertEquals(SensorStatus.START_FAILED, viewModel.uiState.value.sensorStatus)
        assertEquals(HealthMessage.SENSOR_START_FAILED, viewModel.uiState.value.message)
        assertEquals(1L, viewModel.uiState.value.messageId)

        sensor.startResult = true
        viewModel.retrySensor()

        assertEquals(SensorStatus.TRACKING, viewModel.uiState.value.sensorStatus)
        assertEquals(2, sensor.startCount)
        assertNotNull(sensor.callback)
    }

    @Test
    fun `throwing sensor start is captured as START_FAILED`() {
        sensor.throwOnStart = true
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)

        assertEquals(SensorStatus.START_FAILED, viewModel.uiState.value.sensorStatus)
        assertEquals(HealthMessage.SENSOR_START_FAILED, viewModel.uiState.value.message)
    }

    @Test
    fun `first reading only stores anchor and later readings add deltas to today`() {
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)
        val beforeReading = now

        sensor.emit(1_000f)
        assertTrue(repository.addCalls.isEmpty())
        assertEquals(SensorAnchor(1_000, day), store.anchor)
        assertEquals(1, store.anchorWrites)
        assertEquals(0, viewModel.uiState.value.todaySteps)
        assertNull(viewModel.uiState.value.message)

        sensor.emit(1_040f)
        sensor.emit(1_100f)

        assertEquals(listOf(Triple(day, 40, beforeReading), Triple(day, 60, beforeReading)), repository.addCalls)
        assertEquals(100, viewModel.uiState.value.todaySteps)
        assertEquals(SensorAnchor(1_100, day), store.anchor)
        assertEquals(3, store.anchorWrites)
        assertEquals(listOf(Triple(day, 40, beforeReading), Triple(day, 60, beforeReading)).size, repository.addCalls.size)
    }

    @Test
    fun `reboot reset on same day credits raw steps and emits REBOOT_RESET`() {
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)
        sensor.emit(5_000f)
        viewModel.dismissMessage(viewModel.uiState.value.messageId)

        sensor.emit(3f)

        assertEquals(Triple(day, 3, now), repository.addCalls.single())
        assertEquals(HealthMessage.REBOOT_RESET, viewModel.uiState.value.message)
        assertEquals(SensorAnchor(3, day), store.anchor)
        assertEquals(3, viewModel.uiState.value.todaySteps)

        sensor.emit(25f)
        assertEquals(Triple(day, 22, now), repository.addCalls.last())
        assertEquals(25, viewModel.uiState.value.todaySteps)
        assertEquals(HealthMessage.REBOOT_RESET, viewModel.uiState.value.message)
    }

    @Test
    fun `day change resets baseline and emits DAY_CHANGED`() {
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)
        sensor.emit(5_000f)

        now += 24 * 60 * 60 * 1000L
        sensor.emit(5_120f)

        assertEquals(emptyList(), repository.addCalls)
        assertEquals(HealthMessage.DAY_CHANGED, viewModel.uiState.value.message)
        assertEquals(day + 1, viewModel.uiState.value.todayEpochDay)
        assertEquals(SensorAnchor(5_120, day + 1), store.anchor)
        assertEquals(0, viewModel.uiState.value.todaySteps)

        sensor.emit(5_150f)
        assertEquals(Triple(day + 1, 30, now), repository.addCalls.single())
        assertEquals(30, viewModel.uiState.value.todaySteps)
    }

    @Test
    fun `persisted anchor restores same-day totals after view model is recreated`() {
        val first = createViewModel()
        first.onAppForegrounded(hasPermission = true)
        sensor.emit(2_000f)
        sensor.emit(2_050f)
        assertEquals(50, first.uiState.value.todaySteps)

        sensor = FakeStepSensor()
        val second = createViewModel()
        assertEquals(50, second.uiState.value.todaySteps)
        second.onAppForegrounded(hasPermission = true)
        sensor.emit(2_080f)

        // 新 ViewModel 从持久化基线继续累加，今天总步数为 50 + 30
        assertEquals(Triple(day, 30, now), repository.addCalls.last())
        assertEquals(80, second.uiState.value.todaySteps)
        assertEquals(SensorAnchor(2_080, day), store.anchor)
    }

    @Test
    fun `existing repository days populate today steps on init`() {
        repository = FakeStepRepository(listOf(DailySteps(day, 3_200), DailySteps(day - 1, 9_000)))
        val viewModel = createViewModel()

        assertEquals(3_200, viewModel.uiState.value.todaySteps)
        assertEquals(day, viewModel.uiState.value.todayEpochDay)
    }

    @Test
    fun `refreshToday updates current day when clock crosses midnight`() {
        val viewModel = createViewModel()
        assertEquals(day, viewModel.uiState.value.todayEpochDay)

        now += 24 * 60 * 60 * 1000L
        viewModel.refreshToday()

        assertEquals(day + 1, viewModel.uiState.value.todayEpochDay)
    }

    @Test
    fun `setTargetSteps saves valid presets and rejects invalid values`() {
        val viewModel = createViewModel()
        val initialId = viewModel.uiState.value.messageId

        assertTrue(viewModel.setTargetSteps(10_000))
        assertEquals(10_000, viewModel.uiState.value.settings.targetSteps)
        assertEquals(10_000, store.settings.targetSteps)
        assertEquals(1, store.settingsWrites)
        assertEquals(HealthMessage.GOAL_UPDATED, viewModel.uiState.value.message)
        assertEquals(initialId + 1, viewModel.uiState.value.messageId)

        assertFalse(viewModel.setTargetSteps(HealthRules.MIN_TARGET_STEPS - 1))
        assertEquals(10_000, viewModel.uiState.value.settings.targetSteps)
        assertEquals(1, store.settingsWrites)
        assertEquals(HealthMessage.GOAL_INVALID, viewModel.uiState.value.message)
        assertEquals(initialId + 2, viewModel.uiState.value.messageId)

        assertTrue(viewModel.setTargetSteps(HealthRules.MAX_TARGET_STEPS))
        assertEquals(HealthRules.MAX_TARGET_STEPS, viewModel.uiState.value.settings.targetSteps)
        assertEquals(2, store.settingsWrites)
    }

    @Test
    fun `setBodyMetrics saves valid values and rejects out-of-range values`() {
        val viewModel = createViewModel()

        assertTrue(viewModel.setBodyMetrics(heightCm = 175, weightKg = 70))
        assertEquals(175, viewModel.uiState.value.settings.heightCm)
        assertEquals(70, viewModel.uiState.value.settings.weightKg)
        assertEquals(175, store.settings.heightCm)
        assertEquals(HealthMessage.BODY_UPDATED, viewModel.uiState.value.message)

        assertFalse(viewModel.setBodyMetrics(heightCm = 99, weightKg = 70))
        assertFalse(viewModel.setBodyMetrics(heightCm = 175, weightKg = 301))
        assertEquals(175, viewModel.uiState.value.settings.heightCm)
        assertEquals(70, viewModel.uiState.value.settings.weightKg)
        assertEquals(1, store.settingsWrites)
        assertEquals(HealthMessage.BODY_INVALID, viewModel.uiState.value.message)
    }

    @Test
    fun `setThemeMode persists only when mode changes and never emits a message`() {
        val viewModel = createViewModel()
        val initialId = viewModel.uiState.value.messageId

        viewModel.setThemeMode(ThemeMode.SYSTEM)
        assertEquals(0, store.settingsWrites)

        viewModel.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, viewModel.uiState.value.settings.themeMode)
        assertEquals(ThemeMode.DARK, store.settings.themeMode)
        assertEquals(1, store.settingsWrites)

        viewModel.setThemeMode(ThemeMode.DARK)
        assertEquals(1, store.settingsWrites)
        assertNull(viewModel.uiState.value.message)
        assertEquals(initialId, viewModel.uiState.value.messageId)
    }

    @Test
    fun `setUnitSystem persists only when units change and never emits a message`() {
        val viewModel = createViewModel()
        val initialId = viewModel.uiState.value.messageId

        viewModel.setUnitSystem(UnitSystem.METRIC)
        assertEquals(0, store.settingsWrites)

        viewModel.setUnitSystem(UnitSystem.IMPERIAL)
        assertEquals(UnitSystem.IMPERIAL, viewModel.uiState.value.settings.unitSystem)
        assertEquals(UnitSystem.IMPERIAL, store.settings.unitSystem)
        assertEquals(1, store.settingsWrites)

        viewModel.setUnitSystem(UnitSystem.IMPERIAL)
        assertEquals(1, store.settingsWrites)
        assertNull(viewModel.uiState.value.message)
        assertEquals(initialId, viewModel.uiState.value.messageId)
    }

    @Test
    fun `exportBackup emits header settings anchor and every stored day`() {
        repository = FakeStepRepository(
            listOf(
                DailySteps(epochDay = day - 1, steps = 3_000, updatedAt = 10L),
                DailySteps(epochDay = day, steps = 5_000, updatedAt = 20L),
            ),
        )
        store.settings = HealthSettings(targetSteps = 8_000, heightCm = 175, weightKg = 70)
        store.anchor = SensorAnchor(lastRawSteps = 7_000L, epochDay = day - 1)
        val viewModel = createViewModel()

        val text = viewModel.exportBackup()
        val lines = text.trim().lines()
        assertEquals("ZENKIT-HEALTH-BACKUP", lines[0])
        assertEquals("VERSION=2", lines[1])
        assertEquals("SETTINGS=2|8000|175|70|SYSTEM|METRIC", lines[2])
        assertEquals("ANCHOR=1|${day - 1}|7000", lines[3])
        assertEquals("DAY=${day - 1},3000,10", lines[4])
        assertEquals("DAY=$day,5000,20", lines[5])
        assertEquals(6, lines.size)
    }

    @Test
    fun `exportBackup omits anchor line when no baseline exists`() {
        repository = FakeStepRepository(
            listOf(DailySteps(epochDay = day, steps = 5_000, updatedAt = 20L)),
        )
        val viewModel = createViewModel()

        val lines = viewModel.exportBackup().trim().lines()
        assertEquals(
            listOf(
                "ZENKIT-HEALTH-BACKUP",
                "VERSION=2",
                "SETTINGS=2|8000|170|65|SYSTEM|METRIC",
                "DAY=$day,5000,20",
            ),
            lines,
        )
    }

    @Test
    fun `importBackup replaces settings days and anchor and reports success`() {
        repository = FakeStepRepository(listOf(DailySteps(epochDay = day - 5, steps = 100, updatedAt = 1L)))
        val viewModel = createViewModel()
        val anchor = SensorAnchor(lastRawSteps = 12_000L, epochDay = day)
        val backup = HealthBackupCodec.encode(
            HealthSettings(
                targetSteps = 10_000,
                heightCm = 180,
                weightKg = 75,
                themeMode = ThemeMode.DARK,
                unitSystem = UnitSystem.IMPERIAL,
            ),
            listOf(
                DailySteps(epochDay = day - 1, steps = 4_000, updatedAt = 50L),
                DailySteps(epochDay = day, steps = 7_000, updatedAt = 60L),
            ),
            anchor,
        )

        assertTrue(viewModel.importBackup(backup))
        val state = viewModel.uiState.value
        assertEquals(10_000, state.settings.targetSteps)
        assertEquals(UnitSystem.IMPERIAL, state.settings.unitSystem)
        assertEquals(ThemeMode.DARK, state.settings.themeMode)
        assertEquals(10_000, store.settings.targetSteps)
        assertEquals(1, store.settingsWrites)
        assertEquals(anchor, store.anchor)
        assertEquals(1, store.anchorWrites)
        assertEquals(1, repository.replaceCalls)
        assertEquals(listOf(day - 1, day), state.days.map { it.epochDay })
        assertEquals(7_000, state.todaySteps)
        assertEquals(HealthMessage.BACKUP_IMPORTED, state.message)

        // 导入的基线立即生效：同日后续读数按差值累加到恢复后的今日步数。
        viewModel.onAppForegrounded(hasPermission = true)
        sensor.emit(12_030f)
        assertEquals(Triple(day, 30, now), repository.addCalls.single())
        assertEquals(7_030, viewModel.uiState.value.todaySteps)
        assertEquals(SensorAnchor(lastRawSteps = 12_030L, epochDay = day), store.anchor)
    }

    @Test
    fun `legacy backup without anchor keeps current baseline on import`() {
        repository = FakeStepRepository(listOf(DailySteps(epochDay = day, steps = 2_000, updatedAt = 1L)))
        val currentAnchor = SensorAnchor(lastRawSteps = 2_000L, epochDay = day)
        store.anchor = currentAnchor
        val viewModel = createViewModel()
        val legacy = "ZENKIT-HEALTH-BACKUP\nVERSION=1\nSETTINGS=2|6000|175|70|SYSTEM|METRIC\nDAY=$day,4000,1"

        assertTrue(viewModel.importBackup(legacy))
        assertEquals(HealthMessage.BACKUP_IMPORTED, viewModel.uiState.value.message)
        assertEquals(currentAnchor, store.anchor)
        assertEquals(0, store.anchorWrites)

        viewModel.onAppForegrounded(hasPermission = true)
        sensor.emit(2_050f)
        assertEquals(Triple(day, 50, now), repository.addCalls.single())
        assertEquals(4_050, viewModel.uiState.value.todaySteps)
    }

    @Test
    fun `invalid backup changes nothing and reports the error`() {
        repository = FakeStepRepository(listOf(DailySteps(epochDay = day, steps = 2_000, updatedAt = 1L)))
        store.settings = HealthSettings(targetSteps = 6_000)
        val viewModel = createViewModel()
        val initialId = viewModel.uiState.value.messageId

        assertFalse(viewModel.importBackup("broken backup text"))
        assertFalse(viewModel.importBackup(null))
        assertEquals(6_000, viewModel.uiState.value.settings.targetSteps)
        assertEquals(0, store.settingsWrites)
        assertEquals(0, repository.replaceCalls)
        assertEquals(listOf(2_000), viewModel.uiState.value.days.map { it.steps })
        assertEquals(HealthMessage.BACKUP_INVALID, viewModel.uiState.value.message)
        assertEquals(initialId + 2, viewModel.uiState.value.messageId)
    }

    @Test
    fun `failed backup replace keeps settings days and anchor untouched and reports invalid`() {
        repository = FakeStepRepository(listOf(DailySteps(epochDay = day, steps = 2_000, updatedAt = 1L)))
        repository.failReplace = true
        store.settings = HealthSettings(targetSteps = 6_000, heightCm = 165, weightKg = 55)
        val currentAnchor = SensorAnchor(lastRawSteps = 10L, epochDay = day)
        store.anchor = currentAnchor
        val viewModel = createViewModel()
        val backup = HealthBackupCodec.encode(
            HealthSettings(targetSteps = 10_000, heightCm = 180, weightKg = 75, themeMode = ThemeMode.DARK),
            listOf(DailySteps(epochDay = day, steps = 9_000, updatedAt = 2L)),
            SensorAnchor(lastRawSteps = 99_000L, epochDay = day),
        )

        assertTrue(viewModel.importBackup(backup))
        val state = viewModel.uiState.value
        assertEquals(6_000, state.settings.targetSteps)
        assertEquals(165, state.settings.heightCm)
        assertEquals(6_000, store.settings.targetSteps)
        assertEquals(0, store.settingsWrites)
        assertEquals(currentAnchor, store.anchor)
        assertEquals(0, store.anchorWrites)
        assertEquals(1, repository.replaceCalls)
        assertEquals(listOf(2_000), state.days.map { it.steps })
        assertEquals(2_000, state.todaySteps)
        assertEquals(HealthMessage.BACKUP_INVALID, state.message)

        // 内存里的基线也未被替换：下一次读数仍从旧基线 10 继续累加。
        viewModel.onAppForegrounded(hasPermission = true)
        sensor.emit(15f)
        assertEquals(Triple(day, 5, now), repository.addCalls.single())
    }

    @Test
    fun `notifyBackupExported reports success and failure messages`() {
        val viewModel = createViewModel()
        val initialId = viewModel.uiState.value.messageId

        viewModel.notifyBackupExported(true)
        assertEquals(HealthMessage.BACKUP_EXPORTED, viewModel.uiState.value.message)
        assertEquals(initialId + 1, viewModel.uiState.value.messageId)

        viewModel.notifyBackupExported(false)
        assertEquals(HealthMessage.BACKUP_EXPORT_FAILED, viewModel.uiState.value.message)
        assertEquals(initialId + 2, viewModel.uiState.value.messageId)
    }

    @Test
    fun `dismissMessage only clears the matching message id`() {
        val viewModel = createViewModel()
        assertTrue(viewModel.setTargetSteps(6_000))
        val id = viewModel.uiState.value.messageId
        assertEquals(HealthMessage.GOAL_UPDATED, viewModel.uiState.value.message)

        viewModel.dismissMessage(id - 1)
        assertEquals(HealthMessage.GOAL_UPDATED, viewModel.uiState.value.message)

        viewModel.dismissMessage(id)
        assertNull(viewModel.uiState.value.message)
        assertEquals(id, viewModel.uiState.value.messageId)

        viewModel.dismissMessage(id)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `estimate reflects today steps and settings`() {
        repository = FakeStepRepository(listOf(DailySteps(day, 4_000)))
        store.settings = HealthSettings(targetSteps = 8_000, heightCm = 170, weightKg = 65)
        val viewModel = createViewModel()

        val estimate = viewModel.uiState.value.estimate
        assertEquals(4_000, estimate.steps)
        assertEquals(50, estimate.progressPercent)
        assertEquals(4_000, estimate.remainingSteps)
        assertFalse(estimate.goalReached)

        viewModel.setTargetSteps(3_000)
        assertTrue(viewModel.uiState.value.estimate.goalReached)
        assertEquals(0, viewModel.uiState.value.estimate.remainingSteps)
        assertEquals(133, viewModel.uiState.value.estimate.progressPercent)
    }

    @Test
    fun `repository first emission marks state as loaded`() {
        assertFalse(HealthUiState().loaded)

        val viewModel = createViewModel()

        assertTrue(viewModel.uiState.value.loaded)
    }

    @Test
    fun `non finite and negative raw values are ignored without updating anchor or steps`() {
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)

        sensor.emit(Float.NaN)
        sensor.emit(-12f)
        sensor.emit(Float.POSITIVE_INFINITY)

        assertNull(store.anchor)
        assertEquals(0, store.anchorWrites)
        assertTrue(repository.addCalls.isEmpty())
        assertEquals(0, viewModel.uiState.value.todaySteps)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `onCleared stops a running sensor exactly once`() {
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)
        assertNotNull(sensor.callback)
        assertEquals(0, sensor.stopCount)

        invokeOnCleared(viewModel)
        assertEquals(1, sensor.stopCount)
        assertNull(sensor.callback)

        invokeOnCleared(viewModel)
        assertEquals(1, sensor.stopCount)
    }

    @Test
    fun `goal notification fires once when steps cross the target and not below it`() {
        store.settings = HealthSettings(targetSteps = 1_000)
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)
        sensor.emit(0f)
        sensor.emit(500f)
        assertTrue(goalNotifier.calls.isEmpty())
        assertEquals(500, viewModel.uiState.value.todaySteps)

        sensor.emit(1_000f)
        assertEquals(listOf(Triple(day, 1_000, 1_000)), goalNotifier.calls)

        sensor.emit(1_100f)
        assertEquals(1, goalNotifier.calls.size)
        assertEquals(1_100, viewModel.uiState.value.todaySteps)
    }

    @Test
    fun `raising the target after reaching the old one notifies again on the new crossing`() {
        store.settings = HealthSettings(targetSteps = 1_000)
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)
        sensor.emit(0f)
        sensor.emit(1_200f)
        assertEquals(listOf(Triple(day, 1_200, 1_000)), goalNotifier.calls)

        assertTrue(viewModel.setTargetSteps(2_000))
        sensor.emit(1_500f)
        assertEquals(1, goalNotifier.calls.size)
        sensor.emit(2_100f)
        assertEquals(
            listOf(Triple(day, 1_200, 1_000), Triple(day, 2_100, 2_000)),
            goalNotifier.calls,
        )
    }

    @Test
    fun `steps already above target do not notify and failed writes notify nothing`() {
        repository = FakeStepRepository(listOf(DailySteps(day, 1_200)))
        store.settings = HealthSettings(targetSteps = 1_000)
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)
        sensor.emit(100f)
        sensor.emit(150f)
        assertTrue(goalNotifier.calls.isEmpty())
        assertEquals(1_250, viewModel.uiState.value.todaySteps)

        repository = FakeStepRepository(listOf(DailySteps(day, 900)))
        repository.failAdd = true
        val failing = createViewModel()
        failing.onAppForegrounded(hasPermission = true)
        sensor.emit(100f)
        sensor.emit(300f)
        assertTrue(goalNotifier.calls.isEmpty())
    }

    @Test
    fun `failed write keeps persisted anchor so a later session recovers the delta once`() {
        val viewModel = createViewModel()
        viewModel.onAppForegrounded(hasPermission = true)
        sensor.emit(100f)
        assertEquals(SensorAnchor(100, day), store.anchor)

        repository.failAdd = true
        sensor.emit(150f)
        assertEquals(SensorAnchor(100, day), store.anchor)
        assertTrue(goalNotifier.calls.isEmpty())

        repository.failAdd = false
        sensor = FakeStepSensor()
        val retry = createViewModel()
        retry.onAppForegrounded(hasPermission = true)
        sensor.emit(150f)

        assertEquals(50, retry.uiState.value.todaySteps)
        assertEquals(SensorAnchor(150, day), store.anchor)
    }

    private fun invokeOnCleared(viewModel: HealthViewModel) {
        val method = HealthViewModel::class.java.getDeclaredMethod("onCleared")
        method.isAccessible = true
        method.invoke(viewModel)
    }
}

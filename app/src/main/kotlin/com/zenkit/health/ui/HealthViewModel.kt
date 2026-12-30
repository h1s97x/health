package com.zenkit.health.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zenkit.health.AppContainer
import com.zenkit.health.data.HealthBackupCodec
import com.zenkit.health.data.HealthStore
import com.zenkit.health.data.StepRepository
import com.zenkit.health.domain.HealthRules
import com.zenkit.health.domain.SensorBaselineEvent
import com.zenkit.health.domain.StepCounterTracker
import com.zenkit.health.domain.ThemeMode
import com.zenkit.health.domain.UnitSystem
import com.zenkit.health.hardware.StepSensor
import com.zenkit.health.notifications.GoalNotifier
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

/**
 * 健康计步状态机：连接硬件传感器、计步基线与 Room 仓库，并同步设置与一次性提示。
 * 不依赖任何 Android UI 类型，可在 JVM 单测中用假的传感器 / 仓库 / 存储完整驱动。
 */
class HealthViewModel(
    private val sensor: StepSensor,
    private val repository: StepRepository,
    private val store: HealthStore,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zoneId: () -> ZoneId = ZoneId::systemDefault,
    private val goalNotifier: GoalNotifier = GoalNotifier.NONE,
) : ViewModel() {

    private val tracker = StepCounterTracker(store.loadAnchor())
    private val notifiedGoals = mutableSetOf<Pair<Long, Int>>()
    private var foreground = false
    private var permissionGranted = false
    private var permissionDenied = false
    private var sensorStarted = false

    private val _uiState = MutableStateFlow(
        HealthUiState(
            settings = store.loadSettings(),
            todayEpochDay = currentEpochDay(),
            sensorStatus = if (sensor.isAvailable) SensorStatus.PERMISSION_REQUIRED else SensorStatus.UNSUPPORTED,
        ),
    )
    val uiState: StateFlow<HealthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.days.collect { days ->
                _uiState.update { state ->
                    state.copy(days = days, todayEpochDay = currentEpochDay(), loaded = true)
                }
            }
        }
    }

    /** Activity 进入前台时调用；[hasPermission] 由宿主按系统版本与权限状态计算。 */
    fun onAppForegrounded(hasPermission: Boolean) {
        foreground = true
        permissionGranted = hasPermission
        refreshToday()
        syncSensor()
    }

    /** Activity 进入后台时停止监听，避免无谓耗电；同日再次回到前台会按基线补齐。 */
    fun onAppBackgrounded() {
        foreground = false
        stopSensor()
    }

    /** 权限请求结果回调。 */
    fun onPermissionResult(granted: Boolean) {
        permissionGranted = granted
        if (granted) {
            permissionDenied = false
        } else {
            permissionDenied = true
        }
        syncSensor()
    }

    /** 刷新“今天”的本地日期；跨零点后由界面定时调用，也用于从后台返回时校准。 */
    fun refreshToday() {
        val today = currentEpochDay()
        _uiState.update { state ->
            if (state.todayEpochDay == today) state else state.copy(todayEpochDay = today)
        }
    }

    /** 传感器启动失败后由界面手动重试。 */
    fun retrySensor() {
        refreshToday()
        syncSensor()
    }

    fun setTargetSteps(steps: Int): Boolean {
        if (!HealthRules.isValidTarget(steps)) {
            emitMessage(HealthMessage.GOAL_INVALID)
            return false
        }
        updateSettings(_uiState.value.settings.copy(targetSteps = steps))
        emitMessage(HealthMessage.GOAL_UPDATED)
        return true
    }

    fun setBodyMetrics(heightCm: Int, weightKg: Int): Boolean {
        if (!HealthRules.isValidHeight(heightCm) || !HealthRules.isValidWeight(weightKg)) {
            emitMessage(HealthMessage.BODY_INVALID)
            return false
        }
        updateSettings(_uiState.value.settings.copy(heightCm = heightCm, weightKg = weightKg))
        emitMessage(HealthMessage.BODY_UPDATED)
        return true
    }

    fun setThemeMode(mode: ThemeMode) {
        val current = _uiState.value.settings
        if (current.themeMode != mode) {
            updateSettings(current.copy(themeMode = mode))
        }
    }

    /** 切换公制 / 英制展示与输入；内部仍按公制保存，切换后不弹提示。 */
    fun setUnitSystem(units: UnitSystem) {
        val current = _uiState.value.settings
        if (current.unitSystem != units) {
            updateSettings(current.copy(unitSystem = units))
        }
    }

    /** 生成当前设置、计步基线与全部每日步数的备份文本；纯内存拼接，不触碰文件系统。 */
    fun exportBackup(): String =
        HealthBackupCodec.encode(_uiState.value.settings, _uiState.value.days, tracker.anchor)

    /** 导入备份：解析成功则整体覆盖设置、每日步数与基线并提示；任何一行不合法或写入失败都保持原数据不变。 */
    fun importBackup(raw: String?): Boolean {
        val backup = HealthBackupCodec.decode(raw)
        if (backup == null) {
            emitMessage(HealthMessage.BACKUP_INVALID)
            return false
        }
        viewModelScope.launch {
            val result = runCatching { repository.replaceAll(backup.days) }
            if (result.isSuccess) {
                // 只在每日步数写成功后替换设置与基线，避免写库失败时出现「步数未变、设置已变」的半套状态。
                updateSettings(backup.settings)
                // 旧版备份没有基线行时保留当前基线，避免打断正在进行的同日计步。
                backup.anchor?.let { anchor ->
                    if (runCatching { store.saveAnchor(anchor) }.isSuccess) {
                        tracker.restore(anchor)
                    }
                }
                notifiedGoals.clear()
                emitMessage(HealthMessage.BACKUP_IMPORTED)
            } else {
                emitMessage(HealthMessage.BACKUP_INVALID)
            }
        }
        return true
    }

    /** 宿主写文件后回调：成功 / 失败各弹一次提示。 */
    fun notifyBackupExported(success: Boolean) {
        emitMessage(if (success) HealthMessage.BACKUP_EXPORTED else HealthMessage.BACKUP_EXPORT_FAILED)
    }

    fun dismissMessage(id: Long) {
        _uiState.update { state ->
            if (state.messageId == id) state.copy(message = null) else state
        }
    }

    override fun onCleared() {
        stopSensor()
        super.onCleared()
    }

    private fun syncSensor() {
        if (!sensor.isAvailable) {
            stopSensor()
            updateStatus(SensorStatus.UNSUPPORTED)
            return
        }
        if (!permissionGranted) {
            stopSensor()
            updateStatus(if (permissionDenied) SensorStatus.PERMISSION_DENIED else SensorStatus.PERMISSION_REQUIRED)
            return
        }
        if (!foreground) return
        if (sensorStarted) {
            updateStatus(SensorStatus.TRACKING)
            return
        }
        val started = runCatching { sensor.start(::onRawValue) }.getOrDefault(false)
        sensorStarted = started
        updateStatus(if (started) SensorStatus.TRACKING else SensorStatus.START_FAILED)
        if (!started) emitMessage(HealthMessage.SENSOR_START_FAILED)
    }

    private fun stopSensor() {
        if (sensorStarted) {
            runCatching { sensor.stop() }
        }
        sensorStarted = false
    }

    private fun onRawValue(rawValue: Float) {
        val now = clock()
        val today = epochDayOf(now)
        val result = tracker.onRawValue(rawValue, today) ?: return
        if (_uiState.value.todayEpochDay != today) {
            _uiState.update { it.copy(todayEpochDay = today) }
        }
        if (result.deltaSteps > 0) {
            val target = _uiState.value.settings.targetSteps
            viewModelScope.launch {
                // 基线必须与步数写入保持一致：先写库成功，再同步持久化基线；
                // 用 NonCancellable 保证 Activity 退出 / ViewModel 清理时正在写的那一笔不会被半途取消
                // （否则会出现基线已前移但步数未入库的漏计，或基线未前移导致的重复补记）。
                val updated = withContext(NonCancellable) {
                    val written = runCatching { repository.addSteps(today, result.deltaSteps, now) }.getOrNull()
                        ?: return@withContext null
                    runCatching { store.saveAnchor(result.anchor) }
                    written
                } ?: return@launch
                // 只在「本次新增前低于目标、新增后达到或超过目标」时提醒；同一天同一目标只提醒一次，
                // 调高目标后再次达成会按新的目标值重新提醒。
                val before = updated.steps.toLong() - result.deltaSteps
                if (before < target && updated.steps >= target && notifiedGoals.add(today to target)) {
                    runCatching { goalNotifier.notifyGoalReached(today, updated.steps, target) }
                }
            }
        } else {
            // 仅基线变化（首次建立 / 跨天 / 同日重启归零）时没有步数需要写库，立即持久化。
            runCatching { store.saveAnchor(result.anchor) }
        }
        when (result.event) {
            SensorBaselineEvent.REBOOT_RESET -> emitMessage(HealthMessage.REBOOT_RESET)
            SensorBaselineEvent.DAY_CHANGED -> emitMessage(HealthMessage.DAY_CHANGED)
            SensorBaselineEvent.FIRST_BASELINE, null -> Unit
        }
    }

    private fun updateSettings(settings: com.zenkit.health.domain.HealthSettings) {
        runCatching { store.saveSettings(settings) }
        _uiState.update { it.copy(settings = settings) }
    }

    private fun updateStatus(status: SensorStatus) {
        _uiState.update { state ->
            if (state.sensorStatus == status) state else state.copy(sensorStatus = status)
        }
    }

    private fun emitMessage(message: HealthMessage) {
        _uiState.update { state ->
            state.copy(message = message, messageId = state.messageId + 1)
        }
    }

    private fun currentEpochDay(): Long = epochDayOf(clock())

    private fun epochDayOf(millis: Long): Long =
        Instant.ofEpochMilli(millis).atZone(zoneId()).toLocalDate().toEpochDay()

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer {
                HealthViewModel(
                    sensor = container.stepSensor,
                    repository = container.stepRepository,
                    store = container.healthStore,
                    goalNotifier = container.goalNotifier,
                )
            }
        }
    }
}

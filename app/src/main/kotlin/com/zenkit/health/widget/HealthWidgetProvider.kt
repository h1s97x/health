package com.zenkit.health.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import com.zenkit.health.HealthApplication
import com.zenkit.health.MainActivity
import com.zenkit.health.R
import com.zenkit.health.data.PreferencesHealthStore
import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.ui.formatSteps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * 桌面步数小组件：显示今日步数、完成百分比、目标进度条、目标与距离 / 热量摘要，点击打开应用今日页。
 * 每个小组件可通过配置页单独设置目标、背景与字号；刷新时逐个读取各自配置。
 * 刷新时机：系统按 `updatePeriodMillis`（30 分钟）周期触发；应用内步数 / 目标 / 身体数据 / 单位制变化
 * 或配置保存后主动请求刷新；数据直接读取本机 Room 数据库与偏好设置，不联网、不申请额外权限。
 */
class HealthWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        scope.launch {
            try {
                updateWidgets(appContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        runCatching {
            val store = WidgetConfigStore.create(context.applicationContext)
            appWidgetIds.forEach { store.remove(it) }
        }
    }

    companion object {
        const val EXTRA_OPEN_TODAY = "com.zenkit.health.extra.OPEN_TODAY"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** 请求刷新已放置的小组件；[widgetIds] 为空时刷新全部，没有小组件或系统调用失败时静默忽略。 */
        fun requestUpdate(context: Context, widgetIds: IntArray? = null) {
            runCatching {
                val appContext = context.applicationContext
                val ids = widgetIds?.takeIf { it.isNotEmpty() } ?: AppWidgetManager.getInstance(appContext)
                    .getAppWidgetIds(ComponentName(appContext, HealthWidgetProvider::class.java))
                if (ids.isEmpty()) return
                val intent = Intent(appContext, HealthWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                appContext.sendBroadcast(intent)
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val todayEpochDay = LocalDate.now().toEpochDay()
            val settings = PreferencesHealthStore.create(context).loadSettings()
            val steps = runCatching {
                (context as? HealthApplication)?.container?.stepRepository?.getDay(todayEpochDay)?.steps
            }.getOrNull() ?: 0
            val configStore = WidgetConfigStore.create(context)
            appWidgetIds.forEach { id ->
                runCatching {
                    val config = configStore.load(id)
                    appWidgetManager.updateAppWidget(id, buildViews(context, steps, settings, config))
                }
            }
        }

        private fun buildViews(
            context: Context,
            steps: Int,
            settings: HealthSettings,
            config: WidgetConfig,
        ): RemoteViews {
            val layoutRes = when (config.background) {
                WidgetBackground.SYSTEM -> R.layout.widget_health_steps
                WidgetBackground.LIGHT -> R.layout.widget_health_steps_light
                WidgetBackground.DARK -> R.layout.widget_health_steps_dark
            }
            val views = RemoteViews(context.packageName, layoutRes)
            val safeSteps = steps.coerceAtLeast(0)
            val target = WidgetFormatter.effectiveTarget(config, settings.targetSteps)
            val percent = WidgetFormatter.progressPercent(safeSteps, target)
            val summary = WidgetFormatter.summary(safeSteps, settings.heightCm, settings.weightKg, settings.unitSystem)
            val unit = context.getString(if (summary.imperial) R.string.home_metric_mi else R.string.home_metric_km)
            views.setTextViewText(R.id.widget_steps, formatSteps(safeSteps))
            views.setTextViewText(R.id.widget_percent, context.getString(R.string.widget_percent, percent))
            views.setTextViewText(
                R.id.widget_goal,
                if (safeSteps >= target) {
                    context.getString(R.string.widget_goal_reached)
                } else {
                    context.getString(R.string.widget_goal, formatSteps(target))
                },
            )
            views.setTextViewText(
                R.id.widget_metrics,
                context.getString(R.string.widget_metrics, summary.distanceText, unit, summary.caloriesKcal),
            )
            views.setProgressBar(
                R.id.widget_progress,
                100,
                WidgetFormatter.progressBarValue(safeSteps, target),
                false,
            )
            applyFontSizes(views, config.fontSize)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_OPEN_TODAY, true)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                1,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            return views
        }

        private fun applyFontSizes(views: RemoteViews, fontSize: WidgetFontSize) {
            views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, fontSize.headerSp)
            views.setTextViewTextSize(R.id.widget_percent, TypedValue.COMPLEX_UNIT_SP, fontSize.headerSp)
            views.setTextViewTextSize(R.id.widget_steps, TypedValue.COMPLEX_UNIT_SP, fontSize.stepsSp)
            views.setTextViewTextSize(R.id.widget_goal, TypedValue.COMPLEX_UNIT_SP, fontSize.detailSp)
            views.setTextViewTextSize(R.id.widget_metrics, TypedValue.COMPLEX_UNIT_SP, fontSize.detailSp)
        }
    }
}

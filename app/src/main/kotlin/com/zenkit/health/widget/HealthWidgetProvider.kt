package com.zenkit.health.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.zenkit.health.HealthApplication
import com.zenkit.health.MainActivity
import com.zenkit.health.R
import com.zenkit.health.data.PreferencesHealthStore
import com.zenkit.health.ui.formatSteps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * 桌面步数小组件：显示今日步数、完成百分比与目标进度条，点击打开应用今日页。
 * 刷新时机：系统按 `updatePeriodMillis`（30 分钟）周期触发；应用内步数 / 目标变化时主动请求刷新；
 * 数据直接读取本机 Room 数据库与偏好设置，不联网、不申请额外权限。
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

    companion object {
        const val EXTRA_OPEN_TODAY = "com.zenkit.health.extra.OPEN_TODAY"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** 请求刷新所有已放置的小组件；没有小组件或系统调用失败时静默忽略。 */
        fun requestUpdate(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val ids = manager.getAppWidgetIds(
                    ComponentName(appContext, HealthWidgetProvider::class.java),
                )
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
            val target = PreferencesHealthStore.create(context).loadSettings().targetSteps
            val steps = runCatching {
                (context as? HealthApplication)?.container?.stepRepository?.getDay(todayEpochDay)?.steps
            }.getOrNull() ?: 0
            val views = buildViews(context, steps, target)
            appWidgetIds.forEach { id ->
                runCatching { appWidgetManager.updateAppWidget(id, views) }
            }
        }

        private fun buildViews(context: Context, steps: Int, targetSteps: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_health_steps)
            val percent = WidgetFormatter.progressPercent(steps, targetSteps)
            val goalReached = steps >= targetSteps
            views.setTextViewText(R.id.widget_steps, formatSteps(steps.coerceAtLeast(0)))
            views.setTextViewText(R.id.widget_percent, context.getString(R.string.widget_percent, percent))
            views.setTextViewText(
                R.id.widget_goal,
                if (goalReached) {
                    context.getString(R.string.widget_goal_reached)
                } else {
                    context.getString(R.string.widget_goal, formatSteps(targetSteps))
                },
            )
            views.setProgressBar(
                R.id.widget_progress,
                100,
                WidgetFormatter.progressBarValue(steps, targetSteps),
                false,
            )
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
    }
}

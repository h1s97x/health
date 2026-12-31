package com.zenkit.health.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import com.zenkit.health.data.PreferencesHealthStore
import com.zenkit.health.domain.ThemeMode
import com.zenkit.health.ui.rememberReduceMotion
import com.zenkit.health.ui.screen.WidgetConfigScreen
import com.zenkit.health.ui.theme.HealthTheme

/**
 * 桌面小组件配置页：添加小组件时由系统桌面启动，也支持长按已添加的小组件重新配置。
 * 保存后写入该小组件自己的配置并立即请求刷新，再以 RESULT_OK 返回桌面；取消或返回保持原配置。
 */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        val widgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        enableEdgeToEdge()
        val appContext = applicationContext
        val store = WidgetConfigStore.create(appContext)
        val initialConfig = store.load(widgetId)
        val settings = PreferencesHealthStore.create(appContext).loadSettings()
        setContent {
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val reduceMotion = rememberReduceMotion()
            HealthTheme(darkTheme = darkTheme, reduceMotion = reduceMotion) {
                WidgetConfigScreen(
                    initialConfig = initialConfig,
                    appTargetSteps = settings.targetSteps,
                    darkTheme = darkTheme,
                    onCancel = { finish() },
                    onSave = { config ->
                        runCatching {
                            store.save(widgetId, config)
                            HealthWidgetProvider.requestUpdate(appContext, intArrayOf(widgetId))
                        }
                        setResult(
                            Activity.RESULT_OK,
                            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
                        )
                        finish()
                    },
                )
            }
        }
    }
}

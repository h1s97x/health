package com.zenkit.health.widget

import android.content.Context
import com.zenkit.health.data.KeyValueStore
import com.zenkit.health.data.SharedPreferencesKeyValueStore

/** 按小组件 ID 保存各自的配置；移除小组件时清理对应记录。 */
class WidgetConfigStore(
    private val keyValues: KeyValueStore,
) {
    fun load(widgetId: Int): WidgetConfig =
        WidgetConfigCodec.decode(keyValues.getString(keyFor(widgetId)))

    fun save(widgetId: Int, config: WidgetConfig) {
        keyValues.putString(keyFor(widgetId), WidgetConfigCodec.encode(config))
    }

    fun remove(widgetId: Int) {
        keyValues.remove(keyFor(widgetId))
    }

    companion object {
        const val PREFS_NAME = "health_widget_prefs"

        fun keyFor(widgetId: Int): String = "widget_$widgetId"

        fun create(context: Context): WidgetConfigStore {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return WidgetConfigStore(SharedPreferencesKeyValueStore(prefs))
        }
    }
}

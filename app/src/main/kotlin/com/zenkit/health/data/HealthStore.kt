package com.zenkit.health.data

import android.content.Context
import android.content.SharedPreferences
import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.domain.SensorAnchor

/** 最小键值存储抽象，便于在 JVM 单测中替换 SharedPreferences。 */
interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
}

class SharedPreferencesKeyValueStore(
    private val prefs: SharedPreferences,
) : KeyValueStore {
    override fun getString(key: String): String? = prefs.getString(key, null)

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
}

/** 本地偏好：设置与传感器基线，只保存在本机。 */
interface HealthStore {
    fun loadSettings(): HealthSettings
    fun saveSettings(settings: HealthSettings)
    fun loadAnchor(): SensorAnchor?
    fun saveAnchor(anchor: SensorAnchor)
}

class PreferencesHealthStore(
    private val keyValues: KeyValueStore,
) : HealthStore {
    override fun loadSettings(): HealthSettings =
        HealthStateCodec.decodeSettings(keyValues.getString(KEY_SETTINGS))

    override fun saveSettings(settings: HealthSettings) {
        keyValues.putString(KEY_SETTINGS, HealthStateCodec.encodeSettings(settings))
    }

    override fun loadAnchor(): SensorAnchor? =
        HealthStateCodec.decodeAnchor(keyValues.getString(KEY_ANCHOR))

    override fun saveAnchor(anchor: SensorAnchor) {
        keyValues.putString(KEY_ANCHOR, HealthStateCodec.encodeAnchor(anchor))
    }

    companion object {
        const val PREFS_NAME = "health_prefs"
        const val KEY_SETTINGS = "health_settings"
        const val KEY_ANCHOR = "sensor_anchor"

        fun create(context: Context): PreferencesHealthStore {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return PreferencesHealthStore(SharedPreferencesKeyValueStore(prefs))
        }
    }
}

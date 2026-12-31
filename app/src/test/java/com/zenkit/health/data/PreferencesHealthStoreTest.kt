package com.zenkit.health.data

import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.domain.SensorAnchor
import com.zenkit.health.domain.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PreferencesHealthStoreTest {
    @Test
    fun `empty storage returns defaults and null anchor`() {
        val store = PreferencesHealthStore(InMemoryKeyValueStore())
        assertEquals(HealthSettings(), store.loadSettings())
        assertNull(store.loadAnchor())
    }

    @Test
    fun `settings and anchor persist through key value store`() {
        val keyValues = InMemoryKeyValueStore()
        val store = PreferencesHealthStore(keyValues)
        val settings = HealthSettings(10_000, 182, 74, ThemeMode.LIGHT)
        val anchor = SensorAnchor(4567L, 20_001L)

        store.saveSettings(settings)
        store.saveAnchor(anchor)

        val reopened = PreferencesHealthStore(keyValues)
        assertEquals(settings, reopened.loadSettings())
        assertEquals(anchor, reopened.loadAnchor())
    }

    @Test
    fun `newer values overwrite old ones and corrupt raw values degrade safely`() {
        val keyValues = InMemoryKeyValueStore()
        val store = PreferencesHealthStore(keyValues)
        store.saveSettings(HealthSettings(6000, 160, 50, ThemeMode.DARK))
        store.saveSettings(HealthSettings(8000, 170, 65, ThemeMode.SYSTEM))
        assertEquals(HealthSettings(), store.loadSettings())

        store.saveAnchor(SensorAnchor(10, 1))
        store.saveAnchor(SensorAnchor(20, 2))
        assertEquals(SensorAnchor(20, 2), store.loadAnchor())

        keyValues.putString(PreferencesHealthStore.KEY_SETTINGS, "not-a-valid-record")
        keyValues.putString(PreferencesHealthStore.KEY_ANCHOR, "not-a-valid-record")
        assertEquals(HealthSettings(), store.loadSettings())
        assertNull(store.loadAnchor())
    }
}

class InMemoryKeyValueStore : KeyValueStore {
    private val values = mutableMapOf<String, String>()
    override fun getString(key: String): String? = values[key]
    override fun putString(key: String, value: String) {
        values[key] = value
    }

    override fun remove(key: String) {
        values.remove(key)
    }

    @Test
    fun `imperial settings persist with the v2 record format`() {
        val keyValues = InMemoryKeyValueStore()
        val store = PreferencesHealthStore(keyValues)
        val imperial = HealthSettings(10_000, 182, 74, ThemeMode.LIGHT, com.zenkit.health.domain.UnitSystem.IMPERIAL)

        store.saveSettings(imperial)

        assertEquals(imperial, PreferencesHealthStore(keyValues).loadSettings())
        assertEquals("2|10000|182|74|LIGHT|IMPERIAL", keyValues.getString(PreferencesHealthStore.KEY_SETTINGS))
    }
}

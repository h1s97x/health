package com.zenkit.health.data

import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.domain.SensorAnchor
import com.zenkit.health.domain.ThemeMode
import com.zenkit.health.domain.UnitSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HealthStateCodecTest {
    @Test
    fun `settings round trip keeps every field`() {
        val values = listOf(
            HealthSettings(),
            HealthSettings(targetSteps = 6000, heightCm = 176, weightKg = 58, themeMode = ThemeMode.DARK),
            HealthSettings(targetSteps = 12_345, heightCm = 199, weightKg = 95, themeMode = ThemeMode.LIGHT),
            HealthSettings(
                targetSteps = 6000,
                heightCm = 175,
                weightKg = 70,
                themeMode = ThemeMode.DARK,
                unitSystem = UnitSystem.IMPERIAL,
            ),
        )
        values.forEach { settings ->
            assertEquals(settings, HealthStateCodec.decodeSettings(HealthStateCodec.encodeSettings(settings)))
        }
        assertEquals(
            "2|6000|175|70|DARK|METRIC",
            HealthStateCodec.encodeSettings(HealthSettings(6000, 175, 70, ThemeMode.DARK)),
        )
        assertEquals(
            "2|6000|175|70|DARK|IMPERIAL",
            HealthStateCodec.encodeSettings(
                HealthSettings(6000, 175, 70, ThemeMode.DARK, UnitSystem.IMPERIAL),
            ),
        )
    }

    @Test
    fun `legacy v1 settings decode with metric units`() {
        val legacy = HealthStateCodec.decodeSettings("1|6000|175|70|DARK")
        assertEquals(
            HealthSettings(targetSteps = 6000, heightCm = 175, weightKg = 70, themeMode = ThemeMode.DARK),
            legacy,
        )
        assertEquals(UnitSystem.METRIC, legacy.unitSystem)
        assertEquals(legacy, HealthStateCodec.decodeSettingsOrNull("1|6000|175|70|DARK"))
    }

    @Test
    fun `malformed or out of range settings fall back to defaults`() {
        val invalid = listOf(
            null,
            "",
            "  ",
            "1|8000|170|65",
            "2|8000|170|65|SYSTEM",
            "1|abc|170|65|SYSTEM",
            "1|8000|170.5|65|SYSTEM",
            "1|8000|170|65|AUTO",
            "1|999|170|65|SYSTEM",
            "1|8000|99|65|SYSTEM",
            "1|8000|170|301|SYSTEM",
            "2|8000|170|65|SYSTEM|GB",
            "2|8000|170|65|SYSTEM|METRIC|extra",
            "3|8000|170|65|SYSTEM|METRIC",
            "garbage",
        )
        invalid.forEach { raw ->
            assertEquals(HealthSettings(), HealthStateCodec.decodeSettings(raw), "raw=$raw")
            assertNull(HealthStateCodec.decodeSettingsOrNull(raw), "raw=$raw")
        }
    }

    @Test
    fun `anchor round trip and malformed values`() {
        val anchor = SensorAnchor(lastRawSteps = 123_456L, epochDay = 20_000L)
        assertEquals(anchor, HealthStateCodec.decodeAnchor(HealthStateCodec.encodeAnchor(anchor)))
        assertEquals("1|20000|1234", HealthStateCodec.encodeAnchor(SensorAnchor(1234, 20_000)))

        val invalid = listOf(
            null,
            "",
            "1|20000",
            "2|20000|1234",
            "1|abc|1234",
            "1|20000|-1",
            "1|-1|1234",
            "1|20000|abc",
            "broken",
        )
        invalid.forEach { raw ->
            assertNull(HealthStateCodec.decodeAnchor(raw), "raw=$raw")
        }
    }
    @Test
    fun `settings range boundaries and anchor long limits decode exactly`() {
        assertEquals(
            HealthSettings(1_000, 100, 30, ThemeMode.LIGHT, UnitSystem.IMPERIAL),
            HealthStateCodec.decodeSettingsOrNull("2|1000|100|30|LIGHT|IMPERIAL"),
        )
        assertEquals(
            HealthSettings(100_000, 250, 300, ThemeMode.DARK, UnitSystem.METRIC),
            HealthStateCodec.decodeSettingsOrNull("2|100000|250|300|DARK|METRIC"),
        )
        assertEquals(
            HealthSettings(1_000, 250, 300, ThemeMode.LIGHT),
            HealthStateCodec.decodeSettingsOrNull("1|1000|250|300|LIGHT"),
        )
        assertNull(HealthStateCodec.decodeSettingsOrNull("2|1001|99|30|LIGHT|METRIC"))
        assertNull(HealthStateCodec.decodeSettingsOrNull("2|1000|100|30|LIGHT|IMPERIAL|"))
        assertNull(HealthStateCodec.decodeSettingsOrNull("2|-1|100|30|LIGHT|METRIC"))

        assertEquals(SensorAnchor(Long.MAX_VALUE, 20_000), HealthStateCodec.decodeAnchor("1|20000|9223372036854775807"))
        assertEquals(SensorAnchor(0, 0), HealthStateCodec.decodeAnchor("1|0|0"))
        assertNull(HealthStateCodec.decodeAnchor("1|20000|9223372036854775808"))
        assertNull(HealthStateCodec.decodeAnchor("1|20000|1.5"))
    }

}

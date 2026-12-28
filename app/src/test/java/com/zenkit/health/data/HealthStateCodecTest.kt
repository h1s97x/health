package com.zenkit.health.data

import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.domain.SensorAnchor
import com.zenkit.health.domain.ThemeMode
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
        )
        values.forEach { settings ->
            assertEquals(settings, HealthStateCodec.decodeSettings(HealthStateCodec.encodeSettings(settings)))
        }
        assertEquals(
            "1|6000|175|70|DARK",
            HealthStateCodec.encodeSettings(HealthSettings(6000, 175, 70, ThemeMode.DARK)),
        )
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
            "garbage",
        )
        invalid.forEach { raw ->
            assertEquals(HealthSettings(), HealthStateCodec.decodeSettings(raw), "raw=$raw")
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
            "1|20000|abc",
            "broken",
        )
        invalid.forEach { raw ->
            assertNull(HealthStateCodec.decodeAnchor(raw), "raw=$raw")
        }
    }
}

package com.zenkit.health.data

import com.zenkit.health.domain.DailySteps
import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.domain.ThemeMode
import com.zenkit.health.domain.UnitSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HealthBackupCodecTest {
    @Test
    fun `backup round trip keeps settings and days sorted by date`() {
        val settings = HealthSettings(
            targetSteps = 8_000,
            heightCm = 176,
            weightKg = 58,
            themeMode = ThemeMode.DARK,
            unitSystem = UnitSystem.IMPERIAL,
        )
        val days = listOf(
            DailySteps(epochDay = 20_002L, steps = 6_500, updatedAt = 300L),
            DailySteps(epochDay = 20_000L, steps = 1_200, updatedAt = 100L),
            DailySteps(epochDay = 20_001L, steps = 0, updatedAt = 200L),
        )
        val text = HealthBackupCodec.encode(settings, days)
        assertEquals(
            listOf(
                "ZENKIT-HEALTH-BACKUP",
                "VERSION=1",
                "SETTINGS=2|8000|176|58|DARK|IMPERIAL",
                "DAY=20000,1200,100",
                "DAY=20001,0,200",
                "DAY=20002,6500,300",
            ),
            text.trim().lines(),
        )

        val decoded = HealthBackupCodec.decode(text)
        assertNotNull(decoded)
        assertEquals(settings, decoded.settings)
        assertEquals(days.sortedBy { it.epochDay }, decoded.days)
    }

    @Test
    fun `backup with no days and tolerant whitespace still decodes`() {
        val settings = HealthSettings(targetSteps = 6_000)
        val encoded = HealthBackupCodec.encode(settings, emptyList())
        val crlf = encoded.replace("\n", "\r\n") + "\r\n\r\n"
        val decoded = HealthBackupCodec.decode("  " + crlf + " ")
        assertNotNull(decoded)
        assertEquals(settings, decoded.settings)
        assertEquals(emptyList(), decoded.days)
    }

    @Test
    fun `legacy v1 settings inside a backup decode as metric`() {
        val raw = "ZENKIT-HEALTH-BACKUP\nVERSION=1\nSETTINGS=1|6000|175|70|DARK\nDAY=10,100,1"
        val decoded = HealthBackupCodec.decode(raw)
        assertNotNull(decoded)
        assertEquals(HealthSettings(targetSteps = 6_000, heightCm = 175, weightKg = 70, themeMode = ThemeMode.DARK, unitSystem = UnitSystem.METRIC), decoded.settings)
        assertEquals(listOf(DailySteps(epochDay = 10L, steps = 100, updatedAt = 1L)), decoded.days)
    }

    @Test
    fun `duplicate day lines keep the last value`() {
        val raw = """
            ZENKIT-HEALTH-BACKUP
            VERSION=1
            SETTINGS=2|6000|175|70|SYSTEM|METRIC
            DAY=10,100,1
            DAY=10,250,2
        """.trimIndent()
        val decoded = HealthBackupCodec.decode(raw)
        assertNotNull(decoded)
        assertEquals(listOf(DailySteps(epochDay = 10L, steps = 250, updatedAt = 2L)), decoded.days)
    }

    @Test
    fun `malformed backups are rejected as a whole`() {
        val header = "ZENKIT-HEALTH-BACKUP\nVERSION=1\nSETTINGS=2|6000|175|70|SYSTEM|METRIC"
        val invalid = listOf(
            null,
            "",
            "   ",
            "ZENKIT-HEALTH-BACKUP",
            "ZENKIT-HEALTH-BACKUP\nVERSION=1",
            "NOT-A-BACKUP\nVERSION=1\nSETTINGS=2|6000|175|70|SYSTEM|METRIC",
            "ZENKIT-HEALTH-BACKUP\nVERSION=2\nSETTINGS=2|6000|175|70|SYSTEM|METRIC",
            "ZENKIT-HEALTH-BACKUP\nVERSION=1\nDAY=10,100,1\nSETTINGS=2|6000|175|70|SYSTEM|METRIC",
            "ZENKIT-HEALTH-BACKUP\nVERSION=1\nSETTINGS=2|6000|175|70|SYSTEM|BAD",
            "$header\nDAY=10,100",
            "$header\nDAY=10,100,1,2",
            "$header\nDAY=abc,100,1",
            "$header\nDAY=10,-5,1",
            "$header\nDAY=10,100,x",
            "$header\nDAY=10,100,-1",
            "$header\nOTHER=10,100,1",
            "$header\nDAY=10,100,1\nBROKEN",
            "$header\nSETTINGS=2|6000|175|70|SYSTEM|METRIC",
            "$header\nDAY=-1,100,1",
            "$header\nDAY=10, 100,1",
            "$header\nDAY=10,99999999999,1",
            "$header\nDAY=10,100,1\nDAY=10,2,3,4",
            "$header\nDAY=365243219163,100,1",
            "$header\nDAY=9223372036854775807,100,1",
        )
        invalid.forEach { raw ->
            assertNull(HealthBackupCodec.decode(raw), "raw=$raw")
        }
    }

    @Test
    fun `backup tolerates bom surrounding whitespace and zero step days`() {
        val raw = "\uFEFF  ZENKIT-HEALTH-BACKUP \r\n VERSION=1\r\n SETTINGS=2|6000|175|70|SYSTEM|METRIC \r\n  DAY=10,0,5  \r\n\r\n"
        val decoded = HealthBackupCodec.decode(raw)
        assertNotNull(decoded)
        assertEquals(HealthSettings(targetSteps = 6_000, heightCm = 175, weightKg = 70), decoded.settings)
        assertEquals(listOf(DailySteps(epochDay = 10L, steps = 0, updatedAt = 5L)), decoded.days)
    }
}

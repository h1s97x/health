package com.zenkit.health.data

import com.zenkit.health.domain.DailySteps
import com.zenkit.health.domain.HealthSettings
import com.zenkit.health.domain.SensorAnchor
import com.zenkit.health.domain.ThemeMode
import com.zenkit.health.domain.UnitSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HealthBackupCodecTest {
    @Test
    fun `backup round trip keeps settings anchor and days sorted by date`() {
        val settings = HealthSettings(
            targetSteps = 8_000,
            heightCm = 176,
            weightKg = 58,
            themeMode = ThemeMode.DARK,
            unitSystem = UnitSystem.IMPERIAL,
        )
        val anchor = SensorAnchor(lastRawSteps = 12_345L, epochDay = 19_999L)
        val days = listOf(
            DailySteps(epochDay = 20_002L, steps = 6_500, updatedAt = 300L),
            DailySteps(epochDay = 20_000L, steps = 1_200, updatedAt = 100L),
            DailySteps(epochDay = 20_001L, steps = 0, updatedAt = 200L),
        )
        val text = HealthBackupCodec.encode(settings, days, anchor)
        assertEquals(
            listOf(
                "ZENKIT-HEALTH-BACKUP",
                "VERSION=2",
                "SETTINGS=2|8000|176|58|DARK|IMPERIAL",
                "ANCHOR=1|19999|12345",
                "DAY=20000,1200,100",
                "DAY=20001,0,200",
                "DAY=20002,6500,300",
            ),
            text.trim().lines(),
        )

        val decoded = HealthBackupCodec.decode(text)
        assertNotNull(decoded)
        assertEquals(settings, decoded.settings)
        assertEquals(anchor, decoded.anchor)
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
        assertNull(decoded.anchor)
    }

    @Test
    fun `legacy v1 settings inside a backup decode as metric`() {
        val raw = "ZENKIT-HEALTH-BACKUP\nVERSION=1\nSETTINGS=1|6000|175|70|DARK\nDAY=10,100,1"
        val decoded = HealthBackupCodec.decode(raw)
        assertNotNull(decoded)
        assertEquals(HealthSettings(targetSteps = 6_000, heightCm = 175, weightKg = 70, themeMode = ThemeMode.DARK, unitSystem = UnitSystem.METRIC), decoded.settings)
        assertEquals(listOf(DailySteps(epochDay = 10L, steps = 100, updatedAt = 1L)), decoded.days)
        assertNull(decoded.anchor)
    }

    @Test
    fun `v2 backup without anchor line decodes with null anchor`() {
        val raw = "ZENKIT-HEALTH-BACKUP\nVERSION=2\nSETTINGS=2|6000|175|70|SYSTEM|METRIC\nDAY=10,100,1"
        val decoded = HealthBackupCodec.decode(raw)
        assertNotNull(decoded)
        assertNull(decoded.anchor)
        assertEquals(listOf(DailySteps(epochDay = 10L, steps = 100, updatedAt = 1L)), decoded.days)
    }

    @Test
    fun `v2 backup with anchor line decodes anchor before days`() {
        val raw = "ZENKIT-HEALTH-BACKUP\nVERSION=2\nSETTINGS=2|6000|175|70|SYSTEM|METRIC\nANCHOR=1|12|3456\nDAY=12,500,10"
        val decoded = HealthBackupCodec.decode(raw)
        assertNotNull(decoded)
        assertEquals(SensorAnchor(lastRawSteps = 3456L, epochDay = 12L), decoded.anchor)
        assertEquals(listOf(DailySteps(epochDay = 12L, steps = 500, updatedAt = 10L)), decoded.days)
    }

    @Test
    fun `duplicate day lines keep the last value`() {
        val raw = """
            ZENKIT-HEALTH-BACKUP
            VERSION=2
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
        val headerV2 = "ZENKIT-HEALTH-BACKUP\nVERSION=2\nSETTINGS=2|6000|175|70|SYSTEM|METRIC"
        val invalid = listOf(
            null,
            "",
            "   ",
            "ZENKIT-HEALTH-BACKUP",
            "ZENKIT-HEALTH-BACKUP\nVERSION=1",
            "NOT-A-BACKUP\nVERSION=1\nSETTINGS=2|6000|175|70|SYSTEM|METRIC",
            "ZENKIT-HEALTH-BACKUP\nVERSION=3\nSETTINGS=2|6000|175|70|SYSTEM|METRIC",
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
            // v1 备份不允许基线行
            "$header\nANCHOR=1|10|100",
            // v2 基线行必须紧跟设置行且只能出现一次，字段与范围都要合法
            "$headerV2\nANCHOR=",
            "$headerV2\nANCHOR=2|10|100",
            "$headerV2\nANCHOR=1|abc|100",
            "$headerV2\nANCHOR=1|10|abc",
            "$headerV2\nANCHOR=1|10|-1",
            "$headerV2\nANCHOR=1|-1|100",
            "$headerV2\nANCHOR=1|10|100|extra",
            "$headerV2\nANCHOR=1|10",
            "$headerV2\nANCHOR=1|10,100",
            "$headerV2\nANCHOR=1|10|100\nANCHOR=1|10|100",
            "$headerV2\nDAY=10,100,1\nANCHOR=1|10|100",
            "$headerV2\nANCHOR=1|365243219163|100",
            "$headerV2\nANCHOR=1|9223372036854775807|100",
        )
        invalid.forEach { raw ->
            assertNull(HealthBackupCodec.decode(raw), "raw=$raw")
        }
    }

    @Test
    fun `backup tolerates bom surrounding whitespace and zero step days`() {
        val raw = "\uFEFF  ZENKIT-HEALTH-BACKUP \r\n VERSION=2\r\n SETTINGS=2|6000|175|70|SYSTEM|METRIC \r\n ANCHOR=1|10|77 \r\n  DAY=10,0,5  \r\n\r\n"
        val decoded = HealthBackupCodec.decode(raw)
        assertNotNull(decoded)
        assertEquals(HealthSettings(targetSteps = 6_000, heightCm = 175, weightKg = 70), decoded.settings)
        assertEquals(SensorAnchor(lastRawSteps = 77L, epochDay = 10L), decoded.anchor)
        assertEquals(listOf(DailySteps(epochDay = 10L, steps = 0, updatedAt = 5L)), decoded.days)
    }
}

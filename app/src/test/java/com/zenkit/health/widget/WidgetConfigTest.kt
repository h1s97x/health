package com.zenkit.health.widget

import com.zenkit.health.data.InMemoryKeyValueStore
import com.zenkit.health.domain.UnitSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WidgetConfigTest {
    @Test
    fun `default config follows app target with system background and standard font`() {
        assertEquals(WidgetConfig(), WidgetConfigCodec.decode(null))
        assertEquals(WidgetConfig(), WidgetConfigCodec.decode(""))
        assertEquals(WidgetConfig(), WidgetConfigCodec.decode("not-a-valid-record"))
        assertEquals("1|APP|SYSTEM|STANDARD", WidgetConfigCodec.encode(WidgetConfig()))
    }

    @Test
    fun `codec round trips custom target and appearance`() {
        val config = WidgetConfig(
            targetSteps = 12_000,
            background = WidgetBackground.DARK,
            fontSize = WidgetFontSize.LARGE,
        )
        val encoded = WidgetConfigCodec.encode(config)
        assertEquals("1|12000|DARK|LARGE", encoded)
        assertEquals(config, WidgetConfigCodec.decodeOrNull(encoded))
        assertEquals(config, WidgetConfigCodec.decode(encoded))
    }

    @Test
    fun `codec accepts valid target boundaries`() {
        val lower = WidgetConfig(targetSteps = 1_000)
        val upper = WidgetConfig(targetSteps = 100_000)
        assertEquals(lower, WidgetConfigCodec.decode(WidgetConfigCodec.encode(lower)))
        assertEquals(upper, WidgetConfigCodec.decode(WidgetConfigCodec.encode(upper)))
    }

    @Test
    fun `codec rejects corrupted out of range or wrong version records`() {
        assertNull(WidgetConfigCodec.decodeOrNull("1|999|SYSTEM|STANDARD"))
        assertNull(WidgetConfigCodec.decodeOrNull("1|100001|SYSTEM|STANDARD"))
        assertNull(WidgetConfigCodec.decodeOrNull("1|abc|SYSTEM|STANDARD"))
        assertNull(WidgetConfigCodec.decodeOrNull("1|APP|SYSTEM"))
        assertNull(WidgetConfigCodec.decodeOrNull("1|APP|SYSTEM|STANDARD|EXTRA"))
        assertNull(WidgetConfigCodec.decodeOrNull("2|APP|SYSTEM|STANDARD"))
        assertNull(WidgetConfigCodec.decodeOrNull("1|APP|NEON|STANDARD"))
        assertNull(WidgetConfigCodec.decodeOrNull("1|APP|SYSTEM|HUGE"))
        assertEquals(WidgetConfig(), WidgetConfigCodec.decode("1|999|SYSTEM|STANDARD"))
    }

    @Test
    fun `store persists and removes config per widget id`() {
        val keyValues = InMemoryKeyValueStore()
        val store = WidgetConfigStore(keyValues)
        val first = WidgetConfig(
            targetSteps = 6_000,
            background = WidgetBackground.LIGHT,
            fontSize = WidgetFontSize.SMALL,
        )
        val second = WidgetConfig(
            targetSteps = null,
            background = WidgetBackground.DARK,
            fontSize = WidgetFontSize.LARGE,
        )

        store.save(1, first)
        store.save(2, second)

        val reopened = WidgetConfigStore(keyValues)
        assertEquals(first, reopened.load(1))
        assertEquals(second, reopened.load(2))
        assertEquals(WidgetConfig(), reopened.load(3))

        reopened.remove(1)
        assertEquals(WidgetConfig(), reopened.load(1))
        assertEquals(second, reopened.load(2))
        assertNull(keyValues.getString(WidgetConfigStore.keyFor(1)))
    }

    @Test
    fun `store degrades corrupt record to default config`() {
        val keyValues = InMemoryKeyValueStore()
        val store = WidgetConfigStore(keyValues)
        keyValues.putString(WidgetConfigStore.keyFor(7), "1|12000|BROKEN|LARGE")
        assertEquals(WidgetConfig(), store.load(7))
    }

    @Test
    fun `effective target prefers custom target and otherwise follows app target`() {
        assertEquals(12_000, WidgetFormatter.effectiveTarget(WidgetConfig(targetSteps = 12_000), 8_000))
        assertEquals(8_000, WidgetFormatter.effectiveTarget(WidgetConfig(targetSteps = null), 8_000))
        assertEquals(1, WidgetFormatter.effectiveTarget(WidgetConfig(), 0))
        assertEquals(1, WidgetFormatter.effectiveTarget(WidgetConfig(), -500))
        assertEquals(100_000, WidgetFormatter.effectiveTarget(WidgetConfig(targetSteps = 100_000), 0))
    }

    @Test
    fun `font size presets grow from small to standard to large`() {
        assertTrue(WidgetFontSize.SMALL.stepsSp < WidgetFontSize.STANDARD.stepsSp)
        assertTrue(WidgetFontSize.STANDARD.stepsSp < WidgetFontSize.LARGE.stepsSp)
        assertTrue(WidgetFontSize.SMALL.headerSp < WidgetFontSize.STANDARD.headerSp)
        assertTrue(WidgetFontSize.STANDARD.headerSp < WidgetFontSize.LARGE.headerSp)
        assertTrue(WidgetFontSize.SMALL.detailSp < WidgetFontSize.STANDARD.detailSp)
        assertTrue(WidgetFontSize.STANDARD.detailSp < WidgetFontSize.LARGE.detailSp)
        assertEquals(26f, WidgetFontSize.STANDARD.stepsSp)
    }

    @Test
    fun `summary uses metric distance and calorie estimate`() {
        val summary = WidgetFormatter.summary(8_000, 170, 65, UnitSystem.METRIC)
        assertEquals("5.64", summary.distanceText)
        assertEquals(260, summary.caloriesKcal)
        assertTrue(!summary.imperial)
    }

    @Test
    fun `summary converts distance to miles for imperial settings`() {
        val summary = WidgetFormatter.summary(8_000, 170, 65, UnitSystem.IMPERIAL)
        assertEquals("3.51", summary.distanceText)
        assertEquals(260, summary.caloriesKcal)
        assertTrue(summary.imperial)
    }

    @Test
    fun `summary clamps negative steps to zero`() {
        val summary = WidgetFormatter.summary(-500, 170, 65, UnitSystem.METRIC)
        assertEquals("0.00", summary.distanceText)
        assertEquals(0, summary.caloriesKcal)
    }
}

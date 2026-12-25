package com.getmoddevice.glassvaultlauncher

import com.getmoddevice.glassvaultlauncher.data.icons.AppFilterParser
import com.getmoddevice.glassvaultlauncher.data.icons.GlassIconEngine
import com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle
import com.getmoddevice.glassvaultlauncher.ui.theme.LocaleTimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassIconAndAppFilterTest {

    @Test
    fun extractDominantHueIgnoresTransparentAndNeutralPixels() {
        val pixels = IntArray(24 * 24) { index ->
            when {
                index < 200 -> 0x00000000 // transparent
                index < 350 -> 0xFFFFFFFF.toInt() // pure white
                else -> 0xFF10B981.toInt() // emerald green (~160 deg)
            }
        }
        val hue = GlassIconEngine.extractDominantHueFromPixels(pixels, "com.example.emerald")
        assertTrue("Expected emerald hue around 155-165, got $hue", hue in 145f..175f)
    }

    @Test
    fun computePaletteGeneratesValidNonZeroColorsForEveryPackStyle() {
        IconPackStyle.entries.forEach { style ->
            val palette = GlassIconEngine.computePalette(205f, style)
            assertTrue(palette.baseTopArgb != 0)
            assertTrue(palette.baseBottomArgb != 0)
            assertTrue(palette.rimGlowArgb != 0)
        }
    }

    @Test
    fun appFilterParserExtractsComponentMappingsAndScale() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <iconback img1="glass_back_1" />
                <iconupon img1="glass_rim_1" />
                <scale factor="0.82" />
                <item component="ComponentInfo{com.android.chrome/com.google.android.apps.chrome.Main}" drawable="glass_browser" />
                <item component="ComponentInfo{com.android.settings/com.android.settings.Settings}" drawable="glass_settings" />
            </resources>
        """.trimIndent()

        val parsed = AppFilterParser.parse(xml)
        assertEquals(0.82f, parsed.scaleFactor, 0.001f)
        assertEquals(listOf("glass_back_1"), parsed.iconBacks)
        assertEquals(listOf("glass_rim_1"), parsed.iconUpons)
        assertEquals("glass_browser", parsed.mappings["com.android.chrome"])
        assertEquals("glass_settings", parsed.mappings["ComponentInfo{com.android.settings/com.android.settings.Settings}"])
    }

    @Test
    fun appFilterParserRejectsDoctypeAndExternalEntities() {
        val malicious = """<!DOCTYPE resources [<!ENTITY xxe SYSTEM "file:///etc/passwd">]><resources><item component="&xxe;" drawable="bad" /></resources>"""
        assertTrue(runCatching { AppFilterParser.parse(malicious) }.isFailure)
    }

    @Test
    fun appFilterParserRejectsOversizedXml() {
        val oversized = "<resources>" + " ".repeat(1_048_577) + "</resources>"
        assertTrue(runCatching { AppFilterParser.parse(oversized) }.isFailure)
    }

    @Test
    fun banglaDigitsFormatterConvertsNumerals() {
        assertEquals("১২:৩৪", LocaleTimeFormatter.toBanglaDigits("12:34"))
    }
}

package com.getmoddevice.glassvaultlauncher.data.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import com.getmoddevice.glassvaultlauncher.domain.model.GlassTintPreset
import com.getmoddevice.glassvaultlauncher.domain.model.IconPackStyle
import kotlin.math.abs

data class GlassIconPalette(
    val hue: Float,
    val baseTopArgb: Int,
    val baseBottomArgb: Int,
    val rimGlowArgb: Int,
    val innerBevelArgb: Int,
    val shadowArgb: Int,
    val glyphTintArgb: Int
)

/**
 * Procedural 3D glass icon pipeline:
 * - Extracts dominant chromatic hue from original app Drawable / AdaptiveIconDrawable
 * - Computes copyright-free 3D glass palettes (base gradient, specular rim, inner bevel, soft shadow)
 * - Supports 5 multi-color icon pack styles
 */
object GlassIconEngine {

    fun extractDominantHue(drawable: Drawable?, fallbackPackage: String): Float {
        if (drawable == null) return fallbackHue(fallbackPackage)
        val sampled = runCatching {
            val targetDrawable = if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable
            ) {
                drawable.foreground ?: drawable
            } else {
                drawable
            }
            val bitmap = if (targetDrawable is BitmapDrawable && targetDrawable.bitmap != null) {
                Bitmap.createScaledBitmap(targetDrawable.bitmap, 24, 24, true)
            } else {
                Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888).also { bmp ->
                    val canvas = Canvas(bmp)
                    targetDrawable.setBounds(0, 0, canvas.width, canvas.height)
                    targetDrawable.draw(canvas)
                }
            }
            val pixels = IntArray(24 * 24)
            bitmap.getPixels(pixels, 0, 24, 0, 0, 24, 24)
            if (bitmap != (targetDrawable as? BitmapDrawable)?.bitmap) {
                bitmap.recycle()
            }
            extractDominantHueFromPixels(pixels, fallbackPackage)
        }.getOrNull()
        return sampled ?: fallbackHue(fallbackPackage)
    }

    fun extractDominantHueFromPixels(pixels: IntArray, fallbackKey: String): Float {
        val buckets = FloatArray(36)
        val hsl = FloatArray(3)
        var maxScore = 0f
        var bestBucket = -1

        for (argb in pixels) {
            val alpha = (argb ushr 24) and 0xFF
            if (alpha < 80) continue
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            rgbToHsl(r, g, b, hsl)
            val sat = hsl[1]
            val lum = hsl[2]
            if (sat < 0.16f || lum < 0.10f || lum > 0.92f) continue
            val weight = (alpha / 255f) * (0.35f + sat * 1.4f) * (1f - abs(lum - 0.52f))
            val bucket = ((hsl[0] / 10f).toInt()).coerceIn(0, 35)
            buckets[bucket] += weight
            if (buckets[bucket] > maxScore) {
                maxScore = buckets[bucket]
                bestBucket = bucket
            }
        }

        return if (bestBucket >= 0) bestBucket * 10f + 5f else fallbackHue(fallbackKey)
    }

    fun fallbackHue(seedKey: String): Float {
        val hash = seedKey.fold(17) { acc, ch -> acc * 31 + ch.code }
        return abs(hash % 360).toFloat()
    }

    private const val MAX_CACHE_ENTRIES = 256
    private val paletteCache = object : LinkedHashMap<String, GlassIconPalette>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, GlassIconPalette>?): Boolean =
            size > MAX_CACHE_ENTRIES
    }

    fun clearPaletteCache() {
        synchronized(paletteCache) { paletteCache.clear() }
    }

    fun resolveHue(dominantHue: Float, tintPreset: GlassTintPreset): Float = tintPreset.fixedHue ?: dominantHue

    fun computePalette(
        hue: Float,
        style: IconPackStyle,
        isDarkSurface: Boolean = true,
        tintPreset: GlassTintPreset = GlassTintPreset.AUTO_MATCH
    ): GlassIconPalette {
        val effectiveHue = ((resolveHue(hue, tintPreset) % 360f) + 360f) % 360f
        val cacheKey = "${style.id}:${tintPreset.id}:$isDarkSurface:${effectiveHue.toInt()}"
        synchronized(paletteCache) { paletteCache[cacheKey] }?.let { return it }
        val palette = computePaletteUncached(effectiveHue, style, isDarkSurface)
        synchronized(paletteCache) { paletteCache[cacheKey] = palette }
        return palette
    }

    private fun computePaletteUncached(
        normalizedHue: Float,
        style: IconPackStyle,
        isDarkSurface: Boolean
    ): GlassIconPalette = when (style) {
        IconPackStyle.LIQUID_GLASS,
        IconPackStyle.CRYSTAL_CLEAR,
        IconPackStyle.SMOKED_GLASS,
        IconPackStyle.AURORA_GLASS,
        IconPackStyle.VELVET_MATTE -> computeModernGlassPalette(normalizedHue, style)
        else -> computeClassicGlassPalette(normalizedHue, style, isDarkSurface)
    }

    /**
     * Pure-JVM RGB->HSL helper so unit tests run cleanly without Android framework mocks.
     */
    fun rgbToHsl(r: Int, g: Int, b: Int, outHsl: FloatArray) {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val delta = max - min
        val l = (max + min) / 2f

        val h: Float
        val s: Float
        if (delta == 0f) {
            h = 0f
            s = 0f
        } else {
            s = delta / (1f - abs(2f * l - 1f))
            h = when (max) {
                rf -> 60f * (((gf - bf) / delta) % 6f)
                gf -> 60f * (((bf - rf) / delta) + 2f)
                else -> 60f * (((rf - gf) / delta) + 4f)
            }
        }
        outHsl[0] = (h + 360f) % 360f
        outHsl[1] = s.coerceIn(0f, 1f)
        outHsl[2] = l.coerceIn(0f, 1f)
    }

    fun hslToArgb(hue: Float, sat: Float, lum: Float, alpha: Int = 255): Int {
        val c = (1f - abs(2f * lum - 1f)) * sat
        val x = c * (1f - abs(((hue / 60f) % 2f) - 1f))
        val m = lum - c / 2f
        val (rf, gf, bf) = when {
            hue < 60f -> Triple(c, x, 0f)
            hue < 120f -> Triple(x, c, 0f)
            hue < 180f -> Triple(0f, c, x)
            hue < 240f -> Triple(0f, x, c)
            hue < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((rf + m) * 255f).toInt().coerceIn(0, 255)
        val g = ((gf + m) * 255f).toInt().coerceIn(0, 255)
        val b = ((bf + m) * 255f).toInt().coerceIn(0, 255)
        return argb(alpha, r, g, b)
    }
}

private const val WHITE_ARGB: Int = 0xFFFFFFFF.toInt()

private fun argb(alpha: Int, red: Int, green: Int, blue: Int): Int = (
    (alpha.coerceIn(0, 255) shl 24) or
        (red.coerceIn(0, 255) shl 16) or
        (green.coerceIn(0, 255) shl 8) or
        blue.coerceIn(0, 255)
    )

private fun computeModernGlassPalette(normalizedHue: Float, style: IconPackStyle): GlassIconPalette = when (style) {
    IconPackStyle.LIQUID_GLASS -> GlassIconPalette(
        normalizedHue,
        GlassIconEngine.hslToArgb(normalizedHue, 0.82f, 0.68f, 200),
        GlassIconEngine.hslToArgb((normalizedHue + 26f) % 360f, 0.88f, 0.44f, 222),
        argb(235, 255, 255, 255),
        argb(165, 255, 255, 255),
        GlassIconEngine.hslToArgb(normalizedHue, 0.72f, 0.22f, 125),
        WHITE_ARGB
    )
    IconPackStyle.CRYSTAL_CLEAR -> GlassIconPalette(
        normalizedHue,
        GlassIconEngine.hslToArgb(normalizedHue, 0.38f, 0.86f, 150),
        GlassIconEngine.hslToArgb((normalizedHue + 16f) % 360f, 0.42f, 0.72f, 165),
        argb(245, 255, 255, 255),
        argb(190, 255, 255, 255),
        argb(85, 15, 23, 42),
        WHITE_ARGB
    )
    IconPackStyle.SMOKED_GLASS -> GlassIconPalette(
        normalizedHue,
        GlassIconEngine.hslToArgb(normalizedHue, 0.32f, 0.26f, 210),
        GlassIconEngine.hslToArgb((normalizedHue + 12f) % 360f, 0.36f, 0.14f, 230),
        argb(145, 226, 232, 240),
        argb(95, 255, 255, 255),
        argb(165, 0, 0, 0),
        0xFFF8FAFC.toInt()
    )
    IconPackStyle.AURORA_GLASS -> GlassIconPalette(
        normalizedHue,
        GlassIconEngine.hslToArgb(normalizedHue, 0.92f, 0.58f, 225),
        GlassIconEngine.hslToArgb((normalizedHue + 95f) % 360f, 0.88f, 0.42f, 235),
        GlassIconEngine.hslToArgb((normalizedHue + 45f) % 360f, 0.95f, 0.84f, 230),
        argb(150, 255, 255, 255),
        GlassIconEngine.hslToArgb((normalizedHue + 60f) % 360f, 0.78f, 0.20f, 145),
        WHITE_ARGB
    )
    else -> GlassIconPalette(
        normalizedHue,
        GlassIconEngine.hslToArgb(normalizedHue, 0.46f, 0.42f, 242),
        GlassIconEngine.hslToArgb((normalizedHue + 10f) % 360f, 0.50f, 0.28f, 248),
        GlassIconEngine.hslToArgb(normalizedHue, 0.38f, 0.64f, 175),
        argb(70, 255, 255, 255),
        GlassIconEngine.hslToArgb(normalizedHue, 0.42f, 0.14f, 150),
        0xFFF8FAFC.toInt()
    )
}

private fun computeClassicGlassPalette(
    normalizedHue: Float,
    style: IconPackStyle,
    isDarkSurface: Boolean
): GlassIconPalette = when (style) {
    IconPackStyle.VIVID_GLASS -> GlassIconPalette(
        normalizedHue,
        GlassIconEngine.hslToArgb(normalizedHue, 0.88f, 0.62f, 232),
        GlassIconEngine.hslToArgb((normalizedHue + 22f) % 360f, 0.92f, 0.36f, 240),
        GlassIconEngine.hslToArgb(normalizedHue, 0.95f, 0.85f, 225),
        argb(145, 255, 255, 255),
        GlassIconEngine.hslToArgb(normalizedHue, 0.80f, 0.18f, 140),
        WHITE_ARGB
    )
    IconPackStyle.OBSIDIAN_MONO -> GlassIconPalette(
        normalizedHue,
        if (isDarkSurface) 0xE61E293B.toInt() else 0xE6334155.toInt(),
        0xF2090D16.toInt(),
        GlassIconEngine.hslToArgb(normalizedHue, 0.25f, 0.80f, 140),
        argb(95, 226, 232, 240),
        argb(165, 0, 0, 0),
        0xFFF1F5F9.toInt()
    )
    IconPackStyle.NEON_RIM -> {
        val rim = GlassIconEngine.hslToArgb(normalizedHue, 1.0f, 0.65f, 255)
        GlassIconPalette(
            normalizedHue,
            GlassIconEngine.hslToArgb(normalizedHue, 0.55f, 0.16f, 238),
            GlassIconEngine.hslToArgb((normalizedHue + 28f) % 360f, 0.65f, 0.10f, 245),
            rim,
            GlassIconEngine.hslToArgb((normalizedHue + 18f) % 360f, 0.95f, 0.72f, 210),
            GlassIconEngine.hslToArgb(normalizedHue, 1.0f, 0.45f, 165),
            rim
        )
    }
    IconPackStyle.PASTEL_FROST -> GlassIconPalette(
        normalizedHue,
        GlassIconEngine.hslToArgb(normalizedHue, 0.72f, 0.82f, 220),
        GlassIconEngine.hslToArgb((normalizedHue + 18f) % 360f, 0.65f, 0.68f, 225),
        argb(235, 255, 255, 255),
        argb(175, 255, 255, 255),
        GlassIconEngine.hslToArgb(normalizedHue, 0.45f, 0.30f, 95),
        0xFF0F172A.toInt()
    )
    else -> GlassIconPalette(
        normalizedHue,
        GlassIconEngine.hslToArgb(normalizedHue, 0.75f, 0.54f, 245),
        GlassIconEngine.hslToArgb(normalizedHue, 0.80f, 0.42f, 250),
        argb(180, 255, 255, 255),
        argb(110, 255, 255, 255),
        argb(110, 0, 0, 0),
        WHITE_ARGB
    )
}

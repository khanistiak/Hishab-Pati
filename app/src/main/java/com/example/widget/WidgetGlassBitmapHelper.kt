package com.example.widget

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.core.graphics.ColorUtils

/**
 * Generates and caches a compact, Binder-safe frosted-diffusion glass Bitmap for the Home Screen
 * AppWidget's lower container. Because RemoteViews cannot live-blur the launcher wallpaper behind
 * a widget window, layering soft BlurMaskFilter radial clouds, diagonal refraction, and a
 * Gaussian-smoothed frosted micro-grain onto a ~20% translucent tint visibly softens harsh
 * background edges while keeping the wallpaper and colors clearly visible.
 */
internal object WidgetGlassBitmapHelper {

    private const val BITMAP_WIDTH = 224
    private const val BITMAP_HEIGHT = 168
    private const val GRAIN_WIDTH = 112
    private const val GRAIN_HEIGHT = 84

    private val cache = LruCache<Long, Bitmap>(6)
    private val lock = Any()

    fun getOrCreateFrostedGlassBitmap(isDark: Boolean, accentColor: Int): Bitmap {
        val key = (if (isDark) 1L shl 32 else 0L) or (accentColor.toLong() and 0xFFFFFFFFL)
        synchronized(lock) {
            cache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
            val created = buildFrostedDiffusionBitmap(isDark = isDark, accentColor = accentColor)
            cache.put(key, created)
            return created
        }
    }

    private fun buildFrostedDiffusionBitmap(isDark: Boolean, accentColor: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(BITMAP_WIDTH, BITMAP_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = BITMAP_WIDTH.toFloat()
        val h = BITMAP_HEIGHT.toFloat()

        // 1. Clean, balanced 66%-75% frosted glass base gradient (softens sharp wallpaper lines
        // while keeping gentle background hues perceptible without turning into a flat opaque block)
        val isRoyalIndigo = (accentColor and 0x00FFFFFF) == 0x004F46E5
        val opaqueAccent = accentColor or 0xFF000000.toInt()
        fun tintBase(baseHex: String, ratio: Float): Int {
            val base = Color.parseColor(baseHex)
            if (isRoyalIndigo || ratio <= 0f) return base
            val blended = ColorUtils.blendARGB(base or 0xFF000000.toInt(), opaqueAccent, ratio)
            return ColorUtils.setAlphaComponent(blended, Color.alpha(base))
        }
        val baseColors = if (isDark) {
            intArrayOf(
                tintBase("#BF182136", 0.06f),
                tintBase("#B8141C2F", 0.055f),
                tintBase("#B0111829", 0.05f),
                tintBase("#A80E1525", 0.045f)
            )
        } else {
            intArrayOf(
                tintBase("#BFFFFFFF", 0.03f),
                tintBase("#B8F8FAFC", 0.035f),
                tintBase("#B0F1F5F9", 0.04f),
                tintBase("#A8E8EEF6", 0.045f)
            )
        }
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h,
                baseColors,
                floatArrayOf(0f, 0.28f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, basePaint)

        // 2. Soft BlurMaskFilter radial frosted-glass blooms + subtle theme-tinted refraction
        val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            maskFilter = BlurMaskFilter(24f, BlurMaskFilter.Blur.NORMAL)
        }
        val accentHint = ColorUtils.setAlphaComponent(accentColor, if (isDark) 0x18 else 0x10)
        val secondaryAccentHint = if (isRoyalIndigo) {
            if (isDark) Color.parseColor("#1494A3B8") else Color.parseColor("#1AE2E8F0")
        } else {
            ColorUtils.setAlphaComponent(accentColor, if (isDark) 0x14 else 0x0C)
        }
        val blooms = if (isDark) {
            listOf(
                Triple(0.18f * w, 0.20f * h, 0.44f * w to Color.parseColor("#18CBD5E1")),
                Triple(0.78f * w, 0.34f * h, 0.46f * w to secondaryAccentHint),
                Triple(0.50f * w, 0.56f * h, 0.48f * w to Color.parseColor("#12CBD5E1")),
                Triple(0.28f * w, 0.78f * h, 0.42f * w to accentHint),
                Triple(0.82f * w, 0.86f * h, 0.42f * w to Color.parseColor("#14E2E8F0"))
            )
        } else {
            listOf(
                Triple(0.18f * w, 0.20f * h, 0.44f * w to Color.parseColor("#24FFFFFF")),
                Triple(0.78f * w, 0.34f * h, 0.46f * w to secondaryAccentHint),
                Triple(0.50f * w, 0.56f * h, 0.48f * w to Color.parseColor("#1EF8FAFC")),
                Triple(0.28f * w, 0.78f * h, 0.42f * w to accentHint),
                Triple(0.82f * w, 0.86f * h, 0.42f * w to Color.parseColor("#1FFFFFFF"))
            )
        }
        for ((cx, cy, radiusAndColor) in blooms) {
            val (radius, color) = radiusAndColor
            bloomPaint.shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(color, ColorUtils.setAlphaComponent(color, (Color.alpha(color) * 0.42f).toInt()), Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, radius, bloomPaint)
        }

        // 3. Soft diagonal frosted glass sheen for organic depth
        val sweepPath = Path().apply {
            moveTo(0f, h * 0.30f)
            lineTo(w, 0f)
            lineTo(w, h * 0.54f)
            lineTo(0f, h * 0.88f)
            close()
        }
        val sweepColor = if (isDark) Color.parseColor("#14CBD5E1") else Color.parseColor("#1CFFFFFF")
        val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            maskFilter = BlurMaskFilter(16f, BlurMaskFilter.Blur.NORMAL)
            shader = LinearGradient(
                w * 0.25f, h * 0.06f, w * 0.75f, h * 0.80f,
                intArrayOf(Color.TRANSPARENT, sweepColor, Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(sweepPath, sweepPaint)

        // 4. Fine Gaussian-smoothed satin frosted micro-grain texture
        val grainBitmap = buildSmoothedFrostGrainBitmap(isDark)
        val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = if (isDark) 16 else 18
        }
        canvas.drawBitmap(grainBitmap, null, RectF(0f, 0f, w, h), grainPaint)
        grainBitmap.recycle()

        // 5. Crisp top frosted highlight / sheen where the glass meets the hero card + soft edge glow
        val topSheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val topColor = if (isDark) Color.parseColor("#2EE2E8F0") else Color.parseColor("#47FFFFFF")
            val midColor = if (isDark) Color.parseColor("#10CBD5E1") else Color.parseColor("#1AFFFFFF")
            shader = LinearGradient(
                0f, 0f, 0f, h * 0.16f,
                intArrayOf(topColor, midColor, Color.TRANSPARENT),
                floatArrayOf(0f, 0.38f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h * 0.16f, topSheenPaint)

        val edgeFeatherPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = if (isDark) Color.parseColor("#1ACBD5E1") else Color.parseColor("#2EFFFFFF")
            maskFilter = BlurMaskFilter(7f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawRect(1.5f, 1.5f, w - 1.5f, h - 1.5f, edgeFeatherPaint)

        return bitmap
    }

    /**
     * Generates a silky, multi-pass blurred frosted-satin grain texture without harsh pixel speckles.
     */
    private fun buildSmoothedFrostGrainBitmap(isDark: Boolean): Bitmap {
        val count = GRAIN_WIDTH * GRAIN_HEIGHT
        var lum = FloatArray(count)
        for (y in 0 until GRAIN_HEIGHT) {
            for (x in 0 until GRAIN_WIDTH) {
                var h = (x * 374761393) xor (y * 668265263)
                h = (h xor (h ushr 13)) * 1274126177
                h = h xor (h ushr 16)
                lum[y * GRAIN_WIDTH + x] = ((h and 0xFF) / 255f)
            }
        }

        // Two 3x3 box-blur passes approximate a smooth Gaussian frosted satin diffusion
        repeat(2) {
            val next = FloatArray(count)
            for (y in 0 until GRAIN_HEIGHT) {
                val yPrev = (y - 1).coerceAtLeast(0)
                val yNext = (y + 1).coerceAtMost(GRAIN_HEIGHT - 1)
                for (x in 0 until GRAIN_WIDTH) {
                    val xPrev = (x - 1).coerceAtLeast(0)
                    val xNext = (x + 1).coerceAtMost(GRAIN_WIDTH - 1)
                    val sum =
                        lum[yPrev * GRAIN_WIDTH + xPrev] + lum[yPrev * GRAIN_WIDTH + x] + lum[yPrev * GRAIN_WIDTH + xNext] +
                        lum[y * GRAIN_WIDTH + xPrev] + lum[y * GRAIN_WIDTH + x] + lum[y * GRAIN_WIDTH + xNext] +
                        lum[yNext * GRAIN_WIDTH + xPrev] + lum[yNext * GRAIN_WIDTH + x] + lum[yNext * GRAIN_WIDTH + xNext]
                    next[y * GRAIN_WIDTH + x] = sum / 9f
                }
            }
            lum = next
        }

        val pixels = IntArray(count)
        for (i in 0 until count) {
            // Stretch smoothed variance around 0.5 for crisp-yet-soft satin variation
            val v = ((lum[i] - 0.5f) * 2.4f + 0.5f).coerceIn(0f, 1f)
            if (isDark) {
                val r = (120 + v * 110).toInt().coerceIn(0, 255)
                val g = (135 + v * 105).toInt().coerceIn(0, 255)
                val b = (160 + v * 95).toInt().coerceIn(0, 255)
                val a = (80 + v * 175).toInt().coerceIn(0, 255)
                pixels[i] = Color.argb(a, r, g, b)
            } else {
                val r = (225 + v * 30).toInt().coerceIn(0, 255)
                val g = (232 + v * 23).toInt().coerceIn(0, 255)
                val b = (242 + v * 13).toInt().coerceIn(0, 255)
                val a = (70 + v * 185).toInt().coerceIn(0, 255)
                pixels[i] = Color.argb(a, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, GRAIN_WIDTH, GRAIN_HEIGHT, Bitmap.Config.ARGB_8888)
    }
}

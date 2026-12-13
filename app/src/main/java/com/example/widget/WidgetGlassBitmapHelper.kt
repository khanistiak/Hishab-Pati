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
 * Generates and caches a compact, Binder-safe frosted glass-card Bitmap for the Home Screen
 * AppWidget's lower container. Because RemoteViews cannot live-blur the launcher wallpaper behind
 * a widget window, layering a refined ~77%-85% milky frosted glass fill, soft BlurMaskFilter
 * frost diffusion clouds, subtle edge sheen, and Gaussian-smoothed satin micro-grain delivers a
 * tactile frosted glass-card look with crisp text contrast over any wallpaper.
 */
internal object WidgetGlassBitmapHelper {

    private const val BITMAP_WIDTH = 256
    private const val BITMAP_HEIGHT = 192
    private const val GRAIN_WIDTH = 128
    private const val GRAIN_HEIGHT = 96

    private val cache = LruCache<Long, Bitmap>(6)
    private val lock = Any()

    fun getOrCreateFrostedGlassBitmap(isDark: Boolean, accentColor: Int): Bitmap {
        val key = (if (isDark) 1L shl 32 else 0L) or (accentColor.toLong() and 0xFFFFFFFFL)
        synchronized(lock) {
            cache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
            val created = buildFrostedGlassCardBitmap(isDark = isDark, accentColor = accentColor)
            cache.put(key, created)
            return created
        }
    }

    private fun buildFrostedGlassCardBitmap(isDark: Boolean, accentColor: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(BITMAP_WIDTH, BITMAP_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = BITMAP_WIDTH.toFloat()
        val h = BITMAP_HEIGHT.toFloat()

        // 1. Refined milky frosted glass-card base gradient (~77%-85% translucent frost):
        // gently lets ambient wallpaper warmth show through while keeping titles, dates,
        // and amounts crisp and uncluttered without live wallpaper blur.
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
                tintBase("#DC1C263B", 0.065f),
                tintBase("#CF141D30", 0.055f),
                tintBase("#C7101829", 0.05f),
                tintBase("#D4182236", 0.06f)
            )
        } else {
            intArrayOf(
                tintBase("#D9FFFFFF", 0.025f),
                tintBase("#CDF8FAFC", 0.03f),
                tintBase("#C4F1F5F9", 0.035f),
                tintBase("#D1F8FAFC", 0.03f)
            )
        }
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h,
                baseColors,
                floatArrayOf(0f, 0.28f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, basePaint)

        // 2. Soft frosted top sheen & gentle bottom bounce reflection
        val meniscusPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            val meniscusColors = if (isDark) {
                intArrayOf(
                    Color.parseColor("#2BFFFFFF"),
                    Color.parseColor("#0EFFFFFF"),
                    Color.TRANSPARENT,
                    Color.TRANSPARENT,
                    Color.parseColor("#16FFFFFF")
                )
            } else {
                intArrayOf(
                    Color.parseColor("#66FFFFFF"),
                    Color.parseColor("#24FFFFFF"),
                    Color.TRANSPARENT,
                    Color.TRANSPARENT,
                    Color.parseColor("#33FFFFFF")
                )
            }
            shader = LinearGradient(
                0f, 0f, 0f, h,
                meniscusColors,
                floatArrayOf(0f, 0.14f, 0.30f, 0.84f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, meniscusPaint)

        // 3. Overlapping milky frosted-glass diffusion clouds + subtle theme-tinted scatter
        val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            maskFilter = BlurMaskFilter(24f, BlurMaskFilter.Blur.NORMAL)
        }
        val accentFrost = if (isRoyalIndigo) {
            if (isDark) Color.parseColor("#1894A3B8") else Color.parseColor("#20E0E7FF")
        } else {
            ColorUtils.setAlphaComponent(accentColor, if (isDark) 0x18 else 0x11)
        }
        val blooms = if (isDark) {
            listOf(
                Triple(0.18f * w, 0.12f * h, 0.48f * w to Color.parseColor("#20CBD5E1")),
                Triple(0.82f * w, 0.18f * h, 0.44f * w to Color.parseColor("#18E2E8F0")),
                Triple(0.50f * w, 0.54f * h, 0.54f * w to Color.parseColor("#14CBD5E1")),
                Triple(0.24f * w, 0.84f * h, 0.42f * w to accentFrost),
                Triple(0.80f * w, 0.88f * h, 0.42f * w to Color.parseColor("#18CBD5E1"))
            )
        } else {
            listOf(
                Triple(0.18f * w, 0.12f * h, 0.48f * w to Color.parseColor("#36FFFFFF")),
                Triple(0.82f * w, 0.18f * h, 0.44f * w to Color.parseColor("#2CF8FAFC")),
                Triple(0.50f * w, 0.54f * h, 0.54f * w to Color.parseColor("#24FFFFFF")),
                Triple(0.24f * w, 0.84f * h, 0.42f * w to accentFrost),
                Triple(0.80f * w, 0.88f * h, 0.42f * w to Color.parseColor("#2EFFFFFF"))
            )
        }
        for ((cx, cy, radiusAndColor) in blooms) {
            val (radius, color) = radiusAndColor
            bloomPaint.shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(
                    color,
                    ColorUtils.setAlphaComponent(color, (Color.alpha(color) * 0.40f).toInt()),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, radius, bloomPaint)
        }

        // 4. Delicate diagonal frosted-glass light sweep for soft dimensionality
        val sweepPath = Path().apply {
            moveTo(0f, h * 0.26f)
            lineTo(w * 0.94f, 0f)
            lineTo(w, h * 0.50f)
            lineTo(0f, h * 0.82f)
            close()
        }
        val sweepColor = if (isDark) Color.parseColor("#10E2E8F0") else Color.parseColor("#1CFFFFFF")
        val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply {
            maskFilter = BlurMaskFilter(18f, BlurMaskFilter.Blur.NORMAL)
            shader = LinearGradient(
                w * 0.22f, h * 0.04f, w * 0.78f, h * 0.78f,
                intArrayOf(Color.TRANSPARENT, sweepColor, Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(sweepPath, sweepPaint)

        // 5. Fine Gaussian-smoothed satin frosted micro-grain for tactile frosted-glass finish
        val grainBitmap = buildSmoothedFrostGrainBitmap(isDark)
        val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = if (isDark) 16 else 20
        }
        canvas.drawBitmap(grainBitmap, null, RectF(0f, 0f, w, h), grainPaint)
        grainBitmap.recycle()

        // 6. Soft inner frosted-edge bevel glow & subtle top/bottom edge catchlight
        val sideFlankColor = if (isDark) {
            ColorUtils.setAlphaComponent(
                ColorUtils.blendARGB(opaqueAccent, Color.WHITE, 0.24f),
                0x18
            )
        } else {
            ColorUtils.setAlphaComponent(
                ColorUtils.blendARGB(opaqueAccent, Color.parseColor("#475569"), 0.40f),
                0x12
            )
        }
        val innerBevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
            maskFilter = BlurMaskFilter(5f, BlurMaskFilter.Blur.NORMAL)
            shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(
                    if (isDark) Color.parseColor("#29FFFFFF") else Color.parseColor("#59FFFFFF"),
                    sideFlankColor,
                    Color.TRANSPARENT,
                    if (isDark) Color.parseColor("#16FFFFFF") else Color.parseColor("#33FFFFFF")
                ),
                floatArrayOf(0f, 0.28f, 0.76f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(2.5f, 2.5f, w - 2.5f, h - 2.5f, innerBevelPaint)

        val topEdgeHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
            shader = LinearGradient(
                0f, 0f, w, 0f,
                intArrayOf(
                    if (isDark) Color.parseColor("#24FFFFFF") else Color.parseColor("#5CFFFFFF"),
                    if (isDark) Color.parseColor("#52FFFFFF") else Color.parseColor("#B8FFFFFF"),
                    if (isDark) Color.parseColor("#33FFFFFF") else Color.parseColor("#78FFFFFF"),
                    if (isDark) Color.parseColor("#42FFFFFF") else Color.parseColor("#99FFFFFF"),
                    if (isDark) Color.parseColor("#24FFFFFF") else Color.parseColor("#5CFFFFFF")
                ),
                floatArrayOf(0f, 0.22f, 0.55f, 0.84f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawLine(0f, 1.2f, w, 1.2f, topEdgeHighlight)

        val bottomBouncePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
            shader = LinearGradient(
                0f, h, w, h,
                intArrayOf(
                    Color.TRANSPARENT,
                    if (isDark) Color.parseColor("#29FFFFFF") else Color.parseColor("#66FFFFFF"),
                    if (isDark) Color.parseColor("#3DFFFFFF") else Color.parseColor("#8CFFFFFF"),
                    if (isDark) Color.parseColor("#29FFFFFF") else Color.parseColor("#66FFFFFF"),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0.06f, 0.28f, 0.50f, 0.72f, 0.94f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawLine(0f, h - 1.2f, w, h - 1.2f, bottomBouncePaint)

        return bitmap
    }

    /**
     * Generates a silky, multi-pass blurred satin frosted-glass texture without harsh speckles.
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
            // Stretch smoothed variance around 0.5 for subtle etched frosted-glass satin
            val v = ((lum[i] - 0.5f) * 2.3f + 0.5f).coerceIn(0f, 1f)
            if (isDark) {
                val r = (125 + v * 110).toInt().coerceIn(0, 255)
                val g = (140 + v * 105).toInt().coerceIn(0, 255)
                val b = (165 + v * 90).toInt().coerceIn(0, 255)
                val a = (75 + v * 175).toInt().coerceIn(0, 255)
                pixels[i] = Color.argb(a, r, g, b)
            } else {
                val r = (228 + v * 27).toInt().coerceIn(0, 255)
                val g = (234 + v * 21).toInt().coerceIn(0, 255)
                val b = (244 + v * 11).toInt().coerceIn(0, 255)
                val a = (70 + v * 185).toInt().coerceIn(0, 255)
                pixels[i] = Color.argb(a, r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, GRAIN_WIDTH, GRAIN_HEIGHT, Bitmap.Config.ARGB_8888)
    }
}

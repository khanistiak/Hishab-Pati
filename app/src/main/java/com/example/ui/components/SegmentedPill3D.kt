package com.example.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.exp
import kotlin.math.min

/**
 * Calm neutral recessed track surface for segmented selectors so the active
 * pill stands out cleanly and naturally within the Bento UI.
 */
fun segmentedTrackBackground(isDark: Boolean): Color = if (isDark) {
    Color(0xFF141B29).copy(alpha = 0.72f)
} else {
    Color(0xFFF1F5F9)
}

/**
 * Delicate hairline border framing a segmented selector track.
 */
fun segmentedTrackBorder(isDark: Boolean): Color = if (isDark) {
    Color.White.copy(alpha = 0.07f)
} else {
    Color(0xFFCBD5E1).copy(alpha = 0.50f)
}

/**
 * Renders a minimal, natural active segmented pill with a true soft transitional shadow:
 * - Wide, GPU Gaussian-blurred ambient color-tinted glow (hue derived from [baseColor],
 *   low ~0.14–0.22 alpha, soft downward offset ~4dp–6dp, zero cut-to-cut stair-step lines
 *   and zero RenderNode square shadow flash while sliding)
 * - Subtle tight contact shadow directly under the pill edge for realistic Bento depth
 * - Clean tonal fill with a gentle vertical tint shift and delicate hairline inner border
 *
 * Keep any foreground content/ripple clip on the clickable child items rather than
 * chaining `.clip(...)` before this modifier so the soft transitional shadow stays unclipped.
 */
fun Modifier.pill3DActive(
    baseColor: Color,
    cornerRadius: Dp = 999.dp,
    isDark: Boolean = false,
    shadowScale: Float = 1f
): Modifier = this.drawWithCache {
    val w = size.width
    val h = size.height
    val r = min(cornerRadius.toPx(), h * 0.5f)
    val strokeW = 0.75.dp.toPx()
    val inset = strokeW * 0.5f
    val innerR = (r - inset).coerceAtLeast(0f)

    // True Gaussian blur geometry cached per size/density/scale (zero per-frame allocations)
    val useNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && w > 0f && h > 0f
    val ambientBlurPx = (14.dp.toPx() * shadowScale).coerceAtLeast(1f)
    val contactBlurPx = (3.5.dp.toPx() * shadowScale).coerceAtLeast(0.5f)

    val ambientInsetX = (2.5.dp.toPx() * shadowScale).coerceAtMost(w * 0.14f)
    val ambientTop = (8.dp.toPx() * shadowScale).coerceAtMost(h * 0.42f)
    val ambientBottom = h + (7.dp.toPx() * shadowScale)
    val ambientCorner = min(r, (ambientBottom - ambientTop) * 0.5f).coerceAtLeast(0f)

    val contactInsetX = (1.dp.toPx() * shadowScale).coerceAtMost(w * 0.08f)
    val contactTop = (2.dp.toPx() * shadowScale).coerceAtMost(h * 0.25f)
    val contactBottom = h + (2.5.dp.toPx() * shadowScale)
    val contactCorner = min(r, (contactBottom - contactTop) * 0.5f).coerceAtLeast(0f)

    val ambientPaint = if (useNativeBlur) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(ambientBlurPx, BlurMaskFilter.Blur.NORMAL)
        }
    } else {
        null
    }
    val contactPaint = if (useNativeBlur) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(contactBlurPx, BlurMaskFilter.Blur.NORMAL)
        }
    } else {
        null
    }

    onDrawBehind {
        if (w <= 0f || h <= 0f || baseColor.alpha <= 0.005f) return@onDrawBehind

        val baseAlpha = baseColor.alpha
        // Pure vivid hue match for the ambient shadow; slightly anchored in dark mode
        val ambientTint = lerp(baseColor, Color.Black, if (isDark) 0.04f else 0.0f)
        val contactTint = lerp(baseColor, Color.Black, if (isDark) 0.36f else 0.22f)

        // With 14dp Gaussian blur, ~0.42 source alpha reads as ~0.30–0.38 visible peak right below the pill edge
        val ambientAlpha = ((if (isDark) 0.46f else 0.42f) * shadowScale * baseAlpha).coerceIn(0f, 0.50f)
        val contactAlpha = ((if (isDark) 0.28f else 0.22f) * shadowScale * baseAlpha).coerceIn(0f, 0.34f)

        // 1. Two-layer vivid yet natural soft shadow (no hard clip, no stepped shelf edge)
        if (ambientPaint != null && contactPaint != null) {
            drawIntoCanvas { canvas ->
                val nativeCanvas = canvas.nativeCanvas
                // Layer A: Wide, vivid diffused ambient color-tinted glow
                ambientPaint.color = ambientTint.copy(alpha = ambientAlpha).toArgb()
                nativeCanvas.drawRoundRect(
                    ambientInsetX,
                    ambientTop,
                    (w - ambientInsetX).coerceAtLeast(ambientInsetX),
                    ambientBottom,
                    ambientCorner,
                    ambientCorner,
                    ambientPaint
                )
                // Layer B: Rich subtle contact shadow directly under the pill edge
                contactPaint.color = contactTint.copy(alpha = contactAlpha).toArgb()
                nativeCanvas.drawRoundRect(
                    contactInsetX,
                    contactTop,
                    (w - contactInsetX).coerceAtLeast(contactInsetX),
                    contactBottom,
                    contactCorner,
                    contactCorner,
                    contactPaint
                )
            }
        } else {
            // Smooth Gaussian-weighted fallback for pre-Android 9 devices
            val steps = 14
            val maxSpread = 12.dp.toPx() * shadowScale
            val maxDrop = 7.5.dp.toPx() * shadowScale
            for (i in steps downTo 1) {
                val t = i / steps.toFloat()
                val spread = maxSpread * t
                val drop = maxDrop * t
                val weight = exp((-2.4f * t * t).toDouble()).toFloat()
                val stepAlpha = (ambientAlpha * 0.28f * weight).coerceIn(0f, 0.12f)
                val lx = -spread * 0.32f
                val lw = w + spread * 0.64f
                val lh = h + spread * 0.42f
                val lr = min(r + spread * 0.24f, lh * 0.5f)
                drawRoundRect(
                    color = ambientTint.copy(alpha = stepAlpha),
                    topLeft = Offset(lx, drop - spread * 0.12f),
                    size = Size(lw, lh),
                    cornerRadius = CornerRadius(lr, lr)
                )
            }
            drawRoundRect(
                color = contactTint.copy(alpha = (contactAlpha * 0.72f).coerceIn(0f, 0.18f)),
                topLeft = Offset(contactInsetX, contactTop),
                size = Size((w - contactInsetX * 2f).coerceAtLeast(0f), h),
                cornerRadius = CornerRadius(contactCorner, contactCorner)
            )
        }

        // 2. Clean minimal tonal fill with a gentle vertical shift for natural Bento depth
        val topColor = lerp(baseColor, Color.White, if (isDark) 0.07f else 0.08f).copy(alpha = baseAlpha)
        val bottomColor = lerp(baseColor, Color.Black, if (isDark) 0.07f else 0.05f).copy(alpha = baseAlpha)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, baseColor.copy(alpha = baseAlpha), bottomColor),
                startY = 0f,
                endY = h
            ),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(r, r)
        )

        // 3. Delicate hairline border for crisp separation in Light & Dark modes
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = (if (isDark) 0.14f else 0.22f) * baseAlpha),
                    lerp(baseColor, Color.Black, 0.18f).copy(alpha = (if (isDark) 0.14f else 0.10f) * baseAlpha)
                ),
                startY = 0f,
                endY = h
            ),
            topLeft = Offset(inset, inset),
            size = Size((w - strokeW).coerceAtLeast(0f), (h - strokeW).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(innerR, innerR),
            style = Stroke(width = strokeW)
        )
    }
}

/**
 * Shadow-only counterpart to [pill3DActive] for translucent glass surfaces (such as the
 * floating Home bottom navigation capsule) where the soft, vivid color-matched shadow
 * must render unclipped behind the clipped glass pill container.
 */
fun Modifier.pillColoredSoftShadow(
    baseColor: Color,
    cornerRadius: Dp = 999.dp,
    isDark: Boolean = false,
    shadowScale: Float = 1f,
    ambientDropDp: Dp = 9.dp
): Modifier = this.drawWithCache {
    val w = size.width
    val h = size.height
    val r = min(cornerRadius.toPx(), h * 0.5f)

    val useNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && w > 0f && h > 0f
    val ambientBlurPx = (15.dp.toPx() * shadowScale).coerceAtLeast(1f)
    val contactBlurPx = (4.dp.toPx() * shadowScale).coerceAtLeast(0.5f)

    val ambientInsetX = (2.dp.toPx() * shadowScale).coerceAtMost(w * 0.14f)
    val ambientTop = (8.dp.toPx() * shadowScale).coerceAtMost(h * 0.42f)
    val ambientBottom = h + (ambientDropDp.toPx() * shadowScale)
    val ambientCorner = min(r, (ambientBottom - ambientTop) * 0.5f).coerceAtLeast(0f)

    val contactInsetX = (1.dp.toPx() * shadowScale).coerceAtMost(w * 0.08f)
    val contactTop = (2.dp.toPx() * shadowScale).coerceAtMost(h * 0.25f)
    val contactBottom = h + (3.dp.toPx() * shadowScale)
    val contactCorner = min(r, (contactBottom - contactTop) * 0.5f).coerceAtLeast(0f)

    val ambientPaint = if (useNativeBlur) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(ambientBlurPx, BlurMaskFilter.Blur.NORMAL)
        }
    } else {
        null
    }
    val contactPaint = if (useNativeBlur) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(contactBlurPx, BlurMaskFilter.Blur.NORMAL)
        }
    } else {
        null
    }

    onDrawBehind {
        if (w <= 0f || h <= 0f || baseColor.alpha <= 0.005f) return@onDrawBehind

        val baseAlpha = baseColor.alpha
        val ambientTint = lerp(baseColor, Color.Black, if (isDark) 0.04f else 0.0f)
        val contactTint = lerp(baseColor, Color.Black, if (isDark) 0.34f else 0.20f)

        val ambientAlpha = ((if (isDark) 0.48f else 0.40f) * shadowScale * baseAlpha).coerceIn(0f, 0.52f)
        val contactAlpha = ((if (isDark) 0.30f else 0.22f) * shadowScale * baseAlpha).coerceIn(0f, 0.34f)

        if (ambientPaint != null && contactPaint != null) {
            drawIntoCanvas { canvas ->
                val nativeCanvas = canvas.nativeCanvas
                ambientPaint.color = ambientTint.copy(alpha = ambientAlpha).toArgb()
                nativeCanvas.drawRoundRect(
                    ambientInsetX,
                    ambientTop,
                    (w - ambientInsetX).coerceAtLeast(ambientInsetX),
                    ambientBottom,
                    ambientCorner,
                    ambientCorner,
                    ambientPaint
                )
                contactPaint.color = contactTint.copy(alpha = contactAlpha).toArgb()
                nativeCanvas.drawRoundRect(
                    contactInsetX,
                    contactTop,
                    (w - contactInsetX).coerceAtLeast(contactInsetX),
                    contactBottom,
                    contactCorner,
                    contactCorner,
                    contactPaint
                )
            }
        } else {
            val steps = 14
            val maxSpread = 12.dp.toPx() * shadowScale
            val maxDrop = ambientDropDp.toPx() * shadowScale
            for (i in steps downTo 1) {
                val t = i / steps.toFloat()
                val spread = maxSpread * t
                val drop = maxDrop * t
                val weight = exp((-2.4f * t * t).toDouble()).toFloat()
                val stepAlpha = (ambientAlpha * 0.28f * weight).coerceIn(0f, 0.12f)
                val lx = -spread * 0.32f
                val lw = w + spread * 0.64f
                val lh = h + spread * 0.42f
                val lr = min(r + spread * 0.24f, lh * 0.5f)
                drawRoundRect(
                    color = ambientTint.copy(alpha = stepAlpha),
                    topLeft = Offset(lx, drop - spread * 0.12f),
                    size = Size(lw, lh),
                    cornerRadius = CornerRadius(lr, lr)
                )
            }
            drawRoundRect(
                color = contactTint.copy(alpha = (contactAlpha * 0.72f).coerceIn(0f, 0.18f)),
                topLeft = Offset(contactInsetX, contactTop),
                size = Size((w - contactInsetX * 2f).coerceAtLeast(0f), h),
                cornerRadius = CornerRadius(contactCorner, contactCorner)
            )
        }
    }
}

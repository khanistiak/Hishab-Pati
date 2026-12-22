package com.example.ui.screens.accounts

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.WalletCardDesign
import com.example.data.model.AccountType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** ISO/IEC 7810 ID-1 physical bank card ratio: 85.60mm x 53.98mm = 1.58577:1 */
internal const val ID1_CARD_ASPECT_RATIO = 85.60f / 53.98f

/** Exact proportional ID-1 corner radius (~3.5mm / 53.98mm ≈ 6.5% of card height). */
internal fun id1CornerRadius(cardHeight: Dp): Dp = (cardHeight * 0.065f).coerceIn(2.5.dp, 22.dp)

/** Returns true for the 6 physical metal/luxury card designs with opaque metallic bases. */
internal fun WalletCardDesign.isLuxuryMetalDesign(): Boolean = when (this) {
    WalletCardDesign.MIDNIGHT_OBSIDIAN,
    WalletCardDesign.LIQUID_MERCURY,
    WalletCardDesign.EMERALD_FLUTED,
    WalletCardDesign.BURGUNDY_KINTSUGI,
    WalletCardDesign.NAVY_CHEVRON,
    WalletCardDesign.BI_TONAL_ANGLE,
    WalletCardDesign.CROSSED_SPLIT -> true
    else -> false
}

/** Matching physical EMV chip finish for the luxury metal card designs. */
internal fun WalletCardDesign.luxuryChipStyle(): EmvChipStyle? = when (this) {
    WalletCardDesign.EMERALD_FLUTED,
    WalletCardDesign.BURGUNDY_KINTSUGI,
    WalletCardDesign.BI_TONAL_ANGLE -> EmvChipStyle.GOLD
    WalletCardDesign.MIDNIGHT_OBSIDIAN,
    WalletCardDesign.LIQUID_MERCURY,
    WalletCardDesign.NAVY_CHEVRON,
    WalletCardDesign.CROSSED_SPLIT -> EmvChipStyle.SILVER_GOLD
    else -> null
}

/** True when foreground white typography benefits from a subtle dark shadow for extra crispness. */
internal fun WalletCardDesign.needsLuxuryTextShadow(customColor: Color? = null): Boolean = when (this) {
    WalletCardDesign.LIQUID_MERCURY,
    WalletCardDesign.BI_TONAL_ANGLE,
    WalletCardDesign.CROSSED_SPLIT -> true
    else -> customColor != null
}

/** Refined shadow tint for card elevation when using an opaque luxury metal design. */
internal fun WalletCardDesign.luxuryShadowTint(customColor: Color? = null): Color? {
    if (!isLuxuryMetalDesign()) return null
    if (customColor != null) {
        val (h, s, _) = customColor.toHsl()
        return hslToColor(h, (s * 0.58f).coerceIn(0.08f, 0.65f), 0.10f)
    }
    return when (this) {
        WalletCardDesign.MIDNIGHT_OBSIDIAN -> Color(0xFF0B0D0F)
        WalletCardDesign.LIQUID_MERCURY -> Color(0xFF23272E)
        WalletCardDesign.EMERALD_FLUTED -> Color(0xFF08241A)
        WalletCardDesign.BURGUNDY_KINTSUGI -> Color(0xFF2B0A11)
        WalletCardDesign.NAVY_CHEVRON -> Color(0xFF081020)
        WalletCardDesign.BI_TONAL_ANGLE -> Color(0xFF14161B)
        WalletCardDesign.CROSSED_SPLIT -> Color(0xFF121418)
        else -> null
    }
}

internal data class HslColor(val h: Float, val s: Float, val l: Float)

internal fun Color.toHsl(): HslColor {
    val r = red.coerceIn(0f, 1f)
    val g = green.coerceIn(0f, 1f)
    val b = blue.coerceIn(0f, 1f)
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC
    val l = (maxC + minC) * 0.5f
    if (delta <= 1e-5f) return HslColor(0f, 0f, l)
    val s = if (l > 0.5f) delta / (2f - maxC - minC) else delta / (maxC + minC)
    val h = when (maxC) {
        r -> ((g - b) / delta + (if (g < b) 6f else 0f)) * 60f
        g -> ((b - r) / delta + 2f) * 60f
        else -> ((r - g) / delta + 4f) * 60f
    }
    return HslColor((h + 360f) % 360f, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}

internal fun hslToColor(h: Float, s: Float, l: Float, alpha: Float = 1f): Color {
    val hue = ((h % 360f) + 360f) % 360f
    val sat = s.coerceIn(0f, 1f)
    val lig = l.coerceIn(0f, 1f)
    val c = (1f - abs(2f * lig - 1f)) * sat
    val x = c * (1f - abs((hue / 60f) % 2f - 1f))
    val m = lig - c * 0.5f
    val (r1, g1, b1) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = alpha.coerceIn(0f, 1f)
    )
}

/**
 * 1. Midnight Obsidian (Topographic Relief)
 * - Base: Matte obsidian charcoal #141619 -> #1D2025 with subtle radial vignette.
 * - Left 52%: Clean matte text/balance safe-zone.
 * - Right 48%-100%: Embossed contour lines (0.8-1.4px stroke, 6-14px spacing).
 * - When [customColor] is set, tints matte obsidian base, vignette, and ridges harmonically
 *   while preserving embossed relief depth and white text legibility.
 */
internal fun DrawScope.drawMidnightObsidianPattern(
    pathA: Path,
    pathB: Path,
    isMini: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height
    val strokeScale = (h / 180.dp.toPx()).coerceIn(0.45f, 1.35f)

    val baseCharcoal: Color
    val midObsidian: Color
    val midTail: Color
    val sheenColor: Color
    val deepTrough: Color
    val ridgeHighlight: Color
    val ridgeCrest: Color
    val rimTop: Color
    val rimBot: Color

    if (customColor != null) {
        val (ch, cs, _) = customColor.toHsl()
        val sat = cs.coerceIn(0f, 0.92f)
        baseCharcoal = hslToColor(ch, sat * 0.56f, 0.095f)
        midObsidian = hslToColor(ch, sat * 0.58f, 0.145f)
        midTail = hslToColor(ch, sat * 0.55f, 0.120f)
        sheenColor = hslToColor(ch, sat * 0.60f, 0.240f)
        deepTrough = hslToColor(ch, sat * 0.52f, 0.052f)
        ridgeHighlight = hslToColor(ch, sat * 0.58f, 0.255f)
        ridgeCrest = hslToColor(ch, sat * 0.54f, 0.365f)
        rimTop = hslToColor(ch, sat * 0.45f, 0.44f)
        rimBot = hslToColor(ch, sat * 0.45f, 0.33f)
    } else {
        baseCharcoal = Color(0xFF141619)
        midObsidian = Color(0xFF1D2025)
        midTail = Color(0xFF181B20)
        sheenColor = Color(0xFF2A2F38)
        deepTrough = Color(0xFF0B0D0F)
        ridgeHighlight = Color(0xFF2F343C)
        ridgeCrest = Color(0xFF3E444F)
        rimTop = Color(0xFF4F5764)
        rimBot = Color(0xFF3E444F)
    }

    // Opaque matte obsidian base
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to baseCharcoal,
                0.48f to midObsidian,
                0.82f to midTail,
                1.00f to baseCharcoal
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )

    // Subtle matte center sheen + radial outer vignette
    drawRect(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to sheenColor.copy(alpha = 0.28f),
                0.45f to Color.Transparent,
                1.00f to deepTrough.copy(alpha = 0.56f)
            ),
            center = Offset(w * 0.42f, h * 0.36f),
            radius = w * 0.82f
        )
    )

    // Embossed topographic contour lines strictly on the right zone (48%-100%)
    val clipStartX = w * 0.48f
    clipRect(left = clipStartX, top = 0f, right = w, bottom = h) {
        val troughStroke = Stroke(
            width = (if (isMini) 1.0f else 1.25f * strokeScale).coerceIn(0.8f, 1.6f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val ridgeStroke = Stroke(
            width = (if (isMini) 0.9f else 1.05f * strokeScale).coerceIn(0.75f, 1.4f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val steps = if (isMini) 48 else 84
        val twoPi = (2.0 * PI).toFloat()

        fun buildContourLoop(
            target: Path,
            cx: Float,
            cy: Float,
            rx: Float,
            ry: Float,
            phase: Float,
            offsetX: Float,
            offsetY: Float
        ) {
            target.reset()
            for (i in 0..steps) {
                val t = (i.toFloat() / steps) * twoPi
                val warp = 1f +
                    0.16f * sin(2f * t + phase) +
                    0.09f * cos(3f * t - phase * 0.7f) +
                    0.045f * sin(5f * t + 0.8f)
                val px = cx + offsetX + cos(t) * rx * warp
                val py = cy + offsetY + sin(t) * ry * warp
                if (i == 0) target.moveTo(px, py) else target.lineTo(px, py)
            }
            target.close()
        }

        // Primary topographic peak (upper-right)
        val p1x = w * 0.86f
        val p1y = h * 0.36f
        val primaryRingCount = if (isMini) 6 else 12
        val baseStepX = (w * 0.56f) / primaryRingCount
        val baseStepY = (h * 0.86f) / primaryRingCount
        val troughDx = if (isMini) 0.9f else 1.25f * strokeScale
        val troughDy = if (isMini) 0.9f else 1.25f * strokeScale

        for (ring in 1..primaryRingCount) {
            val rx = ring * baseStepX * (0.94f + 0.08f * sin(ring * 0.7f))
            val ry = ring * baseStepY * (0.92f + 0.06f * cos(ring * 0.6f))
            val phase = 0.55f + ring * 0.08f
            val alpha = (0.95f - ring * 0.03f).coerceIn(0.46f, 0.95f)

            buildContourLoop(pathA, p1x, p1y, rx, ry, phase, troughDx, troughDy)
            drawPath(
                path = pathA,
                color = deepTrough.copy(alpha = alpha),
                style = troughStroke
            )

            buildContourLoop(pathB, p1x, p1y, rx, ry, phase, 0f, 0f)
            drawPath(
                path = pathB,
                color = (if (ring % 3 == 0) ridgeCrest else ridgeHighlight).copy(alpha = alpha),
                style = ridgeStroke
            )
        }

        // Secondary elevation knoll (lower-center-right)
        val p2x = w * 0.68f
        val p2y = h * 0.84f
        val secondaryCount = if (isMini) 4 else 6
        for (ring in 1..secondaryCount) {
            val rx = ring * (w * 0.044f)
            val ry = ring * (h * 0.068f)
            val phase = 1.9f - ring * 0.12f
            val alpha = (0.86f - ring * 0.07f).coerceIn(0.36f, 0.86f)

            buildContourLoop(pathA, p2x, p2y, rx, ry, phase, troughDx, troughDy)
            drawPath(
                path = pathA,
                color = deepTrough.copy(alpha = alpha),
                style = troughStroke
            )
            buildContourLoop(pathB, p2x, p2y, rx, ry, phase, 0f, 0f)
            drawPath(
                path = pathB,
                color = ridgeHighlight.copy(alpha = alpha * 0.92f),
                style = ridgeStroke
            )
        }

        // Smooth feather mask along x = 48%..62% so contours emerge cleanly from matte left zone
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to baseCharcoal,
                    0.26f to baseCharcoal.copy(alpha = 0.72f),
                    0.68f to Color.Transparent
                ),
                startX = clipStartX,
                endX = w * 0.62f
            ),
            topLeft = Offset(clipStartX, 0f),
            size = Size(w * 0.16f, h)
        )
    }

    // Dark legibility scrim on left safe-zone when tinted with vibrant colors
    if (customColor != null) {
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to deepTrough.copy(alpha = 0.34f),
                    0.65f to Color.Transparent
                ),
                center = Offset(w * 0.22f, h * 0.56f),
                radius = w * 0.56f
            )
        )
    }

    // Subtle micro-rim metallic highlight on the right edge
    drawLine(
        brush = Brush.verticalGradient(
            0.00f to Color.Transparent,
            0.22f to rimTop.copy(alpha = 0.45f),
            0.78f to rimBot.copy(alpha = 0.26f),
            1.00f to Color.Transparent
        ),
        start = Offset(w - 1.2f, h * 0.08f),
        end = Offset(w - 1.2f, h * 0.92f),
        strokeWidth = 1.2f
    )
}

/**
 * 2. Liquid Mercury (Liquid Chrome Mirror)
 * - Organic fluid liquid-metal chrome surface (NO horizontal stripes or flat bands).
 * - Palette stops: #1E2126, #2F333A, #6B7078, #9BA1A9, #E3E7EC, #F5F7FA.
 * - When [customColor] is set, shifts chrome reflections and specular tones with [customColor]
 *   while preserving metallic liquid highlights and dark contrast behind text.
 */
internal fun DrawScope.drawLiquidMercuryPattern(
    pathA: Path,
    pathB: Path,
    isMini: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height

    val deepShadow: Color
    val darkMercury: Color
    val midChrome: Color
    val lightChrome: Color
    val specularLow: Color
    val specularPeak: Color
    val scrimColor: Color

    if (customColor != null) {
        val (ch, cs, _) = customColor.toHsl()
        val sat = cs.coerceIn(0f, 0.90f)
        deepShadow = hslToColor(ch, sat * 0.58f, 0.13f)
        darkMercury = hslToColor(ch, sat * 0.55f, 0.22f)
        midChrome = hslToColor(ch, sat * 0.46f, 0.44f)
        lightChrome = hslToColor(ch, sat * 0.36f, 0.63f)
        specularLow = hslToColor(ch, sat * 0.22f, 0.88f)
        specularPeak = hslToColor(ch, sat * 0.10f, 0.96f)
        scrimColor = hslToColor(ch, sat * 0.40f, 0.06f)
    } else {
        deepShadow = Color(0xFF1E2126)
        darkMercury = Color(0xFF2F333A)
        midChrome = Color(0xFF6B7078)
        lightChrome = Color(0xFF9BA1A9)
        specularLow = Color(0xFFE3E7EC)
        specularPeak = Color(0xFFF5F7FA)
        scrimColor = Color(0xFF0F1216)
    }

    // 1. Deep dark chrome base field
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to darkMercury,
                0.30f to deepShadow,
                0.62f to midChrome,
                0.86f to darkMercury,
                1.00f to deepShadow
            ),
            start = Offset(0f, h * 0.25f),
            end = Offset(w, h * 0.80f)
        )
    )

    // 2. Large organic liquid lobe — sweeping S-fold molten pool across center & upper-right
    pathA.reset()
    pathA.moveTo(-w * 0.05f, h * 0.82f)
    pathA.cubicTo(w * 0.16f, h * 0.34f, w * 0.36f, h * 0.06f, w * 0.62f, h * 0.18f)
    pathA.cubicTo(w * 0.80f, h * 0.26f, w * 0.88f, -h * 0.06f, w * 1.06f, h * 0.14f)
    pathA.lineTo(w * 1.08f, h * 1.08f)
    pathA.lineTo(-w * 0.08f, h * 1.08f)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to specularPeak,
                0.18f to specularLow,
                0.40f to lightChrome,
                0.64f to darkMercury,
                0.84f to deepShadow,
                1.00f to midChrome.copy(alpha = 0.7f)
            ),
            center = Offset(w * 0.74f, h * 0.32f),
            radius = w * 0.66f
        )
    )

    // 3. Second undulating mercury trough cutting diagonally through right-center
    pathB.reset()
    pathB.moveTo(w * 0.18f, -h * 0.06f)
    pathB.cubicTo(w * 0.32f, h * 0.30f, w * 0.56f, h * 0.44f, w * 0.44f, h * 0.84f)
    pathB.cubicTo(w * 0.38f, h * 1.02f, w * 0.24f, h * 1.06f, w * 0.02f, h * 1.08f)
    pathB.lineTo(-w * 0.06f, -h * 0.06f)
    pathB.close()
    drawPath(
        path = pathB,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to deepShadow,
                0.28f to darkMercury,
                0.56f to midChrome,
                0.76f to lightChrome,
                0.90f to specularLow.copy(alpha = 0.82f),
                1.00f to darkMercury
            ),
            start = Offset(w * 0.04f, h * 0.05f),
            end = Offset(w * 0.56f, h * 0.92f)
        )
    )

    // 4. Sculpted high-contrast chrome fold ridge (curved mirror crest sweeping upper-center -> lower-right)
    pathA.reset()
    pathA.moveTo(w * 0.42f, -h * 0.06f)
    pathA.cubicTo(w * 0.58f, h * 0.18f, w * 0.54f, h * 0.48f, w * 0.76f, h * 0.64f)
    pathA.cubicTo(w * 0.88f, h * 0.73f, w * 0.96f, h * 0.66f, w * 1.08f, h * 0.50f)
    pathA.lineTo(w * 1.08f, h * 0.94f)
    pathA.cubicTo(w * 0.88f, h * 1.04f, w * 0.66f, h * 0.82f, w * 0.52f, h * 0.62f)
    pathA.cubicTo(w * 0.40f, h * 0.44f, w * 0.30f, h * 0.18f, w * 0.28f, -h * 0.06f)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to specularLow.copy(alpha = 0.22f),
                0.22f to deepShadow,
                0.46f to lightChrome,
                0.62f to specularPeak,
                0.78f to midChrome,
                1.00f to deepShadow.copy(alpha = 0.9f)
            ),
            start = Offset(w * 0.32f, h * 0.08f),
            end = Offset(w * 0.96f, h * 0.86f)
        )
    )

    // 5. Lower-right molten chrome pool reflection
    drawOval(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to specularPeak.copy(alpha = 0.90f),
                0.26f to specularLow.copy(alpha = 0.72f),
                0.52f to lightChrome.copy(alpha = 0.48f),
                0.78f to darkMercury.copy(alpha = 0.24f),
                1.00f to Color.Transparent
            ),
            center = Offset(w * 0.84f, h * 0.80f),
            radius = w * 0.34f
        ),
        topLeft = Offset(w * 0.48f, h * 0.36f),
        size = Size(w * 0.72f, h * 0.92f)
    )

    // 6. Upper-center liquid ribbon caustic (mirror gleam)
    pathB.reset()
    pathB.moveTo(w * 0.36f, h * 0.96f)
    pathB.cubicTo(w * 0.56f, h * 0.72f, w * 0.58f, h * 0.32f, w * 0.92f, h * 0.14f)
    drawPath(
        path = pathB,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.30f to specularLow.copy(alpha = 0.52f),
                0.58f to specularPeak.copy(alpha = if (isMini) 0.78f else 0.68f),
                0.82f to lightChrome.copy(alpha = 0.45f),
                1.00f to Color.Transparent
            ),
            start = Offset(w * 0.36f, h * 0.96f),
            end = Offset(w * 0.92f, h * 0.14f)
        ),
        style = Stroke(
            width = (if (isMini) 5.5f else h * 0.085f),
            cap = StrokeCap.Round
        )
    )

    // Secondary tight caustic specular curve (creates glossy liquid-metal fold definition)
    pathA.reset()
    pathA.moveTo(w * 0.56f, h * 0.04f)
    pathA.cubicTo(w * 0.64f, h * 0.38f, w * 0.84f, h * 0.32f, w * 1.02f, h * 0.62f)
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.35f to deepShadow.copy(alpha = 0.52f),
                0.68f to darkMercury.copy(alpha = 0.44f),
                1.00f to Color.Transparent
            ),
            start = Offset(w * 0.56f, h * 0.04f),
            end = Offset(w * 1.02f, h * 0.62f)
        ),
        style = Stroke(
            width = (if (isMini) 4f else h * 0.055f),
            cap = StrokeCap.Round
        )
    )

    // 7. Sharp organic micro-glint curve on top-right chrome meniscus
    pathB.reset()
    pathB.moveTo(w * 0.64f, h * 0.24f)
    pathB.cubicTo(w * 0.72f, h * 0.18f, w * 0.84f, h * 0.22f, w * 0.94f, h * 0.08f)
    drawPath(
        path = pathB,
        brush = Brush.linearGradient(
            0.00f to Color.Transparent,
            0.45f to specularPeak.copy(alpha = 0.82f),
            1.00f to Color.Transparent
        ),
        style = Stroke(
            width = (if (isMini) 1.4f else 2.4f),
            cap = StrokeCap.Round
        )
    )

    // 8. Soft dark bottom-left & top-left legibility scrim
    drawRect(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to scrimColor.copy(alpha = if (customColor != null) 0.50f else 0.44f),
                0.42f to scrimColor.copy(alpha = if (customColor != null) 0.34f else 0.30f),
                0.78f to scrimColor.copy(alpha = 0.08f),
                1.00f to Color.Transparent
            ),
            center = Offset(w * 0.12f, h * 0.84f),
            radius = w * 0.68f
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to scrimColor.copy(alpha = if (customColor != null) 0.42f else 0.38f),
                0.48f to scrimColor.copy(alpha = 0.18f),
                1.00f to Color.Transparent
            ),
            center = Offset(w * 0.10f, h * 0.12f),
            radius = w * 0.54f
        )
    )
}

/**
 * 3. Emerald Fluted (Architectural Green)
 * - Left 52%: Satin brushed metallic surface.
 * - Right 48%-100%: 12 parallel vertical architectural fluted ribs.
 * - When [customColor] is set, tints both zones harmoniously with crisp shadow/ridge contrast.
 */
internal fun DrawScope.drawEmeraldFlutedPattern(
    isMini: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height

    val emeraldDeep: Color
    val emeraldMid: Color
    val emeraldDark: Color
    val ribShadow: Color
    val ribHighlight: Color
    val ribCrest: Color

    if (customColor != null) {
        val (ch, cs, _) = customColor.toHsl()
        val sat = cs.coerceIn(0f, 0.88f)
        ribShadow = hslToColor(ch, sat * 0.78f, 0.088f)
        emeraldDark = hslToColor(ch, sat * 0.76f, 0.125f)
        emeraldDeep = hslToColor(ch, sat * 0.74f, 0.165f)
        emeraldMid = hslToColor(ch, sat * 0.72f, 0.225f)
        ribHighlight = hslToColor(ch, sat * 0.68f, 0.340f)
        ribCrest = hslToColor(ch, sat * 0.60f, 0.465f)
    } else {
        emeraldDeep = Color(0xFF0E3B2B)
        emeraldMid = Color(0xFF15523C)
        emeraldDark = Color(0xFF0B2E21)
        ribShadow = Color(0xFF08241A)
        ribHighlight = Color(0xFF2A7A5D)
        ribCrest = Color(0xFF429B7B)
    }

    // 1. Satin brushed metallic base
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to emeraldDark,
                0.34f to emeraldMid,
                0.68f to emeraldDeep,
                1.00f to emeraldDark
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )

    // Soft satin metallic catchlight on the left safe zone
    drawRect(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to ribHighlight.copy(alpha = 0.24f),
                0.55f to emeraldMid.copy(alpha = 0.08f),
                1.00f to Color.Transparent
            ),
            center = Offset(w * 0.24f, h * 0.28f),
            radius = w * 0.52f
        )
    )

    // 2. Ultra-fine horizontal satin brushed hairlines across left 52%
    val leftZoneEnd = w * 0.52f
    if (!isMini) {
        val brushLines = 36
        val stepY = h / brushLines
        for (i in 0 until brushLines) {
            val y = i * stepY + (i % 3) * 0.5f
            val alpha = if (i % 2 == 0) 0.032f else 0.020f
            drawLine(
                color = if (i % 2 == 0) Color.White.copy(alpha = alpha) else ribShadow.copy(alpha = alpha * 3f),
                start = Offset(0f, y),
                end = Offset(leftZoneEnd, y),
                strokeWidth = 0.7f
            )
        }
    }

    // 3. Right 48%-100%: 12 vertical architectural fluted ribs
    val fluteStartX = w * 0.48f
    val fluteSpan = w - fluteStartX
    val ribCount = if (isMini) 10 else 12
    val ribWidth = fluteSpan / ribCount

    for (i in 0 until ribCount) {
        val rx = fluteStartX + i * ribWidth
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to ribShadow,
                    0.18f to emeraldDeep,
                    0.44f to ribHighlight,
                    0.56f to ribCrest.copy(alpha = 0.92f),
                    0.76f to emeraldMid,
                    1.00f to ribShadow
                ),
                startX = rx,
                endX = rx + ribWidth
            ),
            topLeft = Offset(rx, 0f),
            size = Size(ribWidth + 0.6f, h)
        )
    }

    // Architectural vertical lighting falloff over the fluted ribs
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to ribCrest.copy(alpha = 0.16f),
                0.28f to Color.Transparent,
                0.76f to ribShadow.copy(alpha = 0.22f),
                1.00f to ribShadow.copy(alpha = 0.40f)
            )
        ),
        topLeft = Offset(fluteStartX, 0f),
        size = Size(fluteSpan, h)
    )

    // Subtle crisp architectural step seam separating satin zone and fluted ribs
    drawLine(
        color = ribShadow.copy(alpha = 0.65f),
        start = Offset(fluteStartX, 0f),
        end = Offset(fluteStartX, h),
        strokeWidth = if (isMini) 1.0f else 1.4f
    )
    drawLine(
        color = ribHighlight.copy(alpha = 0.55f),
        start = Offset(fluteStartX + (if (isMini) 1.0f else 1.4f), 0f),
        end = Offset(fluteStartX + (if (isMini) 1.0f else 1.4f), h),
        strokeWidth = if (isMini) 0.7f else 0.9f
    )
}

/**
 * 4. Burgundy Kintsugi (Saffiano & Gold Seam)
 * - Base: Deep oxblood/burgundy #4A1520 -> #330D15 with fine cross-hatch Saffiano micro-grain.
 * - Accent: Single branching Kintsugi fracture seam crossing top-right/center toward bottom-left.
 * - When [customColor] is set, tints the leather body dynamically while keeping the seam vivid
 *   (automatically shifting to cool platinum if [customColor] itself is warm gold).
 */
internal fun DrawScope.drawBurgundyKintsugiPattern(
    pathA: Path,
    pathB: Path,
    isMini: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height
    val strokeScale = (h / 180.dp.toPx()).coerceIn(0.45f, 1.35f)

    val oxbloodLight: Color
    val oxbloodMid: Color
    val oxbloodDeep: Color
    val oxbloodVignette: Color
    val sheenTint: Color
    val grainHighlight: Color
    val goldDark: Color
    val goldMid: Color
    val goldBright: Color
    val goldSpecular: Color

    if (customColor != null) {
        val (ch, cs, _) = customColor.toHsl()
        val sat = cs.coerceIn(0f, 0.88f)
        oxbloodVignette = hslToColor(ch, sat * 0.76f, 0.085f)
        oxbloodDeep = hslToColor(ch, sat * 0.74f, 0.135f)
        oxbloodMid = hslToColor(ch, sat * 0.72f, 0.175f)
        oxbloodLight = hslToColor(ch, sat * 0.70f, 0.215f)
        sheenTint = hslToColor(ch, sat * 0.68f, 0.295f)
        grainHighlight = hslToColor(ch, sat * 0.58f, 0.365f)

        val isWarmGoldHue = cs > 0.35f && ch in 30f..64f
        if (isWarmGoldHue) {
            // Cool platinum-silver seam preserves high luxury contrast against gold/amber leather
            goldDark = Color(0xFF94A3B8)
            goldMid = Color(0xFFCBD5E1)
            goldBright = Color(0xFFF1F5F9)
            goldSpecular = Color(0xFFFFFFFF)
        } else {
            goldDark = Color(0xFF9E7322)
            goldMid = Color(0xFFC89B3C)
            goldBright = Color(0xFFF3D57E)
            goldSpecular = Color(0xFFFFF3C6)
        }
    } else {
        oxbloodLight = Color(0xFF4A1520)
        oxbloodMid = Color(0xFF41121C)
        oxbloodDeep = Color(0xFF330D15)
        oxbloodVignette = Color(0xFF21070C)
        sheenTint = Color(0xFF67202F)
        grainHighlight = Color(0xFF7D2E3F)
        goldDark = Color(0xFF9E7322)
        goldMid = Color(0xFFC89B3C)
        goldBright = Color(0xFFF3D57E)
        goldSpecular = Color(0xFFFFF3C6)
    }

    // 1. Deep metallic leather base
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to oxbloodLight,
                0.48f to oxbloodMid,
                1.00f to oxbloodDeep
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )

    // Warm leather radial sheen + subtle perimeter vignette
    drawRect(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to sheenTint.copy(alpha = 0.28f),
                0.52f to Color.Transparent,
                1.00f to oxbloodVignette.copy(alpha = 0.52f)
            ),
            center = Offset(w * 0.36f, h * 0.32f),
            radius = w * 0.78f
        )
    )

    // 2. Fine cross-hatch Saffiano micro-grain
    val grainSpacing = if (isMini) 5.5f else (6.2f * strokeScale).coerceIn(4.5f, 8.0f)
    val grainDark = oxbloodVignette.copy(alpha = if (isMini) 0.22f else 0.30f)
    val grainLight = grainHighlight.copy(alpha = if (isMini) 0.14f else 0.18f)
    val grainStroke = if (isMini) 0.55f else 0.65f
    val totalSpan = w + h

    var d = -h
    var idx = 0
    while (d < totalSpan) {
        val color = if (idx % 2 == 0) grainDark else grainLight
        drawLine(
            color = color,
            start = Offset(d, 0f),
            end = Offset(d + h, h),
            strokeWidth = grainStroke
        )
        drawLine(
            color = if (idx % 2 == 0) grainLight else grainDark,
            start = Offset(d + h, 0f),
            end = Offset(d, h),
            strokeWidth = grainStroke
        )
        d += grainSpacing
        idx++
    }

    // 3. Single branching Kintsugi fracture seam crossing top-right/center toward bottom-left
    val seamBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to goldMid,
            0.26f to goldBright,
            0.52f to goldDark,
            0.78f to goldBright,
            1.00f to goldMid
        ),
        start = Offset(w * 0.82f, 0f),
        end = Offset(w * 0.30f, h)
    )

    pathA.reset()
    pathA.moveTo(w * 0.84f, -h * 0.02f)
    pathA.lineTo(w * 0.77f, h * 0.14f)
    pathA.lineTo(w * 0.72f, h * 0.26f)
    pathA.lineTo(w * 0.64f, h * 0.37f)
    pathA.lineTo(w * 0.60f, h * 0.52f)
    pathA.lineTo(w * 0.51f, h * 0.64f)
    pathA.lineTo(w * 0.45f, h * 0.78f)
    pathA.lineTo(w * 0.37f, h * 0.88f)
    pathA.lineTo(w * 0.31f, h * 1.02f)

    pathB.reset()
    pathB.moveTo(w * 0.72f, h * 0.26f)
    pathB.lineTo(w * 0.81f, h * 0.31f)
    pathB.lineTo(w * 0.90f, h * 0.30f)
    pathB.lineTo(w * 1.02f, h * 0.38f)
    pathB.moveTo(w * 0.51f, h * 0.64f)
    pathB.lineTo(w * 0.59f, h * 0.73f)
    pathB.lineTo(w * 0.66f, h * 0.86f)
    pathB.lineTo(w * 0.74f, h * 1.02f)
    pathB.moveTo(w * 0.64f, h * 0.37f)
    pathB.lineTo(w * 0.57f, h * 0.34f)
    pathB.lineTo(w * 0.52f, h * 0.38f)

    val primaryW = if (isMini) 1.75f else (1.85f * strokeScale).coerceIn(1.4f, 2.5f)
    val branchW = if (isMini) 0.95f else (0.98f * strokeScale).coerceIn(0.75f, 1.35f)

    // Soft warm glow passes
    drawPath(
        path = pathA,
        color = goldMid.copy(alpha = 0.24f),
        style = Stroke(width = primaryW * 3.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = pathB,
        color = goldMid.copy(alpha = 0.16f),
        style = Stroke(width = branchW * 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = pathA,
        color = goldBright.copy(alpha = 0.34f),
        style = Stroke(width = primaryW * 1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Recessed micro-shadow edge beside main crack for physical gold-inlay depth
    drawLine(
        color = oxbloodVignette.copy(alpha = 0.55f),
        start = Offset(w * 0.84f + 1f, -h * 0.02f + 1f),
        end = Offset(w * 0.77f + 1f, h * 0.14f + 1f),
        strokeWidth = primaryW
    )

    // Primary and secondary metallic seams
    drawPath(
        path = pathB,
        brush = seamBrush,
        style = Stroke(width = branchW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = pathA,
        brush = seamBrush,
        style = Stroke(width = primaryW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Fine specular highlight core along main fracture
    drawPath(
        path = pathA,
        color = goldSpecular.copy(alpha = 0.72f),
        style = Stroke(width = (primaryW * 0.36f).coerceAtLeast(0.55f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * 5. Navy Chevron (Concentric Linear Chevron)
 * - Base: Deep midnight navy #0B1324 -> #13203A.
 * - Left 48%: Clean dark text zone.
 * - Right 52%-100%: Inward-pointing concentric chevron bundle (8 strokes).
 * - When [customColor] is set, tints the dark metallic field and chevron strokes dynamically.
 */
internal fun DrawScope.drawNavyChevronPattern(
    pathA: Path,
    isMini: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height
    val strokeScale = (h / 180.dp.toPx()).coerceIn(0.45f, 1.35f)

    val navyDeep: Color
    val navyMid: Color
    val navyTail: Color
    val blueStart: Color
    val bluePeak: Color
    val blueEnd: Color

    if (customColor != null) {
        val (ch, cs, _) = customColor.toHsl()
        val sat = cs.coerceIn(0f, 0.92f)
        navyDeep = hslToColor(ch, sat * 0.68f, 0.088f)
        navyMid = hslToColor(ch, sat * 0.66f, 0.148f)
        navyTail = hslToColor(ch, sat * 0.66f, 0.118f)
        blueStart = hslToColor(ch, (sat * 0.92f).coerceAtLeast(0.18f), 0.50f)
        bluePeak = hslToColor(ch, (sat * 0.96f).coerceAtLeast(0.16f), 0.68f)
        blueEnd = hslToColor(ch, (sat * 0.85f).coerceAtLeast(0.18f), 0.44f)
    } else {
        navyDeep = Color(0xFF0B1324)
        navyMid = Color(0xFF13203A)
        navyTail = Color(0xFF0E1A30)
        blueStart = Color(0xFF2D6CDF)
        bluePeak = Color(0xFF63B3ED)
        blueEnd = Color(0xFF2B6CB0)
    }

    // 1. Deep metallic base
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to navyDeep,
                0.50f to navyMid,
                1.00f to navyTail
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )

    // Ambient radial glow nestled behind the chevron bundle
    drawRect(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to blueStart.copy(alpha = 0.24f),
                0.48f to blueEnd.copy(alpha = 0.09f),
                1.00f to Color.Transparent
            ),
            center = Offset(w * 0.78f, h * 0.50f),
            radius = w * 0.44f
        )
    )

    // 2. Right 52%-100%: 8 concentric inward-pointing chevron strokes
    val clipStartX = w * 0.52f
    clipRect(left = clipStartX, top = 0f, right = w, bottom = h) {
        val chevronCount = if (isMini) 6 else 8
        val apexStart = w * 0.545f
        val gap = (w * 0.43f) / chevronCount
        val armSpreadX = h * 0.58f
        val baseStroke = if (isMini) 1.35f else (1.55f * strokeScale).coerceIn(1.2f, 2.0f)

        val chevronBrush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to blueStart,
                0.50f to bluePeak,
                1.00f to blueEnd
            ),
            start = Offset(w * 0.55f, 0f),
            end = Offset(w * 0.98f, h)
        )

        for (i in 0 until chevronCount) {
            val tipX = apexStart + i * gap
            val midY = h * 0.50f
            val distNorm = i.toFloat() / (chevronCount - 1).coerceAtLeast(1)
            val alpha = (0.46f + 0.50f * (1f - abs(distNorm - 0.36f) * 1.15f))
                .coerceIn(0.32f, 0.94f)
            val strokeW = baseStroke * (0.85f + 0.25f * (1f - distNorm * 0.4f))

            pathA.reset()
            pathA.moveTo(tipX + armSpreadX, -h * 0.08f)
            pathA.lineTo(tipX, midY)
            pathA.lineTo(tipX + armSpreadX, h * 1.08f)

            drawPath(
                path = pathA,
                color = bluePeak.copy(alpha = alpha * 0.14f),
                style = Stroke(width = strokeW * 3.0f, cap = StrokeCap.Round, join = StrokeJoin.Miter)
            )
            drawPath(
                path = pathA,
                brush = chevronBrush,
                alpha = alpha,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Miter)
            )
        }
    }
}

/**
 * 6. Bi-Tonal Angle (Double Angle Split)
 * - Base: Left/main matte charcoal #181A1F with subtle diagonal sheen.
 * - Split geometry: Primary angled plane starting at x = 58% top / 46% bottom,
 *   plus secondary overlapping angled deeper facet at x = 72% top / 54% bottom
 *   with crisp 1px edge highlight.
 * - When [customColor] is set, maps the primary angled plane to [customColor], the secondary
 *   facet to a darker tonal sibling, and keeps the charcoal base balanced for text legibility.
 */
internal fun DrawScope.drawBiTonalAnglePattern(
    pathA: Path,
    pathB: Path,
    isMini: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height

    val charcoalTop: Color
    val charcoalMain: Color
    val charcoalDeep: Color
    val primaryTop: Color
    val primaryMid: Color
    val primaryBot: Color
    val facetTop: Color
    val facetMid: Color
    val facetBot: Color
    val bevelShadow: Color
    val edgeHighlight1Top: Color
    val edgeHighlight1Mid: Color
    val edgeHighlight1Bot: Color
    val edgeHighlight2Top: Color
    val edgeHighlight2Mid: Color
    val edgeHighlight2Bot: Color

    if (customColor != null) {
        val (ch, cs, cl) = customColor.toHsl()
        val sat = cs.coerceIn(0f, 0.90f)
        val planeLum = cl.coerceIn(0.32f, 0.56f)

        charcoalTop = hslToColor(ch, sat * 0.22f, 0.145f)
        charcoalMain = hslToColor(ch, sat * 0.20f, 0.110f)
        charcoalDeep = hslToColor(ch, sat * 0.18f, 0.075f)

        primaryTop = hslToColor(ch, sat, (planeLum + 0.07f).coerceAtMost(0.66f))
        primaryMid = hslToColor(ch, sat, planeLum)
        primaryBot = hslToColor(ch, sat, (planeLum - 0.06f).coerceAtLeast(0.24f))

        val siblingHue = (ch + 8f) % 360f
        facetTop = hslToColor(siblingHue, (sat * 1.04f).coerceAtMost(0.94f), (planeLum - 0.11f).coerceAtLeast(0.18f))
        facetMid = hslToColor(siblingHue, (sat * 1.02f).coerceAtMost(0.92f), (planeLum - 0.06f).coerceAtLeast(0.21f))
        facetBot = hslToColor(siblingHue, (sat * 1.06f).coerceAtMost(0.95f), (planeLum - 0.18f).coerceAtLeast(0.14f))

        bevelShadow = hslToColor(siblingHue, sat * 0.72f, 0.10f)

        edgeHighlight1Top = hslToColor(ch, (sat * 0.55f).coerceAtMost(0.65f), 0.80f)
        edgeHighlight1Mid = hslToColor(ch, (sat * 0.65f).coerceAtMost(0.75f), 0.72f)
        edgeHighlight1Bot = hslToColor(ch, (sat * 0.60f).coerceAtMost(0.70f), 0.68f)

        edgeHighlight2Top = hslToColor(siblingHue, (sat * 0.35f).coerceAtMost(0.45f), 0.91f)
        edgeHighlight2Mid = hslToColor(siblingHue, (sat * 0.48f).coerceAtMost(0.55f), 0.82f)
        edgeHighlight2Bot = hslToColor(siblingHue, (sat * 0.48f).coerceAtMost(0.55f), 0.74f)
    } else {
        charcoalTop = Color(0xFF20232A)
        charcoalMain = Color(0xFF181A1F)
        charcoalDeep = Color(0xFF111317)
        primaryTop = Color(0xFFF04A4A)
        primaryMid = Color(0xFFE63F41)
        primaryBot = Color(0xFFD9383A)
        facetTop = Color(0xFFBC212B)
        facetMid = Color(0xFFD12D35)
        facetBot = Color(0xFF9F1B25)
        bevelShadow = Color(0xFF6B0F17)
        edgeHighlight1Top = Color(0xFFFFA3A3)
        edgeHighlight1Mid = Color(0xFFFF7A7A)
        edgeHighlight1Bot = Color(0xFFFF8F8F)
        edgeHighlight2Top = Color(0xFFFFD8D8)
        edgeHighlight2Mid = Color(0xFFFFB2B2)
        edgeHighlight2Bot = Color(0xFFFF9898)
    }

    // 1. Matte charcoal left/main surface
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to charcoalTop,
                0.45f to charcoalMain,
                1.00f to charcoalDeep
            ),
            start = Offset(0f, 0f),
            end = Offset(w * 0.72f, h)
        )
    )

    // Subtle diagonal satin sheen over charcoal left surface
    pathA.reset()
    pathA.moveTo(w * 0.08f, 0f)
    pathA.lineTo(w * 0.36f, 0f)
    pathA.lineTo(w * 0.14f, h)
    pathA.lineTo(-w * 0.08f, h)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            0.00f to Color.White.copy(alpha = 0.055f),
            0.55f to Color.White.copy(alpha = 0.02f),
            1.00f to Color.Transparent,
            start = Offset(w * 0.22f, 0f),
            end = Offset(w * 0.04f, h)
        )
    )

    // 2. Soft recessed seam shadow cast by the primary angled plane onto charcoal
    val p1TopX = w * 0.58f
    val p1BotX = w * 0.46f
    pathA.reset()
    pathA.moveTo(p1TopX - (if (isMini) 3f else 7f), 0f)
    pathA.lineTo(p1TopX, 0f)
    pathA.lineTo(p1BotX, h)
    pathA.lineTo(p1BotX - (if (isMini) 3f else 7f), h)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.horizontalGradient(
            0.00f to Color.Transparent,
            1.00f to Color.Black.copy(alpha = 0.46f),
            startX = p1BotX - (if (isMini) 3f else 7f),
            endX = p1TopX
        )
    )

    // 3. Primary angled plane (x = 58% top -> 46% bottom)
    pathA.reset()
    pathA.moveTo(p1TopX, 0f)
    pathA.lineTo(w + 1f, 0f)
    pathA.lineTo(w + 1f, h + 1f)
    pathA.lineTo(p1BotX, h + 1f)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to primaryTop,
                0.56f to primaryMid,
                1.00f to primaryBot
            ),
            start = Offset(p1TopX, 0f),
            end = Offset(w, h)
        )
    )

    // Crisp 1px edge highlight on primary seam
    drawLine(
        brush = Brush.verticalGradient(
            0.00f to edgeHighlight1Top.copy(alpha = 0.62f),
            0.50f to edgeHighlight1Mid.copy(alpha = 0.45f),
            1.00f to edgeHighlight1Bot.copy(alpha = 0.28f)
        ),
        start = Offset(p1TopX, 0f),
        end = Offset(p1BotX, h),
        strokeWidth = if (isMini) 0.9f else 1.15f
    )

    // 4. Secondary overlapping angled deeper facet (x = 72% top -> 54% bottom)
    val p2TopX = w * 0.72f
    val p2BotX = w * 0.54f
    pathB.reset()
    pathB.moveTo(p2TopX, 0f)
    pathB.lineTo(w + 1f, 0f)
    pathB.lineTo(w + 1f, h + 1f)
    pathB.lineTo(p2BotX, h + 1f)
    pathB.close()
    drawPath(
        path = pathB,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to facetTop.copy(alpha = 0.80f),
                0.48f to facetMid.copy(alpha = 0.74f),
                1.00f to facetBot.copy(alpha = 0.90f)
            ),
            start = Offset(p2TopX, 0f),
            end = Offset(w, h)
        )
    )

    // Soft bevel shadow just left of secondary overlapping edge
    drawLine(
        color = bevelShadow.copy(alpha = 0.36f),
        start = Offset(p2TopX - 1.4f, 0f),
        end = Offset(p2BotX - 1.4f, h),
        strokeWidth = if (isMini) 1.6f else 2.6f
    )

    // Crisp 1px specular edge highlight on secondary facet
    drawLine(
        brush = Brush.verticalGradient(
            0.00f to edgeHighlight2Top.copy(alpha = 0.68f),
            0.48f to edgeHighlight2Mid.copy(alpha = 0.42f),
            1.00f to edgeHighlight2Bot.copy(alpha = 0.22f)
        ),
        start = Offset(p2TopX, 0f),
        end = Offset(p2BotX, h),
        strokeWidth = if (isMini) 0.9f else 1.1f
    )

    // Subtle lower-left legibility vignette so white balances always pop
    drawRect(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to charcoalDeep.copy(alpha = 0.34f),
                0.62f to Color.Transparent
            ),
            center = Offset(w * 0.24f, h * 0.62f),
            radius = w * 0.52f
        )
    )
}

/**
 * 7. Crossed Split (Diagonal Dual-Panel Cut)
 * - Left/primary zone: Deep matte charcoal/obsidian gradient (#181A1F to #2B2F36) keeping
 *   account title, balance, and metadata razor-sharp and high-contrast.
 * - Right/secondary crossed zone: Primary angled panel cut diagonally from top-right-mid to
 *   bottom-mid, intersected by a counter-angled overlapping fold panel with subtle recessed
 *   edge shadows, specular seam glow, and a faint secondary diagonal fold line.
 * - Derives right-panel tones dynamically from [customColor]; when unset, falls back to the
 *   active [accountType]'s finalized default palette (Bank: Royal Indigo, Credit: Slate,
 *   Cash: Emerald Green, MFS: Pink/Magenta).
 */
internal fun DrawScope.drawCrossedSplitPattern(
    pathA: Path,
    pathB: Path,
    isMini: Boolean,
    accountType: AccountType,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height

    val accentColor = customColor ?: when (accountType) {
        AccountType.BANK -> Color(0xFF2E3FA8)
        AccountType.CREDIT_CARD -> Color(0xFF475569)
        AccountType.CASH -> Color(0xFF10B981)
        AccountType.MFS -> Color(0xFFDB2777)
        AccountType.OTHER -> Color(0xFF2E3FA8)
    }

    val (ah, asat, alum) = accentColor.toHsl()
    val sat = asat.coerceIn(0.06f, 0.90f)
    val midLum = alum.coerceIn(0.28f, 0.54f)

    // Deep matte charcoal/obsidian base (#181A1F to #2B2F36) for high-contrast left text zone
    val charcoalHighlight = Color(0xFF2B2F36)
    val charcoalMid = Color(0xFF1F2329)
    val charcoalDeep = Color(0xFF181A1F)

    // Primary angled right panel tonal stops
    val panelTop = hslToColor(ah, (sat * 0.95f).coerceAtMost(0.92f), (midLum + 0.11f).coerceAtMost(0.68f))
    val panelMid = hslToColor(ah, sat, midLum)
    val panelBot = hslToColor((ah + 6f) % 360f, (sat * 1.05f).coerceAtMost(0.94f), (midLum - 0.11f).coerceAtLeast(0.16f))

    // Counter-angled overlapping crossed wing (slightly deeper sibling hue)
    val crossHue = (ah + 10f) % 360f
    val crossTop = hslToColor(crossHue, (sat * 0.96f).coerceAtMost(0.92f), (midLum - 0.04f).coerceAtLeast(0.18f))
    val crossMid = hslToColor(crossHue, (sat * 1.04f).coerceAtMost(0.94f), (midLum - 0.10f).coerceAtLeast(0.15f))
    val crossBot = hslToColor(crossHue, (sat * 1.08f).coerceAtMost(0.96f), (midLum - 0.19f).coerceAtLeast(0.10f))

    // Subtle lower-right crossed base facet
    val wingBotTop = hslToColor(ah, (sat * 0.88f).coerceAtMost(0.86f), (midLum + 0.03f).coerceAtMost(0.58f))
    val wingBotEnd = hslToColor(crossHue, (sat * 1.06f).coerceAtMost(0.94f), (midLum - 0.16f).coerceAtLeast(0.12f))

    // Seam glow and specular edge highlights
    val seamGlow = hslToColor(ah, (sat * 0.65f).coerceAtMost(0.72f), 0.78f)
    val seamEdgeBright = hslToColor(crossHue, (sat * 0.42f).coerceAtMost(0.52f), 0.90f)
    val foldLineInk = hslToColor(ah, (sat * 0.35f).coerceAtMost(0.45f), 0.82f)

    // 1. Left/primary deep matte charcoal/obsidian gradient
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to charcoalHighlight,
                0.48f to charcoalMid,
                1.00f to charcoalDeep
            ),
            start = Offset(0f, 0f),
            end = Offset(w * 0.74f, h)
        )
    )

    // Subtle satin sheen across left matte charcoal surface
    pathA.reset()
    pathA.moveTo(w * 0.06f, 0f)
    pathA.lineTo(w * 0.34f, 0f)
    pathA.lineTo(w * 0.14f, h)
    pathA.lineTo(-w * 0.06f, h)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            0.00f to Color.White.copy(alpha = 0.055f),
            0.55f to Color.White.copy(alpha = 0.018f),
            1.00f to Color.Transparent,
            start = Offset(w * 0.20f, 0f),
            end = Offset(w * 0.05f, h)
        )
    )

    // Primary diagonal cut coordinates (keeps left text zone 0..44% cleanly charcoal)
    val p1TopX = w * 0.66f
    val p1BotX = w * 0.44f

    // Faint secondary diagonal fold line parallel to primary cut over the charcoal side
    val foldOffset = w * 0.058f
    drawLine(
        brush = Brush.verticalGradient(
            0.00f to foldLineInk.copy(alpha = 0.22f),
            0.48f to foldLineInk.copy(alpha = 0.11f),
            1.00f to foldLineInk.copy(alpha = 0.04f)
        ),
        start = Offset(p1TopX - foldOffset, 0f),
        end = Offset(p1BotX - foldOffset, h),
        strokeWidth = if (isMini) 0.7f else 1.0f
    )

    // Soft cast shadow on charcoal just left of the primary overlapping panel edge
    val shadowWidth = if (isMini) 5f else 12f
    pathA.reset()
    pathA.moveTo(p1TopX - shadowWidth, 0f)
    pathA.lineTo(p1TopX, 0f)
    pathA.lineTo(p1BotX, h)
    pathA.lineTo(p1BotX - shadowWidth, h)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            0.00f to Color.Transparent,
            1.00f to Color.Black.copy(alpha = 0.56f),
            start = Offset(p1BotX - shadowWidth, h * 0.5f),
            end = Offset(p1TopX, h * 0.5f)
        )
    )

    // 2. Primary angled right panel
    pathA.reset()
    pathA.moveTo(p1TopX, 0f)
    pathA.lineTo(w + 1f, 0f)
    pathA.lineTo(w + 1f, h + 1f)
    pathA.lineTo(p1BotX, h + 1f)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to panelTop,
                0.48f to panelMid,
                1.00f to panelBot
            ),
            start = Offset(p1TopX, 0f),
            end = Offset(w, h)
        )
    )

    // Subtle sheen band sweeping diagonally inside primary panel
    drawLine(
        brush = Brush.verticalGradient(
            0.00f to seamGlow.copy(alpha = 0.24f),
            0.45f to seamGlow.copy(alpha = 0.14f),
            1.00f to seamGlow.copy(alpha = 0.06f)
        ),
        start = Offset(p1TopX + (if (isMini) 1.2f else 2.2f), 0f),
        end = Offset(p1BotX + (if (isMini) 1.2f else 2.2f), h),
        strokeWidth = if (isMini) 2.2f else 4.5f
    )

    // 3. Lower-right counter-angled overlapping fold (forms crisp crossed bottom wedge)
    val lCrossStart = Offset(p1BotX, h + 1f)
    val lCrossEnd = Offset(w + 1f, h * 0.30f)
    pathB.reset()
    pathB.moveTo(lCrossStart.x, lCrossStart.y)
    pathB.lineTo(lCrossEnd.x, lCrossEnd.y)
    pathB.lineTo(w + 1f, h + 1f)
    pathB.close()
    drawPath(
        path = pathB,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to wingBotTop.copy(alpha = 0.42f),
                0.55f to crossMid.copy(alpha = 0.62f),
                1.00f to wingBotEnd.copy(alpha = 0.88f)
            ),
            start = Offset(w * 0.56f, h * 0.72f),
            end = Offset(w, h)
        )
    )

    // 4. Upper-right counter-angled crossed panel (intersects primary seam near upper-right third)
    val uCrossTopX = w * 0.52f
    val uCrossRightY = h * 0.78f
    pathB.reset()
    pathB.moveTo(uCrossTopX, 0f)
    pathB.lineTo(w + 1f, 0f)
    pathB.lineTo(w + 1f, uCrossRightY)
    pathB.close()

    // Soft bevel shadow just beneath the upper-right crossed edge
    drawLine(
        color = Color.Black.copy(alpha = 0.28f),
        start = Offset(uCrossTopX - 1f, 1.5f),
        end = Offset(w, uCrossRightY + (if (isMini) 1.5f else 2.8f)),
        strokeWidth = if (isMini) 2.0f else 4.2f
    )
    drawPath(
        path = pathB,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to crossTop.copy(alpha = 0.82f),
                0.52f to crossMid.copy(alpha = 0.74f),
                1.00f to crossBot.copy(alpha = 0.90f)
            ),
            start = Offset(uCrossTopX, 0f),
            end = Offset(w, uCrossRightY)
        )
    )

    // Crisp specular seam highlight along upper-right crossed cut
    drawLine(
        brush = Brush.linearGradient(
            0.00f to seamEdgeBright.copy(alpha = 0.62f),
            0.55f to seamGlow.copy(alpha = 0.38f),
            1.00f to Color.White.copy(alpha = 0.14f),
            start = Offset(uCrossTopX, 0f),
            end = Offset(w, uCrossRightY)
        ),
        start = Offset(uCrossTopX, 0f),
        end = Offset(w, uCrossRightY),
        strokeWidth = if (isMini) 0.85f else 1.25f
    )

    // Crisp hairline edge highlight along lower-right counter-diagonal fold
    drawLine(
        brush = Brush.linearGradient(
            0.00f to seamGlow.copy(alpha = 0.16f),
            0.50f to seamEdgeBright.copy(alpha = 0.42f),
            1.00f to seamGlow.copy(alpha = 0.24f),
            start = lCrossStart,
            end = lCrossEnd
        ),
        start = lCrossStart,
        end = lCrossEnd,
        strokeWidth = if (isMini) 0.75f else 1.05f
    )

    // Crisp primary seam highlight dividing matte charcoal from crossed colored zone
    drawLine(
        brush = Brush.verticalGradient(
            0.00f to seamEdgeBright.copy(alpha = 0.74f),
            0.46f to seamGlow.copy(alpha = 0.50f),
            1.00f to seamEdgeBright.copy(alpha = 0.34f)
        ),
        start = Offset(p1TopX, 0f),
        end = Offset(p1BotX, h),
        strokeWidth = if (isMini) 0.95f else 1.35f
    )

    // Faint secondary diagonal highlight across the upper-right panel for architectural depth
    drawLine(
        brush = Brush.linearGradient(
            0.00f to Color.White.copy(alpha = 0.18f),
            0.60f to Color.White.copy(alpha = 0.06f),
            1.00f to Color.Transparent,
            start = Offset(w * 0.74f, 0f),
            end = Offset(w, h * 0.42f)
        ),
        start = Offset(w * 0.74f, 0f),
        end = Offset(w, h * 0.42f),
        strokeWidth = if (isMini) 0.65f else 0.95f
    )

    // Subtle lower-left matte vignette ensuring high-contrast balance typography
    drawRect(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to charcoalDeep.copy(alpha = 0.44f),
                0.60f to Color.Transparent
            ),
            center = Offset(w * 0.22f, h * 0.64f),
            radius = w * 0.50f
        )
    )
}

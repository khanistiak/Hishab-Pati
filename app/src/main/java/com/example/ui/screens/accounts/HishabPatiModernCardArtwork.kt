package com.example.ui.screens.accounts

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp

/**
 * Neon Prism ("Dark slate with cyan & violet beams"):
 * Deep dark slate card veil with delicate crossing cyan and violet light beams along
 * the right side, leaving a calm, spacious left/center zone for balances and labels.
 */
internal fun DrawScope.drawNeonPrismPattern(
    pathA: Path,
    pathB: Path,
    isMini: Boolean,
    useDarkAccentInk: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height
    val scale = (h / 180.dp.toPx()).coerceIn(0.32f, 1.25f)
    // Preserve signature Neon Prism vivid cyan & violet/magenta beams over a deep backdrop
    // regardless of category base tint so it never flattens into monochrome.
    val slateMid = Color(0xFF0F172A)
    val slateDeep = Color(0xFF070B14)
    val cyanNeon = if (useDarkAccentInk) Color(0xFF0284C7) else Color(0xFF22D3EE)
    val violetNeon = if (useDarkAccentInk) Color(0xFF7C3AED) else Color(0xFFD946EF)
    val indigoBeam = if (useDarkAccentInk) Color(0xFF6366F1) else Color(0xFFA78BFA)
    val boost = if (isMini) 1.24f else 1.0f

    // 1. Deep dark slate backdrop veil anchored on the right half for vivid prism contrast
    drawRect(
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.30f to Color.Transparent,
                0.60f to slateMid.copy(alpha = if (useDarkAccentInk) 0.08f else 0.44f),
                1.00f to slateDeep.copy(alpha = if (useDarkAccentInk) 0.14f else 0.68f)
            )
        )
    )

    // 2. First translucent cyan light beam sweeping diagonally top-right -> lower-center-right
    pathA.reset()
    pathA.moveTo(w * 0.84f, 0f)
    pathA.lineTo(w * 1.02f, 0f)
    pathA.lineTo(w * 0.70f, h)
    pathA.lineTo(w * 0.54f, h)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.35f to cyanNeon.copy(alpha = (0.30f * boost).coerceAtMost(0.42f)),
                0.70f to cyanNeon.copy(alpha = (0.20f * boost).coerceAtMost(0.30f)),
                1.00f to Color.Transparent
            ),
            start = Offset(w * 0.94f, 0f),
            end = Offset(w * 0.58f, h)
        )
    )

    // 3. Crossing violet/magenta light beam sweeping upper-center-right -> bottom-right
    pathB.reset()
    pathB.moveTo(w * 0.58f, 0f)
    pathB.lineTo(w * 0.72f, 0f)
    pathB.lineTo(w * 1.02f, h * 0.86f)
    pathB.lineTo(w * 0.90f, h)
    pathB.close()
    drawPath(
        path = pathB,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.40f to violetNeon.copy(alpha = (0.32f * boost).coerceAtMost(0.44f)),
                0.75f to indigoBeam.copy(alpha = (0.20f * boost).coerceAtMost(0.30f)),
                1.00f to Color.Transparent
            ),
            start = Offset(w * 0.62f, 0f),
            end = Offset(w * 0.98f, h * 0.92f)
        )
    )

    // 4. Crisp crossing beam hairline cores + vibrant intersection prism glow
    val beamStroke = (1.25.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.72.dp.toPx() else 0.82.dp.toPx())
    val hairStroke = (0.76.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.46.dp.toPx() else 0.54.dp.toPx())

    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                cyanNeon.copy(alpha = (0.82f * boost).coerceAtMost(0.95f)),
                Color.White.copy(alpha = if (useDarkAccentInk) 0.28f else 0.62f),
                Color.Transparent
            ),
            start = Offset(w * 0.92f, 0f),
            end = Offset(w * 0.61f, h)
        ),
        start = Offset(w * 0.92f, 0f),
        end = Offset(w * 0.61f, h),
        strokeWidth = beamStroke,
        cap = StrokeCap.Round
    )

    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                violetNeon.copy(alpha = (0.80f * boost).coerceAtMost(0.94f)),
                cyanNeon.copy(alpha = 0.48f),
                Color.Transparent
            ),
            start = Offset(w * 0.65f, 0f),
            end = Offset(w * 0.98f, h * 0.92f)
        ),
        start = Offset(w * 0.65f, 0f),
        end = Offset(w * 0.98f, h * 0.92f),
        strokeWidth = beamStroke,
        cap = StrokeCap.Round
    )

    if (!isMini) {
        // Delicate secondary parallel beam edge
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    cyanNeon.copy(alpha = 0.46f),
                    Color.Transparent
                ),
                start = Offset(w * 0.84f, 0f),
                end = Offset(w * 0.54f, h)
            ),
            start = Offset(w * 0.84f, 0f),
            end = Offset(w * 0.54f, h),
            strokeWidth = hairStroke,
            cap = StrokeCap.Round
        )

        // Crisp intersection prism light node
        val crossNode = Offset(w * 0.78f, h * 0.42f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (useDarkAccentInk) 0.22f else 0.44f),
                    cyanNeon.copy(alpha = 0.34f),
                    violetNeon.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = crossNode,
                radius = h * 0.18f
            ),
            radius = h * 0.18f,
            center = crossNode
        )
    }
}

/**
 * Terracotta Wave ("Warm coral-terracotta layered waves"):
 * Warm coral-terracotta layered smooth wave bands with subtle depth shading while keeping
 * foreground typography and icons crisp and legible.
 */
internal fun DrawScope.drawTerracottaWavePattern(
    pathA: Path,
    pathB: Path,
    isMini: Boolean,
    useDarkAccentInk: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height
    val scale = (h / 180.dp.toPx()).coerceIn(0.32f, 1.25f)
    // Preserve signature Terracotta Wave warm coral/terracotta layered bands
    // regardless of category base tint so it never flattens into monochrome.
    val coralLight = if (useDarkAccentInk) Color(0xFFEA580C) else Color(0xFFFDBA74)
    val coralMid = Color(0xFFFB7185)
    val terracottaWash = Color(0xFFEA580C)
    val clayDeep = Color(0xFF9A3412)
    val alphaScale = if (useDarkAccentInk) 0.62f else 1.0f
    val boost = if (isMini) 1.18f else 1.0f
    val rimStroke = (1.05.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.62.dp.toPx() else 0.72.dp.toPx())

    // 1. Gentle warm terracotta right-side atmospheric wash
    drawRect(
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.34f to terracottaWash.copy(alpha = 0.10f * alphaScale),
                0.70f to terracottaWash.copy(alpha = 0.28f * alphaScale),
                1.00f to clayDeep.copy(alpha = 0.44f * alphaScale)
            )
        )
    )

    // 2. Back coral-terracotta wave band
    pathA.reset()
    pathA.moveTo(w * 0.26f, h)
    pathA.cubicTo(
        w * 0.44f, h * 0.72f,
        w * 0.64f, h * 0.34f,
        w, h * 0.12f
    )
    pathA.lineTo(w, h)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            colors = listOf(
                coralMid.copy(alpha = (0.36f * boost * alphaScale).coerceAtMost(0.50f)),
                terracottaWash.copy(alpha = (0.50f * boost * alphaScale).coerceAtMost(0.64f)),
                clayDeep.copy(alpha = (0.62f * boost * alphaScale).coerceAtMost(0.74f))
            ),
            start = Offset(w * 0.36f, h),
            end = Offset(w, h * 0.15f)
        )
    )

    // Crisp coral crest highlight along back wave
    pathB.reset()
    pathB.moveTo(w * 0.26f, h)
    pathB.cubicTo(
        w * 0.44f, h * 0.72f,
        w * 0.64f, h * 0.34f,
        w, h * 0.12f
    )
    drawPath(
        path = pathB,
        color = coralLight.copy(alpha = (0.58f * boost).coerceAtMost(0.78f)),
        style = Stroke(width = rimStroke, cap = StrokeCap.Round)
    )

    // 3. Mid smooth terracotta depth wave band
    pathA.reset()
    pathA.moveTo(w * 0.46f, h)
    pathA.cubicTo(
        w * 0.62f, h * 0.78f,
        w * 0.76f, h * 0.48f,
        w, h * 0.38f
    )
    pathA.lineTo(w, h)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            colors = listOf(
                terracottaWash.copy(alpha = (0.48f * boost * alphaScale).coerceAtMost(0.62f)),
                clayDeep.copy(alpha = (0.66f * boost * alphaScale).coerceAtMost(0.78f))
            ),
            start = Offset(w * 0.50f, h),
            end = Offset(w, h * 0.42f)
        )
    )

    // 4. Foreground subtle shadow-clay wave crest (full/swatch)
    if (!isMini) {
        pathB.reset()
        pathB.moveTo(w * 0.64f, h)
        pathB.cubicTo(
            w * 0.76f, h * 0.84f,
            w * 0.86f, h * 0.68f,
            w, h * 0.62f
        )
        pathB.lineTo(w, h)
        pathB.close()
        drawPath(
            path = pathB,
            color = Color(0xFF7C2D12).copy(alpha = 0.58f * alphaScale)
        )
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    coralLight.copy(alpha = 0.50f),
                    Color.Transparent
                ),
                start = Offset(w * 0.48f, h * 0.96f),
                end = Offset(w, h * 0.40f)
            ),
            start = Offset(w * 0.48f, h * 0.96f),
            end = Offset(w, h * 0.40f),
            strokeWidth = rimStroke * 0.85f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Carbon Weave ("Carbon weave & silver curved rim"):
 * Rich dark carbon-fiber weave texture paired with a sleek brushed-silver curved rim
 * accent sweeping along the right edge.
 */
internal fun DrawScope.drawCarbonWeavePattern(
    pathA: Path,
    pathB: Path,
    isMini: Boolean,
    useDarkAccentInk: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height
    val scale = (h / 180.dp.toPx()).coerceIn(0.32f, 1.25f)
    val baseHsl = customColor?.toHsl()
    val silverBright = if (baseHsl != null) {
        if (useDarkAccentInk) {
            hslToColor(baseHsl.h, (baseHsl.s * 0.45f).coerceIn(0.10f, 0.50f), 0.24f)
        } else {
            hslToColor(baseHsl.h, (baseHsl.s * 0.28f).coerceIn(0.08f, 0.35f), 0.94f)
        }
    } else {
        if (useDarkAccentInk) Color(0xFF334155) else Color(0xFFF8FAFC)
    }
    val silverMid = if (baseHsl != null) {
        if (useDarkAccentInk) {
            hslToColor(baseHsl.h, (baseHsl.s * 0.50f).coerceIn(0.12f, 0.55f), 0.34f)
        } else {
            hslToColor(baseHsl.h, (baseHsl.s * 0.40f).coerceIn(0.14f, 0.48f), 0.82f)
        }
    } else {
        if (useDarkAccentInk) Color(0xFF475569) else Color(0xFFCBD5E1)
    }
    val carbonDeep = if (baseHsl != null) {
        hslToColor(baseHsl.h, (baseHsl.s * 0.65f).coerceIn(0.16f, 0.68f), 0.09f)
    } else {
        Color(0xFF0B0F19)
    }

    // 1. Rich dark carbon surface veil anchored smoothly toward the right
    drawRect(
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.32f to carbonDeep.copy(alpha = if (useDarkAccentInk) 0.04f else 0.14f),
                0.68f to carbonDeep.copy(alpha = if (useDarkAccentInk) 0.08f else 0.28f),
                1.00f to carbonDeep.copy(alpha = if (useDarkAccentInk) 0.12f else 0.38f)
            )
        )
    )

    // 2. Woven 2x2 diagonal carbon-fiber micro-weave clipped to the right 62%
    val weaveLeft = w * (if (isMini) 0.44f else 0.38f)
    clipRect(left = weaveLeft, top = 0f, right = w, bottom = h) {
        val tileW = (if (isMini) 4.4.dp else 8.2.dp * scale).toPx().coerceAtLeast(3.8.dp.toPx())
        val tileH = (if (isMini) 2.7.dp else 5.0.dp * scale).toPx().coerceAtLeast(2.3.dp.toPx())
        var row = 0
        var y = -tileH
        while (y < h + tileH) {
            var col = 0
            var x = weaveLeft - tileW + ((row % 2) * (tileW * 0.5f))
            while (x < w + tileW) {
                val progress = ((x - weaveLeft) / (w - weaveLeft).coerceAtLeast(1f)).coerceIn(0f, 1f)
                val fadeAlpha = (0.35f + 0.65f * progress)
                if ((row + col) % 2 == 0) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                silverMid.copy(alpha = (if (isMini) 0.14f else 0.11f) * fadeAlpha),
                                Color.Transparent
                            ),
                            start = Offset(x, y),
                            end = Offset(x + tileW * 0.8f, y + tileH * 0.8f)
                        ),
                        topLeft = Offset(x, y),
                        size = Size(tileW * 0.78f, tileH * 0.74f),
                        cornerRadius = CornerRadius(tileH * 0.22f, tileH * 0.22f)
                    )
                } else {
                    drawRoundRect(
                        color = Color.Black.copy(alpha = (if (useDarkAccentInk) 0.06f else 0.18f) * fadeAlpha),
                        topLeft = Offset(x, y),
                        size = Size(tileW * 0.78f, tileH * 0.74f),
                        cornerRadius = CornerRadius(tileH * 0.22f, tileH * 0.22f)
                    )
                }
                x += tileW
                col++
            }
            y += tileH
            row++
        }
    }

    // 3. Sleek silver curved rim accent on the right edge (recessed shadow + brushed silver rim)
    val rimStroke = (1.55.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.90.dp.toPx() else 1.0.dp.toPx())
    val grooveShift = (1.7.dp.toPx() * scale).coerceAtLeast(0.85.dp.toPx())

    pathA.reset()
    pathA.moveTo(w * 0.74f - grooveShift, 0f)
    pathA.cubicTo(
        w * 0.87f - grooveShift, h * 0.34f,
        w * 0.85f - grooveShift, h * 0.68f,
        w * 0.68f - grooveShift, h
    )
    drawPath(
        path = pathA,
        color = Color.Black.copy(alpha = 0.28f),
        style = Stroke(width = rimStroke, cap = StrokeCap.Round)
    )

    pathB.reset()
    pathB.moveTo(w * 0.74f, 0f)
    pathB.cubicTo(
        w * 0.87f, h * 0.34f,
        w * 0.85f, h * 0.68f,
        w * 0.68f, h
    )
    drawPath(
        path = pathB,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to silverMid.copy(alpha = 0.34f),
                0.42f to silverBright.copy(alpha = 0.82f),
                0.76f to silverMid.copy(alpha = 0.56f),
                1.00f to silverMid.copy(alpha = 0.24f)
            )
        ),
        style = Stroke(width = rimStroke, cap = StrokeCap.Round)
    )
}

/**
 * Aurora Mist ("Pastel lavender & mint mist waves"):
 * Soft pastel lavender, mint, and misty light gradient waves anchored smoothly toward
 * the right/lower curve while maintaining high contrast behind card balances and labels.
 */
internal fun DrawScope.drawAuroraMistPattern(
    pathA: Path,
    pathB: Path,
    isMini: Boolean,
    useDarkAccentInk: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height
    val scale = (h / 180.dp.toPx()).coerceIn(0.32f, 1.25f)
    val baseHsl = customColor?.toHsl()
    val lavenderMist = if (baseHsl != null) {
        if (useDarkAccentInk) {
            hslToColor(baseHsl.h - 10f, (baseHsl.s * 0.78f).coerceIn(0.28f, 0.85f), 0.36f)
        } else {
            hslToColor(baseHsl.h - 10f, (baseHsl.s * 0.72f).coerceIn(0.32f, 0.82f), 0.84f)
        }
    } else {
        if (useDarkAccentInk) Color(0xFF7C3AED) else Color(0xFFDDD6FE)
    }
    val mintMist = if (baseHsl != null) {
        if (useDarkAccentInk) {
            hslToColor(baseHsl.h + 12f, (baseHsl.s * 0.74f).coerceIn(0.28f, 0.82f), 0.40f)
        } else {
            hslToColor(baseHsl.h + 12f, (baseHsl.s * 0.68f).coerceIn(0.30f, 0.80f), 0.79f)
        }
    } else {
        if (useDarkAccentInk) Color(0xFF0D9488) else Color(0xFFA7F3D0)
    }
    val skyMist = if (baseHsl != null) {
        if (useDarkAccentInk) {
            hslToColor(baseHsl.h, (baseHsl.s * 0.70f).coerceIn(0.26f, 0.80f), 0.44f)
        } else {
            hslToColor(baseHsl.h, (baseHsl.s * 0.62f).coerceIn(0.28f, 0.75f), 0.89f)
        }
    } else {
        if (useDarkAccentInk) Color(0xFF0284C7) else Color(0xFFE0F2FE)
    }
    val boost = if (isMini) 1.20f else 1.0f
    val waveStroke = (0.90.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.55.dp.toPx() else 0.60.dp.toPx())

    // 1. Soft upper-right pastel lavender-sky atmospheric mist bloom
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to lavenderMist.copy(alpha = (if (useDarkAccentInk) 0.14f else 0.22f) * boost),
                0.55f to skyMist.copy(alpha = (if (useDarkAccentInk) 0.06f else 0.10f) * boost),
                1.00f to Color.Transparent
            ),
            center = Offset(w * 0.86f, h * 0.22f),
            radius = maxOf(w, h) * 0.52f
        ),
        radius = maxOf(w, h) * 0.52f,
        center = Offset(w * 0.86f, h * 0.22f)
    )

    // 2. Smooth pastel lavender mist wave sweeping gracefully across right-center
    pathA.reset()
    pathA.moveTo(w * 0.30f, h)
    pathA.cubicTo(
        w * 0.48f, h * 0.64f,
        w * 0.68f, h * 0.38f,
        w, h * 0.16f
    )
    pathA.lineTo(w, h)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            colors = listOf(
                lavenderMist.copy(alpha = (if (useDarkAccentInk) 0.14f else 0.18f) * boost),
                mintMist.copy(alpha = (if (useDarkAccentInk) 0.12f else 0.15f) * boost),
                Color.Transparent
            ),
            start = Offset(w * 0.38f, h),
            end = Offset(w, h * 0.20f)
        )
    )

    // 3. Secondary soft mint-mist wave band toward the lower right
    pathB.reset()
    pathB.moveTo(w * 0.48f, h)
    pathB.cubicTo(
        w * 0.64f, h * 0.72f,
        w * 0.80f, h * 0.52f,
        w, h * 0.44f
    )
    pathB.lineTo(w, h)
    pathB.close()
    drawPath(
        path = pathB,
        brush = Brush.linearGradient(
            colors = listOf(
                mintMist.copy(alpha = (if (useDarkAccentInk) 0.16f else 0.22f) * boost),
                skyMist.copy(alpha = (if (useDarkAccentInk) 0.10f else 0.14f) * boost)
            ),
            start = Offset(w * 0.54f, h),
            end = Offset(w, h * 0.46f)
        )
    )

    // 4. Delicate luminous misty crest line along primary aurora ribbon
    pathA.reset()
    pathA.moveTo(w * 0.30f, h)
    pathA.cubicTo(
        w * 0.48f, h * 0.64f,
        w * 0.68f, h * 0.38f,
        w, h * 0.16f
    )
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                lavenderMist.copy(alpha = if (useDarkAccentInk) 0.36f else 0.42f),
                mintMist.copy(alpha = if (useDarkAccentInk) 0.38f else 0.45f)
            ),
            start = Offset(w * 0.32f, h),
            end = Offset(w, h * 0.16f)
        ),
        style = Stroke(width = waveStroke, cap = StrokeCap.Round)
    )
}

/**
 * Bronze Dunes ("Bronze & golden-sand smooth dunes"):
 * Warm bronze and golden-sand smooth undulating contour layers with gentle depth and
 * crisp contrast for card balances and labels.
 */
internal fun DrawScope.drawBronzeDunesPattern(
    pathA: Path,
    pathB: Path,
    isMini: Boolean,
    useDarkAccentInk: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height
    val scale = (h / 180.dp.toPx()).coerceIn(0.32f, 1.25f)
    // Preserve signature Bronze Dunes warm golden sand & rich bronze contour bands
    // regardless of category base tint so it never flattens into monochrome.
    val sandGold = if (useDarkAccentInk) Color(0xFF92400E) else Color(0xFFFDE68A)
    val bronzeMid = Color(0xFFD97706)
    val bronzeDeep = Color(0xFF78350F)
    val umberShadow = Color(0xFF451A03)
    val alphaScale = if (useDarkAccentInk) 0.58f else 1.0f
    val boost = if (isMini) 1.18f else 1.0f
    val ridgeStroke = (1.10.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.62.dp.toPx() else 0.72.dp.toPx())

    // 1. Warm bronze ambient right-side shading
    drawRect(
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.34f to bronzeDeep.copy(alpha = 0.10f * alphaScale),
                0.70f to bronzeDeep.copy(alpha = 0.28f * alphaScale),
                1.00f to umberShadow.copy(alpha = 0.42f * alphaScale)
            )
        )
    )

    // 2. Back golden-sand undulating dune layer
    pathA.reset()
    pathA.moveTo(w * 0.24f, h)
    pathA.cubicTo(
        w * 0.42f, h * 0.72f,
        w * 0.62f, h * 0.80f,
        w * 0.78f, h * 0.46f
    )
    pathA.cubicTo(
        w * 0.88f, h * 0.24f,
        w * 0.94f, h * 0.22f,
        w, h * 0.18f
    )
    pathA.lineTo(w, h)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            colors = listOf(
                bronzeMid.copy(alpha = (0.42f * boost * alphaScale).coerceAtMost(0.56f)),
                bronzeDeep.copy(alpha = (0.60f * boost * alphaScale).coerceAtMost(0.74f))
            ),
            start = Offset(w * 0.34f, h),
            end = Offset(w, h * 0.20f)
        )
    )

    // Crisp golden-sand ridge highlight along back dune
    pathB.reset()
    pathB.moveTo(w * 0.24f, h)
    pathB.cubicTo(
        w * 0.42f, h * 0.72f,
        w * 0.62f, h * 0.80f,
        w * 0.78f, h * 0.46f
    )
    pathB.cubicTo(
        w * 0.88f, h * 0.24f,
        w * 0.94f, h * 0.22f,
        w, h * 0.18f
    )
    drawPath(
        path = pathB,
        color = sandGold.copy(alpha = (0.68f * boost).coerceAtMost(0.86f)),
        style = Stroke(width = ridgeStroke, cap = StrokeCap.Round)
    )

    // 3. Foreground smooth bronze dune contour layer
    pathA.reset()
    pathA.moveTo(w * 0.48f, h)
    pathA.cubicTo(
        w * 0.64f, h * 0.76f,
        w * 0.78f, h * 0.82f,
        w, h * 0.50f
    )
    pathA.lineTo(w, h)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            colors = listOf(
                bronzeDeep.copy(alpha = (0.58f * boost * alphaScale).coerceAtMost(0.72f)),
                umberShadow.copy(alpha = (0.68f * boost * alphaScale).coerceAtMost(0.82f))
            ),
            start = Offset(w * 0.52f, h),
            end = Offset(w, h * 0.52f)
        )
    )

    if (!isMini) {
        pathB.reset()
        pathB.moveTo(w * 0.48f, h)
        pathB.cubicTo(
            w * 0.64f, h * 0.76f,
            w * 0.78f, h * 0.82f,
            w, h * 0.50f
        )
        drawPath(
            path = pathB,
            color = sandGold.copy(alpha = 0.56f),
            style = Stroke(width = ridgeStroke * 0.85f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Indigo Grid ("Royal indigo fine grid & crosshairs"):
 * Deep royal indigo surface with ultra-fine subtle coordinate grid lines and precision
 * crosshairs along the right/background area.
 */
internal fun DrawScope.drawIndigoGridPattern(
    isMini: Boolean,
    useDarkAccentInk: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height
    val scale = (h / 180.dp.toPx()).coerceIn(0.32f, 1.25f)
    val baseHsl = customColor?.toHsl()
    val indigoDeep = if (baseHsl != null) {
        hslToColor(baseHsl.h, (baseHsl.s * 0.72f).coerceIn(0.20f, 0.78f), 0.10f)
    } else {
        Color(0xFF0B102E)
    }
    val indigoRoyal = if (baseHsl != null) {
        hslToColor(baseHsl.h, (baseHsl.s * 0.70f).coerceIn(0.20f, 0.76f), 0.18f)
    } else {
        Color(0xFF1E1B4B)
    }
    val gridInk = if (baseHsl != null) {
        if (useDarkAccentInk) {
            hslToColor(baseHsl.h, (baseHsl.s * 0.80f).coerceIn(0.28f, 0.85f), 0.32f)
        } else {
            hslToColor(baseHsl.h, (baseHsl.s * 0.65f).coerceIn(0.28f, 0.80f), 0.82f)
        }
    } else {
        if (useDarkAccentInk) Color(0xFF1E3A8A) else Color(0xFFA5B4FC)
    }
    val brightInk = if (baseHsl != null) {
        if (useDarkAccentInk) {
            hslToColor(baseHsl.h, (baseHsl.s * 0.65f).coerceIn(0.20f, 0.75f), 0.18f)
        } else {
            hslToColor(baseHsl.h, (baseHsl.s * 0.40f).coerceIn(0.16f, 0.52f), 0.92f)
        }
    } else {
        if (useDarkAccentInk) Color(0xFF0F172A) else Color(0xFFE0E7FF)
    }
    val boost = if (isMini) 1.25f else 1.0f

    // 1. Deep royal indigo background veil concentrated gently toward the right
    drawRect(
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.28f to indigoRoyal.copy(alpha = if (useDarkAccentInk) 0.04f else 0.14f),
                0.68f to indigoRoyal.copy(alpha = if (useDarkAccentInk) 0.08f else 0.28f),
                1.00f to indigoDeep.copy(alpha = if (useDarkAccentInk) 0.12f else 0.40f)
            )
        )
    )

    val gridLeft = w * (if (isMini) 0.44f else 0.40f)
    val gridStroke = (0.55.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.38.dp.toPx() else 0.40.dp.toPx())
    val crossStroke = (0.95.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.56.dp.toPx() else 0.62.dp.toPx())

    // 2. Ultra-fine horizontal & vertical coordinate grid lines fading smoothly from the left
    val cols = if (isMini) 4 else 7
    val rows = if (isMini) 3 else 5
    val colStep = (w - gridLeft) / cols.toFloat()
    val rowStep = h / rows.toFloat()

    for (c in 0..cols) {
        val x = gridLeft + c * colStep
        val fade = (c.toFloat() / cols.toFloat()).coerceIn(0.18f, 1.0f)
        drawLine(
            color = gridInk.copy(alpha = (0.14f * fade * boost).coerceAtMost(0.24f)),
            start = Offset(x, 0f),
            end = Offset(x, h),
            strokeWidth = gridStroke
        )
    }

    for (r in 1 until rows) {
        val y = r * rowStep
        drawLine(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.30f to gridInk.copy(alpha = (0.09f * boost).coerceAtMost(0.16f)),
                    1.00f to gridInk.copy(alpha = (0.16f * boost).coerceAtMost(0.26f))
                ),
                startX = gridLeft,
                endX = w
            ),
            start = Offset(gridLeft, y),
            end = Offset(w, y),
            strokeWidth = gridStroke
        )
    }

    // 3. Precision coordinate crosshairs & target reticle at focal grid intersections
    fun drawCrosshair(cx: Float, cy: Float, arm: Float, ringRadius: Float) {
        drawLine(
            color = brightInk.copy(alpha = (0.48f * boost).coerceAtMost(0.68f)),
            start = Offset(cx - arm, cy),
            end = Offset(cx + arm, cy),
            strokeWidth = crossStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = brightInk.copy(alpha = (0.48f * boost).coerceAtMost(0.68f)),
            start = Offset(cx, cy - arm),
            end = Offset(cx, cy + arm),
            strokeWidth = crossStroke,
            cap = StrokeCap.Round
        )
        if (ringRadius > 0f) {
            drawCircle(
                color = gridInk.copy(alpha = (0.34f * boost).coerceAtMost(0.50f)),
                radius = ringRadius,
                center = Offset(cx, cy),
                style = Stroke(width = gridStroke * 1.15f)
            )
        }
    }

    if (isMini) {
        drawCrosshair(
            cx = gridLeft + colStep * 2f,
            cy = rowStep * 1.5f,
            arm = h * 0.14f,
            ringRadius = h * 0.08f
        )
    } else {
        drawCrosshair(
            cx = gridLeft + colStep * 3f,
            cy = rowStep * 2f,
            arm = h * 0.075f,
            ringRadius = h * 0.045f
        )
        drawCrosshair(
            cx = gridLeft + colStep * 5f,
            cy = rowStep * 3f,
            arm = h * 0.060f,
            ringRadius = 0f
        )
        drawCrosshair(
            cx = gridLeft + colStep * 4f,
            cy = rowStep * 1f,
            arm = h * 0.045f,
            ringRadius = 0f
        )
    }
}

package com.example.ui.screens.accounts

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val HERITAGE_TWO_PI_F = (2.0 * PI).toFloat()

/**
 * Jamdani Heritage ("Traditional gold & silver weave"):
 * Deep indigo/royal woven textile surface along the right panel featuring an intricate
 * traditional Jamdani geometric & floral gold/silver motif and ornate selvedge border,
 * leaving a calm, low-noise left/center zone for card details and balances.
 */
internal fun DrawScope.drawJamdaniHeritagePattern(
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
    // Preserve signature Jamdani warm gold/amber & ivory/silver weave highlights
    // regardless of category base tint so the motif never flattens into monochrome.
    val goldBright = if (useDarkAccentInk) Color(0xFFB45309) else Color(0xFFFCD34D)
    val goldMid = if (useDarkAccentInk) Color(0xFF92400E) else Color(0xFFF59E0B)
    val silverInk = if (useDarkAccentInk) Color(0xFF475569) else Color(0xFFF1F5F9)
    val royalIndigoMid = if (baseHsl != null) {
        hslToColor(baseHsl.h, (baseHsl.s * 0.72f).coerceIn(0.20f, 0.76f), 0.14f)
    } else {
        Color(0xFF172554)
    }
    val royalIndigoDeep = if (baseHsl != null) {
        hslToColor(baseHsl.h, (baseHsl.s * 0.78f).coerceIn(0.22f, 0.82f), 0.08f)
    } else {
        Color(0xFF0B1130)
    }
    val boost = if (isMini) 1.24f else 1.0f

    val bandLeft = w * (if (isMini) 0.56f else 0.58f)

    // 1. Deep woven textile wash anchored on the right edge so gold & ivory pop cleanly
    drawRect(
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.42f to Color.Transparent,
                0.58f to royalIndigoMid.copy(alpha = if (useDarkAccentInk) 0.08f else 0.34f),
                0.78f to royalIndigoMid.copy(alpha = if (useDarkAccentInk) 0.12f else 0.50f),
                1.00f to royalIndigoDeep.copy(alpha = if (useDarkAccentInk) 0.18f else 0.62f)
            )
        )
    )

    // 2. Ornate Jamdani double paar (selvedge border) with subtle korat chevron teeth
    val railStroke = (1.20.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.68.dp.toPx() else 0.78.dp.toPx())
    val hairStroke = (0.76.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.45.dp.toPx() else 0.52.dp.toPx())
    val railGap = (3.8.dp.toPx() * scale).coerceAtLeast(1.6.dp.toPx())

    drawLine(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to goldMid.copy(alpha = 0.42f),
                0.50f to goldBright.copy(alpha = (0.86f * boost).coerceAtMost(0.95f)),
                1.00f to goldMid.copy(alpha = 0.42f)
            )
        ),
        start = Offset(bandLeft, 0f),
        end = Offset(bandLeft, h),
        strokeWidth = railStroke
    )
    drawLine(
        color = silverInk.copy(alpha = (0.48f * boost).coerceAtMost(0.68f)),
        start = Offset(bandLeft + railGap, 0f),
        end = Offset(bandLeft + railGap, h),
        strokeWidth = hairStroke
    )

    if (!isMini) {
        // Fine triangular korat-paar selvedge border teeth along the inner selvedge edge
        val toothCount = 12
        val toothH = h / toothCount.toFloat()
        val toothW = railGap * 1.15f
        val toothX = bandLeft + railGap
        for (i in 0 until toothCount) {
            val ty = i * toothH
            pathA.reset()
            pathA.moveTo(toothX, ty + toothH * 0.14f)
            pathA.lineTo(toothX + toothW, ty + toothH * 0.50f)
            pathA.lineTo(toothX, ty + toothH * 0.86f)
            pathA.close()
            drawPath(
                path = pathA,
                color = (if (i % 2 == 0) goldBright else silverInk).copy(alpha = 0.36f)
            )
        }
    }

    // 3. Handloom muslin micro-texture + traditional Jamdani geometric & floral woven motifs
    val motifLeft = bandLeft + railGap + (if (isMini) 1.2.dp.toPx() else 3.5.dp.toPx() * scale)
    clipRect(left = motifLeft, top = 0f, right = w, bottom = h) {
        if (!isMini) {
            // Subtle woven warp & weft handloom threads inside the textile panel
            val weftCount = 18
            val weftStep = h / weftCount.toFloat()
            val threadStroke = (0.44.dp.toPx() * scale).coerceAtLeast(0.36.dp.toPx())
            for (i in 1 until weftCount) {
                val y = i * weftStep
                drawLine(
                    color = silverInk.copy(alpha = if (i % 2 == 0) 0.08f else 0.045f),
                    start = Offset(motifLeft, y),
                    end = Offset(w, y),
                    strokeWidth = threadStroke
                )
            }
            val warpCount = 10
            val warpStep = (w - motifLeft) / warpCount.toFloat()
            for (j in 1 until warpCount) {
                val x = motifLeft + j * warpStep
                drawLine(
                    color = goldBright.copy(alpha = if (j % 2 == 0) 0.07f else 0.04f),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = threadStroke
                )
            }
        }

        val cols = if (isMini) 2 else 3
        val rows = if (isMini) 2 else 3
        val cellW = (w - motifLeft) / cols.toFloat()
        val cellH = h / rows.toFloat()
        val motifStroke = (0.98.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.58.dp.toPx() else 0.66.dp.toPx())

        for (r in 0..rows) {
            for (c in 0..cols) {
                val cx = motifLeft + (c + 0.5f) * cellW
                val cy = (r + (if (c % 2 == 0) 0.45f else -0.05f)) * cellH
                val rx = cellW * 0.44f
                val ry = cellH * 0.44f
                val isFloralCell = (r + c) % 2 == 0
                val frameColor = if (isFloralCell) goldBright else silverInk

                // Outer Jamdani diamond lattice frame
                pathA.reset()
                pathA.moveTo(cx, cy - ry)
                pathA.lineTo(cx + rx, cy)
                pathA.lineTo(cx, cy + ry)
                pathA.lineTo(cx - rx, cy)
                pathA.close()
                drawPath(
                    path = pathA,
                    color = frameColor.copy(alpha = ((if (isFloralCell) 0.14f else 0.08f) * boost).coerceAtMost(0.22f))
                )
                drawPath(
                    path = pathA,
                    color = frameColor.copy(alpha = ((if (isFloralCell) 0.60f else 0.42f) * boost).coerceAtMost(0.78f)),
                    style = Stroke(width = motifStroke, join = StrokeJoin.Miter)
                )

                if (isFloralCell) {
                    // Woven 4-petal Jamdani phool-buta rosette inside the diamond
                    val petalR = minOf(rx, ry) * 0.62f
                    for (p in 0 until 4) {
                        val angle = p * (HERITAGE_TWO_PI_F / 4f)
                        val tipX = cx + cos(angle) * petalR
                        val tipY = cy + sin(angle) * petalR
                        val ctrlR = petalR * 0.60f
                        val c1x = cx + cos(angle - 0.52f) * ctrlR
                        val c1y = cy + sin(angle - 0.52f) * ctrlR
                        val c2x = cx + cos(angle + 0.52f) * ctrlR
                        val c2y = cy + sin(angle + 0.52f) * ctrlR
                        pathB.reset()
                        pathB.moveTo(cx, cy)
                        pathB.quadraticTo(c1x, c1y, tipX, tipY)
                        pathB.quadraticTo(c2x, c2y, cx, cy)
                        pathB.close()
                        drawPath(
                            path = pathB,
                            color = goldBright.copy(alpha = (0.14f * boost).coerceAtMost(0.24f))
                        )
                        drawPath(
                            path = pathB,
                            color = silverInk.copy(alpha = (0.36f * boost).coerceAtMost(0.52f)),
                            style = Stroke(width = hairStroke, join = StrokeJoin.Round)
                        )
                    }
                    // Gold thread loom center knot
                    drawCircle(
                        color = goldBright.copy(alpha = (0.62f * boost).coerceAtMost(0.78f)),
                        radius = (1.55.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.72.dp.toPx() else 0.90.dp.toPx()),
                        center = Offset(cx, cy)
                    )
                } else {
                    // Nested Jamdani stepped inner diamond + silver knot dot
                    val irx = rx * 0.48f
                    val iry = ry * 0.48f
                    pathB.reset()
                    pathB.moveTo(cx, cy - iry)
                    pathB.lineTo(cx + irx, cy)
                    pathB.lineTo(cx, cy + iry)
                    pathB.lineTo(cx - irx, cy)
                    pathB.close()
                    drawPath(
                        path = pathB,
                        color = goldBright.copy(alpha = (0.30f * boost).coerceAtMost(0.46f)),
                        style = Stroke(width = hairStroke)
                    )
                    drawCircle(
                        color = silverInk.copy(alpha = (0.46f * boost).coerceAtMost(0.62f)),
                        radius = (1.15.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.55.dp.toPx() else 0.70.dp.toPx()),
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

/**
 * Titanium Carbon ("Brushed metal & woven carbon"):
 * Brushed metallic left surface paired with an angled right-side woven carbon-fiber panel
 * separated by a crisp machined titanium accent divider.
 */
internal fun DrawScope.drawTitaniumCarbonPattern(
    pathA: Path,
    pathB: Path,
    isMini: Boolean,
    useDarkAccentInk: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height
    val baseHsl = customColor?.toHsl()
    val metalTint = if (baseHsl != null) {
        if (useDarkAccentInk) {
            hslToColor(baseHsl.h, (baseHsl.s * 0.55f).coerceIn(0.14f, 0.60f), 0.24f)
        } else {
            hslToColor(baseHsl.h, (baseHsl.s * 0.26f).coerceIn(0.08f, 0.34f), 0.88f)
        }
    } else {
        if (useDarkAccentInk) Color(0xFF0C2D57) else Color(0xFFE2E8F0)
    }
    val accentSilver = if (baseHsl != null) {
        if (useDarkAccentInk) {
            hslToColor(baseHsl.h, (baseHsl.s * 0.60f).coerceIn(0.16f, 0.64f), 0.32f)
        } else {
            hslToColor(baseHsl.h, (baseHsl.s * 0.22f).coerceIn(0.06f, 0.28f), 0.95f)
        }
    } else {
        if (useDarkAccentInk) Color(0xFF104C8E) else Color(0xFFF8FAFC)
    }
    val panelTint = if (baseHsl != null) {
        hslToColor(baseHsl.h, (baseHsl.s * 0.68f).coerceIn(0.18f, 0.72f), 0.09f)
    } else {
        if (useDarkAccentInk) Color(0xFF0C2D57) else Color.Black
    }
    val topCutX = w * 0.62f
    val bottomCutX = w * 0.44f

    // 1. Subtle horizontal brushed-titanium grain across the calm left metallic zone
    val brushLines = if (isMini) 6 else 16
    val brushStroke = (if (isMini) 0.40.dp else 0.55.dp).toPx()
    for (i in 0 until brushLines) {
        val y = h * ((i + 0.5f) / brushLines.toFloat())
        val alpha = if (i % 3 == 0) 0.065f else 0.032f
        drawLine(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to metalTint.copy(alpha = alpha * 0.5f),
                    0.45f to accentSilver.copy(alpha = alpha),
                    1.00f to Color.Transparent
                ),
                startX = 0f,
                endX = topCutX
            ),
            start = Offset(0f, y),
            end = Offset(topCutX, y),
            strokeWidth = brushStroke
        )
    }

    // 2. Angled right-side woven carbon-fiber panel
    pathA.reset()
    pathA.moveTo(topCutX, 0f)
    pathA.lineTo(w, 0f)
    pathA.lineTo(w, h)
    pathA.lineTo(bottomCutX, h)
    pathA.close()

    drawPath(
        path = pathA,
        color = panelTint.copy(
            alpha = if (useDarkAccentInk) {
                if (isMini) 0.20f else 0.16f
            } else {
                if (isMini) 0.34f else 0.30f
            }
        )
    )

    // Clipped 2x2 diagonal carbon twill weave inside the right panel
    clipPath(pathA) {
        val tileW = (if (isMini) 4.2.dp else 8.5.dp).toPx()
        val tileH = (if (isMini) 2.6.dp else 5.2.dp).toPx()
        val startX = bottomCutX - tileW
        var row = 0
        var y = -tileH
        while (y < h + tileH) {
            var col = 0
            var x = startX + ((row % 2) * (tileW * 0.5f))
            while (x < w + tileW) {
                val isHighlightCell = ((row + col) % 2 == 0)
                if (isHighlightCell) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                accentSilver.copy(alpha = if (isMini) 0.18f else 0.13f),
                                Color.Transparent
                            ),
                            start = Offset(x, y),
                            end = Offset(x + tileW * 0.82f, y + tileH * 0.82f)
                        ),
                        topLeft = Offset(x, y),
                        size = Size(tileW * 0.78f, tileH * 0.76f),
                        cornerRadius = CornerRadius(tileH * 0.22f, tileH * 0.22f)
                    )
                } else {
                    drawRoundRect(
                        color = Color.Black.copy(alpha = if (useDarkAccentInk) 0.08f else 0.16f),
                        topLeft = Offset(x, y),
                        size = Size(tileW * 0.78f, tileH * 0.76f),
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

    // 3. Crisp machined metallic accent divider (recessed shadow + bright titanium bevel)
    val mainStroke = (if (isMini) 0.95.dp else 1.50.dp).toPx()
    val grooveShift = (if (isMini) 0.9.dp else 1.8.dp).toPx()
    drawLine(
        color = Color.Black.copy(alpha = 0.28f),
        start = Offset(topCutX - grooveShift, 0f),
        end = Offset(bottomCutX - grooveShift, h),
        strokeWidth = mainStroke
    )
    drawLine(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to metalTint.copy(alpha = 0.25f),
                0.35f to accentSilver.copy(alpha = 0.82f),
                0.70f to metalTint.copy(alpha = 0.50f),
                1.00f to metalTint.copy(alpha = 0.22f)
            ),
            start = Offset(topCutX, 0f),
            end = Offset(bottomCutX, h)
        ),
        start = Offset(topCutX, 0f),
        end = Offset(bottomCutX, h),
        strokeWidth = mainStroke,
        cap = StrokeCap.Round
    )
}

/**
 * Aurora Prism ("Holographic foil & prism glass"):
 * Subtle holographic iridescent light-refraction ribbon & crystal prism facets
 * sweeping across the card surface with high contrast for card typography.
 */
internal fun DrawScope.drawAuroraPrismPattern(
    pathA: Path,
    pathB: Path,
    isMini: Boolean,
    useDarkAccentInk: Boolean,
    customColor: Color? = null
) {
    val w = size.width
    val h = size.height
    val boost = if (isMini) 1.24f else 1.0f
    val alphaScale = if (useDarkAccentInk) 0.72f else 1.0f
    val baseHsl = customColor?.toHsl()
    val prismA = if (baseHsl != null) {
        hslToColor(baseHsl.h - 14f, (baseHsl.s * 0.80f).coerceIn(0.32f, 0.88f), 0.78f)
    } else {
        Color(0xFF67E8F9)
    }
    val prismB = if (baseHsl != null) {
        hslToColor(baseHsl.h - 4f, (baseHsl.s * 0.72f).coerceIn(0.28f, 0.84f), 0.84f)
    } else {
        Color(0xFFC4B5FD)
    }
    val prismC = if (baseHsl != null) {
        hslToColor(baseHsl.h + 8f, (baseHsl.s * 0.76f).coerceIn(0.30f, 0.86f), 0.80f)
    } else {
        Color(0xFFF9A8D4)
    }
    val prismD = if (baseHsl != null) {
        hslToColor(baseHsl.h + 16f, (baseHsl.s * 0.68f).coerceIn(0.24f, 0.78f), 0.88f)
    } else {
        Color(0xFFFDE68A)
    }
    val shardTop = if (baseHsl != null) {
        hslToColor(baseHsl.h - 10f, (baseHsl.s * 0.75f).coerceIn(0.28f, 0.82f), 0.80f)
    } else {
        Color(0xFF6EE7B7)
    }
    val shardBottom = if (baseHsl != null) {
        hslToColor(baseHsl.h + 12f, (baseHsl.s * 0.80f).coerceIn(0.30f, 0.86f), 0.72f)
    } else {
        Color(0xFFA78BFA)
    }

    // 1. Primary diagonal holographic refraction ribbon
    pathA.reset()
    pathA.moveTo(w * 0.44f, 0f)
    pathA.lineTo(w * 0.84f, 0f)
    pathA.lineTo(w * 0.60f, h)
    pathA.lineTo(w * 0.22f, h)
    pathA.close()
    drawPath(
        path = pathA,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to prismA.copy(alpha = 0.04f * alphaScale),
                0.22f to prismA.copy(alpha = (0.18f * boost * alphaScale).coerceAtMost(0.28f)),
                0.44f to prismB.copy(alpha = (0.20f * boost * alphaScale).coerceAtMost(0.30f)),
                0.66f to prismC.copy(alpha = (0.18f * boost * alphaScale).coerceAtMost(0.28f)),
                0.86f to prismD.copy(alpha = (0.16f * boost * alphaScale).coerceAtMost(0.24f)),
                1.00f to Color.Transparent
            ),
            start = Offset(w * 0.22f, 0f),
            end = Offset(w * 0.84f, h)
        )
    )

    // 2. Secondary translucent prism glass crystal shard on the right
    pathB.reset()
    pathB.moveTo(w * 0.72f, 0f)
    pathB.lineTo(w, 0f)
    pathB.lineTo(w, h * 0.78f)
    pathB.lineTo(w * 0.56f, h * 0.52f)
    pathB.close()
    drawPath(
        path = pathB,
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to shardTop.copy(alpha = (0.15f * boost * alphaScale).coerceAtMost(0.24f)),
                0.52f to Color.White.copy(alpha = (0.11f * boost * alphaScale).coerceAtMost(0.18f)),
                1.00f to shardBottom.copy(alpha = (0.14f * boost * alphaScale).coerceAtMost(0.22f))
            ),
            start = Offset(w * 0.56f, 0f),
            end = Offset(w, h * 0.78f)
        )
    )

    // 3. Crisp prismatic facet refraction edge lines
    val edgeStroke = (if (isMini) 0.70.dp else 1.05.dp).toPx()
    val fineStroke = (if (isMini) 0.45.dp else 0.70.dp).toPx()
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                prismA.copy(alpha = (0.42f * boost).coerceAtMost(0.58f)),
                prismC.copy(alpha = (0.36f * boost).coerceAtMost(0.52f)),
                Color.Transparent
            ),
            start = Offset(w * 0.84f, 0f),
            end = Offset(w * 0.60f, h)
        ),
        start = Offset(w * 0.84f, 0f),
        end = Offset(w * 0.60f, h),
        strokeWidth = edgeStroke,
        cap = StrokeCap.Round
    )
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = (0.32f * boost).coerceAtMost(0.46f)),
                prismD.copy(alpha = (0.28f * boost).coerceAtMost(0.42f)),
                Color.Transparent
            ),
            start = Offset(w * 0.44f, 0f),
            end = Offset(w * 0.22f, h)
        ),
        start = Offset(w * 0.44f, 0f),
        end = Offset(w * 0.22f, h),
        strokeWidth = fineStroke,
        cap = StrokeCap.Round
    )

    // 4. Subtle 4-point prismatic glass star glint at upper-right refraction node
    val glint = Offset(w * 0.76f, h * 0.30f)
    val rayLen = h * (if (isMini) 0.14f else 0.12f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.34f * boost).coerceAtMost(0.48f)),
                prismA.copy(alpha = 0.12f),
                Color.Transparent
            ),
            center = glint,
            radius = rayLen * 1.4f
        ),
        radius = rayLen * 1.4f,
        center = glint
    )
    drawLine(
        color = Color.White.copy(alpha = (0.48f * boost).coerceAtMost(0.65f)),
        start = Offset(glint.x - rayLen, glint.y),
        end = Offset(glint.x + rayLen, glint.y),
        strokeWidth = fineStroke,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = (0.48f * boost).coerceAtMost(0.65f)),
        start = Offset(glint.x, glint.y - rayLen),
        end = Offset(glint.x, glint.y + rayLen),
        strokeWidth = fineStroke,
        cap = StrokeCap.Round
    )
}

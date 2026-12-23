package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PureNotoSansBengaliFontFamily
import com.example.ui.theme.dualScriptAnnotatedString
import kotlin.math.abs

private fun isOdometerDigit(ch: Char): Boolean =
    (ch in '0'..'9') || (ch in '\u09E6'..'\u09EF')

private fun isBengaliUnicodeGlyph(ch: Char): Boolean =
    ch in '\u0980'..'\u09FF'

private fun odometerCharFontFamily(ch: Char): FontFamily =
    if (isBengaliUnicodeGlyph(ch)) PureNotoSansBengaliFontFamily else OutfitFontFamily

private fun parseLocalizedAmountOrNull(text: String): Double? {
    if (text.isBlank()) return null
    val sb = StringBuilder(text.length)
    var hasDigit = false
    for (ch in text) {
        when {
            ch in '0'..'9' -> {
                sb.append(ch)
                hasDigit = true
            }
            ch in '\u09E6'..'\u09EF' -> {
                sb.append(('0'.code + (ch.code - '\u09E6'.code)).toChar())
                hasDigit = true
            }
            ch == '.' -> sb.append('.')
            ch == '-' && sb.isEmpty() -> sb.append('-')
        }
    }
    if (!hasDigit) return null
    return sb.toString().toDoubleOrNull()
}

private class OdometerTrackingState(
    initialText: String,
    initialNumeric: Double?
) {
    var lastCommittedText: String = initialText
    var lastCommittedNumeric: Double? = initialNumeric
    var blockEpoch: Int = 0
}

private data class OdometerTransitionSnapshot(
    val directionSign: Int,
    val wholeBlockKey: Any?
)

/**
 * Reusable digit-wise slot / odometer number readout supporting both English (`0–9`) and
 * Bengali (`০–৯`) numerals while preserving dual-script typography ([PureNotoSansBengaliFontFamily]
 * for Bengali script/numerals and [OutfitFontFamily] for English/Latin digits and symbols).
 *
 * - Incremental updates animate only changed digit slots vertically with direction bias derived
 *   from numeric increase vs. decrease while keeping static separators (`৳`, `,`, `.`, `+`, `-`,
 *   spaces) anchored.
 * - Sharp length jumps (e.g. `0` -> `12,000`) or non-numeric masks (`••••••••`) fall back
 *   cleanly to a single-block vertical slide + crossfade.
 * - Honors [rememberMotionEnabled] (`ANIMATOR_DURATION_SCALE` and Liquid Glass toggle).
 */
@Composable
fun OdometerNumberText(
    text: String,
    modifier: Modifier = Modifier,
    numericValue: Double? = null,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    minFontSize: TextUnit = TextUnit.Unspecified,
    fontSizeStep: TextUnit = 0.5.sp,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    motionEnabled: Boolean = rememberMotionEnabled(),
    durationMillis: Int = 185,
    onColorHighlight: Color? = null
) {
    val resolvedColor = onColorHighlight ?: color.takeOrElse { style.color }
    val baseStyle = style.copy(
        color = resolvedColor,
        fontFeatureSettings = style.fontFeatureSettings ?: "tnum"
    )

    if (minFontSize.isSpecified && baseStyle.fontSize.isSpecified && minFontSize < baseStyle.fontSize) {
        val textMeasurer = rememberTextMeasurer()
        BoxWithConstraints(modifier = modifier) {
            val maxPx = constraints.maxWidth
            val fittedStyle = remember(text, baseStyle, minFontSize, fontSizeStep, maxPx) {
                if (maxPx <= 0 || maxPx == Int.MAX_VALUE) {
                    baseStyle
                } else {
                    val annotated = dualScriptAnnotatedString(text)
                    var currentSp = baseStyle.fontSize.value
                    val minSp = minFontSize.value
                    val stepSp = fontSizeStep.value.coerceAtLeast(0.25f)
                    val baseLineRatio = if (baseStyle.lineHeight.isSpecified && baseStyle.fontSize.value > 0f) {
                        baseStyle.lineHeight.value / baseStyle.fontSize.value
                    } else {
                        null
                    }
                    while (currentSp > minSp) {
                        val candidate = baseStyle.copy(
                            fontSize = currentSp.sp,
                            lineHeight = baseLineRatio?.let { (currentSp * it).sp } ?: baseStyle.lineHeight
                        )
                        val measured = textMeasurer.measure(
                            text = annotated,
                            style = candidate,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (measured.size.width <= maxPx) break
                        currentSp = (currentSp - stepSp).coerceAtLeast(minSp)
                    }
                    baseStyle.copy(
                        fontSize = currentSp.sp,
                        lineHeight = baseLineRatio?.let { (currentSp * it).sp } ?: baseStyle.lineHeight
                    )
                }
            }
            OdometerNumberTextCore(
                text = text,
                numericValue = numericValue,
                style = fittedStyle,
                horizontalAlignment = horizontalAlignment,
                motionEnabled = motionEnabled,
                durationMillis = durationMillis
            )
        }
    } else {
        OdometerNumberTextCore(
            text = text,
            numericValue = numericValue,
            style = baseStyle,
            modifier = modifier,
            horizontalAlignment = horizontalAlignment,
            motionEnabled = motionEnabled,
            durationMillis = durationMillis
        )
    }
}

@Composable
private fun OdometerNumberTextCore(
    text: String,
    numericValue: Double?,
    style: TextStyle,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    motionEnabled: Boolean = true,
    durationMillis: Int = 185
) {
    val resolvedNumeric = remember(text, numericValue) {
        numericValue ?: parseLocalizedAmountOrNull(text)
    }

    if (!motionEnabled) {
        val boxAlignment = when (horizontalAlignment) {
            Alignment.End -> Alignment.CenterEnd
            Alignment.CenterHorizontally -> Alignment.Center
            else -> Alignment.CenterStart
        }
        Box(modifier = modifier, contentAlignment = boxAlignment) {
            Text(
                text = dualScriptAnnotatedString(text),
                style = style,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        return
    }

    val trackingState = remember { OdometerTrackingState(text, resolvedNumeric) }
    val snapshot = remember(text, resolvedNumeric) {
        val prevText = trackingState.lastCommittedText
        val prevNumeric = trackingState.lastCommittedNumeric

        val directionSign = when {
            resolvedNumeric != null && prevNumeric != null && resolvedNumeric != prevNumeric ->
                if (resolvedNumeric > prevNumeric) 1 else -1
            text >= prevText -> 1
            else -> -1
        }

        val prevHasDigits = prevText.any(::isOdometerDigit)
        val currHasDigits = text.any(::isOdometerDigit)
        val prevDigits = prevText.count(::isOdometerDigit)
        val currDigits = text.count(::isOdometerDigit)
        val sharpJump = text != prevText && (
            !prevHasDigits ||
                !currHasDigits ||
                abs(text.length - prevText.length) > 2 ||
                abs(currDigits - prevDigits) > 1
            )

        if (sharpJump || !currHasDigits) {
            trackingState.blockEpoch += 1
        }

        val blockKey = if (!currHasDigits) {
            "mask_${trackingState.blockEpoch}"
        } else {
            "odometer_${trackingState.blockEpoch}"
        }

        OdometerTransitionSnapshot(
            directionSign = directionSign,
            wholeBlockKey = blockKey
        )
    }

    SideEffect {
        trackingState.lastCommittedText = text
        trackingState.lastCommittedNumeric = resolvedNumeric
    }

    val contentAlignment = when (horizontalAlignment) {
        Alignment.End -> Alignment.CenterEnd
        Alignment.CenterHorizontally -> Alignment.Center
        else -> Alignment.CenterStart
    }

    AnimatedContent(
        targetState = snapshot.wholeBlockKey,
        modifier = modifier,
        contentAlignment = contentAlignment,
        transitionSpec = {
            val dir = snapshot.directionSign
            val outDuration = (durationMillis - 35).coerceAtLeast(120)
            (slideInVertically(
                animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing)
            ) { (it * 0.45f).toInt() * dir } + fadeIn(
                animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing)
            )).togetherWith(
                slideOutVertically(
                    animationSpec = tween(durationMillis = outDuration, easing = FastOutSlowInEasing)
                ) { -(it * 0.45f).toInt() * dir } + fadeOut(
                    animationSpec = tween(durationMillis = outDuration, easing = FastOutSlowInEasing)
                )
            ).using(SizeTransform(clip = false))
        },
        label = "odometer_block_fallback"
    ) { blockKey ->
        val keyString = blockKey?.toString().orEmpty()
        var boundText by remember(keyString) { mutableStateOf(text) }
        if (blockKey == snapshot.wholeBlockKey) {
            boundText = text
        }
        if (keyString.startsWith("mask_")) {
            Text(
                text = dualScriptAnnotatedString(boundText),
                style = style,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            OdometerDigitRow(
                text = boundText,
                style = style,
                directionSign = snapshot.directionSign,
                durationMillis = durationMillis
            )
        }
    }
}

@Composable
private fun OdometerDigitRow(
    text: String,
    style: TextStyle,
    directionSign: Int,
    durationMillis: Int
) {
    // Precompute stable right-anchored keys so digits align from units upward and
    // separators (৳, ',', '.', '+', '-', spaces) stay stably keyed across 1-digit carries.
    val slotDescriptors = remember(text) {
        val len = text.length
        val descriptors = Array(len) { "" }
        val sepCounts = HashMap<Char, Int>(6)
        for (i in len - 1 downTo 0) {
            val ch = text[i]
            val rightIndex = len - 1 - i
            descriptors[i] = if (isOdometerDigit(ch)) {
                "d_$rightIndex"
            } else {
                val occ = (sepCounts[ch] ?: 0) + 1
                sepCounts[ch] = occ
                "s_${ch}_$occ"
            }
        }
        descriptors
    }

    val digitSpring = remember {
        spring<IntOffset>(
            dampingRatio = 0.85f,
            stiffness = 420f
        )
    }

    Row(
        modifier = Modifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = 0.88f,
                stiffness = 440f
            )
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        text.forEachIndexed { index, ch ->
            val slotKey = slotDescriptors[index]
            key(slotKey) {
                val charStyle = remember(style, ch) {
                    style.copy(fontFamily = odometerCharFontFamily(ch))
                }
                if (isOdometerDigit(ch)) {
                    Box(modifier = Modifier.clipToBounds()) {
                        AnimatedContent(
                            targetState = ch,
                            transitionSpec = {
                                val dir = directionSign
                                val enterFadeMs = (durationMillis - 15).coerceAtLeast(130)
                                val exitFadeMs = (durationMillis - 45).coerceAtLeast(110)
                                (slideInVertically(animationSpec = digitSpring) { h ->
                                    (h * 0.78f).toInt() * dir
                                } + fadeIn(
                                    animationSpec = tween(durationMillis = enterFadeMs, easing = FastOutSlowInEasing)
                                )).togetherWith(
                                    slideOutVertically(animationSpec = digitSpring) { h ->
                                        -(h * 0.78f).toInt() * dir
                                    } + fadeOut(
                                        animationSpec = tween(durationMillis = exitFadeMs, easing = FastOutSlowInEasing)
                                    )
                                ).using(SizeTransform(clip = false))
                            },
                            label = "odometer_digit_$slotKey"
                        ) { targetChar ->
                            Text(
                                text = targetChar.toString(),
                                style = charStyle,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else {
                    Text(
                        text = ch.toString(),
                        style = charStyle,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

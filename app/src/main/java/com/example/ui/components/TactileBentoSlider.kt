package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppHaptics
import com.example.ui.util.LocalHapticsEnabled
import kotlin.math.roundToInt

/**
 * Crisp, unified pill badge for slider value readouts (e.g. "20%", "100%", "1.00x", "1.04x").
 * Uses consistent surface tint, hairline border, and tabular EN/BN numerals.
 */
@Composable
fun DebossedValuePill(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = Color.Unspecified,
    minWidth: Dp = 54.dp
) {
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val themePrimary = MaterialTheme.colorScheme.primary
    val resolvedAccent = when {
        accentColor != Color.Unspecified -> accentColor
        isDark -> lerp(themePrimary, Color.White, 0.28f)
        else -> themePrimary
    }
    val surfaceBg = resolvedAccent.copy(alpha = if (isDark) 0.16f else 0.10f)
    val borderColor = resolvedAccent.copy(alpha = if (isDark) 0.30f else 0.20f)
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .widthIn(min = minWidth)
            .clip(shape)
            .background(surfaceBg)
            .border(width = 0.85.dp, color = borderColor, shape = shape)
            .alpha(if (enabled) 1f else 0.52f)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = bilingualFontFamily(text, OutfitFontFamily),
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            letterSpacing = 0.15.sp,
            color = resolvedAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFeatureSettings = "tnum"
            )
        )
    }
}

/**
 * Shared Bento slider aligned with Hishab Pati's Royal Amethyst / Indigo design system:
 * - Clean, consistent 6.dp pill track with subtle inactive surface tint and unified active fill
 * - Crisp circular thumb with centered subtle drag state (no detached/bloated outer halo rings)
 * - Mathematically centered tick label alignment matching exact track endpoints & midpoint
 * - Minimum 48.dp touch target ergonomics and discrete threshold haptic ticks
 */
@Composable
fun TactileBentoSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    tickMarks: Int = 0,
    tickLabels: List<String> = emptyList(),
    hapticStepCount: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    activeStartColor: Color = Color.Unspecified,
    activeEndColor: Color = Color.Unspecified
) {
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val motionEnabled = rememberMotionEnabled()
    val hapticsEnabled = LocalHapticsEnabled.current
    val view = LocalView.current
    val density = LocalDensity.current

    val themePrimary = MaterialTheme.colorScheme.primary
    val themeSecondary = MaterialTheme.colorScheme.secondary
    val resolvedStartColor = if (activeStartColor != Color.Unspecified) {
        activeStartColor
    } else {
        themePrimary
    }
    val resolvedEndColor = if (activeEndColor != Color.Unspecified) {
        activeEndColor
    } else {
        lerp(themePrimary, themeSecondary, 0.45f)
    }
    val accentForBorder = remember(resolvedStartColor, resolvedEndColor, isDark) {
        val mid = lerp(resolvedStartColor, resolvedEndColor, 0.5f)
        if (isDark) lerp(mid, Color.White, 0.16f) else mid
    }

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)
    val clampedValue = value.coerceIn(valueRange.start, valueRange.endInclusive)
    val normalizedFraction = ((clampedValue - valueRange.start) / span).coerceIn(0f, 1f)

    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestValueRange by rememberUpdatedState(valueRange)
    val latestSteps by rememberUpdatedState(steps)
    val latestHapticsEnabled by rememberUpdatedState(hapticsEnabled)

    var widthPx by remember { mutableIntStateOf(0) }
    var isPressed by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var dragAccumulatedXPx by remember { mutableFloatStateOf(0f) }

    val thumbInsetDp = 12.dp
    val insetPx = with(density) { thumbInsetDp.toPx() }
    val isInteracting = (isPressed || isDragging) && enabled

    val bucketCount = remember(steps, hapticStepCount) {
        when {
            steps > 0 -> steps + 1
            hapticStepCount > 0 -> hapticStepCount
            else -> 10
        }
    }
    var lastHapticBucket by remember(bucketCount) {
        mutableIntStateOf((normalizedFraction * bucketCount).roundToInt().coerceIn(0, bucketCount))
    }

    fun snapFraction(rawFraction: Float): Float {
        val clamped = rawFraction.coerceIn(0f, 1f)
        val s = latestSteps
        if (s <= 0) return clamped
        val stepDivisor = (s + 1).toFloat()
        return (clamped * stepDivisor).roundToInt() / stepDivisor
    }

    fun xToFraction(xPx: Float): Float {
        val usable = (widthPx - insetPx * 2f).coerceAtLeast(1f)
        return ((xPx - insetPx) / usable).coerceIn(0f, 1f)
    }

    fun emitFraction(rawFraction: Float, forceHapticOnChange: Boolean = true) {
        val snapped = snapFraction(rawFraction)
        val range = latestValueRange
        val newValue = (range.start + snapped * (range.endInclusive - range.start))
            .coerceIn(range.start, range.endInclusive)

        val currentBucket = (snapped * bucketCount).roundToInt().coerceIn(0, bucketCount)
        if (forceHapticOnChange && currentBucket != lastHapticBucket) {
            lastHapticBucket = currentBucket
            AppHaptics.performTick(view, latestHapticsEnabled)
        }
        latestOnValueChange(newValue)
    }

    val thumbScale by animateFloatAsState(
        targetValue = if (isInteracting) 1.08f else 1f,
        animationSpec = if (motionEnabled) {
            spring(dampingRatio = 0.85f, stiffness = 420f)
        } else {
            snap()
        },
        label = "bento_slider_thumb_scale"
    )
    val thumbBorderFraction by animateFloatAsState(
        targetValue = if (isInteracting) 1f else 0f,
        animationSpec = if (motionEnabled) {
            spring(dampingRatio = 0.9f, stiffness = 460f)
        } else {
            snap()
        },
        label = "bento_slider_thumb_border"
    )

    val draggableState = rememberDraggableState { delta ->
        if (!latestEnabled) return@rememberDraggableState
        dragAccumulatedXPx += delta
        emitFraction(xToFraction(dragAccumulatedXPx))
    }

    val inactiveTrackColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.11f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.50f)
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = clampedValue,
                    range = valueRange,
                    steps = steps
                )
                setProgress { targetValue ->
                    if (!enabled) return@setProgress false
                    val clampedTarget = targetValue.coerceIn(valueRange.start, valueRange.endInclusive)
                    val targetFraction = ((clampedTarget - valueRange.start) / span).coerceIn(0f, 1f)
                    emitFraction(targetFraction, forceHapticOnChange = false)
                    latestOnFinished?.invoke()
                    true
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .height(48.dp)
                .onSizeChanged { widthPx = it.width }
                .pointerInput(enabled, steps, bucketCount) {
                    if (!enabled) return@pointerInput
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            tryAwaitRelease()
                            isPressed = false
                        },
                        onTap = { tapOffset ->
                            val frac = xToFraction(tapOffset.x)
                            val targetBucket = (snapFraction(frac) * bucketCount)
                                .roundToInt()
                                .coerceIn(0, bucketCount)
                            if (targetBucket != lastHapticBucket) {
                                lastHapticBucket = targetBucket
                            }
                            AppHaptics.performTick(view, latestHapticsEnabled)
                            emitFraction(frac, forceHapticOnChange = false)
                            latestOnFinished?.invoke()
                        }
                    )
                }
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    enabled = enabled,
                    onDragStarted = { startOffset ->
                        isDragging = true
                        dragAccumulatedXPx = startOffset.x
                        emitFraction(xToFraction(startOffset.x))
                    },
                    onDragStopped = {
                        isDragging = false
                        latestOnFinished?.invoke()
                    }
                )
        ) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val trackHeight = 6.dp.toPx()
                val cornerRadius = trackHeight / 2f
                val trackLeft = insetPx
                val trackRight = (size.width - insetPx).coerceAtLeast(trackLeft + trackHeight)
                val trackWidth = (trackRight - trackLeft).coerceAtLeast(1f)
                val centerY = size.height / 2f
                val trackTop = centerY - trackHeight / 2f
                val thumbCenterX = trackLeft + trackWidth * normalizedFraction

                // 1. Clean uniform inactive track
                drawRoundRect(
                    color = inactiveTrackColor,
                    topLeft = Offset(trackLeft, trackTop),
                    size = Size(trackWidth, trackHeight),
                    cornerRadius = CornerRadius(cornerRadius, cornerRadius)
                )

                // 2. Unified Royal Amethyst / Indigo active track
                if (normalizedFraction > 0.002f) {
                    val activeWidth = (thumbCenterX - trackLeft).coerceIn(0f, trackWidth)
                    if (activeWidth > 0.5f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(resolvedStartColor, resolvedEndColor),
                                startX = trackLeft,
                                endX = trackRight
                            ),
                            topLeft = Offset(trackLeft, trackTop),
                            size = Size(activeWidth, trackHeight),
                            cornerRadius = CornerRadius(cornerRadius, cornerRadius)
                        )
                    }
                }

                // 3. Subtle aligned tick dots strictly on the track centerlines
                val effectiveTicks = when {
                    steps > 0 -> steps + 2
                    tickMarks >= 2 -> tickMarks
                    else -> 0
                }
                if (effectiveTicks >= 2) {
                    val dotRadius = 1.25.dp.toPx()
                    for (i in 0 until effectiveTicks) {
                        val t = i.toFloat() / (effectiveTicks - 1).toFloat()
                        val dotX = trackLeft + trackWidth * t
                        // Skip dots very close to the thumb center so they stay visually crisp
                        if (kotlin.math.abs(dotX - thumbCenterX) > 9.dp.toPx()) {
                            val isActiveSide = dotX < thumbCenterX
                            drawCircle(
                                color = if (isActiveSide) {
                                    Color.White.copy(alpha = 0.55f)
                                } else if (isDark) {
                                    Color.White.copy(alpha = 0.24f)
                                } else {
                                    Color.Black.copy(alpha = 0.16f)
                                },
                                radius = dotRadius,
                                center = Offset(dotX, centerY)
                            )
                        }
                    }
                }

                // 4. Crisp circular thumb with subtle well-centered elevation & accent ring
                val baseKnobRadius = 9.5.dp.toPx()
                val knobRadius = baseKnobRadius * thumbScale
                val knobCenter = Offset(thumbCenterX, centerY)

                // Tight, centered subtle drop shadow (no detached or bloated halo)
                drawCircle(
                    color = Color.Black.copy(alpha = if (isDark) 0.34f else 0.16f),
                    radius = knobRadius + 0.6.dp.toPx(),
                    center = knobCenter + Offset(0f, 1.dp.toPx())
                )

                // Crisp circular thumb surface
                drawCircle(
                    color = if (isDark) Color(0xFFF8FAFC) else Color.White,
                    radius = knobRadius,
                    center = knobCenter
                )

                // Clean accent border ring that firms subtly during drag
                val borderWidth = (1.75.dp + 0.55.dp * thumbBorderFraction).toPx()
                drawCircle(
                    color = accentForBorder,
                    radius = knobRadius - borderWidth / 2f,
                    center = knobCenter,
                    style = Stroke(width = borderWidth)
                )

                // Tiny centered inner dot for tactile precision
                val innerDotRadius = (2.2.dp + 0.5.dp * thumbBorderFraction).toPx()
                drawCircle(
                    color = lerp(resolvedStartColor, resolvedEndColor, normalizedFraction),
                    radius = innerDotRadius,
                    center = knobCenter
                )
            }
        }

        if (tickLabels.isNotEmpty()) {
            val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
            if (tickLabels.size == 3) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .offset(y = (-11).dp)
                        .padding(horizontal = thumbInsetDp)
                ) {
                    Text(
                        text = tickLabels[0],
                        fontFamily = bilingualFontFamily(tickLabels[0], OutfitFontFamily),
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        color = labelColor,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                    Text(
                        text = tickLabels[1],
                        fontFamily = bilingualFontFamily(tickLabels[1], OutfitFontFamily),
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        color = labelColor,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.align(Alignment.Center)
                    )
                    Text(
                        text = tickLabels[2],
                        fontFamily = bilingualFontFamily(tickLabels[2], OutfitFontFamily),
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        color = labelColor,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .offset(y = (-11).dp)
                        .padding(horizontal = thumbInsetDp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tickLabels.forEach { label ->
                        Text(
                            text = label,
                            fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }
    }
}

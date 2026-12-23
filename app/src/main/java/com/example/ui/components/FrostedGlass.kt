package com.example.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import com.example.data.local.HighlightStyle
import com.example.data.local.LiquidGlassConfig
import com.example.data.local.LocalLiquidGlassConfig
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.util.AppHaptics
import com.example.ui.util.LocalHapticsEnabled
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt

private val HEADER_FEATHER_BOTTOM_BRUSH = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to Color.Black,
        0.935f to Color.Black,
        0.951f to Color.Black.copy(alpha = 0.84f),
        0.968f to Color.Black.copy(alpha = 0.50f),
        0.984f to Color.Black.copy(alpha = 0.16f),
        1.0f to Color.Transparent
    )
)

/**
 * AGSL optical lens refraction + chromatic aberration shader for API 33+ closed glass capsules.
 * Samples the underlying rendered layer with subtle barrel edge displacement and optional R/B split.
 */
private const val LIQUID_GLASS_REFRACTION_AGSL = """
    uniform shader content;
    uniform float2 size;
    uniform float cornerRadius;
    uniform float edgeWidthPx;
    uniform float refractionPx;
    uniform float chromaticPx;

    float sdRoundedRect(float2 p, float2 halfSize, float r) {
        float2 q = abs(p) - halfSize + float2(r);
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    half4 main(float2 fragCoord) {
        float2 safeSize = max(size, float2(1.0));
        float2 center = safeSize * 0.5;
        float2 p = fragCoord - center;
        float2 halfSize = center;
        float r = clamp(cornerRadius, 0.0, min(halfSize.x, halfSize.y));
        float dist = sdRoundedRect(p, halfSize, r);

        if (dist > 1.0) {
            return content.eval(fragCoord);
        }

        float safeEdge = max(edgeWidthPx, 1.0);
        float edgeT = clamp(1.0 - (-dist / safeEdge), 0.0, 1.0);
        float lensWeight = edgeT * edgeT * (3.0 - 2.0 * edgeT);

        float eps = 1.0;
        float dx = sdRoundedRect(p + float2(eps, 0.0), halfSize, r) - sdRoundedRect(p - float2(eps, 0.0), halfSize, r);
        float dy = sdRoundedRect(p + float2(0.0, eps), halfSize, r) - sdRoundedRect(p - float2(0.0, eps), halfSize, r);
        float2 grad = float2(dx, dy);
        float gradLen = max(length(grad), 0.0001);
        float2 normal = grad / gradLen;

        float2 disp = -normal * (refractionPx * lensWeight);
        float2 baseCoord = clamp(fragCoord + disp, float2(0.0), safeSize - float2(0.5));

        if (chromaticPx > 0.05) {
            float2 caOffset = normal * (chromaticPx * lensWeight);
            float2 rCoord = clamp(baseCoord + caOffset, float2(0.0), safeSize - float2(0.5));
            float2 bCoord = clamp(baseCoord - caOffset, float2(0.0), safeSize - float2(0.5));
            half4 colR = content.eval(rCoord);
            half4 colG = content.eval(baseCoord);
            half4 colB = content.eval(bCoord);
            return half4(colR.r, colG.g, colB.b, colG.a);
        }

        return content.eval(baseCoord);
    }
"""

private const val LIQUID_GLASS_RAMP_PX = 48f
private const val LIQUID_GLASS_FADE_MS = 120

@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
fun rememberMotionEnabled(): Boolean {
    val reducedMotion = rememberReducedMotionEnabled()
    val lgEnabled = LocalLiquidGlassConfig.current.enabled
    return !reducedMotion && lgEnabled
}

@Composable
fun AnimatedAmountText(
    text: String,
    modifier: Modifier = Modifier,
    motionEnabled: Boolean = rememberMotionEnabled(),
    durationMillis: Int = 160,
    contentAlignment: Alignment = Alignment.CenterStart,
    content: @Composable (animatedText: String) -> Unit
) {
    if (!motionEnabled) {
        Box(modifier = modifier, contentAlignment = contentAlignment) {
            content(text)
        }
        return
    }
    AnimatedContent(
        targetState = text,
        modifier = modifier,
        contentAlignment = contentAlignment,
        transitionSpec = {
            val outDuration = (durationMillis - 20).coerceAtLeast(110)
            (slideInVertically(
                animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing)
            ) { it / 4 } + fadeIn(animationSpec = tween(durationMillis = durationMillis)))
                .togetherWith(
                    slideOutVertically(
                        animationSpec = tween(durationMillis = outDuration, easing = FastOutSlowInEasing)
                    ) { -it / 4 } + fadeOut(animationSpec = tween(durationMillis = outDuration))
                )
                .using(SizeTransform(clip = false))
        },
        label = "animated_amount_text"
    ) { targetText ->
        content(targetText)
    }
}

@Composable
fun rememberOneTimeAnimatedProgress(
    targetProgress: Float,
    key: String,
    playedRegistry: MutableMap<String, Boolean>? = null,
    motionEnabled: Boolean = rememberMotionEnabled(),
    durationMillis: Int = 550
): Float {
    val clampedTarget = targetProgress.coerceIn(0f, 1f)
    if (!motionEnabled) {
        playedRegistry?.set(key, true)
        return clampedTarget
    }
    val wasAlreadyPlayed = remember(key) { playedRegistry?.get(key) == true }
    var triggered by remember(key) { mutableStateOf(wasAlreadyPlayed) }
    LaunchedEffect(key) {
        if (!triggered) {
            triggered = true
            playedRegistry?.set(key, true)
        }
    }
    val animated by animateFloatAsState(
        targetValue = if (triggered) clampedTarget else 0f,
        animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
        label = "one_time_progress_$key"
    )
    return animated
}

class FrostedBackdropState(
    val graphicsLayer: GraphicsLayer? = null,
    val backgroundGraphicsLayer: GraphicsLayer? = null
) {
    var layerOriginInRoot: Offset by mutableStateOf(Offset.Zero)
    var backgroundOriginInRoot: Offset by mutableStateOf(Offset.Zero)
    var hasRecordedContent: Boolean by mutableStateOf(false)
    var hasRecordedBackground: Boolean by mutableStateOf(false)
    var lazyListState: LazyListState? by mutableStateOf(null)
    var scrollTick: Int by mutableIntStateOf(0)
    var backgroundTick: Int by mutableIntStateOf(0)
    var activeContentLayer: GraphicsLayer? by mutableStateOf(null)
    private val recordedContentLayers = HashSet<GraphicsLayer>()
    var targetGlassProgress: Float by mutableFloatStateOf(0f)

    fun markLayerRecorded(layer: GraphicsLayer) {
        recordedContentLayers.add(layer)
    }

    fun isLayerRecorded(layer: GraphicsLayer): Boolean = recordedContentLayers.contains(layer)

    fun unregisterLayer(layer: GraphicsLayer) {
        recordedContentLayers.remove(layer)
        if (activeContentLayer === layer) {
            activeContentLayer = null
        }
    }
}

val LocalFrostedBackdropState = staticCompositionLocalOf<FrostedBackdropState?> { null }

fun Modifier.recordFrostedBackground(
    backdropState: FrostedBackdropState?,
    stateKey: Any? = null
): Modifier {
    val bgLayer = backdropState?.backgroundGraphicsLayer ?: return this
    return this
        .onGloballyPositioned { coords ->
            backdropState.backgroundOriginInRoot = coords.positionInRoot()
        }
        .drawWithContent {
            val observedKey = stateKey?.hashCode() ?: 0
            if (observedKey != Int.MIN_VALUE) {
                bgLayer.record {
                    this@drawWithContent.drawContent()
                }
                backdropState.hasRecordedBackground = true
                backdropState.backgroundTick = (backdropState.backgroundTick + 1) % 100000
            }
            this@drawWithContent.drawContent()
        }
}

fun Modifier.recordFrostedBackdrop(
    backdropState: FrostedBackdropState?,
    lazyListState: LazyListState? = null,
    contentLayer: GraphicsLayer? = null,
    isActive: Boolean = true
): Modifier {
    val targetLayer = contentLayer ?: backdropState?.graphicsLayer ?: return this
    return this
        .onGloballyPositioned { coords ->
            if (isActive && backdropState != null) {
                backdropState.layerOriginInRoot = coords.positionInRoot()
                backdropState.lazyListState = lazyListState
                if (backdropState.isLayerRecorded(targetLayer) && !targetLayer.isReleased) {
                    backdropState.activeContentLayer = targetLayer
                }
            }
        }
        .drawWithContent {
            targetLayer.record {
                this@drawWithContent.drawContent()
            }
            if (isActive) {
                backdropState?.markLayerRecorded(targetLayer)
                backdropState?.hasRecordedContent = true
                backdropState?.activeContentLayer = targetLayer
                backdropState?.scrollTick = ((backdropState?.scrollTick ?: 0) + 1) % 100000
            }
            drawLayer(targetLayer)
        }
}

fun Modifier.crystalOuterShadow(
    shape: Shape,
    color: Color = Color(0x18000000),
    blurSpread: Dp = 8.dp,
    offsetY: Dp = 3.dp
): Modifier = this.drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    clipPath(path, ClipOp.Difference) {
        drawIntoCanvas { canvas ->
            val paint = Paint()
            val frameworkPaint = paint.asFrameworkPaint()
            frameworkPaint.isAntiAlias = true
            frameworkPaint.color = android.graphics.Color.TRANSPARENT
            frameworkPaint.setShadowLayer(
                blurSpread.toPx(),
                0f,
                offsetY.toPx(),
                color.toArgb()
            )
            canvas.drawPath(path, paint)
        }
    }
}

/**
 * Shared edge-reflection renderer used by Liquid Glass capsules, top headers, FABs, and Settings preview.
 * Strictly follows HighlightStyle, highlightStrength, highlightWidth, highlightSoftness, and HDR mode.
 */
fun DrawScope.drawLiquidGlassEdgeReflection(
    config: LiquidGlassConfig,
    isDark: Boolean,
    accentColor: Color,
    isCapsule: Boolean = true,
    cornerRadiusPx: Float = if (isCapsule) size.height / 2f else 0f,
    progress: Float = 1f
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    if (!config.enabled ||
        config.highlightStrength <= 0.01f ||
        clampedProgress <= 0.01f ||
        size.width <= 1f ||
        size.height <= 1f
    ) {
        return
    }
    val strength = config.highlightStrength.coerceIn(0f, 2f)
    val widthScale = config.highlightWidth.coerceIn(0.25f, 2f)
    val softness = config.highlightSoftness.coerceIn(0f, 2f)
    val hdrBoost = if (config.hdrModeEnabled) 1.48f else 0.56f
    val alphaScale = (strength * hdrBoost * clampedProgress).coerceIn(0f, 1.9f)

    fun a(base: Float): Float = (base * alphaScale).coerceIn(0f, 1f)

    if (!isCapsule) {
        if (config.hdrModeEnabled) {
            val hBar = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (0.34f * strength * clampedProgress).coerceIn(0f, 0.55f)),
                        0.28f to Color.White.copy(alpha = (0.09f * strength * clampedProgress).coerceIn(0f, 0.20f)),
                        1.0f to Color.Transparent
                    ),
                    startY = 0f,
                    endY = hBar * 0.58f
                )
            )
            val topRimWidth = (1.35.dp.toPx() * widthScale).coerceAtLeast(0.8f)
            drawLine(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.14f),
                        0.22f to Color.White.copy(alpha = (0.88f * strength * clampedProgress).coerceIn(0f, 0.96f)),
                        0.5f to lerp(Color.White, accentColor, 0.12f).copy(alpha = (0.94f * strength * clampedProgress).coerceIn(0f, 1f)),
                        0.78f to Color.White.copy(alpha = (0.88f * strength * clampedProgress).coerceIn(0f, 0.96f)),
                        1.0f to Color.White.copy(alpha = 0.14f)
                    )
                ),
                start = Offset(0f, topRimWidth * 0.5f),
                end = Offset(size.width, topRimWidth * 0.5f),
                strokeWidth = topRimWidth
            )
            val bottomRimWidth = (1.dp.toPx() * widthScale).coerceAtLeast(0.7f)
            drawLine(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.18f to Color.White.copy(alpha = (0.62f * strength * clampedProgress).coerceIn(0f, 0.80f)),
                        0.5f to lerp(Color.White, accentColor, 0.22f).copy(alpha = (0.76f * strength * clampedProgress).coerceIn(0f, 0.90f)),
                        0.82f to Color.White.copy(alpha = (0.62f * strength * clampedProgress).coerceIn(0f, 0.80f)),
                        1.0f to Color.Transparent
                    )
                ),
                start = Offset(0f, hBar - bottomRimWidth * 0.6f),
                end = Offset(size.width, hBar - bottomRimWidth * 0.6f),
                strokeWidth = bottomRimWidth
            )
        }
        return
    }

    val safeCorner = cornerRadiusPx.coerceIn(0f, size.minDimension / 2f)
    val outerInset = (0.55.dp.toPx() * (0.7f + 0.3f * widthScale)).coerceAtLeast(0.4f)
    val outerDiameter = (size.height - outerInset * 2f).coerceAtLeast(0f)

    // Extra tasteful HDR edge-luminance crest for capsules when HDR mode is ON
    if (config.hdrModeEnabled) {
        val hdrCrestWidth = (1.45.dp.toPx() * widthScale).coerceAtLeast(0.9f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = (0.94f * strength * clampedProgress).coerceIn(0f, 1f)),
                    0.24f to lerp(Color.White, accentColor, 0.14f).copy(alpha = (0.42f * strength * clampedProgress).coerceIn(0f, 0.72f)),
                    0.50f to Color.Transparent,
                    0.82f to lerp(Color.White, accentColor, 0.24f).copy(alpha = (0.28f * strength * clampedProgress).coerceIn(0f, 0.55f)),
                    1.0f to Color.White.copy(alpha = (0.64f * strength * clampedProgress).coerceIn(0f, 0.86f))
                )
            ),
            topLeft = Offset(outerInset, outerInset),
            size = Size(
                (size.width - outerInset * 2f).coerceAtLeast(0f),
                (size.height - outerInset * 2f).coerceAtLeast(0f)
            ),
            cornerRadius = CornerRadius(safeCorner, safeCorner),
            style = Stroke(width = hdrCrestWidth)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = (if (isDark) 0.18f else 0.28f) * clampedProgress),
                    0.38f to Color.Transparent
                )
            ),
            topLeft = Offset(outerInset, outerInset),
            size = Size(
                (size.width - outerInset * 2f).coerceAtLeast(0f),
                (size.height - outerInset * 2f).coerceAtLeast(0f)
            ),
            cornerRadius = CornerRadius(safeCorner, safeCorner)
        )
    }

    when (config.highlightStyle) {
        HighlightStyle.MINIMAL -> {
            val strokeW = (0.75.dp.toPx() * widthScale).coerceAtLeast(0.5f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = a(if (isDark) 0.36f else 0.58f)),
                        0.5f to lerp(Color.White, accentColor, 0.25f).copy(alpha = a(if (isDark) 0.08f else 0.14f)),
                        1.0f to Color.White.copy(alpha = a(if (isDark) 0.18f else 0.30f))
                    )
                ),
                topLeft = Offset(outerInset, outerInset),
                size = Size(
                    (size.width - outerInset * 2f).coerceAtLeast(0f),
                    (size.height - outerInset * 2f).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius(safeCorner, safeCorner),
                style = Stroke(width = strokeW)
            )
        }

        HighlightStyle.SPECULAR_RIM -> {
            val primaryStroke = (1.35.dp.toPx() * widthScale).coerceAtLeast(0.8f)
            val glowStroke = (primaryStroke + 1.8.dp.toPx() * softness)
            if (softness > 0.08f) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = a(if (isDark) 0.24f else 0.38f)),
                            0.5f to lerp(Color.White, accentColor, 0.3f).copy(alpha = a(if (isDark) 0.12f else 0.18f)),
                            1.0f to Color.White.copy(alpha = a(if (isDark) 0.22f else 0.36f))
                        )
                    ),
                    topLeft = Offset(outerInset + 1.dp.toPx(), outerInset + 1.dp.toPx()),
                    size = Size(
                        (size.width - (outerInset + 1.dp.toPx()) * 2f).coerceAtLeast(0f),
                        (size.height - (outerInset + 1.dp.toPx()) * 2f).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(safeCorner, safeCorner),
                    style = Stroke(width = glowStroke)
                )
            }
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = a(if (isDark) 0.88f else 0.98f)),
                        0.32f to lerp(Color.White, accentColor, 0.15f).copy(alpha = a(if (isDark) 0.48f else 0.68f)),
                        0.52f to Color.White.copy(alpha = a(if (isDark) 0.30f else 0.42f)),
                        0.82f to lerp(Color.White, accentColor, 0.2f).copy(alpha = a(if (isDark) 0.42f else 0.56f)),
                        1.0f to Color.White.copy(alpha = a(if (isDark) 0.72f else 0.88f))
                    )
                ),
                topLeft = Offset(outerInset, outerInset),
                size = Size(
                    (size.width - outerInset * 2f).coerceAtLeast(0f),
                    (size.height - outerInset * 2f).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius(safeCorner, safeCorner),
                style = Stroke(width = primaryStroke)
            )
        }

        HighlightStyle.TOP_SHEEN -> {
            val sheenHeight = size.height * (0.42f + 0.16f * softness).coerceAtMost(0.75f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = a(if (isDark) 0.30f else 0.50f)),
                        0.45f to Color.White.copy(alpha = a(if (isDark) 0.10f else 0.18f)),
                        1.0f to Color.Transparent
                    ),
                    startY = 0f,
                    endY = sheenHeight
                ),
                cornerRadius = CornerRadius(safeCorner, safeCorner)
            )
            if (size.width > size.height) {
                val topRim = Path().apply {
                    val leftOval = Rect(outerInset, outerInset, outerInset + outerDiameter, outerInset + outerDiameter)
                    val rightOval = Rect(size.width - outerInset - outerDiameter, outerInset, size.width - outerInset, outerInset + outerDiameter)
                    arcTo(leftOval, 186f, 84f, true)
                    arcTo(rightOval, 270f, 84f, false)
                }
                drawPath(
                    path = topRim,
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = a(if (isDark) 0.85f else 0.98f)),
                            0.6f to Color.White.copy(alpha = a(if (isDark) 0.25f else 0.40f)),
                            1.0f to Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.46f
                    ),
                    style = Stroke(width = (1.35.dp.toPx() * widthScale).coerceAtLeast(0.7f), cap = StrokeCap.Round)
                )
            }
        }

        HighlightStyle.COMPONENT_DEFAULT -> {
            if (size.width > size.height) {
                // Soft inner Fresnel meniscus bevel
                val innerBevelInset = (2.1.dp.toPx()).coerceAtMost(size.height * 0.25f)
                val innerBevelCorner = ((size.height - innerBevelInset * 2f) / 2f).coerceAtLeast(0f)
                if (softness > 0.05f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = a(if (isDark) 0.14f else 0.34f)),
                                0.26f to Color.Transparent,
                                0.78f to Color.Transparent,
                                1.0f to Color.White.copy(alpha = a(if (isDark) 0.07f else 0.18f))
                            )
                        ),
                        topLeft = Offset(innerBevelInset, innerBevelInset),
                        size = Size(
                            (size.width - innerBevelInset * 2f).coerceAtLeast(0f),
                            (size.height - innerBevelInset * 2f).coerceAtLeast(0f)
                        ),
                        cornerRadius = CornerRadius(innerBevelCorner, innerBevelCorner),
                        style = Stroke(width = (2.2.dp.toPx() * (0.5f + 0.5f * softness) * (0.65f + 0.35f * widthScale)))
                    )
                }

                // Upper curved shoulder specular rim
                val leftOuterOval = Rect(
                    left = outerInset,
                    top = outerInset,
                    right = outerInset + outerDiameter,
                    bottom = outerInset + outerDiameter
                )
                val rightOuterOval = Rect(
                    left = size.width - outerInset - outerDiameter,
                    top = outerInset,
                    right = size.width - outerInset,
                    bottom = outerInset + outerDiameter
                )
                val upperRim = Path().apply {
                    arcTo(leftOuterOval, 186f, 84f, true)
                    arcTo(rightOuterOval, 270f, 84f, false)
                }
                val shoulderTint = lerp(Color.White, accentColor, 0.22f)
                drawPath(
                    path = upperRim,
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = a(if (isDark) 0.78f else 0.96f)),
                            0.38f to Color.White.copy(alpha = a(if (isDark) 0.36f else 0.64f)),
                            0.75f to shoulderTint.copy(alpha = a(if (isDark) 0.14f else 0.26f)),
                            1.0f to Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.44f
                    ),
                    style = Stroke(width = (1.2.dp.toPx() * widthScale).coerceAtLeast(0.6f), cap = StrokeCap.Round)
                )

                // Directional studio catchlight glints
                drawPath(
                    path = upperRim,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = a(if (isDark) 0.50f else 0.82f)),
                            Color.White.copy(alpha = a(if (isDark) 0.16f else 0.30f)),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.16f, 0f),
                        radius = size.width * (0.34f + 0.10f * softness)
                    ),
                    style = Stroke(width = (1.45.dp.toPx() * widthScale).coerceAtLeast(0.7f), cap = StrokeCap.Round)
                )
                drawPath(
                    path = upperRim,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = a(if (isDark) 0.32f else 0.54f)),
                            Color.White.copy(alpha = a(if (isDark) 0.10f else 0.18f)),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.86f, size.height * 0.06f),
                        radius = size.width * (0.20f + 0.08f * softness)
                    ),
                    style = Stroke(width = (1.2.dp.toPx() * widthScale).coerceAtLeast(0.6f), cap = StrokeCap.Round)
                )

                // Lower-edge bounce rim completing the curved glass optics
                val bottomInset = 0.65.dp.toPx()
                val bottomDiameter = (size.height - bottomInset * 2f).coerceAtLeast(0f)
                val leftBottomOval = Rect(bottomInset, bottomInset, bottomInset + bottomDiameter, bottomInset + bottomDiameter)
                val rightBottomOval = Rect(size.width - bottomInset - bottomDiameter, bottomInset, size.width - bottomInset, bottomInset + bottomDiameter)
                val lowerRim = Path().apply {
                    arcTo(rightBottomOval, 14f, 76f, true)
                    arcTo(leftBottomOval, 90f, 76f, false)
                }
                drawPath(
                    path = lowerRim,
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.55f to lerp(Color.White, accentColor, 0.28f).copy(
                                alpha = a(if (isDark) 0.14f else 0.26f)
                            ),
                            1.0f to Color.White.copy(alpha = a(if (isDark) 0.34f else 0.64f))
                        ),
                        startY = size.height * 0.62f,
                        endY = size.height
                    ),
                    style = Stroke(width = (0.95.dp.toPx() * widthScale).coerceAtLeast(0.5f), cap = StrokeCap.Round)
                )
            }
        }
    }

    // Prismatic chromatic-aberration rim shimmer scaled by refraction strength & edge width
    if (config.chromaticAberration &&
        config.refractionStrength > 0.02f &&
        config.refractionEdgeWidth > 0.02f &&
        size.width > size.height
    ) {
        val refractFactor = (config.refractionStrength.coerceIn(0f, 2f) * 0.6f).coerceIn(0f, 1.2f)
        val edgeWidthFactor = (0.55f + 0.45f * config.refractionEdgeWidth.coerceIn(0f, 2f)).coerceIn(0.4f, 1.45f)
        val prismAlpha = a((if (isDark) 0.22f else 0.18f) * refractFactor)
        val prismInset = (1.1.dp.toPx() * edgeWidthFactor).coerceIn(0.6.dp.toPx(), size.height * 0.22f)
        val prismCorner = ((size.height - prismInset * 2f) / 2f).coerceAtLeast(0f)
        val prismStroke = (1.5.dp.toPx() * edgeWidthFactor * (0.7f + 0.3f * widthScale)).coerceAtLeast(0.8f)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF38BDF8).copy(alpha = prismAlpha),
                    0.22f to accentColor.copy(alpha = prismAlpha * 0.45f),
                    0.50f to Color.Transparent,
                    0.78f to Color(0xFFF472B6).copy(alpha = prismAlpha * 0.45f),
                    1.0f to Color(0xFFE879F9).copy(alpha = prismAlpha)
                )
            ),
            topLeft = Offset(prismInset, prismInset),
            size = Size(
                (size.width - prismInset * 2f).coerceAtLeast(0f),
                (size.height - prismInset * 2f).coerceAtLeast(0f)
            ),
            cornerRadius = CornerRadius(prismCorner, prismCorner),
            style = Stroke(width = prismStroke)
        )
    }
}

private fun buildVibrancyColorMatrix(
    saturation: Float,
    brightness: Float,
    contrast: Float
): ColorMatrix {
    val sat = saturation.coerceIn(0f, 2f)
    val c = contrast.coerceIn(0.5f, 1.5f)
    val b = brightness.coerceIn(-0.5f, 0.5f) * 255f
    val translate = (1f - c) * 128f + b

    val satMatrix = ColorMatrix().apply { setSaturation(sat) }
    val contrastBrightnessMatrix = ColorMatrix(
        floatArrayOf(
            c, 0f, 0f, 0f, translate,
            0f, c, 0f, 0f, translate,
            0f, 0f, c, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
    satMatrix.postConcat(contrastBrightnessMatrix)
    return satMatrix
}

@RequiresApi(Build.VERSION_CODES.S)
private fun buildLiquidGlassRenderEffect(
    blurPxRaw: Float,
    config: LiquidGlassConfig,
    enableRefraction: Boolean,
    surfaceSizePx: IntSize,
    density: Float
): RenderEffect? {
    val quantizedBlurPx = (round(blurPxRaw * 2f) / 2f).coerceAtLeast(0f)
    var effect: AndroidRenderEffect? = null

    if (quantizedBlurPx > 0.5f) {
        effect = AndroidRenderEffect.createBlurEffect(
            quantizedBlurPx,
            quantizedBlurPx,
            Shader.TileMode.CLAMP
        )
    }

    if (config.vibrancyEnabled) {
        val colorFilter = ColorMatrixColorFilter(
            buildVibrancyColorMatrix(
                saturation = config.saturation,
                brightness = config.brightness,
                contrast = config.contrast
            )
        )
        val vibrancyEffect = AndroidRenderEffect.createColorFilterEffect(colorFilter)
        effect = if (effect != null) {
            AndroidRenderEffect.createChainEffect(vibrancyEffect, effect)
        } else {
            vibrancyEffect
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        enableRefraction &&
        config.refractionStrength > 0.02f &&
        config.refractionEdgeWidth > 0.02f &&
        surfaceSizePx.width > 4 &&
        surfaceSizePx.height > 4
    ) {
        val shaderEffect = runCatching {
            val shader = RuntimeShader(LIQUID_GLASS_REFRACTION_AGSL)
            val widthF = surfaceSizePx.width.toFloat()
            val heightF = surfaceSizePx.height.toFloat()
            val minDim = max(1f, minOf(widthF, heightF))
            val edgePx = (16f * density * config.refractionEdgeWidth).coerceIn(1f, minDim * 0.58f)
            val refractPx = (11.5f * density * config.refractionStrength).coerceIn(0f, 34f * density)
            val chromaticPx = if (config.chromaticAberration) {
                (3.4f * density * config.refractionStrength).coerceIn(0f, 10f * density)
            } else {
                0f
            }
            shader.setFloatUniform("size", widthF, heightF)
            shader.setFloatUniform("cornerRadius", minDim * 0.5f)
            shader.setFloatUniform("edgeWidthPx", edgePx)
            shader.setFloatUniform("refractionPx", refractPx)
            shader.setFloatUniform("chromaticPx", chromaticPx)
            AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
        }.getOrNull()

        if (shaderEffect != null) {
            effect = if (effect != null) {
                AndroidRenderEffect.createChainEffect(shaderEffect, effect)
            } else {
                shaderEffect
            }
        }
    }

    return effect?.asComposeRenderEffect()
}

class ScrollAwareGlassLayoutState(
    val headerHeightPxState: MutableIntState,
    val contentPadding: PaddingValues,
    val targetGlassProgress: Float,
    val backdropState: FrostedBackdropState?,
    val contentGraphicsLayer: GraphicsLayer
)

@Composable
fun rememberScrollAwareGlassLayout(
    listState: LazyListState,
    defaultHeaderHeight: Dp = 72.dp,
    extraTopGap: Dp = 4.dp,
    bottomNavClearance: Dp = 104.dp,
    alwaysOnGlass: Boolean = false,
    isActive: Boolean = true
): ScrollAwareGlassLayoutState {
    val frostedBackdropState = LocalFrostedBackdropState.current
    val tabContentGraphicsLayer = rememberGraphicsLayer()
    val density = LocalDensity.current
    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val headerHeightPxState = remember { mutableIntStateOf(0) }
    val measuredHeaderHeightDp = with(density) {
        if (headerHeightPxState.intValue > 0) {
            headerHeightPxState.intValue.toDp()
        } else {
            statusBarTopPadding + defaultHeaderHeight
        }
    }

    val topContentPadding = measuredHeaderHeightDp + extraTopGap
    val bottomContentPadding = navBarClearanceValue(navBarBottomPadding, bottomNavClearance)

    val rampDistancePx = LIQUID_GLASS_RAMP_PX
    val targetGlassProgress by remember(listState, alwaysOnGlass) {
        derivedStateOf {
            if (alwaysOnGlass) {
                1f
            } else {
                val rawScrollPx = if (listState.firstVisibleItemIndex > 0) {
                    rampDistancePx
                } else {
                    listState.firstVisibleItemScrollOffset.toFloat()
                }
                if (rawScrollPx <= 2f) {
                    0f
                } else if (rawScrollPx >= rampDistancePx) {
                    1f
                } else {
                    val fraction = (rawScrollPx / rampDistancePx).coerceIn(0f, 1f)
                    val progress = (fraction * 0.88f + 0.12f).coerceIn(0f, 1f)
                    ((progress * 25f).toInt() / 25f)
                }
            }
        }
    }

    DisposableEffect(frostedBackdropState, tabContentGraphicsLayer) {
        onDispose {
            frostedBackdropState?.unregisterLayer(tabContentGraphicsLayer)
        }
    }

    LaunchedEffect(targetGlassProgress, listState, tabContentGraphicsLayer, isActive) {
        if (isActive && frostedBackdropState != null) {
            frostedBackdropState.targetGlassProgress = targetGlassProgress
            frostedBackdropState.lazyListState = listState
            if (frostedBackdropState.isLayerRecorded(tabContentGraphicsLayer) && !tabContentGraphicsLayer.isReleased) {
                frostedBackdropState.activeContentLayer = tabContentGraphicsLayer
            }
        }
    }

    return remember(
        headerHeightPxState,
        topContentPadding,
        bottomContentPadding,
        targetGlassProgress,
        frostedBackdropState,
        tabContentGraphicsLayer
    ) {
        ScrollAwareGlassLayoutState(
            headerHeightPxState = headerHeightPxState,
            contentPadding = PaddingValues(top = topContentPadding, bottom = bottomContentPadding),
            targetGlassProgress = targetGlassProgress,
            backdropState = frostedBackdropState,
            contentGraphicsLayer = tabContentGraphicsLayer
        )
    }
}

@Composable
fun rememberScrollAwareGlassLayout(
    scrollState: ScrollState,
    defaultHeaderHeight: Dp = 56.dp,
    extraTopGap: Dp = 4.dp,
    bottomNavClearance: Dp = 24.dp,
    isActive: Boolean = true
): ScrollAwareGlassLayoutState {
    val frostedBackdropState = LocalFrostedBackdropState.current
    val tabContentGraphicsLayer = rememberGraphicsLayer()
    val density = LocalDensity.current
    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val headerHeightPxState = remember { mutableIntStateOf(0) }
    val measuredHeaderHeightDp = with(density) {
        if (headerHeightPxState.intValue > 0) {
            headerHeightPxState.intValue.toDp()
        } else {
            statusBarTopPadding + defaultHeaderHeight
        }
    }

    val topContentPadding = measuredHeaderHeightDp + extraTopGap
    val bottomContentPadding = navBarClearanceValue(navBarBottomPadding, bottomNavClearance)

    val rampDistancePx = LIQUID_GLASS_RAMP_PX
    val targetGlassProgress by remember(scrollState) {
        derivedStateOf {
            val rawScrollPx = scrollState.value.toFloat()
            if (rawScrollPx <= 2f) {
                0f
            } else if (rawScrollPx >= rampDistancePx) {
                1f
            } else {
                val fraction = (rawScrollPx / rampDistancePx).coerceIn(0f, 1f)
                val progress = (fraction * 0.88f + 0.12f).coerceIn(0f, 1f)
                ((progress * 25f).toInt() / 25f)
            }
        }
    }

    DisposableEffect(frostedBackdropState, tabContentGraphicsLayer) {
        onDispose {
            frostedBackdropState?.unregisterLayer(tabContentGraphicsLayer)
        }
    }

    LaunchedEffect(targetGlassProgress, tabContentGraphicsLayer, isActive) {
        if (isActive && frostedBackdropState != null) {
            frostedBackdropState.targetGlassProgress = targetGlassProgress
            frostedBackdropState.lazyListState = null
            if (frostedBackdropState.isLayerRecorded(tabContentGraphicsLayer) && !tabContentGraphicsLayer.isReleased) {
                frostedBackdropState.activeContentLayer = tabContentGraphicsLayer
            }
        }
    }

    return remember(
        headerHeightPxState,
        topContentPadding,
        bottomContentPadding,
        targetGlassProgress,
        frostedBackdropState,
        tabContentGraphicsLayer
    ) {
        ScrollAwareGlassLayoutState(
            headerHeightPxState = headerHeightPxState,
            contentPadding = PaddingValues(top = topContentPadding, bottom = bottomContentPadding),
            targetGlassProgress = targetGlassProgress,
            backdropState = frostedBackdropState,
            contentGraphicsLayer = tabContentGraphicsLayer
        )
    }
}

private fun navBarClearanceValue(navBarBottomPadding: Dp, bottomNavClearance: Dp): Dp =
    navBarBottomPadding + bottomNavClearance

@Composable
fun BoxScope.ScrollAwareFixedHeader(
    layoutState: ScrollAwareGlassLayoutState,
    modifier: Modifier = Modifier,
    testTag: String = "shared_fixed_header",
    alwaysFrosted: Boolean = false,
    content: @Composable () -> Unit
) {
    val glassConfig = LocalLiquidGlassConfig.current
    val isHeaderGlassEnabled = glassConfig.enabled && glassConfig.headerEnabled
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val themeColor = LocalThemeColorOption.current
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val isDarkHeader = LocalIsDarkTheme.current ?: (surfaceColor.luminance() < 0.5f)
    val supportsRenderEffectBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val rawTargetProgress = if (alwaysFrosted) 1f else layoutState.targetGlassProgress
    val opacityScale = glassConfig.backdropOpacity.coerceIn(0f, 1f)

    // 100% unified backdrop base matching LiquidGlassBottomNavPill (zero split zones)
    val headerBaseBg = remember(isDarkHeader, surfaceContainerHigh, backgroundColor, primaryColor, isRoyalIndigo, isHeaderGlassEnabled, opacityScale) {
        if (!isHeaderGlassEnabled) {
            if (isDarkHeader) surfaceContainerHigh.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.96f)
        } else if (isDarkHeader) {
            val darkBase = if (isRoyalIndigo) surfaceContainerHigh else lerp(surfaceContainerHigh, primaryColor, 0.06f)
            darkBase.copy(alpha = (0.34f * opacityScale).coerceIn(0f, 0.85f))
        } else {
            val lightBase = if (isRoyalIndigo) Color.White else lerp(Color.White, primaryColor, 0.035f)
            lightBase.copy(alpha = (0.38f * opacityScale).coerceIn(0f, 0.85f))
        }
    }

    // 100% uniform full-header tint matching LiquidGlassBottomNavPill (no dual-band top vs bottom split;
    // bottom edge transition is handled exclusively by the ~6.5% feather mask on FrostedGlassSurface)
    val headerOverlayBrush = remember(
        isDarkHeader,
        supportsRenderEffectBlur,
        isRoyalIndigo,
        primaryColor,
        surfaceContainerHigh,
        isHeaderGlassEnabled,
        opacityScale
    ) {
        if (!isHeaderGlassEnabled) {
            val flatBase = if (isDarkHeader) {
                if (isRoyalIndigo) Color(0xFF1E293B) else lerp(surfaceContainerHigh, primaryColor, 0.07f)
            } else {
                if (isRoyalIndigo) Color.White else lerp(Color.White, primaryColor, 0.03f)
            }
            Brush.verticalGradient(
                listOf(flatBase.copy(alpha = 0.94f), flatBase.copy(alpha = 0.92f))
            )
        } else if (isDarkHeader) {
            val darkTint = if (isRoyalIndigo) Color(0xFF131D2E) else lerp(surfaceContainerHigh, primaryColor, 0.07f)
            val a = if (supportsRenderEffectBlur) (0.20f * opacityScale).coerceIn(0f, 0.48f) else (0.20f + 0.50f * opacityScale)
            Brush.verticalGradient(listOf(darkTint.copy(alpha = a), darkTint.copy(alpha = a)))
        } else {
            val lightTint = if (isRoyalIndigo) Color(0xFFFDFEFE) else lerp(Color(0xFFFDFEFE), primaryColor, 0.045f)
            val a = if (supportsRenderEffectBlur) (0.22f * opacityScale).coerceIn(0f, 0.48f) else (0.20f + 0.50f * opacityScale)
            Brush.verticalGradient(listOf(lightTint.copy(alpha = a), lightTint.copy(alpha = a)))
        }
    }

    Box(
        modifier = modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
    ) {
        FrostedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { layoutState.headerHeightPxState.intValue = it.height }
                .testTag(testTag),
            shape = RoundedCornerShape(0.dp),
            baseBackgroundColor = headerBaseBg,
            overlayBrush = headerOverlayBrush,
            restingTintBrush = if (alwaysFrosted) headerOverlayBrush else null,
            blurRadius = 4.5.dp,
            glassProgressOverride = rawTargetProgress,
            border = null,
            featherBottomEdge = !alwaysFrosted,
            allowGlass = isHeaderGlassEnabled,
            enableRefraction = false,
            useConfigFrost = true
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                content()
            }
        }
    }
}

@Composable
fun FrostedGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(0.dp),
    baseBackgroundColor: Color = MaterialTheme.colorScheme.background,
    overlayBrush: Brush? = null,
    restingTintBrush: Brush? = null,
    blurRadius: Dp = 22.dp,
    glassProgressOverride: Float? = null,
    border: BorderStroke? = null,
    featherBottomEdge: Boolean = false,
    allowGlass: Boolean = true,
    enableRefraction: Boolean = false,
    useConfigFrost: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val glassConfig = LocalLiquidGlassConfig.current
    val backdropState = LocalFrostedBackdropState.current
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val themeColor = LocalThemeColorOption.current
    val density = LocalDensity.current
    var surfaceOffsetInRoot by remember(isDark, themeColor) { mutableStateOf(Offset.Zero) }
    var surfaceSizePx by remember { mutableStateOf(IntSize.Zero) }
    val reducedMotion = rememberReducedMotionEnabled()

    val isGlassActive = allowGlass && glassConfig.enabled
    val rawTargetProgress = glassProgressOverride ?: backdropState?.targetGlassProgress ?: 1f
    val effectiveGlassProgress by animateFloatAsState(
        targetValue = rawTargetProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else LIQUID_GLASS_FADE_MS),
        label = "FrostedGlassProgress"
    )

    val supportsRenderEffectBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val resolvedBlurDp = remember(useConfigFrost, glassConfig.frostPercent, blurRadius) {
        if (useConfigFrost) {
            val frost = glassConfig.frostPercent.coerceIn(0f, 2f)
            val frostNorm = if (frost <= 1f) frost else 1f + (frost - 1f) * 0.45f
            28.dp * frostNorm
        } else {
            blurRadius
        }
    }
    val currentBlurPx = with(density) { (resolvedBlurDp * effectiveGlassProgress).toPx() }
    val quantizedBlurPx = (currentBlurPx * 2f).roundToInt() * 0.5f
    val backdropLayerAlpha = effectiveGlassProgress.coerceIn(0f, 1f)

    val composedRenderEffect = remember(
        supportsRenderEffectBlur,
        isGlassActive,
        quantizedBlurPx,
        glassConfig.vibrancyEnabled,
        glassConfig.saturation,
        glassConfig.brightness,
        glassConfig.contrast,
        glassConfig.refractionEdgeWidth,
        glassConfig.refractionStrength,
        glassConfig.chromaticAberration,
        enableRefraction,
        surfaceSizePx,
        density.density
    ) {
        if (supportsRenderEffectBlur && isGlassActive) {
            buildLiquidGlassRenderEffect(
                blurPxRaw = quantizedBlurPx,
                config = glassConfig,
                enableRefraction = enableRefraction,
                surfaceSizePx = surfaceSizePx,
                density = density.density
            )
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                surfaceOffsetInRoot = coords.positionInRoot()
            }
            .onSizeChanged { surfaceSizePx = it }
            .clip(shape)
            .then(if (border != null && effectiveGlassProgress > 0.05f) Modifier.border(border, shape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        // Blurred backdrop layer + tint (keyed by isDark and themeColor so theme switches never reuse cached backdrop layers)
        key(isDark, themeColor) {
            if (isGlassActive && effectiveGlassProgress > 0.005f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (featherBottomEdge) {
                                Modifier
                                    .graphicsLayer {
                                        compositingStrategy = CompositingStrategy.Offscreen
                                    }
                                    .drawWithContent {
                                        drawContent()
                                        drawRect(
                                            brush = HEADER_FEATHER_BOTTOM_BRUSH,
                                            blendMode = BlendMode.DstIn
                                        )
                                    }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    val surfaceFallbackBg = MaterialTheme.colorScheme.background
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                alpha = backdropLayerAlpha
                                renderEffect = composedRenderEffect
                            }
                            .drawBehind {
                                val listState = backdropState?.lazyListState
                                val activeLayer = backdropState?.activeContentLayer ?: backdropState?.graphicsLayer
                                val scrollRead = (backdropState?.scrollTick ?: 0) +
                                    (backdropState?.backgroundTick ?: 0) +
                                    (listState?.firstVisibleItemIndex ?: 0) +
                                    (listState?.firstVisibleItemScrollOffset ?: 0) +
                                    (if (isDark) 1 else 0) +
                                    themeColor.ordinal
                                if (scrollRead >= 0) {
                                    val bgLayer = backdropState?.backgroundGraphicsLayer
                                    val hasBg = bgLayer != null && !bgLayer.isReleased && backdropState.hasRecordedBackground
                                    val hasActive = backdropState != null &&
                                        activeLayer != null &&
                                        !activeLayer.isReleased &&
                                        backdropState.isLayerRecorded(activeLayer)
                                    if (!hasBg && !hasActive) {
                                        drawRect(color = surfaceFallbackBg)
                                    }
                                    if (hasBg && bgLayer != null) {
                                        val bgDx = backdropState!!.backgroundOriginInRoot.x - surfaceOffsetInRoot.x
                                        val bgDy = backdropState.backgroundOriginInRoot.y - surfaceOffsetInRoot.y
                                        translate(left = bgDx, top = bgDy) {
                                            drawLayer(bgLayer)
                                        }
                                    }
                                    if (hasActive && activeLayer != null) {
                                        val dx = backdropState!!.layerOriginInRoot.x - surfaceOffsetInRoot.x
                                        val dy = backdropState.layerOriginInRoot.y - surfaceOffsetInRoot.y
                                        translate(left = dx, top = dy) {
                                            drawLayer(activeLayer)
                                        }
                                    }
                                }
                            }
                    )

                    // Milky glass base tint drawn OVER blurred backdrop so backdropOpacity visibly modulates translucency
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                alpha = effectiveGlassProgress
                            }
                            .background(baseBackgroundColor)
                    )

                    if (overlayBrush != null) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    alpha = effectiveGlassProgress
                                }
                                .background(overlayBrush)
                        )
                    }
                    if (featherBottomEdge && glassConfig.enabled && glassConfig.hdrModeEnabled && effectiveGlassProgress > 0.04f) {
                        val hdrAccentColor = MaterialTheme.colorScheme.primary
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .drawWithContent {
                                    drawLiquidGlassEdgeReflection(
                                        config = glassConfig,
                                        isDark = isDark,
                                        accentColor = hdrAccentColor,
                                        isCapsule = false,
                                        cornerRadiusPx = 0f,
                                        progress = effectiveGlassProgress
                                    )
                                }
                        )
                    }
                }
            } else if (restingTintBrush != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (featherBottomEdge) {
                                Modifier
                                    .graphicsLayer {
                                        compositingStrategy = CompositingStrategy.Offscreen
                                    }
                                    .drawWithContent {
                                        drawContent()
                                        drawRect(
                                            brush = HEADER_FEATHER_BOTTOM_BRUSH,
                                            blendMode = BlendMode.DstIn
                                        )
                                    }
                            } else {
                                Modifier
                            }
                        )
                        .background(restingTintBrush)
                )
            } else if (!isGlassActive && effectiveGlassProgress > 0.005f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (featherBottomEdge) {
                                Modifier
                                    .graphicsLayer {
                                        compositingStrategy = CompositingStrategy.Offscreen
                                    }
                                    .drawWithContent {
                                        drawContent()
                                        drawRect(
                                            brush = HEADER_FEATHER_BOTTOM_BRUSH,
                                            blendMode = BlendMode.DstIn
                                        )
                                    }
                            } else {
                                Modifier
                            }
                        )
                        .graphicsLayer { alpha = effectiveGlassProgress }
                        .background(baseBackgroundColor.copy(alpha = 0.90f))
                )
            }
        }

        content()
    }
}

/**
 * Shared circular 56.dp "+" Liquid Glass FAB matching the bottom nav bar:
 * synced with LocalLiquidGlassConfig (frost, vibrancy, refraction, depth shadow, highlights).
 */
@Composable
fun LiquidGlassAddFab(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val glassConfig = LocalLiquidGlassConfig.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val reducedMotion = rememberReducedMotionEnabled()
    val supportsRenderEffectBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val fabInteractionSource = remember { MutableInteractionSource() }
    val isFabPressed by fabInteractionSource.collectIsPressedAsState()
    val fabScale by animateFloatAsState(
        targetValue = when {
            reducedMotion -> 1f
            !glassConfig.enabled -> if (isFabPressed) 0.97f else 1f
            isFabPressed -> 0.92f
            else -> 1f
        },
        animationSpec = when {
            reducedMotion -> snap()
            !glassConfig.enabled -> tween(durationMillis = 90, easing = FastOutSlowInEasing)
            else -> spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "liquid_glass_add_fab_press_scale"
    )
    val fabColorSpec = remember(reducedMotion) {
        if (reducedMotion) snap<Color>() else tween<Color>(durationMillis = 260)
    }
    val animatedFabPrimary by animateColorAsState(
        targetValue = primary,
        animationSpec = fabColorSpec,
        label = "liquid_glass_add_fab_primary"
    )
    val animatedFabSecondary by animateColorAsState(
        targetValue = secondary,
        animationSpec = fabColorSpec,
        label = "liquid_glass_add_fab_secondary"
    )
    val fabTopColor = lerp(lerp(animatedFabPrimary, animatedFabSecondary, 0.24f), Color.White, 0.10f)
    val fabCoreColor = animatedFabPrimary
    val fabDeepColor = lerp(animatedFabPrimary, Color.Black, 0.34f)
    val fabHighlightTint = lerp(animatedFabSecondary, Color.White, 0.44f)
    val isLightFabCore = fabCoreColor.luminance() > 0.58f
    val fabIconTint by animateColorAsState(
        targetValue = if (isLightFabCore) Color(0xFF0F172A) else Color.White,
        animationSpec = fabColorSpec,
        label = "liquid_glass_add_fab_icon_tint"
    )
    val useGlass = glassConfig.enabled && supportsRenderEffectBlur
    val fabGlassOverlayBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to fabTopColor.copy(alpha = if (useGlass) (if (isDark) 0.70f else 0.68f) else 0.92f),
            0.48f to fabCoreColor.copy(alpha = if (useGlass) (if (isDark) 0.60f else 0.58f) else 0.88f),
            1.0f to fabDeepColor.copy(alpha = if (useGlass) (if (isDark) 0.76f else 0.74f) else 0.94f)
        )
    )
    val rimAlphaBoost = if (glassConfig.enabled) glassConfig.highlightStrength.coerceIn(0f, 1.8f) else 0.35f
    val fabRimBorder = BorderStroke(
        width = (0.95.dp * if (glassConfig.enabled) glassConfig.highlightWidth.coerceIn(0.4f, 1.8f) else 0.8f),
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = ((if (isDark) 0.72f else 0.92f) * rimAlphaBoost).coerceIn(0f, 1f)),
                0.34f to fabHighlightTint.copy(alpha = ((if (isDark) 0.36f else 0.44f) * rimAlphaBoost).coerceIn(0f, 1f)),
                0.70f to lerp(fabDeepColor, Color.Black, 0.25f).copy(
                    alpha = if (isDark) 0.32f else (if (isLightFabCore) 0.28f else 0.22f)
                ),
                1.0f to Color.White.copy(alpha = ((if (isDark) 0.38f else 0.62f) * rimAlphaBoost).coerceIn(0f, 1f))
            )
        )
    )
    val fabOuterShadowColor = fabDeepColor.copy(
        alpha = when {
            glassConfig.depthEffect -> if (isDark) 0.52f else 0.38f
            else -> if (isDark) 0.38f else 0.26f
        }
    )

    FrostedGlassSurface(
        modifier = modifier
            .size(56.dp)
            .graphicsLayer {
                scaleX = fabScale
                scaleY = fabScale
            }
            .crystalOuterShadow(
                shape = CircleShape,
                color = fabOuterShadowColor,
                blurSpread = if (glassConfig.depthEffect) 18.dp else 12.dp,
                offsetY = if (glassConfig.depthEffect) 8.dp else 4.dp
            )
            .clickable(
                interactionSource = fabInteractionSource,
                indication = ripple(bounded = true, color = fabIconTint),
                onClick = {
                    AppHaptics.performTap(view, hapticsEnabled)
                    onClick()
                }
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = CircleShape,
        baseBackgroundColor = fabCoreColor.copy(alpha = if (isDark) 0.20f else 0.18f),
        overlayBrush = fabGlassOverlayBrush,
        restingTintBrush = fabGlassOverlayBrush,
        blurRadius = 5.5.dp,
        glassProgressOverride = if (glassConfig.enabled) 1f else 0f,
        border = fabRimBorder,
        enableRefraction = true,
        useConfigFrost = true
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithContent {
                    val minDim = size.minDimension
                    val hStrength = if (glassConfig.enabled) glassConfig.highlightStrength.coerceIn(0f, 2f) else 0f
                    val hWidth = if (glassConfig.enabled) glassConfig.highlightWidth.coerceIn(0.4f, 2f) else 1f
                    if (minDim > 0f && hStrength > 0.02f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = ((if (isDark) 0.22f else 0.28f) * hStrength).coerceIn(0f, 0.7f)),
                                    fabHighlightTint.copy(alpha = ((if (isDark) 0.10f else 0.14f) * hStrength).coerceIn(0f, 0.4f)),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.26f, size.height * 0.18f),
                                radius = minDim * 0.48f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    fabHighlightTint.copy(alpha = ((if (isDark) 0.20f else 0.24f) * hStrength).coerceIn(0f, 0.5f)),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.76f, size.height * 0.84f),
                                radius = minDim * 0.42f
                            )
                        )
                    }

                    drawContent()

                    if (minDim > 0f && hStrength > 0.02f) {
                        val hdrBoost = if (glassConfig.hdrModeEnabled) 1.42f else 0.58f
                        val outerArcInset = 0.65.dp.toPx()
                        val outerArcDiameter = (minDim - outerArcInset * 2f).coerceAtLeast(0f)
                        drawArc(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.White.copy(alpha = ((if (isDark) 0.90f else 0.96f) * hStrength * hdrBoost).coerceIn(0f, 1f)),
                                    0.45f to lerp(Color.White, fabHighlightTint, 0.24f).copy(
                                        alpha = ((if (isDark) 0.48f else 0.60f) * hStrength).coerceIn(0f, 0.9f)
                                    ),
                                    0.82f to Color.White.copy(alpha = ((if (isDark) 0.12f else 0.20f) * hStrength).coerceIn(0f, 0.5f)),
                                    1.0f to Color.Transparent
                                ),
                                center = Offset(size.width * 0.26f, size.height * 0.10f),
                                radius = minDim * 0.58f
                            ),
                            startAngle = 160f,
                            sweepAngle = if (glassConfig.highlightStyle == HighlightStyle.SPECULAR_RIM) 360f else 185f,
                            useCenter = false,
                            topLeft = Offset(outerArcInset, outerArcInset),
                            size = Size(outerArcDiameter, outerArcDiameter),
                            style = Stroke(width = (1.35.dp.toPx() * hWidth).coerceAtLeast(0.6f), cap = StrokeCap.Round)
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = contentDescription,
                tint = fabIconTint,
                modifier = Modifier.size(27.dp)
            )
        }
    }
}

package com.example.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeColorOption
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.ambientPalette
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.util.AppStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Concise, snappy (~1.15s + ~220ms exit fade = ~1.37s total) animated splash screen
 * for Hishab Pati. Features the standalone layered wallet emblem (green card, light-blue card,
 * and blue wallet with white ৳ symbol) with zero outer box, border, or shadow artifact,
 * theme-harmonized Light/Dark background, and dual-script typography.
 */
@Composable
fun SplashScreen(
    themeColor: ThemeColorOption,
    isDark: Boolean,
    language: AppLanguage,
    onSplashFinished: () -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val initialWalletOffsetPx = remember(density) { with(density) { 8.dp.toPx() } }
    val initialTitleOffsetPx = remember(density) { with(density) { 6.dp.toPx() } }
    val initialTaglineOffsetPx = remember(density) { with(density) { 5.dp.toPx() } }

    // Core choreography animatables (all finish within ~600ms)
    val walletAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val walletScale = remember { Animatable(if (reducedMotion) 1f else 0.90f) }
    val walletOffsetY = remember { Animatable(if (reducedMotion) 0f else initialWalletOffsetPx) }

    val lightBlueCardProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val greenCardProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    val titleAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val titleOffsetY = remember { Animatable(if (reducedMotion) 0f else initialTitleOffsetPx) }

    val taglineAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val taglineOffsetY = remember { Animatable(if (reducedMotion) 0f else initialTaglineOffsetPx) }

    val footerAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            delay(600L)
            onSplashFinished()
            return@LaunchedEffect
        }

        val softOutEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

        // 1. Wallet enters & settles smoothly (0ms - 340ms)
        launch {
            walletAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
        }
        launch {
            walletScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            walletOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 340, easing = softOutEasing)
            )
        }

        // 2. Light-blue card slides up softly from inside the wallet (100ms - 520ms)
        launch {
            delay(100L)
            lightBlueCardProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = 380f
                )
            )
        }

        // 3. Green card slides up slightly behind it and settles cleanly (160ms - 600ms)
        launch {
            delay(160L)
            greenCardProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = 350f
                )
            )
        }

        // 4. Title quickly fades in (200ms - 490ms)
        launch {
            delay(200L)
            titleAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 290, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(200L)
            titleOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 310, easing = softOutEasing)
            )
        }

        // 5. Tagline fades in right beneath title (280ms - 560ms)
        launch {
            delay(280L)
            taglineAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(280L)
            taglineOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 290, easing = softOutEasing)
            )
        }

        // 6. Subtle loading indicator & footer fade in cleanly (330ms - 590ms)
        launch {
            delay(330L)
            footerAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
        }

        // Hold briefly after settle so total visible duration + 220ms exit fade stays ~1.35s
        delay(1140L)
        onSplashFinished()
    }

    val palette = remember(themeColor) { themeColor.ambientPalette() }
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryCtaGradient = LocalPrimaryCtaGradient.current

    val taglineText = AppStrings.t("app_tagline", language)
    val footerText = AppStrings.t("app_footer", language)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("splash_screen")
    ) {
        // Clean, seamless theme-harmonized Light/Dark background
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (isDark) {
                val darkStops = if (isRoyalIndigo) {
                    listOf(Color(0xFF090D16), Color(0xFF0E1629), Color(0xFF0B132B))
                } else {
                    palette.darkGradientStops
                }
                drawRect(brush = Brush.verticalGradient(darkStops))
                // Very subtle atmospheric radial glow behind the wallet
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.16f),
                            primaryColor.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.43f),
                        radius = size.minDimension * 0.58f
                    ),
                    radius = size.minDimension * 0.58f,
                    center = Offset(size.width * 0.5f, size.height * 0.43f)
                )
            } else {
                val lightCanvas = if (isRoyalIndigo) Color(0xFFF9FBFF) else palette.lightCanvas
                val topTint = if (isRoyalIndigo) {
                    Color(0xFFEEF3FF)
                } else {
                    palette.lightAuroraStops.firstOrNull() ?: lightCanvas
                }
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topTint.copy(alpha = 0.55f), lightCanvas, Color.White)
                    )
                )
                // Ultra-soft luminous top halo so the standalone wallet pops cleanly
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.42f),
                        radius = size.minDimension * 0.52f
                    ),
                    radius = size.minDimension * 0.52f,
                    center = Offset(size.width * 0.5f, size.height * 0.42f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.weight(1.05f))

                // Standalone Animated Wallet Emblem (NO white box, border, or shadow artifact)
                AnimatedWalletEmblem(
                    lightBlueCardProgress = lightBlueCardProgress.value,
                    greenCardProgress = greenCardProgress.value,
                    modifier = Modifier
                        .size(134.dp)
                        .graphicsLayer {
                            alpha = walletAlpha.value
                            scaleX = walletScale.value
                            scaleY = walletScale.value
                            translationY = walletOffsetY.value
                        }
                        .semantics { contentDescription = "Hishab Pati wallet logo" }
                        .testTag("splash_wallet_logo")
                )

                Spacer(modifier = Modifier.height(18.dp))

                // App Name — always Outfit for English/Latin text even when Bangla is selected
                Text(
                    text = "Hishab Pati",
                    fontFamily = OutfitFontFamily,
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = titleAlpha.value
                            translationY = titleOffsetY.value
                        }
                        .testTag("splash_title")
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Localized Tagline — Noto Sans Bengali for Bengali, Outfit for English
                Text(
                    text = taglineText,
                    fontFamily = bilingualFontFamily(taglineText, fallback = OutfitFontFamily),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = taglineAlpha.value
                            translationY = taglineOffsetY.value
                        }
                        .testTag("splash_tagline")
                )

                Spacer(modifier = Modifier.weight(1.25f))

                // Bottom Loading Indicator & Footer
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .padding(bottom = 26.dp)
                        .graphicsLayer { alpha = footerAlpha.value }
                ) {
                    SplashLoadingBar(
                        isDark = isDark,
                        accentBrush = primaryCtaGradient,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.testTag("splash_loading_indicator")
                    )

                    Text(
                        text = footerText,
                        fontFamily = bilingualFontFamily(footerText, fallback = OutfitFontFamily),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = if (isDark) 0.78f else 0.82f
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("splash_footer")
                    )
                }
            }
        }
    }
}

/**
 * Pure transparent-background layered vector rendering of the Hishab Pati wallet logo:
 * - Back emerald-mint card sliding smoothly up out of the wallet
 * - Middle sky-blue card sliding smoothly up out of the wallet
 * - Front vibrant azure-to-indigo wallet body with glossy upper wave sheen,
 *   plump white Taka (৳) glyph, and right clasp flap with white circular snap button.
 *
 * Strictly zero outer box, container border, or exterior shadow artifact.
 */
@Composable
private fun AnimatedWalletEmblem(
    lightBlueCardProgress: Float,
    greenCardProgress: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension
        val offsetX = (size.width - s) / 2f
        val offsetY = (size.height - s) / 2f

        translate(left = offsetX, top = offsetY) {
            val walletLeft = 0.105f * s
            val walletTop = 0.345f * s
            val walletWidth = 0.755f * s
            val walletHeight = 0.515f * s
            val walletRight = walletLeft + walletWidth
            val walletBottom = walletTop + walletHeight
            val walletRadius = 0.115f * s

            // Clip region for the tucked cards so they emerge cleanly from inside the wallet
            // and never poke below the wallet's lower edge during the upward slide.
            clipRect(
                left = 0f,
                top = -0.05f * s,
                right = s,
                bottom = walletTop + walletHeight * 0.72f
            ) {
                // 1. Back Card (Green -> Teal-Emerald gradient)
                val greenSlideOffset = (1f - greenCardProgress) * 0.20f * s
                val greenAngle = -17.5f + (1f - greenCardProgress) * 5.5f
                val greenCenterX = 0.49f * s
                val greenCenterY = 0.405f * s + greenSlideOffset
                val greenW = 0.595f * s
                val greenH = 0.34f * s
                val greenCorner = 0.068f * s

                rotate(
                    degrees = greenAngle,
                    pivot = Offset(greenCenterX, greenCenterY)
                ) {
                    val cardTopLeft = Offset(greenCenterX - greenW / 2f, greenCenterY - greenH / 2f)
                    val cardSize = Size(greenW, greenH)

                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0xFF00CB6A),
                                0.38f to Color(0xFF10DA8E),
                                0.72f to Color(0xFF0FA8A0),
                                1.00f to Color(0xFF065E8A)
                            ),
                            start = cardTopLeft,
                            end = Offset(cardTopLeft.x + greenW, cardTopLeft.y + greenH * 0.65f)
                        ),
                        topLeft = cardTopLeft,
                        size = cardSize,
                        cornerRadius = CornerRadius(greenCorner, greenCorner)
                    )

                    // Subtle top-edge luminous mint highlight
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF8CFFCB).copy(alpha = 0.60f),
                                Color.Transparent
                            ),
                            startY = cardTopLeft.y,
                            endY = cardTopLeft.y + greenH * 0.28f
                        ),
                        topLeft = cardTopLeft,
                        size = cardSize,
                        cornerRadius = CornerRadius(greenCorner, greenCorner),
                        style = Stroke(width = 0.011f * s)
                    )
                }

                // 2. Middle Card (Luminous Light-Blue gradient)
                val blueSlideOffset = (1f - lightBlueCardProgress) * 0.16f * s
                val blueAngle = -12.5f + (1f - lightBlueCardProgress) * 4.0f
                val blueCenterX = 0.50f * s
                val blueCenterY = 0.45f * s + blueSlideOffset
                val blueW = 0.56f * s
                val blueH = 0.305f * s
                val blueCorner = 0.062f * s

                rotate(
                    degrees = blueAngle,
                    pivot = Offset(blueCenterX, blueCenterY)
                ) {
                    val cardTopLeft = Offset(blueCenterX - blueW / 2f, blueCenterY - blueH / 2f)
                    val cardSize = Size(blueW, blueH)

                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0xFFCCEEFF),
                                0.32f to Color(0xFF8BD1FF),
                                0.72f to Color(0xFF53AEFF),
                                1.00f to Color(0xFF3390FF)
                            ),
                            start = cardTopLeft,
                            end = Offset(cardTopLeft.x + blueW * 0.85f, cardTopLeft.y + blueH)
                        ),
                        topLeft = cardTopLeft,
                        size = cardSize,
                        cornerRadius = CornerRadius(blueCorner, blueCorner)
                    )

                    // Crisp icy top-edge highlight separating it cleanly from the green card
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.78f),
                                Color.Transparent
                            ),
                            startY = cardTopLeft.y,
                            endY = cardTopLeft.y + blueH * 0.30f
                        ),
                        topLeft = cardTopLeft,
                        size = cardSize,
                        cornerRadius = CornerRadius(blueCorner, blueCorner),
                        style = Stroke(width = 0.012f * s)
                    )
                }
            }

            // 3. Front Layer: Blue Wallet Body (strictly self-contained, zero external shadow)
            val walletPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(walletLeft, walletTop, walletRight, walletBottom),
                        cornerRadius = CornerRadius(walletRadius, walletRadius)
                    )
                )
            }

            drawPath(
                path = walletPath,
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF1A9EFF),
                        0.38f to Color(0xFF0A7BFF),
                        0.76f to Color(0xFF1C53FA),
                        1.00f to Color(0xFF4737F5)
                    ),
                    start = Offset(walletLeft, walletTop),
                    end = Offset(walletRight, walletBottom)
                )
            )

            // Interior wallet surface details (strictly clipped inside the wallet silhouette)
            clipPath(walletPath) {
                // Glossy curved diagonal light-reflection sweep across upper wallet face
                val sheenPath = Path().apply {
                    moveTo(walletLeft - 0.02f * s, walletTop - 0.02f * s)
                    lineTo(walletRight + 0.02f * s, walletTop - 0.02f * s)
                    lineTo(walletRight + 0.02f * s, walletTop + walletHeight * 0.56f)
                    cubicTo(
                        walletLeft + walletWidth * 0.62f,
                        walletTop + walletHeight * 0.34f,
                        walletLeft + walletWidth * 0.28f,
                        walletTop + walletHeight * 0.24f,
                        walletLeft - 0.02f * s,
                        walletTop + walletHeight * 0.44f
                    )
                    close()
                }
                drawPath(
                    path = sheenPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF69CCFF).copy(alpha = 0.26f),
                            Color(0xFF39A9FF).copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        start = Offset(walletLeft, walletTop),
                        end = Offset(walletRight, walletTop + walletHeight * 0.55f)
                    )
                )

                // Soft interior clasp shadow cast ONLY on the wallet face
                val claspLeft = 0.635f * s
                val claspTop = 0.510f * s
                val claspHeight = 0.190f * s
                val claspShadowPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = claspLeft - 0.012f * s,
                            top = claspTop + 0.016f * s,
                            right = walletRight + 0.05f * s,
                            bottom = claspTop + claspHeight + 0.024f * s,
                            topLeftCornerRadius = CornerRadius(claspHeight / 2f, claspHeight / 2f),
                            bottomLeftCornerRadius = CornerRadius(claspHeight / 2f, claspHeight / 2f),
                            topRightCornerRadius = CornerRadius(0.03f * s, 0.03f * s),
                            bottomRightCornerRadius = CornerRadius(0.03f * s, 0.03f * s)
                        )
                    )
                }
                drawPath(
                    path = claspShadowPath,
                    color = Color(0xFF071F78).copy(alpha = 0.24f)
                )

                // Subtle top specular rim bevel inside wallet top edge
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.50f),
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        startY = walletTop,
                        endY = walletTop + walletHeight * 0.42f
                    ),
                    topLeft = Offset(walletLeft + 0.006f * s, walletTop + 0.006f * s),
                    size = Size(walletWidth - 0.012f * s, walletHeight - 0.012f * s),
                    cornerRadius = CornerRadius(walletRadius - 0.006f * s, walletRadius - 0.006f * s),
                    style = Stroke(width = 0.013f * s)
                )
            }

            // 4. Right-Side Clasp Flap & White Snap Button
            val claspLeft = 0.635f * s
            val claspRight = 0.905f * s
            val claspTop = 0.508f * s
            val claspHeight = 0.192f * s
            val claspBottom = claspTop + claspHeight
            val claspLeftRadius = claspHeight / 2f
            val claspRightRadius = 0.034f * s

            val claspPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = claspLeft,
                        top = claspTop,
                        right = claspRight,
                        bottom = claspBottom,
                        topLeftCornerRadius = CornerRadius(claspLeftRadius, claspLeftRadius),
                        bottomLeftCornerRadius = CornerRadius(claspLeftRadius, claspLeftRadius),
                        topRightCornerRadius = CornerRadius(claspRightRadius, claspRightRadius),
                        bottomRightCornerRadius = CornerRadius(claspRightRadius, claspRightRadius)
                    )
                )
            }

            drawPath(
                path = claspPath,
                brush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF2FA7FF),
                        0.50f to Color(0xFF0E79FF),
                        1.00f to Color(0xFF1F53F8)
                    ),
                    start = Offset(claspLeft, claspTop),
                    end = Offset(claspRight, claspBottom)
                )
            )

            // Crisp top highlight on the clasp flap
            clipPath(claspPath) {
                drawPath(
                    path = claspPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.56f),
                            Color.Transparent
                        ),
                        startY = claspTop,
                        endY = claspTop + claspHeight * 0.48f
                    ),
                    style = Stroke(width = 0.012f * s)
                )
            }

            // Clean white circular button on the clasp
            val buttonCenter = Offset(claspLeft + claspHeight * 0.52f, claspTop + claspHeight * 0.5f)
            val buttonRadius = 0.044f * s
            drawCircle(
                color = Color(0xFF0A2E9C).copy(alpha = 0.16f),
                radius = buttonRadius,
                center = Offset(buttonCenter.x, buttonCenter.y + 0.008f * s)
            )
            drawCircle(
                color = Color.White,
                radius = buttonRadius,
                center = buttonCenter
            )

            // 5. White Bengali Taka (৳) Symbol on the left-center of the wallet face
            val takaMainPath = Path().apply {
                // Rounded top-left hook curving smoothly into the vertical stem
                moveTo(0.296f * s, 0.528f * s)
                cubicTo(
                    0.314f * s, 0.494f * s,
                    0.362f * s, 0.502f * s,
                    0.362f * s, 0.556f * s
                )
                // Vertical stem
                lineTo(0.362f * s, 0.658f * s)
                // Plump rounded bottom U-bowl curving up to the right
                cubicTo(
                    0.362f * s, 0.724f * s,
                    0.448f * s, 0.726f * s,
                    0.448f * s, 0.662f * s
                )
                // Signature inward curl at bottom-right
                cubicTo(
                    0.448f * s, 0.628f * s,
                    0.412f * s, 0.622f * s,
                    0.405f * s, 0.646f * s
                )
            }
            val takaCrossbarPath = Path().apply {
                moveTo(0.318f * s, 0.586f * s)
                lineTo(0.450f * s, 0.586f * s)
            }
            val takaStroke = Stroke(
                width = 0.044f * s,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )

            // Subtle depth shadow strictly inside the wallet face under the ৳ symbol
            translate(left = 0.007f * s, top = 0.013f * s) {
                drawPath(
                    path = takaMainPath,
                    color = Color(0xFF072385).copy(alpha = 0.24f),
                    style = takaStroke
                )
                drawPath(
                    path = takaCrossbarPath,
                    color = Color(0xFF072385).copy(alpha = 0.24f),
                    style = takaStroke
                )
            }

            // Crisp pure white ৳ symbol
            drawPath(
                path = takaMainPath,
                color = Color.White,
                style = takaStroke
            )
            drawPath(
                path = takaCrossbarPath,
                color = Color.White,
                style = takaStroke
            )
        }
    }
}

/**
 * Minimal, slim capsule loading bar with a smooth theme-tinted sweep.
 */
@Composable
private fun SplashLoadingBar(
    isDark: Boolean,
    accentBrush: Brush,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.14f)

    val sweepProgress = if (reducedMotion) {
        0.28f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "splash_loading_sweep")
        val progress by infiniteTransition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 820, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "splash_loading_progress"
        )
        progress
    }

    Box(
        modifier = modifier
            .width(56.dp)
            .height(3.5.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.44f)
                .graphicsLayer {
                    translationX = sweepProgress * (56.dp.toPx())
                }
                .clip(CircleShape)
                .background(accentBrush)
        )
    }
}

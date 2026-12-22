package com.example.ui.screens.accounts

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WalletCardDesign
import com.example.data.model.AccountType
import com.example.ui.components.rememberReducedMotionEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TWO_PI_F = (2.0 * PI).toFloat()

/**
 * Computes a dynamic multi-stop 3D light-source gradient directly from the card's [baseColor]:
 * Brighter top-left light-catch tint -> rich true mid-tone -> deep saturated bottom-right shadow tone.
 * Preserves hue fidelity while ensuring crisp >= 4.5:1 contrast for white typography.
 */
internal fun buildAccountCardGradient(
    baseColor: Color,
    type: AccountType? = null,
    alpha: Float = 1f
): List<Color> {
    when (baseColor) {
        BankAmberMid, BankAmberDeep, BankAmberHighlight -> return listOf(
            Color(0xFFEB900A).copy(alpha = alpha),
            BankAmberMid.copy(alpha = alpha),
            Color(0xFFB45309).copy(alpha = alpha),
            BankAmberDeep.copy(alpha = alpha)
        )
        CreditSlateMid, CreditSlateDeep -> return listOf(
            CreditSlateMid.copy(alpha = alpha),
            Color(0xFF364459).copy(alpha = alpha),
            Color(0xFF283548).copy(alpha = alpha),
            CreditSlateDeep.copy(alpha = alpha)
        )
        BankIndigoBase, BankIndigoDeep, BankIndigoHighlight -> return listOf(
            BankIndigoHighlight.copy(alpha = alpha),
            Color(0xFF4252B4).copy(alpha = alpha),
            BankIndigoBase.copy(alpha = alpha),
            BankIndigoDeep.copy(alpha = alpha)
        )
        CreditAmberBase, CreditBronzeDeep -> return listOf(
            CreditAmberBase.copy(alpha = alpha),
            Color(0xFFA0480B).copy(alpha = alpha),
            Color(0xFF8C3E0D).copy(alpha = alpha),
            CreditBronzeDeep.copy(alpha = alpha)
        )
        CashEmeraldBase, CashEmeraldDeep -> return listOf(
            CashEmeraldBase.copy(alpha = alpha),
            Color(0xFF0A996C).copy(alpha = alpha),
            Color(0xFF077B58).copy(alpha = alpha),
            CashEmeraldDeep.copy(alpha = alpha)
        )
        MfsMagentaBase, MfsMagentaDeep -> return listOf(
            MfsMagentaBase.copy(alpha = alpha),
            Color(0xFFC62169).copy(alpha = alpha),
            Color(0xFFB11B5B).copy(alpha = alpha),
            MfsMagentaDeep.copy(alpha = alpha)
        )
    }
    if (isMetallicGoldCard(baseColor)) {
        return buildMetallicGoldCardGradient(alpha)
    }
    val lum = baseColor.luminance()
    if (lum > 0.48f) {
        // Light metallic surfaces (e.g. Pearl Silver #D8DCE2): keep clean silver sheen for dark typography
        val lightCatch = lerp(baseColor, Color.White, 0.34f)
        val richMid = lerp(baseColor, Color(0xFF475569), 0.08f)
        val deepEdge = lerp(baseColor, Color(0xFF334155), 0.18f)
        return listOf(
            lightCatch.copy(alpha = alpha),
            baseColor.copy(alpha = alpha),
            richMid.copy(alpha = alpha),
            deepEdge.copy(alpha = alpha)
        )
    }

    val anchoredBase = if (lum > 0.33f) {
        lerp(baseColor, Color(0xFF0F172A), 0.18f)
    } else {
        baseColor
    }

    val lightCatch = when (type) {
        AccountType.CREDIT_CARD -> lerp(anchoredBase, Color.White, 0.14f)
        AccountType.BANK -> lerp(anchoredBase, Color.White, 0.18f)
        AccountType.MFS -> lerp(anchoredBase, Color.White, 0.16f)
        AccountType.CASH -> lerp(anchoredBase, Color.White, 0.15f)
        AccountType.OTHER, null -> lerp(anchoredBase, Color.White, 0.17f)
    }

    val deepShadow = when (type) {
        AccountType.CREDIT_CARD -> lerp(anchoredBase, Color(0xFF050810), 0.50f)
        AccountType.BANK -> lerp(anchoredBase, Color(0xFF070E1E), 0.42f)
        AccountType.MFS -> lerp(anchoredBase, Color(0xFF090D1A), 0.38f)
        AccountType.CASH -> lerp(anchoredBase, Color(0xFF061210), 0.36f)
        AccountType.OTHER, null -> lerp(anchoredBase, Color(0xFF0A0F24), 0.44f)
    }

    val richMid = lerp(anchoredBase, deepShadow, 0.12f)

    return listOf(
        lightCatch.copy(alpha = alpha),
        anchoredBase.copy(alpha = alpha),
        richMid.copy(alpha = alpha),
        deepShadow.copy(alpha = alpha)
    )
}

internal val BankAmberDeep = Color(0xFF92400E)
internal val BankAmberMid = Color(0xFFD97706)
internal val BankAmberHighlight = Color(0xFFF59E0B)
internal val CreditSlateDeep = Color(0xFF1E293B)
internal val CreditSlateMid = Color(0xFF475569)

internal val BankIndigoDeep = Color(0xFF1E2A78)
internal val BankIndigoBase = Color(0xFF2E3FA8)
internal val BankIndigoHighlight = Color(0xFF5C6BC0)
internal val CreditBronzeDeep = Color(0xFF78350F)
internal val CreditAmberBase = Color(0xFFB45309)
internal val CashEmeraldDeep = Color(0xFF065F46)
internal val CashEmeraldBase = Color(0xFF10B981)
internal val MfsMagentaDeep = Color(0xFF9D174D)
internal val MfsMagentaBase = Color(0xFFDB2777)

internal val ChampagneGoldBase = Color(0xFF8C6218)
internal val ChampagneGoldMid = Color(0xFFC89B3C)
internal val ChampagneGoldHighlight = Color(0xFFF3D57E)

internal fun isMetallicGoldCard(baseColor: Color): Boolean =
    baseColor == ChampagneGoldMid ||
        baseColor == ChampagneGoldBase ||
        baseColor == ChampagneGoldHighlight

/**
 * Metallic Champagne Gold Bank card gradient (#F3D57E highlight -> #E2BE5B -> #C89B3C mid -> #8C6218 base)
 * engineered for rich brushed-gold depth and crisp dark espresso ink contrast.
 */
internal fun buildMetallicGoldCardGradient(alpha: Float = 1f): List<Color> = listOf(
    ChampagneGoldHighlight.copy(alpha = alpha),
    Color(0xFFE2BE5B).copy(alpha = alpha),
    ChampagneGoldMid.copy(alpha = alpha),
    ChampagneGoldBase.copy(alpha = alpha)
)

private val UpayBrandYellow = Color(0xFFF9D800)
private val UpayLegacyBlue = Color(0xFF005BAC)
private val GPayBrandIndigo = Color(0xFF2E3583)
private val GPayLegacyBlue = Color(0xFF1A73E8)
private val IPayBrandTeal = Color(0xFF009886)
private val DMoneyBrandOrange = Color(0xFFF38E1D)
private val PathaoPayBrandBlue = Color(0xFF3A7FD5)

internal fun isUpayBrandCard(
    type: AccountType,
    provider: String,
    baseColor: Color
): Boolean {
    if (type != AccountType.MFS) return false
    if (!provider.contains("upay", ignoreCase = true)) return false
    return baseColor == UpayBrandYellow || baseColor == UpayLegacyBlue
}

internal fun isGPayBrandCard(
    type: AccountType,
    provider: String,
    baseColor: Color
): Boolean {
    if (type != AccountType.MFS) return false
    if (!provider.contains("gpay", ignoreCase = true)) return false
    return baseColor == GPayBrandIndigo || baseColor == GPayLegacyBlue
}

internal fun isIPayBrandCard(
    type: AccountType,
    provider: String,
    baseColor: Color
): Boolean {
    if (type != AccountType.MFS) return false
    if (!provider.contains("ipay", ignoreCase = true)) return false
    return baseColor == IPayBrandTeal
}

internal fun isDMoneyBrandCard(
    type: AccountType,
    provider: String,
    baseColor: Color
): Boolean {
    if (type != AccountType.MFS) return false
    if (!provider.contains("d money", ignoreCase = true) && !provider.contains("dmoney", ignoreCase = true)) return false
    return baseColor == DMoneyBrandOrange
}

internal fun isPathaoPayBrandCard(
    type: AccountType,
    provider: String,
    baseColor: Color
): Boolean {
    if (type != AccountType.MFS) return false
    if (!provider.contains("pathao", ignoreCase = true)) return false
    return baseColor == PathaoPayBrandBlue
}

/**
 * Upay official yellow-focused card gradient (#FEE918 -> #F9D800 -> #ECC600 -> #E2BA00).
 * Supporting Upay blue (#165BA6 / #104C8E) accent is layered cleanly via [MfsBrandAccentOverlay]
 * so the main card body remains bright, crisp yellow without muddy sRGB green/olive banding.
 */
internal fun buildUpayCardGradient(alpha: Float = 1f): List<Color> = listOf(
    Color(0xFFFEE918).copy(alpha = alpha),
    Color(0xFFF9D800).copy(alpha = alpha),
    Color(0xFFECC600).copy(alpha = alpha),
    Color(0xFFE2BA00).copy(alpha = alpha)
)

/**
 * GPay harmonious brand gradient anchored in GPay's official palette
 * (#00A49A teal, #2E3583 / #2A317F deep indigo-blue, #7A2E8E purple),
 * complemented by subtle #18A5DF cyan and #F59B1A warm amber-orange highlights via [MfsBrandAccentOverlay].
 */
internal fun buildGPayCardGradient(alpha: Float = 1f): List<Color> = listOf(
    Color(0xFF0A8F89).copy(alpha = alpha),
    Color(0xFF2E3583).copy(alpha = alpha),
    Color(0xFF2A317F).copy(alpha = alpha),
    Color(0xFF6B2880).copy(alpha = alpha)
)

/**
 * iPay brand teal gradient (#12AF9C -> #009886 -> #007C6D -> #006357).
 */
internal fun buildIPayCardGradient(alpha: Float = 1f): List<Color> = listOf(
    Color(0xFF12AF9C).copy(alpha = alpha),
    Color(0xFF009886).copy(alpha = alpha),
    Color(0xFF007C6D).copy(alpha = alpha),
    Color(0xFF006357).copy(alpha = alpha)
)

/**
 * D Money warm lotus gradient (#F38E1D -> #EB5824 -> #D94618 -> #BA3510) paired with
 * luminous #FBC00E golden-yellow highlight glow via [MfsBrandAccentOverlay] for crisp white text contrast.
 */
internal fun buildDMoneyCardGradient(alpha: Float = 1f): List<Color> = listOf(
    Color(0xFFF38E1D).copy(alpha = alpha),
    Color(0xFFEB5824).copy(alpha = alpha),
    Color(0xFFD94618).copy(alpha = alpha),
    Color(0xFFBA3510).copy(alpha = alpha)
)

/**
 * Pathao Pay brand cobalt-to-slate gradient (#5898E6 -> #3A7FD5 -> #2F5E9B -> #2A3B4C).
 */
internal fun buildPathaoPayCardGradient(alpha: Float = 1f): List<Color> = listOf(
    Color(0xFF5898E6).copy(alpha = alpha),
    Color(0xFF3A7FD5).copy(alpha = alpha),
    Color(0xFF2F5E9B).copy(alpha = alpha),
    Color(0xFF2A3B4C).copy(alpha = alpha)
)

/**
 * Subtle multi-tone brand accent lighting layered over the base gradient for bespoke MFS cards.
 */
@Composable
internal fun MfsBrandAccentOverlay(
    isUpayBrand: Boolean,
    isGPayBrand: Boolean,
    isIPayBrand: Boolean = false,
    isDMoneyBrand: Boolean = false,
    isPathaoPayBrand: Boolean = false,
    alpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    if (!isUpayBrand && !isGPayBrand && !isIPayBrand && !isDMoneyBrand && !isPathaoPayBrand) return
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val maxDim = maxOf(w, h)

        if (isUpayBrand) {
            // Subtle supporting Upay blue (#104C8E / #165BA6) accent anchored on the right edge
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF104C8E).copy(alpha = 0.42f * alpha),
                        0.38f to Color(0xFF165BA6).copy(alpha = 0.22f * alpha),
                        0.72f to Color(0xFF165BA6).copy(alpha = 0.06f * alpha),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(w * 0.96f, h * 0.98f),
                    radius = maxDim * 0.56f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF165BA6).copy(alpha = 0.16f * alpha),
                        0.55f to Color(0xFF165BA6).copy(alpha = 0.04f * alpha),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(w * 0.94f, h * 0.08f),
                    radius = maxDim * 0.34f
                )
            )
        } else if (isGPayBrand) {
            // Top-left GPay teal & cyan (#00A49A / #18A5DF) luminosity
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF18A5DF).copy(alpha = 0.28f * alpha),
                        0.42f to Color(0xFF00A49A).copy(alpha = 0.16f * alpha),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(w * 0.12f, h * 0.10f),
                    radius = maxDim * 0.55f
                )
            )
            // Upper-right warm GPay orange-yellow (#F59B1A) accent glow
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFFF59B1A).copy(alpha = 0.32f * alpha),
                        0.48f to Color(0xFFF59B1A).copy(alpha = 0.10f * alpha),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(w * 0.88f, h * 0.16f),
                    radius = maxDim * 0.44f
                )
            )
            // Bottom-right GPay purple (#7A2E8E) depth
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF7A2E8E).copy(alpha = 0.30f * alpha),
                        0.50f to Color(0xFF7A2E8E).copy(alpha = 0.10f * alpha),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(w * 0.90f, h * 0.92f),
                    radius = maxDim * 0.52f
                )
            )
        } else if (isIPayBrand) {
            // Luminous top-left #12AF9C teal highlight + deep #007C6D bottom-right anchor
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF12AF9C).copy(alpha = 0.32f * alpha),
                        0.50f to Color(0xFF009886).copy(alpha = 0.12f * alpha),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(w * 0.14f, h * 0.12f),
                    radius = maxDim * 0.54f
                )
            )
        } else if (isDMoneyBrand) {
            // Warm golden-yellow #FBC00E lotus glow on upper-right & upper-center without washing out text
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFFFBC00E).copy(alpha = 0.44f * alpha),
                        0.45f to Color(0xFFF38E1D).copy(alpha = 0.20f * alpha),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(w * 0.82f, h * 0.14f),
                    radius = maxDim * 0.52f
                )
            )
            // Rich #EB5824 burnt-orange bottom-right lotus depth
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFFEB5824).copy(alpha = 0.28f * alpha),
                        0.55f to Color(0xFFEB5824).copy(alpha = 0.08f * alpha),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(w * 0.88f, h * 0.92f),
                    radius = maxDim * 0.48f
                )
            )
        } else if (isPathaoPayBrand) {
            // Crisp #5898E6 top-left blue light catch + #2A3B4C slate anchor at bottom-right
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF5898E6).copy(alpha = 0.34f * alpha),
                        0.48f to Color(0xFF3A7FD5).copy(alpha = 0.12f * alpha),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(w * 0.14f, h * 0.12f),
                    radius = maxDim * 0.54f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF2A3B4C).copy(alpha = 0.42f * alpha),
                        0.52f to Color(0xFF2A3B4C).copy(alpha = 0.14f * alpha),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(w * 0.92f, h * 0.92f),
                    radius = maxDim * 0.56f
                )
            )
        }
    }
}

/**
 * Crisp 3D physical bevel & specular edge rim brush transitioning diagonally from
 * bright top-left specular white (0.38f) -> soft mid-edge (0.12f) -> subtle dark bottom-right bevel (0.20f).
 */
internal fun build3DSpecularRimBrush(): Brush = Brush.linearGradient(
    0.00f to Color.White.copy(alpha = 0.38f),
    0.34f to Color.White.copy(alpha = 0.14f),
    0.58f to Color.White.copy(alpha = 0.05f),
    0.80f to Color.Black.copy(alpha = 0.08f),
    1.00f to Color.Black.copy(alpha = 0.20f),
    start = Offset.Zero,
    end = Offset.Infinite
)

/**
 * Dimensional 3D physical card studio lighting & subtle diagonal soft light/shadow sheen band:
 * - Feathered diagonal light-to-shadow ribbon sweeping smoothly across the card for realistic depth
 * - Subtle top-left catch-light & bottom-right ambient vignette preserving crisp text/logo contrast
 */
@Composable
internal fun Card3DLightingOverlay(
    isLightSurface: Boolean = false,
    darkShadowTint: Color = Color(0xFF104C8E),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val shadowTint = if (isLightSurface) darkShadowTint else Color.Black

        // Subtle diagonal soft light/shadow sheen band across the card face
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to Color.White.copy(alpha = if (isLightSurface) 0.14f else 0.09f),
                    0.24f to Color.White.copy(alpha = if (isLightSurface) 0.04f else 0.02f),
                    0.40f to Color.White.copy(alpha = if (isLightSurface) 0.24f else 0.17f),
                    0.51f to Color.White.copy(alpha = if (isLightSurface) 0.05f else 0.03f),
                    0.62f to shadowTint.copy(alpha = if (isLightSurface) 0.075f else 0.135f),
                    0.78f to shadowTint.copy(alpha = if (isLightSurface) 0.03f else 0.06f),
                    1.00f to Color.Transparent
                ),
                start = Offset(w * 0.06f, 0f),
                end = Offset(w * 0.94f, h)
            )
        )

        // Soft radial top-left catch-light glow
        val topLightCenter = Offset(w * 0.14f, h * 0.06f)
        val topLightRadius = maxOf(w, h) * 0.62f
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color.White.copy(alpha = if (isLightSurface) 0.14f else 0.10f),
                    0.48f to Color.White.copy(alpha = 0.03f),
                    1.00f to Color.Transparent
                ),
                center = topLightCenter,
                radius = topLightRadius
            )
        )

        // Subtle bottom-right ambient vignette for physical 3D depth
        val bottomShadowCenter = Offset(w * 0.94f, h * 0.96f)
        val bottomShadowRadius = maxOf(w, h) * 0.72f
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to shadowTint.copy(alpha = if (isLightSurface) 0.08f else 0.13f),
                    0.48f to shadowTint.copy(alpha = if (isLightSurface) 0.03f else 0.05f),
                    1.00f to Color.Transparent
                ),
                center = bottomShadowCenter,
                radius = bottomShadowRadius
            )
        )
    }
}

/**
 * Premium rotating Geometric Guilloché / Spirograph Rosette artwork used EXCLUSIVELY on
 * BalanceCardHero. Anchored on the right-center side of the card (0.78w, 0.52h), renders
 * 20 concentric, progressively rotated hairline elliptical petal loops (0.9.dp strokes)
 * transitioning from luminous white (14% alpha) to soft cyan-lavender (#A5F3FC, 16% alpha)
 * with a serene 24s rotational cycle and subtle 0.97..1.03 breathing scale pulse.
 */
@Composable
internal fun AnimatedGuillocheRosetteCanvas(
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()

    val rotationDeg: Float
    val breathScale: Float

    if (!reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "balance_card_guilloche_rosette")
        val rot by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 24000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "guilloche_rosette_rotation"
        )
        val scale by infiniteTransition.animateFloat(
            initialValue = 0.97f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "guilloche_rosette_breath"
        )
        rotationDeg = rot
        breathScale = scale
    } else {
        rotationDeg = 12f
        breathScale = 1.0f
    }

    val innerPetalColor = remember { Color.White.copy(alpha = 0.14f) }
    val outerPetalColor = remember { Color(0xFFA5F3FC).copy(alpha = 0.16f) }
    val accentCyanGlow = remember { Color(0xFFA5F3FC).copy(alpha = 0.10f) }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val center = Offset(w * 0.78f, h * 0.52f)
        val strokeWidthPx = 0.9.dp.toPx()
        val fineStrokePx = 0.65.dp.toPx()
        val primaryStroke = Stroke(width = strokeWidthPx)
        val fineStroke = Stroke(width = fineStrokePx)

        // Subtle luminous halo centered behind the security rosette
        val haloRadius = h * 0.96f * breathScale
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to accentCyanGlow,
                    0.52f to Color.White.copy(alpha = 0.04f),
                    1.00f to Color.Transparent
                ),
                center = center,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = center
        )

        val loopCount = 20
        val angleStepDeg = 180f / loopCount

        // Outer & mid woven spirograph rosette (20 concentric rotated elliptical petal loops)
        withTransform({
            scale(scaleX = breathScale, scaleY = breathScale, pivot = center)
            rotate(degrees = rotationDeg, pivot = center)
        }) {
            for (i in 0 until loopCount) {
                val progress = i.toFloat() / (loopCount - 1).toFloat()
                // Smooth radial envelope creates an authentic engraved bank-note petal weave
                val rx = h * (0.50f + progress * 0.42f)
                val ry = h * (0.21f + progress * 0.24f)
                val petalColor = lerp(innerPetalColor, outerPetalColor, progress)

                withTransform({
                    rotate(degrees = i * angleStepDeg, pivot = center)
                }) {
                    drawOval(
                        color = petalColor,
                        topLeft = Offset(center.x - rx, center.y - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = primaryStroke
                    )
                }
            }
        }

        // Subtle counter-rotating inner guilloché filigree core for fine engraved depth
        val coreLoopCount = 10
        val coreAngleStep = 180f / coreLoopCount
        withTransform({
            scale(scaleX = breathScale, scaleY = breathScale, pivot = center)
            rotate(degrees = -rotationDeg * 0.5f, pivot = center)
        }) {
            val coreRx = h * 0.34f
            val coreRy = h * 0.14f
            for (i in 0 until coreLoopCount) {
                withTransform({
                    rotate(degrees = i * coreAngleStep, pivot = center)
                }) {
                    drawOval(
                        color = Color.White.copy(alpha = 0.11f),
                        topLeft = Offset(center.x - coreRx, center.y - coreRy),
                        size = Size(coreRx * 2f, coreRy * 2f),
                        style = fineStroke
                    )
                }
            }
        }

        // Delicate outer guilloché guide ring framing the rosette cleanly
        drawCircle(
            color = Color(0xFFA5F3FC).copy(alpha = 0.11f),
            radius = h * 0.92f * breathScale,
            center = center,
            style = fineStroke
        )
    }
}

/**
 * Renders clean, static bespoke surface artwork for wallet/account cards according to the
 * category's chosen [WalletCardDesign]:
 * - FACETED_GOLD: Luxury multi-faceted geometric planes with refined warm gold/amber crease lines
 * - SILK_RIBBON: Smooth dual-layered silk cubic Bezier ribbon curves
 * - ORIGAMI_PRISM: Faceted origami / low-poly translucent geometric light planes
 * - MINIMAL_MATTE: Clean architectural diagonal sheen band with sparse micro-dot matrix
 * - DIAGONAL_CUT: Clean angled right-side tonal panel separated by a crisp warm gold accent line
 * - CONTOUR_DASH: Concentric dashed contour lines anchored toward the right with a clear left area
 * - ROSETTE_LINES: Delicate low-clutter geometric/floral rosette line art on the right side
 */
@Composable
internal fun AccountCardPatternCanvas(
    type: AccountType,
    design: WalletCardDesign = WalletCardDesign.defaultFor(type),
    isMini: Boolean = false,
    useDarkAccentInk: Boolean = false,
    darkAccentInkColor: Color = Color(0xFF104C8E),
    customColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val pathA = remember { Path() }
    val pathB = remember { Path() }
    val pathC = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val accentInk = if (useDarkAccentInk) darkAccentInkColor else Color.White

        when (design) {
            WalletCardDesign.FACETED_GOLD -> {
                // Unified multi-faceted geometric planes with refined warm gold/amber crease lines
                // Rendered identically at both full and mini card scales for 1:1 visual sync
                val goldBright = if (useDarkAccentInk) Color(0xFF104C8E) else Color(0xFFF6D98B)
                val goldMid = if (useDarkAccentInk) Color(0xFF165BA6) else Color(0xFFD9A74A)
                val goldAmber = if (useDarkAccentInk) Color(0xFF0C2D57) else Color(0xFFB57F24)
                val darkFacetAlphaScale = if (useDarkAccentInk) 0.42f else 1.0f
                val miniLineBoost = if (isMini) 1.22f else 1.0f

                // Facet 1: Calm left-lower architectural shadow taper (keeps chip/balance area clean)
                pathA.reset()
                pathA.moveTo(0f, h * 0.64f)
                pathA.lineTo(w * 0.46f, h * 0.44f)
                pathA.lineTo(w * 0.30f, h)
                pathA.lineTo(0f, h)
                pathA.close()
                drawPath(path = pathA, color = Color.Black.copy(alpha = 0.10f * darkFacetAlphaScale))

                // Facet 2: Deep upper-center geometric wedge
                pathA.reset()
                pathA.moveTo(w * 0.34f, 0f)
                pathA.lineTo(w * 0.76f, 0f)
                pathA.lineTo(w * 0.68f, h * 0.36f)
                pathA.lineTo(w * 0.46f, h * 0.44f)
                pathA.close()
                drawPath(path = pathA, color = Color.Black.copy(alpha = (if (isMini) 0.22f else 0.20f) * darkFacetAlphaScale))

                // Facet 3: Subtle light-catching upper-right bevel
                pathB.reset()
                pathB.moveTo(w * 0.76f, 0f)
                pathB.lineTo(w, 0f)
                pathB.lineTo(w, h * 0.24f)
                pathB.lineTo(w * 0.68f, h * 0.36f)
                pathB.close()
                drawPath(path = pathB, color = Color.White.copy(alpha = if (isMini) 0.085f else 0.065f))

                // Facet 4: Deep obsidian mid-right architectural plane
                pathC.reset()
                pathC.moveTo(w * 0.68f, h * 0.36f)
                pathC.lineTo(w, h * 0.24f)
                pathC.lineTo(w, h * 0.72f)
                pathC.lineTo(w * 0.84f, h * 0.68f)
                pathC.close()
                drawPath(path = pathC, color = Color.Black.copy(alpha = (if (isMini) 0.28f else 0.26f) * darkFacetAlphaScale))

                // Facet 5: Refined center-right reflective bevel
                pathA.reset()
                pathA.moveTo(w * 0.46f, h * 0.44f)
                pathA.lineTo(w * 0.68f, h * 0.36f)
                pathA.lineTo(w * 0.84f, h * 0.68f)
                pathA.lineTo(w * 0.54f, h * 0.78f)
                pathA.close()
                drawPath(path = pathA, color = Color.White.copy(alpha = if (isMini) 0.075f else 0.055f))

                // Facet 6: Lower-center dark geometric plane
                pathB.reset()
                pathB.moveTo(w * 0.30f, h)
                pathB.lineTo(w * 0.46f, h * 0.44f)
                pathB.lineTo(w * 0.54f, h * 0.78f)
                pathB.lineTo(w * 0.72f, h)
                pathB.close()
                drawPath(path = pathB, color = Color.Black.copy(alpha = (if (isMini) 0.18f else 0.16f) * darkFacetAlphaScale))

                // Facet 7: Deep bottom-right corner plane (high contrast behind network/logo)
                pathC.reset()
                pathC.moveTo(w * 0.54f, h * 0.78f)
                pathC.lineTo(w * 0.84f, h * 0.68f)
                pathC.lineTo(w, h * 0.72f)
                pathC.lineTo(w, h)
                pathC.lineTo(w * 0.72f, h)
                pathC.close()
                drawPath(path = pathC, color = Color.Black.copy(alpha = (if (isMini) 0.32f else 0.30f) * darkFacetAlphaScale))

                // Whisper-soft warm amber-gold specular kiss at the primary facet peak
                val peak = Offset(w * 0.68f, h * 0.36f)
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to goldBright.copy(alpha = (0.10f * miniLineBoost).coerceAtMost(0.16f)),
                            0.45f to goldMid.copy(alpha = 0.04f),
                            1.00f to Color.Transparent
                        ),
                        center = peak,
                        radius = maxOf(w, h) * 0.38f
                    )
                )

                // Thin, refined warm gold/amber architectural crease lines along facet ridges
                val primaryRidgeStroke = (if (isMini) 0.68.dp else 1.0.dp).toPx()
                val secondaryRidgeStroke = (if (isMini) 0.52.dp else 0.75.dp).toPx()
                val hairlineStroke = (if (isMini) 0.40.dp else 0.55.dp).toPx()

                pathA.reset()
                pathA.moveTo(w * 0.76f, 0f)
                pathA.lineTo(w * 0.68f, h * 0.36f)
                pathA.lineTo(w * 0.84f, h * 0.68f)
                pathA.lineTo(w * 0.72f, h)
                drawPath(
                    path = pathA,
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to goldAmber.copy(alpha = (0.22f * miniLineBoost).coerceAtMost(0.34f)),
                            0.36f to goldBright.copy(alpha = (0.56f * miniLineBoost).coerceAtMost(0.74f)),
                            0.72f to goldMid.copy(alpha = (0.36f * miniLineBoost).coerceAtMost(0.48f)),
                            1.00f to goldAmber.copy(alpha = (0.14f * miniLineBoost).coerceAtMost(0.24f))
                        ),
                        start = Offset(w * 0.76f, 0f),
                        end = Offset(w * 0.72f, h)
                    ),
                    style = Stroke(width = primaryRidgeStroke, cap = StrokeCap.Round)
                )

                drawLine(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to goldAmber.copy(alpha = 0.08f),
                            0.42f to goldBright.copy(alpha = (0.52f * miniLineBoost).coerceAtMost(0.68f)),
                            1.00f to goldMid.copy(alpha = (0.26f * miniLineBoost).coerceAtMost(0.38f))
                        ),
                        start = Offset(w * 0.46f, h * 0.44f),
                        end = Offset(w, h * 0.24f)
                    ),
                    start = Offset(w * 0.46f, h * 0.44f),
                    end = Offset(w, h * 0.24f),
                    strokeWidth = primaryRidgeStroke,
                    cap = StrokeCap.Round
                )

                pathB.reset()
                pathB.moveTo(w * 0.54f, h * 0.78f)
                pathB.lineTo(w * 0.84f, h * 0.68f)
                pathB.lineTo(w, h * 0.72f)
                drawPath(
                    path = pathB,
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to goldAmber.copy(alpha = 0.12f),
                            0.62f to goldBright.copy(alpha = (0.40f * miniLineBoost).coerceAtMost(0.56f)),
                            1.00f to goldMid.copy(alpha = (0.18f * miniLineBoost).coerceAtMost(0.28f))
                        ),
                        start = Offset(w * 0.54f, h * 0.78f),
                        end = Offset(w, h * 0.72f)
                    ),
                    style = Stroke(width = secondaryRidgeStroke, cap = StrokeCap.Round)
                )

                drawLine(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to goldAmber.copy(alpha = 0.08f),
                            0.55f to goldMid.copy(alpha = (0.24f * miniLineBoost).coerceAtMost(0.34f)),
                            1.00f to Color.Transparent
                        ),
                        start = Offset(w * 0.30f, h),
                        end = Offset(w * 0.46f, h * 0.44f)
                    ),
                    start = Offset(w * 0.30f, h),
                    end = Offset(w * 0.46f, h * 0.44f),
                    strokeWidth = hairlineStroke,
                    cap = StrokeCap.Round
                )

                drawLine(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.50f to goldBright.copy(alpha = (0.16f * miniLineBoost).coerceAtMost(0.24f)),
                            1.00f to goldAmber.copy(alpha = 0.10f)
                        ),
                        start = Offset(w * 0.34f, 0f),
                        end = Offset(w * 0.46f, h * 0.44f)
                    ),
                    start = Offset(w * 0.34f, 0f),
                    end = Offset(w * 0.46f, h * 0.44f),
                    strokeWidth = hairlineStroke,
                    cap = StrokeCap.Round
                )
            }

            WalletCardDesign.SILK_RIBBON -> {
                // Static smooth dual-layered silk curve ribbons
                pathA.reset()
                pathA.moveTo(-w * 0.05f, h * 0.78f)
                pathA.cubicTo(
                    w * 0.28f, h * 0.36f,
                    w * 0.62f, h * 1.05f,
                    w * 1.08f, h * 0.42f
                )
                pathA.lineTo(w * 1.08f, h * 1.05f)
                pathA.lineTo(-w * 0.05f, h * 1.05f)
                pathA.close()
                drawPath(
                    path = pathA,
                    color = accentInk.copy(alpha = if (isMini) 0.16f else 0.11f)
                )

                pathB.reset()
                pathB.moveTo(w * 0.15f, h * 1.02f)
                pathB.cubicTo(
                    w * 0.42f, h * 0.46f,
                    w * 0.78f, h * 0.82f,
                    w * 1.05f, h * 0.16f
                )
                pathB.lineTo(w * 1.05f, h * 1.05f)
                pathB.close()
                drawPath(
                    path = pathB,
                    color = accentInk.copy(alpha = if (isMini) 0.11f else 0.07f)
                )

                pathC.reset()
                pathC.moveTo(-w * 0.05f, h * 0.78f)
                pathC.cubicTo(
                    w * 0.28f, h * 0.36f,
                    w * 0.62f, h * 1.05f,
                    w * 1.08f, h * 0.42f
                )
                drawPath(
                    path = pathC,
                    color = accentInk.copy(alpha = if (isMini) 0.20f else 0.14f),
                    style = Stroke(width = (if (isMini) 0.65.dp else 1.dp).toPx())
                )
            }

            WalletCardDesign.ORIGAMI_PRISM -> {
                // Static faceted origami / low-poly translucent geometric light planes
                pathA.reset()
                pathA.moveTo(w * 0.56f, 0f)
                pathA.lineTo(w, 0f)
                pathA.lineTo(w, h * 0.66f)
                pathA.close()
                drawPath(
                    path = pathA,
                    color = accentInk.copy(alpha = if (useDarkAccentInk) (if (isMini) 0.11f else 0.08f) else (if (isMini) 0.15f else 0.10f))
                )

                pathB.reset()
                pathB.moveTo(w * 0.40f, h)
                pathB.lineTo(w * 0.78f, h * 0.32f)
                pathB.lineTo(w, h * 0.66f)
                pathB.lineTo(w, h)
                pathB.close()
                drawPath(
                    path = pathB,
                    color = accentInk.copy(alpha = if (useDarkAccentInk) (if (isMini) 0.15f else 0.11f) else (if (isMini) 0.20f else 0.15f))
                )

                pathC.reset()
                pathC.moveTo(w * 0.56f, 0f)
                pathC.lineTo(w * 0.78f, h * 0.32f)
                pathC.lineTo(w * 0.48f, h * 0.48f)
                pathC.close()
                drawPath(
                    path = pathC,
                    color = accentInk.copy(alpha = if (useDarkAccentInk) (if (isMini) 0.08f else 0.06f) else (if (isMini) 0.11f else 0.08f))
                )

                val creaseStroke = (if (isMini) 0.58.dp else 0.85.dp).toPx()
                drawLine(
                    color = accentInk.copy(alpha = if (isMini) 0.20f else 0.14f),
                    start = Offset(w * 0.78f, h * 0.32f),
                    end = Offset(w * 0.40f, h),
                    strokeWidth = creaseStroke
                )
                drawLine(
                    color = accentInk.copy(alpha = if (isMini) 0.17f else 0.12f),
                    start = Offset(w * 0.56f, 0f),
                    end = Offset(w * 0.78f, h * 0.32f),
                    strokeWidth = creaseStroke
                )
            }

            WalletCardDesign.MINIMAL_MATTE -> {
                // Ultra-clean architectural matte finish: soft diagonal frosted sheen band + sparse right micro-dots
                pathA.reset()
                pathA.moveTo(w * 0.52f, 0f)
                pathA.lineTo(w * 0.78f, 0f)
                pathA.lineTo(w * 0.54f, h)
                pathA.lineTo(w * 0.28f, h)
                pathA.close()
                drawPath(
                    path = pathA,
                    color = accentInk.copy(alpha = if (isMini) 0.10f else 0.055f)
                )

                drawLine(
                    color = accentInk.copy(alpha = if (isMini) 0.22f else 0.14f),
                    start = Offset(w * 0.78f, 0f),
                    end = Offset(w * 0.54f, h),
                    strokeWidth = (if (isMini) 0.65.dp else 0.9.dp).toPx(),
                    cap = StrokeCap.Round
                )

                val cols = if (isMini) 3 else 5
                val rows = if (isMini) 2 else 4
                val startX = w * (if (isMini) 0.68f else 0.66f)
                val startY = h * (if (isMini) 0.28f else 0.22f)
                val gapX = w * (if (isMini) 0.095f else 0.062f)
                val gapY = h * (if (isMini) 0.20f else 0.125f)
                val dotRadius = (if (isMini) 0.72.dp else 1.25.dp).toPx()
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val fade = ((c + 1f) / cols.toFloat()) * (1f - r * 0.14f)
                        drawCircle(
                            color = accentInk.copy(alpha = (if (isMini) 0.20f else 0.13f) * fade),
                            radius = dotRadius,
                            center = Offset(startX + c * gapX, startY + r * gapY)
                        )
                    }
                }
            }

            WalletCardDesign.DIAGONAL_CUT -> {
                // Clean angled right-side tonal panel separated by a crisp thin warm gold/amber accent line
                val goldBright = if (useDarkAccentInk) Color(0xFF104C8E) else Color(0xFFF6D98B)
                val goldMid = if (useDarkAccentInk) Color(0xFF165BA6) else Color(0xFFD9A74A)
                val goldAmber = if (useDarkAccentInk) Color(0xFF0C2D57) else Color(0xFFB57F24)
                val topCutX = w * 0.64f
                val bottomCutX = w * 0.44f

                // Primary right-side angled tonal panel (keeps left balance/header area completely calm)
                pathA.reset()
                pathA.moveTo(topCutX, 0f)
                pathA.lineTo(w, 0f)
                pathA.lineTo(w, h)
                pathA.lineTo(bottomCutX, h)
                pathA.close()
                drawPath(
                    path = pathA,
                    color = if (useDarkAccentInk) {
                        Color(0xFF104C8E).copy(alpha = if (isMini) 0.12f else 0.09f)
                    } else {
                        Color.Black.copy(alpha = if (isMini) 0.25f else 0.20f)
                    }
                )

                // Subtle far-right inner bevel sheen for architectural depth
                pathB.reset()
                pathB.moveTo(w * 0.86f, 0f)
                pathB.lineTo(w, 0f)
                pathB.lineTo(w, h)
                pathB.lineTo(w * 0.68f, h)
                pathB.close()
                drawPath(
                    path = pathB,
                    color = Color.White.copy(alpha = if (isMini) 0.065f else 0.045f)
                )

                // Crisp primary warm gold/amber diagonal divider line
                val mainStroke = (if (isMini) 0.90.dp else 1.40.dp).toPx()
                val hairStroke = (if (isMini) 0.45.dp else 0.65.dp).toPx()
                val lineAlphaBoost = if (isMini) 1.18f else 1.0f

                drawLine(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to goldAmber.copy(alpha = (0.34f * lineAlphaBoost).coerceAtMost(0.50f)),
                            0.35f to goldBright.copy(alpha = (0.82f * lineAlphaBoost).coerceAtMost(0.94f)),
                            0.72f to goldMid.copy(alpha = (0.58f * lineAlphaBoost).coerceAtMost(0.72f)),
                            1.00f to goldAmber.copy(alpha = (0.28f * lineAlphaBoost).coerceAtMost(0.42f))
                        ),
                        start = Offset(topCutX, 0f),
                        end = Offset(bottomCutX, h)
                    ),
                    start = Offset(topCutX, 0f),
                    end = Offset(bottomCutX, h),
                    strokeWidth = mainStroke,
                    cap = StrokeCap.Round
                )

                // Whisper-thin companion parallel accent hairline tucked slightly right
                val offsetPx = (if (isMini) 2.2.dp else 5.0.dp).toPx()
                drawLine(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.42f to goldBright.copy(alpha = (0.26f * lineAlphaBoost).coerceAtMost(0.38f)),
                            1.00f to Color.Transparent
                        ),
                        start = Offset(topCutX + offsetPx, 0f),
                        end = Offset(bottomCutX + offsetPx, h)
                    ),
                    start = Offset(topCutX + offsetPx, 0f),
                    end = Offset(bottomCutX + offsetPx, h),
                    strokeWidth = hairStroke,
                    cap = StrokeCap.Round
                )
            }

            WalletCardDesign.CONTOUR_DASH -> {
                // Concentric dashed contour lines positioned toward the right side with a clear left area
                val contourCenter = Offset(w * 0.96f, h * 0.56f)
                val maxContourRadius = h * (if (isMini) 0.94f else 0.92f)

                // Soft atmospheric backdrop glow anchored at the contour origin
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to accentInk.copy(alpha = if (isMini) 0.13f else 0.085f),
                            0.62f to accentInk.copy(alpha = if (isMini) 0.05f else 0.03f),
                            1.00f to Color.Transparent
                        ),
                        center = contourCenter,
                        radius = maxContourRadius * 0.86f
                    ),
                    radius = maxContourRadius * 0.86f,
                    center = contourCenter
                )

                val ringCount = if (isMini) 4 else 6
                val minR = h * (if (isMini) 0.26f else 0.22f)
                val stepR = (maxContourRadius - minR) / (ringCount - 1).coerceAtLeast(1)
                val strokeWidthPx = (if (isMini) 0.72.dp else 1.05.dp).toPx()

                for (i in 0 until ringCount) {
                    val radius = minR + i * stepR
                    val progress = i.toFloat() / (ringCount - 1).coerceAtLeast(1).toFloat()
                    val alpha = (if (isMini) 0.30f else 0.22f) * (1f - progress * 0.52f)
                    val dashLen = (if (isMini) (2.6f + i * 0.45f).dp else (5.5f + i * 1.1f).dp).toPx()
                    val gapLen = (if (isMini) (2.0f + i * 0.25f).dp else (4.2f + i * 0.55f).dp).toPx()
                    val phase = (i * (if (isMini) 2.2f else 6.0f))

                    drawCircle(
                        color = accentInk.copy(alpha = alpha),
                        radius = radius,
                        center = contourCenter,
                        style = Stroke(
                            width = strokeWidthPx,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(
                                intervals = floatArrayOf(dashLen, gapLen),
                                phase = phase
                            )
                        )
                    )
                }

                // One ultra-fine solid inner anchor ring for precision drafting feel
                drawCircle(
                    color = accentInk.copy(alpha = if (isMini) 0.18f else 0.12f),
                    radius = h * 0.36f,
                    center = contourCenter,
                    style = Stroke(width = (if (isMini) 0.50.dp else 0.70.dp).toPx())
                )
            }

            WalletCardDesign.ROSETTE_LINES -> {
                // Deep indigo/midnight surface shading with fine, symmetrical geometric rosette & radial filigree
                val scale = (h / 180.dp.toPx()).coerceIn(0.32f, 1.25f)
                val center = Offset(w * 0.80f, h * 0.50f)
                val outerR = h * (if (isMini) 0.54f else 0.56f)
                val rosetteHsl = customColor?.toHsl()
                val primaryInk = if (rosetteHsl != null) {
                    if (useDarkAccentInk) {
                        hslToColor(rosetteHsl.h, (rosetteHsl.s * 0.75f).coerceIn(0.24f, 0.80f), 0.26f)
                    } else {
                        hslToColor(rosetteHsl.h, (rosetteHsl.s * 0.36f).coerceIn(0.14f, 0.48f), 0.92f)
                    }
                } else {
                    if (useDarkAccentInk) Color(0xFF104C8E) else Color(0xFFE0E7FF)
                }
                val secondaryInk = if (rosetteHsl != null) {
                    if (useDarkAccentInk) {
                        hslToColor(rosetteHsl.h, (rosetteHsl.s * 0.78f).coerceIn(0.26f, 0.84f), 0.34f)
                    } else {
                        hslToColor(rosetteHsl.h, (rosetteHsl.s * 0.56f).coerceIn(0.22f, 0.72f), 0.80f)
                    }
                } else {
                    if (useDarkAccentInk) Color(0xFF1E3A8A) else Color(0xFFA5B4FC)
                }
                val midnightMid = if (rosetteHsl != null) {
                    hslToColor(rosetteHsl.h, (rosetteHsl.s * 0.72f).coerceIn(0.18f, 0.76f), 0.16f)
                } else {
                    Color(0xFF131B45)
                }
                val midnightDeep = if (rosetteHsl != null) {
                    hslToColor(rosetteHsl.h, (rosetteHsl.s * 0.78f).coerceIn(0.20f, 0.80f), 0.09f)
                } else {
                    Color(0xFF090D24)
                }
                val boost = if (isMini) 1.24f else 1.0f

                val strokeMain = (0.95.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.58.dp.toPx() else 0.62.dp.toPx())
                val strokeFine = (0.68.dp.toPx() * scale).coerceAtLeast(if (isMini) 0.42.dp.toPx() else 0.46.dp.toPx())

                // Subtle deep indigo/midnight gradient veil anchored on the right behind the rosette
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.42f to Color.Transparent,
                            0.68f to midnightMid.copy(alpha = if (useDarkAccentInk) 0.05f else 0.24f),
                            1.00f to midnightDeep.copy(alpha = if (useDarkAccentInk) 0.10f else 0.40f)
                        )
                    )
                )

                // Soft radial luminosity centered behind the rosette geometry
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to primaryInk.copy(alpha = if (isMini) 0.13f else 0.09f),
                            0.62f to secondaryInk.copy(alpha = 0.035f),
                            1.00f to Color.Transparent
                        ),
                        center = center,
                        radius = outerR * 1.18f
                    ),
                    radius = outerR * 1.18f,
                    center = center
                )

                // Outer precision architectural compass rings
                drawCircle(
                    color = secondaryInk.copy(alpha = (0.18f * boost).coerceAtMost(0.30f)),
                    radius = outerR * 1.04f,
                    center = center,
                    style = Stroke(width = strokeFine)
                )
                drawCircle(
                    color = primaryInk.copy(alpha = (0.24f * boost).coerceAtMost(0.36f)),
                    radius = outerR * 0.94f,
                    center = center,
                    style = Stroke(width = strokeMain)
                )

                // Radial precision degree tick spokes between outer & inner rings
                if (!isMini) {
                    val tickCount = 24
                    val tickStep = TWO_PI_F / tickCount.toFloat()
                    for (t in 0 until tickCount) {
                        val theta = t * tickStep
                        val rStart = outerR * 0.94f
                        val rEnd = outerR * (if (t % 2 == 0) 1.04f else 0.99f)
                        drawLine(
                            color = primaryInk.copy(alpha = if (t % 2 == 0) 0.24f else 0.14f),
                            start = Offset(center.x + cos(theta) * rStart, center.y + sin(theta) * rStart),
                            end = Offset(center.x + cos(theta) * rEnd, center.y + sin(theta) * rEnd),
                            strokeWidth = strokeFine,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Symmetrical geometric rosette petal filigree
                val outerPetals = if (isMini) 6 else 12
                val outerStep = TWO_PI_F / outerPetals.toFloat()
                val outerSpread = outerStep * 0.42f
                val petalR = outerR * 0.91f
                for (i in 0 until outerPetals) {
                    val theta = i * outerStep
                    val tipX = center.x + cos(theta) * petalR
                    val tipY = center.y + sin(theta) * petalR
                    val ctrlR = petalR * 0.60f
                    val c1x = center.x + cos(theta - outerSpread) * ctrlR
                    val c1y = center.y + sin(theta - outerSpread) * ctrlR
                    val c2x = center.x + cos(theta + outerSpread) * ctrlR
                    val c2y = center.y + sin(theta + outerSpread) * ctrlR

                    pathA.reset()
                    pathA.moveTo(center.x, center.y)
                    pathA.quadraticTo(c1x, c1y, tipX, tipY)
                    pathA.quadraticTo(c2x, c2y, center.x, center.y)
                    pathA.close()
                    drawPath(
                        path = pathA,
                        color = primaryInk.copy(alpha = (0.24f * boost).coerceAtMost(0.36f)),
                        style = Stroke(width = strokeMain, cap = StrokeCap.Round)
                    )
                }

                // Overlapping octagram (dual rotated square) geometric lattice on full & swatch cards
                if (!isMini) {
                    val octR = outerR * 0.68f
                    for (sq in 0 until 2) {
                        val baseAngle = sq * (PI.toFloat() / 4f)
                        pathB.reset()
                        for (v in 0 until 4) {
                            val theta = baseAngle + v * (PI.toFloat() / 2f)
                            val vx = center.x + cos(theta) * octR
                            val vy = center.y + sin(theta) * octR
                            if (v == 0) pathB.moveTo(vx, vy) else pathB.lineTo(vx, vy)
                        }
                        pathB.close()
                        drawPath(
                            path = pathB,
                            color = secondaryInk.copy(alpha = 0.20f),
                            style = Stroke(width = strokeFine, cap = StrokeCap.Round)
                        )
                    }

                    // Delicate radial filigree spokes & vertex node dots
                    val beadR = (1.10.dp.toPx() * scale).coerceAtLeast(0.65.dp.toPx())
                    for (i in 0 until 8) {
                        val theta = i * (TWO_PI_F / 8f)
                        val vx = center.x + cos(theta) * octR
                        val vy = center.y + sin(theta) * octR
                        drawLine(
                            color = primaryInk.copy(alpha = 0.14f),
                            start = center,
                            end = Offset(vx, vy),
                            strokeWidth = strokeFine
                        )
                        drawCircle(
                            color = primaryInk.copy(alpha = 0.34f),
                            radius = beadR,
                            center = Offset(vx, vy)
                        )
                    }
                }

                // Inner symmetrical compass flower & double center eyelet
                val innerPetals = if (isMini) 4 else 8
                val innerStep = TWO_PI_F / innerPetals.toFloat()
                val innerSpread = innerStep * 0.32f
                val innerR = outerR * 0.44f
                for (i in 0 until innerPetals) {
                    val theta = i * innerStep + innerStep * 0.5f
                    val tipX = center.x + cos(theta) * innerR
                    val tipY = center.y + sin(theta) * innerR
                    val ctrlR = innerR * 0.56f
                    val c1x = center.x + cos(theta - innerSpread) * ctrlR
                    val c1y = center.y + sin(theta - innerSpread) * ctrlR
                    val c2x = center.x + cos(theta + innerSpread) * ctrlR
                    val c2y = center.y + sin(theta + innerSpread) * ctrlR

                    pathB.reset()
                    pathB.moveTo(center.x, center.y)
                    pathB.quadraticTo(c1x, c1y, tipX, tipY)
                    pathB.quadraticTo(c2x, c2y, center.x, center.y)
                    pathB.close()
                    drawPath(
                        path = pathB,
                        color = primaryInk.copy(alpha = (0.20f * boost).coerceAtMost(0.30f)),
                        style = Stroke(width = strokeFine, cap = StrokeCap.Round)
                    )
                }

                drawCircle(
                    color = primaryInk.copy(alpha = (0.30f * boost).coerceAtMost(0.44f)),
                    radius = outerR * 0.15f,
                    center = center,
                    style = Stroke(width = strokeMain)
                )
                drawCircle(
                    color = primaryInk.copy(alpha = (0.42f * boost).coerceAtMost(0.58f)),
                    radius = outerR * 0.055f,
                    center = center
                )
            }

            WalletCardDesign.JAMDANI_HERITAGE -> {
                drawJamdaniHeritagePattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    useDarkAccentInk = useDarkAccentInk,
                    customColor = customColor
                )
            }

            WalletCardDesign.TITANIUM_CARBON -> {
                drawTitaniumCarbonPattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    useDarkAccentInk = useDarkAccentInk,
                    customColor = customColor
                )
            }

            WalletCardDesign.AURORA_PRISM -> {
                drawAuroraPrismPattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    useDarkAccentInk = useDarkAccentInk,
                    customColor = customColor
                )
            }

            WalletCardDesign.NEON_PRISM -> {
                drawNeonPrismPattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    useDarkAccentInk = useDarkAccentInk,
                    customColor = customColor
                )
            }

            WalletCardDesign.TERRACOTTA_WAVE -> {
                drawTerracottaWavePattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    useDarkAccentInk = useDarkAccentInk,
                    customColor = customColor
                )
            }

            WalletCardDesign.CARBON_WEAVE -> {
                drawCarbonWeavePattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    useDarkAccentInk = useDarkAccentInk,
                    customColor = customColor
                )
            }

            WalletCardDesign.AURORA_MIST -> {
                drawAuroraMistPattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    useDarkAccentInk = useDarkAccentInk,
                    customColor = customColor
                )
            }

            WalletCardDesign.BRONZE_DUNES -> {
                drawBronzeDunesPattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    useDarkAccentInk = useDarkAccentInk,
                    customColor = customColor
                )
            }

            WalletCardDesign.INDIGO_GRID -> {
                drawIndigoGridPattern(
                    isMini = isMini,
                    useDarkAccentInk = useDarkAccentInk,
                    customColor = customColor
                )
            }

            WalletCardDesign.MIDNIGHT_OBSIDIAN -> {
                drawMidnightObsidianPattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    customColor = customColor
                )
            }

            WalletCardDesign.LIQUID_MERCURY -> {
                drawLiquidMercuryPattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    customColor = customColor
                )
            }

            WalletCardDesign.EMERALD_FLUTED -> {
                drawEmeraldFlutedPattern(
                    isMini = isMini,
                    customColor = customColor
                )
            }

            WalletCardDesign.BURGUNDY_KINTSUGI -> {
                drawBurgundyKintsugiPattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    customColor = customColor
                )
            }

            WalletCardDesign.NAVY_CHEVRON -> {
                drawNavyChevronPattern(
                    pathA = pathA,
                    isMini = isMini,
                    customColor = customColor
                )
            }

            WalletCardDesign.BI_TONAL_ANGLE -> {
                drawBiTonalAnglePattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    customColor = customColor
                )
            }

            WalletCardDesign.CROSSED_SPLIT -> {
                drawCrossedSplitPattern(
                    pathA = pathA,
                    pathB = pathB,
                    isMini = isMini,
                    accountType = type,
                    customColor = customColor
                )
            }
        }
    }
}

/**
 * Subtle holographic iridescent security foil badge placed beside Credit Card network badges.
 */
@Composable
internal fun IridescentSecurityFoil(
    modifier: Modifier = Modifier,
    useDarkInk: Boolean = false
) {
    val foilShape = RoundedCornerShape(3.dp)
    Box(
        modifier = modifier
            .size(width = 18.dp, height = 13.dp)
            .clip(foilShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFE0E7FF).copy(alpha = 0.52f),
                        Color(0xFFFDE68A).copy(alpha = 0.44f),
                        Color(0xFFA7F3D0).copy(alpha = 0.48f),
                        Color(0xFFFBCFE8).copy(alpha = 0.42f)
                    )
                )
            )
            .border(
                width = 0.6.dp,
                color = if (useDarkInk) Color(0xFF334155).copy(alpha = 0.36f) else Color.White.copy(alpha = 0.42f),
                shape = foilShape
            )
    )
}

/**
 * Tactile embossed currency watermark seal for Cash wallets.
 */
@Composable
internal fun CashCurrencyWatermarkSeal(
    symbol: String,
    modifier: Modifier = Modifier,
    useDarkInk: Boolean = false
) {
    val ink = if (useDarkInk) Color(0xFF0F172A) else Color.White
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(ink.copy(alpha = if (useDarkInk) 0.10f else 0.16f))
            .border(
                width = 1.dp,
                color = ink.copy(alpha = if (useDarkInk) 0.24f else 0.32f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol.ifBlank { "৳" },
            style = MaterialTheme.typography.labelLarge.copy(
                color = ink.copy(alpha = 0.92f),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )
        )
    }
}

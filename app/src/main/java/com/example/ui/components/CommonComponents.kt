package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardBackgroundDark
import com.example.ui.theme.CardBackgroundLight
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.isRoyalIndigoSignature
import kotlin.math.roundToInt

import com.example.data.model.ThemeColorOption

/**
 * Single canonical global spacing scale enforced across Home, Plan, Insights, Activity,
 * and sub-screens (no ad-hoc per-card padding overrides).
 */
object AppSpacing {
    val screenHorizontal: Dp = 16.dp
    val sectionGap: Dp = 16.dp
    val headerToCardGap: Dp = 8.dp
    val cardPaddingHorizontal: Dp = 16.dp
    val cardPaddingVertical: Dp = 14.dp
    val rowGap: Dp = 10.dp
    val progressGap: Dp = 8.dp
}

/**
 * Centralized signature Bento box card styling shared across Home, Activity, Plan, Insights,
 * Budget Dashboard, and sub-screens for a cohesive light surface, crisp border, and ultra-soft elevation.
 */
object BentoCardDefaults {
    val CornerRadius: Dp = 24.dp
    val CompactCornerRadius: Dp = 20.dp
    val DefaultElevation: Dp = 4.5.dp

    @Volatile
    var activeThemeColor: ThemeColorOption = ThemeColorOption.ROYAL_INDIGO

    fun containerColor(isDarkTheme: Boolean): Color {
        val currentTheme = activeThemeColor
        if (!currentTheme.isRoyalIndigoSignature()) {
            return containerColor(
                isDarkTheme = isDarkTheme,
                accentColor = Color(currentTheme.primaryHex),
                isRoyalIndigo = false
            )
        }
        return if (isDarkTheme) CardBackgroundDark else CardBackgroundLight
    }

    fun containerColor(isDarkTheme: Boolean, accentColor: Color?, isRoyalIndigo: Boolean): Color {
        if (isRoyalIndigo || accentColor == null) {
            return if (isDarkTheme) CardBackgroundDark else CardBackgroundLight
        }
        return if (isDarkTheme) {
            // Use a neutral dark slate base instead of purple-indigo CardBackgroundDark (0xFF1E1E2E)
            lerp(Color(0xFF161B22), accentColor, 0.08f)
        } else {
            lerp(CardBackgroundLight, accentColor, 0.022f)
        }
    }

    fun borderColor(isDarkTheme: Boolean): Color {
        val currentTheme = activeThemeColor
        if (!currentTheme.isRoyalIndigoSignature()) {
            return if (isDarkTheme) {
                lerp(Color.White, Color(currentTheme.primaryHex), 0.25f).copy(alpha = 0.17f)
            } else {
                Color(currentTheme.primaryHex).copy(alpha = 0.14f)
            }
        }
        return if (isDarkTheme) Color(0x28FFFFFF) else CardBorderLight
    }

    fun borderBrush(isDarkTheme: Boolean): Brush {
        val currentTheme = activeThemeColor
        if (!currentTheme.isRoyalIndigoSignature()) {
            return borderBrush(
                isDarkTheme = isDarkTheme,
                accentColor = Color(currentTheme.primaryHex),
                isRoyalIndigo = false
            )
        }
        return if (isDarkTheme) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.25f),
                    Color.White.copy(alpha = 0.09f),
                    Color.Black.copy(alpha = 0.42f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color(0x186366F1),
                    Color(0x280F172A)
                )
            )
        }
    }

    fun borderBrush(isDarkTheme: Boolean, accentColor: Color?, isRoyalIndigo: Boolean): Brush {
        if (isRoyalIndigo || accentColor == null) {
            return if (isDarkTheme) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.25f),
                        Color.White.copy(alpha = 0.09f),
                        Color.Black.copy(alpha = 0.42f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        Color(0x186366F1),
                        Color(0x280F172A)
                    )
                )
            }
        }
        return if (isDarkTheme) {
            Brush.verticalGradient(
                colors = listOf(
                    lerp(Color.White, accentColor, 0.22f).copy(alpha = 0.26f),
                    accentColor.copy(alpha = 0.13f),
                    Color.Black.copy(alpha = 0.42f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    accentColor.copy(alpha = 0.14f),
                    Color(0x260F172A)
                )
            )
        }
    }

    fun borderStroke(isDarkTheme: Boolean, width: Dp = 1.dp): BorderStroke =
        BorderStroke(width, borderBrush(isDarkTheme))

    fun borderStroke(
        isDarkTheme: Boolean,
        accentColor: Color?,
        isRoyalIndigo: Boolean,
        width: Dp = 1.dp
    ): BorderStroke = BorderStroke(width, borderBrush(isDarkTheme, accentColor, isRoyalIndigo))

    fun shadowAmbientColor(isDarkTheme: Boolean): Color =
        if (isDarkTheme) Color.Black.copy(alpha = 0.40f) else Color(0xFF0F172A).copy(alpha = 0.09f)

    fun shadowSpotColor(isDarkTheme: Boolean): Color =
        if (isDarkTheme) Color.Black.copy(alpha = 0.56f) else Color(0xFF0F172A).copy(alpha = 0.16f)

    fun bottomSoftShadowColor(
        isDarkTheme: Boolean,
        accentColor: Color? = null,
        isRoyalIndigo: Boolean = activeThemeColor.isRoyalIndigoSignature()
    ): Color {
        if (isDarkTheme) {
            return Color.Black.copy(alpha = 0.38f)
        }
        val tintBase = when {
            isRoyalIndigo -> Color(0xFF1A1F3D)
            accentColor != null -> lerp(Color(0xFF0F172A), accentColor, 0.12f)
            else -> Color(0xFF0F172A)
        }
        return tintBase.copy(alpha = 0.10f)
    }

    fun bottomContactShadowColor(
        isDarkTheme: Boolean,
        accentColor: Color? = null,
        isRoyalIndigo: Boolean = activeThemeColor.isRoyalIndigoSignature()
    ): Color {
        if (isDarkTheme) {
            return Color.Black.copy(alpha = 0.36f)
        }
        val tintBase = when {
            isRoyalIndigo -> Color(0xFF141833)
            accentColor != null -> lerp(Color(0xFF0F172A), accentColor, 0.10f)
            else -> Color(0xFF0F172A)
        }
        return tintBase.copy(alpha = 0.115f)
    }
}

fun Modifier.bentoCardDepth(
    shape: Shape,
    isDarkTheme: Boolean,
    elevation: Dp = BentoCardDefaults.DefaultElevation,
    accentColor: Color? = null,
    isRoyalIndigo: Boolean = BentoCardDefaults.activeThemeColor.isRoyalIndigoSignature()
): Modifier = if (elevation > 0.dp) {
    this
        .drawWithCache {
            val scale = (elevation.value / 4.5f).coerceIn(0.45f, 1.25f)

            // Contained downward-biased soft depth layer hugging bottom & side edges
            val softBlurPx = (5.2.dp * scale).toPx().coerceAtLeast(1f)
            val softOffsetYPx = (2.3.dp * scale).toPx()
            val softInsetXPx = (0.45.dp * scale).toPx()
            val softInsetTopPx = (0.6.dp * scale).toPx()

            // Crisp perimeter contact shadow tightly wrapping bottom, sides & rounded corners
            val contactBlurPx = (2.2.dp * scale).toPx().coerceAtLeast(1f)
            val contactOffsetYPx = (1.25.dp * scale).toPx()
            val contactInsetXPx = (0.1.dp * scale).toPx()
            val contactInsetTopPx = (0.25.dp * scale).toPx()

            val softColor = BentoCardDefaults.bottomSoftShadowColor(isDarkTheme, accentColor, isRoyalIndigo)
            val contactColor = BentoCardDefaults.bottomContactShadowColor(isDarkTheme, accentColor, isRoyalIndigo)

            val softPaint = AndroidPaint().apply {
                isAntiAlias = true
                style = AndroidPaint.Style.FILL
                color = softColor.toArgb()
                maskFilter = BlurMaskFilter(softBlurPx, BlurMaskFilter.Blur.NORMAL)
            }
            val contactPaint = AndroidPaint().apply {
                isAntiAlias = true
                style = AndroidPaint.Style.FILL
                color = contactColor.toArgb()
                maskFilter = BlurMaskFilter(contactBlurPx, BlurMaskFilter.Blur.NORMAL)
            }

            val outline = shape.createOutline(size, layoutDirection, this)
            val fallbackPath = when (outline) {
                is Outline.Rounded -> {
                    val rr = outline.roundRect
                    val uniform = rr.topLeftCornerRadius.x == rr.topRightCornerRadius.x &&
                        rr.topLeftCornerRadius.x == rr.bottomLeftCornerRadius.x &&
                        rr.topLeftCornerRadius.x == rr.bottomRightCornerRadius.x &&
                        rr.topLeftCornerRadius.x == rr.topLeftCornerRadius.y
                    if (uniform) null else Path().apply { addOutline(outline) }.asAndroidPath()
                }
                else -> Path().apply { addOutline(outline) }.asAndroidPath()
            }

            onDrawBehind {
                if (size.width <= 2f || size.height <= 2f) return@onDrawBehind
                drawIntoCanvas { canvas ->
                    val nativeCanvas = canvas.nativeCanvas
                    if (outline is Outline.Rounded && fallbackPath == null) {
                        val rr = outline.roundRect
                        val r = rr.topLeftCornerRadius.x

                        // Layer 1: Contained soft depth shadow anchored snugly beneath card edges
                        val softLeft = (rr.left + softInsetXPx).coerceAtMost(rr.right - 2f)
                        val softRight = (rr.right - softInsetXPx).coerceAtLeast(softLeft + 2f)
                        val softTop = (rr.top + softInsetTopPx + softOffsetYPx)
                            .coerceAtMost(rr.bottom + softOffsetYPx - 2f)
                        val softBottom = rr.bottom + softOffsetYPx
                        val softRadius = (r - softInsetXPx * 0.25f).coerceAtLeast(0f)
                        nativeCanvas.drawRoundRect(
                            softLeft,
                            softTop,
                            softRight,
                            softBottom,
                            softRadius,
                            softRadius,
                            softPaint
                        )

                        // Layer 2: Tight edge-hugging perimeter contact shadow following rounded corners
                        val contactLeft = (rr.left + contactInsetXPx).coerceAtMost(rr.right - 2f)
                        val contactRight = (rr.right - contactInsetXPx).coerceAtLeast(contactLeft + 2f)
                        val contactTop = (rr.top + contactInsetTopPx + contactOffsetYPx)
                            .coerceAtMost(rr.bottom + contactOffsetYPx - 2f)
                        val contactBottom = rr.bottom + contactOffsetYPx
                        nativeCanvas.drawRoundRect(
                            contactLeft,
                            contactTop,
                            contactRight,
                            contactBottom,
                            r,
                            r,
                            contactPaint
                        )
                    } else if (fallbackPath != null) {
                        nativeCanvas.save()
                        nativeCanvas.translate(0f, softOffsetYPx)
                        nativeCanvas.drawPath(fallbackPath, softPaint)
                        nativeCanvas.restore()

                        nativeCanvas.save()
                        nativeCanvas.translate(0f, contactOffsetYPx)
                        nativeCanvas.drawPath(fallbackPath, contactPaint)
                        nativeCanvas.restore()
                    }
                }
            }
        }
        .clip(shape)
} else {
    this.clip(shape)
}

@Composable
fun TranslucentCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = BentoCardDefaults.CornerRadius,
    elevation: Dp = BentoCardDefaults.DefaultElevation,
    border: BorderStroke? = null,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val themeColor = LocalThemeColorOption.current
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val primaryColor = MaterialTheme.colorScheme.primary
    val bgColor = remember(isDarkTheme, primaryColor, isRoyalIndigo, themeColor) {
        BentoCardDefaults.containerColor(isDarkTheme, primaryColor, isRoyalIndigo)
    }
    val cardContentColor = MaterialTheme.colorScheme.onSurface
    val effectiveBorder = remember(isDarkTheme, border, primaryColor, isRoyalIndigo, themeColor) {
        border ?: BentoCardDefaults.borderStroke(isDarkTheme, primaryColor, isRoyalIndigo)
    }
    val innerBevelBrush = remember(isDarkTheme, primaryColor, isRoyalIndigo, themeColor) {
        if (isDarkTheme) {
            Brush.verticalGradient(
                0.0f to lerp(Color.White, primaryColor, if (isRoyalIndigo) 0.16f else 0.22f).copy(alpha = 0.11f),
                0.18f to Color.Transparent,
                0.82f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.24f)
            )
        } else {
            Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.72f),
                0.18f to Color.Transparent,
                0.82f to Color.Transparent,
                1.0f to Color(0xFF0F172A).copy(alpha = 0.055f)
            )
        }
    }

    val cardShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val lightShadowTint = remember(primaryColor, isRoyalIndigo, themeColor) {
        lerp(Color(0xFF0F172A), primaryColor, if (isRoyalIndigo) 0.14f else 0.20f)
    }
    val darkHighlightTint = remember(primaryColor, isRoyalIndigo, themeColor) {
        lerp(Color.White, primaryColor, if (isRoyalIndigo) 0.10f else 0.16f)
    }
    val cardModifier = modifier
        .bentoCardDepth(
            shape = cardShape,
            isDarkTheme = isDarkTheme,
            elevation = elevation,
            accentColor = primaryColor,
            isRoyalIndigo = isRoyalIndigo
        )
        .background(bgColor)
        .drawWithCache {
            val w = size.width
            val h = size.height
            val sheenBrush = if (w > 4f && h > 4f) {
                if (isDarkTheme) {
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to Color.White.copy(alpha = 0.025f),
                            0.26f to Color.Transparent,
                            0.41f to darkHighlightTint.copy(alpha = 0.075f),
                            0.52f to Color.Transparent,
                            0.64f to Color.Black.copy(alpha = 0.15f),
                            0.82f to Color.Black.copy(alpha = 0.06f),
                            1.00f to Color.Transparent
                        ),
                        start = Offset(w * 0.08f, 0f),
                        end = Offset(w * 0.92f, h)
                    )
                } else {
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to Color.White.copy(alpha = 0.24f),
                            0.26f to Color.Transparent,
                            0.40f to Color.White.copy(alpha = 0.42f),
                            0.50f to Color.Transparent,
                            0.62f to lightShadowTint.copy(alpha = 0.042f),
                            0.78f to lightShadowTint.copy(alpha = 0.018f),
                            1.00f to Color.Transparent
                        ),
                        start = Offset(w * 0.08f, 0f),
                        end = Offset(w * 0.92f, h)
                    )
                }
            } else {
                null
            }
            onDrawBehind {
                if (sheenBrush != null) {
                    drawRect(brush = sheenBrush)
                }
            }
        }
        .drawWithContent {
            drawContent()
            if (elevation > 0.dp && size.width > 4f && size.height > 4f) {
                val insetPx = 1.dp.toPx()
                val strokePx = 1.dp.toPx()
                val innerRadiusPx = (cornerRadius.toPx() - insetPx).coerceAtLeast(0f)
                drawRoundRect(
                    brush = innerBevelBrush,
                    topLeft = Offset(insetPx, insetPx),
                    size = Size(
                        width = (size.width - insetPx * 2f).coerceAtLeast(0f),
                        height = (size.height - insetPx * 2f).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(innerRadiusPx, innerRadiusPx),
                    style = Stroke(width = strokePx)
                )
            }
        }

    key(isDarkTheme, themeColor) {
        if (onClick != null) {
            Card(
                onClick = onClick,
                modifier = cardModifier,
                shape = cardShape,
                colors = CardDefaults.cardColors(
                    containerColor = Color.Transparent,
                    contentColor = cardContentColor
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = effectiveBorder
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalContentColor provides cardContentColor
                ) {
                    content()
                }
            }
        } else {
            Card(
                modifier = cardModifier,
                shape = cardShape,
                colors = CardDefaults.cardColors(
                    containerColor = Color.Transparent,
                    contentColor = cardContentColor
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = effectiveBorder
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalContentColor provides cardContentColor
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                bottom = AppSpacing.headerToCardGap
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onBackground
            ),
            modifier = Modifier.weight(1f)
        )
        if (actionText != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

fun getIconForName(iconName: String): ImageVector {
    return when (iconName.lowercase().trim()) {
        "category" -> Icons.Default.Category
        "shopping_cart", "cart" -> Icons.Default.ShoppingCart
        "restaurant", "food", "dining" -> Icons.Default.Restaurant
        "directions_car", "car" -> Icons.Default.DirectionsCar
        "shopping_bag", "bag" -> Icons.Default.ShoppingBag
        "receipt" -> Icons.Default.Receipt
        "movie", "film" -> Icons.Default.Movie
        "medical_services", "medical" -> Icons.Default.MedicalServices
        "school", "education" -> Icons.Default.School
        "sync", "autorenew" -> Icons.Default.Sync
        "eco", "leaf" -> Icons.Default.Eco
        "home", "house" -> Icons.Default.Home
        "more_horiz", "more" -> Icons.Default.MoreHoriz
        "local_atm", "atm" -> Icons.Default.LocalAtm
        "work", "briefcase" -> Icons.Default.Work
        "trending_up", "trend" -> Icons.Default.TrendingUp
        "card_giftcard", "gift" -> Icons.Default.CardGiftcard
        "add_circle", "plus" -> Icons.Default.AddCircle
        "savings", "piggy" -> Icons.Default.Savings
        "account_balance", "bank" -> Icons.Default.AccountBalance
        "credit_card" -> Icons.Default.CreditCard
        "payments", "bills" -> Icons.Default.Payments
        "account_balance_wallet", "wallet" -> Icons.Default.AccountBalanceWallet
        "swap_horiz", "transfer" -> Icons.Default.SwapHoriz
        "groups", "group", "people" -> Icons.Default.Groups
        "percent" -> Icons.Default.Percent
        "flight", "airplane" -> Icons.Default.Flight
        "pets", "pet" -> Icons.Default.Pets
        "fitness_center", "gym", "fitness" -> Icons.Default.FitnessCenter
        "face" -> Icons.Default.Face
        "local_cafe", "coffee" -> Icons.Default.LocalCafe
        "wifi" -> Icons.Default.Wifi
        "phone_android", "phone" -> Icons.Default.PhoneAndroid
        "flatware", "cutlery" -> Icons.Default.Flatware
        "fastfood", "burger" -> Icons.Default.Fastfood
        "local_gas_station", "gas", "fuel" -> Icons.Default.LocalGasStation
        "local_parking", "parking" -> Icons.Default.LocalParking
        "directions_bus", "bus" -> Icons.Default.DirectionsBus
        "local_taxi", "taxi" -> Icons.Default.LocalTaxi
        "cottage" -> Icons.Default.Cottage
        "electric_bolt", "bolt", "electricity" -> Icons.Default.ElectricBolt
        "water_drop", "water" -> Icons.Default.WaterDrop
        "checkroom", "clothing", "hanger" -> Icons.Default.Checkroom
        "devices", "computer" -> Icons.Default.Devices
        "weekend", "sofa", "furniture" -> Icons.Default.Weekend
        "palette", "art" -> Icons.Default.Palette
        "child_care", "baby" -> Icons.Default.ChildCare
        "local_laundry_service", "laundry" -> Icons.Default.LocalLaundryService
        "healing", "first_aid" -> Icons.Default.Healing
        "business_center" -> Icons.Default.BusinessCenter
        "flight_takeoff" -> Icons.Default.FlightTakeoff
        "hotel", "bed" -> Icons.Default.Hotel
        "beach_access", "umbrella" -> Icons.Default.BeachAccess
        "menu_book", "book" -> Icons.Default.MenuBook
        "receipt_long" -> Icons.Default.ReceiptLong
        "sports_esports", "games", "gaming" -> Icons.Default.SportsEsports
        "music_note", "music" -> Icons.Default.MusicNote
        "apps", "grid" -> Icons.Default.Apps
        "stroller" -> Icons.Default.Stroller
        "star" -> Icons.Default.Star
        "update", "history" -> Icons.Default.Update
        "pie_chart", "chart" -> Icons.Default.PieChart
        "directions_walk", "walk" -> Icons.Default.DirectionsWalk
        "monetization_on", "coin", "paid" -> Icons.Default.MonetizationOn
        "directions_bike", "bicycle" -> Icons.Default.DirectionsBike
        "local_pizza", "pizza" -> Icons.Default.LocalPizza
        "favorite", "heart" -> Icons.Default.Favorite
        "family_restroom", "family" -> Icons.Default.FamilyRestroom
        "person" -> Icons.Default.Person
        "storefront" -> Icons.Default.Storefront
        "laptop_mac", "laptop" -> Icons.Default.LaptopMac
        "subscriptions", "subscription" -> Icons.Default.Subscriptions
        "spa", "beauty", "salon" -> Icons.Default.Spa
        "build", "tools", "repair" -> Icons.Default.Build
        "security", "insurance" -> Icons.Default.Security
        "volunteer_activism", "charity", "donation" -> Icons.Default.VolunteerActivism
        "diamond", "jewelry" -> Icons.Default.Diamond
        "redeem", "reward" -> Icons.Default.CardGiftcard
        "local_pharmacy", "pharmacy" -> Icons.Default.LocalPharmacy
        "lunch_dining" -> Icons.Default.LunchDining
        "delivery_dining" -> Icons.Default.DeliveryDining
        "handshake", "debt", "loan" -> Icons.Default.Handshake
        "lightbulb" -> Icons.Default.Lightbulb
        "bakery_dining", "bakery" -> Icons.Default.BakeryDining
        "icecream", "dessert" -> Icons.Default.Icecream
        "local_bar", "drinks" -> Icons.Default.LocalBar
        "ramen_dining", "ramen" -> Icons.Default.RamenDining
        "cake", "birthday" -> Icons.Default.Cake
        "directions_subway", "subway", "metro" -> Icons.Default.DirectionsSubway
        "train" -> Icons.Default.Train
        "local_shipping", "courier", "shipping" -> Icons.Default.LocalShipping
        "car_repair", "maintenance" -> Icons.Default.CarRepair
        "luggage", "vacation" -> Icons.Default.Luggage
        "hiking", "trekking" -> Icons.Default.Hiking
        "camera_alt", "camera", "photo" -> Icons.Default.CameraAlt
        "headphones", "audio" -> Icons.Default.Headphones
        "tv", "television", "streaming" -> Icons.Default.Tv
        "theater_comedy", "events" -> Icons.Default.TheaterComedy
        "sports_soccer", "sports" -> Icons.Default.SportsSoccer
        "self_improvement", "wellness", "yoga" -> Icons.Default.SelfImprovement
        "content_cut", "haircut", "grooming" -> Icons.Default.ContentCut
        "cleaning_services", "cleaning" -> Icons.Default.CleaningServices
        "chair", "decor" -> Icons.Default.Chair
        "yard", "garden" -> Icons.Default.Yard
        "watch", "accessories" -> Icons.Default.Watch
        "calculate", "tax", "accounting" -> Icons.Default.Calculate
        "currency_exchange", "forex", "remittance" -> Icons.Default.CurrencyExchange
        "real_estate_agent", "property", "mortgage" -> Icons.Default.RealEstateAgent
        "mosque", "zakat", "religious" -> Icons.Default.Mosque
        "local_hospital", "hospital", "clinic" -> Icons.Default.LocalHospital
        "medication", "prescription" -> Icons.Default.Medication
        "bike", "motorcycle", "two_wheeler", "cycling" -> Icons.Default.TwoWheeler
        "shopping", "retail", "store" -> Icons.Default.ShoppingBag
        "fuel", "gas_station", "petrol", "petrol_pump" -> Icons.Default.LocalGasStation
        "phone", "call", "mobile" -> Icons.Default.PhoneAndroid
        "groceries", "grocery", "supermarket", "basket" -> Icons.Default.ShoppingCart
        "car", "vehicle", "automobile" -> Icons.Default.DirectionsCar
        "bus", "commute", "transit" -> Icons.Default.DirectionsBus
        "food", "dining", "tea", "cafe" -> Icons.Default.Restaurant
        "wallet", "card" -> Icons.Default.AccountBalanceWallet
        "bills", "utilities", "electricity" -> Icons.Default.Payments
        "rent", "housing", "apartment" -> Icons.Default.Home
        "health", "pharmacy", "medicine" -> Icons.Default.LocalPharmacy
        "education", "books", "study" -> Icons.Default.School
        "entertainment", "movie", "fun" -> Icons.Default.Movie
        "travel", "flight", "trip" -> Icons.Default.Flight
        "gift", "present" -> Icons.Default.CardGiftcard
        "work", "freelance", "salary" -> Icons.Default.Work
        else -> Icons.Default.Category
    }
}

fun deduplicateIconKeys(keys: List<String>): List<String> {
    val seenKeys = mutableSetOf<String>()
    val seenVectors = mutableSetOf<ImageVector>()
    val result = mutableListOf<String>()
    for (raw in keys) {
        val trimmed = raw.trim()
        val norm = trimmed.lowercase()
        if (norm.isEmpty() || !seenKeys.add(norm)) continue
        val vector = getIconForName(norm)
        if (seenVectors.add(vector)) {
            result.add(trimmed)
        }
    }
    return result
}

fun isSameCategoryIcon(selectedIcon: String, candidateIcon: String): Boolean {
    if (selectedIcon.equals(candidateIcon, ignoreCase = true)) return true
    return getIconForName(selectedIcon) == getIconForName(candidateIcon)
}

@Composable
fun FlatEditorialIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = size * 0.50f,
    contentDescription: String? = null,
    isDark: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(tint.copy(alpha = if (isDark) 0.18f else 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun CategoryIcon(
    iconName: String,
    colorHex: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val tint = try {
        Color(android.graphics.Color.parseColor(colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }
    FlatEditorialIconBadge(
        icon = getIconForName(iconName),
        tint = tint,
        modifier = modifier,
        size = size,
        iconSize = size * 0.50f
    )
}

private val GOOGLE_AVATAR_EQ_SIZE_REGEX = Regex("=s\\d+(?:-[a-zA-Z0-9]+)*")
private val GOOGLE_AVATAR_PATH_SIZE_REGEX = Regex("/s\\d+(?:-c)?/")
private val GOOGLE_AVATAR_QUERY_SZ_REGEX = Regex("([?&]sz=)\\d+")

/**
 * Upgrades small Google Account avatar URLs (e.g. `=s96-c`, `/s96-c/`, `?sz=96`)
 * to crisp high-resolution equivalents (`=s512-c` / `?sz=512`) while preserving
 * local file/content URIs and non-Google URLs untouched.
 */
fun resolveHighResProfilePhotoUrl(
    rawUrl: String?,
    targetSizePx: Int = 512
): String? {
    val trimmed = rawUrl?.trim().orEmpty()
    if (trimmed.isBlank()) return null

    val lower = trimmed.lowercase()
    val isGooglePhotoHost = lower.contains("googleusercontent.com") || lower.contains("ggpht.com")
    if (!isGooglePhotoHost) return trimmed

    return when {
        GOOGLE_AVATAR_EQ_SIZE_REGEX.containsMatchIn(trimmed) -> {
            GOOGLE_AVATAR_EQ_SIZE_REGEX.replace(trimmed, "=s${targetSizePx}-c")
        }
        GOOGLE_AVATAR_PATH_SIZE_REGEX.containsMatchIn(trimmed) -> {
            GOOGLE_AVATAR_PATH_SIZE_REGEX.replace(trimmed, "/s${targetSizePx}-c/")
        }
        GOOGLE_AVATAR_QUERY_SZ_REGEX.containsMatchIn(trimmed) -> {
            GOOGLE_AVATAR_QUERY_SZ_REGEX.replace(trimmed, "$1$targetSizePx")
        }
        trimmed.contains("?") -> "$trimmed&sz=$targetSizePx"
        else -> "$trimmed=s${targetSizePx}-c"
    }
}

/**
 * Resolves the effective profile photo URL across custom picked photos and signed-in Google avatars.
 * Respects explicitly chosen local photos while upgrading Google account photo URLs to high resolution.
 */
fun resolveEffectiveProfilePhotoUrl(
    googlePhotoUrl: String?,
    localPhotoUri: String?,
    avatarType: String?,
    targetSizePx: Int = 512
): String? {
    val cleanLocal = localPhotoUri?.trim()?.takeIf { it.isNotBlank() }
    if (avatarType == "PHOTO" && cleanLocal != null) {
        return cleanLocal
    }
    val cleanGoogle = googlePhotoUrl?.trim()?.takeIf { it.isNotBlank() }
    if (cleanGoogle != null) {
        return resolveHighResProfilePhotoUrl(cleanGoogle, targetSizePx = targetSizePx)
    }
    return cleanLocal
}

/**
 * Builds a high-quality Coil [coil.request.ImageRequest] for circular profile avatars so
 * Google photos decode at full high resolution (`Size.ORIGINAL`) and local gallery photos
 * decode sharply at [localTargetPx] without premature downsampling or OOM risk.
 */
@Composable
fun rememberHighResAvatarImageRequest(
    photoUrl: String?,
    localTargetPx: Int = 512
): coil.request.ImageRequest? {
    val context = androidx.compose.ui.platform.LocalContext.current
    val resolvedUrl = remember(photoUrl) {
        resolveHighResProfilePhotoUrl(photoUrl, targetSizePx = localTargetPx.coerceAtLeast(512))
    }
    return remember(context, resolvedUrl, localTargetPx) {
        resolvedUrl?.let { url ->
            val builder = coil.request.ImageRequest.Builder(context)
                .data(url)
                .crossfade(true)
            if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                builder.size(coil.size.Size.ORIGINAL)
            } else {
                builder
                    .size(localTargetPx, localTargetPx)
                    .scale(coil.size.Scale.FILL)
                    .precision(coil.size.Precision.EXACT)
            }
            builder.build()
        }
    }
}

@Composable
fun AvatarBadge(
    initials: String,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    photoUrl: String? = null,
    symbolName: String? = null,
    backgroundColor: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null
) {
    val contentColor = if (backgroundColor.luminance() > 0.55f) Color(0xFF0F172A) else Color.White
    val avatarRequest = rememberHighResAvatarImageRequest(photoUrl = photoUrl, localTargetPx = 512)
    val badgeContent: @Composable () -> Unit = {
        Box(contentAlignment = Alignment.Center) {
            if (avatarRequest != null) {
                coil.compose.AsyncImage(
                    model = avatarRequest,
                    contentDescription = "Avatar",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                    modifier = Modifier.size(size)
                )
            } else if (!symbolName.isNullOrBlank() && symbolName != "initials") {
                val icon = getIconForName(symbolName)
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(size * 0.52f)
                )
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = contentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.36f).sp
                    )
                )
            }
        }
    }

    if (onClick != null) {
        Surface(
            modifier = modifier.size(size),
            shape = CircleShape,
            color = backgroundColor,
            contentColor = contentColor,
            onClick = onClick,
            content = badgeContent
        )
    } else {
        Surface(
            modifier = modifier.size(size),
            shape = CircleShape,
            color = backgroundColor,
            contentColor = contentColor,
            content = badgeContent
        )
    }
}

/**
 * Two-slot horizontal row (e.g., category/subtitle on the start and wallet/transfer path on the end)
 * that allocates full intrinsic width to whichever side is shorter so neither label truncates early
 * while unused horizontal space remains.
 */
@Composable
fun BalancedTwoSlotMetaRow(
    startText: String,
    endText: String,
    startStyle: TextStyle,
    endStyle: TextStyle,
    modifier: Modifier = Modifier,
    horizontalGap: Dp = 8.dp
) {
    val hasStart = startText.isNotBlank()
    val hasEnd = endText.isNotBlank()
    if (!hasStart && !hasEnd) return

    if (!hasStart) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = endText,
                style = endStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End
            )
        }
        return
    }

    if (!hasEnd) {
        Text(
            text = startText,
            style = startStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier.fillMaxWidth()
        )
        return
    }

    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            Text(
                text = startText,
                style = startStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = endText,
                style = endStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End
            )
        }
    ) { measurables, constraints ->
        val gapPx = horizontalGap.roundToPx().coerceAtLeast(0)
        val startMeasurable = measurables.getOrNull(0)
        val endMeasurable = measurables.getOrNull(1)
        if (startMeasurable == null || endMeasurable == null) {
            return@Layout layout(constraints.minWidth, constraints.minHeight) {}
        }

        if (!constraints.hasBoundedWidth) {
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val s = startMeasurable.measure(loose)
            val e = endMeasurable.measure(loose)
            val width = (s.width + gapPx + e.width).coerceIn(constraints.minWidth, constraints.maxWidth)
            val height = maxOf(s.height, e.height).coerceIn(constraints.minHeight, constraints.maxHeight)
            return@Layout layout(width, height) {
                s.placeRelative(0, (height - s.height) / 2)
                e.placeRelative((width - e.width).coerceAtLeast(0), (height - e.height) / 2)
            }
        }

        val maxRowWidth = constraints.maxWidth.coerceAtLeast(0)
        val avail = (maxRowWidth - gapPx).coerceAtLeast(0)
        val heightConstraint = if (constraints.hasBoundedHeight) constraints.maxHeight else Constraints.Infinity
        val startIntrinsic = runCatching { startMeasurable.maxIntrinsicWidth(heightConstraint) }
            .getOrDefault(avail / 2)
            .coerceIn(0, avail)
        val endIntrinsic = runCatching { endMeasurable.maxIntrinsicWidth(heightConstraint) }
            .getOrDefault(avail / 2)
            .coerceIn(0, avail)

        val sPlaceable: Placeable
        val ePlaceable: Placeable

        if (startIntrinsic + endIntrinsic <= avail) {
            sPlaceable = startMeasurable.measure(
                constraints.copy(minWidth = 0, maxWidth = avail, minHeight = 0)
            )
            ePlaceable = endMeasurable.measure(
                constraints.copy(
                    minWidth = 0,
                    maxWidth = (avail - sPlaceable.width).coerceAtLeast(0),
                    minHeight = 0
                )
            )
        } else {
            val startShareCap = (avail * 0.45f).toInt().coerceAtLeast(0)
            val endShareCap = (avail * 0.55f).toInt().coerceAtLeast(0)
            when {
                startIntrinsic <= startShareCap -> {
                    sPlaceable = startMeasurable.measure(
                        constraints.copy(minWidth = 0, maxWidth = startShareCap, minHeight = 0)
                    )
                    ePlaceable = endMeasurable.measure(
                        constraints.copy(
                            minWidth = 0,
                            maxWidth = (avail - sPlaceable.width).coerceAtLeast(0),
                            minHeight = 0
                        )
                    )
                }
                endIntrinsic <= endShareCap -> {
                    ePlaceable = endMeasurable.measure(
                        constraints.copy(minWidth = 0, maxWidth = endShareCap, minHeight = 0)
                    )
                    sPlaceable = startMeasurable.measure(
                        constraints.copy(
                            minWidth = 0,
                            maxWidth = (avail - ePlaceable.width).coerceAtLeast(0),
                            minHeight = 0
                        )
                    )
                }
                else -> {
                    val sMax = (avail * 0.48f).toInt().coerceAtLeast(0)
                    sPlaceable = startMeasurable.measure(
                        constraints.copy(minWidth = 0, maxWidth = sMax, minHeight = 0)
                    )
                    ePlaceable = endMeasurable.measure(
                        constraints.copy(
                            minWidth = 0,
                            maxWidth = (avail - sPlaceable.width).coerceAtLeast(0),
                            minHeight = 0
                        )
                    )
                }
            }
        }

        val rowWidth = maxRowWidth.coerceAtLeast(constraints.minWidth)
        val rowHeight = maxOf(sPlaceable.height, ePlaceable.height)
            .coerceIn(constraints.minHeight, constraints.maxHeight)

        layout(rowWidth, rowHeight) {
            sPlaceable.placeRelative(0, (rowHeight - sPlaceable.height) / 2)
            val endX = (rowWidth - ePlaceable.width).coerceAtLeast(sPlaceable.width + gapPx)
            ePlaceable.placeRelative(
                x = endX.coerceAtMost((rowWidth - ePlaceable.width).coerceAtLeast(0)),
                y = (rowHeight - ePlaceable.height) / 2
            )
        }
    }
}

/**
 * Single shared animation specification for every toggle switch across the app
 * (thumb horizontal spring travel, subtle tactile press stretch/elevation,
 * and track/thumb/rim color transitions).
 */
object CompactSwitchAnimationDefaults {
    const val ColorDurationMs: Int = 220

    fun thumbProgressSpec(reducedMotion: Boolean) = if (reducedMotion) {
        snap<Float>()
    } else {
        spring<Float>(
            dampingRatio = 0.78f,
            stiffness = 460f
        )
    }

    fun thumbPressSpec(reducedMotion: Boolean) = if (reducedMotion) {
        snap<Dp>()
    } else {
        spring<Dp>(
            dampingRatio = 0.82f,
            stiffness = 520f
        )
    }

    fun colorSpec(reducedMotion: Boolean) = if (reducedMotion) {
        snap<Color>()
    } else {
        tween<Color>(durationMillis = ColorDurationMs, easing = FastOutSlowInEasing)
    }

    fun alphaSpec(reducedMotion: Boolean) = if (reducedMotion) {
        snap<Float>()
    } else {
        tween<Float>(durationMillis = ColorDurationMs, easing = FastOutSlowInEasing)
    }
}

/**
 * Tactile capsule toggle switch (~50.dp x 28.dp) with balanced 3.dp inset padding,
 * soft recessed track depth, subtle thumb elevation shadow, dynamic theme accent when ON,
 * frosted neutral track when OFF, and unified smooth press/spring animation.
 *
 * When embedded inside a row-level `.toggleable(...)` container with `onCheckedChange = null`,
 * pass the row's `MutableInteractionSource` via [interactionSource] so press/release feedback
 * matches standalone switches identically across every screen.
 */
@Composable
fun CompactSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    checkedThumbColor: Color = Color.White,
    checkedTrackColor: Color = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor: Color = Color.White,
    uncheckedTrackColor: Color = if (LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)) {
        Color(0xFF333C4F)
    } else {
        Color(0xFFD6DEE8)
    },
    uncheckedBorderColor: Color = Color.Transparent,
    disabledCheckedThumbColor: Color = checkedThumbColor.copy(alpha = 0.72f),
    disabledCheckedTrackColor: Color = checkedTrackColor.copy(alpha = 0.36f),
    disabledUncheckedThumbColor: Color = uncheckedThumbColor.copy(alpha = 0.72f),
    disabledUncheckedTrackColor: Color = if (LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)) {
        Color(0xFF283040)
    } else {
        Color(0xFFE4E9F1)
    }
) {
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val trackWidth = 50.dp
    val trackHeight = 28.dp
    val thumbPadding = 3.dp
    val thumbDiameter = 22.dp
    val thumbPressedExtraWidth = 3.5.dp

    val effectiveInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by effectiveInteractionSource.collectIsPressedAsState()

    val reducedMotion = rememberReducedMotionEnabled()
    val floatSpec = remember(reducedMotion) { CompactSwitchAnimationDefaults.thumbProgressSpec(reducedMotion) }
    val dpSpec = remember(reducedMotion) { CompactSwitchAnimationDefaults.thumbPressSpec(reducedMotion) }
    val colorSpec = remember(reducedMotion) { CompactSwitchAnimationDefaults.colorSpec(reducedMotion) }

    val thumbProgressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = floatSpec,
        label = "compact_switch_thumb_progress"
    )
    val animatedThumbWidth by animateDpAsState(
        targetValue = if (enabled && isPressed && !reducedMotion) {
            thumbDiameter + thumbPressedExtraWidth
        } else {
            thumbDiameter
        },
        animationSpec = dpSpec,
        label = "compact_switch_thumb_width"
    )
    val animatedThumbElevation by animateDpAsState(
        targetValue = when {
            !enabled -> 0.5.dp
            isPressed -> 1.25.dp
            else -> 2.5.dp
        },
        animationSpec = dpSpec,
        label = "compact_switch_thumb_elevation"
    )

    val targetTrackColor = when {
        enabled && checked -> checkedTrackColor
        enabled && !checked -> uncheckedTrackColor
        !enabled && checked -> disabledCheckedTrackColor
        else -> disabledUncheckedTrackColor
    }
    val targetThumbColor = when {
        enabled && checked -> checkedThumbColor
        enabled && !checked -> uncheckedThumbColor
        !enabled && checked -> disabledCheckedThumbColor
        else -> disabledUncheckedThumbColor
    }
    val targetBorderColor = when {
        checked -> Color.Transparent
        enabled -> uncheckedBorderColor
        else -> uncheckedBorderColor.copy(alpha = 0.5f)
    }
    val targetRimBorderColor = if (checked) {
        Color.White.copy(alpha = if (isDark) 0.12f else 0.22f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
    }

    val trackColor by animateColorAsState(
        targetValue = targetTrackColor,
        animationSpec = colorSpec,
        label = "compact_switch_track_color"
    )
    val thumbColor by animateColorAsState(
        targetValue = targetThumbColor,
        animationSpec = colorSpec,
        label = "compact_switch_thumb_color"
    )
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = colorSpec,
        label = "compact_switch_border_color"
    )
    val rimBorderColor by animateColorAsState(
        targetValue = targetRimBorderColor,
        animationSpec = colorSpec,
        label = "compact_switch_rim_border_color"
    )

    // Soft recessed track sheen: gentle top inner shade tapering into clean lower highlight
    val trackRecessBrush = remember(isDark) {
        Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = if (isDark) 0.16f else 0.08f),
            0.35f to Color.Transparent,
            0.82f to Color.Transparent,
            1.0f to Color.White.copy(alpha = if (isDark) 0.05f else 0.16f)
        )
    }
    // Whisper-soft curved dome shading on the white/tinted thumb (no harsh outline)
    val thumbDomeBrush = remember(thumbColor) {
        val bottomTint = if (thumbColor.luminance() > 0.5f) Color(0xFFE4EBF3) else Color.Black
        Brush.verticalGradient(
            colors = listOf(
                thumbColor,
                lerp(thumbColor, bottomTint, 0.09f)
            )
        )
    }
    val thumbSubtleRimBrush = remember(isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.70f else 0.90f),
                Color.Black.copy(alpha = if (isDark) 0.10f else 0.04f)
            )
        )
    }

    val density = LocalDensity.current
    val availableTravelDp = (trackWidth - animatedThumbWidth - (thumbPadding * 2)).coerceAtLeast(0.dp)
    val availableTravelPx = with(density) { availableTravelDp.toPx() }

    val containerModifier = if (onCheckedChange != null) {
        modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = effectiveInteractionSource,
                indication = ripple(bounded = false, radius = 24.dp),
                onValueChange = onCheckedChange
            )
    } else {
        modifier
    }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(width = trackWidth, height = trackHeight),
            contentAlignment = Alignment.CenterStart
        ) {
            // Pill / capsule recessed track
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .background(trackColor)
                    .background(trackRecessBrush)
                    .then(
                        if (borderColor != Color.Transparent) {
                            Modifier.border(width = 0.75.dp, color = borderColor, shape = CircleShape)
                        } else {
                            Modifier.border(
                                width = 0.5.dp,
                                color = rimBorderColor,
                                shape = CircleShape
                            )
                        }
                    )
            )

            // Soft-depth tactile thumb (reads animated progress in layout/draw phases only)
            Box(
                modifier = Modifier
                    .padding(horizontal = thumbPadding)
                    .offset {
                        IntOffset(
                            x = (availableTravelPx * thumbProgressState.value).roundToInt(),
                            y = 0
                        )
                    }
                    .graphicsLayer {
                        if (!reducedMotion) {
                            val midSlideFactor = (1f - kotlin.math.abs(thumbProgressState.value - 0.5f) * 2f)
                                .coerceIn(0f, 1f)
                            scaleX = 1f + 0.06f * midSlideFactor
                            scaleY = 1f - 0.025f * midSlideFactor
                        }
                    }
                    .size(width = animatedThumbWidth, height = thumbDiameter)
                    .shadow(
                        elevation = animatedThumbElevation,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.26f else 0.12f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.18f)
                    )
                    .clip(CircleShape)
                    .background(thumbDomeBrush)
                    .border(width = 0.5.dp, brush = thumbSubtleRimBrush, shape = CircleShape)
            )
        }
    }
}

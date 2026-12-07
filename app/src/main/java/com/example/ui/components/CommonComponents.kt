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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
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
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.10f),
                    Color.Black.copy(alpha = 0.28f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color(0x1A6366F1),
                    Color(0x220F172A)
                )
            )
        }
    }

    fun borderBrush(isDarkTheme: Boolean, accentColor: Color?, isRoyalIndigo: Boolean): Brush {
        if (isRoyalIndigo || accentColor == null) {
            return if (isDarkTheme) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.10f),
                        Color.Black.copy(alpha = 0.28f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        Color(0x1A6366F1),
                        Color(0x220F172A)
                    )
                )
            }
        }
        return if (isDarkTheme) {
            Brush.verticalGradient(
                colors = listOf(
                    lerp(Color.White, accentColor, 0.24f).copy(alpha = 0.24f),
                    accentColor.copy(alpha = 0.14f),
                    Color.Black.copy(alpha = 0.28f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    accentColor.copy(alpha = 0.15f),
                    Color(0x1E0F172A)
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
        if (isDarkTheme) Color.Black.copy(alpha = 0.36f) else Color(0xFF0F172A).copy(alpha = 0.08f)

    fun shadowSpotColor(isDarkTheme: Boolean): Color =
        if (isDarkTheme) Color.Black.copy(alpha = 0.52f) else Color(0xFF0F172A).copy(alpha = 0.15f)
}

fun Modifier.bentoCardDepth(
    shape: Shape,
    isDarkTheme: Boolean,
    elevation: Dp = BentoCardDefaults.DefaultElevation
): Modifier = if (elevation > 0.dp) {
    this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = BentoCardDefaults.shadowAmbientColor(isDarkTheme),
            spotColor = BentoCardDefaults.shadowSpotColor(isDarkTheme)
        )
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

    val cardShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val cardModifier = modifier.bentoCardDepth(
        shape = cardShape,
        isDarkTheme = isDarkTheme,
        elevation = elevation
    )

    key(isDarkTheme, themeColor) {
        if (onClick != null) {
            Card(
                onClick = onClick,
                modifier = cardModifier,
                shape = cardShape,
                colors = CardDefaults.cardColors(
                    containerColor = bgColor,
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
                    containerColor = bgColor,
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
            .padding(horizontal = 20.dp, vertical = 6.dp),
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

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = getIconForName(iconName),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.52f)
        )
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
    val badgeContent: @Composable () -> Unit = {
        Box(contentAlignment = Alignment.Center) {
            if (!photoUrl.isNullOrBlank()) {
                coil.compose.AsyncImage(
                    model = photoUrl,
                    contentDescription = "Avatar",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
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
 * Tactile capsule toggle switch (~50.dp x 28.dp) with balanced 3.dp inset padding,
 * soft recessed track depth, subtle thumb elevation shadow, dynamic theme accent when ON,
 * frosted neutral track when OFF, and smooth press/slide animation.
 */
@Composable
fun CompactSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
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

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val reducedMotion = rememberReducedMotionEnabled()
    val animDuration = if (reducedMotion) 1 else 220
    val floatSpec = if (reducedMotion) {
        snap<Float>()
    } else {
        spring<Float>(
            dampingRatio = 0.78f,
            stiffness = 460f
        )
    }
    val dpSpec = if (reducedMotion) {
        snap<Dp>()
    } else {
        spring<Dp>(
            dampingRatio = 0.82f,
            stiffness = 520f
        )
    }
    val colorSpec = if (reducedMotion) {
        snap<Color>()
    } else {
        tween<Color>(durationMillis = animDuration, easing = FastOutSlowInEasing)
    }

    val thumbProgress by animateFloatAsState(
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

    val midSlideFactor = (1f - kotlin.math.abs(thumbProgress - 0.5f) * 2f).coerceIn(0f, 1f)
    val thumbScaleX = if (reducedMotion) 1f else 1f + 0.06f * midSlideFactor
    val thumbScaleY = if (reducedMotion) 1f else 1f - 0.025f * midSlideFactor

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
                interactionSource = interactionSource,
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
                                color = if (checked) {
                                    Color.White.copy(alpha = if (isDark) 0.12f else 0.22f)
                                } else {
                                    if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
                                },
                                shape = CircleShape
                            )
                        }
                    )
            )

            // Soft-depth tactile thumb
            Box(
                modifier = Modifier
                    .padding(horizontal = thumbPadding)
                    .offset {
                        IntOffset(
                            x = (availableTravelPx * thumbProgress).roundToInt(),
                            y = 0
                        )
                    }
                    .graphicsLayer {
                        scaleX = thumbScaleX
                        scaleY = thumbScaleY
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

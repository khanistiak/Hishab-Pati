package com.example.ui.screens.accounts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Contactless
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WalletCardDesign
import com.example.data.local.entity.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.ui.screens.home.resolveAccountCardColor
import com.example.ui.theme.LocalCategoryCardDesigns
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.containsBengaliScript
import com.example.ui.theme.dualScriptAnnotatedString
import com.example.ui.util.AppStrings
import com.example.data.local.entity.noteFieldValue
import com.example.ui.util.CurrencyFormatter
import kotlin.math.abs

/**
 * Shared visual data contract for [HishabPatiAccountCard] across:
 * Home Card Stack, Home Card Carousel, Account Details Hero Card, and Add/Edit Live Card Preview.
 */
internal const val LARGE_PAYMENT_CARD_ASPECT_RATIO = 1.74f

internal fun resolveLargePaymentCardHeight(cardWidth: Dp): Dp =
    (cardWidth / LARGE_PAYMENT_CARD_ASPECT_RATIO).coerceIn(172.dp, 206.dp)

private val AutoDefaultCardColorHexes = setOf(
    "#2563EB", "#1E293B", "#475569", "#1E2F5C", "#3949AB", "#1E2A78", "#2E3FA8", "#5C6BC0",
    "#D97706", "#92400E", "#F59E0B", "#B45309", "#78350F", "#C89B3C",
    "#059669", "#065F46", "#10B981", "#DB2777", "#9D174D", "#4F46E5", "#1E88E5"
)

internal fun AccountEntity.cardDesignOverride(): WalletCardDesign? {
    val raw = noteFieldValue("CardDesign").trim()
    if (raw.isBlank() || raw.equals("default", ignoreCase = true)) return null
    return WalletCardDesign.entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) }
}

internal fun AccountEntity.resolveCustomCardColor(): Color? {
    val explicitFlag = noteFieldValue("CustomColor").trim()
    if (explicitFlag.equals("false", ignoreCase = true)) return null
    val hex = colorHex.trim()
    if (hex.isBlank() || hex == "#000000" || hex == "0" || hex.equals("default", ignoreCase = true)) {
        return null
    }
    if (!explicitFlag.equals("true", ignoreCase = true) && hex.uppercase() in AutoDefaultCardColorHexes) {
        return null
    }
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        null
    }
}

data class AccountCardVisualModel(
    val name: String,
    val institution: String,
    val type: AccountType,
    val balance: Double,
    val baseColor: Color,
    val customColor: Color? = null,
    val last4: String = "",
    val network: String = "",
    val subtype: String = "",
    val location: String = "",
    val tier: String = "",
    val billingDate: String = ""
)

fun AccountEntity.toCardVisualModel(): AccountCardVisualModel {
    val parts = notes.split("|")
    val network = parts.firstOrNull { it.startsWith("Network:") }
        ?.removePrefix("Network:")?.trim().orEmpty()
    val subtype = parts.firstOrNull { it.startsWith("Subtype:") }
        ?.removePrefix("Subtype:")?.trim().orEmpty()
    val location = parts.firstOrNull { it.startsWith("Location:") }
        ?.removePrefix("Location:")?.trim().orEmpty()
    val tier = parts.firstOrNull { it.startsWith("Tier:") }
        ?.removePrefix("Tier:")?.trim().orEmpty()

    val displayBalance = if (type == AccountType.CREDIT_CARD) {
        com.example.data.repository.CardLedgerHelper.computeCreditCardOutstanding(balance)
    } else {
        balance
    }

    return AccountCardVisualModel(
        name = name,
        institution = institution,
        type = type,
        balance = displayBalance,
        baseColor = resolveAccountCardColor(this),
        customColor = resolveCustomCardColor(),
        last4 = accountNumberLast4,
        network = network,
        subtype = subtype,
        location = location,
        tier = tier,
        billingDate = billingDate
    )
}

/**
 * Unified bespoke wallet/account card component for Hishab Pati.
 * Preserves user-chosen colors ([AccountCardVisualModel.baseColor]) while applying
 * category-specific surface artwork, hardware elements (EMV chip + NFC ONLY on Bank/Credit),
 * and brand/network emblems.
 */
@Composable
fun HishabPatiAccountCard(
    model: AccountCardVisualModel,
    currencySymbol: String,
    modifier: Modifier = Modifier,
    isBalanceVisible: Boolean = true,
    language: AppLanguage = AppLanguage.ENGLISH,
    cornerRadius: Dp = 22.dp,
    shadowElevation: Dp = 8.dp,
    peekingHeaderOnly: Boolean = false,
    hideContent: Boolean = false,
    peekingAmount: Float = if (peekingHeaderOnly) 1f else 0f,
    contentVisibility: Float = if (hideContent) 0f else 1f,
    cardDesignOverride: WalletCardDesign? = null,
    onClick: (() -> Unit)? = null
) {
    val activeCardDesign = cardDesignOverride ?: LocalCategoryCardDesigns.current.forType(model.type)
    val isBangla = language == AppLanguage.BANGLA
    val isCredit = model.type == AccountType.CREDIT_CARD
    val isBank = model.type == AccountType.BANK
    val isMfs = model.type == AccountType.MFS
    val isCash = model.type == AccountType.CASH
    val hasHardwareChip = isCredit || isBank

    val mfsProviderKey = model.institution.ifBlank { model.name }
    val isUpayBrand = isUpayBrandCard(model.type, mfsProviderKey, model.baseColor)
    val isGPayBrand = isGPayBrandCard(model.type, mfsProviderKey, model.baseColor)
    val isIPayBrand = isIPayBrandCard(model.type, mfsProviderKey, model.baseColor)
    val isDMoneyBrand = isDMoneyBrandCard(model.type, mfsProviderKey, model.baseColor)
    val isPathaoPayBrand = isPathaoPayBrandCard(model.type, mfsProviderKey, model.baseColor)

    val gradientColors = remember(
        model.baseColor,
        model.type,
        isUpayBrand,
        isGPayBrand,
        isIPayBrand,
        isDMoneyBrand,
        isPathaoPayBrand
    ) {
        when {
            isUpayBrand -> buildUpayCardGradient()
            isGPayBrand -> buildGPayCardGradient()
            isIPayBrand -> buildIPayCardGradient()
            isDMoneyBrand -> buildDMoneyCardGradient()
            isPathaoPayBrand -> buildPathaoPayCardGradient()
            else -> buildAccountCardGradient(model.baseColor, model.type)
        }
    }

    val isLuxuryMetal = activeCardDesign.isLuxuryMetalDesign()
    val isGoldenAmberBank = !isLuxuryMetal && (
        model.baseColor == BankAmberMid ||
            model.baseColor == BankAmberDeep ||
            model.baseColor == BankAmberHighlight
        )
    val luxuryTextShadow = remember(activeCardDesign, model.customColor, isGoldenAmberBank) {
        if (activeCardDesign.needsLuxuryTextShadow(model.customColor)) {
            Shadow(
                color = Color.Black.copy(alpha = 0.44f),
                offset = Offset(0f, 1.5f),
                blurRadius = 4f
            )
        } else if (isGoldenAmberBank) {
            Shadow(
                color = Color(0xFF451A03).copy(alpha = 0.36f),
                offset = Offset(0f, 1.2f),
                blurRadius = 3.5f
            )
        } else {
            null
        }
    }
    val isChampagneGold = !isLuxuryMetal && !isUpayBrand && isMetallicGoldCard(model.baseColor)
    val isLightMetallicSurface = !isLuxuryMetal && !isUpayBrand && !isChampagneGold && model.baseColor.luminance() > 0.48f
    val isLightSurface = !isLuxuryMetal && (isUpayBrand || isChampagneGold || isLightMetallicSurface)
    val darkAccentInkColor = when {
        isUpayBrand -> Color(0xFF104C8E)
        isChampagneGold -> Color(0xFF5C3E0E)
        else -> Color(0xFF1E293B)
    }
    val darkShadowTint = when {
        isUpayBrand -> Color(0xFF104C8E)
        isChampagneGold -> Color(0xFF5C3E0E)
        else -> Color(0xFF334155)
    }

    val primaryInk = when {
        isLuxuryMetal -> Color.White
        isUpayBrand -> Color(0xFF0C2D57)
        isChampagneGold -> Color(0xFF1F1605)
        isLightMetallicSurface -> Color(0xFF0F172A)
        else -> Color.White
    }
    val secondaryInk = when {
        isLuxuryMetal -> Color.White.copy(alpha = 0.80f)
        isUpayBrand -> Color(0xFF104C8E)
        isChampagneGold -> Color(0xFF3E2C0A)
        isLightMetallicSurface -> Color(0xFF334155)
        else -> Color.White.copy(alpha = 0.78f)
    }
    val peekingLast4Ink = when {
        isLuxuryMetal -> Color.White.copy(alpha = 0.74f)
        isUpayBrand -> Color(0xFF104C8E).copy(alpha = 0.82f)
        isChampagneGold -> Color(0xFF3E2C0A).copy(alpha = 0.86f)
        isLightMetallicSurface -> Color(0xFF475569)
        else -> Color.White.copy(alpha = 0.72f)
    }
    val balanceLabelInk = when {
        isLuxuryMetal -> Color.White.copy(alpha = 0.76f)
        isUpayBrand -> Color(0xFF0C2D57).copy(alpha = 0.76f)
        isChampagneGold -> Color(0xFF3B2909).copy(alpha = 0.88f)
        isLightMetallicSurface -> Color(0xFF334155).copy(alpha = 0.84f)
        else -> Color.White.copy(alpha = 0.74f)
    }
    val bottomDetailInk = when {
        isLuxuryMetal -> Color.White.copy(alpha = 0.90f)
        isUpayBrand -> Color(0xFF0C2D57).copy(alpha = 0.88f)
        isChampagneGold -> Color(0xFF241906)
        isLightMetallicSurface -> Color(0xFF1E293B).copy(alpha = 0.90f)
        else -> Color.White.copy(alpha = 0.88f)
    }
    val iconBadgeBg = when {
        isLuxuryMetal -> Color.White.copy(alpha = 0.16f)
        isUpayBrand -> Color(0xFF104C8E).copy(alpha = 0.14f)
        isChampagneGold -> Color(0xFF3E2C0A).copy(alpha = 0.14f)
        isLightMetallicSurface -> Color(0xFF0F172A).copy(alpha = 0.10f)
        else -> Color.White.copy(alpha = 0.22f)
    }
    val mfsPillBg = when {
        isLuxuryMetal -> Color.White.copy(alpha = 0.16f)
        isUpayBrand -> Color(0xFF104C8E).copy(alpha = 0.14f)
        isChampagneGold -> Color(0xFF3E2C0A).copy(alpha = 0.14f)
        isLightMetallicSurface -> Color(0xFF0F172A).copy(alpha = 0.10f)
        else -> Color.White.copy(alpha = 0.18f)
    }
    val mfsPillBorder = when {
        isLuxuryMetal -> Color.White.copy(alpha = 0.28f)
        isUpayBrand -> Color(0xFF104C8E).copy(alpha = 0.28f)
        isChampagneGold -> Color(0xFF3E2C0A).copy(alpha = 0.28f)
        isLightMetallicSurface -> Color(0xFF0F172A).copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.28f)
    }

    val cardShape = RoundedCornerShape(cornerRadius)
    val specularRimBrush = remember { build3DSpecularRimBrush() }

    val displayName = model.name.ifBlank {
        when (model.type) {
            AccountType.CREDIT_CARD -> AppStrings.t("credit_card_label", language)
            AccountType.BANK -> model.subtype.ifBlank { AppStrings.t("account_label", language) }
            AccountType.CASH -> AppStrings.t("cash", language)
            AccountType.MFS -> if (model.institution.isNotBlank()) "${model.institution} Wallet" else AppStrings.t("mobile_wallet", language)
            AccountType.OTHER -> AppStrings.t("other", language)
        }
    }

    val topSubtitle = when (model.type) {
        AccountType.CREDIT_CARD -> model.institution.ifBlank { AppStrings.t("credit_card_label", language) }.uppercase()
        AccountType.BANK -> model.institution.ifBlank { AppStrings.t("account_label", language) }.uppercase()
        AccountType.MFS -> model.institution.ifBlank { AppStrings.t("mobile_wallet", language) }
        AccountType.CASH -> model.location.ifBlank { AppStrings.t("physical_cash", language) }
        AccountType.OTHER -> model.institution.ifBlank { AppStrings.t("other", language) }
    }

    val formattedBalance = if (isBalanceVisible) {
        CurrencyFormatter.format(amount = model.balance, symbol = currencySymbol, language = language)
    } else {
        "••••••••"
    }

    val formattedLast4 = remember(model.last4, isBangla) {
        if (model.last4.isBlank()) ""
        else if (isBangla) CurrencyFormatter.convertToBanglaDigits(model.last4)
        else model.last4
    }

    val shadowColor = when {
        isLuxuryMetal -> (activeCardDesign.luxuryShadowTint(model.customColor) ?: Color(0xFF0B0D12)).copy(alpha = 0.40f)
        isUpayBrand -> Color(0xFFC29B00).copy(alpha = 0.30f)
        isChampagneGold -> ChampagneGoldBase.copy(alpha = 0.34f)
        isGPayBrand -> Color(0xFF2E3583).copy(alpha = 0.36f)
        else -> model.baseColor.copy(alpha = 0.34f)
    }
    val baseGradientBrush = remember(gradientColors) {
        Brush.linearGradient(
            colors = gradientColors,
            start = Offset.Zero,
            end = Offset.Infinite
        )
    }
    val containerModifier = modifier
        .shadow(
            elevation = shadowElevation,
            shape = cardShape,
            ambientColor = shadowColor,
            spotColor = shadowColor
        )
        .clip(cardShape)
        .background(baseGradientBrush)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Box(modifier = containerModifier) {
        // 0. Bespoke multi-tone brand accent glow for Upay, GPay, iPay, D Money & Pathao Pay
        if (!isLuxuryMetal) {
            MfsBrandAccentOverlay(
                isUpayBrand = isUpayBrand,
                isGPayBrand = isGPayBrand,
                isIPayBrand = isIPayBrand,
                isDMoneyBrand = isDMoneyBrand,
                isPathaoPayBrand = isPathaoPayBrand,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 1. Clean static category-chosen bespoke artwork
        AccountCardPatternCanvas(
            type = model.type,
            design = activeCardDesign,
            isMini = false,
            useDarkAccentInk = isLightSurface,
            darkAccentInkColor = darkAccentInkColor,
            customColor = model.customColor,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Realistic 3D studio top-left catch-light glow + bottom-right ambient vignette
        Card3DLightingOverlay(
            isLightSurface = isLightSurface,
            darkShadowTint = darkShadowTint,
            modifier = Modifier.fillMaxSize()
        )

        // 3. Card Typography & Hardware Content (continuous crossfade between peeking strip and full card)
        val resolvedPeeking = peekingAmount.coerceIn(0f, 1f)
        val resolvedVisibility = contentVisibility.coerceIn(0f, 1f)
        val fullContentAlpha = (resolvedVisibility * (1f - resolvedPeeking)).coerceIn(0f, 1f)
        val peekingStripAlpha = (resolvedVisibility * resolvedPeeking).coerceIn(0f, 1f)

        val styledDisplayName = remember(displayName) {
            dualScriptAnnotatedString(displayName)
        }
        val styledTopSubtitle = remember(topSubtitle) {
            dualScriptAnnotatedString(topSubtitle)
        }
        val topSubtitleHasBengali = remember(topSubtitle) {
            containsBengaliScript(topSubtitle)
        }

        if (peekingStripAlpha > 0.005f) {
            val peekingLast4 = remember(model.last4, isBangla) {
                val raw = model.last4.trim()
                if (raw.isBlank()) "" else {
                    val digits = if (raw.length > 4) raw.takeLast(4) else raw
                    if (isBangla) CurrencyFormatter.convertToBanglaDigits(digits) else digits
                }
            }
            val styledPeekingLast4 = remember(peekingLast4) {
                if (peekingLast4.isBlank()) null else dualScriptAnnotatedString("••$peekingLast4")
            }
            val styledPeekingBalance = remember(formattedBalance) {
                dualScriptAnnotatedString(formattedBalance)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = peekingStripAlpha }
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)
                    .height(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = iconBadgeBg,
                        modifier = Modifier.size(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (model.type) {
                                    AccountType.CREDIT_CARD -> Icons.Default.CreditCard
                                    AccountType.BANK -> Icons.Default.AccountBalance
                                    AccountType.CASH -> Icons.Default.Payments
                                    AccountType.MFS -> Icons.Default.PhoneAndroid
                                    AccountType.OTHER -> Icons.Default.AccountBalance
                                },
                                contentDescription = null,
                                tint = primaryInk,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = styledDisplayName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = OutfitFontFamily,
                                color = primaryInk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                letterSpacing = 0.sp
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (styledPeekingLast4 != null) {
                            Text(
                                text = styledPeekingLast4,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = OutfitFontFamily,
                                    color = peekingLast4Ink,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    letterSpacing = 0.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Text(
                    text = styledPeekingBalance,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = OutfitFontFamily,
                        color = primaryInk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        letterSpacing = 0.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = 10.dp)
                )
            }
        }

        if (fullContentAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = fullContentAlpha }
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // TOP ROW
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = 12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = iconBadgeBg,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when (model.type) {
                                        AccountType.CREDIT_CARD -> Icons.Default.CreditCard
                                        AccountType.BANK -> Icons.Default.AccountBalance
                                        AccountType.CASH -> Icons.Default.Payments
                                        AccountType.MFS -> Icons.Default.PhoneAndroid
                                        AccountType.OTHER -> Icons.Default.AccountBalance
                                    },
                                    contentDescription = null,
                                    tint = primaryInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (!isMfs) {
                            Column {
                                Text(
                                    text = styledDisplayName,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = OutfitFontFamily,
                                        color = primaryInk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        lineHeight = 18.sp,
                                        letterSpacing = 0.sp,
                                        shadow = luxuryTextShadow
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = styledTopSubtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = OutfitFontFamily,
                                        color = secondaryInk,
                                        fontSize = 10.sp,
                                        letterSpacing = if (topSubtitleHasBengali) 0.sp else if (hasHardwareChip) 0.7.sp else 0.1.sp,
                                        fontWeight = FontWeight.Medium,
                                        shadow = luxuryTextShadow
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    when {
                        hasHardwareChip -> {
                            Icon(
                                imageVector = Icons.Default.Contactless,
                                contentDescription = "Contactless",
                                tint = primaryInk.copy(alpha = 0.85f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        isMfs -> {
                            // Clean mobile-wallet badge (NO chip, NO NFC)
                            Surface(
                                shape = CircleShape,
                                color = mfsPillBg,
                                border = BorderStroke(0.6.dp, mfsPillBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhoneAndroid,
                                        contentDescription = "Mobile Wallet",
                                        tint = primaryInk,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    if (model.tier.isNotBlank()) {
                                        val styledTier = remember(model.tier) {
                                            dualScriptAnnotatedString(model.tier)
                                        }
                                        Text(
                                            text = styledTier,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = OutfitFontFamily,
                                                color = primaryInk,
                                                fontSize = 10.sp,
                                                letterSpacing = 0.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        isCash -> {
                            // Translucent frosted banknote icon pill (NO chip, NO NFC)
                            Surface(
                                shape = CircleShape,
                                color = if (isLightSurface) primaryInk.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.20f),
                                border = BorderStroke(
                                    0.6.dp,
                                    if (isLightSurface) primaryInk.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Payments,
                                        contentDescription = "Cash",
                                        tint = primaryInk,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }

            // MIDDLE ROW: Micro-label + Enlarged Executive Tabular Balance (32.sp)
            Column(
                modifier = Modifier.padding(
                    top = 2.dp,
                    end = if (hasHardwareChip) 48.dp else 0.dp
                )
            ) {
                Text(
                    text = if (isCredit) {
                        AppStrings.t("outstanding_caps", language)
                    } else {
                        AppStrings.t("balance_caps", language)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = balanceLabelInk,
                        fontSize = 10.sp,
                        letterSpacing = 1.25.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = luxuryTextShadow
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                var cardBalanceFontSizeSp by remember(formattedBalance) {
                    mutableFloatStateOf(
                        when {
                            formattedBalance.length > 15 -> 22f
                            formattedBalance.length > 12 -> 26f
                            else -> 32f
                        }
                    )
                }
                Text(
                    text = formattedBalance,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = primaryInk,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = cardBalanceFontSizeSp.sp,
                        lineHeight = (cardBalanceFontSizeSp + 4f).sp,
                        letterSpacing = (-0.6).sp,
                        fontFeatureSettings = "tnum",
                        shadow = luxuryTextShadow
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    onTextLayout = { result ->
                        if (result.didOverflowWidth && cardBalanceFontSizeSp > 20f) {
                            cardBalanceFontSizeSp = (cardBalanceFontSizeSp - 2f).coerceAtLeast(20f)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // BOTTOM ROW: Category-tailored details (left) + Emblems / Foils / Watermark (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val bottomLeftText = when (model.type) {
                    AccountType.CREDIT_CARD -> {
                        val net = model.network.ifBlank { AppStrings.t("credit_card_label", language) }
                        if (formattedLast4.isNotBlank()) "$net •••• $formattedLast4"
                        else if (model.billingDate.isNotBlank()) "$net • Cycle ${model.billingDate}"
                        else net
                    }
                    AccountType.BANK -> {
                        val sub = model.subtype.ifBlank { AppStrings.t("account_label", language) }
                        if (formattedLast4.isNotBlank()) "$sub •••• $formattedLast4" else sub
                    }
                    AccountType.MFS -> {
                        val walletLabel = if (model.tier.equals("DPS", ignoreCase = true) || model.tier.equals("FDR", ignoreCase = true)) {
                            model.tier.uppercase()
                        } else {
                            AppStrings.t("mobile_wallet", language)
                        }
                        if (formattedLast4.isNotBlank()) "$walletLabel •••• $formattedLast4" else walletLabel
                    }
                    AccountType.CASH -> {
                        model.location.ifBlank { AppStrings.t("cash_in_hand", language) }
                    }
                    AccountType.OTHER -> {
                        if (formattedLast4.isNotBlank()) "•••• $formattedLast4" else model.type.displayName
                    }
                }

                Text(
                    text = bottomLeftText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = com.example.ui.theme.bilingualFontFamily(bottomLeftText, com.example.ui.theme.OutfitFontFamily),
                        color = bottomDetailInk,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                        shadow = luxuryTextShadow
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 10.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (model.type) {
                        AccountType.CREDIT_CARD -> {
                            IridescentSecurityFoil(useDarkInk = isLightSurface)
                            if (model.network.isNotBlank()) {
                                CardNetworkLogo(
                                    network = model.network,
                                    useDarkInk = isLightSurface,
                                    modifier = Modifier.height(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.CreditCard,
                                    contentDescription = "Credit Card",
                                    tint = primaryInk.copy(alpha = 0.86f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        AccountType.BANK -> {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = "Bank Crest",
                                tint = primaryInk.copy(alpha = 0.74f),
                                modifier = Modifier.size(15.dp)
                            )
                            if (model.network.isNotBlank()) {
                                CardNetworkLogo(
                                    network = model.network,
                                    useDarkInk = isLightSurface,
                                    modifier = Modifier.height(16.dp)
                                )
                            }
                        }
                        AccountType.MFS -> {
                            val providerName = model.institution.ifBlank { model.name }
                            MfsProviderLogo(
                                provider = providerName,
                                useDarkInk = isLightSurface
                            )
                        }
                        AccountType.CASH -> {
                            CashCurrencyWatermarkSeal(
                                symbol = currencySymbol,
                                useDarkInk = isLightSurface
                            )
                        }
                        AccountType.OTHER -> {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = null,
                                tint = primaryInk.copy(alpha = 0.78f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    }
                }
            }

            // Right-middle EMV chip on large Bank/Credit cards (NFC stays at top-right)
            if (hasHardwareChip) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp, top = 16.dp, bottom = 16.dp)
                ) {
                    EmvChip(
                        width = 34.dp,
                        height = 25.dp,
                        style = activeCardDesign.luxuryChipStyle()
                            ?: if (isCredit) EmvChipStyle.GOLD else EmvChipStyle.SILVER_GOLD,
                        cornerRadius = 5.dp
                    )
                }
            }
            }
        }

        // 4. Crisp 1.dp 3D top-left white specular perimeter rim on top of lighting layers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = 1.dp,
                    brush = specularRimBrush,
                    shape = cardShape
                )
        )
    }
}

/**
 * Convenience overload accepting [AccountEntity] directly.
 */
@Composable
fun HishabPatiAccountCard(
    account: AccountEntity,
    currencySymbol: String,
    modifier: Modifier = Modifier,
    isBalanceVisible: Boolean = true,
    language: AppLanguage = AppLanguage.ENGLISH,
    cornerRadius: Dp = 22.dp,
    shadowElevation: Dp = 8.dp,
    peekingHeaderOnly: Boolean = false,
    hideContent: Boolean = false,
    peekingAmount: Float = if (peekingHeaderOnly) 1f else 0f,
    contentVisibility: Float = if (hideContent) 0f else 1f,
    cardDesignOverride: WalletCardDesign? = null,
    onClick: (() -> Unit)? = null
) {
    val model = remember(account) { account.toCardVisualModel() }
    val resolvedDesign = cardDesignOverride ?: account.cardDesignOverride()
    HishabPatiAccountCard(
        model = model,
        currencySymbol = currencySymbol,
        modifier = modifier,
        isBalanceVisible = isBalanceVisible,
        language = language,
        cornerRadius = cornerRadius,
        shadowElevation = shadowElevation,
        peekingHeaderOnly = peekingHeaderOnly,
        hideContent = hideContent,
        peekingAmount = peekingAmount,
        contentVisibility = contentVisibility,
        cardDesignOverride = resolvedDesign,
        onClick = onClick
    )
}

/**
 * Compact mini bank/wallet thumbnail synced 1:1 with [HishabPatiAccountCard] active card design,
 * brand gradient, and subtle diagonal light/shadow sheen — showing only a clean left-aligned
 * category mark (`৳` for Cash, MFS mark for MFS, metallic EMV chip for Bank/Credit/Savings)
 * with zero extra provider/brand logos.
 */
@Composable
fun HishabPatiMiniAccountCard(
    account: AccountEntity,
    isArchived: Boolean = false,
    currencySymbol: String = "৳",
    cardDesignOverride: WalletCardDesign? = null,
    width: Dp = 54.dp,
    @Suppress("UNUSED_PARAMETER") height: Dp = 34.dp,
    @Suppress("UNUSED_PARAMETER") cornerRadius: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    val activeCardDesign = cardDesignOverride
        ?: account.cardDesignOverride()
        ?: LocalCategoryCardDesigns.current.forType(account.type)
    val baseColor = resolveAccountCardColor(account)
    val customColor = remember(account) { account.resolveCustomCardColor() }
    val effectiveAlpha = if (isArchived) 0.55f else 1f
    val id1Height = width / ID1_CARD_ASPECT_RATIO
    val id1Radius = id1CornerRadius(id1Height).coerceAtLeast(3.5.dp)
    val mfsProviderKey = account.institution.ifBlank { account.name }
    val isUpayBrand = isUpayBrandCard(account.type, mfsProviderKey, baseColor)
    val isGPayBrand = isGPayBrandCard(account.type, mfsProviderKey, baseColor)
    val isIPayBrand = isIPayBrandCard(account.type, mfsProviderKey, baseColor)
    val isDMoneyBrand = isDMoneyBrandCard(account.type, mfsProviderKey, baseColor)
    val isPathaoPayBrand = isPathaoPayBrandCard(account.type, mfsProviderKey, baseColor)
    val gradientColors = remember(
        baseColor,
        account.type,
        effectiveAlpha,
        isUpayBrand,
        isGPayBrand,
        isIPayBrand,
        isDMoneyBrand,
        isPathaoPayBrand
    ) {
        when {
            isUpayBrand -> buildUpayCardGradient(effectiveAlpha)
            isGPayBrand -> buildGPayCardGradient(effectiveAlpha)
            isIPayBrand -> buildIPayCardGradient(effectiveAlpha)
            isDMoneyBrand -> buildDMoneyCardGradient(effectiveAlpha)
            isPathaoPayBrand -> buildPathaoPayCardGradient(effectiveAlpha)
            else -> buildAccountCardGradient(baseColor, account.type, effectiveAlpha)
        }
    }

    val cardShape = RoundedCornerShape(id1Radius)
    val miniRimBrush = remember { build3DSpecularRimBrush() }
    val miniGradientBrush = remember(gradientColors) {
        Brush.linearGradient(
            colors = gradientColors,
            start = Offset.Zero,
            end = Offset.Infinite
        )
    }
    val isMiniLuxuryMetal = activeCardDesign.isLuxuryMetalDesign()
    val shadowTint = when {
        isMiniLuxuryMetal -> activeCardDesign.luxuryShadowTint(customColor) ?: Color(0xFF0B0D12)
        isUpayBrand -> Color(0xFFC29B00)
        isMetallicGoldCard(baseColor) -> ChampagneGoldBase
        isGPayBrand -> Color(0xFF2E3583)
        else -> baseColor
    }

    Box(
        modifier = modifier
            .size(width = width, height = id1Height)
            .shadow(
                elevation = 2.5.dp,
                shape = cardShape,
                ambientColor = shadowTint.copy(alpha = 0.24f),
                spotColor = shadowTint.copy(alpha = 0.28f)
            )
            .clip(cardShape)
            .background(miniGradientBrush)
    ) {
        // 0. Multi-tone brand accent glow for Upay, GPay, iPay, D Money & Pathao Pay
        if (!isMiniLuxuryMetal) {
            MfsBrandAccentOverlay(
                isUpayBrand = isUpayBrand,
                isGPayBrand = isGPayBrand,
                isIPayBrand = isIPayBrand,
                isDMoneyBrand = isDMoneyBrand,
                isPathaoPayBrand = isPathaoPayBrand,
                alpha = effectiveAlpha,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 1. Unified category-chosen miniature Canvas pattern synced 1:1 with large card
        val isMiniChampagneGold = !isMiniLuxuryMetal && !isUpayBrand && isMetallicGoldCard(baseColor)
        val isMiniLightMetallic = !isMiniLuxuryMetal && !isUpayBrand && !isMiniChampagneGold && baseColor.luminance() > 0.48f
        val isMiniLightSurface = !isMiniLuxuryMetal && (isUpayBrand || isMiniChampagneGold || isMiniLightMetallic)
        val miniDarkInk = when {
            isUpayBrand -> Color(0xFF104C8E)
            isMiniChampagneGold -> Color(0xFF5C3E0E)
            else -> Color(0xFF1E293B)
        }
        val miniDarkShadow = when {
            isUpayBrand -> Color(0xFF104C8E)
            isMiniChampagneGold -> Color(0xFF5C3E0E)
            else -> Color(0xFF334155)
        }

        AccountCardPatternCanvas(
            type = account.type,
            design = activeCardDesign,
            isMini = true,
            useDarkAccentInk = isMiniLightSurface,
            darkAccentInkColor = miniDarkInk,
            customColor = customColor,
            modifier = Modifier.fillMaxSize()
        )

        if (isMiniLuxuryMetal && isArchived) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f))
            )
        }

        // 2. Subtle diagonal soft light/shadow sheen & 3D catch-light
        Card3DLightingOverlay(
            isLightSurface = isMiniLightSurface,
            darkShadowTint = miniDarkShadow,
            modifier = Modifier.fillMaxSize()
        )

        // 3. Left-aligned category mark (plain bare ৳ / MFS mark without backdrop, or proportionate EMV chip)
        val markStartInset = (width * 0.11f).coerceIn(5.dp, 8.dp)
        val markInk = when {
            isMiniLuxuryMetal -> Color.White.copy(alpha = 0.94f * effectiveAlpha)
            isUpayBrand -> Color(0xFF1E293B).copy(alpha = 0.90f * effectiveAlpha)
            isMiniChampagneGold -> Color(0xFF1F1605).copy(alpha = 0.92f * effectiveAlpha)
            isMiniLightMetallic -> Color(0xFF0F172A).copy(alpha = 0.90f * effectiveAlpha)
            else -> Color.White.copy(alpha = 0.94f * effectiveAlpha)
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = markStartInset),
            contentAlignment = Alignment.CenterStart
        ) {
            when (account.type) {
                AccountType.CASH -> {
                    val symbol = currencySymbol.ifBlank { "৳" }
                    val symbolSp = (id1Height.value * 0.34f).coerceIn(11f, 15f)
                    Text(
                        text = symbol,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = com.example.ui.theme.bilingualFontFamily(symbol, OutfitFontFamily),
                            color = markInk,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = symbolSp.sp,
                            lineHeight = (symbolSp + 1f).sp
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                AccountType.MFS -> {
                    Icon(
                        imageVector = Icons.Default.PhoneAndroid,
                        contentDescription = "MFS Wallet",
                        tint = markInk,
                        modifier = Modifier.size((id1Height * 0.36f).coerceIn(11.dp, 15.dp))
                    )
                }
                AccountType.BANK,
                AccountType.CREDIT_CARD,
                AccountType.OTHER -> {
                    val chipW = (width * 0.18f).coerceIn(8.5.dp, 12.dp)
                    val chipH = (chipW * 0.72f).coerceIn(6.dp, 8.8.dp)
                    EmvChip(
                        width = chipW,
                        height = chipH,
                        style = activeCardDesign.luxuryChipStyle()
                            ?: if (account.type == AccountType.CREDIT_CARD) {
                                EmvChipStyle.GOLD
                            } else {
                                EmvChipStyle.SILVER_GOLD
                            },
                        cornerRadius = 1.6.dp
                    )
                }
            }
        }

        // 4. Crisp 3D top-left specular perimeter rim on top of lighting & pattern layers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = 0.85.dp,
                    brush = miniRimBrush,
                    shape = cardShape
                )
        )
    }
}

package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WalletCardDesign
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.pill3DActive
import com.example.ui.components.segmentedTrackBackground
import com.example.ui.components.segmentedTrackBorder
import com.example.ui.screens.accounts.AccountCardPatternCanvas
import com.example.ui.screens.accounts.AccountCardVisualModel
import com.example.ui.screens.accounts.Card3DLightingOverlay
import com.example.ui.screens.accounts.HishabPatiAccountCard
import com.example.ui.screens.accounts.ID1_CARD_ASPECT_RATIO
import com.example.ui.screens.accounts.build3DSpecularRimBrush
import com.example.ui.screens.accounts.buildAccountCardGradient
import com.example.ui.screens.accounts.id1CornerRadius
import com.example.ui.screens.accounts.isLuxuryMetalDesign
import com.example.ui.screens.accounts.isMetallicGoldCard
import com.example.ui.screens.accounts.resolveLargePaymentCardHeight
import com.example.ui.screens.accounts.toCardVisualModel
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppHaptics
import com.example.ui.util.CurrencyFormatter
import kotlinx.coroutines.launch

private data class CardCategoryMeta(
    val type: AccountType,
    val shortLabelEn: String,
    val shortLabelBn: String,
    val fullLabelEn: String,
    val fullLabelBn: String,
    val icon: ImageVector,
    val defaultPreviewColor: Color
)

private data class CardDesignTabSnapshot(
    val type: AccountType,
    val meta: CardCategoryMeta,
    val selectedDesign: WalletCardDesign,
    val previewModel: AccountCardVisualModel,
    val unifiedColor: Color
)

private val AllCardCategories = listOf(
    CardCategoryMeta(
        type = AccountType.BANK,
        shortLabelEn = "Bank",
        shortLabelBn = "ব্যাংক",
        fullLabelEn = "Bank Account",
        fullLabelBn = "ব্যাংক অ্যাকাউন্ট",
        icon = Icons.Default.AccountBalance,
        defaultPreviewColor = Color(0xFF2E3FA8)
    ),
    CardCategoryMeta(
        type = AccountType.CREDIT_CARD,
        shortLabelEn = "Credit",
        shortLabelBn = "ক্রেডিট",
        fullLabelEn = "Credit Card",
        fullLabelBn = "ক্রেডিট কার্ড",
        icon = Icons.Default.CreditCard,
        defaultPreviewColor = Color(0xFF475569)
    ),
    CardCategoryMeta(
        type = AccountType.CASH,
        shortLabelEn = "Cash",
        shortLabelBn = "ক্যাশ",
        fullLabelEn = "Cash",
        fullLabelBn = "নগদ টাকা",
        icon = Icons.Default.Payments,
        defaultPreviewColor = Color(0xFF10B981)
    ),
    CardCategoryMeta(
        type = AccountType.MFS,
        shortLabelEn = "MFS",
        shortLabelBn = "MFS",
        fullLabelEn = "MFS Wallet",
        fullLabelBn = "MFS ওয়ালেট",
        icon = Icons.Default.PhoneAndroid,
        defaultPreviewColor = Color(0xFFDB2777)
    )
)

private fun WalletCardDesign.subtitleLabel(isBangla: Boolean): String = when (this) {
    WalletCardDesign.FACETED_GOLD -> if (isBangla) "জ্যামিতিক ফ্যাসেট ও গোল্ড লাইন" else "Geometric facets & gold lines"
    WalletCardDesign.SILK_RIBBON -> if (isBangla) "মসৃণ সিল্ক কার্ভ ওয়েভ" else "Smooth layered silk waves"
    WalletCardDesign.ORIGAMI_PRISM -> if (isBangla) "অরিগামি প্রিজম ভাঁজ" else "Crisp origami light planes"
    WalletCardDesign.MINIMAL_MATTE -> if (isBangla) "মিনিমাল ম্যাট ও ডট গ্রিড" else "Clean matte & micro-dots"
    WalletCardDesign.DIAGONAL_CUT -> if (isBangla) "কোণাকুণি প্যানেল ও গোল্ড লাইন" else "Angled panel & warm gold line"
    WalletCardDesign.CONTOUR_DASH -> if (isBangla) "ডানপাশে ড্যাশ কনট্যুর রেখা" else "Dashed concentric right contours"
    WalletCardDesign.ROSETTE_LINES -> if (isBangla) "সূক্ষ্ম জ্যামিতিক ফ্লোরাল লাইন" else "Delicate geometric floral line art"
    WalletCardDesign.JAMDANI_HERITAGE -> if (isBangla) "ঐতিহ্যবাহী সোনালী ও রুপালী বুনন" else "Traditional gold & silver weave"
    WalletCardDesign.TITANIUM_CARBON -> if (isBangla) "ব্রাশড মেটাল ও কার্বন বুনন" else "Brushed metal & woven carbon"
    WalletCardDesign.AURORA_PRISM -> if (isBangla) "হলোগ্রাফিক ফয়েল ও প্রিজম গ্লাস" else "Holographic foil & prism glass"
    WalletCardDesign.NEON_PRISM -> if (isBangla) "ডানপাশে সায়ান ও ভায়োলেট আলোকরশ্মি" else "Crossing cyan & violet light beams"
    WalletCardDesign.TERRACOTTA_WAVE -> if (isBangla) "কোরাল-টেরাকোটা স্তরযুক্ত ঢেউ" else "Warm layered terracotta wave bands"
    WalletCardDesign.CARBON_WEAVE -> if (isBangla) "কার্বন-ফাইবার বুনন ও সিলভার রিম" else "Carbon-fiber weave & silver rim"
    WalletCardDesign.AURORA_MIST -> if (isBangla) "নরম ল্যাভেন্ডার ও মিন্ট গ্রেডিয়েন্ট ঢেউ" else "Pastel lavender & mint mist waves"
    WalletCardDesign.BRONZE_DUNES -> if (isBangla) "সোনালী ও ব্রোঞ্জ বালিয়াড়ির স্তর" else "Warm bronze & gold dune contours"
    WalletCardDesign.INDIGO_GRID -> if (isBangla) "রয়্যাল ইন্ডিগোতে সূক্ষ্ম গ্রিড ও ক্রসহেয়ার" else "Fine coordinate grid & crosshairs"
    WalletCardDesign.MIDNIGHT_OBSIDIAN -> if (isBangla) "অবসিডিয়ান ম্যাট ও টপোগ্রাফিক রেখা" else "Matte obsidian topographic relief"
    WalletCardDesign.LIQUID_MERCURY -> if (isBangla) "তরল ক্রোম ও মিরর ফ্লুইড ঢেউ" else "Organic liquid chrome mirror wave"
    WalletCardDesign.EMERALD_FLUTED -> if (isBangla) "এমেরাল্ড মেটাল ও ফ্লুটেড রিবস" else "Satin emerald & fluted metal ribs"
    WalletCardDesign.BURGUNDY_KINTSUGI -> if (isBangla) "বার্গান্ডি সাফিয়ানো ও সোনালী রেখা" else "Saffiano oxblood & gold seam"
    WalletCardDesign.NAVY_CHEVRON -> if (isBangla) "মিডনাইট নেভি ও নীল শেভরন" else "Midnight navy concentric chevrons"
    WalletCardDesign.BI_TONAL_ANGLE -> if (isBangla) "চারকোল ও কোরাল ডাবল অ্যাঙ্গেল" else "Charcoal & coral double split"
    WalletCardDesign.CROSSED_SPLIT -> if (isBangla) "কোণাকুণি ডুয়াল-প্যানেল কাট" else "Diagonal dual-panel cut"
}

@Composable
fun CardDesignSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()

    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBangla = language == AppLanguage.BANGLA
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val hapticsEnabled = extendedSettings.hapticFeedbackEnabled
    val currentMode = settings?.themeMode ?: ThemeMode.AUTO
    val isSystemDark = isSystemInDarkTheme()
    val isDarkAppearance = when (currentMode) {
        ThemeMode.AUTO -> isSystemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val categoryCardDesigns = remember(
        extendedSettings.bankCardDesign,
        extendedSettings.creditCardDesign,
        extendedSettings.cashCardDesign,
        extendedSettings.mfsCardDesign
    ) {
        extendedSettings.categoryCardDesigns()
    }

    var selectedCategory by remember { mutableStateOf(AccountType.BANK) }
    val designPages = remember { WalletCardDesign.entries.chunked(4) }

    // Dedicated pager state per category so switching tabs lands immediately on that
    // category's saved design page without a 1-frame jump or cross-category scroll flash.
    val bankPagerState = rememberPagerState(
        initialPage = designPages.indexOfFirst { categoryCardDesigns.forType(AccountType.BANK) in it }.coerceAtLeast(0),
        pageCount = { designPages.size }
    )
    val creditPagerState = rememberPagerState(
        initialPage = designPages.indexOfFirst { categoryCardDesigns.forType(AccountType.CREDIT_CARD) in it }.coerceAtLeast(0),
        pageCount = { designPages.size }
    )
    val cashPagerState = rememberPagerState(
        initialPage = designPages.indexOfFirst { categoryCardDesigns.forType(AccountType.CASH) in it }.coerceAtLeast(0),
        pageCount = { designPages.size }
    )
    val mfsPagerState = rememberPagerState(
        initialPage = designPages.indexOfFirst { categoryCardDesigns.forType(AccountType.MFS) in it }.coerceAtLeast(0),
        pageCount = { designPages.size }
    )

    fun pagerForCategory(type: AccountType): PagerState = when (type) {
        AccountType.BANK -> bankPagerState
        AccountType.CREDIT_CARD -> creditPagerState
        AccountType.CASH -> cashPagerState
        AccountType.MFS -> mfsPagerState
        AccountType.OTHER -> bankPagerState
    }

    val activePagerState = pagerForCategory(selectedCategory)

    BackHandler {
        onBack()
    }

    // Build preview, meta, design, and tint as a single atomic snapshot so no stale frame
    // from the previous category can ever briefly appear during a tab switch.
    val activeSnapshot = remember(selectedCategory, categoryCardDesigns, accounts, language) {
        val meta = AllCardCategories.firstOrNull { it.type == selectedCategory } ?: AllCardCategories.first()
        val design = categoryCardDesigns.forType(selectedCategory)
        val unifiedColor = meta.defaultPreviewColor
        val existingAccount = accounts.firstOrNull { !it.isHidden && it.type == selectedCategory }
            ?: accounts.firstOrNull { it.type == selectedCategory }
        val baseModel = if (existingAccount != null) {
            existingAccount.toCardVisualModel()
        } else {
            when (selectedCategory) {
                AccountType.BANK -> AccountCardVisualModel(
                    name = if (isBangla) "সিটি ব্যাংক অ্যাকাউন্ট" else "City Bank Savings",
                    institution = "CITY BANK PLC",
                    type = AccountType.BANK,
                    balance = 142500.0,
                    baseColor = Color(0xFF2E3FA8),
                    last4 = "4821",
                    subtype = if (isBangla) "সেভিংস" else "Savings"
                )
                AccountType.CREDIT_CARD -> AccountCardVisualModel(
                    name = if (isBangla) "ইবিএল ভিসা প্ল্যাটিনাম" else "EBL Visa Platinum",
                    institution = "EASTERN BANK PLC",
                    type = AccountType.CREDIT_CARD,
                    balance = 38400.0,
                    baseColor = Color(0xFF475569),
                    last4 = "9042",
                    network = "VISA"
                )
                AccountType.CASH -> AccountCardVisualModel(
                    name = if (isBangla) "হাতের নগদ টাকা" else "Wallet Cash",
                    institution = "",
                    type = AccountType.CASH,
                    balance = 14850.0,
                    baseColor = Color(0xFF10B981),
                    location = if (isBangla) "দৈনন্দিন ওয়ালেট" else "Everyday Wallet"
                )
                AccountType.MFS -> AccountCardVisualModel(
                    name = if (isBangla) "বিকাশ ওয়ালেট" else "bKash Wallet",
                    institution = "bKash",
                    type = AccountType.MFS,
                    balance = 26700.0,
                    baseColor = Color(0xFFDB2777),
                    last4 = "7319",
                    tier = "Personal"
                )
                AccountType.OTHER -> AccountCardVisualModel(
                    name = "Wallet",
                    institution = "",
                    type = AccountType.BANK,
                    balance = 25000.0,
                    baseColor = Color(0xFF2E3FA8)
                )
            }
        }
        CardDesignTabSnapshot(
            type = selectedCategory,
            meta = meta,
            selectedDesign = design,
            previewModel = baseModel.copy(
                baseColor = unifiedColor,
                customColor = unifiedColor
            ),
            unifiedColor = unifiedColor
        )
    }

    // Keep the top-level category color synchronized for the sliding 3D tab pill
    val targetPillColor = remember(activeSnapshot.type, isDarkAppearance) {
        when (activeSnapshot.type) {
            AccountType.BANK -> Color(0xFF2E3FA8)
            AccountType.CREDIT_CARD -> Color(0xFF475569)
            AccountType.CASH -> if (isDarkAppearance) Color(0xFF10B981) else Color(0xFF059669)
            AccountType.MFS -> Color(0xFFDB2777)
            AccountType.OTHER -> Color(0xFF2E3FA8)
        }
    }
    val density = LocalDensity.current
    val tabOffsetsPx = remember { mutableStateMapOf<Int, Float>() }
    val tabWidthsPx = remember { mutableStateMapOf<Int, Float>() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("card_design_settings_screen")
    ) {
        val safeHeight = maxHeight
        val isCompactHeight = safeHeight < 650.dp
        val needsTinySplitScroll = safeHeight < 540.dp

        val sectionSpacing = ((safeHeight - 560.dp) * 0.032f + 8.dp).coerceIn(8.dp, 14.dp)
        val previewCardWidth = (maxWidth.coerceAtMost(600.dp) - 40.dp).coerceAtLeast(240.dp)
        val previewHeight = resolveLargePaymentCardHeight(previewCardWidth)
        val swatchHeight = (safeHeight * 0.100f).coerceIn(56.dp, 78.dp)
        val tabHeight = if (isCompactHeight) 38.dp else 42.dp
        val gridRowGap = if (isCompactHeight) 8.dp else 10.dp

        val rootContainerModifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .align(Alignment.TopCenter)
            .let { base ->
                if (needsTinySplitScroll) {
                    base.verticalScroll(rememberScrollState())
                } else {
                    base
                }
            }
            .padding(bottom = if (isCompactHeight) 8.dp else 12.dp)

        Column(
            modifier = rootContainerModifier,
            verticalArrangement = Arrangement.spacedBy(sectionSpacing)
        ) {
            // 1. Top Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = if (isCompactHeight) 6.dp else 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BentoCardDefaults.containerColor(isDarkAppearance),
                        border = BentoCardDefaults.borderStroke(isDarkAppearance),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("card_design_back_button"),
                        onClick = onBack
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    val screenTitle = if (isBangla) "কার্ড ডিজাইন" else "Card design"
                    Text(
                        text = screenTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = bilingualFontFamily(screenTitle, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = if (isCompactHeight) 19.sp else 21.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val currentPageNum = CurrencyFormatter.formatNumber(activePagerState.currentPage + 1, language)
                val totalPagesNum = CurrencyFormatter.formatNumber(designPages.size, language)
                val pageBadgeText = "$currentPageNum/$totalPagesNum"
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkAppearance) 0.22f else 0.10f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = pageBadgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(pageBadgeText, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = if (isDarkAppearance) {
                                androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primary, Color.White, 0.35f)
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // 2. Smooth Sliding Category Switcher Pill (Bank | Credit | Cash | MFS)
            val switcherShape = RoundedCornerShape(16.dp)
            val tabShape = RoundedCornerShape(12.dp)
            val selectedTabIndex = AllCardCategories.indexOfFirst { it.type == activeSnapshot.type }.coerceAtLeast(0)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .background(segmentedTrackBackground(isDarkAppearance), switcherShape)
                    .border(1.dp, segmentedTrackBorder(isDarkAppearance), switcherShape)
                    .padding(4.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val tabGap = 4.dp
                    val tabCount = AllCardCategories.size
                    val fallbackTabWidth = (maxWidth - tabGap * (tabCount - 1)) / tabCount
                    val targetOffsetDp = with(density) {
                        (tabOffsetsPx[selectedTabIndex] ?: ((fallbackTabWidth + tabGap).toPx() * selectedTabIndex)).toDp()
                    }
                    val targetWidthDp = with(density) {
                        (tabWidthsPx[selectedTabIndex] ?: fallbackTabWidth.toPx()).toDp()
                    }
                    val indicatorOffset by animateDpAsState(
                        targetValue = targetOffsetDp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "card_tab_3d_offset"
                    )
                    val indicatorWidth by animateDpAsState(
                        targetValue = targetWidthDp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "card_tab_3d_width"
                    )
                    val animatedPillColor by animateColorAsState(
                        targetValue = targetPillColor,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "card_tab_3d_color"
                    )

                    // Continuous sliding 3D pill with diffused color-matched bottom glow
                    Box(
                        modifier = Modifier
                            .offset(x = indicatorOffset)
                            .width(indicatorWidth)
                            .height(tabHeight)
                            .pill3DActive(
                                baseColor = animatedPillColor,
                                cornerRadius = 12.dp,
                                isDark = isDarkAppearance
                            )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(tabGap)
                    ) {
                        AllCardCategories.forEachIndexed { index, category ->
                            val isSelected = activeSnapshot.type == category.type
                            val tabLabel = if (isBangla) category.shortLabelBn else category.shortLabelEn
                            val tabContentTint by animateColorAsState(
                                targetValue = if (isSelected) {
                                    Color.White
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                                },
                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                label = "card_tab_content_tint_$index"
                            )
                            val tabInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(tabHeight)
                                    .onGloballyPositioned { coordinates ->
                                        val parentX = coordinates.positionInParent().x
                                        val w = coordinates.size.width.toFloat()
                                        if (tabOffsetsPx[index] != parentX) tabOffsetsPx[index] = parentX
                                        if (tabWidthsPx[index] != w) tabWidthsPx[index] = w
                                    }
                                    .clip(tabShape)
                                    .clickable(
                                        interactionSource = tabInteraction,
                                        indication = null,
                                        onClick = {
                                            if (selectedCategory != category.type) {
                                                AppHaptics.performTap(view, hapticsEnabled)
                                                selectedCategory = category.type
                                            }
                                        }
                                    )
                                    .testTag("card_design_tab_${category.type.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = category.icon,
                                        contentDescription = tabLabel,
                                        tint = tabContentTint,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = tabLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(tabLabel, OutfitFontFamily),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = tabContentTint,
                                            fontSize = 12.sp
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Full-width spacious Live Card Preview with smooth atomic Crossfade
            //    Keep the elevation outside Crossfade so shadows never flicker during fades.
            val livePreviewShadowColor by animateColorAsState(
                targetValue = activeSnapshot.unifiedColor,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                label = "card_preview_shadow_color"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(previewHeight)
                    .background(Color.Transparent, RoundedCornerShape(22.dp))
                    .let { base ->
                        base.pill3DActive(
                            baseColor = livePreviewShadowColor.copy(alpha = if (isDarkAppearance) 0.30f else 0.20f),
                            cornerRadius = 22.dp,
                            isDark = isDarkAppearance,
                            shadowScale = 0.8f
                        )
                    }
            ) {
                Crossfade(
                    targetState = activeSnapshot,
                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                    label = "card_design_live_preview_crossfade",
                    modifier = Modifier.fillMaxSize()
                ) { snapshot ->
                    HishabPatiAccountCard(
                        model = snapshot.previewModel,
                        currencySymbol = currencySymbol,
                        language = language,
                        cornerRadius = 22.dp,
                        shadowElevation = 0.dp,
                        cardDesignOverride = snapshot.selectedDesign,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("card_design_live_preview")
                    )
                }
            }

            // 4. Design Section Title + Selected Badge (synchronized Crossfade)
            Crossfade(
                targetState = activeSnapshot,
                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                label = "card_design_header_crossfade",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) { snapshot ->
                val sectionTitle = if (isBangla) {
                    "${snapshot.meta.fullLabelBn} ডিজাইন"
                } else {
                    "${snapshot.meta.fullLabelEn.uppercase()} DESIGN"
                }
                val activeName = snapshot.selectedDesign.displayLabel(isBangla)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(sectionTitle, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.56f),
                            letterSpacing = 0.9.sp,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkAppearance) 0.20f else 0.09f)
                    ) {
                        Text(
                            text = activeName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(activeName, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkAppearance) {
                                    androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primary, Color.White, 0.36f)
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                fontSize = 11.5.sp
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // 5. Horizontally Scrollable 2x2 Design Selector with fast category Crossfade
            //    Keyed strictly by category so tapping a swatch updates immediately with zero fade.
            Crossfade(
                targetState = activeSnapshot.type,
                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                label = "card_design_grid_crossfade",
                modifier = Modifier
                    .fillMaxWidth()
                    .let { base ->
                        if (!needsTinySplitScroll) base.weight(1f, fill = false) else base
                    }
            ) { tabCategory ->
                val tabMeta = AllCardCategories.firstOrNull { it.type == tabCategory } ?: AllCardCategories.first()
                val tabColor = tabMeta.defaultPreviewColor
                val tabSelectedDesign = categoryCardDesigns.forType(tabCategory)
                val tabPagerState = pagerForCategory(tabCategory)
                HorizontalPager(
                    state = tabPagerState,
                    beyondViewportPageCount = 1,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    pageSpacing = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_design_pager")
                ) { pageIndex ->
                    val pageDesigns = designPages[pageIndex]
                    val rows = pageDesigns.chunked(2)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(gridRowGap)
                    ) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { design ->
                                    val isDesignSelected = tabSelectedDesign == design
                                    CardDesignGridOptionCard(
                                        design = design,
                                        categoryType = tabCategory,
                                        previewColor = tabColor,
                                        customColor = tabColor,
                                        swatchHeight = swatchHeight,
                                        isSelected = isDesignSelected,
                                        isDark = isDarkAppearance,
                                        isBangla = isBangla,
                                        onClick = {
                                            AppHaptics.performTap(view, hapticsEnabled)
                                            viewModel.setCategoryCardDesign(tabCategory, design)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("card_design_option_${design.storageKey}")
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 6. Interactive Page Indicator Dots (swipe or tap)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                designPages.indices.forEach { index ->
                    val isPageSelected = activePagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (isPageSelected) 22.dp else 7.dp,
                        animationSpec = tween(220),
                        label = "card_design_dot_w"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isPageSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDarkAppearance) 0.24f else 0.18f)
                        },
                        animationSpec = tween(220),
                        label = "card_design_dot_c"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(7.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor)
                            .clickable {
                                AppHaptics.performTap(view, hapticsEnabled)
                                coroutineScope.launch {
                                    activePagerState.animateScrollToPage(index)
                                }
                            }
                            .testTag("card_design_page_dot_$index")
                    )
                }
            }

            // 7. Compact Per-Wallet Color Helper Pill
            val helperText = if (isBangla) {
                "একই ক্যাটাগরির সব কার্ডে এই ডিজাইন থাকবে; প্রতিটি ওয়ালেটে আলাদা রঙ রাখা যাবে।"
            } else {
                "Shared across this category; each wallet keeps its own custom color."
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkAppearance) 0.12f else 0.065f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 8.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Info",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = helperText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = bilingualFontFamily(helperText, OutfitFontFamily),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CardDesignGridOptionCard(
    design: WalletCardDesign,
    categoryType: AccountType,
    previewColor: Color,
    customColor: Color?,
    swatchHeight: Dp,
    isSelected: Boolean,
    isDark: Boolean,
    isBangla: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swatchGradient = remember(previewColor, categoryType) {
        Brush.linearGradient(
            colors = buildAccountCardGradient(previewColor, categoryType),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }
    val label = design.displayLabel(isBangla)
    val subtitle = design.subtitleLabel(isBangla)
    val containerBg = if (isSelected) {
        androidx.compose.ui.graphics.lerp(
            BentoCardDefaults.containerColor(isDark),
            MaterialTheme.colorScheme.primary,
            if (isDark) 0.10f else 0.04f
        )
    } else {
        BentoCardDefaults.containerColor(isDark)
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = containerBg,
        shadowElevation = 0.dp,
        border = if (isSelected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            BentoCardDefaults.borderStroke(isDark)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val isLuxurySwatch = design.isLuxuryMetalDesign()
            val swatchShape = RoundedCornerShape(13.dp)
            val swatchRimBrush = remember { build3DSpecularRimBrush() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(swatchHeight)
                    .clip(swatchShape)
                    .background(swatchGradient)
                    .border(
                        width = if (isLuxurySwatch) 0.85.dp else 0.6.dp,
                        brush = swatchRimBrush,
                        shape = swatchShape
                    )
            ) {
                val isGoldSwatch = !isLuxurySwatch && isMetallicGoldCard(previewColor)
                val isLightSwatchSurface = !isLuxurySwatch && (isGoldSwatch || previewColor.luminance() > 0.48f)
                val swatchDarkInk = if (isGoldSwatch) Color(0xFF5C3E0E) else Color(0xFF1E293B)
                val swatchDarkShadow = if (isGoldSwatch) Color(0xFF5C3E0E) else Color(0xFF334155)
                AccountCardPatternCanvas(
                    type = categoryType,
                    design = design,
                    isMini = false,
                    useDarkAccentInk = isLightSwatchSurface,
                    darkAccentInkColor = swatchDarkInk,
                    customColor = customColor,
                    modifier = Modifier.fillMaxSize()
                )
                Card3DLightingOverlay(
                    isLightSurface = isLightSwatchSurface,
                    darkShadowTint = swatchDarkShadow,
                    modifier = Modifier.fillMaxSize()
                )

                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(19.dp),
                        shadowElevation = 2.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        lineHeight = 15.sp,
                        color = if (isSelected) {
                            if (isDark) {
                                androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primary, Color.White, 0.35f)
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        }
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bilingualFontFamily(subtitle, OutfitFontFamily),
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

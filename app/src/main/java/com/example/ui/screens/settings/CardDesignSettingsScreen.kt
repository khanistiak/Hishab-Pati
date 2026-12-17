package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.ui.screens.accounts.AccountCardPatternCanvas
import com.example.ui.screens.accounts.AccountCardVisualModel
import com.example.ui.screens.accounts.Card3DLightingOverlay
import com.example.ui.screens.accounts.HishabPatiAccountCard
import com.example.ui.screens.accounts.buildAccountCardGradient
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

private val AllCardCategories = listOf(
    CardCategoryMeta(
        type = AccountType.BANK,
        shortLabelEn = "Bank",
        shortLabelBn = "ব্যাংক",
        fullLabelEn = "Bank Account",
        fullLabelBn = "ব্যাংক অ্যাকাউন্ট",
        icon = Icons.Default.AccountBalance,
        defaultPreviewColor = Color(0xFF2563EB)
    ),
    CardCategoryMeta(
        type = AccountType.CREDIT_CARD,
        shortLabelEn = "Credit",
        shortLabelBn = "ক্রেডিট",
        fullLabelEn = "Credit Card",
        fullLabelBn = "ক্রেডিট কার্ড",
        icon = Icons.Default.CreditCard,
        defaultPreviewColor = Color(0xFF1E293B)
    ),
    CardCategoryMeta(
        type = AccountType.CASH,
        shortLabelEn = "Cash",
        shortLabelBn = "ক্যাশ",
        fullLabelEn = "Cash",
        fullLabelBn = "নগদ টাকা",
        icon = Icons.Default.Payments,
        defaultPreviewColor = Color(0xFF059669)
    ),
    CardCategoryMeta(
        type = AccountType.MFS,
        shortLabelEn = "MFS",
        shortLabelBn = "MFS",
        fullLabelEn = "MFS Wallet",
        fullLabelBn = "MFS ওয়ালেট",
        icon = Icons.Default.PhoneAndroid,
        defaultPreviewColor = Color(0xFFE2136E)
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
    val selectedCategoryMeta = remember(selectedCategory) {
        AllCardCategories.firstOrNull { it.type == selectedCategory } ?: AllCardCategories.first()
    }
    val selectedDesign = categoryCardDesigns.forType(selectedCategory)

    val designPages = remember { WalletCardDesign.entries.chunked(4) }
    val initialPageForCategory = remember(selectedCategory) {
        designPages.indexOfFirst { page -> selectedDesign in page }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = initialPageForCategory,
        pageCount = { designPages.size }
    )

    // Scroll horizontally to show the active category's selected design when switching tabs
    LaunchedEffect(selectedCategory) {
        val targetPage = designPages.indexOfFirst { page -> selectedDesign in page }.coerceAtLeast(0)
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    BackHandler {
        onBack()
    }

    val previewAccountModel = remember(selectedCategory, accounts, language) {
        val existingAccount = accounts.firstOrNull { !it.isHidden && it.type == selectedCategory }
            ?: accounts.firstOrNull { it.type == selectedCategory }
        if (existingAccount != null) {
            existingAccount.toCardVisualModel()
        } else {
            when (selectedCategory) {
                AccountType.BANK -> AccountCardVisualModel(
                    name = if (isBangla) "সিটি ব্যাংক অ্যাকাউন্ট" else "City Bank Savings",
                    institution = "CITY BANK PLC",
                    type = AccountType.BANK,
                    balance = 142500.0,
                    baseColor = Color(0xFF2563EB),
                    last4 = "4821",
                    subtype = if (isBangla) "সেভিংস" else "Savings"
                )
                AccountType.CREDIT_CARD -> AccountCardVisualModel(
                    name = if (isBangla) "ইবিএল ভিসা প্ল্যাটিনাম" else "EBL Visa Platinum",
                    institution = "EASTERN BANK PLC",
                    type = AccountType.CREDIT_CARD,
                    balance = 38400.0,
                    baseColor = Color(0xFF1E293B),
                    last4 = "9042",
                    network = "VISA"
                )
                AccountType.CASH -> AccountCardVisualModel(
                    name = if (isBangla) "হাতের নগদ টাকা" else "Wallet Cash",
                    institution = "",
                    type = AccountType.CASH,
                    balance = 14850.0,
                    baseColor = Color(0xFF059669),
                    location = if (isBangla) "দৈনন্দিন ওয়ালেট" else "Everyday Wallet"
                )
                AccountType.MFS -> AccountCardVisualModel(
                    name = if (isBangla) "বিকাশ ওয়ালেট" else "bKash Wallet",
                    institution = "bKash",
                    type = AccountType.MFS,
                    balance = 26700.0,
                    baseColor = Color(0xFFE2136E),
                    last4 = "7319",
                    tier = "Personal"
                )
                AccountType.OTHER -> AccountCardVisualModel(
                    name = "Wallet",
                    institution = "",
                    type = AccountType.BANK,
                    balance = 25000.0,
                    baseColor = Color(0xFF4F46E5)
                )
            }
        }
    }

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
        val previewHeight = (safeHeight * 0.245f).coerceIn(150.dp, 190.dp)
        val swatchHeight = (safeHeight * 0.102f).coerceIn(56.dp, 80.dp)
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

                val currentPageNum = CurrencyFormatter.formatNumber(pagerState.currentPage + 1, language)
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

            // 2. Category Switcher Pill (Bank | Credit | Cash | MFS)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(16.dp),
                color = BentoCardDefaults.containerColor(isDarkAppearance),
                border = BentoCardDefaults.borderStroke(isDarkAppearance),
                shadowElevation = BentoCardDefaults.DefaultElevation
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AllCardCategories.forEach { category ->
                        val isSelected = selectedCategory == category.type
                        val tabLabel = if (isBangla) category.shortLabelBn else category.shortLabelEn
                        val tabBg by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            animationSpec = tween(180),
                            label = "card_tab_bg"
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(tabHeight)
                                .testTag("card_design_tab_${category.type.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = tabBg,
                            shadowElevation = if (isSelected) 2.dp else 0.dp,
                            onClick = {
                                AppHaptics.performTap(view, hapticsEnabled)
                                selectedCategory = category.type
                            }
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
                                    tint = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                    },
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = bilingualFontFamily(tabLabel, OutfitFontFamily),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                                        },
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

            // 3. Full Live Card Preview for Selected Category
            HishabPatiAccountCard(
                model = previewAccountModel,
                currencySymbol = currencySymbol,
                language = language,
                cornerRadius = 22.dp,
                shadowElevation = 8.dp,
                cardDesignOverride = selectedDesign,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(previewHeight)
                    .testTag("card_design_live_preview")
            )

            // 4. Design Section Title + Selected Badge
            val sectionTitle = if (isBangla) {
                "${selectedCategoryMeta.fullLabelBn} ডিজাইন"
            } else {
                "${selectedCategoryMeta.fullLabelEn.uppercase()} DESIGN"
            }
            val activeName = selectedDesign.displayLabel(isBangla)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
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

            // 5. Horizontally Scrollable 2x2 Design Selector (4 designs visible per page)
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                contentPadding = PaddingValues(horizontal = 20.dp),
                pageSpacing = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .let { base ->
                        if (!needsTinySplitScroll) base.weight(1f, fill = false) else base
                    }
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
                                val isDesignSelected = selectedDesign == design
                                CardDesignGridOptionCard(
                                    design = design,
                                    categoryType = selectedCategory,
                                    previewColor = previewAccountModel.baseColor,
                                    swatchHeight = swatchHeight,
                                    isSelected = isDesignSelected,
                                    isDark = isDarkAppearance,
                                    isBangla = isBangla,
                                    onClick = {
                                        AppHaptics.performTap(view, hapticsEnabled)
                                        viewModel.setCategoryCardDesign(selectedCategory, design)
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

            // 6. Interactive Page Indicator Dots (swipe or tap)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                designPages.indices.forEach { index ->
                    val isPageSelected = pagerState.currentPage == index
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
                                    pagerState.animateScrollToPage(index)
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
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = containerBg,
        shadowElevation = if (isSelected) 4.dp else 1.5.dp,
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(swatchHeight)
                    .clip(RoundedCornerShape(13.dp))
                    .background(swatchGradient)
            ) {
                val isLightSwatchSurface = previewColor.luminance() > 0.48f
                AccountCardPatternCanvas(
                    type = categoryType,
                    design = design,
                    isMini = false,
                    useDarkAccentInk = isLightSwatchSurface,
                    darkAccentInkColor = Color(0xFF1E293B),
                    modifier = Modifier.fillMaxSize()
                )
                Card3DLightingOverlay(
                    isLightSurface = isLightSwatchSurface,
                    darkShadowTint = Color(0xFF334155),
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

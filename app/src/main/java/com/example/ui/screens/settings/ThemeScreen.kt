package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WalletCardDesign
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeColorOption
import com.example.data.model.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.pill3DActive
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.components.segmentedTrackBackground
import com.example.ui.components.segmentedTrackBorder
import com.example.ui.screens.accounts.AccountCardPatternCanvas
import com.example.ui.screens.accounts.Card3DLightingOverlay
import com.example.ui.screens.accounts.EmvChip
import com.example.ui.screens.accounts.EmvChipStyle
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppHaptics
import com.example.ui.util.CurrencyFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

data class AppColourTheme(
    val option: ThemeColorOption,
    val name: String,
    val subtitle: String,
    val gradient: List<Color>,
    val primaryColor: Color
)

/**
 * Curated 16 distinct colour themes organized for a 2-row x 3-visible horizontal grid.
 * First 2x3 viewport shows:
 *   Row 1: Royal Indigo (untouched brand default), Navy, Bangla green
 *   Row 2: Ocean, Sunset, Rose
 * Horizontal scroll reveals 10 more distinct premium themes:
 *   Row 1: Graphite, Amethyst, Nordic Slate, Royal Plum, Cobalt Blue
 *   Row 2: Solar Amber, Teal Aurora, Botanical, Copper Bronze, Emerald Mint
 */
val ColourThemesList = listOf(
    // Column 0 (Top: Royal Indigo, Bottom: Ocean)
    AppColourTheme(
        option = ThemeColorOption.ROYAL_INDIGO,
        name = "Royal Indigo",
        subtitle = "Hishab Pati brand",
        gradient = listOf(Color(0xFF4338CA), Color(0xFF4F46E5), Color(0xFF7C3AED)),
        primaryColor = Color(0xFF4F46E5)
    ),
    AppColourTheme(
        option = ThemeColorOption.SKY_CYAN,
        name = "Ocean",
        subtitle = "Calm blues & teal",
        gradient = listOf(Color(0xFF0369A1), Color(0xFF0284C7), Color(0xFF0D9488)),
        primaryColor = Color(0xFF0284C7)
    ),
    // Column 1 (Top: Navy, Bottom: Sunset)
    AppColourTheme(
        option = ThemeColorOption.OCEAN_BLUE,
        name = "Navy",
        subtitle = "Classic deep navy",
        gradient = listOf(Color(0xFF0F2557), Color(0xFF1E3A8A), Color(0xFF2563EB)),
        primaryColor = Color(0xFF1E3A8A)
    ),
    AppColourTheme(
        option = ThemeColorOption.SUNSET_ORANGE,
        name = "Sunset",
        subtitle = "Warm orange glow",
        gradient = listOf(Color(0xFFC2410C), Color(0xFFEA580C), Color(0xFFF97316)),
        primaryColor = Color(0xFFEA580C)
    ),
    // Column 2 (Top: Bangla green, Bottom: Rose)
    AppColourTheme(
        option = ThemeColorOption.EMERALD_GREEN,
        name = "Bangla green",
        subtitle = "Deep lush emerald",
        gradient = listOf(Color(0xFF047857), Color(0xFF059669), Color(0xFF10B981)),
        primaryColor = Color(0xFF059669)
    ),
    AppColourTheme(
        option = ThemeColorOption.ROSE_PINK,
        name = "Rose",
        subtitle = "Refined berry rose",
        gradient = listOf(Color(0xFFBE123C), Color(0xFFE11D48), Color(0xFF9333EA)),
        primaryColor = Color(0xFFE11D48)
    ),
    // Column 3 (Top: Nordic Slate, Bottom: Emerald Mint)
    AppColourTheme(
        option = ThemeColorOption.NORDIC_SLATE,
        name = "Nordic Slate",
        subtitle = "Fjord steel blue",
        gradient = listOf(Color(0xFF1E3A5F), Color(0xFF2B4C7E), Color(0xFF64748B)),
        primaryColor = Color(0xFF2B4C7E)
    ),
    AppColourTheme(
        option = ThemeColorOption.AQUA_TEAL,
        name = "Emerald Mint",
        subtitle = "Cool jade & mint",
        gradient = listOf(Color(0xFF0F766E), Color(0xFF0D9488), Color(0xFF34D399)),
        primaryColor = Color(0xFF0D9488)
    ),
    // Column 4 (Top: Royal Plum, Bottom: Copper Bronze)
    AppColourTheme(
        option = ThemeColorOption.ROYAL_PLUM,
        name = "Royal Plum",
        subtitle = "Deep velvet plum",
        gradient = listOf(Color(0xFF4A044E), Color(0xFF701A75), Color(0xFFA21CAF)),
        primaryColor = Color(0xFF701A75)
    ),
    AppColourTheme(
        option = ThemeColorOption.COPPER_BRONZE,
        name = "Copper Bronze",
        subtitle = "Burnished bronze",
        gradient = listOf(Color(0xFF6B3410), Color(0xFF9A5523), Color(0xFFC97D3E)),
        primaryColor = Color(0xFF9A5523)
    ),
    // Column 5 (Top: Cobalt Blue, Bottom: Solar Amber)
    AppColourTheme(
        option = ThemeColorOption.COBALT_BLUE,
        name = "Cobalt Blue",
        subtitle = "Electric sapphire",
        gradient = listOf(Color(0xFF1D4ED8), Color(0xFF2563EB), Color(0xFF60A5FA)),
        primaryColor = Color(0xFF2563EB)
    ),
    AppColourTheme(
        option = ThemeColorOption.GOLDEN_AMBER,
        name = "Solar Amber",
        subtitle = "Burnished warm gold",
        gradient = listOf(Color(0xFFB45309), Color(0xFFD97706), Color(0xFFF59E0B)),
        primaryColor = Color(0xFFD97706)
    ),
    // Column 6 (Top: Graphite, Bottom: Teal Aurora)
    AppColourTheme(
        option = ThemeColorOption.GRAPHITE,
        name = "Graphite",
        subtitle = "Quiet monochrome",
        gradient = listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF475569)),
        primaryColor = Color(0xFF334155)
    ),
    AppColourTheme(
        option = ThemeColorOption.TEAL_AURORA,
        name = "Teal Aurora",
        subtitle = "Arctic teal & cyan",
        gradient = listOf(Color(0xFF0F766E), Color(0xFF0891B2), Color(0xFF22D3EE)),
        primaryColor = Color(0xFF0891B2)
    ),
    // Column 7 (Top: Amethyst, Bottom: Botanical)
    AppColourTheme(
        option = ThemeColorOption.ROYAL_VIOLET,
        name = "Amethyst",
        subtitle = "Deep royal violet",
        gradient = listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFFA855F7)),
        primaryColor = Color(0xFF7C3AED)
    ),
    AppColourTheme(
        option = ThemeColorOption.LIME_FRESH,
        name = "Botanical",
        subtitle = "Crisp olive leaf",
        gradient = listOf(Color(0xFF365314), Color(0xFF4D7C0F), Color(0xFF65A30D)),
        primaryColor = Color(0xFF4D7C0F)
    )
)

@Composable
fun ThemeScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val view = LocalView.current

    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBangla = language == AppLanguage.BANGLA
    val currentMode = settings?.themeMode ?: ThemeMode.AUTO
    val currentColor = settings?.themeColor ?: ThemeColorOption.ROYAL_INDIGO
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val userName = settings?.userName?.takeIf { it.isNotBlank() } ?: "Khan Istiak"
    val hapticsEnabled = extendedSettings.hapticFeedbackEnabled
    val categoryCardDesigns = remember(
        extendedSettings.bankCardDesign,
        extendedSettings.creditCardDesign,
        extendedSettings.cashCardDesign,
        extendedSettings.mfsCardDesign
    ) {
        extendedSettings.categoryCardDesigns()
    }

    val activeThemeItem = remember(currentColor) {
        ColourThemesList.firstOrNull { theme ->
            theme.option == currentColor ||
                (theme.option == ThemeColorOption.ROYAL_INDIGO && currentColor == ThemeColorOption.INDIGO_NIGHT)
        } ?: when (currentColor) {
            ThemeColorOption.CRIMSON_RED,
            ThemeColorOption.CORAL_PEACH,
            ThemeColorOption.MIDNIGHT_ROSE -> ColourThemesList.first { it.option == ThemeColorOption.ROSE_PINK }
            ThemeColorOption.WARM_TERRACOTTA -> ColourThemesList.first { it.option == ThemeColorOption.COPPER_BRONZE }
            else -> ColourThemesList.first()
        }
    }

    val activeGradientBrush = remember(activeThemeItem.gradient) {
        Brush.linearGradient(
            colors = activeThemeItem.gradient,
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    val isSystemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val isDarkAppearance = when (currentMode) {
        ThemeMode.AUTO -> isSystemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var sliderScale by remember { mutableFloatStateOf(extendedSettings.textScale.coerceIn(0.85f, 1.20f)) }
    LaunchedEffect(extendedSettings.textScale) {
        val persisted = extendedSettings.textScale.coerceIn(0.85f, 1.20f)
        if (abs(sliderScale - persisted) > 0.005f) {
            sliderScale = persisted
        }
    }

    // Group the 12 curated themes into 6 columns of 2 items each (2 rows x 3 visible columns)
    val themeColumns = remember { ColourThemesList.chunked(2) }
    val colorGridRowState = rememberLazyListState()
    LaunchedEffect(activeThemeItem.option) {
        val colIdx = themeColumns.indexOfFirst { col -> col.any { it.option == activeThemeItem.option } }
        if (colIdx >= 3) {
            colorGridRowState.animateScrollToItem((colIdx - 1).coerceAtLeast(0))
        }
    }

    BackHandler {
        onBack()
    }

    val listState = viewModel.rememberScreenLazyListState(
        screenOverride = SubScreen.THEME_SETTINGS
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 6.dp,
        bottomNavClearance = 36.dp
    )

    val userInitials = remember(userName) {
        val parts = userName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts.first().first()}${parts.last().first()}".uppercase()
            parts.size == 1 -> parts.first().take(2).uppercase()
            else -> "HP"
        }
    }

    val previewBalanceText = remember(currencySymbol, language) {
        CurrencyFormatter.format(amount = 248350.0, symbol = currencySymbol, language = language)
    }
    val previewMonthlyDeltaText = remember(currencySymbol, language) {
        val formatted = CurrencyFormatter.format(amount = 12400.0, symbol = currencySymbol, language = language)
        if (isBangla) "+$formatted এই মাসে" else "+$formatted this month"
    }
    val previewIncomeText = remember(currencySymbol, language) {
        "+${CurrencyFormatter.format(amount = 12400.0, symbol = currencySymbol, language = language)}"
    }
    val previewExpenseText = remember(currencySymbol, language) {
        "-${CurrencyFormatter.format(amount = 4250.0, symbol = currencySymbol, language = language)}"
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                )
                .testTag("theme_lazy_column"),
            contentPadding = scrollLayout.contentPadding,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Clear, Spacious Live Theme Preview Card (reacts to Theme Color, Mode & Text Size)
            item(key = "theme_live_preview") {
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("theme_live_preview_card"),
                    cornerRadius = 24.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Top Greeting Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = activeThemeItem.primaryColor,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(activeGradientBrush),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = userInitials,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = OutfitFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                fontSize = 13.sp
                                            )
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    val greeting = if (isBangla) "শুভ সন্ধ্যা," else "Good evening,"
                                    Text(
                                        text = greeting,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = bilingualFontFamily(greeting, OutfitFontFamily),
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = userName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = bilingualFontFamily(userName, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            color = MaterialTheme.colorScheme.onBackground
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = activeThemeItem.name,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = OutfitFontFamily,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // Clear Total Balance Mini Hero Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(activeGradientBrush)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val balanceLabel = if (isBangla) "মোট ব্যালেন্স" else "TOTAL BALANCE"
                                Text(
                                    text = balanceLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(balanceLabel, OutfitFontFamily),
                                        color = Color.White.copy(alpha = 0.82f),
                                        letterSpacing = 0.9.sp,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )

                                Text(
                                    text = previewBalanceText,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = bilingualFontFamily(previewBalanceText, OutfitFontFamily),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        fontSize = 24.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.18f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TrendingUp,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = previewMonthlyDeltaText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(previewMonthlyDeltaText, OutfitFontFamily),
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Monthly Budget + Semantic Money Color Preview Strip
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val budgetTitle = if (isBangla) "মাসিক বাজেট" else "Monthly budget"
                                Text(
                                    text = budgetTitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(budgetTitle, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = previewIncomeText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(previewIncomeText, OutfitFontFamily),
                                            color = IncomeGreen,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = previewExpenseText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(previewExpenseText, OutfitFontFamily),
                                            color = ExpenseRed,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { 0.62f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
                            )
                        }
                    }
                }
            }

            // 2. CARD DESIGN Entry Row at the top of Theme controls (immediately below live preview)
            item(key = "theme_card_design_entry") {
                val cardDesignTitle = if (isBangla) "কার্ড ডিজাইন" else "Card design"
                val cardDesignSummary = remember(categoryCardDesigns, isBangla) {
                    if (isBangla) {
                        "ব্যাংক, ক্রেডিট, ক্যাশ ও MFS কার্ড স্টাইল"
                    } else {
                        "Bank, Credit, Cash & MFS wallet styles"
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemeSectionHeader(
                        title = if (isBangla) "ওয়ালেট কার্ড" else "WALLET CARDS",
                        trailingLabel = null
                    )

                    TranslucentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                AppHaptics.performTap(view, hapticsEnabled)
                                viewModel.openSubScreen(SubScreen.CARD_DESIGN_SETTINGS)
                            }
                            .testTag("theme_card_design_entry_row"),
                        cornerRadius = 20.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            MetallicWeaveMiniCardThumbnail(
                                primaryColor = MaterialTheme.colorScheme.primary,
                                isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f,
                                contentDescription = cardDesignTitle,
                                modifier = Modifier.testTag("theme_card_design_mini_thumbnail")
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = cardDesignTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = bilingualFontFamily(cardDesignTitle, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onBackground
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = cardDesignSummary,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(cardDesignSummary, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                        fontSize = 12.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open card design",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // 3. MODE Section (Auto, Light, Dark)
            item(key = "theme_mode_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemeSectionHeader(
                        title = if (isBangla) "মোড" else "MODE",
                        trailingLabel = when (currentMode) {
                            ThemeMode.AUTO -> if (isBangla) "ফোন অনুযায়ী" else "Follows system"
                            ThemeMode.LIGHT -> if (isBangla) "লাইট মোড" else "Always light"
                            ThemeMode.DARK -> if (isBangla) "ডার্ক মোড" else "Always dark"
                        }
                    )

                    val modeItems = listOf(
                        Triple(ThemeMode.AUTO, if (isBangla) "অটো" else "Auto", Icons.Default.AutoAwesome),
                        Triple(ThemeMode.LIGHT, if (isBangla) "লাইট" else "Light", Icons.Default.LightMode),
                        Triple(ThemeMode.DARK, if (isBangla) "ডার্ক" else "Dark", Icons.Default.DarkMode)
                    )
                    val selectedModeIndex = modeItems.indexOfFirst { it.first == currentMode }.coerceAtLeast(0)

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(segmentedTrackBackground(isDarkAppearance), RoundedCornerShape(16.dp))
                            .border(1.dp, segmentedTrackBorder(isDarkAppearance), RoundedCornerShape(16.dp))
                            .padding(4.dp)
                    ) {
                        val tabWidth = maxWidth / modeItems.size.toFloat()
                        val indicatorOffsetX by animateDpAsState(
                            targetValue = tabWidth * selectedModeIndex.toFloat(),
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "theme_mode_pill_offset"
                        )

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(indicatorOffsetX.roundToPx(), 0) }
                                .width(tabWidth)
                                .fillMaxHeight()
                                .pill3DActive(
                                    baseColor = MaterialTheme.colorScheme.primary,
                                    cornerRadius = 12.dp,
                                    isDark = isDarkAppearance
                                )
                        )

                        Row(modifier = Modifier.fillMaxSize()) {
                            modeItems.forEach { (mode, label, icon) ->
                                val isSelected = currentMode == mode
                                val contentColor by animateColorAsState(
                                    targetValue = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                                    },
                                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                    label = "theme_mode_content_${mode.name}"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            if (currentMode != mode) {
                                                AppHaptics.performTap(view, hapticsEnabled)
                                                viewModel.setThemeMode(mode)
                                            }
                                        }
                                        .testTag("theme_mode_${mode.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = contentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = contentColor,
                                                fontSize = 13.5.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. COLOUR THEME: 2-Row x 3-Visible Horizontally Scrollable Grid
            item(key = "theme_colour_grid") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemeSectionHeader(
                        title = if (isBangla) "কালার থিম" else "COLOUR THEME",
                        trailingLabel = activeThemeItem.name,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val horizontalMargin = 20.dp
                        val columnGap = 10.dp
                        val peekHint = 10.dp
                        // Sizes each column so exactly 3 color themes per row are comfortably visible
                        // with a gentle edge peek inviting horizontal scroll for the remaining themes
                        val columnWidth = ((maxWidth - horizontalMargin * 2 - columnGap * 2 - peekHint) / 3f)
                            .coerceIn(92.dp, 146.dp)

                        LazyRow(
                            state = colorGridRowState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_colour_horizontal_grid"),
                            contentPadding = PaddingValues(horizontal = horizontalMargin),
                            horizontalArrangement = Arrangement.spacedBy(columnGap)
                        ) {
                            itemsIndexed(
                                items = themeColumns,
                                key = { index, col -> "${index}_${col.first().option.name}" }
                            ) { _, columnThemes ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    columnThemes.forEach { themeItem ->
                                        val isSelected = activeThemeItem.option == themeItem.option
                                        MinimalColourThemeTile(
                                            theme = themeItem,
                                            isSelected = isSelected,
                                            isDark = isDarkAppearance,
                                            tileWidth = columnWidth,
                                            onClick = {
                                                AppHaptics.performTap(view, hapticsEnabled)
                                                viewModel.setThemeColor(themeItem.option)
                                            },
                                            modifier = Modifier.testTag("theme_card_${themeItem.option.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. TEXT SIZE Slider Section
            item(key = "theme_text_size_section") {
                val scalePercent = (sliderScale * 100f).roundToInt()
                val scaleLabel = remember(scalePercent, isBangla) {
                    val percentStr = if (isBangla) {
                        "${CurrencyFormatter.convertToBanglaDigits(scalePercent.toString())}%"
                    } else {
                        "$scalePercent%"
                    }
                    when {
                        scalePercent <= 87 -> if (isBangla) "ছোট · $percentStr" else "Small · $percentStr"
                        scalePercent <= 97 -> if (isBangla) "কম্প্যাক্ট · $percentStr" else "Compact · $percentStr"
                        scalePercent in 98..102 -> if (isBangla) "ডিফল্ট · $percentStr" else "Default · $percentStr"
                        scalePercent <= 112 -> if (isBangla) "বড় · $percentStr" else "Large · $percentStr"
                        else -> if (isBangla) "আরও বড় · $percentStr" else "Extra Large · $percentStr"
                    }
                }
                val isDefaultScale = abs(sliderScale - 1.0f) < 0.01f

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val textSizeTitle = if (isBangla) "টেক্সট সাইজ" else "TEXT SIZE"
                        Text(
                            text = textSizeTitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(textSizeTitle, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.56f),
                                letterSpacing = 0.9.sp,
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = scaleLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(scaleLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 12.sp
                                )
                            )
                            if (!isDefaultScale) {
                                val resetText = if (isBangla) "রিসেট" else "Reset"
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    modifier = Modifier.testTag("theme_text_size_reset"),
                                    onClick = {
                                        AppHaptics.performTap(view, hapticsEnabled)
                                        sliderScale = 1.0f
                                        viewModel.setTextScale(1.0f)
                                    }
                                ) {
                                    Text(
                                        text = resetText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(resetText, OutfitFontFamily),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    TranslucentCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "A",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                )
                            )

                            Slider(
                                value = sliderScale,
                                onValueChange = { raw ->
                                    val snapped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.85f, 1.20f)
                                    if (abs(snapped - sliderScale) > 0.005f) {
                                        AppHaptics.performTap(view, hapticsEnabled)
                                        sliderScale = snapped
                                        viewModel.setTextScale(snapped)
                                    }
                                },
                                valueRange = 0.85f..1.20f,
                                steps = 6,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                    activeTickColor = Color.White.copy(alpha = 0.65f),
                                    inactiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_text_size_slider")
                            )

                            Text(
                                text = "A",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 21.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }

            // 6. Clean Semantic Money Color Note
            item(key = "theme_semantic_note") {
                val noteText = if (isBangla) {
                    "প্রতিটি থিমে আয় সবুজ এবং খরচ লাল রঙেই থাকবে।"
                } else {
                    "Income stays green and spending stays red in every theme."
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Info",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = noteText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(noteText, OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        )
                    }
                }
            }
        }

        // Shared Fixed Scroll-Aware Frosted Header for Theme Page
        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "theme_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("theme_back_button"),
                    onClick = onBack
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                val screenTitle = if (isBangla) "থিম" else "Theme"
                Text(
                    text = screenTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = bilingualFontFamily(screenTitle, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 21.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun ThemeSectionHeader(
    title: String,
    trailingLabel: String?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.56f),
                letterSpacing = 0.9.sp,
                fontSize = 11.sp
            )
        )
        if (!trailingLabel.isNullOrBlank()) {
            Text(
                text = trailingLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = bilingualFontFamily(trailingLabel, OutfitFontFamily),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MinimalColourThemeTile(
    theme: AppColourTheme,
    isSelected: Boolean,
    isDark: Boolean,
    tileWidth: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swatchBrush = remember(theme.gradient) {
        Brush.linearGradient(
            colors = theme.gradient,
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }
    val sheenBrush = remember {
        Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(0f, 0f),
            radius = 180f
        )
    }

    Surface(
        modifier = modifier
            .width(tileWidth)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) Color(0xFF1E293B).copy(alpha = 0.92f) else Color.White,
        shadowElevation = if (isSelected) 4.dp else 1.5.dp,
        border = if (isSelected) {
            BorderStroke(2.dp, theme.primaryColor)
        } else {
            BorderStroke(
                0.8.dp,
                if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(swatchBrush)
                    .background(sheenBrush)
                    .padding(7.dp)
            ) {
                Row(
                    modifier = Modifier.align(Alignment.BottomStart),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .border(1.3.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    )
                }

                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier
                            .size(19.dp)
                            .align(Alignment.TopEnd),
                        shadowElevation = 2.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = theme.primaryColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = theme.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.80f)
                    }
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

/**
 * Compact rounded mini card thumbnail for the Theme -> WALLET CARDS -> Card design row.
 * Uses the metallic carbon-weave card design harmonized subtly with the active theme color,
 * diagonal soft light/shadow sheen, and a proportionate left-aligned EMV chip without any
 * outer badge box or heavy border.
 */
@Composable
private fun MetallicWeaveMiniCardThumbnail(
    primaryColor: Color,
    isDark: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(8.dp)
    val baseStart = remember(primaryColor, isDark) {
        lerp(Color(0xFF252A36), primaryColor, if (isDark) 0.24f else 0.18f)
    }
    val baseMid = remember(primaryColor, isDark) {
        lerp(Color(0xFF171B24), primaryColor, if (isDark) 0.16f else 0.12f)
    }
    val baseEnd = remember(primaryColor, isDark) {
        lerp(Color(0xFF0D1017), primaryColor, 0.08f)
    }

    Box(
        modifier = modifier
            .width(52.dp)
            .aspectRatio(1.586f)
            .shadow(
                elevation = if (isDark) 3.dp else 2.dp,
                shape = cardShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.36f else 0.18f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.14f)
            )
            .clip(cardShape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(baseStart, baseMid, baseEnd),
                    start = Offset.Zero,
                    end = Offset.Infinite
                )
            )
            .border(
                width = 0.5.dp,
                color = Color.White.copy(alpha = if (isDark) 0.16f else 0.22f),
                shape = cardShape
            )
            .semantics { this.contentDescription = contentDescription }
    ) {
        AccountCardPatternCanvas(
            type = AccountType.BANK,
            design = WalletCardDesign.CARBON_WEAVE,
            isMini = true,
            useDarkAccentInk = false,
            modifier = Modifier.fillMaxSize()
        )

        Card3DLightingOverlay(
            isLightSurface = false,
            modifier = Modifier.fillMaxSize()
        )

        EmvChip(
            width = 11.dp,
            height = 8.dp,
            style = EmvChipStyle.SILVER_GOLD,
            cornerRadius = 2.dp,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 6.dp)
        )
    }
}


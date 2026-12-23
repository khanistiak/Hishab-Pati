package com.example.ui.screens.transaction

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import com.example.ui.components.pill3DActive
import com.example.ui.components.segmentedTrackBackground
import com.example.ui.components.segmentedTrackBorder
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategorySortType
import com.example.data.local.loadCategorySortType
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.SubcategoryEntity
import com.example.data.model.AppLanguage
import com.example.data.model.TransactionType
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CategoryIcon
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.sheetSpringSettle
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.ambientPalette
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.CurrencyFormatter

/**
 * Visual styling tokens consistent with the app's cohesive bento design system.
 */
object CategorySelectionSheetStyle {
    val SHEET_CORNER_RADIUS = 26.dp
    val ROW_CORNER_RADIUS = 18.dp
    val SEARCH_CORNER_RADIUS = 16.dp

    val UNSELECTED_BORDER_WIDTH = 1.dp
    val SELECTED_BORDER_WIDTH = 1.6.dp
    val SEARCH_FOCUSED_BORDER_WIDTH = 1.5.dp
    val SUBCATEGORY_BULLET_SIZE = 7.dp

    // Cohesive surface tokens for sheet canvas & rows
    val LIGHT_CONTAINER_BG = Color(0xFFF6F7FB)
    val LIGHT_ROW_BG_UNSELECTED = Color.White
    val LIGHT_ROW_BG_SELECTED = Color(0xFFEFF6FF)
    val LIGHT_BORDER_UNSELECTED = Color(0xFFE5EAF3)

    val DARK_ROW_BG_UNSELECTED = Color(0xFF1E1E2E)
    val DARK_ROW_BG_SELECTED = Color(0xFF0F253E)
    val DARK_BORDER_UNSELECTED = Color(0xFF334155)

    val ACCENT_BLUE = Color(0xFF6366F1) // Royal Indigo / #6366F1

    val LIGHT_BUTTON_BG = Color(0xFFF1F5F9)
    val DARK_BUTTON_BG = Color(0xFF2B3147)

    // High-contrast tokens for circular header action buttons (+, ×, ←)
    val HEADER_ACTION_BUTTON_SIZE = 38.dp
    val HEADER_ACTION_ICON_SIZE = 20.dp
    val HEADER_ACTION_BORDER_WIDTH = 1.dp

    val LIGHT_HEADER_ACTION_BG = Color.White
    val DARK_HEADER_ACTION_BG = Color(0xFF262B3D)

    val LIGHT_HEADER_ACTION_BORDER = Color(0xFFE2E8F0)
    val DARK_HEADER_ACTION_BORDER = Color(0xFF3E4660)

    val LIGHT_HEADER_ACTION_ICON = Color(0xFF0F172A)
    val DARK_HEADER_ACTION_ICON = Color(0xFFFFFFFF)

    val LIGHT_TEXT_PRIMARY = Color(0xFF0F172A)
    val DARK_TEXT_PRIMARY = Color(0xFFF8FAFC)

    val LIGHT_TEXT_SECONDARY = Color(0xFF64748B)
    val DARK_TEXT_SECONDARY = Color(0xFF94A3B8)

    val LIGHT_SUBCATEGORY_BULLET_PALETTE = listOf(
        Color(0xFF3B82F6), // Sky / Transfer Blue
        Color(0xFF10B981), // Emerald / Income Green
        Color(0xFFF59E0B), // Warm Amber
        Color(0xFF8B5CF6), // Soft Violet
        Color(0xFFEC4899), // Rose Pink
        Color(0xFF14B8A6), // Teal
        Color(0xFF6366F1), // Indigo
        Color(0xFFF97316)  // Coral Orange
    )

    val DARK_SUBCATEGORY_BULLET_PALETTE = listOf(
        Color(0xFF60A5FA), // Soft Blue
        Color(0xFF34D399), // Soft Emerald
        Color(0xFFFBBF24), // Soft Amber
        Color(0xFFA78BFA), // Soft Violet
        Color(0xFFF472B6), // Soft Rose
        Color(0xFF2DD4BF), // Soft Teal
        Color(0xFF818CF8), // Soft Indigo
        Color(0xFFFB923C)  // Soft Coral
    )

    fun subcategoryBulletColor(index: Int, isDark: Boolean): Color {
        val palette = if (isDark) DARK_SUBCATEGORY_BULLET_PALETTE else LIGHT_SUBCATEGORY_BULLET_PALETTE
        return palette[index.mod(palette.size)]
    }

    fun unselectedBorderColor(outline: Color, isDark: Boolean): Color {
        return outline.copy(alpha = if (isDark) 0.78f else 0.75f)
    }

    fun headerActionBackgroundColor(isDark: Boolean): Color {
        return if (isDark) DARK_HEADER_ACTION_BG else LIGHT_HEADER_ACTION_BG
    }

    fun headerActionBorderColor(isDark: Boolean): Color {
        return if (isDark) DARK_HEADER_ACTION_BORDER else LIGHT_HEADER_ACTION_BORDER
    }

    fun headerActionIconColor(isDark: Boolean): Color {
        return if (isDark) DARK_HEADER_ACTION_ICON else LIGHT_HEADER_ACTION_ICON
    }

    val HighContrastPlusIcon: ImageVector by lazy {
        ImageVector.Builder(
            name = "HighContrastPlus",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5.5f)
                lineTo(12f, 18.5f)
                moveTo(5.5f, 12f)
                lineTo(18.5f, 12f)
            }
        }.build()
    }

    val HighContrastCloseIcon: ImageVector by lazy {
        ImageVector.Builder(
            name = "HighContrastClose",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 6.5f)
                lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f)
                lineTo(6.5f, 17.5f)
            }
        }.build()
    }
}

private fun parseCategoryAccentColor(colorHex: String, fallback: Color): Color {
    return try {
        Color(android.graphics.Color.parseColor(colorHex))
    } catch (_: Exception) {
        fallback
    }
}

private fun readableAccentTextColor(accent: Color, isDark: Boolean): Color {
    return if (isDark) {
        if (accent.luminance() < 0.35f) lerp(accent, Color.White, 0.36f) else accent
    } else {
        if (accent.luminance() > 0.48f) lerp(accent, Color(0xFF0F172A), 0.32f) else accent
    }
}

/**
 * Shared background base color and vertical gradient brush matching the app's active theme
 * background across Light and Dark modes for unified slide-up sheets
 * (Select Category, Assigned Budgets, Select Wallet).
 */
@Composable
internal fun rememberTransactionSheetThemeSurface(
    isDark: Boolean
): Pair<Color, Brush> {
    val themeColor = LocalThemeColorOption.current
    val palette = remember(themeColor) { themeColor.ambientPalette() }

    return remember(isDark, themeColor, palette) {
        if (isDark) {
            val top = lerp(palette.darkSurface, palette.darkGradientStops.first(), 0.65f)
            val mid = palette.darkGradientStops.getOrElse(1) { palette.darkBackground }
            val bottom = palette.darkGradientStops.last()
            top to Brush.verticalGradient(listOf(top, mid, bottom))
        } else {
            val canvas = palette.lightCanvas
            val stop0 = lerp(canvas, palette.lightAuroraStops.first(), 0.58f)
            val stop1 = lerp(canvas, palette.lightAuroraStops.getOrElse(1) { canvas }, 0.36f)
            val stop2 = lerp(canvas, palette.lightAuroraStops.getOrElse(2) { canvas }, 0.28f)
            stop0 to Brush.verticalGradient(listOf(stop0, stop1, stop2, canvas))
        }
    }
}

/**
 * Unified slim pill drag handle rendered inside the themed gradient surface of slide-up sheets.
 */
@Composable
internal fun UnifiedTransactionSheetDragHandle(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 4.dp)
                .clip(CircleShape)
                .background(if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1))
        )
    }
}

/**
 * Disables OEM / Android system Force-Dark on a ModalBottomSheet Dialog window
 * so circular action buttons and high-contrast icons are never inverted into their backgrounds.
 */
@Composable
fun DisableSheetForceDark() {
    val view = LocalView.current
    SideEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            view.isForceDarkAllowed = false
            view.rootView?.isForceDarkAllowed = false
        }
    }
}

/**
 * Shared high-contrast circular header button used for +, × (close), and ← (back) controls
 * in category-selection and wallet-selection bottom sheets.
 */
@Composable
fun SheetHeaderCircleActionButton(
    icon: ImageVector,
    contentDescription: String?,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val bgColor = CategorySelectionSheetStyle.headerActionBackgroundColor(isDark)
    val borderColor = CategorySelectionSheetStyle.headerActionBorderColor(isDark)
    val iconTint = CategorySelectionSheetStyle.headerActionIconColor(isDark)

    Box(
        modifier = modifier
            .size(CategorySelectionSheetStyle.HEADER_ACTION_BUTTON_SIZE)
            .clip(CircleShape)
            .background(color = bgColor, shape = CircleShape)
            .border(
                width = CategorySelectionSheetStyle.HEADER_ACTION_BORDER_WIDTH,
                color = borderColor,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(CategorySelectionSheetStyle.HEADER_ACTION_ICON_SIZE)
        )
    }
}

/**
 * Clean, modern bottom sheet for Category & Subcategory selection,
 * supporting 3 category types (Expense, Income, Transfer) with cohesive app bento cards,
 * original-color highlight for the selected category only, and inline horizontally scrolling
 * capsule subcategory pills expanded inside the same category bento card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategorySelectionBottomSheet(
    selectedCategoryName: String,
    selectedSubcategoryName: String,
    selectedType: TransactionType,
    categories: List<CategoryEntity>,
    subcategories: List<SubcategoryEntity>,
    language: AppLanguage = AppLanguage.ENGLISH,
    onTypeChanged: (TransactionType) -> Unit,
    onCategorySelected: (categoryName: String, subcategoryName: String) -> Unit,
    onAddNewCategory: () -> Unit,
    onDismiss: () -> Unit,
    newlyAddedCategoryName: String? = null,
    transactions: List<com.example.data.local.entity.TransactionEntity> = emptyList(),
    categorySortTypes: Map<Int, CategorySortType>? = null,
    enableSubcategories: Boolean = true
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    val categoryListState = rememberLazyListState()

    val currentOnCategorySelected by rememberUpdatedState(onCategorySelected)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    val commitSelection: (String, String) -> Unit = remember {
        { catName, subName ->
            currentOnCategorySelected(catName, subName)
            currentOnDismiss()
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val themeColor = LocalThemeColorOption.current
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val themePrimary = MaterialTheme.colorScheme.primary

    val (sheetCanvasBaseColor, sheetCanvasBrush) = rememberTransactionSheetThemeSurface(isDark)

    val neutralCardBg = remember(isDark, themePrimary, isRoyalIndigo, themeColor) {
        BentoCardDefaults.containerColor(isDark, themePrimary, isRoyalIndigo)
    }
    val neutralCardBorder = remember(isDark, themePrimary, isRoyalIndigo, themeColor) {
        BentoCardDefaults.borderStroke(isDark, themePrimary, isRoyalIndigo)
    }

    val textPrimary = if (isDark) CategorySelectionSheetStyle.DARK_TEXT_PRIMARY else CategorySelectionSheetStyle.LIGHT_TEXT_PRIMARY
    val textSecondary = if (isDark) CategorySelectionSheetStyle.DARK_TEXT_SECONDARY else CategorySelectionSheetStyle.LIGHT_TEXT_SECONDARY
    val searchBorderUnselected = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFE2E8F0)
    val chevronContainerBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)
    val accentBlue = themePrimary
    val expenseSemantic = semanticExpenseColor(isDark)
    val incomeSemantic = semanticIncomeColor(isDark)
    val transferSemantic = Color(0xFF3B82F6)

    val searchInteractionSource = remember { MutableInteractionSource() }

    val context = LocalContext.current
    val tabIndex = com.example.ui.util.CategoryOrderingUtil.tabIndexFor(selectedType)
    val sortType = categorySortTypes?.get(tabIndex)
        ?: com.example.data.local.UserSettingsPreferences.loadCategorySortType(context, tabIndex)

    val tabCategories = remember(categories, selectedType, sortType, transactions) {
        com.example.ui.util.CategoryOrderingUtil.sortCategories(
            categories = categories,
            tabIndex = tabIndex,
            sortType = sortType,
            transactions = transactions,
            activeOnly = true
        )
    }

    val subcategoriesByCategoryId = remember(subcategories, enableSubcategories) {
        if (!enableSubcategories) {
            emptyMap()
        } else {
            subcategories
                .groupBy { it.categoryId }
                .mapValues { (_, list) -> list.sortedBy { it.sortOrder } }
        }
    }

    val trimmedQuery = searchQuery.trim()
    val filteredResults = remember(
        tabCategories,
        subcategoriesByCategoryId,
        trimmedQuery,
        language,
        enableSubcategories
    ) {
        if (trimmedQuery.isEmpty()) {
            tabCategories.map { cat ->
                CategorySearchResult(
                    category = cat,
                    parentMatched = false,
                    allSubcategories = subcategoriesByCategoryId[cat.id].orEmpty(),
                    matchingSubcategories = emptyList()
                )
            }
        } else {
            tabCategories.mapNotNull { cat ->
                val catSubs = subcategoriesByCategoryId[cat.id].orEmpty()
                val parentMatches = cat.matchesSearchQuery(trimmedQuery, language)
                val matchedSubs = if (enableSubcategories) {
                    catSubs.filter { it.matchesSearchQuery(trimmedQuery, language) }
                } else {
                    emptyList()
                }
                if (parentMatches || matchedSubs.isNotEmpty()) {
                    CategorySearchResult(
                        category = cat,
                        parentMatched = parentMatches,
                        allSubcategories = catSubs,
                        matchingSubcategories = matchedSubs
                    )
                } else {
                    null
                }
            }
        }
    }

    // Track the active/highlighted category bento inside the sheet so highlight follows taps dynamically
    var highlightedCategoryId by remember {
        mutableStateOf<String?>(
            tabCategories.firstOrNull { it.name.equals(selectedCategoryName, ignoreCase = true) }?.id
        )
    }

    // Track which category has its subcategories expanded inline inside its own bento card
    var expandedCategoryId by remember(enableSubcategories) {
        mutableStateOf<String?>(
            if (enableSubcategories) {
                tabCategories.firstOrNull { it.name.equals(selectedCategoryName, ignoreCase = true) }?.id
            } else {
                null
            }
        )
    }

    // Allow collapsing an auto-expanded search match without breaking auto-expand on query/tab change
    var collapsedDuringSearchIds by remember(trimmedQuery, selectedType) {
        mutableStateOf(emptySet<String>())
    }

    // Sync highlight & expansion when switching transaction type tabs or when external selection changes
    LaunchedEffect(selectedType, selectedCategoryName, enableSubcategories) {
        val matchedId = tabCategories.firstOrNull {
            it.name.equals(selectedCategoryName, ignoreCase = true)
        }?.id
        highlightedCategoryId = matchedId
        expandedCategoryId = if (enableSubcategories) matchedId else null
    }

    LaunchedEffect(newlyAddedCategoryName, filteredResults.size) {
        if (!newlyAddedCategoryName.isNullOrBlank()) {
            val idx = filteredResults.indexOfFirst { it.category.name.equals(newlyAddedCategoryName, ignoreCase = true) }
            if (idx >= 0) {
                val addedCat = filteredResults[idx].category
                highlightedCategoryId = addedCat.id
                if (enableSubcategories) {
                    expandedCategoryId = addedCat.id
                }
                categoryListState.scrollToItem(idx)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.56f else 0.36f),
        shape = RoundedCornerShape(
            topStart = CategorySelectionSheetStyle.SHEET_CORNER_RADIUS,
            topEnd = CategorySelectionSheetStyle.SHEET_CORNER_RADIUS
        ),
        containerColor = sheetCanvasBaseColor,
        dragHandle = null
    ) {
        DisableSheetForceDark()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .sheetSpringSettle(triggerKey = "category_selection_sheet")
                .background(sheetCanvasBrush)
                .navigationBarsPadding()
        ) {
            UnifiedTransactionSheetDragHandle(isDark = isDark)

            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val sheetTitle = if (language == AppLanguage.BANGLA) "ক্যাটাগরি নির্বাচন করুন" else "Select Category"
                Text(
                    text = sheetTitle,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = bilingualFontFamily(sheetTitle, OutfitFontFamily),
                    color = textPrimary
                )

                // Trailing controls in header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SheetHeaderCircleActionButton(
                        icon = CategorySelectionSheetStyle.HighContrastPlusIcon,
                        contentDescription = "Add Category",
                        isDark = isDark,
                        onClick = onAddNewCategory,
                        testTag = "btn_add_category_quick"
                    )

                    SheetHeaderCircleActionButton(
                        icon = CategorySelectionSheetStyle.HighContrastCloseIcon,
                        contentDescription = "Close",
                        isDark = isDark,
                        onClick = onDismiss,
                        testTag = "btn_close_category_sheet"
                    )
                }
            }

            // Segmented Toggle: Expense / Income / Transfer (3 types)
            val segmentedTrackBg = segmentedTrackBackground(isDark)
            val segmentedTrackBorder = segmentedTrackBorder(isDark)
            val activeSegmentedPillBg by animateColorAsState(
                targetValue = when (selectedType) {
                    TransactionType.EXPENSE -> expenseSemantic
                    TransactionType.INCOME -> incomeSemantic
                    TransactionType.TRANSFER -> transferSemantic
                    else -> expenseSemantic
                },
                animationSpec = tween(durationMillis = 220),
                label = "category_type_sliding_pill_color"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(42.dp)
                    .background(segmentedTrackBg, CircleShape)
                    .border(1.dp, segmentedTrackBorder, CircleShape)
                    .padding(3.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val tabWidth = maxWidth / 3f
                    val selectedTabIndex = when (selectedType) {
                        TransactionType.EXPENSE -> 0
                        TransactionType.INCOME -> 1
                        TransactionType.TRANSFER -> 2
                        else -> 0
                    }
                    val indicatorOffsetX by animateDpAsState(
                        targetValue = tabWidth * selectedTabIndex.toFloat(),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "category_type_sliding_pill_offset"
                    )

                    // Single shared sliding 3D capsule pill underlay behind the 3 tabs
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(indicatorOffsetX.roundToPx(), 0) }
                            .width(tabWidth)
                            .fillMaxHeight()
                            .pill3DActive(
                                baseColor = activeSegmentedPillBg,
                                cornerRadius = 999.dp,
                                isDark = isDark
                            )
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isExpense = selectedType == TransactionType.EXPENSE
                        val expenseContentColor by animateColorAsState(
                            targetValue = if (isExpense) Color.White else textSecondary,
                            animationSpec = tween(durationMillis = 220),
                            label = "expense_tab_content_color"
                        )
                        val expenseLabel = if (language == AppLanguage.BANGLA) "ব্যয়" else "Expense"
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onTypeChanged(TransactionType.EXPENSE) }
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = expenseContentColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = expenseLabel,
                                fontWeight = if (isExpense) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.5.sp,
                                fontFamily = bilingualFontFamily(expenseLabel, OutfitFontFamily),
                                color = expenseContentColor,
                                maxLines = 1
                            )
                        }

                        val isIncome = selectedType == TransactionType.INCOME
                        val incomeContentColor by animateColorAsState(
                            targetValue = if (isIncome) Color.White else textSecondary,
                            animationSpec = tween(durationMillis = 220),
                            label = "income_tab_content_color"
                        )
                        val incomeLabel = if (language == AppLanguage.BANGLA) "আয়" else "Income"
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onTypeChanged(TransactionType.INCOME) }
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = null,
                                tint = incomeContentColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = incomeLabel,
                                fontWeight = if (isIncome) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.5.sp,
                                fontFamily = bilingualFontFamily(incomeLabel, OutfitFontFamily),
                                color = incomeContentColor,
                                maxLines = 1
                            )
                        }

                        val isTransfer = selectedType == TransactionType.TRANSFER
                        val transferContentColor by animateColorAsState(
                            targetValue = if (isTransfer) Color.White else textSecondary,
                            animationSpec = tween(durationMillis = 220),
                            label = "transfer_tab_content_color"
                        )
                        val transferLabel = if (language == AppLanguage.BANGLA) "স্থানান্তর" else "Transfer"
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onTypeChanged(TransactionType.TRANSFER) }
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = null,
                                tint = transferContentColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = transferLabel,
                                fontWeight = if (isTransfer) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.5.sp,
                                fontFamily = bilingualFontFamily(transferLabel, OutfitFontFamily),
                                color = transferContentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search field matching clean bento surface
            val searchShape = RoundedCornerShape(CategorySelectionSheetStyle.SEARCH_CORNER_RADIUS)
            val searchPlaceholder = if (language == AppLanguage.BANGLA) "ক্যাটাগরি অনুসন্ধান করুন..." else "Search categories..."
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                interactionSource = searchInteractionSource,
                placeholder = {
                    Text(
                        text = searchPlaceholder,
                        color = textSecondary.copy(alpha = 0.8f),
                        fontSize = 14.sp,
                        fontFamily = bilingualFontFamily(searchPlaceholder, OutfitFontFamily)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                shape = searchShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary,
                    focusedBorderColor = accentBlue,
                    unfocusedBorderColor = searchBorderUnselected,
                    focusedContainerColor = neutralCardBg,
                    unfocusedContainerColor = neutralCardBg,
                    cursorColor = accentBlue
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("category_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Category Bento List with inline expandable subcategory capsule pills inside each bento card
            if (filteredResults.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val emptyText = if (language == AppLanguage.BANGLA) "কোন ক্যাটাগরি পাওয়া যায়নি" else "No categories found"
                    Text(
                        text = emptyText,
                        fontSize = 14.sp,
                        fontFamily = bilingualFontFamily(emptyText, OutfitFontFamily),
                        color = textSecondary
                    )
                }
            } else {
                LazyColumn(
                    state = categoryListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .testTag("category_picker_list"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp)
                ) {
                    items(filteredResults, key = { it.category.id }) { result ->
                        val cat = result.category
                        val isHighlighted = highlightedCategoryId == cat.id
                        val isCommittedCategory = selectedCategoryName.equals(cat.name, ignoreCase = true)
                        val hasSubcategoryMatch = trimmedQuery.isNotEmpty() && result.matchingSubcategories.isNotEmpty()
                        val matchingSubIds = remember(result.matchingSubcategories) {
                            result.matchingSubcategories.map { it.id }.toSet()
                        }
                        val displayedSubs = remember(
                            result.allSubcategories,
                            result.matchingSubcategories,
                            result.parentMatched,
                            hasSubcategoryMatch,
                            matchingSubIds
                        ) {
                            when {
                                !hasSubcategoryMatch -> result.allSubcategories
                                result.parentMatched -> result.matchingSubcategories +
                                    result.allSubcategories.filterNot { it.id in matchingSubIds }
                                else -> result.matchingSubcategories
                            }
                        }
                        val isExpanded = enableSubcategories && displayedSubs.isNotEmpty() && if (hasSubcategoryMatch) {
                            cat.id !in collapsedDuringSearchIds
                        } else {
                            expandedCategoryId == cat.id
                        }

                        CategoryBentoItemCard(
                            category = cat,
                            subcategories = displayedSubs,
                            totalSubcategoryCount = result.allSubcategories.size,
                            matchingSubcategoryIds = matchingSubIds,
                            prioritizeMatchingSubcategories = hasSubcategoryMatch && !result.parentMatched,
                            enableSubcategories = enableSubcategories,
                            isSelected = isHighlighted,
                            isCommittedCategory = isCommittedCategory,
                            isExpanded = isExpanded,
                            selectedSubcategoryName = if (enableSubcategories && isCommittedCategory) selectedSubcategoryName else "",
                            language = language,
                            isDark = isDark,
                            isRoyalIndigo = isRoyalIndigo,
                            themePrimary = themePrimary,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            neutralCardBg = neutralCardBg,
                            neutralCardBorder = neutralCardBorder,
                            chevronContainerBg = chevronContainerBg,
                            onHeaderClick = {
                                highlightedCategoryId = cat.id
                                if (enableSubcategories && result.allSubcategories.isNotEmpty()) {
                                    if (hasSubcategoryMatch) {
                                        collapsedDuringSearchIds = if (isExpanded) {
                                            collapsedDuringSearchIds + cat.id
                                        } else {
                                            collapsedDuringSearchIds - cat.id
                                        }
                                    } else {
                                        expandedCategoryId = if (isExpanded) null else cat.id
                                    }
                                } else {
                                    commitSelection(cat.name, "")
                                }
                            },
                            onSelectSubcategory = { subName ->
                                highlightedCategoryId = cat.id
                                commitSelection(cat.name, subName)
                            }
                        )
                    }
                }
            }
        }
    }
}

private data class CategorySearchResult(
    val category: CategoryEntity,
    val parentMatched: Boolean,
    val allSubcategories: List<SubcategoryEntity>,
    val matchingSubcategories: List<SubcategoryEntity>
)

private fun CategoryEntity.matchesSearchQuery(query: String, language: AppLanguage): Boolean {
    return name.contains(query, ignoreCase = true) ||
        nameBn.contains(query, ignoreCase = true) ||
        getDisplayName(language).contains(query, ignoreCase = true)
}

private fun SubcategoryEntity.matchesSearchQuery(query: String, language: AppLanguage): Boolean {
    return name.contains(query, ignoreCase = true) ||
        nameBn.contains(query, ignoreCase = true) ||
        getDisplayName(language).contains(query, ignoreCase = true)
}

/**
 * Cohesive app bento card for a Category with inline expandable horizontal-scrolling
 * capsule subcategory pills inside the exact same card.
 * Only the currently selected category receives its original accent color highlight;
 * unselected cards remain calm and neutral.
 */
@Composable
private fun CategoryBentoItemCard(
    category: CategoryEntity,
    subcategories: List<SubcategoryEntity>,
    totalSubcategoryCount: Int = subcategories.size,
    matchingSubcategoryIds: Set<String> = emptySet(),
    prioritizeMatchingSubcategories: Boolean = false,
    enableSubcategories: Boolean,
    isSelected: Boolean,
    isCommittedCategory: Boolean,
    isExpanded: Boolean,
    selectedSubcategoryName: String,
    language: AppLanguage,
    isDark: Boolean,
    isRoyalIndigo: Boolean,
    themePrimary: Color,
    textPrimary: Color,
    textSecondary: Color,
    neutralCardBg: Color,
    neutralCardBorder: BorderStroke,
    chevronContainerBg: Color,
    onHeaderClick: () -> Unit,
    onSelectSubcategory: (subcategoryName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val rowShape = RoundedCornerShape(CategorySelectionSheetStyle.ROW_CORNER_RADIUS)
    val categoryAccent = remember(category.colorHex, themePrimary) {
        parseCategoryAccentColor(category.colorHex, fallback = themePrimary)
    }
    val categoryAccentText = remember(categoryAccent, isDark) {
        readableAccentTextColor(categoryAccent, isDark)
    }

    // Highlight ONLY the currently selected category using its original color; keep unselected cards calm & neutral
    val targetCardBg = if (isSelected) {
        lerp(neutralCardBg, categoryAccent, if (isDark) 0.16f else 0.08f)
    } else {
        neutralCardBg
    }
    val animatedCardBg by animateColorAsState(
        targetValue = targetCardBg,
        animationSpec = tween(durationMillis = 200),
        label = "category_bento_bg"
    )
    val animatedTitleColor by animateColorAsState(
        targetValue = if (isSelected) categoryAccentText else textPrimary,
        animationSpec = tween(durationMillis = 180),
        label = "category_bento_title_color"
    )
    val animatedChevronBg by animateColorAsState(
        targetValue = if (isSelected) {
            categoryAccent.copy(alpha = if (isDark) 0.22f else 0.14f)
        } else {
            chevronContainerBg
        },
        animationSpec = tween(durationMillis = 180),
        label = "category_chevron_bg"
    )
    val animatedChevronTint by animateColorAsState(
        targetValue = if (isSelected) categoryAccentText else textSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "category_chevron_tint"
    )
    val cardBorder = if (isSelected) {
        BorderStroke(
            width = CategorySelectionSheetStyle.SELECTED_BORDER_WIDTH,
            color = categoryAccent.copy(alpha = if (isDark) 0.75f else 0.65f)
        )
    } else {
        neutralCardBorder
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "category_chevron_rotation"
    )

    val displayName = category.getDisplayName(language)
    val isBn = language == AppLanguage.BANGLA
    val committedSubDisplayName = remember(selectedSubcategoryName, subcategories, language) {
        if (selectedSubcategoryName.isBlank()) {
            ""
        } else {
            subcategories
                .firstOrNull { it.name.equals(selectedSubcategoryName, ignoreCase = true) }
                ?.getDisplayName(language)
                ?: selectedSubcategoryName
        }
    }

    Surface(
        shape = rowShape,
        color = animatedCardBg,
        border = cardBorder,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .bentoCardDepth(
                shape = rowShape,
                isDarkTheme = isDark,
                elevation = 2.0.dp,
                accentColor = null,
                isRoyalIndigo = isRoyalIndigo
            )
            .testTag("category_item_${category.name}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Main tappable category header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onHeaderClick)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryIcon(
                    iconName = category.iconName,
                    colorHex = category.colorHex,
                    size = 40.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 15.sp,
                        fontFamily = bilingualFontFamily(displayName, OutfitFontFamily),
                        color = animatedTitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (enableSubcategories) {
                        val showSearchMatchCount = matchingSubcategoryIds.isNotEmpty()
                        val showCommittedSub = isSelected && isCommittedCategory && committedSubDisplayName.isNotBlank()
                        val subtitle = when {
                            showSearchMatchCount -> {
                                val matchCount = matchingSubcategoryIds.size
                                val countStr = if (isBn) {
                                    CurrencyFormatter.convertToBanglaDigits(matchCount.toString())
                                } else {
                                    matchCount.toString()
                                }
                                if (isBn) {
                                    "$countStr টি সাবক্যাটাগরি মিলেছে"
                                } else if (matchCount == 1) {
                                    "1 matching subcategory"
                                } else {
                                    "$countStr matching subcategories"
                                }
                            }
                            showCommittedSub -> "• $committedSubDisplayName"
                            totalSubcategoryCount > 0 -> {
                                val countStr = if (isBn) {
                                    CurrencyFormatter.convertToBanglaDigits(totalSubcategoryCount.toString())
                                } else {
                                    totalSubcategoryCount.toString()
                                }
                                if (isBn) "$countStr টি সাবক্যাটাগরি" else "$countStr subcategories"
                            }
                            else -> if (isBn) "কোন সাবক্যাটাগরি নেই" else "No subcategories"
                        }

                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            fontWeight = if (showSearchMatchCount) FontWeight.Medium else FontWeight.Normal,
                            fontFamily = bilingualFontFamily(subtitle, OutfitFontFamily),
                            color = if (showSearchMatchCount || showCommittedSub) {
                                categoryAccentText
                            } else {
                                textSecondary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (enableSubcategories && subcategories.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(animatedChevronBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Toggle subcategories",
                            tint = animatedChevronTint,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(chevronRotation)
                        )
                    }
                } else if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(categoryAccent.copy(alpha = if (isDark) 0.22f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = categoryAccentText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Inline horizontally-scrolling capsule subcategory pills inside the exact same bento card
            AnimatedVisibility(
                visible = enableSubcategories && isExpanded && subcategories.isNotEmpty(),
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(130)) + shrinkVertically(tween(190))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        thickness = 0.75.dp,
                        color = if (isSelected) {
                            categoryAccent.copy(alpha = if (isDark) 0.24f else 0.18f)
                        } else {
                            if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE8EDF5)
                        }
                    )

                    InlineCategorySubcategoriesCapsuleRow(
                        category = category,
                        subcategories = subcategories,
                        matchingSubcategoryIds = matchingSubcategoryIds,
                        prioritizeMatchingSubcategories = prioritizeMatchingSubcategories,
                        isCategorySelected = isSelected && isCommittedCategory,
                        selectedSubcategoryName = selectedSubcategoryName,
                        categoryAccent = categoryAccent,
                        categoryAccentText = categoryAccentText,
                        language = language,
                        isDark = isDark,
                        textPrimary = textPrimary,
                        onSelectSubcategory = onSelectSubcategory
                    )
                }
            }
        }
    }
}

/**
 * Horizontally scrolling row of clean capsule/pill subcategory chips rendered inline
 * inside the expanded category bento card.
 */
@Composable
private fun InlineCategorySubcategoriesCapsuleRow(
    category: CategoryEntity,
    subcategories: List<SubcategoryEntity>,
    matchingSubcategoryIds: Set<String> = emptySet(),
    prioritizeMatchingSubcategories: Boolean = false,
    isCategorySelected: Boolean,
    selectedSubcategoryName: String,
    categoryAccent: Color,
    categoryAccentText: Color,
    language: AppLanguage,
    isDark: Boolean,
    textPrimary: Color,
    onSelectSubcategory: (subcategoryName: String) -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val isNoneSelected = isCategorySelected && selectedSubcategoryName.isBlank()

    val neutralPillBg = if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFF3F5FA)
    val neutralPillBorder = if (isDark) Color.White.copy(alpha = 0.11f) else Color(0xFFE2E8F0)
    val selectedPillBg = categoryAccent.copy(alpha = if (isDark) 0.24f else 0.14f)
    val selectedPillBorder = categoryAccent.copy(alpha = if (isDark) 0.75f else 0.65f)
    val matchedPillBg = categoryAccent.copy(alpha = if (isDark) 0.20f else 0.12f)
    val matchedPillBorder = categoryAccent.copy(alpha = if (isDark) 0.65f else 0.52f)

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 14.dp)
    ) {
        // When browsing normally or parent matched, show "None" capsule option first
        if (!prioritizeMatchingSubcategories) {
            item(key = "none") {
                val noneLabel = if (isBn) "কোনোটি না" else "None"
                Surface(
                    onClick = { onSelectSubcategory("") },
                    shape = CircleShape,
                    color = if (isNoneSelected) selectedPillBg else neutralPillBg,
                    border = BorderStroke(
                        width = if (isNoneSelected) 1.4.dp else 1.dp,
                        color = if (isNoneSelected) selectedPillBorder else neutralPillBorder
                    ),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .testTag("subcategory_chip_none_${category.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isNoneSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = categoryAccentText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = noneLabel,
                            fontSize = 12.5.sp,
                            fontWeight = if (isNoneSelected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = bilingualFontFamily(noneLabel, OutfitFontFamily),
                            color = if (isNoneSelected) categoryAccentText else textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Subcategory capsule pills (matching pills are highlighted cleanly when searching)
        itemsIndexed(subcategories, key = { _, sub -> sub.id }) { index, sub ->
            val isSubSelected = isCategorySelected && selectedSubcategoryName.equals(sub.name, ignoreCase = true)
            val isSearchMatch = sub.id in matchingSubcategoryIds
            val bulletColor = if (isSubSelected || isSearchMatch) {
                categoryAccent
            } else {
                CategorySelectionSheetStyle.subcategoryBulletColor(index, isDark)
            }
            val subLabel = sub.getDisplayName(language)
            val pillBg = when {
                isSubSelected -> selectedPillBg
                isSearchMatch -> matchedPillBg
                else -> neutralPillBg
            }
            val pillBorderWidth = when {
                isSubSelected -> 1.4.dp
                isSearchMatch -> 1.3.dp
                else -> 1.dp
            }
            val pillBorderColor = when {
                isSubSelected -> selectedPillBorder
                isSearchMatch -> matchedPillBorder
                else -> neutralPillBorder
            }

            Surface(
                onClick = { onSelectSubcategory(sub.name) },
                shape = CircleShape,
                color = pillBg,
                border = BorderStroke(
                    width = pillBorderWidth,
                    color = pillBorderColor
                ),
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .testTag("subcategory_chip_${sub.name}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(CategorySelectionSheetStyle.SUBCATEGORY_BULLET_SIZE)
                            .clip(CircleShape)
                            .background(bulletColor)
                    )
                    Text(
                        text = subLabel,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSubSelected || isSearchMatch) FontWeight.Bold else FontWeight.Medium,
                        fontFamily = bilingualFontFamily(subLabel, OutfitFontFamily),
                        color = if (isSubSelected || isSearchMatch) categoryAccentText else textPrimary,
                        maxLines = 1
                    )
                    if (isSubSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = categoryAccentText,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Keep "None" available after matched subcategory pills if user searched directly for a subcategory
        if (prioritizeMatchingSubcategories) {
            item(key = "none_trailing") {
                val noneLabel = if (isBn) "কোনোটি না" else "None"
                Surface(
                    onClick = { onSelectSubcategory("") },
                    shape = CircleShape,
                    color = if (isNoneSelected) selectedPillBg else neutralPillBg,
                    border = BorderStroke(
                        width = if (isNoneSelected) 1.4.dp else 1.dp,
                        color = if (isNoneSelected) selectedPillBorder else neutralPillBorder
                    ),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .testTag("subcategory_chip_none_${category.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isNoneSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = categoryAccentText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = noneLabel,
                            fontSize = 12.5.sp,
                            fontWeight = if (isNoneSelected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = bilingualFontFamily(noneLabel, OutfitFontFamily),
                            color = if (isNoneSelected) categoryAccentText else textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

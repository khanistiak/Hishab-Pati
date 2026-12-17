package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CompactSwitch
import com.example.ui.components.bentoCardDepth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.SubcategoryEntity
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.components.CategoryIcon
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.deduplicateIconKeys
import com.example.ui.components.getIconForName
import com.example.ui.components.isSameCategoryIcon
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.util.AppStrings
import androidx.compose.ui.zIndex
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.ui.util.DragDropListState
import com.example.ui.util.SixDotDragHandle
import com.example.ui.util.reorderableContainerDrag
import com.example.ui.util.rememberDragDropListState
import com.example.ui.screens.transaction.CategorySelectionSheetStyle
import com.example.ui.screens.transaction.DisableSheetForceDark
import com.example.ui.screens.transaction.SheetHeaderCircleActionButton

import com.example.data.local.CategorySortType
import com.example.data.local.loadCategorySortType
import com.example.data.local.saveCategorySortType
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import kotlin.math.roundToInt


private val BUILT_IN_CATEGORY_IDS = setOf(
    // Standard default categories
    "cat_food_dining", "cat_shopping", "cat_transport", "cat_rent", "cat_health_medical",
    "cat_entertainment", "cat_personal_care", "cat_groceries", "cat_travel", "cat_family",
    "cat_debt_repayment", "cat_other_expenses", "cat_salary", "cat_bonus", "cat_business",
    "cat_gifts_received", "cat_other_income", "cat_wallet_transfer", "cat_bank_transfer",
    "cat_other_transfer",
    // Previous built-ins for compatibility
    "cat_bike", "cat_essentials", "cat_eating_out", "cat_family_transfer", "cat_health",
    "cat_inayaa", "cat_special_occasion", "cat_education", "cat_financial", "cat_misc",
    "cat_transfer_fee", "cat_payable_debt_interest", "cat_lend_money",
    "cat_receivable_debt_interest", "cat_adjustment", "cat_internal_transfer",
    "cat_freelance", "cat_interest", "cat_fdr", "cat_provident", "cat_loan_rcv",
    "cat_money_rcv", "cat_other_inc"
)

private fun deduplicateHexColors(hexList: List<String>): List<String> {
    val seenHex = mutableSetOf<String>()
    val seenArgb = mutableSetOf<Int>()
    val result = mutableListOf<String>()
    for (raw in hexList) {
        val trimmed = raw.trim().uppercase()
        val normalized = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        if (!seenHex.add(normalized)) continue
        val argb = runCatching { android.graphics.Color.parseColor(normalized) }.getOrNull() ?: continue
        if (seenArgb.add(argb)) {
            result.add(normalized)
        }
    }
    return result
}

internal val CATEGORY_COLOR_PALETTE = deduplicateHexColors(
    listOf(
        // Reds & Roses
        "#FF4D4D", "#DC2626", "#F43F5E", "#FB7185", "#E91E63", "#E2136E",
        // Magentas, Purples & Indigos
        "#D946EF", "#9C27B0", "#8B3392", "#8B5CF6", "#673AB7", "#4F46E5",
        // Blues & Cyans
        "#6366F1", "#3F51B5", "#2563EB", "#2196F3", "#0284C7", "#38BDF8",
        // Sky, Teal & Emerald
        "#03A9F4", "#06B6D4", "#00BCD4", "#009688", "#0D9488", "#059669",
        // Greens & Limes
        "#10B981", "#16A34A", "#4CAF50", "#84CC16", "#8BC34A", "#CDDC39",
        // Yellows, Golds & Oranges
        "#FFEB3B", "#FFC107", "#F59E0B", "#D97706", "#FF9800", "#F26522",
        // Terracotta, Earth & Neutrals
        "#FF5722", "#795548", "#9E9E9E", "#607D8B", "#475569", "#212121"
    )
)

private val COLOR_PALETTE_30 = CATEGORY_COLOR_PALETTE

// Six distinct, balanced default colors across the spectrum for the inline unified picker
private val STABLE_6_PREVIEW_COLORS = listOf("#FF4D4D", "#4F46E5", "#10B981", "#F59E0B", "#E91E63", "#0284C7")

internal val CATEGORY_ICON_CATALOG = deduplicateIconKeys(
    listOf(
        "restaurant", "shopping_bag", "directions_car", "home", "payments", "medical_services",
        "movie", "face", "shopping_cart", "flight", "family_restroom", "receipt_long",
        "category", "savings", "trending_up", "card_giftcard", "account_balance_wallet", "account_balance",
        "credit_card", "swap_horiz", "groups", "percent", "pets", "fitness_center",
        "local_cafe", "wifi", "phone_android", "flatware", "fastfood", "local_gas_station",
        "local_parking", "directions_bus", "local_taxi", "cottage", "electric_bolt", "water_drop",
        "checkroom", "devices", "weekend", "palette", "child_care", "local_laundry_service",
        "healing", "business_center", "flight_takeoff", "hotel", "beach_access", "menu_book",
        "school", "receipt", "sports_esports", "music_note", "apps", "stroller",
        "star", "update", "pie_chart", "directions_walk", "monetization_on", "directions_bike",
        "bike", "local_pizza", "favorite", "person", "storefront", "laptop_mac",
        "subscriptions", "spa", "build", "security", "volunteer_activism", "diamond",
        "local_pharmacy", "lunch_dining", "delivery_dining", "work", "handshake", "lightbulb",
        "local_atm", "eco", "bakery_dining", "icecream", "local_bar", "ramen_dining",
        "cake", "directions_subway", "train", "local_shipping", "car_repair", "luggage",
        "hiking", "camera_alt", "headphones", "tv", "theater_comedy", "sports_soccer",
        "self_improvement", "content_cut", "cleaning_services", "chair", "yard", "watch",
        "calculate", "currency_exchange", "real_estate_agent", "mosque", "local_hospital", "medication"
    )
)

private val ICON_CATALOG_80 = CATEGORY_ICON_CATALOG

// Six varied default icons across core categories for the inline unified picker
private val STABLE_6_PREVIEW_ICONS = listOf(
    "restaurant", "shopping_bag", "directions_car", "home", "payments", "medical_services"
)

@Composable
fun CategoriesScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val categories by viewModel.categories.collectAsState()
    val subcategories by viewModel.subcategories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBangla = language == AppLanguage.BANGLA

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val navScopeKey = viewModel.rememberNavigationScopeKey(
        screenOverride = com.example.ui.SubScreen.CATEGORIES_MANAGEMENT
    )
    // Navigation sub-state
    var isEditOrAddMode by remember { mutableStateOf(false) }
    var categoryToEdit by remember { mutableStateOf<CategoryEntity?>(null) }

    // List mode tab: 0 = Expense, 1 = Income, 2 = Transfer
    var selectedTab by androidx.compose.runtime.saveable.rememberSaveable(navScopeKey) { mutableIntStateOf(0) }
    val categorySortTypes by viewModel.categorySortTypes.collectAsState()
    val sortType = categorySortTypes[selectedTab] ?: CategorySortType.DEFAULT
    var showSortMenu by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }

    val lazyListState = viewModel.rememberScreenLazyListState(
        subKey = "tab_$selectedTab",
        screenOverride = com.example.ui.SubScreen.CATEGORIES_MANAGEMENT
    )

    BackHandler {
        if (isEditOrAddMode) {
            isEditOrAddMode = false
            categoryToEdit = null
        } else {
            viewModel.closeSubScreen()
        }
    }

    if (isEditOrAddMode) {
        val editScrollState = viewModel.rememberScreenScrollState(
            subKey = "edit_${categoryToEdit?.id ?: "new"}",
            screenOverride = com.example.ui.SubScreen.CATEGORIES_MANAGEMENT
        )
        AddEditCategoryPanel(
            categoryToEdit = categoryToEdit,
            initialTypeIndex = selectedTab,
            language = language,
            isDark = isDark,
            allSubcategories = subcategories,
            enableSubcategories = extendedSettings.enableSubcategories,
            scrollState = editScrollState,
            onBack = {
                isEditOrAddMode = false
                categoryToEdit = null
            },
            onSave = { name, nameBn, isIncome, isTransfer, isActive, iconName, colorHex, newSubnames ->
                if (categoryToEdit == null) {
                    viewModel.addCategory(
                        name = name,
                        nameBn = nameBn,
                        isIncome = isIncome,
                        isTransfer = isTransfer,
                        isActive = isActive,
                        iconName = iconName,
                        colorHex = colorHex,
                        initialSubcategories = newSubnames
                    )
                } else {
                    val updated = categoryToEdit!!.copy(
                        name = name,
                        nameBn = nameBn.ifBlank { categoryToEdit!!.nameBn },
                        isIncome = isIncome,
                        isTransfer = isTransfer,
                        isActive = isActive,
                        iconName = iconName,
                        colorHex = colorHex
                    )
                    viewModel.updateCategory(updated)
                    if (newSubnames.isNotEmpty()) {
                        newSubnames.forEach { subName ->
                            viewModel.addSubcategory(categoryToEdit!!.id, subName, "")
                        }
                    }
                }
                isEditOrAddMode = false
                categoryToEdit = null
            },
            onAddSubcategory = { catId, subName ->
                viewModel.addSubcategory(catId, subName, "")
            },
            onDeleteSubcategory = { subId ->
                viewModel.deleteSubcategory(subId)
            },
            onDeleteCategory = { catId ->
                viewModel.deleteCategory(catId)
                isEditOrAddMode = false
                categoryToEdit = null
            }
        )
    } else {
        val expenseCount = categories.count { !it.isIncome && !it.isTransfer }
        val incomeCount = categories.count { it.isIncome && !it.isTransfer }
        val transferCount = categories.count { it.isTransfer }

        val activeList = remember(categories, selectedTab, sortType, transactions) {
            com.example.ui.util.CategoryOrderingUtil.sortCategories(
                categories = categories,
                tabIndex = selectedTab,
                sortType = sortType,
                transactions = transactions,
                activeOnly = false
            )
        }

        var localList by remember(selectedTab) { mutableStateOf(activeList) }
        var expectedOrderIds by remember(selectedTab) { mutableStateOf<List<String>?>(null) }
        val haptic = LocalHapticFeedback.current
        val hapticsEnabled = com.example.ui.util.LocalHapticsEnabled.current

        val dragDropState = rememberDragDropListState(
            lazyListState = lazyListState,
            indexOffset = 0,
            onMove = { fromIndex, toIndex ->
                if (fromIndex in localList.indices && toIndex in localList.indices && fromIndex != toIndex) {
                    val list = localList.toMutableList()
                    val item = list.removeAt(fromIndex)
                    list.add(toIndex, item)
                    localList = list
                    if (hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            },
            onDragEnd = {
                val committed = localList
                expectedOrderIds = committed.map { it.id }
                viewModel.updateCategoriesOrder(committed)
            },
            onDragCancel = {
                expectedOrderIds = null
                localList = activeList
            },
            keyProvider = { idx ->
                if (idx in localList.indices) localList[idx].id else idx
            },
            liveReorder = true
        )

        LaunchedEffect(activeList) {
            if (!dragDropState.isDragging) {
                val pendingIds = expectedOrderIds
                val activeIds = activeList.map { it.id }
                if (pendingIds == null || activeIds == pendingIds || activeIds.toSet() != pendingIds.toSet()) {
                    expectedOrderIds = null
                    localList = activeList
                }
            }
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header Row: Back button, Title "Categories", Sort button, Add button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Circular Back Button
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) Color(0xFF262B3D) else Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(42.dp),
                        onClick = { viewModel.closeSubScreen() }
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

                    Spacer(modifier = Modifier.width(16.dp))

                    Text(
                        text = if (isBangla) "ক্যাটাগরি" else "Categories",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    // Sort menu button
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) Color(0xFF262B3D) else Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("categories_sort_button"),
                            onClick = { showSortMenu = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Sort,
                                    contentDescription = "Sort Categories",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            modifier = Modifier.background(if (isDark) Color(0xFF1E2230) else Color.White)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = if (isBangla) "ডিফল্ট ক্রম" else "Default order",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isBangla) "বিল্ট-ইন ক্রম" else "The built-in order",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                trailingIcon = {
                                    if (sortType == CategorySortType.DEFAULT) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    expectedOrderIds = null
                                    viewModel.saveCategorySortType(selectedTab, CategorySortType.DEFAULT)
                                    showSortMenu = false
                                }
                            )

                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = if (isBangla) "কাস্টম ক্রম" else "Custom order",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isBangla) "হ্যান্ডেল ধরে সাজানো" else "Custom reordered positions",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                trailingIcon = {
                                    if (sortType == CategorySortType.CUSTOM) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    expectedOrderIds = null
                                    viewModel.saveCategorySortType(selectedTab, CategorySortType.CUSTOM)
                                    showSortMenu = false
                                }
                            )

                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = if (isBangla) "সবচেয়ে বেশি ব্যবহৃত" else "Most used first",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isBangla) "ব্যবহারের ফ্রিকোয়েন্সি অনুযায়ী" else "Sorted by how often you use them",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                trailingIcon = {
                                    if (sortType == CategorySortType.MOST_USED) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    expectedOrderIds = null
                                    viewModel.saveCategorySortType(selectedTab, CategorySortType.MOST_USED)
                                    showSortMenu = false
                                }
                            )

                            HorizontalDivider(
                                color = if (isDark) Color(0x22FFFFFF) else Color(0x15000000),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )

                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = if (isBangla) "ডিফল্ট পুনরুদ্ধার করুন" else "Restore defaults",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    showSortMenu = false
                                    showRestoreDialog = true
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Circular + Add button
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) Color(0xFF262B3D) else Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("add_category_header_button"),
                        onClick = {
                            categoryToEdit = null
                            isEditOrAddMode = true
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "New Category",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Segmented Tabs Pill Bar: Expense · N | Income · N | Transfer · N
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (isDark) Color(0xFF1E293B).copy(alpha = 0.92f) else Color(0xFFE6ECF4),
                    border = BorderStroke(
                        1.dp,
                        if (isDark) Color.White.copy(alpha = 0.10f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isExp = selectedTab == 0
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isExp) ExpenseRed else Color.Transparent,
                            shadowElevation = if (isExp) 2.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            onClick = { selectedTab = 0 }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isBangla) "খরচ · $expenseCount" else "Expense · $expenseCount",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isExp) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = if (isExp) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.70f)
                                    )
                                )
                            }
                        }

                        val isInc = selectedTab == 1
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isInc) IncomeGreen else Color.Transparent,
                            shadowElevation = if (isInc) 2.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            onClick = { selectedTab = 1 }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isBangla) "আয় · $incomeCount" else "Income · $incomeCount",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isInc) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = if (isInc) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.70f)
                                    )
                                )
                            }
                        }

                        val isTrf = selectedTab == 2
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isTrf) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shadowElevation = if (isTrf) 2.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            onClick = { selectedTab = 2 }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isBangla) "ট্রান্সফার · $transferCount" else "Transfer · $transferCount",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isTrf) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = if (isTrf) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.70f)
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Custom Order Drag Notice Banner
                if (sortType != CategorySortType.MOST_USED) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SixDotDragHandle(
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp, 20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isBangla) "সাজাতে লং প্রেস করে ড্র্যাগ করুন" else "Long press and drag to reorder",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }

                // Category List Card
                val listCardShape = RoundedCornerShape(24.dp)
                Surface(
                    shape = listCardShape,
                    color = if (isDark) Color(0xFF1E2230) else Color.White,
                    shadowElevation = 0.dp,
                    border = BentoCardDefaults.borderStroke(isDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .bentoCardDepth(shape = listCardShape, isDarkTheme = isDark)
                ) {
                    if (localList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isBangla) "কোন ক্যাটাগরি পাওয়া যায়নি। + চাপুন" else "No categories found. Tap + to add.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        val draggedCategory = remember(dragDropState.isDragging, dragDropState.draggedItemId, localList) {
                            if (dragDropState.isDragging) {
                                localList.firstOrNull { it.id == dragDropState.draggedItemId }
                            } else {
                                null
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .reorderableContainerDrag(
                                    state = dragDropState,
                                    listSize = localList.size,
                                    enabled = localList.size > 1,
                                    onLongPressFeedback = {
                                        if (hapticsEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                    }
                                )
                        ) {
                            LazyColumn(
                                state = lazyListState,
                                userScrollEnabled = !dragDropState.isDragging,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("categories_lazy_column"),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                itemsIndexed(localList, key = { _, cat -> cat.id }) { index, cat ->
                                    val isBuiltIn = cat.id in BUILT_IN_CATEGORY_IDS || !cat.id.startsWith("cat_")
                                    val isBeingDragged = dragDropState.isDragging && dragDropState.draggedItemId == cat.id
                                    val nextIsBeingDragged = dragDropState.isDragging &&
                                        index + 1 <= localList.lastIndex &&
                                        dragDropState.draggedItemId == localList[index + 1].id

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (!isBeingDragged) {
                                                    Modifier.animateItem()
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        if (isBeingDragged) {
                                            // Exact-height insertion drop target placeholder inside the list slot
                                            val dropText = if (isBangla) "এখানে ড্রপ করুন" else "Drop category here"
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                // Invisible row preserves exact slot height across all font scales
                                                Box(modifier = Modifier.graphicsLayer { alpha = 0f }) {
                                                    CategoryListItemRow(
                                                        category = cat,
                                                        language = language,
                                                        isBuiltIn = isBuiltIn,
                                                        isDark = isDark,
                                                        index = index,
                                                        isDraggingAny = true,
                                                        isBeingDragged = true,
                                                        onClick = {}
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.10f),
                                                    border = BorderStroke(
                                                        width = 1.5.dp,
                                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                                    ),
                                                    modifier = Modifier
                                                        .matchParentSize()
                                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                                        .testTag("category_drop_target_indicator")
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.fillMaxSize()
                                                    ) {
                                                        Text(
                                                            text = dropText,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontFamily = bilingualFontFamily(dropText, OutfitFontFamily),
                                                                color = MaterialTheme.colorScheme.primary,
                                                                fontWeight = FontWeight.SemiBold,
                                                                fontSize = 12.sp
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            CategoryListItemRow(
                                                category = cat,
                                                language = language,
                                                isBuiltIn = isBuiltIn,
                                                isDark = isDark,
                                                index = index,
                                                isDraggingAny = dragDropState.isDragging,
                                                isBeingDragged = false,
                                                onClick = {
                                                    if (!dragDropState.isDragging) {
                                                        categoryToEdit = cat
                                                        isEditOrAddMode = true
                                                    }
                                                }
                                            )
                                        }

                                        if (!isBeingDragged && !nextIsBeingDragged && index < localList.lastIndex) {
                                            HorizontalDivider(
                                                color = if (isDark) Color(0x15FFFFFF) else Color(0x0C000000),
                                                thickness = 1.dp,
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Dedicated elevated floating card overlay — never clipped or disposed during auto-scroll
                            if (draggedCategory != null) {
                                val draggedIsBuiltIn = draggedCategory.id in BUILT_IN_CATEGORY_IDS ||
                                    !draggedCategory.id.startsWith("cat_")
                                val draggedIdx = dragDropState.currentIndex.coerceIn(0, localList.lastIndex)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isDark) Color(0xFF252A3D) else Color.White,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    shadowElevation = 10.dp,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .offset {
                                            IntOffset(0, dragDropState.floatingOverlayTopPx.roundToInt())
                                        }
                                        .graphicsLayer {
                                            scaleX = 1.015f
                                            scaleY = 1.015f
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                        .zIndex(20f)
                                        .testTag("dragged_category_floating_overlay")
                                ) {
                                    CategoryListItemRow(
                                        category = draggedCategory,
                                        language = language,
                                        isBuiltIn = draggedIsBuiltIn,
                                        isDark = isDark,
                                        index = draggedIdx,
                                        isDraggingAny = true,
                                        isBeingDragged = true,
                                        onClick = {}
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Restore Defaults Confirmation Dialog
        if (showRestoreDialog) {
            AlertDialog(
                onDismissRequest = { showRestoreDialog = false },
                containerColor = if (isDark) Color(0xFF1E2230) else Color.White,
                title = {
                    Text(
                        text = if (isBangla) "ডিফল্ট ক্যাটাগরি পুনরুদ্ধার করবেন?" else "Restore Default Categories?",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = if (isBangla)
                            "এটি ক্যাটাগরিগুলোকে প্রমিত ডিফল্ট ক্রমে ফিরিয়ে আনবে। আপনার বিদ্যমান লেনদেন অক্ষত থাকবে।"
                        else
                            "This will reset categories to the standard built-in defaults. Your existing transactions will remain safe.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            expectedOrderIds = null
                            viewModel.restoreDefaultCategories()
                            showRestoreDialog = false
                        },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    brush = LocalPrimaryCtaGradient.current,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (isBangla) "পুনরুদ্ধার করুন" else "Restore", color = Color.White)
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRestoreDialog = false }) {
                        Text(if (isBangla) "বাতিল" else "Cancel", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            )
        }
    }
}

/**
 * Single Row in the Category List Screen.
 * Requirements:
 * - Start dragging only after a long press on a category row; normal taps open edit category.
 * - Visually attached to finger without jumps or flickering (matching Customize Home).
 * - Preserves theme-aware colors, icons, and text in both light and dark mode.
 * - Right-aligned drag handle with haptic feedback and primary tint when active.
 */
@Composable
private fun CategoryListItemRow(
    category: CategoryEntity,
    language: AppLanguage,
    isBuiltIn: Boolean,
    isDark: Boolean,
    index: Int,
    isDraggingAny: Boolean,
    isBeingDragged: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isBangla = language == AppLanguage.BANGLA
    val displayName = category.getDisplayName(language)
    val subtitle = if (isBuiltIn) {
        if (isBangla) "বিল্ট-ইন" else "Built-in"
    } else {
        if (isBangla) "আপনার ক্যাটাগরি" else "Your category"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = !isDraggingAny, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Category Icon Badge
        CategoryIcon(
            iconName = category.iconName,
            colorHex = category.colorHex,
            size = 44.dp
        )

        Spacer(modifier = Modifier.width(14.dp))

        // Name & Subtitle
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = displayName,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = bilingualFontFamily(displayName, OutfitFontFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = bilingualFontFamily(subtitle, OutfitFontFamily),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Right-aligned Six-Dot Drag Handle (⠿) — visual cue; container handles uninterrupted long-press drag
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isBeingDragged) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent,
            modifier = Modifier
                .size(48.dp)
                .testTag("drag_handle_$index")
        ) {
            Box(contentAlignment = Alignment.Center) {
                SixDotDragHandle(
                    tint = if (isBeingDragged) {
                        MaterialTheme.colorScheme.primary
                    } else if (isDark) {
                        Color(0xFFA0AEC0)
                    } else {
                        Color(0xFF64748B)
                    }
                )
            }
        }
    }
}

/**
 * Add / Edit Category Panel.
 * Requirements:
 * - Reduced back-arrow button size while maintaining effortless tap target.
 * - Category icon displayed in a compact colored box on the left, with name and type on the right.
 * - Removed excessive blank space.
 * - "Category name" label placed outside and above the input box; editable name inside.
 * - 5 varied colors in compact preview row; stable deterministic selection; "Show all" dedicated bottom sheet.
 * - 5 varied icons in compact preview row; "Show all" dedicated bottom sheet in scrollable grid.
 * - Color and icon bottom sheets are completely independent.
 * - Preserves category editing, validation, subcategory management, and saving behavior.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCategoryPanel(
    categoryToEdit: CategoryEntity?,
    initialTypeIndex: Int,
    language: AppLanguage,
    isDark: Boolean,
    allSubcategories: List<SubcategoryEntity>,
    onBack: () -> Unit,
    onSave: (
        name: String,
        nameBn: String,
        isIncome: Boolean,
        isTransfer: Boolean,
        isActive: Boolean,
        iconName: String,
        colorHex: String,
        newSubnames: List<String>
    ) -> Unit,
    onAddSubcategory: (categoryId: String, name: String) -> Unit,
    onDeleteSubcategory: (subId: String) -> Unit,
    onDeleteCategory: ((String) -> Unit)? = null,
    enableSubcategories: Boolean = true,
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState()
) {
    BackHandler(onBack = onBack)
    val isBangla = language == AppLanguage.BANGLA
    val isEditing = categoryToEdit != null
    var showDeleteCategoryDialog by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf(categoryToEdit?.name ?: "") }
    var nameBn by remember { mutableStateOf(categoryToEdit?.nameBn ?: "") }

    // Type selection: 0 = Income, 1 = Expense, 2 = Transfer
    var selectedTypeIndex by remember {
        mutableIntStateOf(
            when {
                categoryToEdit?.isTransfer == true -> 2
                categoryToEdit?.isIncome == true -> 0
                categoryToEdit != null -> 1
                initialTypeIndex == 1 -> 0
                initialTypeIndex == 2 -> 2
                else -> 1
            }
        )
    }

    var isActive by remember { mutableStateOf(categoryToEdit?.isActive ?: true) }
    var selectedColor by remember { mutableStateOf(categoryToEdit?.colorHex ?: "#FF4D4D") }
    var selectedIcon by remember { mutableStateOf(categoryToEdit?.iconName ?: "restaurant") }

    // Unified bottom sheet for color and icon selection
    var showIconColorBottomSheet by remember { mutableStateOf(false) }

    // Subcategories for this category if editing
    val existingSubs = remember(categoryToEdit, allSubcategories) {
        if (categoryToEdit != null) {
            allSubcategories.filter { it.categoryId == categoryToEdit.id }
        } else {
            emptyList()
        }
    }
    var pendingSubcategories by remember { mutableStateOf<List<String>>(emptyList()) }
    var newSubcategoryInput by remember { mutableStateOf("") }

    val parsedColor = try {
        Color(android.graphics.Color.parseColor(selectedColor))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    val typeSubtitle = when (selectedTypeIndex) {
        0 -> if (isBangla) "আয়ের ক্যাটাগরি" else "Income Category"
        2 -> if (isBangla) "ট্রান্সফার ক্যাটাগরি" else "Transfer Category"
        else -> if (isBangla) "খরচের ক্যাটাগরি" else "Expense Category"
    }

    // Stable 6-color circular preview: always contains selectedColor with zero duplicates
    val previewColors = remember(selectedColor) {
        val normSelected = selectedColor.trim().uppercase()
        val stableNorm = STABLE_6_PREVIEW_COLORS.map { it.uppercase() }
        if (stableNorm.contains(normSelected)) {
            STABLE_6_PREVIEW_COLORS
        } else {
            deduplicateHexColors(STABLE_6_PREVIEW_COLORS.take(5) + normSelected)
        }
    }

    // Stable 6-icon circular preview: always contains selectedIcon with zero duplicates
    val previewIcons = remember(selectedIcon) {
        if (STABLE_6_PREVIEW_ICONS.any { isSameCategoryIcon(selectedIcon, it) }) {
            STABLE_6_PREVIEW_ICONS
        } else {
            deduplicateIconKeys(STABLE_6_PREVIEW_ICONS.take(5) + selectedIcon)
        }
    }

    val glassLayout = rememberScrollAwareGlassLayout(
        scrollState = scrollState,
        defaultHeaderHeight = 56.dp,
        extraTopGap = 6.dp,
        bottomNavClearance = 16.dp
    )

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                color = if (isDark) Color(0xFF161922) else Color(0xFFF8FAFC),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                val canSave = name.isNotBlank()
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val allSubsToSave = if (!enableSubcategories) {
                                emptyList()
                            } else if (categoryToEdit == null) {
                                if (newSubcategoryInput.isNotBlank()) {
                                    pendingSubcategories + newSubcategoryInput.trim()
                                } else {
                                    pendingSubcategories
                                }
                            } else {
                                if (newSubcategoryInput.isNotBlank()) {
                                    listOf(newSubcategoryInput.trim())
                                } else {
                                    emptyList()
                                }
                            }
                            onSave(
                                name.trim(),
                                nameBn.trim(),
                                selectedTypeIndex == 0,
                                selectedTypeIndex == 2,
                                isActive,
                                selectedIcon,
                                selectedColor,
                                allSubsToSave
                            )
                        }
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        disabledContainerColor = if (isDark) Color(0xFF262B3D) else Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_category_button")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (canSave) {
                                    Modifier.background(
                                        brush = LocalPrimaryCtaGradient.current,
                                        shape = RoundedCornerShape(24.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isEditing) {
                                if (isBangla) "ক্যাটাগরি সংরক্ষণ করুন" else "Save category"
                            } else {
                                if (isBangla) "ক্যাটাগরি তৈরি করুন" else "Create category"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .recordFrostedBackdrop(
                        backdropState = glassLayout.backdropState,
                        contentLayer = glassLayout.contentGraphicsLayer
                    )
                    .verticalScroll(scrollState)
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = glassLayout.contentPadding.calculateTopPadding(),
                        bottom = 12.dp
                    )
            ) {
                // Compact Category Preview Box:
            // Compact colored box on the left, category name and type on the right, no excessive blank space
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) Color(0xFF1E2230) else Color.White,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, if (isDark) Color(0x22FFFFFF) else Color(0x15000000)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { showIconColorBottomSheet = true }
                    .testTag("category_preview_icon_color_trigger")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Compact circular icon preview on the left
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(parsedColor.copy(alpha = 0.22f), parsedColor.copy(alpha = 0.10f))
                                )
                            )
                            .border(1.5.dp, parsedColor.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getIconForName(selectedIcon),
                            contentDescription = null,
                            tint = parsedColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    // Category name and type on the right
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (name.isBlank()) (if (isBangla) "ক্যাটাগরির নাম" else "Category Name") else name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = typeSubtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Segmented Type Selector: Income | Expense | Transfer
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isDark) Color(0xFF1E293B).copy(alpha = 0.92f) else Color(0xFFE6ECF4),
                border = BorderStroke(
                    1.dp,
                    if (isDark) Color.White.copy(alpha = 0.10f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                ) {
                    val tabWidth = maxWidth / 3f
                    val clampedTabIndex = selectedTypeIndex.coerceIn(0, 2)
                    val indicatorOffsetX by animateDpAsState(
                        targetValue = tabWidth * clampedTabIndex.toFloat(),
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "new_category_type_sliding_pill_offset"
                    )
                    val pillShape = RoundedCornerShape(20.dp)
                    val activePillBg by animateColorAsState(
                        targetValue = when (clampedTabIndex) {
                            0 -> IncomeGreen
                            1 -> ExpenseRed
                            else -> MaterialTheme.colorScheme.primary
                        },
                        animationSpec = tween(durationMillis = 220),
                        label = "new_category_type_sliding_pill_color"
                    )
                    val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.70f)

                    // Single shared sliding capsule pill underlay behind the 3 tabs
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(indicatorOffsetX.roundToPx(), 0) }
                            .width(tabWidth)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .background(activePillBg)
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Income Tab
                        val isInc = selectedTypeIndex == 0
                        val incomeTint by animateColorAsState(
                            targetValue = if (isInc) Color.White else inactiveColor,
                            animationSpec = tween(durationMillis = 220),
                            label = "new_category_income_tab_tint"
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(pillShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { selectedTypeIndex = 0 }
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = incomeTint,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isBangla) "আয়" else "Income",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isInc) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = incomeTint
                                )
                            )
                        }

                        // Expense Tab
                        val isExp = selectedTypeIndex == 1
                        val expenseTint by animateColorAsState(
                            targetValue = if (isExp) Color.White else inactiveColor,
                            animationSpec = tween(durationMillis = 220),
                            label = "new_category_expense_tab_tint"
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(pillShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { selectedTypeIndex = 1 }
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = null,
                                tint = expenseTint,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isBangla) "খরচ" else "Expense",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isExp) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = expenseTint
                                )
                            )
                        }

                        // Transfer Tab
                        val isTrf = selectedTypeIndex == 2
                        val transferTint by animateColorAsState(
                            targetValue = if (isTrf) MaterialTheme.colorScheme.onPrimary else inactiveColor,
                            animationSpec = tween(durationMillis = 220),
                            label = "new_category_transfer_tab_tint"
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(pillShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { selectedTypeIndex = 2 }
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = transferTint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isBangla) "ট্রান্সফার" else "Transfer",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isTrf) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = transferTint
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // "Category name" Label placed outside and above the input box
            Text(
                text = if (isBangla) "ক্যাটাগরির নাম" else "Category name",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
            )

            // Editable Category Name Input Box
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = {
                    Text(
                        text = if (isBangla) "যেমনঃ মুদি বাজার, জিম, রেস্তোরাঁ" else "E.g. Groceries, Gym, Dining",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = if (isDark) Color(0x33FFFFFF) else Color(0x20000000),
                    focusedContainerColor = if (isDark) Color(0xFF1E2230) else Color.White,
                    unfocusedContainerColor = if (isDark) Color(0xFF1E2230) else Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("category_name_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Active Category Card with Switch
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isDark) Color(0xFF1E2230) else Color.White,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, if (isDark) Color(0x22FFFFFF) else Color(0x15000000)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBangla) "সক্রিয় ক্যাটাগরি" else "Active category",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isBangla) "নতুন লেনদেনের জন্য উপলব্ধ" else "Available for new transactions",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }

                    CompactSwitch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Unified Icon & Accent Color Header with single "Show all" action
            val iconColorTitle = AppStrings.t("pick_icon_color_title", language)
            val showAllLabel = if (isBangla) "সব দেখুন" else "Show all"
            val accentLabel = AppStrings.t("accent_color_label", language)
            val chooseIconLabel = AppStrings.t("choose_icon_label", language)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = iconColorTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = bilingualFontFamily(iconColorTitle, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
                Text(
                    text = showAllLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = bilingualFontFamily(showAllLabel, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showIconColorBottomSheet = true }
                        .padding(vertical = 4.dp, horizontal = 6.dp)
                        .testTag("show_all_icon_color_btn")
                )
            }

            // Unified Icon & Accent Color Inline Card (circular color swatches + circular icon options)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (isDark) Color(0xFF1E2230) else Color.White,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, if (isDark) Color(0x22FFFFFF) else Color(0x15000000)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("unified_icon_color_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = accentLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bilingualFontFamily(accentLabel, OutfitFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        previewColors.forEach { hex ->
                            val isSelected = selectedColor.equals(hex, ignoreCase = true)
                            val col = parseCategoryHexColor(hex, fallback = MaterialTheme.colorScheme.primary)
                            val checkTint = if (col.luminance() > 0.65f) Color(0xFF0F172A) else Color.White

                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { selectedColor = hex }
                                    .testTag("inline_color_swatch_$hex"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .border(2.5.dp, col, CircleShape)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(if (isSelected) 30.dp else 34.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(
                                            width = 1.dp,
                                            color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = checkTint,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = if (isDark) Color(0x18FFFFFF) else Color(0x0E000000),
                        thickness = 1.dp
                    )

                    Text(
                        text = chooseIconLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bilingualFontFamily(chooseIconLabel, OutfitFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        previewIcons.forEach { iconKey ->
                            val isSelected = isSameCategoryIcon(selectedIcon, iconKey)

                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) {
                                            parsedColor.copy(alpha = if (isDark) 0.24f else 0.14f)
                                        } else {
                                            if (isDark) Color(0xFF252A3D) else Color(0xFFF4F6FA)
                                        }
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) {
                                            parsedColor
                                        } else {
                                            if (isDark) Color(0x1CFFFFFF) else Color(0x10000000)
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable { selectedIcon = iconKey }
                                    .testTag("inline_icon_option_$iconKey"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = getIconForName(iconKey),
                                    contentDescription = iconKey,
                                    tint = if (isSelected) {
                                        parsedColor
                                    } else {
                                        if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
                                    },
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Subcategories Management Section (both New Category and Edit Category)
            if (enableSubcategories) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isBangla) "সাব-ক্যাটাগরি" else "Subcategories",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground
                ),
                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) Color(0xFF1E2230) else Color.White,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, if (isDark) Color(0x22FFFFFF) else Color(0x15000000)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isEditing && categoryToEdit != null) {
                        // Existing category subcategories
                        if (existingSubs.isEmpty()) {
                            Text(
                                text = if (isBangla) "কোন সাব-ক্যাটাগরি নেই" else "No subcategories yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            existingSubs.forEach { sub ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isDark) Color(0xFF262B3D) else Color(0xFFF1F5F9))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = sub.getDisplayName(language),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    IconButton(
                                        onClick = { onDeleteSubcategory(sub.id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // New category pending subcategories
                        if (pendingSubcategories.isEmpty()) {
                            Text(
                                text = if (isBangla) "কোন সাব-ক্যাটাগরি নেই" else "No subcategories yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            pendingSubcategories.forEachIndexed { index, subName ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isDark) Color(0xFF262B3D) else Color(0xFFF1F5F9))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = subName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    IconButton(
                                        onClick = {
                                            pendingSubcategories = pendingSubcategories.filterIndexed { i, _ -> i != index }
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Add new subcategory field
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newSubcategoryInput,
                            onValueChange = { newSubcategoryInput = it },
                            placeholder = {
                                Text(
                                    text = if (isBangla) "নতুন সাব-ক্যাটাগরি" else "New subcategory name",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = if (isDark) Color(0x33FFFFFF) else Color(0x20000000),
                                focusedContainerColor = if (isDark) Color(0xFF222638) else Color(0xFFF8FAFC),
                                unfocusedContainerColor = if (isDark) Color(0xFF222638) else Color(0xFFF8FAFC)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("new_subcategory_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val canAddSub = newSubcategoryInput.isNotBlank()
                        Button(
                            onClick = {
                                if (newSubcategoryInput.isNotBlank()) {
                                    val trimmed = newSubcategoryInput.trim()
                                    if (isEditing && categoryToEdit != null) {
                                        onAddSubcategory(categoryToEdit.id, trimmed)
                                    } else {
                                        pendingSubcategories = pendingSubcategories + trimmed
                                    }
                                    newSubcategoryInput = ""
                                }
                            },
                            enabled = canAddSub,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                disabledContainerColor = if (isDark) Color(0xFF262B3D) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_subcategory_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .then(
                                        if (canAddSub) {
                                            Modifier.background(
                                                brush = LocalPrimaryCtaGradient.current,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (isBangla) "যোগ করুন" else "Add", color = Color.White)
                            }
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(24.dp))
            }

            // Fixed Frosted/Liquid Glass Top Header Bar
            ScrollAwareFixedHeader(
                layoutState = glassLayout,
                testTag = "new_category_fixed_header"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Reduced back-arrow button size (36dp visual) with effortless touch area
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBack)
                            .testTag("category_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) Color(0xFF262B3D) else Color.White,
                            shadowElevation = 1.5.dp,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = if (isEditing) {
                            if (isBangla) "ক্যাটাগরি সম্পাদনা" else "Edit category"
                        } else {
                            if (isBangla) "নতুন ক্যাটাগরি" else "New category"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    if (isEditing && categoryToEdit != null && onDeleteCategory != null) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { showDeleteCategoryDialog = true }
                                .testTag("delete_category_top_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Category",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Unified Icon & Accent Color Picker Modal Bottom Sheet
        if (showIconColorBottomSheet) {
            CategoryIconColorPickerSheet(
                selectedIcon = selectedIcon,
                selectedColorHex = selectedColor,
                categoryTitlePreview = name.ifBlank {
                    if (isBangla) "ক্যাটাগরির নাম" else "Category Name"
                },
                language = language,
                onSelectIcon = { selectedIcon = it },
                onSelectColorHex = { selectedColor = it },
                onDismiss = { showIconColorBottomSheet = false }
            )
        }

        // Delete Confirmation Dialog for Edit Panel
        if (showDeleteCategoryDialog && categoryToEdit != null) {
            AlertDialog(
                onDismissRequest = { showDeleteCategoryDialog = false },
                containerColor = if (isDark) Color(0xFF1E2230) else Color.White,
                title = {
                    Text(
                        text = if (isBangla) "ক্যাটাগরি মুছবেন?" else "Delete Category?",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = if (isBangla)
                            "আপনি কি নিশ্চিত যে \"${categoryToEdit.getDisplayName(language)}\" ক্যাটাগরিটি মুছে ফেলতে চান?"
                        else
                            "Are you sure you want to delete \"${categoryToEdit.getDisplayName(language)}\"?",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteCategoryDialog = false
                            onDeleteCategory?.invoke(categoryToEdit.id)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(if (isBangla) "মুছুন" else "Delete", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteCategoryDialog = false }) {
                        Text(if (isBangla) "বাতিল" else "Cancel", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            )
        }
    }
}

private fun parseCategoryHexColor(hex: String, fallback: Color = Color(0xFF4F46E5)): Color {
    return try {
        val clean = if (hex.startsWith("#")) hex else "#$hex"
        Color(android.graphics.Color.parseColor(clean))
    } catch (_: Exception) {
        fallback
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryIconColorPickerSheet(
    selectedIcon: String,
    selectedColorHex: String,
    categoryTitlePreview: String,
    language: AppLanguage,
    onSelectIcon: (String) -> Unit,
    onSelectColorHex: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val themePrimary = MaterialTheme.colorScheme.primary
    val sheetBg = if (isDark) Color(0xFF131426) else Color(0xFFFDFDFF)
    val cardBg = if (isDark) Color(0xFF1C1E35) else Color(0xFFF4F5FB)
    val borderCol = if (isDark) Color.White.copy(alpha = 0.08f) else themePrimary.copy(alpha = 0.14f)
    val accentColor = parseCategoryHexColor(selectedColorHex)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        DisableSheetForceDark()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Preview Header
            val sheetTitle = AppStrings.t("pick_icon_color_title", language)
            val accentColorLabel = AppStrings.t("accent_color_label", language)
            val chooseIconLabel = AppStrings.t("choose_icon_label", language)
            val doneLabel = AppStrings.t("done_label", language)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(accentColor.copy(alpha = 0.24f), accentColor.copy(alpha = 0.10f))
                                )
                            )
                            .border(1.5.dp, accentColor.copy(alpha = 0.50f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getIconForName(selectedIcon),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sheetTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = bilingualFontFamily(sheetTitle, OutfitFontFamily),
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (categoryTitlePreview.isNotBlank()) {
                            Text(
                                text = categoryTitlePreview,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(categoryTitlePreview, OutfitFontFamily)
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("icon_picker_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = AppStrings.t("close", language),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Top Box: Deduplicated Circular Accent Color Palette
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = accentColorLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(accentColorLabel, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 176.dp)
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(CATEGORY_COLOR_PALETTE, key = { it }) { hex ->
                            val swatch = parseCategoryHexColor(hex)
                            val isSelected = selectedColorHex.equals(hex, ignoreCase = true)
                            val checkTint = if (swatch.luminance() > 0.65f) Color(0xFF0F172A) else Color.White

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable { onSelectColorHex(hex) }
                                        .testTag("color_swatch_$hex"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .border(2.5.dp, swatch, CircleShape)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(if (isSelected) 30.dp else 36.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = 1.dp,
                                                color = if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.08f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = checkTint,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Box: Deduplicated Circular Icon Grid with live accent color highlight
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = chooseIconLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(chooseIconLabel, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 276.dp)
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(CATEGORY_ICON_CATALOG, key = { it }) { iconKey ->
                            val isSelected = isSameCategoryIcon(selectedIcon, iconKey)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) accentColor.copy(alpha = if (isDark) 0.26f else 0.16f)
                                            else if (isDark) Color.White.copy(alpha = 0.05f)
                                            else Color.White
                                        )
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) accentColor else borderCol,
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectIcon(iconKey) }
                                        .testTag("category_icon_option_$iconKey"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getIconForName(iconKey),
                                        contentDescription = iconKey,
                                        tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Done Confirmation Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(LocalPrimaryCtaGradient.current)
                    .clickable { onDismiss() }
                    .testTag("icon_picker_done_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = doneLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(doneLabel, OutfitFontFamily),
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
            }
        }
    }
}


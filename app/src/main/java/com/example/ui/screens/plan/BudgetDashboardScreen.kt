package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import com.example.ui.components.FlatEditorialIconBadge
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.ui.BudgetDetailsArgs
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.budgetWarningPulse
import com.example.ui.components.getIconForName
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberMotionEnabled
import com.example.ui.components.rememberOneTimeAnimatedProgress
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.theme.CardBackgroundDark
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class BudgetFilterOption(val label: String) {
    ALL("All"),
    ON_TRACK("On Track"),
    NEAR_LIMIT("Near Limit"),
    EXCEEDED("Exceeded"),
    NO_LIMIT("No Limit")
}

enum class BudgetSortOption(val label: String) {
    SPENT_DESC("Highest Spent"),
    SPENT_ASC("Lowest Spent"),
    PERCENT_DESC("Highest % Used"),
    REMAINING_ASC("Lowest Remaining"),
    NAME_ASC("Name (A–Z)")
}

data class CategoryBudgetUiModel(
    val budget: BudgetEntity?,
    val categoryName: String,
    val subcategoryName: String = "",
    val displayName: String = categoryName,
    val categoryIcon: String,
    val categoryColorHex: String,
    val limit: Double,
    val spent: Double,
    val remaining: Double,
    val percentage: Float,
    val transactionCount: Int,
    val recentTransactions: List<TransactionEntity>,
    val isOverBudget: Boolean,
    val isNearLimit: Boolean,
    val hasDefinedBudget: Boolean,
    val isSubcategory: Boolean = false,
    val dateRangeLabel: String = "",
    val daysRemaining: Int? = null,
    val hasCustomEndDate: Boolean = false,
    val totalDays: Int = 30,
    val isUpcoming: Boolean = false
) {
    val uniqueKey: String
        get() = when {
            budget != null && (budget.isManual || budget.parsedCategories().size > 1 || budget.parsedSubcategoryPairs().size > 1) ->
                "id::${budget.id}"
            subcategoryName.isNotBlank() -> "$categoryName::$subcategoryName"
            else -> categoryName
        }
}

private val BudgetRoyalIndigo = Color(0xFF4F46E5)
private val BudgetElectricViolet = Color(0xFF7C3AED)
private val BudgetAmber = Color(0xFFF59E0B)
private val BudgetCoralRose = Color(0xFFF43F5E)

@Composable
fun BudgetDashboardScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val budgets by viewModel.budgets.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val pinnedBudgetKeys by viewModel.pinnedBudgetKeys.collectAsState()
    val categorySortTypes by viewModel.categorySortTypes.collectAsState()
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()

    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val enableSubcategories = extendedSettings.enableSubcategories
    val billingCycleStartDay = extendedSettings.effectiveBillingCycleStartDay
    val billingCycleDurationDays = extendedSettings.effectiveBillingCycleDurationDays
    val billingCycleEndDay = extendedSettings.effectiveBillingCycleEndDay

    val (activeCycleYear, activeCycleMonth) = remember(currentSubScreen, billingCycleStartDay) {
        FinancialIntegrityValidator.resolveActiveBillingCycleAnchor(billingCycleStartDay)
    }
    val todayYear = activeCycleYear
    val todayMonth = activeCycleMonth

    var selectedYear by remember { mutableIntStateOf(activeCycleYear) }
    var selectedMonth by remember { mutableIntStateOf(activeCycleMonth) }
    LaunchedEffect(currentSubScreen, billingCycleStartDay) {
        if (currentSubScreen == SubScreen.BUDGET_DASHBOARD) {
            val (nowYear, nowMonth) = FinancialIntegrityValidator.resolveActiveBillingCycleAnchor(billingCycleStartDay)
            selectedYear = nowYear
            selectedMonth = nowMonth
        }
    }
    var showZeroSpendCategories by remember { mutableStateOf(false) }
    var showUnbudgetedCategories by remember { mutableStateOf(false) }

    val selectedMonthKey = remember(selectedYear, selectedMonth) {
        FinancialIntegrityValidator.formatYearMonthKey(selectedYear, selectedMonth)
    }

    val selectedCyclePeriod = remember(
        selectedYear,
        selectedMonth,
        billingCycleStartDay,
        billingCycleDurationDays,
        billingCycleEndDay
    ) {
        FinancialIntegrityValidator.getBillingCyclePeriod(
            anchorYear = selectedYear,
            anchorMonthZeroBased = selectedMonth,
            billingCycleStartDay = billingCycleStartDay,
            cycleDurationDays = billingCycleDurationDays,
            cycleEndDay = billingCycleEndDay
        )
    }

    val selectedMonthLabel = remember(selectedYear, selectedMonth, selectedCyclePeriod, language, isBn) {
        if (selectedCyclePeriod.isCustom) {
            FinancialIntegrityValidator.formatBillingCycleRange(
                period = selectedCyclePeriod,
                isBangla = isBn,
                includeYear = false
            )
        } else {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, selectedYear)
                set(Calendar.MONTH, selectedMonth)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            DateFormatter.localizeText(SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(cal.time), language)
        }
    }

    val daysRemainingInMonth = remember(selectedCyclePeriod) {
        FinancialIntegrityValidator.daysRemainingInBillingCycle(selectedCyclePeriod)
    }

    val monthExpenses = remember(
        transactions,
        selectedYear,
        selectedMonth,
        billingCycleStartDay,
        billingCycleDurationDays,
        billingCycleEndDay
    ) {
        transactions.filter { tx ->
            FinancialIntegrityValidator.isInBillingCycle(
                timestamp = tx.timestamp,
                anchorYear = selectedYear,
                anchorMonthZeroBased = selectedMonth,
                billingCycleStartDay = billingCycleStartDay,
                cycleDurationDays = billingCycleDurationDays,
                cycleEndDay = billingCycleEndDay
            ) && FinancialIntegrityValidator.isEligibleExpense(tx)
        }
    }

    val totalMonthSpent = remember(monthExpenses) {
        monthExpenses.sumOf { it.amount }
    }

    val monthBudgets = remember(budgets, selectedMonthKey) {
        FinancialIntegrityValidator.resolveBudgetsForMonth(budgets, selectedMonthKey)
    }

    val explicitOverallBudget = remember(monthBudgets) {
        monthBudgets.firstOrNull { it.isOverall && it.monthYear == selectedMonthKey }
            ?: monthBudgets.firstOrNull { it.isOverall }
    }

    val categoryBudgetsOnly = remember(monthBudgets) {
        monthBudgets.filter { !it.isOverall && !it.categoryName.equals("Overall", ignoreCase = true) }
    }

    val activeCategoryBudgets = remember(categoryBudgetsOnly) {
        categoryBudgetsOnly.filter { it.monthlyLimit > 0.0 }
    }

    val summedCategoryLimits = remember(activeCategoryBudgets, selectedMonthKey) {
        FinancialIntegrityValidator.computeTotalMonthlyBudget(activeCategoryBudgets, selectedMonthKey)
    }

    val totalBudgetLimit = remember(explicitOverallBudget, summedCategoryLimits) {
        if (explicitOverallBudget != null && explicitOverallBudget.monthlyLimit > 0.0) {
            explicitOverallBudget.monthlyLimit
        } else {
            summedCategoryLimits
        }
    }

    val isViewingHistoricalCycle = selectedYear != todayYear || selectedMonth != todayMonth

    val budgetWindowsById = remember(
        activeCategoryBudgets,
        selectedYear,
        selectedMonth,
        billingCycleStartDay,
        billingCycleDurationDays,
        billingCycleEndDay,
        isViewingHistoricalCycle
    ) {
        activeCategoryBudgets.associate { b ->
            b.id to FinancialIntegrityValidator.resolveBudgetDateWindow(
                budget = b,
                fallbackAnchorYear = selectedYear,
                fallbackAnchorMonthZeroBased = selectedMonth,
                fallbackBillingCycleStartDay = billingCycleStartDay,
                useFallbackCycleWhenNoCustomEnd = isViewingHistoricalCycle,
                fallbackBillingCycleDurationDays = billingCycleDurationDays,
                fallbackBillingCycleEndDay = billingCycleEndDay
            )
        }
    }

    val eligibleExpensesAll = remember(transactions) {
        transactions.filter { FinancialIntegrityValidator.isEligibleExpense(it) }
    }

    // Separate Budgeted vs Unbudgeted Math:
    // Calculate Budgeted Spent strictly from active tracked budgets within their own date windows
    // so unbudgeted spend never falsely marks an on-track budget as overspent.
    val budgetedSpent = remember(monthExpenses, eligibleExpensesAll, activeCategoryBudgets, budgetWindowsById) {
        if (activeCategoryBudgets.isNotEmpty()) {
            val matchedIds = HashSet<String>()
            var sum = 0.0
            activeCategoryBudgets.forEach { b ->
                val window = budgetWindowsById[b.id]
                val pool = if (window != null) eligibleExpensesAll else monthExpenses
                pool.forEach { tx ->
                    if ((window == null || FinancialIntegrityValidator.isInBudgetDateWindow(tx.timestamp, window)) &&
                        FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, b) &&
                        matchedIds.add(tx.id)
                    ) {
                        sum += tx.amount
                    }
                }
            }
            sum
        } else {
            monthExpenses.sumOf { it.amount }
        }
    }

    val unbudgetedSpent = remember(totalMonthSpent, monthExpenses, activeCategoryBudgets, budgetWindowsById) {
        if (activeCategoryBudgets.isNotEmpty()) {
            monthExpenses.filter { tx ->
                activeCategoryBudgets.none { b ->
                    val window = budgetWindowsById[b.id]
                    (window == null || FinancialIntegrityValidator.isInBudgetDateWindow(tx.timestamp, window)) &&
                        FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, b)
                }
            }.sumOf { it.amount }
        } else {
            0.0
        }
    }

    val todayDayStartMillis = remember(currentSubScreen) {
        FinancialIntegrityValidator.normalizeDayStartMillis(System.currentTimeMillis())
    }

    val activeBudgetModels = remember(
        activeCategoryBudgets,
        categories,
        eligibleExpensesAll,
        budgetWindowsById,
        todayDayStartMillis,
        isBn,
        language,
        pinnedBudgetKeys,
        enableSubcategories
    ) {
        val catMap = categories.associateBy { it.name.trim().lowercase(Locale.ENGLISH) }
        activeCategoryBudgets
            .map { b ->
                val window = budgetWindowsById[b.id]
                val cat = catMap[b.categoryName.trim().lowercase(Locale.ENGLISH)]
                val matchingTxs = eligibleExpensesAll.filter { tx ->
                    (window == null || FinancialIntegrityValidator.isInBudgetDateWindow(tx.timestamp, window)) &&
                        FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, b)
                }
                val spent = matchingTxs.sumOf { it.amount }
                val limit = b.monthlyLimit.coerceAtLeast(0.0)
                val remaining = limit - spent
                val pct = if (limit > 0.0) ((spent / limit) * 100.0).toFloat() else 0f
                val catDisplay = cat?.getDisplayName(language) ?: b.categoryName
                val singleSubPair = b.parsedSubcategoryPairs().singleOrNull()
                val resolvedSubName = b.subcategoryName.trim().ifBlank { singleSubPair?.second.orEmpty() }
                val disp = when {
                    b.name.isNotBlank() && !b.name.equals(b.categoryName, ignoreCase = true) -> b.name
                    enableSubcategories && resolvedSubName.isNotBlank() -> "$catDisplay • $resolvedSubName"
                    else -> catDisplay
                }
                val rangeLabel = window?.let {
                    FinancialIntegrityValidator.formatBudgetDateWindowRange(
                        window = it,
                        isBangla = isBn,
                        includeYear = it.startYear != it.endYear
                    )
                }.orEmpty()
                val remDays = window?.let {
                    FinancialIntegrityValidator.daysRemainingInBudgetWindow(it)
                }
                val isUpcoming = window != null && todayDayStartMillis < window.startMillis
                CategoryBudgetUiModel(
                    budget = b,
                    categoryName = b.categoryName,
                    subcategoryName = if (enableSubcategories) resolvedSubName else "",
                    displayName = disp,
                    categoryIcon = cat?.iconName?.ifBlank { null } ?: b.iconName.ifBlank { "category" },
                    categoryColorHex = cat?.colorHex?.ifBlank { null } ?: b.colorHex.ifBlank { "#4F46E5" },
                    limit = limit,
                    spent = spent,
                    remaining = remaining,
                    percentage = pct,
                    transactionCount = matchingTxs.size,
                    recentTransactions = matchingTxs.take(5),
                    isOverBudget = spent > limit,
                    isNearLimit = pct >= 80f && spent <= limit,
                    hasDefinedBudget = true,
                    isSubcategory = enableSubcategories && resolvedSubName.isNotBlank(),
                    dateRangeLabel = rangeLabel,
                    daysRemaining = remDays,
                    hasCustomEndDate = window?.hasCustomEndDate == true,
                    totalDays = window?.totalDays ?: 30,
                    isUpcoming = isUpcoming
                )
            }
            .sortedWith(
                compareByDescending<CategoryBudgetUiModel> { pinnedBudgetKeys.contains(it.uniqueKey) }
                    .thenByDescending { it.percentage }
                    .thenByDescending { it.spent }
            )
    }

    val unbudgetedModels = remember(activeCategoryBudgets, categories, monthExpenses, language, categorySortTypes, transactions) {
        // Only mark a parent category as fully budgeted when a non-manual budget covers the whole parent
        // (i.e. no subcategoryName and no subcategory filter pairs restricting that category).
        val fullyBudgetedCatNames = activeCategoryBudgets
            .filter { !it.isManual && it.subcategoryName.isBlank() }
            .flatMap { b ->
                val subFilteredCats = b.parsedSubcategoryPairs()
                    .map { it.first.trim().lowercase(Locale.ENGLISH) }
                    .toSet()
                val coveredCats = b.parsedCategories().ifEmpty { listOf(b.categoryName) }
                coveredCats
                    .map { it.trim().lowercase(Locale.ENGLISH) }
                    .filter { it.isNotEmpty() && !subFilteredCats.contains(it) }
            }
            .toSet()

        val unbudgetedExpenses = monthExpenses.filter { tx ->
            activeCategoryBudgets.none { b ->
                FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, b)
            }
        }
        val unbudgetedByCatKey = unbudgetedExpenses.groupBy { it.category.trim().lowercase(Locale.ENGLISH) }

        val expenseCategories = com.example.ui.util.CategoryOrderingUtil.sortCategoriesForType(
            categories = categories,
            type = com.example.data.model.TransactionType.EXPENSE,
            sortTypes = categorySortTypes,
            transactions = transactions,
            activeOnly = true
        )
        val knownNames = expenseCategories.map { it.name.trim().lowercase(Locale.ENGLISH) }.toSet()

        val fromDefinedCategories = expenseCategories
            .mapNotNull { cat ->
                val catKey = cat.name.trim().lowercase(Locale.ENGLISH)
                val matchingTxs = unbudgetedByCatKey[catKey].orEmpty()
                if (fullyBudgetedCatNames.contains(catKey) && matchingTxs.isEmpty()) {
                    return@mapNotNull null
                }
                val spent = matchingTxs.sumOf { it.amount }
                CategoryBudgetUiModel(
                    budget = null,
                    categoryName = cat.name,
                    subcategoryName = "",
                    displayName = cat.getDisplayName(language),
                    categoryIcon = cat.iconName.ifBlank { "category" },
                    categoryColorHex = cat.colorHex.ifBlank { "#64748B" },
                    limit = 0.0,
                    spent = spent,
                    remaining = -spent,
                    percentage = 0f,
                    transactionCount = matchingTxs.size,
                    recentTransactions = matchingTxs.take(5),
                    isOverBudget = false,
                    isNearLimit = false,
                    hasDefinedBudget = false,
                    isSubcategory = false
                )
            }

        val extraTxCategories = unbudgetedExpenses
            .map { it.category.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.ENGLISH) }
            .filter { name ->
                val key = name.lowercase(Locale.ENGLISH)
                !knownNames.contains(key) && !name.equals("Overall", ignoreCase = true)
            }
            .map { catName ->
                val matchingTxs = unbudgetedByCatKey[catName.lowercase(Locale.ENGLISH)].orEmpty()
                val spent = matchingTxs.sumOf { it.amount }
                val matchedCat = categories.firstOrNull { it.name.trim().equals(catName.trim(), ignoreCase = true) }
                CategoryBudgetUiModel(
                    budget = null,
                    categoryName = catName,
                    subcategoryName = "",
                    displayName = matchedCat?.getDisplayName(language) ?: catName,
                    categoryIcon = matchedCat?.iconName?.ifBlank { null } ?: "category",
                    categoryColorHex = matchedCat?.colorHex?.ifBlank { null } ?: "#64748B",
                    limit = 0.0,
                    spent = spent,
                    remaining = -spent,
                    percentage = 0f,
                    transactionCount = matchingTxs.size,
                    recentTransactions = matchingTxs.take(5),
                    isOverBudget = false,
                    isNearLimit = false,
                    hasDefinedBudget = false,
                    isSubcategory = false
                )
            }

        fromDefinedCategories + extraTxCategories
    }

    val unbudgetedWithSpend = remember(unbudgetedModels) {
        unbudgetedModels.filter { it.spent > 0.001 }.sortedByDescending { it.spent }
    }
    val unbudgetedZeroSpend = remember(unbudgetedModels) {
        unbudgetedModels.filter { it.spent <= 0.001 }
    }

    val isRoyalIndigoTheme = com.example.ui.theme.LocalThemeColorOption.current == com.example.data.model.ThemeColorOption.ROYAL_INDIGO ||
        com.example.ui.theme.LocalThemeColorOption.current == com.example.data.model.ThemeColorOption.INDIGO_NIGHT
    val themePrimary = if (isRoyalIndigoTheme) BudgetRoyalIndigo else MaterialTheme.colorScheme.primary
    val themeSecondary = if (isRoyalIndigoTheme) BudgetElectricViolet else MaterialTheme.colorScheme.secondary
    val themePrimaryDarkText = if (isRoyalIndigoTheme) {
        Color(0xFFC7D2FE)
    } else {
        androidx.compose.ui.graphics.lerp(themePrimary, Color.White, 0.38f)
    }
    val cardColor = BentoCardDefaults.containerColor(isDark)
    val cardBorderColor = BentoCardDefaults.borderColor(isDark)
    val listState = viewModel.rememberScreenLazyListState(
        subKey = "budget_dashboard_list",
        screenOverride = SubScreen.BUDGET_DASHBOARD
    )
    val progressPlayedMap = remember(selectedMonthKey) { HashMap<String, Boolean>() }
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 60.dp,
        extraTopGap = 4.dp,
        bottomNavClearance = 96.dp
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("budget_dashboard_screen")
    ) {
        LazyColumn(
            state = listState,
            contentPadding = scrollLayout.contentPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                )
        ) {
            // 1. Compact Period Selector Bar (< Month Year > + Current Month pill)
            item(key = "budget_period_bar") {
                val isCurrentCalendarMonth = selectedYear == todayYear && selectedMonth == todayMonth
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TranslucentCard(
                        cornerRadius = 999.dp,
                        isDarkTheme = isDark
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(36.dp)
                                .padding(horizontal = 4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (selectedMonth == 0) {
                                            selectedMonth = 11
                                            selectedYear -= 1
                                        } else {
                                            selectedMonth -= 1
                                        }
                                    }
                                    .testTag("budget_prev_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChevronLeft,
                                    contentDescription = AppStrings.t("previous_month", language),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            Text(
                                text = selectedMonthLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (selectedMonth == 11) {
                                            selectedMonth = 0
                                            selectedYear += 1
                                        } else {
                                            selectedMonth += 1
                                        }
                                    }
                                    .testTag("budget_next_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = AppStrings.t("next_month", language),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    TranslucentCard(
                        cornerRadius = 999.dp,
                        border = if (isCurrentCalendarMonth) {
                            BorderStroke(1.dp, themePrimary.copy(alpha = 0.45f))
                        } else {
                            null
                        },
                        isDarkTheme = isDark,
                        modifier = Modifier.testTag("budget_current_month_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isCurrentCalendarMonth) {
                                        themePrimary.copy(alpha = if (isDark) 0.24f else 0.12f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable {
                                    selectedYear = todayYear
                                    selectedMonth = todayMonth
                                }
                                .padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = AppStrings.t("current_month", language),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                color = if (isCurrentCalendarMonth) {
                                    if (isDark) themePrimaryDarkText else themePrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // 2. Overall Monthly Budget Hero Bento Card (with Separate Budgeted vs Unbudgeted Math)
            item(key = "overall_budget_hero_card") {
                OverallBudgetHeroCard(
                    budgetedSpent = budgetedSpent,
                    unbudgetedSpent = unbudgetedSpent,
                    totalBudgetLimit = totalBudgetLimit,
                    hasCategoryBudgets = activeCategoryBudgets.isNotEmpty(),
                    daysRemaining = daysRemainingInMonth,
                    currencySymbol = currencySymbol,
                    language = language,
                    isDark = isDark,
                    progressKey = "budget_dash_overall_$selectedMonthKey",
                    progressPlayedMap = progressPlayedMap,
                    onEditOverallBudget = {
                        viewModel.openAddBudget(
                            budget = explicitOverallBudget,
                            defaultIsOverall = true,
                            defaultMonthKey = selectedMonthKey
                        )
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // 2b. Interactive Sunburst Chart (Synced with Budgeted Spent & Royal Indigo Accents)
            item(key = "budget_sunburst_chart") {
                BudgetSunburstCard(
                    activeBudgetModels = activeBudgetModels,
                    unbudgetedWithSpend = unbudgetedWithSpend,
                    monthExpenses = monthExpenses,
                    totalMonthSpent = totalMonthSpent,
                    totalBudgetLimit = totalBudgetLimit,
                    currencySymbol = currencySymbol,
                    language = language,
                    cardColor = cardColor,
                    borderColor = cardBorderColor,
                    budgetedSpent = budgetedSpent,
                    enableSubcategories = enableSubcategories,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // 3. Section 1: Active Budgets (2-Column Bento Grid + Pin/Star Support)
            item(key = "active_budgets_header") {
                val countText = if (isBn) {
                    CurrencyFormatter.convertToBanglaDigits(activeBudgetModels.size.toString())
                } else {
                    activeBudgetModels.size.toString()
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${AppStrings.t("active_budgets", language)} ($countText)",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                    Text(
                        text = AppStrings.t("tap_to_view", language),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f),
                            fontSize = 11.5.sp
                        )
                    )
                }
            }

            if (activeBudgetModels.isEmpty()) {
                item(key = "no_active_budgets_card") {
                    TranslucentCard(
                        cornerRadius = BentoCardDefaults.CornerRadius,
                        isDarkTheme = isDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            FlatEditorialIconBadge(
                                icon = Icons.Default.PieChart,
                                tint = themePrimary,
                                size = 46.dp,
                                iconSize = 24.dp,
                                isDark = isDark
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = AppStrings.t("no_budget_set", language),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = AppStrings.t("monthly_budget_desc", language),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(themePrimary, themeSecondary)
                                        )
                                    )
                                    .clickable {
                                        viewModel.openAddBudget(
                                            budget = null,
                                            defaultMonthKey = selectedMonthKey
                                        )
                                    }
                                    .padding(horizontal = 18.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = "+ ${AppStrings.t("set_budget", language)}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            } else {
                // Crisp 2-Column Bento Card Grid
                val chunkedActive = activeBudgetModels.chunked(2)
                items(
                    items = chunkedActive,
                    key = { row -> "grid_row_${row.joinToString("_") { it.uniqueKey }}" }
                ) { rowModels ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowModels.forEach { model ->
                            ActiveBudgetBentoTile(
                                model = model,
                                isPinned = pinnedBudgetKeys.contains(model.uniqueKey),
                                currencySymbol = currencySymbol,
                                language = language,
                                isDark = isDark,
                                progressKey = "budget_dash_${selectedMonthKey}_${model.uniqueKey}",
                                progressPlayedMap = progressPlayedMap,
                                onTogglePin = { viewModel.togglePinnedBudget(model.uniqueKey) },
                                onCardClick = {
                                    // Push BudgetDetailsScreen onto back stack (never reset or switch bottom tab!)
                                    viewModel.openBudgetDetails(
                                        BudgetDetailsArgs(
                                            budgetId = model.budget?.id,
                                            categoryName = model.categoryName,
                                            subcategoryName = model.subcategoryName,
                                            year = todayYear,
                                            month = todayMonth,
                                            iconName = model.categoryIcon,
                                            colorHex = model.categoryColorHex
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowModels.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // 4. Section 2: Unbudgeted Categories (N)
            if (unbudgetedWithSpend.isNotEmpty() || unbudgetedZeroSpend.isNotEmpty()) {
                item(key = "unbudgeted_categories_header") {
                    val unbudgetedCountText = if (isBn) {
                        CurrencyFormatter.convertToBanglaDigits(unbudgetedWithSpend.size.toString())
                    } else {
                        unbudgetedWithSpend.size.toString()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showUnbudgetedCategories = !showUnbudgetedCategories }
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("toggle_unbudgeted_categories"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${AppStrings.t("unbudgeted_categories", language)} ($unbudgetedCountText)",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            )
                            Icon(
                                imageVector = if (showUnbudgetedCategories) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showUnbudgetedCategories) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (unbudgetedSpent > 0.001) {
                            Text(
                                text = CurrencyFormatter.format(unbudgetedSpent, currencySymbol, language = language),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                if (showUnbudgetedCategories) {
                    items(unbudgetedWithSpend, key = { "unbudgeted_${it.uniqueKey}" }) { model ->
                        UnbudgetedCategoryCard(
                            model = model,
                            currencySymbol = currencySymbol,
                            language = language,
                            isDark = isDark,
                            onCardClick = {
                                // Push BudgetDetailsScreen onto back stack so Back always returns cleanly to BudgetDashboard
                                viewModel.openBudgetDetails(
                                    BudgetDetailsArgs(
                                        budgetId = null,
                                        categoryName = model.categoryName,
                                        subcategoryName = model.subcategoryName,
                                        year = todayYear,
                                        month = todayMonth,
                                        iconName = model.categoryIcon,
                                        colorHex = model.categoryColorHex
                                    )
                                )
                            },
                            onSetLimit = {
                                viewModel.openAddBudget(
                                    budget = null,
                                    defaultCategory = model.categoryName,
                                    defaultMonthKey = selectedMonthKey
                                )
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    if (unbudgetedZeroSpend.isNotEmpty()) {
                        item(key = "zero_spend_toggle") {
                            val zeroCountText = if (isBn) {
                                CurrencyFormatter.convertToBanglaDigits(unbudgetedZeroSpend.size.toString())
                            } else {
                                unbudgetedZeroSpend.size.toString()
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                TranslucentCard(
                                    cornerRadius = BentoCardDefaults.CornerRadius,
                                    isDarkTheme = isDark,
                                    onClick = { showZeroSpendCategories = !showZeroSpendCategories },
                                    modifier = Modifier.testTag("toggle_zero_spend_categories")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (showZeroSpendCategories) {
                                                "${AppStrings.t("hide_zero_spend_categories", language)} ($zeroCountText)"
                                            } else {
                                                "${AppStrings.t("show_zero_spend_categories", language)} ($zeroCountText)"
                                            },
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (showZeroSpendCategories) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (showZeroSpendCategories) {
                            items(unbudgetedZeroSpend, key = { "zero_${it.uniqueKey}" }) { model ->
                                UnbudgetedCategoryCard(
                                    model = model,
                                    currencySymbol = currencySymbol,
                                    language = language,
                                    isDark = isDark,
                                    onCardClick = {
                                        viewModel.openAddBudget(
                                            budget = null,
                                            defaultCategory = model.categoryName,
                                            defaultMonthKey = selectedMonthKey
                                        )
                                    },
                                    onSetLimit = {
                                        viewModel.openAddBudget(
                                            budget = null,
                                            defaultCategory = model.categoryName,
                                            defaultMonthKey = selectedMonthKey
                                        )
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fixed scroll-aware frosted liquid-glass header (matches PlanScreen exactly)
        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "budget_dashboard_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) {
                        Color.White.copy(alpha = 0.08f)
                    } else {
                        Color.White.copy(alpha = 0.72f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f)
                    ),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .testTag("budget_dashboard_back_button"),
                    onClick = onBack
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = AppStrings.t("back", language),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.t("budget_dashboard", language),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = AppStrings.t("monthly_spending_vs_limit", language),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Bottom-right circular + FAB matching the Home screen's Liquid Glass quick-add FAB
        CompositionLocalProvider(
            com.example.ui.components.LocalFrostedBackdropState provides scrollLayout.backdropState
        ) {
            com.example.ui.components.LiquidGlassAddFab(
                onClick = {
                    viewModel.openAddBudget(
                        budget = null,
                        defaultMonthKey = selectedMonthKey
                    )
                },
                contentDescription = AppStrings.t("add_budget_btn", language),
                testTag = "add_budget_button",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun OverallBudgetHeroCard(
    budgetedSpent: Double,
    unbudgetedSpent: Double,
    totalBudgetLimit: Double,
    hasCategoryBudgets: Boolean,
    daysRemaining: Int,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    progressKey: String = "budget_dash_overall",
    progressPlayedMap: MutableMap<String, Boolean>? = null,
    onEditOverallBudget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BANGLA
    val isRoyalIndigoTheme = com.example.ui.theme.LocalThemeColorOption.current == com.example.data.model.ThemeColorOption.ROYAL_INDIGO ||
        com.example.ui.theme.LocalThemeColorOption.current == com.example.data.model.ThemeColorOption.INDIGO_NIGHT
    val themePrimary = if (isRoyalIndigoTheme) BudgetRoyalIndigo else MaterialTheme.colorScheme.primary
    val themeSecondary = if (isRoyalIndigoTheme) BudgetElectricViolet else MaterialTheme.colorScheme.secondary
    val themePrimaryDarkText = if (isRoyalIndigoTheme) {
        Color(0xFFC7D2FE)
    } else {
        androidx.compose.ui.graphics.lerp(themePrimary, Color.White, 0.38f)
    }
    val themeSecondaryDarkText = if (isRoyalIndigoTheme) {
        Color(0xFFDDD6FE)
    } else {
        androidx.compose.ui.graphics.lerp(themeSecondary, Color.White, 0.38f)
    }
    val hasLimit = totalBudgetLimit > 0.0
    val rawPct = if (hasLimit) (budgetedSpent / totalBudgetLimit) * 100.0 else 0.0
    val pctInt = rawPct.roundToInt()
    val progress = if (hasLimit) (budgetedSpent / totalBudgetLimit).toFloat().coerceIn(0f, 1f) else 0f
    val remaining = totalBudgetLimit - budgetedSpent
    val dailySafeSpend = if (hasLimit && remaining > 0.0 && daysRemaining > 0) {
        remaining / daysRemaining.toDouble()
    } else {
        0.0
    }

    val statusColor = when {
        !hasLimit -> themePrimary
        rawPct > 100.0 -> BudgetCoralRose
        rawPct >= 80.0 -> BudgetAmber
        else -> IncomeGreen
    }

    TranslucentCard(
        cornerRadius = BentoCardDefaults.CornerRadius,
        isDarkTheme = isDark,
        modifier = modifier
            .fillMaxWidth()
            .testTag("overall_budget_hero_card")
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasCategoryBudgets) {
                            AppStrings.t("budgeted_spent", language).uppercase(Locale.US)
                        } else {
                            AppStrings.t("total_spent", language).uppercase(Locale.US)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.85.sp,
                            fontSize = 10.5.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = CurrencyFormatter.format(budgetedSpent, currencySymbol, language = language),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (!hasLimit) {
                    Surface(
                        shape = CircleShape,
                        color = themePrimary.copy(alpha = if (isDark) 0.22f else 0.12f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onEditOverallBudget)
                            .testTag("set_overall_limit_pill")
                    ) {
                        Text(
                            text = AppStrings.t("set_overall_limit", language),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) themePrimaryDarkText else themePrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    val pctStr = if (isBn) {
                        CurrencyFormatter.convertToBanglaDigits(pctInt.toString())
                    } else {
                        pctInt.toString()
                    }
                    Surface(
                        shape = CircleShape,
                        color = statusColor.copy(alpha = 0.14f),
                        modifier = Modifier.budgetWarningPulse(
                            isWarning = rawPct >= 80.0,
                            triggerKey = pctInt
                        )
                    ) {
                        Text(
                            text = "$pctStr% ${AppStrings.t("used_suffix", language)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val animatedProgress = rememberOneTimeAnimatedProgress(
                targetProgress = progress,
                key = progressKey,
                playedRegistry = progressPlayedMap,
                durationMillis = 550
            )
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = statusColor,
                trackColor = statusColor.copy(alpha = 0.15f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.t("total_budget", language),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (hasLimit) {
                            CurrencyFormatter.format(totalBudgetLimit, currencySymbol, language = language)
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    val isOver = hasLimit && remaining < 0.0
                    Text(
                        text = if (isOver) {
                            AppStrings.t("over_label", language)
                        } else {
                            AppStrings.t("remaining_label", language)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when {
                            !hasLimit -> "—"
                            isOver -> CurrencyFormatter.format(-remaining, currencySymbol, language = language)
                            else -> "${CurrencyFormatter.format(remaining, currencySymbol, language = language)} ${AppStrings.t("left_suffix", language)}"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = when {
                                !hasLimit -> MaterialTheme.colorScheme.onSurface
                                isOver -> BudgetCoralRose
                                else -> IncomeGreen
                            }
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = AppStrings.t("daily_safe_spend", language),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (hasLimit) {
                            "${CurrencyFormatter.format(dailySafeSpend, currencySymbol, language = language)}${AppStrings.t("day_short", language)}"
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Secondary Separate Pill for Unbudgeted Spend (never corrupting Budgeted progress!)
            if (unbudgetedSpent > 0.001) {
                Spacer(modifier = Modifier.height(9.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isRoyalIndigoTheme) {
                        if (isDark) Color(0xFF161E34) else Color(0xFFF4F3FE)
                    } else {
                        themeSecondary.copy(alpha = if (isDark) 0.16f else 0.08f)
                    },
                    border = BorderStroke(
                        1.dp,
                        themeSecondary.copy(alpha = if (isDark) 0.30f else 0.18f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unbudgeted_spend_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = if (isDark) themeSecondaryDarkText else themeSecondary,
                                modifier = Modifier.size(13.5.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = AppStrings.t("unbudgeted_spend", language),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = CurrencyFormatter.format(unbudgetedSpent, currencySymbol, language = language),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) themeSecondaryDarkText else themeSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val daysText = if (daysRemaining > 0) {
                    val dStr = if (isBn) CurrencyFormatter.convertToBanglaDigits(daysRemaining.toString()) else daysRemaining.toString()
                    "$dStr ${AppStrings.t("days_left", language)}"
                } else {
                    AppStrings.t("period_ended", language)
                }
                Text(
                    text = daysText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.5.sp
                    )
                )

                Surface(
                    shape = CircleShape,
                    color = themePrimary.copy(alpha = if (isDark) 0.22f else 0.11f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onEditOverallBudget)
                        .testTag("edit_overall_budget_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = if (isDark) themePrimaryDarkText else themePrimary,
                            modifier = Modifier.size(12.5.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (hasLimit) {
                                AppStrings.t("edit_overall_budget", language)
                            } else {
                                AppStrings.t("set_overall_limit", language)
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) themePrimaryDarkText else themePrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveBudgetBentoTile(
    model: CategoryBudgetUiModel,
    isPinned: Boolean,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    progressKey: String = "budget_dash_${model.uniqueKey}",
    progressPlayedMap: MutableMap<String, Boolean>? = null,
    onTogglePin: () -> Unit,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BANGLA
    val isRoyalIndigoTheme = com.example.ui.theme.LocalThemeColorOption.current == com.example.data.model.ThemeColorOption.ROYAL_INDIGO ||
        com.example.ui.theme.LocalThemeColorOption.current == com.example.data.model.ThemeColorOption.INDIGO_NIGHT
    val themePrimary = if (isRoyalIndigoTheme) BudgetRoyalIndigo else MaterialTheme.colorScheme.primary
    val themeSecondary = if (isRoyalIndigoTheme) BudgetElectricViolet else MaterialTheme.colorScheme.secondary
    val categoryAccent = remember(model.categoryColorHex, themePrimary) {
        try {
            Color(android.graphics.Color.parseColor(model.categoryColorHex))
        } catch (_: Exception) {
            themePrimary
        }
    }

    // Semantic Progress Color: Emerald on-track, Amber >=80%, Coral Rose overspent
    val barColor = when {
        model.isOverBudget -> BudgetCoralRose
        model.percentage >= 80f -> BudgetAmber
        else -> IncomeGreen
    }
    val pctInt = model.percentage.roundToInt()
    val pctStr = if (isBn) CurrencyFormatter.convertToBanglaDigits(pctInt.toString()) else pctInt.toString()

    TranslucentCard(
        cornerRadius = BentoCardDefaults.CompactCornerRadius,
        border = if (isPinned) {
            BorderStroke(1.25.dp, themePrimary.copy(alpha = if (isDark) 0.55f else 0.35f))
        } else {
            null
        },
        isDarkTheme = isDark,
        onClick = onCardClick,
        modifier = modifier.testTag("budget_category_card_${model.uniqueKey}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Top Row: Squircle Category Icon + Star/Pin Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = categoryAccent.copy(alpha = if (isDark) 0.22f else 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = getIconForName(model.categoryIcon),
                            contentDescription = model.displayName,
                            tint = categoryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("pin_budget_${model.uniqueKey}")
                ) {
                    Icon(
                        imageVector = if (isPinned) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = AppStrings.t("pinned_badge", language),
                        tint = if (isPinned) BudgetAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Budget Name + optional Manual/Multi-category tag
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = model.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (model.budget?.isManual == true) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = themeSecondary.copy(alpha = if (isDark) 0.24f else 0.12f)
                    ) {
                        Text(
                            text = AppStrings.t("manual_badge_short", language),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) {
                                if (isRoyalIndigoTheme) Color(0xFFDDD6FE) else androidx.compose.ui.graphics.lerp(themeSecondary, Color.White, 0.38f)
                            } else {
                                themeSecondary
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Remaining / Overspent Callout
            val diffFormatted = CurrencyFormatter.format(abs(model.remaining), currencySymbol, language = language)
            Text(
                text = if (model.isOverBudget) {
                    "$diffFormatted ${AppStrings.t("overspent_suffix", language)}"
                } else {
                    "$diffFormatted ${AppStrings.t("remaining_suffix", language)}"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (model.isOverBudget) BudgetCoralRose else IncomeGreen,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.budgetWarningPulse(
                    isWarning = model.isOverBudget || model.isNearLimit,
                    triggerKey = "$diffFormatted|${model.isOverBudget}"
                )
            )

            if (model.dateRangeLabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                val remDays = model.daysRemaining
                val remLabel = when {
                    model.isUpcoming -> AppStrings.t("budget_upcoming_period", language)
                    remDays == null -> ""
                    remDays <= 0 -> AppStrings.t("period_ended", language)
                    else -> {
                        val dStr = if (isBn) CurrencyFormatter.convertToBanglaDigits(remDays.toString()) else remDays.toString()
                        val unit = AppStrings.t("days_short_left", language)
                        if (isBn) "$dStr $unit" else "$dStr$unit"
                    }
                }
                val metaLine = if (remLabel.isNotBlank()) "${model.dateRangeLabel} · $remLabel" else model.dateRangeLabel
                val metaColor = when {
                    remDays == 0 -> BudgetCoralRose.copy(alpha = 0.88f)
                    model.hasCustomEndDate -> if (isDark) Color(0xFFC7D2FE) else themePrimary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f)
                }
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(metaLine, OutfitFontFamily),
                        fontSize = 10.sp,
                        fontWeight = if (model.hasCustomEndDate || remDays == 0) FontWeight.SemiBold else FontWeight.Medium,
                        color = metaColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Color-Coded Progress Bar
            val animatedBarProgress = rememberOneTimeAnimatedProgress(
                targetProgress = (model.percentage / 100f).coerceIn(0f, 1f),
                key = progressKey,
                playedRegistry = progressPlayedMap,
                durationMillis = 550
            )
            LinearProgressIndicator(
                progress = { animatedBarProgress },
                color = barColor,
                trackColor = barColor.copy(alpha = 0.15f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Footer: Spent / Limit + Percentage Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${CurrencyFormatter.formatCompact(model.spent, currencySymbol, language = language)} / ${CurrencyFormatter.formatCompact(model.limit, currencySymbol, language = language)}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = CircleShape,
                    color = barColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "$pctStr%",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = barColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UnbudgetedCategoryCard(
    model: CategoryBudgetUiModel,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    onCardClick: () -> Unit,
    onSetLimit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRoyalIndigoTheme = com.example.ui.theme.LocalThemeColorOption.current == com.example.data.model.ThemeColorOption.ROYAL_INDIGO ||
        com.example.ui.theme.LocalThemeColorOption.current == com.example.data.model.ThemeColorOption.INDIGO_NIGHT
    val themePrimary = if (isRoyalIndigoTheme) BudgetRoyalIndigo else MaterialTheme.colorScheme.primary
    val categoryAccent = remember(model.categoryColorHex, themePrimary) {
        try {
            Color(android.graphics.Color.parseColor(model.categoryColorHex))
        } catch (_: Exception) {
            themePrimary
        }
    }

    TranslucentCard(
        cornerRadius = BentoCardDefaults.CompactCornerRadius,
        isDarkTheme = isDark,
        onClick = onCardClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("unbudgeted_category_card_${model.uniqueKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = categoryAccent.copy(alpha = if (isDark) 0.22f else 0.13f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = getIconForName(model.categoryIcon),
                        contentDescription = model.displayName,
                        tint = categoryAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.displayName,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${CurrencyFormatter.format(model.spent, currencySymbol, language = language)} ${AppStrings.t("spent_short", language)} • ${AppStrings.t("no_limit", language)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = CircleShape,
                color = themePrimary.copy(alpha = if (isDark) 0.22f else 0.10f),
                onClick = onSetLimit
            ) {
                Text(
                    text = AppStrings.t("set_limit", language),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) {
                        if (isRoyalIndigoTheme) Color(0xFFC7D2FE) else androidx.compose.ui.graphics.lerp(themePrimary, Color.White, 0.38f)
                    } else {
                        themePrimary
                    },
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                )
            }
        }
    }
}

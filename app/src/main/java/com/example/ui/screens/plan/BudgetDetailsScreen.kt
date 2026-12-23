package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BalancedTwoSlotMetaRow
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CategoryIcon
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.budgetWarningPulse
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
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val DetailsRoyalIndigo = Color(0xFF4F46E5)
private val DetailsElectricViolet = Color(0xFF7C3AED)
private val DetailsAmber = Color(0xFFF59E0B)
private val DetailsCoralRose = Color(0xFFF43F5E)

private data class PastBillingPeriodItem(
    val year: Int,
    val month: Int,
    val shortRangeLabel: String,
    val spent: Double,
    val daysInMonth: Int
)

@Composable
fun BudgetDetailsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val args by viewModel.selectedBudgetDetailsArgs.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val pinnedKeys by viewModel.pinnedBudgetKeys.collectAsState()
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()

    val lastValidArgs = remember { mutableStateOf(args) }
    if (args != null) {
        lastValidArgs.value = args
    }
    val currentArgs = args ?: lastValidArgs.value
    if (currentArgs == null) {
        Box(modifier = modifier.fillMaxSize())
        return
    }

    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val billingCycleStartDay = extendedSettings.effectiveBillingCycleStartDay
    val billingCycleDurationDays = extendedSettings.effectiveBillingCycleDurationDays
    val billingCycleEndDay = extendedSettings.effectiveBillingCycleEndDay
    val (presentYear, presentMonth) = remember(currentSubScreen, billingCycleStartDay) {
        FinancialIntegrityValidator.resolveActiveBillingCycleAnchor(billingCycleStartDay)
    }

    var viewingYear by remember(presentYear, presentMonth, currentArgs.uniqueKey) {
        mutableIntStateOf(presentYear)
    }
    var viewingMonth by remember(presentYear, presentMonth, currentArgs.uniqueKey) {
        mutableIntStateOf(presentMonth)
    }
    LaunchedEffect(currentSubScreen, currentArgs.uniqueKey, currentArgs.budgetId, billingCycleStartDay) {
        if (currentSubScreen == SubScreen.BUDGET_DETAILS) {
            val (nowYear, nowMonth) = FinancialIntegrityValidator.resolveActiveBillingCycleAnchor(billingCycleStartDay)
            viewingYear = nowYear
            viewingMonth = nowMonth
        }
    }
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showInsightsSheet by remember { mutableStateOf(false) }
    var isSpendingHistoryExpanded by rememberSaveable(currentArgs.uniqueKey) { mutableStateOf(false) }
    var selectedTransactionForDetails by remember { mutableStateOf<TransactionEntity?>(null) }

    val isViewingHistorical = viewingYear != presentYear || viewingMonth != presentMonth
    val viewingMonthKey = remember(viewingYear, viewingMonth) {
        FinancialIntegrityValidator.formatYearMonthKey(viewingYear, viewingMonth)
    }
    val presentMonthKey = remember(presentYear, presentMonth) {
        FinancialIntegrityValidator.formatYearMonthKey(presentYear, presentMonth)
    }

    // Resolve live budget entity from DB prioritizing exact budgetId (for Manual & custom multi-category budgets)
    val activeBudget = remember(budgets, currentArgs, viewingMonthKey, presentMonthKey) {
        val byId = currentArgs.budgetId?.let { id -> budgets.firstOrNull { it.id == id } }
        if (byId != null) {
            byId
        } else {
            val viewingBudgets = FinancialIntegrityValidator.resolveBudgetsForMonth(budgets, viewingMonthKey)
            val exactViewing = viewingBudgets.firstOrNull { b ->
                !b.isOverall &&
                    b.categoryName.equals(currentArgs.categoryName, ignoreCase = true) &&
                    b.subcategoryName.equals(currentArgs.subcategoryName, ignoreCase = true)
            }
            if (exactViewing != null) {
                exactViewing
            } else {
                val presentBudgets = FinancialIntegrityValidator.resolveBudgetsForMonth(budgets, presentMonthKey)
                presentBudgets.firstOrNull { b ->
                    !b.isOverall &&
                        b.categoryName.equals(currentArgs.categoryName, ignoreCase = true) &&
                        b.subcategoryName.equals(currentArgs.subcategoryName, ignoreCase = true)
                }
            }
        }
    }

    val effectivePinKey = remember(activeBudget, currentArgs) {
        when {
            activeBudget != null && (activeBudget.isManual || activeBudget.parsedCategories().size > 1 || activeBudget.parsedSubcategoryPairs().size > 1) ->
                "id::${activeBudget.id}"
            else -> currentArgs.uniqueKey
        }
    }

    val matchedCategory = remember(categories, currentArgs.categoryName) {
        categories.firstOrNull { it.name.trim().equals(currentArgs.categoryName.trim(), ignoreCase = true) }
    }

    val enableSubcategories = extendedSettings.enableSubcategories
    val selectedSubPairs = remember(activeBudget) {
        activeBudget?.parsedSubcategoryPairs().orEmpty()
    }
    val resolvedSingleSubName = remember(activeBudget, currentArgs, selectedSubPairs) {
        activeBudget?.subcategoryName?.trim()?.ifBlank { null }
            ?: selectedSubPairs.singleOrNull()?.second?.trim()?.ifBlank { null }
            ?: currentArgs.subcategoryName.trim().ifBlank { null }
    }

    val displayName = remember(activeBudget, matchedCategory, currentArgs, language, enableSubcategories, resolvedSingleSubName) {
        val catDisp = matchedCategory?.getDisplayName(language) ?: currentArgs.categoryName
        when {
            activeBudget != null && activeBudget.name.isNotBlank() &&
                !activeBudget.name.equals(activeBudget.categoryName, ignoreCase = true) -> activeBudget.name
            enableSubcategories && !resolvedSingleSubName.isNullOrBlank() -> "$catDisp • $resolvedSingleSubName"
            else -> catDisp
        }
    }

    val iconName = matchedCategory?.iconName?.ifBlank { null }
        ?: activeBudget?.iconName?.ifBlank { null }
        ?: currentArgs.iconName.ifBlank { "category" }
    val colorHex = matchedCategory?.colorHex?.ifBlank { null }
        ?: activeBudget?.colorHex?.ifBlank { null }
        ?: currentArgs.colorHex.ifBlank { "#4F46E5" }

    val hasDefinedBudget = activeBudget != null && activeBudget.monthlyLimit > 0.0
    val budgetLimit = activeBudget?.monthlyLimit?.coerceAtLeast(0.0) ?: 0.0
    val isPinned = pinnedKeys.contains(effectivePinKey)

    // Billing cycle / per-budget custom date window math
    val viewingCyclePeriod = remember(
        viewingYear,
        viewingMonth,
        billingCycleStartDay,
        billingCycleDurationDays,
        billingCycleEndDay
    ) {
        FinancialIntegrityValidator.getBillingCyclePeriod(
            anchorYear = viewingYear,
            anchorMonthZeroBased = viewingMonth,
            billingCycleStartDay = billingCycleStartDay,
            cycleDurationDays = billingCycleDurationDays,
            cycleEndDay = billingCycleEndDay
        )
    }
    val hasCustomEndBudget = activeBudget?.endDateMillis?.let { it > 0L } == true
    val activeBudgetWindow = remember(
        activeBudget,
        viewingYear,
        viewingMonth,
        billingCycleStartDay,
        billingCycleDurationDays,
        billingCycleEndDay,
        isViewingHistorical
    ) {
        activeBudget?.let { b ->
            FinancialIntegrityValidator.resolveBudgetDateWindow(
                budget = b,
                fallbackAnchorYear = viewingYear,
                fallbackAnchorMonthZeroBased = viewingMonth,
                fallbackBillingCycleStartDay = billingCycleStartDay,
                useFallbackCycleWhenNoCustomEnd = isViewingHistorical,
                fallbackBillingCycleDurationDays = billingCycleDurationDays,
                fallbackBillingCycleEndDay = billingCycleEndDay
            )
        }
    }

    val totalDaysInViewingMonth = activeBudgetWindow?.totalDays ?: viewingCyclePeriod.totalDays

    val daysElapsed = remember(activeBudgetWindow, viewingCyclePeriod) {
        val raw = if (activeBudgetWindow != null) {
            FinancialIntegrityValidator.daysElapsedInBudgetWindow(activeBudgetWindow)
        } else {
            FinancialIntegrityValidator.daysElapsedInBillingCycle(viewingCyclePeriod)
        }
        raw.coerceAtLeast(1)
    }

    val daysRemaining = remember(activeBudgetWindow, viewingCyclePeriod) {
        if (activeBudgetWindow != null) {
            FinancialIntegrityValidator.daysRemainingInBudgetWindow(activeBudgetWindow)
        } else {
            FinancialIntegrityValidator.daysRemainingInBillingCycle(viewingCyclePeriod)
        }
    }

    val isBudgetUpcoming = remember(activeBudgetWindow, currentSubScreen) {
        if (activeBudgetWindow == null) false
        else FinancialIntegrityValidator.normalizeDayStartMillis(System.currentTimeMillis()) < activeBudgetWindow.startMillis
    }

    val shortPeriodRangeLabel = remember(activeBudgetWindow, viewingCyclePeriod, isBn) {
        if (activeBudgetWindow != null) {
            FinancialIntegrityValidator.formatBudgetDateWindowRange(
                window = activeBudgetWindow,
                isBangla = isBn,
                includeYear = activeBudgetWindow.startYear != activeBudgetWindow.endYear
            )
        } else {
            FinancialIntegrityValidator.formatBillingCycleRange(
                period = viewingCyclePeriod,
                isBangla = isBn,
                includeYear = false
            )
        }
    }

    val fullPeriodRangeLabel = remember(activeBudgetWindow, viewingCyclePeriod, isBn) {
        if (activeBudgetWindow != null) {
            FinancialIntegrityValidator.formatBudgetDateWindowRange(
                window = activeBudgetWindow,
                isBangla = isBn,
                includeYear = true
            )
        } else {
            FinancialIntegrityValidator.formatBillingCycleRange(
                period = viewingCyclePeriod,
                isBangla = isBn,
                includeYear = true
            )
        }
    }

    val viewingMonthName = remember(viewingYear, viewingMonth, activeBudgetWindow, viewingCyclePeriod, language, isBn) {
        when {
            activeBudgetWindow?.hasCustomEndDate == true -> fullPeriodRangeLabel
            viewingCyclePeriod.isCustom -> FinancialIntegrityValidator.formatBillingCycleRange(
                period = viewingCyclePeriod,
                isBangla = isBn,
                includeYear = true
            )
            else -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, viewingYear)
                    set(Calendar.MONTH, viewingMonth)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                DateFormatter.localizeText(SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time), language)
            }
        }
    }

    // Filter transactions matching this budget for the currently viewed period
    val targetSubcategoryName = resolvedSingleSubName
    val targetCategoryName = activeBudget?.categoryName?.trim()?.ifBlank { null }
        ?: activeBudget?.parsedCategories()?.singleOrNull()?.trim()?.ifBlank { null }
        ?: currentArgs.categoryName.trim().ifBlank { null }
    val isSpecificSubcategoryBudget = when {
        activeBudget != null -> !activeBudget.isManual && (
            activeBudget.subcategoryName.isNotBlank() ||
                (selectedSubPairs.size == 1 && activeBudget.parsedCategories().size <= 1)
            )
        else -> currentArgs.subcategoryName.isNotBlank()
    }

    val periodTransactions = remember(
        transactions,
        activeBudgetWindow,
        viewingYear,
        viewingMonth,
        billingCycleStartDay,
        billingCycleDurationDays,
        billingCycleEndDay,
        currentArgs,
        activeBudget
    ) {
        transactions.filter { tx ->
            val inPeriod = if (activeBudgetWindow != null) {
                FinancialIntegrityValidator.isInBudgetDateWindow(tx.timestamp, activeBudgetWindow)
            } else {
                FinancialIntegrityValidator.isInBillingCycle(
                    timestamp = tx.timestamp,
                    anchorYear = viewingYear,
                    anchorMonthZeroBased = viewingMonth,
                    billingCycleStartDay = billingCycleStartDay,
                    cycleDurationDays = billingCycleDurationDays,
                    cycleEndDay = billingCycleEndDay
                )
            }
            if (!inPeriod) return@filter false
            if (activeBudget != null) {
                FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, activeBudget)
            } else {
                if (!FinancialIntegrityValidator.isEligibleExpense(tx)) return@filter false
                tx.category.trim().equals(currentArgs.categoryName.trim(), ignoreCase = true) &&
                    (currentArgs.subcategoryName.isBlank() ||
                        tx.subcategory.trim().equals(currentArgs.subcategoryName.trim(), ignoreCase = true))
            }
        }.sortedByDescending { it.timestamp }
    }

    val periodSpent = remember(periodTransactions) {
        periodTransactions.sumOf { it.amount }
    }
    val periodRemaining = budgetLimit - periodSpent
    val isOverBudget = hasDefinedBudget && periodSpent > budgetLimit
    val usedPct = if (hasDefinedBudget && budgetLimit > 0.0) (periodSpent / budgetLimit) * 100.0 else 0.0
    val isNearLimit = hasDefinedBudget && usedPct >= 80.0 && !isOverBudget
    val progressFraction = if (hasDefinedBudget && budgetLimit > 0.0) {
        (periodSpent / budgetLimit).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val projectedTotal = remember(periodSpent, daysElapsed, totalDaysInViewingMonth, isViewingHistorical, daysRemaining) {
        if (isViewingHistorical || daysRemaining == 0) {
            periodSpent
        } else if (daysElapsed > 0) {
            (periodSpent / daysElapsed.toDouble()) * totalDaysInViewingMonth.toDouble()
        } else {
            periodSpent
        }
    }

    // Past 3 billing periods relative to presentMonth (aligned to active billing cycle)
    val pastBillingPeriods = remember(
        transactions,
        presentYear,
        presentMonth,
        billingCycleStartDay,
        billingCycleDurationDays,
        billingCycleEndDay,
        currentArgs,
        activeBudget,
        isBn
    ) {
        (1..3).map { offset ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, presentYear)
                set(Calendar.MONTH, presentMonth)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            val pYear = cal.get(Calendar.YEAR)
            val pMonth = cal.get(Calendar.MONTH)
            val pastPeriod = FinancialIntegrityValidator.getBillingCyclePeriod(
                anchorYear = pYear,
                anchorMonthZeroBased = pMonth,
                billingCycleStartDay = billingCycleStartDay,
                cycleDurationDays = billingCycleDurationDays,
                cycleEndDay = billingCycleEndDay
            )
            val pSpent = transactions.filter { tx ->
                if (!FinancialIntegrityValidator.isInBillingCycle(
                        timestamp = tx.timestamp,
                        anchorYear = pYear,
                        anchorMonthZeroBased = pMonth,
                        billingCycleStartDay = billingCycleStartDay,
                        cycleDurationDays = billingCycleDurationDays,
                        cycleEndDay = billingCycleEndDay
                    )
                ) return@filter false
                if (activeBudget != null) {
                    FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, activeBudget)
                } else {
                    if (!FinancialIntegrityValidator.isEligibleExpense(tx)) return@filter false
                    tx.category.trim().equals(currentArgs.categoryName.trim(), ignoreCase = true) &&
                        (currentArgs.subcategoryName.isBlank() ||
                            tx.subcategory.trim().equals(currentArgs.subcategoryName.trim(), ignoreCase = true))
                }
            }.sumOf { it.amount }
            PastBillingPeriodItem(
                year = pYear,
                month = pMonth,
                shortRangeLabel = FinancialIntegrityValidator.formatBillingCycleRange(
                    period = pastPeriod,
                    isBangla = isBn,
                    includeYear = false
                ),
                spent = pSpent,
                daysInMonth = pastPeriod.totalDays
            )
        }
    }

    // Historical analysis metrics (averaged over past periods that have activity)
    val nonZeroPastPeriods = remember(pastBillingPeriods) {
        pastBillingPeriods.filter { it.spent > 0.001 }
    }
    val typicalPeriodSpend = remember(nonZeroPastPeriods) {
        if (nonZeroPastPeriods.isNotEmpty()) {
            nonZeroPastPeriods.sumOf { it.spent } / nonZeroPastPeriods.size.toDouble()
        } else {
            0.0
        }
    }
    val typicalDailySpend = remember(nonZeroPastPeriods) {
        if (nonZeroPastPeriods.isNotEmpty()) {
            val totalPastDays = nonZeroPastPeriods.sumOf { it.daysInMonth }.coerceAtLeast(1)
            nonZeroPastPeriods.sumOf { it.spent } / totalPastDays.toDouble()
        } else {
            0.0
        }
    }

    // Category & Subcategory breakdown for currently viewed period
    val uncategorizedLabel = AppStrings.t("uncategorized_label", language)
    val isMultiScopeBudget = activeBudget != null && (activeBudget.isManual || activeBudget.parsedCategories().size > 1)
    val subcategoryBreakdown = remember(
        periodTransactions,
        uncategorizedLabel,
        isMultiScopeBudget,
        isSpecificSubcategoryBudget,
        targetSubcategoryName,
        targetCategoryName,
        activeBudget,
        enableSubcategories
    ) {
        when {
            !enableSubcategories -> {
                if (isMultiScopeBudget) {
                    periodTransactions
                        .groupBy { tx -> tx.category.trim().ifBlank { uncategorizedLabel } }
                        .mapValues { entry -> entry.value.sumOf { it.amount } }
                        .toList()
                        .sortedByDescending { it.second }
                } else {
                    emptyList()
                }
            }
            isSpecificSubcategoryBudget -> {
                val resolvedSub = targetSubcategoryName ?: targetCategoryName ?: uncategorizedLabel
                periodTransactions
                    .groupBy { tx ->
                        val sub = tx.subcategory.trim()
                        val cat = tx.category.trim()
                        when {
                            sub.equals(resolvedSub, ignoreCase = true) -> resolvedSub
                            sub.isNotBlank() -> sub
                            cat.isNotBlank() && !cat.equals(targetCategoryName, ignoreCase = true) -> cat
                            else -> resolvedSub
                        }
                    }
                    .mapValues { entry -> entry.value.sumOf { it.amount } }
                    .toList()
                    .sortedByDescending { it.second }
            }
            else -> {
                periodTransactions
                    .groupBy { tx ->
                        val cat = tx.category.trim()
                        val sub = tx.subcategory.trim()
                        if (isMultiScopeBudget) {
                            val catLabel = cat.ifBlank { uncategorizedLabel }
                            if (sub.isNotBlank()) "$catLabel • $sub" else catLabel
                        } else {
                            when {
                                sub.isNotBlank() -> sub
                                activeBudget != null &&
                                    tx.parsedAssignedBudgetIds().contains(activeBudget.id) &&
                                    cat.isNotBlank() &&
                                    !cat.equals(targetCategoryName, ignoreCase = true) -> cat
                                else -> uncategorizedLabel
                            }
                        }
                    }
                    .mapValues { entry -> entry.value.sumOf { it.amount } }
                    .toList()
                    .sortedByDescending { it.second }
            }
        }
    }

    // Transactions grouped by date
    val groupedTransactions = remember(periodTransactions, language) {
        val sdf = SimpleDateFormat("MMMM dd, yyyy", Locale.US)
        periodTransactions.groupBy { tx ->
            DateFormatter.localizeText(sdf.format(Date(tx.timestamp)), language)
        }
    }
    val accountsById = remember(accounts) {
        accounts.associateBy { it.id }
    }
    val categoriesByName = remember(categories) {
        categories.associateBy { it.name.trim().lowercase(Locale.US) }
    }

    val statusLabel = when {
        !hasDefinedBudget -> AppStrings.t("status_no_limit", language)
        isOverBudget -> AppStrings.t("status_overspent", language)
        isNearLimit -> AppStrings.t("status_near_limit", language)
        else -> AppStrings.t("status_on_track", language)
    }

    val statusColor = when {
        !hasDefinedBudget -> MaterialTheme.colorScheme.onSurfaceVariant
        isOverBudget -> DetailsCoralRose
        isNearLimit -> DetailsAmber
        else -> IncomeGreen
    }

    val statusTileBg = when {
        !hasDefinedBudget -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.7f)
        isOverBudget -> DetailsCoralRose.copy(alpha = if (isDark) 0.18f else 0.12f)
        isNearLimit -> DetailsAmber.copy(alpha = if (isDark) 0.18f else 0.14f)
        else -> IncomeGreen.copy(alpha = if (isDark) 0.18f else 0.12f)
    }

    val cardColor = BentoCardDefaults.containerColor(isDark)
    val cardBorderColor = BentoCardDefaults.borderColor(isDark)
    val listState = viewModel.rememberScreenLazyListState(
        subKey = "budget_details_list",
        screenOverride = SubScreen.BUDGET_DETAILS
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 56.dp,
        extraTopGap = 6.dp,
        bottomNavClearance = 16.dp
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("budget_details_screen")
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                )
                .testTag("budget_details_lazy_column"),
            contentPadding = scrollLayout.contentPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 0. Historical Data Banner (only rendered when viewing a historical period for non-custom-end budgets)
            if (isViewingHistorical && !hasCustomEndBudget) {
                item(key = "historical_banner") {
                    val isRoyalIndigoTheme = com.example.ui.theme.LocalThemeColorOption.current == com.example.data.model.ThemeColorOption.ROYAL_INDIGO ||
                        com.example.ui.theme.LocalThemeColorOption.current == com.example.data.model.ThemeColorOption.INDIGO_NIGHT
                    val bannerPrimary = if (isRoyalIndigoTheme) DetailsRoyalIndigo else MaterialTheme.colorScheme.primary
                    val bannerSecondary = if (isRoyalIndigoTheme) DetailsElectricViolet else MaterialTheme.colorScheme.secondary
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(bannerPrimary, bannerSecondary)
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("historical_data_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = AppStrings.t("viewing_historical_data", language),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = shortPeriodRangeLabel,
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                onClick = {
                                    viewingYear = presentYear
                                    viewingMonth = presentMonth
                                },
                                modifier = Modifier.testTag("back_to_present_button")
                            ) {
                                Text(
                                    text = AppStrings.t("back_to_present", language),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = bannerPrimary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 1. Hero Status Bento Card
            item(key = "budget_details_summary_card") {
                TranslucentCard(
                    cornerRadius = BentoCardDefaults.CornerRadius,
                    isDarkTheme = isDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("budget_details_summary_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp)
                    ) {
                        // Header: Icon, Name, Budget Limit, Automatic/Manual badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIcon(
                                iconName = iconName,
                                colorHex = colorHex,
                                size = 42.dp
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = if (hasDefinedBudget) {
                                        "${AppStrings.t("budget", language)}: ${CurrencyFormatter.format(budgetLimit, currencySymbol, language = language)}"
                                    } else {
                                        AppStrings.t("no_limit_active", language)
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            val isManualBudget = activeBudget?.isManual == true
                            val modeAccent = if (isManualBudget) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            Surface(
                                shape = CircleShape,
                                color = modeAccent.copy(alpha = if (isDark) 0.22f else 0.10f),
                                border = BorderStroke(1.dp, modeAccent.copy(alpha = if (isDark) 0.38f else 0.20f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Sync,
                                        contentDescription = null,
                                        tint = modeAccent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isManualBudget) {
                                            AppStrings.t("tracking_mode_manual", language)
                                        } else {
                                            AppStrings.t("automatic_mode", language)
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = modeAccent
                                    )
                                }
                            }
                        }

                        if (!activeBudget?.description.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = activeBudget!!.description,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Compact Active Date Range & Remaining Days Pill
                        Spacer(modifier = Modifier.height(10.dp))
                        val remDaysLabel = when {
                            isBudgetUpcoming -> AppStrings.t("budget_upcoming_period", language)
                            daysRemaining <= 0 -> AppStrings.t("period_ended", language)
                            else -> {
                                val dStr = if (isBn) CurrencyFormatter.convertToBanglaDigits(daysRemaining.toString()) else daysRemaining.toString()
                                "$dStr ${AppStrings.t("days_left", language)}"
                            }
                        }
                        val rangeAccent = when {
                            daysRemaining <= 0 -> DetailsCoralRose
                            hasCustomEndBudget -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (hasCustomEndBudget || daysRemaining <= 0) {
                                        rangeAccent.copy(alpha = if (isDark) 0.16f else 0.08f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.40f else 0.55f)
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("budget_details_date_range_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = rangeAccent,
                                    modifier = Modifier.size(13.5.dp)
                                )
                                Text(
                                    text = fullPeriodRangeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(fullPeriodRangeLabel, OutfitFontFamily),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = remDaysLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(remDaysLabel, OutfitFontFamily),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = rangeAccent
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Remaining / Overspent Callout + Percentage Badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    !hasDefinedBudget -> "${CurrencyFormatter.format(periodSpent, currencySymbol, language = language)} ${AppStrings.t("spent_short", language)}"
                                    isOverBudget -> "${CurrencyFormatter.format(abs(periodRemaining), currencySymbol, language = language)} ${AppStrings.t("overspent_suffix", language)}"
                                    else -> "${CurrencyFormatter.format(periodRemaining, currencySymbol, language = language)} ${AppStrings.t("remaining_suffix", language)}"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = if (isOverBudget) DetailsCoralRose else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (hasDefinedBudget) {
                                Spacer(modifier = Modifier.width(8.dp))
                                val pctTextRaw = if (isOverBudget) {
                                    val overPct = ((periodSpent - budgetLimit) / budgetLimit) * 100.0
                                    "-${String.format(Locale.US, "%.1f", overPct)}%"
                                } else {
                                    "${String.format(Locale.US, "%.1f", usedPct)}%"
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = statusColor.copy(alpha = 0.14f),
                                    modifier = Modifier.budgetWarningPulse(
                                        isWarning = isOverBudget || isNearLimit,
                                        triggerKey = pctTextRaw
                                    )
                                ) {
                                    Text(
                                        text = CurrencyFormatter.localizeDigits(pctTextRaw, language),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(7.dp))

                        // Semantic Progress Bar
                        val motionEnabled = rememberMotionEnabled()
                        val animatedBudgetProgress by animateFloatAsState(
                            targetValue = progressFraction.coerceIn(0f, 1f),
                            animationSpec = if (motionEnabled) {
                                tween(durationMillis = 520, easing = FastOutSlowInEasing)
                            } else {
                                snap()
                            },
                            label = "budget_details_progress"
                        )
                        LinearProgressIndicator(
                            progress = { animatedBudgetProgress },
                            color = statusColor,
                            trackColor = statusColor.copy(alpha = 0.15f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(3.5.dp))
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Two Compact Tappable Bento Analytics Tiles: Projected Total & Status -> Open Insights Modal Sheet
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Left Tile: Projected Total
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.14f else 0.06f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.30f else 0.18f)),
                                shadowElevation = 0.dp,
                                tonalElevation = 0.dp,
                                onClick = { showInsightsSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("budget_projected_total_tile")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = CurrencyFormatter.format(projectedTotal, currencySymbol, language = language),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.5.sp,
                                            lineHeight = 17.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = AppStrings.t("budget_insights", language),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = AppStrings.t("projected_total", language),
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Right Tile: Status
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = statusTileBg,
                                border = BorderStroke(1.dp, statusColor.copy(alpha = if (isDark) 0.35f else 0.25f)),
                                shadowElevation = 0.dp,
                                tonalElevation = 0.dp,
                                onClick = { showInsightsSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .budgetWarningPulse(
                                        isWarning = hasDefinedBudget && (isOverBudget || isNearLimit),
                                        triggerKey = "$statusLabel|$periodSpent"
                                    )
                                    .testTag("budget_status_tile")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = statusLabel,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.5.sp,
                                            lineHeight = 17.sp,
                                            color = statusColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = AppStrings.t("budget_insights", language),
                                            tint = statusColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = AppStrings.t("status_label", language),
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = AppStrings.t("tap_for_insights", language),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }

            // 2. Collapsible Spending History Card (collapsed by default)
            item(key = "spending_history_card") {
                TranslucentCard(
                    cornerRadius = BentoCardDefaults.CornerRadius,
                    isDarkTheme = isDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("spending_history_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { isSpendingHistoryExpanded = !isSpendingHistoryExpanded }
                                .testTag("spending_history_header_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.22f else 0.11f),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = AppStrings.t("spending_history", language),
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Icon(
                                imageVector = if (isSpendingHistoryExpanded) {
                                    Icons.Default.KeyboardArrowUp
                                } else {
                                    Icons.Default.KeyboardArrowDown
                                },
                                contentDescription = if (isSpendingHistoryExpanded) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AnimatedVisibility(
                            visible = isSpendingHistoryExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                pastBillingPeriods.forEach { period ->
                                    val isSelectedPeriod = viewingYear == period.year && viewingMonth == period.month
                                    val periodOverLimit = hasDefinedBudget && period.spent > budgetLimit

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelectedPeriod) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.10f)
                                        } else if (isDark) {
                                            Color(0xFF151C2F)
                                        } else {
                                            Color(0xFFF8F9FE)
                                        },
                                        border = if (isSelectedPeriod) {
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                                        } else {
                                            BentoCardDefaults.borderStroke(isDark)
                                        },
                                        shadowElevation = 0.dp,
                                        tonalElevation = 0.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 11.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = period.shortRangeLabel,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(modifier = Modifier.height(1.dp))
                                                Text(
                                                    text = "${CurrencyFormatter.format(period.spent, currencySymbol, language = language)} ${AppStrings.t("spent_short", language)}",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (periodOverLimit) DetailsCoralRose else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelectedPeriod) {
                                                            Brush.horizontalGradient(
                                                                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                                                            )
                                                        } else {
                                                            Brush.horizontalGradient(
                                                                listOf(
                                                                    MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.10f),
                                                                    MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.22f else 0.10f)
                                                                )
                                                            )
                                                        }
                                                    )
                                                    .clickable {
                                                        if (isSelectedPeriod) {
                                                            viewingYear = presentYear
                                                            viewingMonth = presentMonth
                                                        } else {
                                                            viewingYear = period.year
                                                            viewingMonth = period.month
                                                        }
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                                    .testTag("history_period_view_${period.year}_${period.month}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (isSelectedPeriod) {
                                                        AppStrings.t("viewing_period", language)
                                                    } else {
                                                        AppStrings.t("view_period", language)
                                                    },
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelectedPeriod) {
                                                        Color.White
                                                    } else {
                                                        MaterialTheme.colorScheme.primary
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Category & Subcategory Breakdown Card
            item(key = "category_subcategory_breakdown_card") {
                TranslucentCard(
                    cornerRadius = BentoCardDefaults.CornerRadius,
                    isDarkTheme = isDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("category_subcategory_breakdown_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = AppStrings.t("category_subcat_breakdown", language),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Category Total Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                CategoryIcon(
                                    iconName = iconName,
                                    colorHex = colorHex,
                                    size = 30.dp
                                )
                                Spacer(modifier = Modifier.width(9.dp))
                                Text(
                                    text = displayName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = CurrencyFormatter.format(periodSpent, currencySymbol, language = language),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (periodTransactions.isEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = AppStrings.t("no_recorded_spending", language),
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        } else if (subcategoryBreakdown.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(8.dp))
                            val accentColor = remember(colorHex) {
                                try {
                                    Color(android.graphics.Color.parseColor(colorHex))
                                } catch (_: Exception) {
                                    DetailsRoyalIndigo
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                subcategoryBreakdown.forEach { (subcatName, subcatAmount) ->
                                    val share = if (periodSpent > 0.001) {
                                        (subcatAmount / periodSpent).toFloat().coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    val sharePctStr = CurrencyFormatter.formatPercent(share * 100f, language)
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = subcatName,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${CurrencyFormatter.format(subcatAmount, currencySymbol, language = language)} ($sharePctStr)",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val animatedShare = rememberOneTimeAnimatedProgress(
                                            targetProgress = share,
                                            key = "budget_subcat_${subcatName}",
                                            durationMillis = 480
                                        )
                                        LinearProgressIndicator(
                                            progress = { animatedShare },
                                            color = accentColor,
                                            trackColor = accentColor.copy(alpha = 0.14f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.5.dp)
                                                .clip(RoundedCornerShape(2.5.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Grouped Daily Transactions List Header
            item(key = "transactions_section_header") {
                val txCountStr = CurrencyFormatter.formatNumber(periodTransactions.size, language)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${AppStrings.t("transactions_label", language)} ($txCountStr)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = shortPeriodRangeLabel,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (periodTransactions.isEmpty()) {
                item(key = "empty_transactions_card") {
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
                                .padding(vertical = 16.dp, horizontal = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = AppStrings.t("no_transactions_found", language),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                groupedTransactions.forEach { (dateStr, txList) ->
                    val daySum = txList.sumOf { it.amount }
                    item(key = "date_group_$dateStr") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val dateBadgeAccent = MaterialTheme.colorScheme.primary
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = dateBadgeAccent.copy(alpha = if (isDark) 0.20f else 0.09f)
                                ) {
                                    Text(
                                        text = dateStr,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) androidx.compose.ui.graphics.lerp(dateBadgeAccent, Color.White, 0.36f) else dateBadgeAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                Text(
                                    text = "-${CurrencyFormatter.format(daySum, currencySymbol, language = language)}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            TranslucentCard(
                                cornerRadius = BentoCardDefaults.CornerRadius,
                                isDarkTheme = isDark,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("budget_details_date_card_$dateStr")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    txList.forEachIndexed { index, tx ->
                                        key(tx.id) {
                                            val account = accountsById[tx.accountId]
                                            val accountName = account?.name ?: AppStrings.t("cash", language)
                                            val txCat = categoriesByName[tx.category.trim().lowercase(Locale.US)]
                                            val txIcon = txCat?.iconName?.ifBlank { null } ?: iconName
                                            val txColor = txCat?.colorHex?.ifBlank { null } ?: colorHex
                                            val categoryMeta = buildString {
                                                append(txCat?.getDisplayName(language) ?: tx.category)
                                                if (extendedSettings.enableSubcategories && tx.subcategory.isNotBlank()) {
                                                    append(" • ")
                                                    append(tx.subcategory)
                                                }
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { selectedTransactionForDetails = tx }
                                                    .padding(horizontal = 6.dp, vertical = 10.dp)
                                                    .testTag("transaction_item_${tx.id}"),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                CategoryIcon(
                                                    iconName = txIcon,
                                                    colorHex = txColor,
                                                    size = 38.dp
                                                )

                                                Spacer(modifier = Modifier.width(10.dp))

                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.Top,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = tx.title.ifBlank { txCat?.getDisplayName(language) ?: tx.category },
                                                            fontSize = 14.sp,
                                                            lineHeight = 18.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )

                                                        Spacer(modifier = Modifier.width(8.dp))

                                                        Text(
                                                            text = "- ${CurrencyFormatter.format(tx.amount, currencySymbol, language = language)}",
                                                            fontSize = 14.sp,
                                                            lineHeight = 18.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = ExpenseRed,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }

                                                    BalancedTwoSlotMetaRow(
                                                        startText = categoryMeta,
                                                        endText = accountName,
                                                        startStyle = MaterialTheme.typography.bodySmall.copy(
                                                            fontSize = 11.5.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        ),
                                                        endStyle = MaterialTheme.typography.bodySmall.copy(
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        ),
                                                        horizontalGap = 8.dp
                                                    )
                                                }
                                            }

                                            if (index < txList.lastIndex) {
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                                    thickness = 0.8.dp,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fixed scroll-aware frosted liquid-glass header
        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "budget_details_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BentoCardDefaults.containerColor(isDark),
                        border = BentoCardDefaults.borderStroke(isDark),
                        shadowElevation = BentoCardDefaults.DefaultElevation,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .testTag("budget_details_back_button"),
                        onClick = onBack
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = AppStrings.t("back", language),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = AppStrings.t("budget_details", language),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = viewingMonthName,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { viewModel.togglePinnedBudget(effectivePinKey) },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("budget_details_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = AppStrings.t("pinned_badge", language),
                            tint = if (isPinned) DetailsAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("budget_details_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (hasDefinedBudget) {
                                            AppStrings.t("edit_budget", language)
                                        } else {
                                            AppStrings.t("set_budget", language)
                                        }
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    viewModel.openAddBudget(
                                        budget = activeBudget,
                                        defaultCategory = currentArgs.categoryName,
                                        defaultMonthKey = presentMonthKey
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )

                            if (activeBudget != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = AppStrings.t("delete_budget", language),
                                            color = ExpenseRed
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        showDeleteConfirm = true
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = ExpenseRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Budget Insights Modal Sheet (opened by tapping Projected Total or Status tile)
    if (showInsightsSheet) {
        BudgetInsightsModalSheet(
            budgetName = displayName,
            categoryIcon = iconName,
            categoryColorHex = colorHex,
            currencySymbol = currencySymbol,
            language = language,
            hasDefinedBudget = hasDefinedBudget,
            limit = budgetLimit,
            spent = periodSpent,
            remaining = periodRemaining,
            daysElapsed = daysElapsed,
            daysRemaining = daysRemaining,
            totalDaysInPeriod = totalDaysInViewingMonth,
            projectedTotal = projectedTotal,
            transactionCount = periodTransactions.size,
            typicalDailySpend = typicalDailySpend,
            typicalPeriodSpend = typicalPeriodSpend,
            hasHistoricalData = nonZeroPastPeriods.isNotEmpty(),
            isHistoricalPeriod = isViewingHistorical || daysRemaining == 0,
            onDismiss = { showInsightsSheet = false }
        )
    }

    // Transaction Details Modal Bottom Sheet
    selectedTransactionForDetails?.let { tx ->
        val txCat = categories.firstOrNull { it.name.trim().equals(tx.category.trim(), ignoreCase = true) }
        val sheetIcon = txCat?.iconName?.ifBlank { null } ?: iconName
        val sheetColor = txCat?.colorHex?.ifBlank { null } ?: colorHex
        TransactionDetailsSheet(
            transaction = tx,
            budgetName = displayName,
            categoryIcon = sheetIcon,
            categoryColorHex = sheetColor,
            currencySymbol = currencySymbol,
            accounts = accounts,
            language = language,
            enableSubcategories = extendedSettings.enableSubcategories,
            onDismiss = { selectedTransactionForDetails = null },
            onEditTransaction = { targetTx ->
                selectedTransactionForDetails = null
                viewModel.openEditTransaction(targetTx)
            }
        )
    }

    // Delete Budget Confirmation Dialog
    if (showDeleteConfirm && activeBudget != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                Text(
                    text = AppStrings.t("delete_budget_confirm_title", language),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = AppStrings.t("delete_budget_confirm_body", language))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteBudget(activeBudget.id)
                        onBack()
                    }
                ) {
                    Text(
                        text = AppStrings.t("delete", language),
                        color = ExpenseRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(text = AppStrings.t("cancel", language))
                }
            }
        )
    }
}

private fun formatShortDateRange(
    year: Int,
    month: Int,
    maxDays: Int,
    language: AppLanguage
): String {
    val startCal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val endCal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, maxDays)
    }
    val sdf = SimpleDateFormat("MMM d", Locale.US)
    val raw = "${sdf.format(startCal.time)} – ${sdf.format(endCal.time)}"
    return DateFormatter.localizeText(raw, language)
}

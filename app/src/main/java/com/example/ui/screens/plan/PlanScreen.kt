package com.example.ui.screens.plan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.stripInternalDebtTags
import com.example.data.model.AppLanguage
import com.example.data.model.DebtType
import com.example.data.model.TransactionType
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.AppSpacing
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.SectionHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.budgetWarningPulse
import com.example.ui.components.emptyStateIllustrationDrift
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberOneTimeAnimatedProgress
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter

import com.example.ui.navigation.heroElementSharedBounds
import com.example.ui.navigation.rememberScreenLazyListState

data class ToolItemData(
    val title: String,
    val icon: ImageVector,
    val iconBgColor: Color,
    val iconTint: Color,
    val key: String
)

internal fun isUnsettledDebt(debt: DebtEntity?): Boolean {
    if (debt == null || debt.isSettled) return false
    val remaining = runCatching { calculateDebtRemaining(debt) }.getOrDefault(0.0)
    return remaining.isFinite() && remaining > 0.001
}

internal fun filterUnsettledDebts(debts: List<DebtEntity>?): List<DebtEntity> {
    if (debts.isNullOrEmpty()) return emptyList()
    return runCatching {
        debts.asSequence()
            .filter { debt ->
                isUnsettledDebt(debt) &&
                    (debt.type == DebtType.BORROWED || debt.type == DebtType.LENT) &&
                    debt.id.isNotBlank()
            }
            .distinctBy { it.id }
            .toList()
    }.getOrDefault(emptyList())
}

internal fun selectPreviewUnsettledDebts(
    unsettledDebts: List<DebtEntity>,
    maxItems: Int = 4
): List<DebtEntity> {
    if (unsettledDebts.size <= maxItems || maxItems <= 1) {
        return unsettledDebts.take(maxItems.coerceAtLeast(0))
    }
    val initial = unsettledDebts.take(maxItems)
    val hasBorrowedInAll = unsettledDebts.any { it.type == DebtType.BORROWED }
    val hasLentInAll = unsettledDebts.any { it.type == DebtType.LENT }
    if (!hasBorrowedInAll || !hasLentInAll) return initial

    val hasBorrowedInInitial = initial.any { it.type == DebtType.BORROWED }
    val hasLentInInitial = initial.any { it.type == DebtType.LENT }
    if (hasBorrowedInInitial && hasLentInInitial) return initial

    val missingType = if (!hasBorrowedInInitial) DebtType.BORROWED else DebtType.LENT
    val topMissing = unsettledDebts.firstOrNull { it.type == missingType } ?: return initial
    return (initial.take(maxItems - 1) + topMissing).distinctBy { it.id }
}

@Composable
fun PlanScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    listState: LazyListState = viewModel.rememberScreenLazyListState(tabOverride = com.example.ui.MainTab.PLAN)
) {
    val debts by viewModel.debts.collectAsState()
    val savingsGoals by viewModel.savingsGoals.collectAsState()
    val savingsInstruments by viewModel.savingsInstruments.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val subcategories by viewModel.subcategories.collectAsState()
    val recurringRules by viewModel.recurringRules.collectAsState()
    val pendingRecurringLogs by viewModel.pendingRecurringLogs.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val billingCycleStartDay = extendedSettings.effectiveBillingCycleStartDay
    val billingCycleDurationDays = extendedSettings.effectiveBillingCycleDurationDays
    val billingCycleEndDay = extendedSettings.effectiveBillingCycleEndDay

    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    var showAddRecurringSheet by remember { mutableStateOf(false) }
    var editingRecurringRule by remember { mutableStateOf<RecurringCommitmentRule?>(null) }
    var selectedRecurringItemId by remember { mutableStateOf<String?>(null) }

    val recurringSummary = remember(recurringRules, transactions, accounts, categories) {
        RecurringRadarCalculator.buildSummary(
            customRules = recurringRules,
            transactions = transactions,
            accounts = accounts,
            categories = categories
        )
    }
    val selectedRecurringItem = remember(selectedRecurringItemId, recurringSummary) {
        selectedRecurringItemId?.let { id ->
            recurringSummary.items.firstOrNull { it.id == id }
        }
    }

    val unsettledDebts = remember(debts) { filterUnsettledDebts(debts) }
    val previewUnsettledDebts = remember(unsettledDebts) {
        selectPreviewUnsettledDebts(unsettledDebts, maxItems = 4)
    }

    val isDarkPlan = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val primaryAccent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.secondary
    val savingsAccent = semanticIncomeColor(isDarkPlan)
    val isRoyalIndigoPlan = LocalThemeColorOption.current.isRoyalIndigoSignature()
    // Tools grid including dedicated private Savings entry
    val planTools = remember(language, primaryAccent, secondaryAccent, savingsAccent, isDarkPlan) {
        val softBgAlpha = if (isDarkPlan) 0.20f else 0.13f
        val networthAccent = if (isDarkPlan) Color(0xFF4ADE80) else Color(0xFF16A34A)
        val comparisonAccent = if (isDarkPlan) Color(0xFFFBBF24) else Color(0xFFD97706)
        val incomeAccent = if (isDarkPlan) Color(0xFF34D399) else Color(0xFF059669)
        val calendarAccent = if (isDarkPlan) Color(0xFFC084FC) else Color(0xFF9333EA)
        val emiAccent = if (isDarkPlan) Color(0xFF2DD4BF) else Color(0xFF0D9488)
        val ruleAccent = if (isDarkPlan) Color(0xFF60A5FA) else Color(0xFF2563EB)
        listOf(
            ToolItemData(
                AppStrings.t("savings_category_title", language),
                Icons.Default.Savings,
                savingsAccent.copy(alpha = softBgAlpha),
                savingsAccent,
                "savings"
            ),
            ToolItemData(
                AppStrings.t("converter", language),
                Icons.Default.CurrencyExchange,
                primaryAccent.copy(alpha = softBgAlpha),
                primaryAccent,
                "converter"
            ),
            ToolItemData(
                AppStrings.t("networth", language),
                Icons.Default.TrendingUp,
                networthAccent.copy(alpha = softBgAlpha),
                networthAccent,
                "networth"
            ),
            ToolItemData(
                AppStrings.t("monthly_recap", language),
                Icons.Default.Timeline,
                secondaryAccent.copy(alpha = softBgAlpha),
                secondaryAccent,
                "recap"
            ),
            ToolItemData(
                AppStrings.t("spending_comparison", language),
                Icons.Default.TrendingDown,
                comparisonAccent.copy(alpha = softBgAlpha),
                comparisonAccent,
                "comparison"
            ),
            ToolItemData(
                AppStrings.t("income_tracker", language),
                Icons.Default.Payments,
                incomeAccent.copy(alpha = softBgAlpha),
                incomeAccent,
                "income"
            ),
            ToolItemData(
                AppStrings.t("calendar", language),
                Icons.Default.CalendarMonth,
                calendarAccent.copy(alpha = softBgAlpha),
                calendarAccent,
                "calendar"
            ),
            ToolItemData(
                AppStrings.t("emi_calculator", language),
                Icons.Default.Calculate,
                emiAccent.copy(alpha = softBgAlpha),
                emiAccent,
                "emi"
            ),
            ToolItemData(
                AppStrings.t("rule_503020_planner", language),
                Icons.Default.PieChart,
                ruleAccent.copy(alpha = softBgAlpha),
                ruleAccent,
                "rule_503020"
            )
        )
    }

    // Precompute budget & spending totals for smooth scrolling with budgeted vs unbudgeted separation
    val (totalBudget, totalSpent) = remember(
        budgets,
        transactions,
        billingCycleStartDay,
        billingCycleDurationDays,
        billingCycleEndDay
    ) {
        val (refYear, refMonth) = com.example.data.backup.FinancialIntegrityValidator.resolveActiveBillingCycleAnchor(billingCycleStartDay)
        val monthKey = com.example.data.backup.FinancialIntegrityValidator.formatYearMonthKey(refYear, refMonth)
        val monthBudgets = com.example.data.backup.FinancialIntegrityValidator.resolveBudgetsForMonth(budgets, monthKey)
        val explicitOverall = monthBudgets.firstOrNull {
            (it.isOverall || it.categoryName.equals("Overall", ignoreCase = true)) && it.monthlyLimit > 0.0
        }
        val activeCategoryBudgets = monthBudgets.filter {
            !it.isOverall && !it.categoryName.equals("Overall", ignoreCase = true) && it.monthlyLimit > 0.0
        }
        val budget = explicitOverall?.monthlyLimit
            ?: com.example.data.backup.FinancialIntegrityValidator.computeTotalMonthlyBudget(budgets, monthKey)

        val monthExpenses = transactions.filter { tx ->
            com.example.data.backup.FinancialIntegrityValidator.isInBillingCycle(
                timestamp = tx.timestamp,
                anchorYear = refYear,
                anchorMonthZeroBased = refMonth,
                billingCycleStartDay = billingCycleStartDay,
                cycleDurationDays = billingCycleDurationDays,
                cycleEndDay = billingCycleEndDay
            ) && com.example.data.backup.FinancialIntegrityValidator.isEligibleExpense(tx)
        }
        val spent = if (explicitOverall != null) {
            monthExpenses.sumOf { it.amount }
        } else if (activeCategoryBudgets.isNotEmpty()) {
            val matchedIds = HashSet<String>()
            var sum = 0.0
            activeCategoryBudgets.forEach { b ->
                val window = com.example.data.backup.FinancialIntegrityValidator.resolveBudgetDateWindow(
                    budget = b,
                    fallbackAnchorYear = refYear,
                    fallbackAnchorMonthZeroBased = refMonth,
                    fallbackBillingCycleStartDay = billingCycleStartDay,
                    useFallbackCycleWhenNoCustomEnd = true,
                    fallbackBillingCycleDurationDays = billingCycleDurationDays,
                    fallbackBillingCycleEndDay = billingCycleEndDay
                )
                monthExpenses.forEach { tx ->
                    if (com.example.data.backup.FinancialIntegrityValidator.isInBudgetDateWindow(tx.timestamp, window) &&
                        com.example.data.backup.FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, b) &&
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
        Pair(budget, spent)
    }

    val progressPlayedMap = remember { HashMap<String, Boolean>() }
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 4.dp
    )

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
                .testTag("plan_lazy_column"),
            contentPadding = scrollLayout.contentPadding
        ) {
            // 1. SAVINGS GOALS (Savings Details moved into Tools -> Savings for privacy)
        item(key = "savings_goals_header") {
            SectionHeader(
                title = AppStrings.t("savings_goals", language),
                actionText = AppStrings.t("explore_all", language),
                onActionClick = { viewModel.openAllSavingsGoals() }
            )
        }

        if (savingsGoals.isEmpty()) {
            item(key = "savings_goals_empty") {
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.screenHorizontal)
                        .testTag("plan_savings_goals_empty_card"),
                    onClick = { viewModel.openNewSavingsGoal() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = AppSpacing.cardPaddingHorizontal,
                                vertical = AppSpacing.cardPaddingVertical
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Savings,
                                    contentDescription = AppStrings.t("savings_goals", language),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .emptyStateIllustrationDrift(amplitudeDp = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            val emptyTitle = if (language == AppLanguage.BANGLA) "নতুন লক্ষ্য নির্ধারণ করুন" else "Set a savings goal"
                            val emptyDesc = if (language == AppLanguage.BANGLA) "লক্ষ্য ও সঞ্চয়ের অগ্রগতি ট্র্যাক করতে ট্যাপ করুন" else "Tap to track a target and your progress"
                            Text(
                                text = emptyTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = bilingualFontFamily(emptyTitle, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = emptyDesc,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(emptyDesc, OutfitFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    lineHeight = 16.sp
                                )
                            )
                        }
                    }
                }
            }
        } else {
            item(key = "savings_goals_list") {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)) {
                    savingsGoals.take(3).forEach { goal ->
                        SavingsGoalCard(
                            goal = goal,
                            currencySymbol = currencySymbol,
                            language = language,
                            progressPlayedMap = progressPlayedMap,
                            onClick = { viewModel.openGoalDetails(goal.id) }
                        )
                    }
                }
            }
        }

        // 2. LOANS & DEBT (2nd option per user request, replace "Payoff plan" with "Explore all")
        item(key = "loans_debt_header") {
            Spacer(modifier = Modifier.height(AppSpacing.sectionGap))
            SectionHeader(
                title = AppStrings.t("loans_debt", language),
                actionText = AppStrings.t("explore_all", language),
                onActionClick = {
                    runCatching {
                        val preferredTab = unsettledDebts.firstOrNull()?.type ?: DebtType.BORROWED
                        viewModel.openManageDebts(preferredTab)
                    }
                }
            )
        }

        if (previewUnsettledDebts.isEmpty()) {
            item(key = "debts_empty") {
                val hasSettledDebts = debts.isNotEmpty()
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.screenHorizontal)
                        .testTag("plan_debts_empty_card"),
                    onClick = {
                        runCatching {
                            val fallbackTab = debts.firstOrNull()?.type ?: DebtType.BORROWED
                            viewModel.openManageDebts(fallbackTab)
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = AppSpacing.cardPaddingHorizontal,
                                vertical = AppSpacing.cardPaddingVertical
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (hasSettledDebts) Color(0xFFDCFCE7) else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (hasSettledDebts) Icons.Default.CheckCircle else Icons.Default.AccountBalance,
                                    contentDescription = if (hasSettledDebts) {
                                        if (language == AppLanguage.BANGLA) "সব ঋণ পরিশোধিত" else "All debts settled"
                                    } else {
                                        if (language == AppLanguage.BANGLA) "ঋণ ও দেনা" else "Loans and debts"
                                    },
                                    tint = if (hasSettledDebts) IncomeGreen else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .emptyStateIllustrationDrift(amplitudeDp = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasSettledDebts) {
                                    if (language == AppLanguage.BANGLA) "সব ঋণ ও দেনা পরিশোধিত" else "All loans & debts settled"
                                } else {
                                    if (language == AppLanguage.BANGLA) "কোন সক্রিয় ঋণ বা দেনা নেই" else "No active loans or debts"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (hasSettledDebts) {
                                    if (language == AppLanguage.BANGLA) {
                                        "আপনার কোনো অপরিশোধিত ধার বা পাওনা নেই। পরিশোধিত ইতিহাস দেখতে ট্যাপ করুন।"
                                    } else {
                                        "You have no unsettled borrowed or lent balances. Tap to view history in Manage Debts."
                                    }
                                } else {
                                    if (language == AppLanguage.BANGLA) {
                                        "ধার নেওয়া বা দেওয়া টাকার হিসাব রাখুন। সব দেখতে ট্যাপ করুন।"
                                    } else {
                                        "Track money you've borrowed or lent. Tap to explore Manage Debts."
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    lineHeight = 16.sp
                                )
                            )
                        }
                    }
                }
            }
        } else {
            item(key = "debts_list") {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)) {
                    previewUnsettledDebts.forEach { debt ->
                        PlanDebtSummaryCard(
                            debt = debt,
                            currencySymbol = currencySymbol,
                            language = language,
                            onClick = {
                                runCatching { viewModel.openDebtDetails(debt) }
                            }
                        )
                    }
                }
            }
        }

        // 3. MONTHLY BUDGETS
        item(key = "monthly_budgets_header") {
            Spacer(modifier = Modifier.height(AppSpacing.sectionGap))
            SectionHeader(
                title = AppStrings.t("monthly_budget", language),
                actionText = if (language == AppLanguage.BANGLA) "সম্পূর্ণ ড্যাশবোর্ড" else "Full Dashboard",
                onActionClick = { viewModel.openBudgetDashboard() }
            )
        }

        item(key = "monthly_budgets_card") {
            val isDarkCard = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val expenseColor = semanticExpenseColor(isDarkCard)
            val hasBudget = totalBudget > 0.0
            val overallPct = if (hasBudget) ((totalSpent / totalBudget) * 100).toInt() else 0
            val overallProgress = if (hasBudget) (totalSpent / totalBudget).toFloat().coerceIn(0f, 1f) else 0f
            val isOver = hasBudget && totalSpent > totalBudget

            TranslucentCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.screenHorizontal),
                onClick = { viewModel.openBudgetDashboard() }
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = AppSpacing.cardPaddingHorizontal,
                        vertical = AppSpacing.cardPaddingVertical
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (language == AppLanguage.BANGLA) "মাসিক ব্যয় ও বাজেট" else "Monthly Spending & Budgets",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        val badgeText = if (!hasBudget) {
                            if (language == AppLanguage.BANGLA) "বাজেট সেট করুন" else "Set Budget"
                        } else if (isOver) {
                            if (language == AppLanguage.BANGLA) "অতিক্রম" else "Exceeded"
                        } else {
                            if (language == AppLanguage.BANGLA) "${CurrencyFormatter.convertToBanglaDigits(overallPct.toString())}% ব্যয়িত" else "$overallPct% Spent"
                        }
                        val isBudgetWarning = hasBudget && (isOver || overallPct >= 80)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = expenseColor.copy(alpha = 0.12f),
                            modifier = Modifier.budgetWarningPulse(
                                isWarning = isBudgetWarning,
                                triggerKey = badgeText
                            )
                        ) {
                            Text(
                                text = badgeText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = expenseColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (!hasBudget) {
                        Text(
                            text = if (language == AppLanguage.BANGLA) "এই মাসে ব্যয়: ${CurrencyFormatter.format(totalSpent, currencySymbol)}" else "${CurrencyFormatter.format(totalSpent, currencySymbol)} spent this month",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (language == AppLanguage.BANGLA) "কোন মাসিক বাজেট নির্ধারিত নেই। সীমা নির্ধারণ করতে ট্যাপ করুন।" else "No monthly budget configured yet. Tap to set limits.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (language == AppLanguage.BANGLA) "ব্যয়: ${CurrencyFormatter.format(totalSpent, currencySymbol)}" else "${CurrencyFormatter.format(totalSpent, currencySymbol)} spent",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isOver) expenseColor else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (language == AppLanguage.BANGLA) "সীমা: ${CurrencyFormatter.format(totalBudget, currencySymbol)}" else "Limit: ${CurrencyFormatter.format(totalBudget, currencySymbol)}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val animatedOverallProgress = rememberOneTimeAnimatedProgress(
                            targetProgress = overallProgress,
                            key = "plan_monthly_budget",
                            playedRegistry = progressPlayedMap,
                            durationMillis = 550
                        )
                        LinearProgressIndicator(
                            progress = { animatedOverallProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(3.5.dp)),
                            color = expenseColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }

        // 4. RECURRING / SUBSCRIPTION AUTO-LOGGER & RADAR
        item(key = "recurring_radar_header") {
            Spacer(modifier = Modifier.height(AppSpacing.sectionGap))
            SectionHeader(
                title = AppStrings.t("recurring_radar_title", language),
                actionText = if (language == AppLanguage.BANGLA) "+ যোগ করুন" else "+ Add",
                onActionClick = {
                    editingRecurringRule = null
                    showAddRecurringSheet = true
                }
            )
        }

        item(key = "recurring_radar_card") {
            RecurringRadarCard(
                summary = recurringSummary,
                currencySymbol = currencySymbol,
                language = language,
                pendingLogs = pendingRecurringLogs,
                onQuickLog = { item -> viewModel.requestLogRecurringCommitment(item) },
                onUndoPendingLog = { itemId -> viewModel.cancelPendingRecurringLog(itemId) },
                onItemClick = { item -> selectedRecurringItemId = item.id },
                onAddClick = {
                    editingRecurringRule = null
                    showAddRecurringSheet = true
                },
                onDeleteCustomRule = { ruleId -> viewModel.deleteRecurringRule(ruleId) }
            )
        }

        // 5. TOOLS GRID (Includes dedicated Savings tab for privacy)
        item(key = "tools_header") {
            Spacer(modifier = Modifier.height(AppSpacing.sectionGap))
            SectionHeader(title = AppStrings.t("tools", language), actionText = null, onActionClick = {})
        }

        item(key = "tools_grid") {
            val baseSurfaceColor = remember(isDarkPlan, primaryAccent, isRoyalIndigoPlan) {
                BentoCardDefaults.containerColor(
                    isDarkTheme = isDarkPlan,
                    accentColor = primaryAccent,
                    isRoyalIndigo = isRoyalIndigoPlan
                )
            }
            val innerBevelBrush = remember(isDarkPlan, primaryAccent, isRoyalIndigoPlan) {
                if (isDarkPlan) {
                    Brush.verticalGradient(
                        0.0f to lerp(Color.White, primaryAccent, if (isRoyalIndigoPlan) 0.16f else 0.22f).copy(alpha = 0.09f),
                        0.22f to Color.Transparent,
                        0.82f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.20f)
                    )
                } else {
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.65f),
                        0.22f to Color.Transparent,
                        0.84f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.03f)
                    )
                }
            }
            val toolCardShape = RoundedCornerShape(18.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.screenHorizontal),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
            ) {
                val chunkedTools = planTools.chunked(3)
                chunkedTools.forEach { rowTools ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                    ) {
                        rowTools.forEach { tool ->
                            val cardBorderStroke = remember(isDarkPlan, tool.iconTint) {
                                BorderStroke(
                                    width = 1.dp,
                                    color = tool.iconTint.copy(alpha = if (isDarkPlan) 0.34f else 0.28f)
                                )
                            }
                            val badgeFillColor = remember(isDarkPlan, tool.iconTint) {
                                tool.iconTint.copy(alpha = if (isDarkPlan) 0.20f else 0.13f)
                            }
                            val badgeRingColor = remember(isDarkPlan, tool.iconTint) {
                                tool.iconTint.copy(alpha = if (isDarkPlan) 0.26f else 0.16f)
                            }
                            val badgeIconTint = remember(isDarkPlan, tool.iconTint) {
                                if (isDarkPlan) lerp(tool.iconTint, Color.White, 0.14f) else tool.iconTint
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(94.dp)
                                    .bentoCardDepth(
                                        shape = toolCardShape,
                                        isDarkTheme = isDarkPlan,
                                        elevation = 3.dp,
                                        accentColor = primaryAccent,
                                        isRoyalIndigo = isRoyalIndigoPlan
                                    )
                                    .clip(toolCardShape)
                                    .background(baseSurfaceColor, toolCardShape)
                                    .background(innerBevelBrush, toolCardShape)
                                    .border(border = cardBorderStroke, shape = toolCardShape)
                                    .clickable {
                                        when (tool.key) {
                                            "savings" -> viewModel.openTotalSavings()
                                            "converter" -> viewModel.openCurrencyConverter()
                                            "networth" -> viewModel.openSubScreen(SubScreen.ACCOUNTS_MANAGEMENT)
                                            "recap" -> viewModel.openMonthlyRecap()
                                            "comparison" -> viewModel.openSpendingComparison()
                                            "income" -> viewModel.openIncomeTracker()
                                            "calendar" -> viewModel.openCalendar()
                                            "emi" -> viewModel.openEmiCalculator()
                                            "rule_503020" -> viewModel.openRule503020Planner()
                                        }
                                    }
                                    .testTag("tool_${tool.key}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 9.5.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(badgeFillColor, CircleShape)
                                            .border(width = 0.85.dp, color = badgeRingColor, shape = CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = tool.icon,
                                            contentDescription = tool.title,
                                            tint = badgeIconTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Text(
                                        text = tool.title,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = bilingualFontFamily(tool.title, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.3.sp,
                                            lineHeight = 14.8.sp,
                                            letterSpacing = if (language == AppLanguage.BANGLA) 0.sp else (-0.1).sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Start
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat((3 - rowTools.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        }

        // Fixed scroll-aware frosted header at top of Plan tab
        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "plan_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = AppSpacing.screenHorizontal,
                        vertical = AppSpacing.rowGap
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    val planTitle = AppStrings.t("plan_title", language)
                    val planSubtitle = if (language == AppLanguage.BANGLA) "লক্ষ্য, বাজেট ও ঋণ পরিকল্পনা" else "Goals, budgets & debt planning"
                    Text(
                        text = planTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = bilingualFontFamily(planTitle, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 22.sp
                        )
                    )
                    Text(
                        text = planSubtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = bilingualFontFamily(planSubtitle, OutfitFontFamily),
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            fontSize = 11.sp
                        )
                    )
                }

                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                Surface(
                    shape = CircleShape,
                    color = BentoCardDefaults.containerColor(isDark),
                    border = BentoCardDefaults.borderStroke(isDark),
                    shadowElevation = BentoCardDefaults.DefaultElevation,
                    modifier = Modifier.size(40.dp),
                    onClick = { viewModel.openNewSavingsGoal() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New Plan",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        if (selectedRecurringItem != null) {
            RecurringItemDetailsSheet(
                item = selectedRecurringItem,
                pendingLog = pendingRecurringLogs[selectedRecurringItem.id],
                categories = categories,
                currencySymbol = currencySymbol,
                language = language,
                onDismiss = { selectedRecurringItemId = null },
                onQuickLog = { viewModel.requestLogRecurringCommitment(selectedRecurringItem) },
                onUndoPendingLog = { viewModel.cancelPendingRecurringLog(selectedRecurringItem.id) },
                onEdit = {
                    val existingRule = selectedRecurringItem.ruleId?.let { rId ->
                        recurringRules.firstOrNull { it.id == rId }
                    }
                    editingRecurringRule = existingRule ?: RecurringCommitmentRule(
                        id = "",
                        title = selectedRecurringItem.title,
                        amount = selectedRecurringItem.amount,
                        type = selectedRecurringItem.type,
                        category = selectedRecurringItem.category,
                        subcategory = selectedRecurringItem.subcategory,
                        accountId = selectedRecurringItem.accountId,
                        dayOfMonth = selectedRecurringItem.dayOfMonth,
                        notes = selectedRecurringItem.notes,
                        linkedDpsAccountId = selectedRecurringItem.linkedDpsAccountId,
                        linkedDpsInstrumentId = selectedRecurringItem.linkedDpsInstrumentId
                    )
                    selectedRecurringItemId = null
                    showAddRecurringSheet = true
                },
                onDeleteCustomRule = selectedRecurringItem.ruleId?.let { ruleId ->
                    {
                        viewModel.deleteRecurringRule(ruleId)
                        selectedRecurringItemId = null
                    }
                }
            )
        }

        if (showAddRecurringSheet) {
            AddRecurringCommitmentSheet(
                accounts = accounts,
                categories = categories,
                subcategories = subcategories,
                savingsInstruments = savingsInstruments,
                currencySymbol = currencySymbol,
                language = language,
                editingRule = editingRecurringRule,
                onDismiss = {
                    showAddRecurringSheet = false
                    editingRecurringRule = null
                },
                onSave = { rule ->
                    viewModel.saveRecurringRule(rule)
                    showAddRecurringSheet = false
                    editingRecurringRule = null
                }
            )
        }
    }
}

@Composable
fun SavingsGoalCard(
    goal: SavingsGoalEntity,
    currencySymbol: String,
    language: AppLanguage = CurrencyFormatter.currentLanguage,
    progressPlayedMap: MutableMap<String, Boolean>? = null,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val incomeColor = semanticIncomeColor(isDark)
    val progress = if (goal.targetAmount > 0) (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
    val pct = (progress * 100).toInt()
    val isCompleted = goal.isCompleted || (goal.targetAmount > 0.0 && goal.savedAmount >= goal.targetAmount)
    val goalColor = try {
        Color(android.graphics.Color.parseColor(goal.themeColorHex))
    } catch (_: Exception) {
        Color(0xFFF59E0B)
    }
    val accentColor = if (isCompleted) incomeColor else goalColor

    TranslucentCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .testTag("savings_goal_card_${goal.id}"),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = AppSpacing.cardPaddingHorizontal,
                vertical = AppSpacing.cardPaddingVertical
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = if (isDark) 0.20f else 0.14f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = resolveGoalIcon(goal.iconName),
                            contentDescription = goal.name,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bilingualFontFamily(goal.name, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (goal.targetDeadlineStr.isNotBlank()) {
                        val dueText = if (language == AppLanguage.BANGLA) {
                            "মেয়াদ: ${DateFormatter.localizeText(goal.targetDeadlineStr, language)}"
                        } else {
                            "Due: ${goal.targetDeadlineStr}"
                        }
                        Text(
                            text = dueText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(dueText, OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                fontSize = 11.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                val pctText = CurrencyFormatter.formatPercent(pct, language)
                Text(
                    text = pctText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = bilingualFontFamily(pctText, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        fontFeatureSettings = "tnum"
                    ),
                    modifier = Modifier.heroElementSharedBounds(
                        key = "goal_pct_${goal.id}",
                        cornerRadius = 8.dp
                    )
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.progressGap))

            val animatedGoalProgress = rememberOneTimeAnimatedProgress(
                targetProgress = progress,
                key = "plan_goal_${goal.id}",
                playedRegistry = progressPlayedMap,
                durationMillis = 550
            )
            LinearProgressIndicator(
                progress = { animatedGoalProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .heroElementSharedBounds(
                        key = "goal_progress_${goal.id}",
                        cornerRadius = 3.dp
                    ),
                color = accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                    alpha = if (isDark) 0.5f else 0.8f
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val savedStr = CurrencyFormatter.format(goal.savedAmount, currencySymbol, language = language)
                val targetStr = CurrencyFormatter.format(goal.targetAmount, currencySymbol, language = language)
                Text(
                    text = savedStr,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bilingualFontFamily(savedStr, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.5.sp,
                        fontFeatureSettings = "tnum"
                    )
                )
                val targetLabel = if (language == AppLanguage.BANGLA) "লক্ষ্য: $targetStr" else "Target: $targetStr"
                Text(
                    text = targetLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bilingualFontFamily(targetLabel, OutfitFontFamily),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                        fontSize = 11.5.sp,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

@Composable
fun PlanDebtSummaryCard(
    debt: DebtEntity,
    currencySymbol: String,
    language: AppLanguage = CurrencyFormatter.currentLanguage,
    onClick: () -> Unit
) {
    val isDarkDebt = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val expenseColor = semanticExpenseColor(isDarkDebt)
    val incomeColor = semanticIncomeColor(isDarkDebt)
    val isPayable = debt.type == DebtType.BORROWED
    val safePersonName = debt.personName.trim().ifEmpty {
        if (language == AppLanguage.BANGLA) "অজানা" else "Unknown"
    }
    val safeReason = debt.reason.trim()
    val safeNotes = remember(debt.notes) { stripInternalDebtTags(debt.notes).trim() }
    val rawRemaining = remember(debt) {
        runCatching { calculateDebtRemaining(debt) }.getOrDefault(0.0)
    }
    val remaining = if (rawRemaining.isFinite() && rawRemaining > 0.001) rawRemaining else 0.0
    val isEffectivelySettled = debt.isSettled || remaining <= 0.001

    TranslucentCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .testTag("plan_debt_card_${debt.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = (if (isPayable) expenseColor else incomeColor).copy(alpha = if (isDarkDebt) 0.20f else 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPayable) Icons.Default.AccountBalance else Icons.Default.Person,
                        contentDescription = if (isPayable) {
                            if (language == AppLanguage.BANGLA) "ধার নেওয়া" else "Borrowed"
                        } else {
                            if (language == AppLanguage.BANGLA) "ধার দেওয়া" else "Lent"
                        },
                        tint = if (isPayable) expenseColor else incomeColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                val personTitle = if (isPayable) safePersonName else {
                    if (language == AppLanguage.BANGLA) "$safePersonName আপনাকে দেবে" else "$safePersonName owes you"
                }
                Text(
                    text = personTitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.heroElementSharedBounds(
                        key = "debt_title_${debt.id}"
                    )
                )
                val subtitle = when {
                    safeReason.isNotBlank() -> safeReason
                    safeNotes.isNotBlank() -> safeNotes
                    isPayable -> if (language == AppLanguage.BANGLA) "ধার নেওয়া" else "Borrowed"
                    else -> safePersonName
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        fontSize = 12.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (remaining > 0.0) {
                        CurrencyFormatter.format(remaining, currencySymbol, showSign = !isPayable)
                    } else {
                        "${currencySymbol}0"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (isEffectivelySettled) incomeColor else if (isPayable) expenseColor else incomeColor
                    )
                )
                val resolvedDueStr = debt.resolvedDueDateStr(language)
                if (isEffectivelySettled) {
                    Text(
                        text = AppStrings.t("settled", language),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = incomeColor
                        ),
                        modifier = Modifier.heroElementSharedBounds(
                            key = "debt_status_${debt.id}",
                            cornerRadius = 6.dp
                        )
                    )
                } else if (resolvedDueStr.isNotBlank()) {
                    val dueText = if (language == AppLanguage.BANGLA) {
                        "মেয়াদ: $resolvedDueStr"
                    } else {
                        "Due: $resolvedDueStr"
                    }
                    Text(
                        text = dueText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.heroElementSharedBounds(
                            key = "debt_status_${debt.id}",
                            cornerRadius = 6.dp
                        )
                    )
                }
            }
        }
    }
}

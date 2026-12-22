package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.UserSettingsPreferences
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.SpendingNature
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.defaultSpendingNatureForCategory
import com.example.data.local.entity.extractExplicitTransferNeutral
import com.example.data.local.entity.extractSpendingNature
import com.example.data.local.entity.isSavingsAccount
import com.example.data.local.entity.isSavingsDestination
import com.example.data.local.loadRulePlannerBucketOverrides
import com.example.data.local.loadRulePlannerRatio
import com.example.data.local.saveRulePlannerBucketOverrides
import com.example.data.local.saveRulePlannerRatio
import com.example.data.model.AppLanguage
import com.example.data.model.TransactionType
import com.example.ui.MainViewModel
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CalculatorEvaluator
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.formatCalculatorDisplayExpression
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private enum class RuleBucket {
    NEEDS,
    WANTS,
    SAVINGS_DEBT;

    fun label(isBn: Boolean): String = when (this) {
        NEEDS -> if (isBn) "প্রয়োজন" else "Needs"
        WANTS -> if (isBn) "চাহিদা" else "Wants"
        SAVINGS_DEBT -> if (isBn) "সঞ্চয় ও ঋণ" else "Savings & Debt"
    }

    fun shortLabel(isBn: Boolean): String = when (this) {
        NEEDS -> if (isBn) "প্রয়োজন" else "Needs"
        WANTS -> if (isBn) "চাহিদা" else "Wants"
        SAVINGS_DEBT -> if (isBn) "সঞ্চয়" else "Savings"
    }

    companion object {
        fun fromKey(raw: String?): RuleBucket? = entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
}

private enum class RuleCalcTarget {
    INCOME,
    NEEDS_PCT,
    WANTS_PCT,
    SAVINGS_PCT
}

private data class RuleCategorySummary(
    val categoryKey: String,
    val displayName: String,
    val amount: Double,
    val txCount: Int,
    val bucket: RuleBucket,
    val isManualOverride: Boolean
)

private data class RuleMonthSnapshot(
    val loggedIncome: Double,
    val actualNeeds: Double,
    val actualWants: Double,
    val actualSavingsDebt: Double,
    val categories: List<RuleCategorySummary>
) {
    val totalTracked: Double get() = actualNeeds + actualWants + actualSavingsDebt
}

private fun normalizeRuleCategoryKey(raw: String): String {
    return raw.trim().lowercase(Locale.US)
}

private fun RuleBucket.toSpendingNature(): SpendingNature = when (this) {
    RuleBucket.NEEDS -> SpendingNature.NEEDS
    RuleBucket.WANTS -> SpendingNature.WANTS
    RuleBucket.SAVINGS_DEBT -> SpendingNature.SAVINGS_DEBT
}

private fun SpendingNature.toRuleBucket(): RuleBucket = when (this) {
    SpendingNature.NEEDS -> RuleBucket.NEEDS
    SpendingNature.WANTS -> RuleBucket.WANTS
    SpendingNature.SAVINGS_DEBT -> RuleBucket.SAVINGS_DEBT
}

private fun defaultBucketForCategory(
    categoryName: String,
    isSavingsTransfer: Boolean = false
): RuleBucket {
    return defaultSpendingNatureForCategory(categoryName, isSavingsTransfer).toRuleBucket()
}

private fun isSavingsTransferTransaction(
    tx: TransactionEntity,
    accountsById: Map<String, AccountEntity>
): Boolean {
    if (tx.category.equals("Savings Transfer", ignoreCase = true) ||
        tx.id.startsWith("tx_sg_") ||
        tx.id.startsWith("tx_sinst_") ||
        tx.id.startsWith("tx_dpsacc_") ||
        tx.category.equals("Savings", ignoreCase = true)
    ) {
        return true
    }
    if (tx.type == TransactionType.TRANSFER) {
        val fromAcc = accountsById[tx.accountId]
        val toAcc = tx.toAccountId?.let { accountsById[it] }
        if (toAcc?.isSavingsDestination() == true && fromAcc?.isSavingsDestination() != true) {
            return true
        }
    }
    return false
}

private fun buildRuleMonthSnapshot(
    transactions: List<TransactionEntity>,
    accounts: List<AccountEntity>,
    year: Int,
    monthZeroBased: Int,
    billingCycleStartDay: Int,
    billingCycleDurationDays: Int = 0,
    billingCycleEndDay: Int = 0,
    overrides: Map<String, RuleBucket>,
    isBn: Boolean
): RuleMonthSnapshot {
    val accountsById = accounts.associateBy { it.id }
    val monthTxs = transactions.filter { tx ->
        tx.amount.isFinite() && tx.amount > 0.0 &&
            FinancialIntegrityValidator.isInBillingCycle(
                timestamp = tx.timestamp,
                anchorYear = year,
                anchorMonthZeroBased = monthZeroBased,
                billingCycleStartDay = billingCycleStartDay,
                cycleDurationDays = billingCycleDurationDays,
                cycleEndDay = billingCycleEndDay
            )
    }

    var loggedIncome = 0.0
    var needsTotal = 0.0
    var wantsTotal = 0.0
    var savingsDebtTotal = 0.0

    val rowAmounts = LinkedHashMap<Pair<String, RuleBucket>, Double>()
    val rowCounts = LinkedHashMap<Pair<String, RuleBucket>, Int>()
    val rowDisplayNames = LinkedHashMap<Pair<String, RuleBucket>, String>()
    val rowIsManual = LinkedHashMap<Pair<String, RuleBucket>, Boolean>()

    monthTxs.forEach { tx ->
        if (tx.type == TransactionType.INCOME) {
            if (!tx.category.equals("Adjustment", ignoreCase = true) &&
                !tx.subcategory.equals("Adjustment", ignoreCase = true) &&
                !tx.subcategory.equals("Reconciliation", ignoreCase = true)
            ) {
                loggedIncome += tx.amount
            }
            return@forEach
        }

        // Exclude balance adjustments, credit card bill payoffs, and lend-money to prevent double-counting
        if (FinancialIntegrityValidator.isCreditCardPayment(tx) ||
            tx.category.trim().equals("Adjustment", ignoreCase = true) ||
            tx.subcategory.trim().equals("Adjustment", ignoreCase = true) ||
            tx.subcategory.trim().equals("Reconciliation", ignoreCase = true) ||
            tx.category.trim().equals("Lend Money", ignoreCase = true) ||
            tx.type == TransactionType.LEND ||
            tx.type == TransactionType.BORROW
        ) {
            return@forEach
        }

        val txSavedNature = extractSpendingNature(tx.notes)
        val txMarkedInternal = tx.type == TransactionType.TRANSFER && extractExplicitTransferNeutral(tx.notes)
        if (txMarkedInternal) {
            // Transfer explicitly marked Internal / wallet-to-wallet move
            return@forEach
        }

        val savingsTransfer = isSavingsTransferTransaction(tx, accountsById)
        val isTransferWithNature = tx.type == TransactionType.TRANSFER && txSavedNature != null
        val isRegularInternalTransfer = tx.type == TransactionType.TRANSFER && !savingsTransfer && !isTransferWithNature
        if (isRegularInternalTransfer) {
            // Moving money between two spending wallets is neither spending nor new savings
            return@forEach
        }

        val isDebtRepayment = tx.type == TransactionType.EXPENSE &&
            tx.category.trim().equals("Debt Repayment", ignoreCase = true)

        val isCountableExpense = tx.type == TransactionType.EXPENSE &&
            (FinancialIntegrityValidator.isEligibleExpense(tx) || isDebtRepayment)

        if (!savingsTransfer && !isTransferWithNature && !isCountableExpense) {
            return@forEach
        }

        val rawCategory = when {
            tx.type == TransactionType.TRANSFER && txSavedNature == SpendingNature.NEEDS ->
                if (isBn) "ট্রান্সফার (প্রয়োজন)" else "Transfer (Needs)"
            tx.type == TransactionType.TRANSFER && txSavedNature == SpendingNature.WANTS ->
                if (isBn) "ট্রান্সফার (চাহিদা)" else "Transfer (Wants)"
            savingsTransfer || (tx.type == TransactionType.TRANSFER && txSavedNature == SpendingNature.SAVINGS_DEBT) ->
                if (isBn) "সঞ্চয় ও ডিপিএস" else "Savings & DPS"
            tx.category.isNotBlank() -> tx.category.trim()
            else -> if (isBn) "অন্যান্য খরচ" else "Other Expenses"
        }
        val key = when {
            tx.type == TransactionType.TRANSFER && txSavedNature == SpendingNature.NEEDS -> "__transfer_needs__"
            tx.type == TransactionType.TRANSFER && txSavedNature == SpendingNature.WANTS -> "__transfer_wants__"
            savingsTransfer || (tx.type == TransactionType.TRANSFER && txSavedNature == SpendingNature.SAVINGS_DEBT) ->
                "__savings_transfer__"
            else -> normalizeRuleCategoryKey(rawCategory)
        }

        // Strict priority without double-counting:
        // 1. Per-transaction Spending/Transfer Nature saved from Transaction Entry
        // 2. User's Rule planner category override
        // 3. Shared category default mapping
        val manualCategoryBucket = overrides[key]
        val resolvedBucket = txSavedNature?.toRuleBucket()
            ?: manualCategoryBucket
            ?: defaultBucketForCategory(rawCategory, isSavingsTransfer = savingsTransfer)

        when (resolvedBucket) {
            RuleBucket.NEEDS -> needsTotal += tx.amount
            RuleBucket.WANTS -> wantsTotal += tx.amount
            RuleBucket.SAVINGS_DEBT -> savingsDebtTotal += tx.amount
        }

        val rowKey = key to resolvedBucket
        rowAmounts[rowKey] = (rowAmounts[rowKey] ?: 0.0) + tx.amount
        rowCounts[rowKey] = (rowCounts[rowKey] ?: 0) + 1
        rowDisplayNames.putIfAbsent(rowKey, rawCategory)
        if (manualCategoryBucket != null || txSavedNature != null) {
            rowIsManual[rowKey] = true
        }
    }

    val summaries = rowAmounts.entries
        .map { (rowKey, amt) ->
            val (catKey, bucket) = rowKey
            RuleCategorySummary(
                categoryKey = catKey,
                displayName = rowDisplayNames[rowKey] ?: catKey,
                amount = amt,
                txCount = rowCounts[rowKey] ?: 1,
                bucket = bucket,
                isManualOverride = rowIsManual[rowKey] == true
            )
        }
        .sortedByDescending { it.amount }

    return RuleMonthSnapshot(
        loggedIncome = loggedIncome,
        actualNeeds = needsTotal,
        actualWants = wantsTotal,
        actualSavingsDebt = savingsDebtTotal,
        categories = summaries
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Rule503020PlannerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val allCategories by viewModel.categories.collectAsState()

    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val billingCycleStartDay = extendedSettings.effectiveBillingCycleStartDay
    val billingCycleDurationDays = extendedSettings.effectiveBillingCycleDurationDays
    val billingCycleEndDay = extendedSettings.effectiveBillingCycleEndDay

    val needsColor = MaterialTheme.colorScheme.primary
    val wantsColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val savingsColor = semanticIncomeColor(isDark)
    val expenseColor = semanticExpenseColor(isDark)

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isImeVisible = WindowInsets.isImeVisible

    // Active billing cycle selection (defaults to current cycle; allows checking prior cycles)
    val (currentYear, currentMonth) = remember(billingCycleStartDay) {
        FinancialIntegrityValidator.resolveActiveBillingCycleAnchor(billingCycleStartDay)
    }
    var monthOffset by remember(billingCycleStartDay) { mutableIntStateOf(0) } // 0 = current cycle, -1 = last cycle, etc.

    val (selectedYear, selectedMonth) = remember(currentYear, currentMonth, monthOffset) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
        cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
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

    val periodLabel = remember(selectedYear, selectedMonth, selectedCyclePeriod, language, isBn) {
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
            val raw = SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
            DateFormatter.localizeText(raw, language)
        }
    }

    // Persisted custom ratio (defaults to 50/30/20)
    val initialRatio = remember { UserSettingsPreferences.loadRulePlannerRatio(context) }
    var needsPct by remember { mutableIntStateOf(initialRatio.first) }
    var wantsPct by remember { mutableIntStateOf(initialRatio.second) }
    var savingsPct by remember { mutableIntStateOf(initialRatio.third) }

    // Persisted manual category bucket overrides
    var bucketOverrides by remember {
        mutableStateOf(
            UserSettingsPreferences.loadRulePlannerBucketOverrides(context)
                .mapNotNull { (k, v) -> RuleBucket.fromKey(v)?.let { k to it } }
                .toMap()
        )
    }

    fun updateCategoryBucketOverride(categoryKey: String, newBucket: RuleBucket?) {
        val next = LinkedHashMap(bucketOverrides)
        if (newBucket == null) {
            next.remove(categoryKey)
        } else {
            next[categoryKey] = newBucket
        }
        bucketOverrides = next
        UserSettingsPreferences.saveRulePlannerBucketOverrides(
            context,
            next.mapValues { it.value.name }
        )
        viewModel.reassignRuleCategoryNature(
            categoryKey = categoryKey,
            year = selectedYear,
            monthZeroBased = selectedMonth,
            newNature = newBucket?.toSpendingNature()
        )
    }

    // Real-time snapshot for selected billing cycle
    val monthSnapshot = remember(
        transactions,
        accounts,
        selectedYear,
        selectedMonth,
        billingCycleStartDay,
        billingCycleDurationDays,
        billingCycleEndDay,
        bucketOverrides,
        isBn
    ) {
        buildRuleMonthSnapshot(
            transactions = transactions,
            accounts = accounts,
            year = selectedYear,
            monthZeroBased = selectedMonth,
            billingCycleStartDay = billingCycleStartDay,
            billingCycleDurationDays = billingCycleDurationDays,
            billingCycleEndDay = billingCycleEndDay,
            overrides = bucketOverrides,
            isBn = isBn
        )
    }

    // Planned/custom income expression (blank = auto-sync with real logged income for selected month)
    var customIncomeExpr by remember { mutableStateOf("") }
    var isUsingCustomIncome by remember { mutableStateOf(false) }

    // Modal overlay states
    var selectedBucketFilter by remember { mutableStateOf<RuleBucket?>(null) }
    var categoryBeingReassigned by remember { mutableStateOf<RuleCategorySummary?>(null) }
    var showRatioSheet by remember { mutableStateOf(false) }

    // Draft strings for ratio sheet calculator editing
    var draftNeedsExpr by remember { mutableStateOf(needsPct.toString()) }
    var draftWantsExpr by remember { mutableStateOf(wantsPct.toString()) }
    var draftSavingsExpr by remember { mutableStateOf(savingsPct.toString()) }

    var activeCalcTarget by remember { mutableStateOf<RuleCalcTarget?>(null) }
    var lastCalcAlignTop by remember { mutableStateOf(false) }

    val activeIncome = remember(isUsingCustomIncome, customIncomeExpr, monthSnapshot.loggedIncome) {
        if (isUsingCustomIncome) {
            CalculatorEvaluator.evaluate(customIncomeExpr).coerceAtLeast(0.0)
        } else {
            monthSnapshot.loggedIncome
        }
    }

    fun getCalcExpression(target: RuleCalcTarget): String = when (target) {
        RuleCalcTarget.INCOME -> customIncomeExpr
        RuleCalcTarget.NEEDS_PCT -> draftNeedsExpr
        RuleCalcTarget.WANTS_PCT -> draftWantsExpr
        RuleCalcTarget.SAVINGS_PCT -> draftSavingsExpr
    }

    fun setCalcExpression(target: RuleCalcTarget, expr: String) {
        when (target) {
            RuleCalcTarget.INCOME -> {
                customIncomeExpr = expr
                isUsingCustomIncome = true
            }
            RuleCalcTarget.NEEDS_PCT -> draftNeedsExpr = expr
            RuleCalcTarget.WANTS_PCT -> draftWantsExpr = expr
            RuleCalcTarget.SAVINGS_PCT -> draftSavingsExpr = expr
        }
    }

    fun commitAndCloseCalculator() {
        val current = activeCalcTarget ?: return
        val evaluated = CalculatorEvaluator.evaluate(getCalcExpression(current)).coerceAtLeast(0.0)
        when (current) {
            RuleCalcTarget.INCOME -> {
                val formatted = formatPlannerNumericInput(evaluated)
                customIncomeExpr = formatted
                isUsingCustomIncome = formatted.isNotBlank()
            }
            RuleCalcTarget.NEEDS_PCT -> draftNeedsExpr = evaluated.roundToInt().coerceIn(0, 100).toString()
            RuleCalcTarget.WANTS_PCT -> draftWantsExpr = evaluated.roundToInt().coerceIn(0, 100).toString()
            RuleCalcTarget.SAVINGS_PCT -> draftSavingsExpr = evaluated.roundToInt().coerceIn(0, 100).toString()
        }
        activeCalcTarget = null
    }

    fun openCalculatorFor(target: RuleCalcTarget) {
        keyboardController?.hide()
        focusManager.clearFocus()
        if (activeCalcTarget != null && activeCalcTarget != target) {
            commitAndCloseCalculator()
        }
        if (target == RuleCalcTarget.INCOME && !isUsingCustomIncome) {
            customIncomeExpr = formatPlannerNumericInput(monthSnapshot.loggedIncome)
            isUsingCustomIncome = true
        }
        lastCalcAlignTop = target != RuleCalcTarget.INCOME
        activeCalcTarget = target
    }

    // Strict smart Back priority: Calculator -> Soft Keyboard/Focus -> Modal Sheet -> Navigate Back
    val handleSmartBack: () -> Unit = {
        when {
            activeCalcTarget != null -> commitAndCloseCalculator()
            isImeVisible -> {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
            categoryBeingReassigned != null -> categoryBeingReassigned = null
            showRatioSheet -> showRatioSheet = false
            else -> onBack()
        }
    }

    BackHandler(enabled = true) {
        handleSmartBack()
    }

    val needsTarget = activeIncome * (needsPct / 100.0)
    val wantsTarget = activeIncome * (wantsPct / 100.0)
    val savingsTarget = activeIncome * (savingsPct / 100.0)

    var isCategoryBreakdownExpanded by remember { mutableStateOf(false) }

    val filteredCategories = remember(monthSnapshot.categories, selectedBucketFilter) {
        if (selectedBucketFilter == null) {
            monthSnapshot.categories
        } else {
            monthSnapshot.categories.filter { it.bucket == selectedBucketFilter }
        }
    }

    // Fallback default mapping preview when month has no transactions yet
    val defaultMappingPreview = remember(allCategories, bucketOverrides, language) {
        allCategories
            .filter { !it.isIncome && !it.isTransfer && it.isActive }
            .take(8)
            .map { cat ->
                val name = cat.getDisplayName(language)
                val key = normalizeRuleCategoryKey(cat.name)
                val manual = bucketOverrides[key]
                RuleCategorySummary(
                    categoryKey = key,
                    displayName = name,
                    amount = 0.0,
                    txCount = 0,
                    bucket = manual ?: defaultBucketForCategory(cat.name),
                    isManualOverride = manual != null
                )
            }
    }

    val listState = rememberLazyListState()
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 6.dp
    )

    val calcFieldLabel = when (activeCalcTarget) {
        RuleCalcTarget.INCOME -> if (isBn) "মাসিক আয়" else "Monthly Income"
        RuleCalcTarget.NEEDS_PCT -> if (isBn) "প্রয়োজন (%)" else "Needs (%)"
        RuleCalcTarget.WANTS_PCT -> if (isBn) "চাহিদা (%)" else "Wants (%)"
        RuleCalcTarget.SAVINGS_PCT -> if (isBn) "সঞ্চয় ও ঋণ (%)" else "Savings & Debt (%)"
        null -> ""
    }
    val calcSymbol = if (activeCalcTarget == RuleCalcTarget.INCOME) currencySymbol else ""

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("rule_503020_planner_screen")
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                ),
            contentPadding = scrollLayout.contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Period & Monthly Income Card (Live Synced + In-App Calculator Editable)
            item(key = "rule_income_input_card") {
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        // Compact period selector row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val incomeLabel = if (isBn) "মাসিক আয়" else "Monthly Income"
                            Text(
                                text = incomeLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = bilingualFontFamily(incomeLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                )
                            )

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.65f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .clickable { monthOffset -= 1 }
                                            .testTag("rule_planner_prev_month")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = if (isBn) "আগের মাস" else "Previous month",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = periodLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(periodLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = monthOffset < 0) {
                                                if (monthOffset < 0) monthOffset += 1
                                            }
                                            .testTag("rule_planner_next_month")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = if (isBn) "পরের মাস" else "Next month",
                                            tint = MaterialTheme.colorScheme.onSurface.copy(
                                                alpha = if (monthOffset < 0) 1f else 0.28f
                                            ),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Tappable Income Box -> Opens In-App Calculator
                        val isEditingIncome = activeCalcTarget == RuleCalcTarget.INCOME
                        val displayIncome = when {
                            isEditingIncome && customIncomeExpr.isNotBlank() -> {
                                "$currencySymbol${formatCalculatorDisplayExpression(customIncomeExpr, language)}"
                            }
                            activeIncome > 0.0 -> {
                                CurrencyFormatter.format(activeIncome, currencySymbol, language = language)
                            }
                            else -> if (isBn) "আয় লিখুন" else "Enter income"
                        }
                        val hasIncome = activeIncome > 0.0 || (isEditingIncome && customIncomeExpr.isNotBlank())

                        Surface(
                            onClick = { openCalculatorFor(RuleCalcTarget.INCOME) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isEditingIncome) {
                                needsColor.copy(alpha = if (isDark) 0.16f else 0.08f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.36f else 0.52f)
                            },
                            border = BorderStroke(
                                width = if (isEditingIncome) 1.5.dp else 0.9.dp,
                                color = if (isEditingIncome) needsColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("rule_503020_income_input")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = displayIncome,
                                    style = if (hasIncome) {
                                        MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = bilingualFontFamily(displayIncome, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 24.sp,
                                            color = if (isEditingIncome) needsColor else MaterialTheme.colorScheme.onSurface,
                                            fontFeatureSettings = "tnum"
                                        )
                                    } else {
                                        MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = bilingualFontFamily(displayIncome, OutfitFontFamily),
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                        )
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp)
                                )

                                Surface(
                                    shape = CircleShape,
                                    color = needsColor.copy(alpha = if (isDark) 0.22f else 0.12f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Calculate,
                                            contentDescription = if (isBn) "ক্যালকুলেটর খুলুন" else "Open calculator",
                                            tint = needsColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (isUsingCustomIncome && monthSnapshot.loggedIncome > 0.0) {
                            Surface(
                                onClick = {
                                    activeCalcTarget = null
                                    isUsingCustomIncome = false
                                    customIncomeExpr = ""
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = savingsColor.copy(alpha = if (isDark) 0.18f else 0.11f),
                                modifier = Modifier.testTag("rule_503020_use_month_income_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Payments,
                                        contentDescription = null,
                                        tint = savingsColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    val formatted = CurrencyFormatter.format(monthSnapshot.loggedIncome, currencySymbol, language = language)
                                    val chipLabel = if (isBn) {
                                        "লগকৃত আয় ($formatted)"
                                    } else {
                                        "Use logged ($formatted)"
                                    }
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(chipLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            color = savingsColor,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Target Split Bar + Custom Ratio Trigger
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (needsPct > 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight(needsPct.toFloat())
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(needsColor)
                                    )
                                }
                                if (wantsPct > 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight(wantsPct.toFloat())
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(wantsColor)
                                    )
                                }
                                if (savingsPct > 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight(savingsPct.toFloat())
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(savingsColor)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SplitLegendDot(
                                    color = needsColor,
                                    text = "${RuleBucket.NEEDS.shortLabel(isBn)} ${CurrencyFormatter.formatPercent(needsPct, language)}"
                                )
                                SplitLegendDot(
                                    color = wantsColor,
                                    text = "${RuleBucket.WANTS.shortLabel(isBn)} ${CurrencyFormatter.formatPercent(wantsPct, language)}"
                                )
                                SplitLegendDot(
                                    color = savingsColor,
                                    text = "${RuleBucket.SAVINGS_DEBT.shortLabel(isBn)} ${CurrencyFormatter.formatPercent(savingsPct, language)}"
                                )
                            }
                        }
                    }
                }
            }

            // 2. Three Real-Time Bucket Cards (Target + Actual + Remaining/Over + Progress)
            item(key = "rule_needs_card") {
                LiveRuleBucketCard(
                    title = RuleBucket.NEEDS.label(isBn),
                    percent = needsPct,
                    targetAmount = needsTarget,
                    actualAmount = monthSnapshot.actualNeeds,
                    currencySymbol = currencySymbol,
                    language = language,
                    icon = Icons.Default.Home,
                    accentColor = needsColor,
                    overColor = expenseColor,
                    isGoalBucket = false,
                    isSelected = selectedBucketFilter == RuleBucket.NEEDS,
                    onClick = {
                        selectedBucketFilter = if (selectedBucketFilter == RuleBucket.NEEDS) null else RuleBucket.NEEDS
                    },
                    testTag = "rule_503020_needs_card"
                )
            }

            item(key = "rule_wants_card") {
                LiveRuleBucketCard(
                    title = RuleBucket.WANTS.label(isBn),
                    percent = wantsPct,
                    targetAmount = wantsTarget,
                    actualAmount = monthSnapshot.actualWants,
                    currencySymbol = currencySymbol,
                    language = language,
                    icon = Icons.Default.ShoppingBag,
                    accentColor = wantsColor,
                    overColor = expenseColor,
                    isGoalBucket = false,
                    isSelected = selectedBucketFilter == RuleBucket.WANTS,
                    onClick = {
                        selectedBucketFilter = if (selectedBucketFilter == RuleBucket.WANTS) null else RuleBucket.WANTS
                    },
                    testTag = "rule_503020_wants_card"
                )
            }

            item(key = "rule_savings_card") {
                LiveRuleBucketCard(
                    title = RuleBucket.SAVINGS_DEBT.label(isBn),
                    percent = savingsPct,
                    targetAmount = savingsTarget,
                    actualAmount = monthSnapshot.actualSavingsDebt,
                    currencySymbol = currencySymbol,
                    language = language,
                    icon = Icons.Default.Savings,
                    accentColor = savingsColor,
                    overColor = savingsColor,
                    isGoalBucket = true,
                    isSelected = selectedBucketFilter == RuleBucket.SAVINGS_DEBT,
                    onClick = {
                        selectedBucketFilter = if (selectedBucketFilter == RuleBucket.SAVINGS_DEBT) null else RuleBucket.SAVINGS_DEBT
                    },
                    testTag = "rule_503020_savings_card"
                )
            }

            // 3. Real-Time Summary Card (Concise Metrics + Actual Split)
            item(key = "rule_live_summary_card") {
                val trackedTotal = monthSnapshot.totalTracked
                val unallocated = activeIncome - trackedTotal
                val actualNeedsShare = if (activeIncome > 0.0) ((monthSnapshot.actualNeeds / activeIncome) * 100.0).roundToInt() else 0
                val actualWantsShare = if (activeIncome > 0.0) ((monthSnapshot.actualWants / activeIncome) * 100.0).roundToInt() else 0
                val actualSavingsShare = if (activeIncome > 0.0) ((monthSnapshot.actualSavingsDebt / activeIncome) * 100.0).roundToInt() else 0

                val isOverAnySpend = activeIncome > 0.0 &&
                    (monthSnapshot.actualNeeds > needsTarget || monthSnapshot.actualWants > wantsTarget)

                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("rule_planner_summary_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val title = if (isBn) "রিয়েল-টাইম সারাংশ" else "Real-Time Summary"
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            val badgeText = if (isOverAnySpend) {
                                if (isBn) "সীমা অতিক্রম" else "Attention"
                            } else if (activeIncome > 0.0) {
                                if (isBn) "ভারসাম্যপূর্ণ" else "Balanced"
                            } else {
                                if (isBn) "অপেক্ষমাণ" else "Ready"
                            }
                            val badgeColor = if (isOverAnySpend) expenseColor else savingsColor
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = badgeColor.copy(alpha = if (isDark) 0.20f else 0.12f)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(badgeText, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = badgeColor
                                    ),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val trackedLabel = if (isBn) "মোট হিসাব" else "Tracked"
                                val trackedVal = CurrencyFormatter.format(trackedTotal, currencySymbol, language = language)
                                Text(
                                    text = trackedLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(trackedLabel, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = trackedVal,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = bilingualFontFamily(trackedVal, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                val remLabel = if (unallocated >= 0.0) {
                                    if (isBn) "অবশিষ্ট" else "Remaining"
                                } else {
                                    if (isBn) "অতিরিক্ত" else "Over income"
                                }
                                val remVal = CurrencyFormatter.format(kotlin.math.abs(unallocated), currencySymbol, language = language)
                                val displayRem = if (activeIncome > 0.0) {
                                    if (unallocated < 0.0) "-$remVal" else remVal
                                } else "—"
                                Text(
                                    text = remLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(remLabel, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = displayRem,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = bilingualFontFamily(displayRem, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            activeIncome <= 0.0 -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                            unallocated < 0.0 -> expenseColor
                                            else -> savingsColor
                                        },
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        }

                        if (activeIncome > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.36f else 0.52f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SplitLegendDot(
                                        color = needsColor,
                                        text = "${RuleBucket.NEEDS.shortLabel(isBn)} ${CurrencyFormatter.formatPercent(actualNeedsShare, language)}"
                                    )
                                    SplitLegendDot(
                                        color = wantsColor,
                                        text = "${RuleBucket.WANTS.shortLabel(isBn)} ${CurrencyFormatter.formatPercent(actualWantsShare, language)}"
                                    )
                                    SplitLegendDot(
                                        color = savingsColor,
                                        text = "${RuleBucket.SAVINGS_DEBT.shortLabel(isBn)} ${CurrencyFormatter.formatPercent(actualSavingsShare, language)}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Category Breakdown & Manual Bucket Assignment Card (Collapsed by default)
            item(key = "rule_category_breakdown_card") {
                val hasActiveData = monthSnapshot.categories.isNotEmpty()
                val totalCategoryCount = if (hasActiveData) monthSnapshot.categories.size else defaultMappingPreview.size
                val displayedList = if (hasActiveData) {
                    filteredCategories
                } else {
                    if (selectedBucketFilter == null) defaultMappingPreview
                    else defaultMappingPreview.filter { it.bucket == selectedBucketFilter }
                }
                val arrowRotation by animateFloatAsState(
                    targetValue = if (isCategoryBreakdownExpanded) 180f else 0f,
                    animationSpec = tween(durationMillis = 200),
                    label = "rule_category_breakdown_arrow"
                )

                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("rule_planner_category_breakdown_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        val heading = if (hasActiveData) {
                            if (isBn) "ক্যাটাগরি বিভাজন" else "Category Breakdown"
                        } else {
                            if (isBn) "ক্যাটাগরি ম্যাপিং" else "Category Mapping"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    isCategoryBreakdownExpanded = !isCategoryBreakdownExpanded
                                }
                                .padding(vertical = 4.dp)
                                .testTag("rule_planner_category_breakdown_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = heading,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = bilingualFontFamily(heading, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (totalCategoryCount > 0) {
                                    val countBadge = CurrencyFormatter.formatNumber(totalCategoryCount, language)
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = needsColor.copy(alpha = if (isDark) 0.18f else 0.10f)
                                    ) {
                                        Text(
                                            text = countBadge,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(countBadge, OutfitFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                color = needsColor,
                                                fontSize = 11.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.65f),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = if (isCategoryBreakdownExpanded) {
                                            if (isBn) "সংকুচিত করুন" else "Collapse category breakdown"
                                        } else {
                                            if (isBn) "বিস্তারিত দেখুন" else "Expand category breakdown"
                                        },
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .rotate(arrowRotation)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isCategoryBreakdownExpanded,
                            enter = expandVertically(animationSpec = tween(durationMillis = 220)) +
                                fadeIn(animationSpec = tween(durationMillis = 180)),
                            exit = shrinkVertically(animationSpec = tween(durationMillis = 180)) +
                                fadeOut(animationSpec = tween(durationMillis = 140))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Filter pills: All / Needs / Wants / Savings
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    item(key = "filter_all") {
                                        val selected = selectedBucketFilter == null
                                        val label = if (isBn) "সব" else "All"
                                        BucketFilterChip(
                                            label = label,
                                            selected = selected,
                                            accent = needsColor,
                                            onClick = { selectedBucketFilter = null }
                                        )
                                    }
                                    items(RuleBucket.entries, key = { it.name }) { bucket ->
                                        val selected = selectedBucketFilter == bucket
                                        val accent = when (bucket) {
                                            RuleBucket.NEEDS -> needsColor
                                            RuleBucket.WANTS -> wantsColor
                                            RuleBucket.SAVINGS_DEBT -> savingsColor
                                        }
                                        BucketFilterChip(
                                            label = bucket.shortLabel(isBn),
                                            selected = selected,
                                            accent = accent,
                                            onClick = {
                                                selectedBucketFilter = if (selected) null else bucket
                                            }
                                        )
                                    }
                                }

                                if (displayedList.isEmpty()) {
                                    val emptyMsg = if (isBn) "কোনো ক্যাটাগরি নেই" else "No categories"
                                    Text(
                                        text = emptyMsg,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = bilingualFontFamily(emptyMsg, OutfitFontFamily),
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                        ),
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                } else {
                                    displayedList.forEachIndexed { index, item ->
                                        val bucketColor = when (item.bucket) {
                                            RuleBucket.NEEDS -> needsColor
                                            RuleBucket.WANTS -> wantsColor
                                            RuleBucket.SAVINGS_DEBT -> savingsColor
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    if (activeCalcTarget != null) commitAndCloseCalculator()
                                                    categoryBeingReassigned = item
                                                }
                                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                                .testTag("rule_category_row_${item.categoryKey}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.displayName,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFamily = bilingualFontFamily(item.displayName, OutfitFontFamily),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (item.txCount > 0) {
                                                    val countStr = CurrencyFormatter.formatNumber(item.txCount, language)
                                                    val meta = if (isBn) "$countStr লেনদেন" else "${item.txCount} ${if (item.txCount == 1) "entry" else "entries"}"
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = bilingualFontFamily(meta, OutfitFontFamily),
                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                                                            fontSize = 11.sp
                                                        )
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (item.amount > 0.0) {
                                                    val amtStr = CurrencyFormatter.format(item.amount, currencySymbol, language = language)
                                                    Text(
                                                        text = amtStr,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontFamily = bilingualFontFamily(amtStr, OutfitFontFamily),
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            fontFeatureSettings = "tnum"
                                                        )
                                                    )
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = bucketColor.copy(alpha = if (isDark) 0.20f else 0.12f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        val bLabel = item.bucket.shortLabel(isBn)
                                                        Text(
                                                            text = bLabel,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFamily = bilingualFontFamily(bLabel, OutfitFontFamily),
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = bucketColor,
                                                                fontSize = 10.5.sp
                                                            )
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.SwapHoriz,
                                                            contentDescription = if (isBn) "গ্রুপ বদলান" else "Change bucket",
                                                            tint = bucketColor,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (index < displayedList.lastIndex) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "rule_bottom_spacer") {
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        // Fixed frosted header
        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "rule_503020_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        onClick = handleSmartBack,
                        shape = CircleShape,
                        color = BentoCardDefaults.containerColor(isDark),
                        border = BentoCardDefaults.borderStroke(isDark),
                        shadowElevation = BentoCardDefaults.DefaultElevation,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("rule_503020_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (isBn) "পেছনে যান" else "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    val headerTitle = AppStrings.t("rule_503020_planner", language)
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(headerTitle, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 18.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isUsingCustomIncome) {
                        Surface(
                            onClick = {
                                activeCalcTarget = null
                                isUsingCustomIncome = false
                                customIncomeExpr = ""
                            },
                            shape = CircleShape,
                            color = BentoCardDefaults.containerColor(isDark),
                            border = BentoCardDefaults.borderStroke(isDark),
                            shadowElevation = BentoCardDefaults.DefaultElevation,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("rule_503020_reset_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = if (isBn) "রিসেট করুন" else "Reset",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            if (activeCalcTarget != null) commitAndCloseCalculator()
                            draftNeedsExpr = needsPct.toString()
                            draftWantsExpr = wantsPct.toString()
                            draftSavingsExpr = savingsPct.toString()
                            showRatioSheet = true
                        },
                        shape = CircleShape,
                        color = BentoCardDefaults.containerColor(isDark),
                        border = BentoCardDefaults.borderStroke(isDark),
                        shadowElevation = BentoCardDefaults.DefaultElevation,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("rule_planner_customize_ratio_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = if (isBn) "অনুপাত কাস্টমাইজ করুন" else "Customize split",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // Overlay 1: Category Bucket Reassignment Sheet (zIndex 6-7, below CalculatorKeypad)
        val targetCategory = categoryBeingReassigned
        if (targetCategory != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(6f)
                    .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { categoryBeingReassigned = null }
            )
        }
        AnimatedVisibility(
            visible = targetCategory != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(7f)
        ) {
            targetCategory?.let { cat ->
                Surface(
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .testTag("rule_reassign_sheet")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val title = cat.displayName
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        RuleBucket.entries.forEach { bucket ->
                            val isSelected = cat.bucket == bucket
                            val accent = when (bucket) {
                                RuleBucket.NEEDS -> needsColor
                                RuleBucket.WANTS -> wantsColor
                                RuleBucket.SAVINGS_DEBT -> savingsColor
                            }
                            Surface(
                                onClick = {
                                    updateCategoryBucketOverride(cat.categoryKey, bucket)
                                    categoryBeingReassigned = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) accent.copy(alpha = if (isDark) 0.20f else 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.3.dp else 0.7.dp,
                                    color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("rule_assign_option_${bucket.name.lowercase(Locale.US)}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val label = bucket.label(isBn)
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (cat.isManualOverride) {
                            val resetLabel = if (isBn) "ডিফল্টে ফিরিয়ে আনুন" else "Reset to default"
                            Surface(
                                onClick = {
                                    updateCategoryBucketOverride(cat.categoryKey, null)
                                    categoryBeingReassigned = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = resetLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(resetLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Overlay 2: Customize Ratio Sheet (zIndex 6-7, below CalculatorKeypad so tapping % opens Calculator cleanly)
        if (showRatioSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(6f)
                    .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showRatioSheet = false }
            )
        }
        AnimatedVisibility(
            visible = showRatioSheet,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(7f)
        ) {
            val dN = CalculatorEvaluator.evaluate(draftNeedsExpr).roundToInt().coerceIn(0, 100)
            val dW = CalculatorEvaluator.evaluate(draftWantsExpr).roundToInt().coerceIn(0, 100)
            val dS = CalculatorEvaluator.evaluate(draftSavingsExpr).roundToInt().coerceIn(0, 100)
            val sumPct = dN + dW + dS
            val isValidSum = sumPct == 100

            Surface(
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .testTag("rule_ratio_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    val sheetTitle = if (isBn) "বণ্টন অনুপাত" else "Rule Split"
                    Text(
                        text = sheetTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(sheetTitle, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )

                    // Quick presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple(50, 30, 20),
                            Triple(60, 20, 20),
                            Triple(70, 20, 10)
                        ).forEach { (n, w, s) ->
                            val selected = dN == n && dW == w && dS == s
                            val rawLabel = "$n/$w/$s"
                            val chipLabel = if (isBn) CurrencyFormatter.convertToBanglaDigits(rawLabel) else rawLabel
                            Surface(
                                onClick = {
                                    draftNeedsExpr = n.toString()
                                    draftWantsExpr = w.toString()
                                    draftSavingsExpr = s.toString()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) needsColor.copy(alpha = if (isDark) 0.22f else 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    width = if (selected) 1.2.dp else 0.7.dp,
                                    color = if (selected) needsColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(chipLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) needsColor else MaterialTheme.colorScheme.onSurface,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }
                    }

                    PlanToolCustomValueField(
                        label = RuleBucket.NEEDS.label(isBn),
                        displayText = CurrencyFormatter.formatPercent(dN, language),
                        hasValue = true,
                        isActive = activeCalcTarget == RuleCalcTarget.NEEDS_PCT,
                        language = language,
                        accentColor = needsColor,
                        onClick = { openCalculatorFor(RuleCalcTarget.NEEDS_PCT) },
                        testTag = "rule_ratio_needs_input"
                    )
                    PlanToolCustomValueField(
                        label = RuleBucket.WANTS.label(isBn),
                        displayText = CurrencyFormatter.formatPercent(dW, language),
                        hasValue = true,
                        isActive = activeCalcTarget == RuleCalcTarget.WANTS_PCT,
                        language = language,
                        accentColor = wantsColor,
                        onClick = { openCalculatorFor(RuleCalcTarget.WANTS_PCT) },
                        testTag = "rule_ratio_wants_input"
                    )
                    PlanToolCustomValueField(
                        label = RuleBucket.SAVINGS_DEBT.label(isBn),
                        displayText = CurrencyFormatter.formatPercent(dS, language),
                        hasValue = true,
                        isActive = activeCalcTarget == RuleCalcTarget.SAVINGS_PCT,
                        language = language,
                        accentColor = savingsColor,
                        onClick = { openCalculatorFor(RuleCalcTarget.SAVINGS_PCT) },
                        testTag = "rule_ratio_savings_input"
                    )

                    val totalLine = if (isValidSum) {
                        if (isBn) "মোট: ${CurrencyFormatter.formatPercent(sumPct, language)}" else "Total: $sumPct%"
                    } else {
                        if (isBn) "মোট: ${CurrencyFormatter.formatPercent(sumPct, language)} / ১০০%" else "Total: $sumPct% / 100%"
                    }
                    Text(
                        text = totalLine,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bilingualFontFamily(totalLine, OutfitFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isValidSum) savingsColor else expenseColor,
                            fontFeatureSettings = "tnum"
                        )
                    )

                    Surface(
                        onClick = {
                            if (isValidSum) {
                                needsPct = dN
                                wantsPct = dW
                                savingsPct = dS
                                UserSettingsPreferences.saveRulePlannerRatio(context, dN, dW, dS)
                                showRatioSheet = false
                            }
                        },
                        enabled = isValidSum,
                        shape = RoundedCornerShape(14.dp),
                        color = if (isValidSum) needsColor else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("rule_ratio_apply_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val saveText = if (isBn) "অনুপাত প্রয়োগ করুন" else "Apply Split"
                            Text(
                                text = saveText,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = bilingualFontFamily(saveText, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isValidSum) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                )
                            )
                        }
                    }
                }
            }
        }

        // Overlay 3: In-App Calculator Keypad (zIndex 12, always above modal sheets; top-aligned for Rule Split %)
        PlanToolCalculatorOverlay(
            visible = activeCalcTarget != null,
            fieldLabel = calcFieldLabel,
            expression = activeCalcTarget?.let(::getCalcExpression).orEmpty(),
            currencySymbol = calcSymbol,
            language = language,
            alignTop = lastCalcAlignTop,
            onExpressionChange = { nextExpr ->
                activeCalcTarget?.let { setCalcExpression(it, nextExpr) }
            },
            onDone = { evaluated ->
                activeCalcTarget?.let { target ->
                    when (target) {
                        RuleCalcTarget.INCOME -> {
                            val formatted = formatPlannerNumericInput(evaluated.coerceAtLeast(0.0))
                            customIncomeExpr = formatted
                            isUsingCustomIncome = formatted.isNotBlank()
                        }
                        RuleCalcTarget.NEEDS_PCT -> draftNeedsExpr = evaluated.roundToInt().coerceIn(0, 100).toString()
                        RuleCalcTarget.WANTS_PCT -> draftWantsExpr = evaluated.roundToInt().coerceIn(0, 100).toString()
                        RuleCalcTarget.SAVINGS_PCT -> draftSavingsExpr = evaluated.roundToInt().coerceIn(0, 100).toString()
                    }
                }
                activeCalcTarget = null
            },
            onDismiss = { commitAndCloseCalculator() }
        )
    }
}

@Composable
private fun SplitLegendDot(
    color: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = bilingualFontFamily(text, OutfitFontFamily),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                fontSize = 11.sp,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
private fun BucketFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = if (isDark) 0.22f else 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.40f else 0.58f),
        border = BorderStroke(
            width = if (selected) 1.dp else 0.6.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
            ),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun LiveRuleBucketCard(
    title: String,
    percent: Int,
    targetAmount: Double,
    actualAmount: Double,
    currencySymbol: String,
    language: AppLanguage,
    icon: ImageVector,
    accentColor: Color,
    overColor: Color,
    isGoalBucket: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isBn = language == AppLanguage.BANGLA
    val pctText = CurrencyFormatter.formatPercent(percent, language)

    val hasTarget = targetAmount > 0.0
    val progress = if (hasTarget) (actualAmount / targetAmount).toFloat().coerceIn(0f, 1f) else 0f
    val isOver = !isGoalBucket && hasTarget && actualAmount > targetAmount
    val isGoalMet = isGoalBucket && hasTarget && actualAmount >= targetAmount
    val barColor = if (isOver) overColor else accentColor

    val actualStr = CurrencyFormatter.format(actualAmount, currencySymbol, language = language)
    val targetStr = CurrencyFormatter.format(targetAmount, currencySymbol, language = language)
    val diff = targetAmount - actualAmount

    val statusText = when {
        !hasTarget -> if (isBn) "লক্ষ্য নেই" else "No target"
        isGoalBucket && isGoalMet -> {
            if (actualAmount > targetAmount) {
                val extra = CurrencyFormatter.format(actualAmount - targetAmount, currencySymbol, language = language)
                if (isBn) "+$extra বেশি" else "+$extra ahead"
            } else {
                if (isBn) "লক্ষ্য পূর্ণ" else "Goal met"
            }
        }
        isGoalBucket -> {
            val rem = CurrencyFormatter.format(diff.coerceAtLeast(0.0), currencySymbol, language = language)
            if (isBn) "বাকি $rem" else "$rem to goal"
        }
        isOver -> {
            val overAmt = CurrencyFormatter.format(actualAmount - targetAmount, currencySymbol, language = language)
            if (isBn) "অতিরিক্ত $overAmt" else "$overAmt over"
        }
        else -> {
            val rem = CurrencyFormatter.format(diff.coerceAtLeast(0.0), currencySymbol, language = language)
            if (isBn) "বাকি $rem" else "$rem left"
        }
    }

    val usedPct = if (hasTarget) ((actualAmount / targetAmount) * 100.0).roundToInt() else 0
    val usedPctStr = CurrencyFormatter.formatPercent(usedPct, language)

    TranslucentCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .testTag(testTag),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 13.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = barColor.copy(alpha = if (isDark) 0.20f else 0.13f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = barColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(11.dp))

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = if (isDark) 0.22f else 0.12f)
                    ) {
                        Text(
                            text = pctText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(pctText, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = actualStr,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bilingualFontFamily(actualStr, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = if (isOver) overColor else MaterialTheme.colorScheme.onSurface,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    val targetCaption = if (isBn) "লক্ষ্য $targetStr" else "Target $targetStr"
                    Text(
                        text = targetCaption,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(targetCaption, OutfitFontFamily),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            fontSize = 10.5.sp,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(9.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                    alpha = if (isDark) 0.50f else 0.80f
                ),
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(statusText, OutfitFontFamily),
                        fontWeight = if (isOver || isGoalMet) FontWeight.SemiBold else FontWeight.Medium,
                        color = when {
                            isOver -> overColor
                            isGoalMet -> accentColor
                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        },
                        fontFeatureSettings = "tnum"
                    ),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (hasTarget) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                        }
                        Text(
                            text = usedPctStr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(usedPctStr, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = if (isOver) overColor else accentColor,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }
        }
    }
}

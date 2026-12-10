package com.example.data.backup

import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AccountType
import com.example.data.model.TransactionType
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

data class FinancialVerificationReport(
    val isValid: Boolean,
    val totalIncome: Double,
    val totalExpense: Double,
    val currentMonthIncome: Double,
    val currentMonthExpense: Double,
    val totalAssets: Double,
    val totalLiabilities: Double,
    val netWorth: Double,
    val categorySpendingCurrentMonth: Map<String, Double>,
    val errorDetails: String? = null
)

object FinancialIntegrityValidator {

    fun isInternalTransfer(tx: TransactionEntity): Boolean {
        return tx.type == TransactionType.TRANSFER ||
            tx.type == TransactionType.CC_PAYMENT ||
            tx.category.equals("Internal Transfer", ignoreCase = true) ||
            tx.category.equals("Transfer", ignoreCase = true)
    }

    fun isCreditCardPayment(tx: TransactionEntity): Boolean {
        if (tx.type == TransactionType.CC_PAYMENT) return true
        if (tx.category.equals("Credit Card Payment", ignoreCase = true)) return true
        if (tx.subcategory.equals("Credit Card Payment", ignoreCase = true)) return true
        if (tx.type == TransactionType.EXPENSE && tx.title.contains("Credit Card Bill", ignoreCase = true)) {
            return true
        }
        return false
    }

    private fun isStandardExpenseEligible(tx: TransactionEntity): Boolean {
        if (tx.type != TransactionType.EXPENSE) return false
        if (isInternalTransfer(tx)) return false
        if (isCreditCardPayment(tx)) return false
        if (tx.category.trim().equals("Debt Repayment", ignoreCase = true)) return false
        if (tx.category.trim().equals("Lend Money", ignoreCase = true)) return false
        if (tx.category.trim().equals("Personal", ignoreCase = true) && tx.subcategory.trim().equals("Lend Money", ignoreCase = true)) return false
        if (tx.category.trim().equals("Adjustment", ignoreCase = true)) return false
        if (tx.subcategory.trim().equals("Adjustment", ignoreCase = true)) return false
        if (tx.subcategory.trim().equals("Reconciliation", ignoreCase = true)) return false
        if (tx.excludeFromBudgets) return false
        if (tx.notes.contains("[EXCLUDE_BUDGET]", ignoreCase = true)) return false
        return true
    }

    fun isExcludedFromBudgetAndExpense(tx: TransactionEntity): Boolean {
        if (tx.excludeFromBudgets) return true
        if (tx.notes.contains("[EXCLUDE_BUDGET]", ignoreCase = true)) return true
        if (isInternalTransfer(tx)) return true
        if (isCreditCardPayment(tx)) return true
        if (tx.parsedAssignedBudgetIds().isNotEmpty()) return false
        return !isStandardExpenseEligible(tx)
    }

    fun isEligibleExpense(tx: TransactionEntity): Boolean {
        return !isExcludedFromBudgetAndExpense(tx)
    }

    private val BUDGET_MATCH_STRIP_REGEX = Regex("[^\\p{L}\\p{M}\\p{Nd}]")

    internal fun normalizeBudgetMatchKey(raw: String): String {
        val trimmed = raw.trim().lowercase(Locale.US)
        if (trimmed.isEmpty()) return ""
        val expandedAmpersand = trimmed.replace("&", " and ")
        return BUDGET_MATCH_STRIP_REGEX.replace(expandedAmpersand, "")
    }

    internal fun budgetNameOrCategoryMatches(a: String, b: String): Boolean {
        val ta = a.trim()
        val tb = b.trim()
        if (ta.isEmpty() || tb.isEmpty()) return false
        if (ta.equals(tb, ignoreCase = true)) return true
        val na = normalizeBudgetMatchKey(ta)
        val nb = normalizeBudgetMatchKey(tb)
        return na.isNotEmpty() && na == nb
    }

    internal fun isDirectCategoryMatch(txCategory: String, budget: BudgetEntity): Boolean {
        val txCat = txCategory.trim()
        if (txCat.isEmpty()) return false
        val multiCategories = budget.parsedCategories()
        if (budget.selectedCategories.isNotBlank() && multiCategories.isNotEmpty()) {
            if (multiCategories.any { cat -> budgetNameOrCategoryMatches(txCat, cat) }) return true
        }
        return budgetNameOrCategoryMatches(txCat, budget.categoryName)
    }

    fun isMatchingBudgetTransaction(tx: TransactionEntity, budget: BudgetEntity): Boolean {
        if (tx.excludeFromBudgets || tx.notes.contains("[EXCLUDE_BUDGET]", ignoreCase = true)) return false
        if (isInternalTransfer(tx) || isCreditCardPayment(tx)) return false

        val isOverallBudget = budget.isOverall || budget.categoryName.equals("Overall", ignoreCase = true)
        val assignedIds = tx.parsedAssignedBudgetIds()
        val hasManualOverride = tx.hasManualBudgetOverride()

        // Explicit user selection (single budget or explicit untick "__NONE__") takes precedence
        // over automatic category matching for non-overall budgets.
        if (hasManualOverride) {
            if (assignedIds.contains(budget.id)) return true
            if (!isOverallBudget) return false
        }

        if (budget.isManual) return false
        if (!isStandardExpenseEligible(tx)) return false
        if (isOverallBudget) return true

        val txCat = tx.category.trim()
        val txSub = tx.subcategory.trim()
        val budgetNameFallbackOk = budget.name.isNotBlank() &&
            !budget.name.equals("Overall", ignoreCase = true) &&
            !budget.name.equals("Manual", ignoreCase = true) &&
            budgetNameOrCategoryMatches(txCat, budget.name)

        // 1. Strict isolation when budget is set for a specific subcategory
        if (budget.subcategoryName.isNotBlank()) {
            val catMatches = budgetNameOrCategoryMatches(txCat, budget.categoryName) || budgetNameFallbackOk
            val subMatches = budgetNameOrCategoryMatches(txSub, budget.subcategoryName)
            return catMatches && subMatches
        }

        val multiCategories = budget.parsedCategories()
        val multiSubPairs = budget.parsedSubcategoryPairs()

        if (multiSubPairs.isNotEmpty()) {
            // Match if exact (category, subcategory) pair is selected
            val matchesPair = multiSubPairs.any { (cat, sub) ->
                (budgetNameOrCategoryMatches(txCat, cat) || (multiCategories.size <= 1 && budgetNameFallbackOk)) &&
                    budgetNameOrCategoryMatches(txSub, sub)
            }
            if (matchesPair) return true
            // Also match if tx's category is selected as a whole category (i.e., in multiCategories with no sub-filters for that category)
            val categoriesWithSubFilters = multiSubPairs.map { normalizeBudgetMatchKey(it.first) }.toSet()
            val matchesWholeCategory = multiCategories.any { cat ->
                budgetNameOrCategoryMatches(txCat, cat) &&
                    !categoriesWithSubFilters.contains(normalizeBudgetMatchKey(cat))
            }
            return matchesWholeCategory
        }

        if (budget.selectedCategories.isNotBlank() && multiCategories.isNotEmpty()) {
            if (multiCategories.any { cat -> budgetNameOrCategoryMatches(txCat, cat) }) return true
            return multiCategories.size == 1 && budgetNameFallbackOk
        }

        return budgetNameOrCategoryMatches(txCat, budget.categoryName) || budgetNameFallbackOk
    }

    fun isEligibleIncome(tx: TransactionEntity): Boolean {
        if (tx.type != TransactionType.INCOME) return false
        if (isInternalTransfer(tx)) return false
        if (tx.excludeFromBudgets || tx.notes.contains("[EXCLUDE_BUDGET]", ignoreCase = true)) return false
        if (tx.id.startsWith("tx_sg_") || tx.id.startsWith("tx_sinst_")) return false
        if (tx.category.equals("Savings", ignoreCase = true) && tx.subcategory.equals("Savings Withdrawal", ignoreCase = true)) return false
        if (tx.category.equals("Loan Received", ignoreCase = true)) return false
        if (tx.category.equals("Adjustment", ignoreCase = true)) return false
        if (tx.subcategory.equals("Adjustment", ignoreCase = true)) return false
        if (tx.subcategory.equals("Reconciliation", ignoreCase = true)) return false
        if (tx.title.equals("Account Adjustment", ignoreCase = true)) return false
        if (tx.title.equals("Cash adjustment", ignoreCase = true)) return false
        return true
    }

    @Volatile
    var explicitTimeZoneOverride: java.util.TimeZone? = null

    fun resolveActiveTimeZone(
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride
    ): java.util.TimeZone = overrideTimeZone ?: java.util.TimeZone.getDefault()

    fun resolveActiveCalendar(
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride,
        nowMillis: Long = System.currentTimeMillis()
    ): Calendar {
        return Calendar.getInstance(resolveActiveTimeZone(overrideTimeZone)).apply {
            timeInMillis = nowMillis
        }
    }

    fun resolveActiveYearMonth(
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Int, Int> {
        val cal = resolveActiveCalendar(overrideTimeZone, nowMillis)
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun formatYearMonthKey(year: Int, monthZeroBased: Int): String {
        return String.format(Locale.US, "%04d-%02d", year, monthZeroBased + 1)
    }

    fun resolveActiveMonthKey(
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val (year, month) = resolveActiveYearMonth(overrideTimeZone, nowMillis)
        return formatYearMonthKey(year, month)
    }

    fun getMonthDateRangeMillis(
        year: Int,
        monthZeroBased: Int,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride
    ): Pair<Long, Long> {
        val cal = Calendar.getInstance(resolveActiveTimeZone(overrideTimeZone)).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMillis = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val endExclusiveMillis = cal.timeInMillis
        return startMillis to endExclusiveMillis
    }

    fun isInYearMonth(
        timestamp: Long,
        year: Int,
        monthZeroBased: Int,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride
    ): Boolean {
        val (startMillis, endExclusiveMillis) = getMonthDateRangeMillis(year, monthZeroBased, overrideTimeZone)
        return timestamp in startMillis until endExclusiveMillis
    }

    fun getYearMonthKey(
        timestamp: Long,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride
    ): String {
        val cal = Calendar.getInstance(resolveActiveTimeZone(overrideTimeZone)).apply {
            timeInMillis = timestamp
        }
        return formatYearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    fun resolveReferenceYearMonth(
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>
    ): Pair<Int, Int> {
        val (nowYear, nowMonth) = resolveActiveYearMonth()
        val hasCurrentMonthTx = transactions.any { isInYearMonth(it.timestamp, nowYear, nowMonth) }
        if (hasCurrentMonthTx) {
            return nowYear to nowMonth
        }
        val budgetMonth = budgets.firstOrNull { it.monthYear.matches(Regex("\\d{4}-\\d{2}")) }?.monthYear
        if (budgetMonth != null) {
            val parts = budgetMonth.split("-")
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            if (y != null && m != null && m in 1..12) {
                return y to (m - 1)
            }
        }
        val latestTx = transactions.maxByOrNull { it.timestamp }
        if (latestTx != null) {
            val cal = Calendar.getInstance(resolveActiveTimeZone()).apply { timeInMillis = latestTx.timestamp }
            return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
        }
        return nowYear to nowMonth
    }

    private val YEAR_MONTH_REGEX = Regex("^\\d{4}-\\d{2}$")
    private val FLEX_YEAR_MONTH_REGEX = Regex("^(\\d{4})-(\\d{1,2})$")

    fun normalizeYearMonthKey(raw: String): String {
        val trimmed = raw.trim()
        val match = FLEX_YEAR_MONTH_REGEX.matchEntire(trimmed) ?: return trimmed
        val year = match.groupValues[1].toIntOrNull() ?: return trimmed
        val monthOneBased = match.groupValues[2].toIntOrNull() ?: return trimmed
        if (monthOneBased !in 1..12) return trimmed
        return String.format(Locale.US, "%04d-%02d", year, monthOneBased)
    }

    /**
     * Resolves the active budgets for a given YYYY-MM [monthKey]:
     * - Includes budgets explicitly targeting [monthKey] or "ALL" (or blank).
     * - Carries forward recurring budgets (recurrence != "ONE_TIME") created in or before [monthKey]
     *   when no explicit budget for that same logical scope exists in [monthKey].
     * - Excludes budgets from future months (> [monthKey]), with a safe fallback to recurring budgets
     *   when entering a new month so configured monthly budgets remain active.
     */
    fun resolveBudgetsForMonth(budgets: List<BudgetEntity>, monthKey: String): List<BudgetEntity> {
        if (budgets.isEmpty()) return emptyList()
        val targetMonthKey = normalizeYearMonthKey(monthKey)
        val primaryEligible = budgets.filter { b ->
            val my = normalizeYearMonthKey(b.monthYear)
            val isRecurring = !b.recurrence.trim().equals("ONE_TIME", ignoreCase = true)
            when {
                my.isEmpty() || my.equals("ALL", ignoreCase = true) -> true
                my.equals(targetMonthKey, ignoreCase = true) -> true
                isRecurring && YEAR_MONTH_REGEX.matches(my) && my <= targetMonthKey -> true
                isRecurring && !YEAR_MONTH_REGEX.matches(my) -> true
                else -> false
            }
        }
        val eligible = if (primaryEligible.isNotEmpty()) {
            primaryEligible
        } else {
            budgets.filter { !it.recurrence.trim().equals("ONE_TIME", ignoreCase = true) }
                .ifEmpty { budgets }
        }
        if (eligible.isEmpty()) return emptyList()

        return eligible
            .groupBy { b ->
                when {
                    b.isOverall || b.categoryName.equals("Overall", ignoreCase = true) -> "overall"
                    b.isManual -> "manual::${b.name.trim().lowercase(Locale.US).ifBlank { b.id }}"
                    else -> {
                        val cats = b.parsedCategories()
                            .map { it.trim().lowercase(Locale.US) }
                            .sorted()
                            .joinToString("|")
                            .ifBlank { b.categoryName.trim().lowercase(Locale.US) }
                        val subs = b.parsedSubcategoryPairs()
                            .map { "${it.first.trim().lowercase(Locale.US)}::${it.second.trim().lowercase(Locale.US)}" }
                            .sorted()
                            .joinToString("|")
                            .ifBlank { b.subcategoryName.trim().lowercase(Locale.US) }
                        "auto::$cats::$subs"
                    }
                }
            }
            .values
            .mapNotNull { candidates ->
                val pool = candidates.filter { it.monthlyLimit > 0.0 }.ifEmpty { candidates }
                pool.firstOrNull { normalizeYearMonthKey(it.monthYear).equals(targetMonthKey, ignoreCase = true) }
                    ?: pool.firstOrNull {
                        val my = it.monthYear.trim()
                        my.equals("ALL", ignoreCase = true) || my.isEmpty()
                    }
                    ?: pool.maxByOrNull { normalizeYearMonthKey(it.monthYear) }
            }
    }

    /**
     * Calculates total monthly budget limit with parent/child double-counting prevention:
     * - If a category has subcategory budgets, sum their limits as the category limit.
     * - If no subcategory budgets exist for that category, use the parent category budget limit.
     * - Overall budget acts as fallback when no category/subcategory budgets exist.
     */
    fun computeTotalMonthlyBudget(budgets: List<BudgetEntity>, monthKey: String): Double {
        val monthBudgets = resolveBudgetsForMonth(budgets, monthKey)
        val overallBudgetEntity = monthBudgets.firstOrNull { it.isOverall }
        val nonOverallBudgets = monthBudgets.filter { !it.isOverall && !it.categoryName.equals("Overall", ignoreCase = true) }

        // Manual & multi-category custom budgets each contribute their own limit cleanly
        val manualAndCustomBudgets = nonOverallBudgets.filter {
            it.isManual || it.parsedCategories().size > 1 || it.parsedSubcategoryPairs().size > 1
        }
        val standardSingleCatBudgets = nonOverallBudgets.filter {
            !it.isManual && it.parsedCategories().size <= 1 && it.parsedSubcategoryPairs().size <= 1
        }

        val budgetsByCategory = standardSingleCatBudgets.groupBy { b ->
            (b.parsedCategories().firstOrNull() ?: b.categoryName)
                .trim()
                .lowercase(Locale.US)
        }
        val applicableStandardSum = budgetsByCategory.values.sumOf { catBudgets ->
            val subBudgets = catBudgets.filter { it.subcategoryName.isNotBlank() || it.parsedSubcategoryPairs().isNotEmpty() }
            if (subBudgets.isNotEmpty()) {
                subBudgets.sumOf { it.monthlyLimit }
            } else {
                catBudgets.sumOf { it.monthlyLimit }
            }
        }
        val applicableCategoryLimitsSum = applicableStandardSum + manualAndCustomBudgets.sumOf { it.monthlyLimit }
        return if (overallBudgetEntity != null && overallBudgetEntity.monthlyLimit > 0.0 && applicableCategoryLimitsSum == 0.0) {
            overallBudgetEntity.monthlyLimit
        } else if (applicableCategoryLimitsSum > 0.0) {
            applicableCategoryLimitsSum
        } else {
            overallBudgetEntity?.monthlyLimit ?: 0.0
        }
    }

    fun computeSingleTxBalanceDelta(tx: TransactionEntity, accountId: String): Double {
        var delta = 0.0
        if (tx.accountId == accountId) {
            when (tx.type) {
                TransactionType.EXPENSE, TransactionType.LEND,
                TransactionType.TRANSFER, TransactionType.CC_PAYMENT -> {
                    delta -= tx.amount
                }
                TransactionType.INCOME, TransactionType.BORROW -> {
                    delta += tx.amount
                }
            }
        }
        if (tx.toAccountId == accountId &&
            (tx.type == TransactionType.TRANSFER || tx.type == TransactionType.CC_PAYMENT)
        ) {
            delta += tx.amount
        }
        return delta
    }

    fun verifyRestoredData(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        debts: List<DebtEntity>
    ): FinancialVerificationReport {
        val accountMap = accounts.associateBy { it.id }

        // Check referential integrity and financial sanity
        for (tx in transactions) {
            if (tx.amount.isNaN() || tx.amount.isInfinite() || tx.amount < 0.0) {
                return FinancialVerificationReport(
                    isValid = false,
                    totalIncome = 0.0,
                    totalExpense = 0.0,
                    currentMonthIncome = 0.0,
                    currentMonthExpense = 0.0,
                    totalAssets = 0.0,
                    totalLiabilities = 0.0,
                    netWorth = 0.0,
                    categorySpendingCurrentMonth = emptyMap(),
                    errorDetails = "Invalid transaction amount for transaction ID '${tx.id}'"
                )
            }
            if (tx.accountId.isBlank() || !accountMap.containsKey(tx.accountId)) {
                return FinancialVerificationReport(
                    isValid = false,
                    totalIncome = 0.0,
                    totalExpense = 0.0,
                    currentMonthIncome = 0.0,
                    currentMonthExpense = 0.0,
                    totalAssets = 0.0,
                    totalLiabilities = 0.0,
                    netWorth = 0.0,
                    categorySpendingCurrentMonth = emptyMap(),
                    errorDetails = "Missing account reference '${tx.accountId}' on transaction '${tx.id}'"
                )
            }
            if ((tx.type == TransactionType.TRANSFER || tx.type == TransactionType.CC_PAYMENT) &&
                !tx.toAccountId.isNullOrBlank() &&
                !accountMap.containsKey(tx.toAccountId)
            ) {
                return FinancialVerificationReport(
                    isValid = false,
                    totalIncome = 0.0,
                    totalExpense = 0.0,
                    currentMonthIncome = 0.0,
                    currentMonthExpense = 0.0,
                    totalAssets = 0.0,
                    totalLiabilities = 0.0,
                    netWorth = 0.0,
                    categorySpendingCurrentMonth = emptyMap(),
                    errorDetails = "Missing transfer destination account '${tx.toAccountId}' on transaction '${tx.id}'"
                )
            }
        }

        for (acc in accounts) {
            if (acc.balance.isNaN() || acc.balance.isInfinite()) {
                return FinancialVerificationReport(
                    isValid = false,
                    totalIncome = 0.0,
                    totalExpense = 0.0,
                    currentMonthIncome = 0.0,
                    currentMonthExpense = 0.0,
                    totalAssets = 0.0,
                    totalLiabilities = 0.0,
                    netWorth = 0.0,
                    categorySpendingCurrentMonth = emptyMap(),
                    errorDetails = "Invalid balance on account '${acc.id}'"
                )
            }
        }

        for (debt in debts) {
            if (debt.amount.isNaN() || debt.amount.isInfinite() || debt.amount < 0.0) {
                return FinancialVerificationReport(
                    isValid = false,
                    totalIncome = 0.0,
                    totalExpense = 0.0,
                    currentMonthIncome = 0.0,
                    currentMonthExpense = 0.0,
                    totalAssets = 0.0,
                    totalLiabilities = 0.0,
                    netWorth = 0.0,
                    categorySpendingCurrentMonth = emptyMap(),
                    errorDetails = "Invalid amount on debt '${debt.id}'"
                )
            }
        }

        val totalIncome = transactions.filter { isEligibleIncome(it) }.sumOf { it.amount }
        val totalExpense = transactions.filter { isEligibleExpense(it) }.sumOf { it.amount }

        val (refYear, refMonth) = resolveReferenceYearMonth(transactions, budgets)
        val monthTxs = transactions.filter { isInYearMonth(it.timestamp, refYear, refMonth) }
        val currentMonthIncome = monthTxs.filter { isEligibleIncome(it) }.sumOf { it.amount }
        val currentMonthExpense = monthTxs.filter { isEligibleExpense(it) }.sumOf { it.amount }

        val categorySpending = monthTxs
            .filter { isEligibleExpense(it) }
            .groupBy { it.category.ifBlank { "Miscellaneous" } }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

        var totalAssets = 0.0
        var totalLiabilities = 0.0
        for (acc in accounts) {
            if (acc.type == AccountType.CREDIT_CARD) {
                if (acc.balance < 0) {
                    totalLiabilities += abs(acc.balance)
                } else {
                    totalAssets += acc.balance
                }
            } else {
                if (acc.balance >= 0) {
                    totalAssets += acc.balance
                } else {
                    totalLiabilities += abs(acc.balance)
                }
            }
        }

        return FinancialVerificationReport(
            isValid = true,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            currentMonthIncome = currentMonthIncome,
            currentMonthExpense = currentMonthExpense,
            totalAssets = totalAssets,
            totalLiabilities = totalLiabilities,
            netWorth = totalAssets - totalLiabilities,
            categorySpendingCurrentMonth = categorySpending
        )
    }
}

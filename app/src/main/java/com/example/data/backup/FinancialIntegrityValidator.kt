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

data class BillingCyclePeriod(
    val anchorYear: Int,
    val anchorMonth: Int,
    val startMillis: Long,
    val endExclusiveMillis: Long,
    val startYear: Int,
    val startMonth: Int,
    val startDay: Int,
    val endYear: Int,
    val endMonth: Int,
    val endDay: Int,
    val totalDays: Int,
    val isCustom: Boolean,
    val configuredStartDay: Int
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

    private fun maxDayInMonth(
        year: Int,
        monthZeroBased: Int,
        timeZone: java.util.TimeZone
    ): Int {
        val cal = Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun resolveBillingCycleAnchorForTimestamp(
        timestamp: Long,
        billingCycleStartDay: Int,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride
    ): Pair<Int, Int> {
        val tz = resolveActiveTimeZone(overrideTimeZone)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = timestamp }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val configured = billingCycleStartDay.coerceIn(1, 31)
        if (configured <= 1) return year to month

        val monthStartDay = configured.coerceIn(1, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        return if (dayOfMonth >= monthStartDay) {
            year to month
        } else {
            if (month == Calendar.JANUARY) {
                (year - 1) to Calendar.DECEMBER
            } else {
                year to (month - 1)
            }
        }
    }

    fun resolveActiveBillingCycleAnchor(
        billingCycleStartDay: Int,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Int, Int> {
        return resolveBillingCycleAnchorForTimestamp(
            timestamp = nowMillis,
            billingCycleStartDay = billingCycleStartDay,
            overrideTimeZone = overrideTimeZone
        )
    }

    fun getBillingCyclePeriod(
        anchorYear: Int,
        anchorMonthZeroBased: Int,
        billingCycleStartDay: Int,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride,
        cycleDurationDays: Int = 0,
        cycleEndDay: Int = 0
    ): BillingCyclePeriod {
        val tz = resolveActiveTimeZone(overrideTimeZone)
        val configured = billingCycleStartDay.coerceIn(1, 31)
        val validDurationDays = cycleDurationDays.coerceIn(0, 31)
        val validEndDay = cycleEndDay.coerceIn(0, 31)

        // Normalize anchorYear/anchorMonthZeroBased safely if out of 0..11 range
        val anchorNormCal = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, anchorYear)
            set(Calendar.MONTH, anchorMonthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val normYear = anchorNormCal.get(Calendar.YEAR)
        val normMonth = anchorNormCal.get(Calendar.MONTH)
        val clampedStartDay = configured.coerceIn(1, maxDayInMonth(normYear, normMonth, tz))

        val startCal = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, normYear)
            set(Calendar.MONTH, normMonth)
            set(Calendar.DAY_OF_MONTH, clampedStartDay)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMillis = startCal.timeInMillis

        val endExclusiveCal: Calendar = when {
            validEndDay in 1..31 -> {
                val endInSameMonth = validEndDay >= clampedStartDay
                val endYearAnchor = if (endInSameMonth) normYear else if (normMonth == Calendar.DECEMBER) normYear + 1 else normYear
                val endMonthAnchor = if (endInSameMonth) normMonth else if (normMonth == Calendar.DECEMBER) Calendar.JANUARY else normMonth + 1
                val clampedEnd = validEndDay.coerceIn(1, maxDayInMonth(endYearAnchor, endMonthAnchor, tz))
                Calendar.getInstance(tz).apply {
                    set(Calendar.YEAR, endYearAnchor)
                    set(Calendar.MONTH, endMonthAnchor)
                    set(Calendar.DAY_OF_MONTH, clampedEnd)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.DAY_OF_MONTH, 1)
                }
            }
            validDurationDays > 0 -> {
                (startCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_MONTH, validDurationDays)
                }
            }
            else -> {
                val nextAnchorYear = if (normMonth == Calendar.DECEMBER) normYear + 1 else normYear
                val nextAnchorMonth = if (normMonth == Calendar.DECEMBER) Calendar.JANUARY else normMonth + 1
                val clampedNextStartDay = configured.coerceIn(1, maxDayInMonth(nextAnchorYear, nextAnchorMonth, tz))
                Calendar.getInstance(tz).apply {
                    set(Calendar.YEAR, nextAnchorYear)
                    set(Calendar.MONTH, nextAnchorMonth)
                    set(Calendar.DAY_OF_MONTH, clampedNextStartDay)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
            }
        }
        val endExclusiveMillis = endExclusiveCal.timeInMillis

        val inclusiveEndCal = (endExclusiveCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -1)
        }
        val totalDays = kotlin.math.round((endExclusiveMillis - startMillis) / 86_400_000.0)
            .toInt()
            .coerceAtLeast(1)

        val hasCustomDuration = validDurationDays > 0 || validEndDay in 1..31
        return BillingCyclePeriod(
            anchorYear = normYear,
            anchorMonth = normMonth,
            startMillis = startMillis,
            endExclusiveMillis = endExclusiveMillis,
            startYear = startCal.get(Calendar.YEAR),
            startMonth = startCal.get(Calendar.MONTH),
            startDay = startCal.get(Calendar.DAY_OF_MONTH),
            endYear = inclusiveEndCal.get(Calendar.YEAR),
            endMonth = inclusiveEndCal.get(Calendar.MONTH),
            endDay = inclusiveEndCal.get(Calendar.DAY_OF_MONTH),
            totalDays = totalDays,
            isCustom = configured > 1 || hasCustomDuration,
            configuredStartDay = configured
        )
    }

    fun isInBillingCycle(
        timestamp: Long,
        anchorYear: Int,
        anchorMonthZeroBased: Int,
        billingCycleStartDay: Int,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride,
        cycleDurationDays: Int = 0,
        cycleEndDay: Int = 0
    ): Boolean {
        val period = getBillingCyclePeriod(
            anchorYear = anchorYear,
            anchorMonthZeroBased = anchorMonthZeroBased,
            billingCycleStartDay = billingCycleStartDay,
            overrideTimeZone = overrideTimeZone,
            cycleDurationDays = cycleDurationDays,
            cycleEndDay = cycleEndDay
        )
        return timestamp in period.startMillis until period.endExclusiveMillis
    }

    fun daysElapsedInBillingCycle(
        period: BillingCyclePeriod,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val tz = resolveActiveTimeZone(overrideTimeZone)
        val todayStart = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        return when {
            todayStart < period.startMillis -> 0
            todayStart >= period.endExclusiveMillis -> period.totalDays
            else -> (kotlin.math.round((todayStart - period.startMillis) / 86_400_000.0).toInt() + 1)
                .coerceIn(1, period.totalDays)
        }
    }

    fun daysRemainingInBillingCycle(
        period: BillingCyclePeriod,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val tz = resolveActiveTimeZone(overrideTimeZone)
        val todayStart = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        return when {
            todayStart >= period.endExclusiveMillis -> 0
            todayStart < period.startMillis -> period.totalDays
            else -> kotlin.math.round((period.endExclusiveMillis - todayStart) / 86_400_000.0).toInt()
                .coerceIn(1, period.totalDays)
        }
    }

    fun formatBillingCycleRange(
        period: BillingCyclePeriod,
        isBangla: Boolean,
        includeYear: Boolean = false
    ): String {
        val enMonths = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val bnMonths = arrayOf("জানু", "ফেব্রু", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে")
        fun toBn(value: Int): String = value.toString().map { ch ->
            when (ch) {
                '0' -> '০'; '1' -> '১'; '2' -> '২'; '3' -> '৩'; '4' -> '৪'
                '5' -> '৫'; '6' -> '৬'; '7' -> '৭'; '8' -> '৮'; '9' -> '৯'
                else -> ch
            }
        }.joinToString("")

        val startM = if (isBangla) bnMonths[period.startMonth.coerceIn(0, 11)] else enMonths[period.startMonth.coerceIn(0, 11)]
        val endM = if (isBangla) bnMonths[period.endMonth.coerceIn(0, 11)] else enMonths[period.endMonth.coerceIn(0, 11)]
        val startD = if (isBangla) toBn(period.startDay) else period.startDay.toString()
        val endD = if (isBangla) toBn(period.endDay) else period.endDay.toString()

        return if (!includeYear) {
            if (isBangla) "$startD $startM – $endD $endM" else "$startM $startD – $endM $endD"
        } else if (period.startYear == period.endYear) {
            val yr = if (isBangla) toBn(period.endYear) else period.endYear.toString()
            if (isBangla) "$startD $startM – $endD $endM, $yr" else "$startM $startD – $endM $endD, $yr"
        } else {
            val sYr = if (isBangla) toBn(period.startYear) else period.startYear.toString()
            val eYr = if (isBangla) toBn(period.endYear) else period.endYear.toString()
            if (isBangla) "$startD $startM, $sYr – $endD $endM, $eYr" else "$startM $startD, $sYr – $endM $endD, $eYr"
        }
    }

    data class BudgetDateWindow(
        val startMillis: Long,
        val endInclusiveMillis: Long,
        val endExclusiveMillis: Long,
        val totalDays: Int,
        val hasCustomEndDate: Boolean,
        val startYear: Int,
        val startMonth: Int,
        val startDay: Int,
        val endYear: Int,
        val endMonth: Int,
        val endDay: Int
    )

    fun normalizeDayStartMillis(
        millis: Long,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride
    ): Long {
        val tz = resolveActiveTimeZone(overrideTimeZone)
        return Calendar.getInstance(tz).apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun addDaysStartMillis(
        startDayMillis: Long,
        daysToAdd: Int,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride
    ): Long {
        val tz = resolveActiveTimeZone(overrideTimeZone)
        return Calendar.getInstance(tz).apply {
            timeInMillis = normalizeDayStartMillis(startDayMillis, tz)
            add(Calendar.DAY_OF_MONTH, daysToAdd)
        }.timeInMillis
    }

    fun endOfMonthDayStartMillis(
        referenceDayMillis: Long,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride
    ): Long {
        val tz = resolveActiveTimeZone(overrideTimeZone)
        return Calendar.getInstance(tz).apply {
            timeInMillis = normalizeDayStartMillis(referenceDayMillis, tz)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    fun daysBetweenInclusive(
        startDayMillis: Long,
        endDayMillis: Long,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride
    ): Int {
        val s = normalizeDayStartMillis(startDayMillis, overrideTimeZone)
        val e = normalizeDayStartMillis(endDayMillis, overrideTimeZone)
        return (kotlin.math.round((e - s) / 86_400_000.0).toInt() + 1).coerceAtLeast(1)
    }

    fun isValidBudgetDateRange(
        startDateMillis: Long,
        endDateMillis: Long?,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride
    ): Boolean {
        if (endDateMillis == null || endDateMillis <= 0L) return true
        val startDay = normalizeDayStartMillis(startDateMillis, overrideTimeZone)
        val endDay = normalizeDayStartMillis(endDateMillis, overrideTimeZone)
        return endDay >= startDay
    }

    /**
     * Resolves the inclusive active window for a budget:
     * - When [budget.endDateMillis] is set (> 0), always uses `[startDate, endDate]` inclusive.
     * - When [budget.endDateMillis] is null:
     *   - If [useFallbackCycleWhenNoCustomEnd] is false and [budget.startDateMillis] > 0, preserves
     *     the 30-day window from `startDate` (`[startDate, startDate + 29 days]` inclusive).
     *   - Otherwise falls back to the global billing cycle window for the given anchor month/start day.
     */
    fun resolveBudgetDateWindow(
        budget: BudgetEntity,
        fallbackAnchorYear: Int,
        fallbackAnchorMonthZeroBased: Int,
        fallbackBillingCycleStartDay: Int,
        useFallbackCycleWhenNoCustomEnd: Boolean = false,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride,
        fallbackBillingCycleDurationDays: Int = 0,
        fallbackBillingCycleEndDay: Int = 0
    ): BudgetDateWindow {
        val tz = resolveActiveTimeZone(overrideTimeZone)
        val fallbackCycle = getBillingCyclePeriod(
            anchorYear = fallbackAnchorYear,
            anchorMonthZeroBased = fallbackAnchorMonthZeroBased,
            billingCycleStartDay = fallbackBillingCycleStartDay,
            overrideTimeZone = tz,
            cycleDurationDays = fallbackBillingCycleDurationDays,
            cycleEndDay = fallbackBillingCycleEndDay
        )

        val hasCustomEnd = budget.endDateMillis != null && budget.endDateMillis > 0L
        if (hasCustomEnd) {
            val rawStart = if (budget.startDateMillis > 0L) budget.startDateMillis else fallbackCycle.startMillis
            val startDayMillis = normalizeDayStartMillis(rawStart, tz)
            val endDayMillis = normalizeDayStartMillis(budget.endDateMillis!!, tz).coerceAtLeast(startDayMillis)
            val endExclusiveMillis = addDaysStartMillis(endDayMillis, 1, tz)
            val startCal = Calendar.getInstance(tz).apply { timeInMillis = startDayMillis }
            val endCal = Calendar.getInstance(tz).apply { timeInMillis = endDayMillis }
            val totalDays = (kotlin.math.round((endExclusiveMillis - startDayMillis) / 86_400_000.0).toInt())
                .coerceAtLeast(1)
            return BudgetDateWindow(
                startMillis = startDayMillis,
                endInclusiveMillis = endExclusiveMillis - 1L,
                endExclusiveMillis = endExclusiveMillis,
                totalDays = totalDays,
                hasCustomEndDate = true,
                startYear = startCal.get(Calendar.YEAR),
                startMonth = startCal.get(Calendar.MONTH),
                startDay = startCal.get(Calendar.DAY_OF_MONTH),
                endYear = endCal.get(Calendar.YEAR),
                endMonth = endCal.get(Calendar.MONTH),
                endDay = endCal.get(Calendar.DAY_OF_MONTH)
            )
        }

        if (!useFallbackCycleWhenNoCustomEnd && budget.startDateMillis > 0L) {
            val startDayMillis = normalizeDayStartMillis(budget.startDateMillis, tz)
            val endDayMillis = addDaysStartMillis(startDayMillis, 29, tz)
            val endExclusiveMillis = addDaysStartMillis(endDayMillis, 1, tz)
            val startCal = Calendar.getInstance(tz).apply { timeInMillis = startDayMillis }
            val endCal = Calendar.getInstance(tz).apply { timeInMillis = endDayMillis }
            return BudgetDateWindow(
                startMillis = startDayMillis,
                endInclusiveMillis = endExclusiveMillis - 1L,
                endExclusiveMillis = endExclusiveMillis,
                totalDays = 30,
                hasCustomEndDate = false,
                startYear = startCal.get(Calendar.YEAR),
                startMonth = startCal.get(Calendar.MONTH),
                startDay = startCal.get(Calendar.DAY_OF_MONTH),
                endYear = endCal.get(Calendar.YEAR),
                endMonth = endCal.get(Calendar.MONTH),
                endDay = endCal.get(Calendar.DAY_OF_MONTH)
            )
        }

        return BudgetDateWindow(
            startMillis = fallbackCycle.startMillis,
            endInclusiveMillis = fallbackCycle.endExclusiveMillis - 1L,
            endExclusiveMillis = fallbackCycle.endExclusiveMillis,
            totalDays = fallbackCycle.totalDays,
            hasCustomEndDate = false,
            startYear = fallbackCycle.startYear,
            startMonth = fallbackCycle.startMonth,
            startDay = fallbackCycle.startDay,
            endYear = fallbackCycle.endYear,
            endMonth = fallbackCycle.endMonth,
            endDay = fallbackCycle.endDay
        )
    }

    fun isInBudgetDateWindow(timestamp: Long, window: BudgetDateWindow): Boolean {
        return timestamp in window.startMillis until window.endExclusiveMillis
    }

    fun daysElapsedInBudgetWindow(
        window: BudgetDateWindow,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val todayStart = normalizeDayStartMillis(nowMillis, overrideTimeZone)
        return when {
            todayStart < window.startMillis -> 0
            todayStart >= window.endExclusiveMillis -> window.totalDays
            else -> (kotlin.math.round((todayStart - window.startMillis) / 86_400_000.0).toInt() + 1)
                .coerceIn(1, window.totalDays)
        }
    }

    fun daysRemainingInBudgetWindow(
        window: BudgetDateWindow,
        overrideTimeZone: java.util.TimeZone? = explicitTimeZoneOverride,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val todayStart = normalizeDayStartMillis(nowMillis, overrideTimeZone)
        return when {
            todayStart >= window.endExclusiveMillis -> 0
            todayStart < window.startMillis -> window.totalDays
            else -> kotlin.math.round((window.endExclusiveMillis - todayStart) / 86_400_000.0).toInt()
                .coerceIn(1, window.totalDays)
        }
    }

    fun formatBudgetDateWindowRange(
        window: BudgetDateWindow,
        isBangla: Boolean,
        includeYear: Boolean = false
    ): String {
        val enMonths = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val bnMonths = arrayOf("জানু", "ফেব্রু", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে")
        fun toBn(value: Int): String = value.toString().map { ch ->
            when (ch) {
                '0' -> '০'; '1' -> '১'; '2' -> '২'; '3' -> '৩'; '4' -> '৪'
                '5' -> '৫'; '6' -> '৬'; '7' -> '৭'; '8' -> '৮'; '9' -> '৯'
                else -> ch
            }
        }.joinToString("")

        val startM = if (isBangla) bnMonths[window.startMonth.coerceIn(0, 11)] else enMonths[window.startMonth.coerceIn(0, 11)]
        val endM = if (isBangla) bnMonths[window.endMonth.coerceIn(0, 11)] else enMonths[window.endMonth.coerceIn(0, 11)]
        val startD = if (isBangla) toBn(window.startDay) else window.startDay.toString()
        val endD = if (isBangla) toBn(window.endDay) else window.endDay.toString()

        return if (!includeYear) {
            if (isBangla) "$startD $startM → $endD $endM" else "$startM $startD → $endM $endD"
        } else if (window.startYear == window.endYear) {
            val yr = if (isBangla) toBn(window.endYear) else window.endYear.toString()
            if (isBangla) "$startD $startM → $endD $endM, $yr" else "$startM $startD → $endM $endD, $yr"
        } else {
            val sYr = if (isBangla) toBn(window.startYear) else window.startYear.toString()
            val eYr = if (isBangla) toBn(window.endYear) else window.endYear.toString()
            if (isBangla) "$startD $startM, $sYr → $endD $endM, $eYr" else "$startM $startD, $sYr → $endM $endD, $eYr"
        }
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

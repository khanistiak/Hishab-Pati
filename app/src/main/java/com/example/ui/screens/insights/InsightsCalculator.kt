package com.example.ui.screens.insights

import androidx.compose.ui.graphics.Color
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.SubcategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.stripInternalDebtTags
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.DebtType
import com.example.data.model.TransactionType
import com.example.ui.screens.plan.calculateDebtRemaining
import com.example.ui.InsightsPeriod
import com.example.ui.util.CurrencyFormatter
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object InsightsCalculator {

    private val categoryPalette = listOf(
        Color(0xFF0EA5E9),
        Color(0xFF8B5CF6),
        Color(0xFFF59E0B),
        Color(0xFF10B981),
        Color(0xFFEC4899),
        Color(0xFF6366F1),
        Color(0xFFF97316),
        Color(0xFF14B8A6),
        Color(0xFFEF4444),
        Color(0xFF3B82F6),
        Color(0xFF84CC16),
        Color(0xFFD946EF),
        Color(0xFF06B6D4),
        Color(0xFFEAB308),
        Color(0xFF64748B),
        Color(0xFFF43F5E)
    )

    private val subcategoryPalette = listOf(
        Color(0xFF38BDF8),
        Color(0xFFA78BFA),
        Color(0xFFFBBF24),
        Color(0xFF34D399),
        Color(0xFFF472B6),
        Color(0xFF818CF8),
        Color(0xFFFB923C),
        Color(0xFF2DD4BF)
    )

    fun computeDateRange(
        period: InsightsPeriod,
        offset: Int = 0,
        customStart: Long? = null,
        customEnd: Long? = null,
        language: AppLanguage = AppLanguage.ENGLISH,
        startOfWeek: Int = Calendar.SATURDAY
    ): InsightsDateRange {
        val cal = Calendar.getInstance()
        val startCal = Calendar.getInstance()
        val endCal = Calendar.getInstance()

        when (period) {
            InsightsPeriod.DAILY -> {
                startCal.add(Calendar.DAY_OF_YEAR, offset)
                startCal.set(Calendar.HOUR_OF_DAY, 0)
                startCal.set(Calendar.MINUTE, 0)
                startCal.set(Calendar.SECOND, 0)
                startCal.set(Calendar.MILLISECOND, 0)

                endCal.timeInMillis = startCal.timeInMillis
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                endCal.set(Calendar.MILLISECOND, 999)

                val fmt = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(startCal.time)
                return InsightsDateRange(
                    startMillis = startCal.timeInMillis,
                    endMillis = endCal.timeInMillis,
                    formattedDisplay = fmt,
                    formattedDisplayBn = CurrencyFormatter.localizeDigits(fmt, AppLanguage.BANGLA)
                )
            }
            InsightsPeriod.THIS_WEEK -> {
                val safeStartOfWeek = if (startOfWeek in Calendar.SUNDAY..Calendar.SATURDAY) startOfWeek else Calendar.SATURDAY
                val daysSinceStart = (startCal.get(Calendar.DAY_OF_WEEK) - safeStartOfWeek + 7) % 7
                startCal.add(Calendar.DAY_OF_YEAR, -daysSinceStart + (offset * 7))
                startCal.set(Calendar.HOUR_OF_DAY, 0)
                startCal.set(Calendar.MINUTE, 0)
                startCal.set(Calendar.SECOND, 0)
                startCal.set(Calendar.MILLISECOND, 0)

                endCal.timeInMillis = startCal.timeInMillis
                endCal.add(Calendar.DAY_OF_YEAR, 6)
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                endCal.set(Calendar.MILLISECOND, 999)

                val df = SimpleDateFormat("dd MMM", Locale.ENGLISH)
                val yr = SimpleDateFormat("yyyy", Locale.ENGLISH).format(endCal.time)
                val disp = "${df.format(startCal.time)} - ${df.format(endCal.time)}, $yr"
                return InsightsDateRange(
                    startMillis = startCal.timeInMillis,
                    endMillis = endCal.timeInMillis,
                    formattedDisplay = disp,
                    formattedDisplayBn = CurrencyFormatter.localizeDigits(disp, AppLanguage.BANGLA)
                )
            }
            InsightsPeriod.THIS_MONTH, InsightsPeriod.LAST_MONTH -> {
                val monthShift = if (period == InsightsPeriod.LAST_MONTH) offset - 1 else offset
                startCal.add(Calendar.MONTH, monthShift)
                startCal.set(Calendar.DAY_OF_MONTH, 1)
                startCal.set(Calendar.HOUR_OF_DAY, 0)
                startCal.set(Calendar.MINUTE, 0)
                startCal.set(Calendar.SECOND, 0)
                startCal.set(Calendar.MILLISECOND, 0)

                endCal.timeInMillis = startCal.timeInMillis
                endCal.set(Calendar.DAY_OF_MONTH, startCal.getActualMaximum(Calendar.DAY_OF_MONTH))
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                endCal.set(Calendar.MILLISECOND, 999)

                val disp = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(startCal.time)
                val dispBn = translateMonthYearBn(startCal)
                return InsightsDateRange(
                    startMillis = startCal.timeInMillis,
                    endMillis = endCal.timeInMillis,
                    formattedDisplay = disp,
                    formattedDisplayBn = dispBn
                )
            }
            InsightsPeriod.THREE_MONTHS, InsightsPeriod.SIX_MONTHS -> {
                val monthSpan = if (period == InsightsPeriod.THREE_MONTHS) 3 else 6
                endCal.add(Calendar.MONTH, offset * monthSpan)
                endCal.set(Calendar.DAY_OF_MONTH, endCal.getActualMaximum(Calendar.DAY_OF_MONTH))
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                endCal.set(Calendar.MILLISECOND, 999)

                startCal.timeInMillis = endCal.timeInMillis
                startCal.set(Calendar.DAY_OF_MONTH, 1)
                startCal.add(Calendar.MONTH, -(monthSpan - 1))
                startCal.set(Calendar.DAY_OF_MONTH, 1)
                startCal.set(Calendar.HOUR_OF_DAY, 0)
                startCal.set(Calendar.MINUTE, 0)
                startCal.set(Calendar.SECOND, 0)
                startCal.set(Calendar.MILLISECOND, 0)

                val sameYear = startCal.get(Calendar.YEAR) == endCal.get(Calendar.YEAR)
                val disp = if (sameYear) {
                    val startMonthStr = SimpleDateFormat("MMM", Locale.ENGLISH).format(startCal.time)
                    val endMonthYearStr = SimpleDateFormat("MMM yyyy", Locale.ENGLISH).format(endCal.time)
                    "$startMonthStr - $endMonthYearStr"
                } else {
                    val monthYearFmt = SimpleDateFormat("MMM yyyy", Locale.ENGLISH)
                    "${monthYearFmt.format(startCal.time)} - ${monthYearFmt.format(endCal.time)}"
                }
                val dispBn = if (sameYear) {
                    "${translateMonthNameBn(startCal)} - ${translateMonthYearBn(endCal)}"
                } else {
                    "${translateMonthYearBn(startCal)} - ${translateMonthYearBn(endCal)}"
                }
                return InsightsDateRange(
                    startMillis = startCal.timeInMillis,
                    endMillis = endCal.timeInMillis,
                    formattedDisplay = disp,
                    formattedDisplayBn = dispBn
                )
            }
            InsightsPeriod.THIS_YEAR, InsightsPeriod.LAST_YEAR -> {
                val yearShift = if (period == InsightsPeriod.LAST_YEAR) offset - 1 else offset
                startCal.add(Calendar.YEAR, yearShift)
                startCal.set(Calendar.MONTH, Calendar.JANUARY)
                startCal.set(Calendar.DAY_OF_MONTH, 1)
                startCal.set(Calendar.HOUR_OF_DAY, 0)
                startCal.set(Calendar.MINUTE, 0)
                startCal.set(Calendar.SECOND, 0)
                startCal.set(Calendar.MILLISECOND, 0)

                endCal.timeInMillis = startCal.timeInMillis
                endCal.set(Calendar.MONTH, Calendar.DECEMBER)
                endCal.set(Calendar.DAY_OF_MONTH, 31)
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                endCal.set(Calendar.MILLISECOND, 999)

                val yrStr = startCal.get(Calendar.YEAR).toString()
                return InsightsDateRange(
                    startMillis = startCal.timeInMillis,
                    endMillis = endCal.timeInMillis,
                    formattedDisplay = yrStr,
                    formattedDisplayBn = CurrencyFormatter.localizeDigits(yrStr, AppLanguage.BANGLA)
                )
            }
            InsightsPeriod.CUSTOM -> {
                val s = customStart ?: (cal.timeInMillis - 30L * 24 * 3600 * 1000)
                val e = customEnd ?: cal.timeInMillis
                startCal.timeInMillis = minOf(s, e)
                startCal.set(Calendar.HOUR_OF_DAY, 0)
                startCal.set(Calendar.MINUTE, 0)
                startCal.set(Calendar.SECOND, 0)
                startCal.set(Calendar.MILLISECOND, 0)

                endCal.timeInMillis = maxOf(s, e)
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                endCal.set(Calendar.MILLISECOND, 999)

                val df = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
                val disp = "${df.format(startCal.time)} - ${df.format(endCal.time)}"
                return InsightsDateRange(
                    startMillis = startCal.timeInMillis,
                    endMillis = endCal.timeInMillis,
                    formattedDisplay = disp,
                    formattedDisplayBn = CurrencyFormatter.localizeDigits(disp, AppLanguage.BANGLA)
                )
            }
        }
    }

    private fun translateMonthNameBn(cal: Calendar): String {
        val bnMonths = arrayOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        val m = cal.get(Calendar.MONTH).coerceIn(0, 11)
        return bnMonths[m]
    }

    private fun translateMonthYearBn(cal: Calendar): String {
        val y = CurrencyFormatter.localizeDigits(cal.get(Calendar.YEAR).toString(), AppLanguage.BANGLA)
        return "${translateMonthNameBn(cal)} $y"
    }

    fun isExpense(tx: TransactionEntity): Boolean =
        tx.type == TransactionType.EXPENSE

    fun isIncome(tx: TransactionEntity): Boolean =
        tx.type == TransactionType.INCOME

    fun isTransfer(tx: TransactionEntity): Boolean =
        tx.type == TransactionType.TRANSFER ||
            tx.category.equals("Transfer", ignoreCase = true) ||
            tx.category.equals("Savings Transfer", ignoreCase = true) ||
            tx.id.startsWith("tx_sg_") ||
            tx.id.startsWith("tx_sinst_") ||
            tx.id.startsWith("tx_dpsacc_") ||
            (tx.excludeFromBudgets && tx.category.equals("Savings", ignoreCase = true))

    fun getCategoryColor(
        categoryName: String,
        categories: List<CategoryEntity>,
        indexFallback: Int = 0
    ): Color {
        val matched = categories.firstOrNull { it.name.equals(categoryName, ignoreCase = true) }
        if (matched != null && matched.colorHex.isNotBlank()) {
            try {
                return Color(android.graphics.Color.parseColor(matched.colorHex))
            } catch (_: Exception) {
            }
        }
        return categoryPalette[abs(indexFallback) % categoryPalette.size]
    }

    fun calculateCategoryExpenses(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange,
        categories: List<CategoryEntity> = emptyList()
    ): List<CategoryExpenseItem> {
        val expenses = transactions.filter {
            !isTransfer(it) && isExpense(it) && it.timestamp in dateRange.startMillis..dateRange.endMillis
        }
        val total = expenses.sumOf { it.amount }
        if (total <= 0.0) return emptyList()

        return expenses
            .groupBy { it.category.ifBlank { "Uncategorized" } }
            .entries
            .sortedByDescending { entry -> entry.value.sumOf { it.amount } }
            .mapIndexed { idx, (catName, txs) ->
                val sum = txs.sumOf { it.amount }
                val pct = ((sum / total) * 100.0).toFloat()
                CategoryExpenseItem(
                    categoryName = catName,
                    amount = sum,
                    percentage = pct,
                    count = txs.size,
                    color = getCategoryColor(catName, categories, idx)
                )
            }
    }

    fun calculateSubcategoryExpenses(
        transactions: List<TransactionEntity>,
        categoryName: String,
        dateRange: InsightsDateRange,
        subcategories: List<SubcategoryEntity> = emptyList()
    ): List<SubcategoryExpenseItem> {
        val matching = transactions.filter {
            !isTransfer(it) &&
                isExpense(it) &&
                it.timestamp in dateRange.startMillis..dateRange.endMillis &&
                it.category.equals(categoryName, ignoreCase = true)
        }
        val total = matching.sumOf { it.amount }
        if (total <= 0.0) return emptyList()

        return matching
            .groupBy { it.subcategory?.takeIf { s -> s.isNotBlank() } ?: "General Expense" }
            .entries
            .sortedByDescending { entry -> entry.value.sumOf { it.amount } }
            .mapIndexed { idx, (subName, txs) ->
                val sum = txs.sumOf { it.amount }
                val pct = ((sum / total) * 100.0).toFloat()
                SubcategoryExpenseItem(
                    subcategoryName = subName,
                    amount = sum,
                    percentageOfCategory = pct,
                    count = txs.size,
                    color = subcategoryPalette[idx % subcategoryPalette.size]
                )
            }
    }

    fun calculateSpendingTrend(
        transactions: List<TransactionEntity>,
        period: InsightsPeriod,
        dateRange: InsightsDateRange
    ): SpendingTrendSummary {
        val expenses = transactions.filter {
            !isTransfer(it) && isExpense(it) && it.timestamp in dateRange.startMillis..dateRange.endMillis
        }
        val totalExpense = expenses.sumOf { it.amount }
        val points = mutableListOf<SpendingTrendPoint>()

        when (period) {
            InsightsPeriod.DAILY -> {
                val hourFormat = SimpleDateFormat("h a", Locale.ENGLISH)
                val stepMillis = 4L * 3600L * 1000L
                for (i in 0 until 6) {
                    val s = dateRange.startMillis + i * stepMillis
                    val e = if (i == 5) dateRange.endMillis else (s + stepMillis - 1)
                    val sum = expenses.filter { it.timestamp in s..e }.sumOf { it.amount }
                    val label = hourFormat.format(Date(s))
                    points.add(SpendingTrendPoint(label = label, amount = sum, timestamp = s))
                }
            }
            InsightsPeriod.THIS_YEAR, InsightsPeriod.LAST_YEAR -> {
                val cal = Calendar.getInstance().apply { timeInMillis = dateRange.startMillis }
                val monthFmt = SimpleDateFormat("MMM", Locale.ENGLISH)
                for (m in 0 until 12) {
                    cal.set(Calendar.MONTH, m)
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    val s = cal.timeInMillis
                    cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                    cal.set(Calendar.HOUR_OF_DAY, 23)
                    cal.set(Calendar.MINUTE, 59)
                    cal.set(Calendar.SECOND, 59)
                    cal.set(Calendar.MILLISECOND, 999)
                    val e = cal.timeInMillis
                    val sum = expenses.filter { it.timestamp in s..e }.sumOf { it.amount }
                    points.add(SpendingTrendPoint(label = monthFmt.format(Date(s)), amount = sum, timestamp = s))
                }
            }
            else -> {
                val dayFmt = if (period == InsightsPeriod.THIS_WEEK) {
                    SimpleDateFormat("EEE", Locale.ENGLISH)
                } else {
                    SimpleDateFormat("dd/MM", Locale.ENGLISH)
                }
                val cal = Calendar.getInstance().apply { timeInMillis = dateRange.startMillis }
                while (cal.timeInMillis <= dateRange.endMillis) {
                    val s = cal.timeInMillis
                    val endOfDay = Calendar.getInstance().apply {
                        timeInMillis = s
                        set(Calendar.HOUR_OF_DAY, 23)
                        set(Calendar.MINUTE, 59)
                        set(Calendar.SECOND, 59)
                        set(Calendar.MILLISECOND, 999)
                    }.timeInMillis
                    val sum = expenses.filter { it.timestamp in s..endOfDay }.sumOf { it.amount }
                    points.add(SpendingTrendPoint(label = dayFmt.format(Date(s)), amount = sum, timestamp = s))
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
            }
        }

        val maxPt = points.maxByOrNull { it.amount }
        val dayCount = (((dateRange.endMillis - dateRange.startMillis) / (24L * 3600L * 1000L)).toInt() + 1).coerceAtLeast(1)
        return SpendingTrendSummary(
            points = points,
            totalExpense = totalExpense,
            highestDayLabel = if ((maxPt?.amount ?: 0.0) > 0.0) maxPt?.label ?: "-" else "-",
            highestDayAmount = maxPt?.amount ?: 0.0,
            averageDailySpending = totalExpense / dayCount
        )
    }

    fun calculateIncomeSources(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange
    ): List<IncomeSourceItem> {
        val incomes = transactions.filter {
            !isTransfer(it) && isIncome(it) && it.timestamp in dateRange.startMillis..dateRange.endMillis
        }
        val total = incomes.sumOf { it.amount }
        if (total <= 0.0) return emptyList()

        return incomes
            .groupBy { it.category.ifBlank { "Income" } }
            .entries
            .sortedByDescending { entry -> entry.value.sumOf { it.amount } }
            .mapIndexed { idx, (name, txs) ->
                val sum = txs.sumOf { it.amount }
                IncomeSourceItem(
                    name = name,
                    amount = sum,
                    percentage = ((sum / total) * 100.0).toFloat(),
                    count = txs.size,
                    color = categoryPalette[idx % categoryPalette.size]
                )
            }
    }

    fun calculateCashFlowHistory(
        transactions: List<TransactionEntity>,
        numMonths: Int = 6
    ): CashFlowSummary {
        val monthFmt = SimpleDateFormat("MMM", Locale.ENGLISH)
        val fullMonthFmt = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)
        val monthlyList = mutableListOf<CashFlowMonthData>()

        for (i in (numMonths - 1) downTo 0) {
            val startCal = Calendar.getInstance().apply {
                add(Calendar.MONTH, -i)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = Calendar.getInstance().apply {
                timeInMillis = startCal.timeInMillis
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }
            val monthTxs = transactions.filter {
                !isTransfer(it) && it.timestamp in startCal.timeInMillis..endCal.timeInMillis
            }
            val expTxs = monthTxs.filter { isExpense(it) }
            val incTxs = monthTxs.filter { isIncome(it) }
            val inc = incTxs.sumOf { it.amount }
            val exp = expTxs.sumOf { it.amount }
            val net = inc - exp
            val savingsRate = if (inc > 0.0) ((net / inc) * 100.0) else 0.0

            val topExp = expTxs.groupBy { it.category.ifBlank { "Uncategorized" } }
                .mapValues { e -> e.value.sumOf { it.amount } }
                .maxByOrNull { it.value }
            val topInc = incTxs.groupBy { it.category.ifBlank { "Income" } }
                .mapValues { e -> e.value.sumOf { it.amount } }
                .maxByOrNull { it.value }

            monthlyList.add(
                CashFlowMonthData(
                    monthLabel = monthFmt.format(startCal.time),
                    fullMonthLabel = fullMonthFmt.format(startCal.time),
                    year = startCal.get(Calendar.YEAR),
                    income = inc,
                    expense = exp,
                    net = net,
                    savingsRate = savingsRate,
                    highestExpenseCategory = topExp?.key,
                    highestExpenseAmount = topExp?.value ?: 0.0,
                    highestIncomeCategory = topInc?.key,
                    highestIncomeAmount = topInc?.value ?: 0.0
                )
            )
        }

        val totalInc = monthlyList.sumOf { it.income }
        val totalExp = monthlyList.sumOf { it.expense }
        val netFlow = totalInc - totalExp
        val overallRate = if (totalInc > 0.0) ((netFlow / totalInc) * 100.0) else 0.0

        return CashFlowSummary(
            monthlyData = monthlyList,
            totalIncome = totalInc,
            totalExpense = totalExp,
            netCashFlow = netFlow,
            savingsAmount = netFlow.coerceAtLeast(0.0),
            overallSavingsRate = overallRate
        )
    }

    fun calculateTopMerchants(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange,
        limit: Int = 5
    ): List<MerchantExpenseItem> {
        val expenses = transactions.filter {
            !isTransfer(it) && isExpense(it) && it.timestamp in dateRange.startMillis..dateRange.endMillis
        }
        return expenses
            .groupBy { it.title.trim().ifBlank { it.category.ifBlank { "General Expense" } } }
            .map { (name, txs) ->
                MerchantExpenseItem(
                    merchantName = name,
                    amount = txs.sumOf { it.amount },
                    count = txs.size
                )
            }
            .sortedByDescending { it.amount }
            .take(limit)
    }

    fun calculatePeriodComparison(
        transactions: List<TransactionEntity>,
        currentRange: InsightsDateRange
    ): PeriodComparisonData {
        val duration = (currentRange.endMillis - currentRange.startMillis + 1L).coerceAtLeast(1L)
        val prevEnd = currentRange.startMillis - 1L
        val prevStart = prevEnd - duration + 1L

        val currTxs = transactions.filter {
            !isTransfer(it) && it.timestamp in currentRange.startMillis..currentRange.endMillis
        }
        val prevTxs = transactions.filter {
            !isTransfer(it) && it.timestamp in prevStart..prevEnd
        }

        val currInc = currTxs.filter { isIncome(it) }.sumOf { it.amount }
        val prevInc = prevTxs.filter { isIncome(it) }.sumOf { it.amount }
        val currExp = currTxs.filter { isExpense(it) }.sumOf { it.amount }
        val prevExp = prevTxs.filter { isExpense(it) }.sumOf { it.amount }

        val incDiff = currInc - prevInc
        val incPct = if (prevInc > 0.0) ((incDiff / prevInc) * 100.0) else if (currInc > 0.0) 100.0 else 0.0

        val expDiff = currExp - prevExp
        val expPct = if (prevExp > 0.0) ((expDiff / prevExp) * 100.0) else if (currExp > 0.0) 100.0 else 0.0

        val currNet = currInc - currExp
        val prevNet = prevInc - prevExp
        val netDiff = currNet - prevNet
        val netPct = if (abs(prevNet) > 0.0) ((netDiff / abs(prevNet)) * 100.0) else if (currNet != 0.0) 100.0 else 0.0

        return PeriodComparisonData(
            currentIncome = currInc,
            previousIncome = prevInc,
            incomeDiff = incDiff,
            incomeChangePct = incPct,
            currentExpense = currExp,
            previousExpense = prevExp,
            expenseDiff = expDiff,
            expenseChangePct = expPct,
            currentNet = currNet,
            previousNet = prevNet,
            netDiff = netDiff,
            netChangePct = netPct
        )
    }

    /**
     * Transparent, auditable Financial Health Score (0..100) using explicit weights:
     * - Income Retention / Savings Rate: 35 pts (35%)
     * - Budget Adherence: 30 pts (30%)
     * - Debt & Credit Card Utilization: 25 pts (25%)
     * - Consistency & Completeness: 10 pts (10%)
     *
     * Applies conservative completeness clamping so incomplete profiles (missing savings goals,
     * budgets, prior-month history, or credit/debt data) cannot silently score 90+.
     */
    fun calculateFinancialHealth(
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        dateRange: InsightsDateRange,
        language: AppLanguage = AppLanguage.ENGLISH,
        accounts: List<AccountEntity> = emptyList(),
        debts: List<DebtEntity> = emptyList(),
        savingsGoals: List<SavingsGoalEntity> = emptyList(),
        allTransactions: List<TransactionEntity> = transactions
    ): FinancialHealthData {
        val periodTxs = transactions.filter {
            !isTransfer(it) && it.timestamp in dateRange.startMillis..dateRange.endMillis
        }
        val inc = periodTxs.filter { isIncome(it) }.sumOf { it.amount }
        val exp = periodTxs.filter { isExpense(it) }.sumOf { it.amount }
        val net = inc - exp
        val hasActivity = inc > 0.0 || exp > 0.0

        val activeGoals = savingsGoals.filter { !it.isCompleted && it.targetAmount > 0.0 }
        val hasAnyGoals = savingsGoals.isNotEmpty()
        val hasPriorMonthHistory = allTransactions.any {
            !isTransfer(it) && (isIncome(it) || isExpense(it)) && it.timestamp < dateRange.startMillis
        }

        // Credit card utilization
        val creditCards = accounts.filter { !it.isHidden && it.type == AccountType.CREDIT_CARD && it.creditLimit > 0.0 }
        val hasCreditCardData = creditCards.isNotEmpty()
        val cardUtilPct: Double? = if (hasCreditCardData) {
            val totalLimit = creditCards.sumOf { it.creditLimit }
            val totalUsed = creditCards.sumOf {
                com.example.data.repository.CardLedgerHelper.computeCreditCardOutstanding(it.balance)
            }
            if (totalLimit > 0.0) ((totalUsed / totalLimit) * 100.0).coerceAtLeast(0.0) else null
        } else null

        // Debt load (unsettled BORROWED debts)
        val borrowedDebts = debts.filter { it.type == DebtType.BORROWED && !it.isSettled }
        val totalBorrowedRemaining = borrowedDebts.sumOf { calculateDebtRemaining(it) }
        val hasDebtHistory = debts.isNotEmpty()
        val debtToIncomePct: Double? = if (totalBorrowedRemaining > 0.0) {
            if (inc > 0.0) ((totalBorrowedRemaining / inc) * 100.0) else 100.0
        } else null

        val missingNotesEn = mutableListOf<String>()
        val missingNotesBn = mutableListOf<String>()
        if (budgets.isEmpty()) {
            missingNotesEn.add("No budgets set — budget adherence uses a conservative 15/30 baseline.")
            missingNotesBn.add("কোনো বাজেট সেট নেই — বাজেট অনুসরণে রক্ষণশীল ১৫/৩০ বেসলাইন ব্যবহৃত হয়েছে।")
        }
        if (!hasAnyGoals) {
            missingNotesEn.add("No active savings goals — score cap applied until goals are tracked.")
            missingNotesBn.add("কোনো সক্রিয় সঞ্চয় লক্ষ্য নেই — লক্ষ্য যোগ না করা পর্যন্ত স্কোর সীমাবদ্ধ।")
        }
        if (!hasPriorMonthHistory) {
            missingNotesEn.add("No prior-month history yet — multi-month consistency is incomplete.")
            missingNotesBn.add("পূর্ববর্তী মাসের লেনদেন ইতিহাস নেই — ধারাবাহিকতা যাচাই অসম্পূর্ণ।")
        }
        if (!hasCreditCardData && !hasDebtHistory) {
            missingNotesEn.add("No credit card limits or debt records tracked — utilization uses a 16/25 baseline.")
            missingNotesBn.add("কোনো ক্রেডিট কার্ড বা ঋণের তথ্য নেই — ব্যবহারে রক্ষণশীল ১৬/২৫ বেসলাইন ব্যবহৃত হয়েছে।")
        }

        if (!hasActivity) {
            val emptySubs = listOf(
                HealthSubScore("savings", "Savings Rate", "সঞ্চয়ের হার", 0, 35, 35, "No income/expense activity", "আয় ও ব্যয়ের তথ্য নেই", false),
                HealthSubScore("budget", "Budget Adherence", "বাজেট অনুসরণ", 0, 30, 30, "Waiting for spending data", "খরচের তথ্যের অপেক্ষায়", budgets.isNotEmpty()),
                HealthSubScore("debt_card", "Debt & Card Usage", "ঋণ ও কার্ড ব্যবহার", 0, 25, 25, "Waiting for activity", "তথ্যের অপেক্ষায়", hasCreditCardData || hasDebtHistory),
                HealthSubScore("consistency", "Consistency & Data", "ধারাবাহিকতা ও তথ্য", 0, 10, 10, "Incomplete period data", "অসম্পূর্ণ তথ্য", false)
            )
            return FinancialHealthData(
                score = 0,
                rating = "No Data Yet",
                ratingBn = "এখনো তথ্য নেই",
                totalIncome = 0.0,
                totalExpenses = 0.0,
                netSavings = 0.0,
                savingsRate = null,
                expenseToIncomeRatio = null,
                budgetAdherencePct = null,
                explanation = "Add income and expense transactions in this period to calculate your calibrated score.",
                explanationBn = "আপনার প্রকৃত আর্থিক স্বাস্থ্য স্কোর পেতে এই মাসের আয় ও ব্যয় যোগ করুন।",
                letterGrade = "--",
                hasActivity = false,
                subScores = emptySubs,
                rawScoreUncapped = 0,
                scoreCap = 0,
                isCappedByCompleteness = false,
                missingDataNotes = missingNotesEn,
                missingDataNotesBn = missingNotesBn,
                creditCardUtilizationPct = cardUtilPct,
                totalBorrowedRemaining = totalBorrowedRemaining,
                debtToIncomePct = debtToIncomePct,
                activeSavingsGoalsCount = activeGoals.size,
                hasPriorMonthHistory = hasPriorMonthHistory,
                nextGradeSteps = listOf(
                    "Log your monthly income and regular expenses.",
                    "Set at least one monthly budget and one savings goal."
                ),
                nextGradeStepsBn = listOf(
                    "আপনার মাসিক আয় ও নিয়মিত ব্যয় যোগ করুন।",
                    "কমপক্ষে একটি মাসিক বাজেট ও একটি সঞ্চয় লক্ষ্য তৈরি করুন।"
                )
            )
        }

        val savingsRate = if (inc > 0.0) ((net / inc) * 100.0) else null
        val expToInc = if (inc > 0.0) ((exp / inc) * 100.0) else null

        // 1. Income Retention / Savings Rate (35 pts max)
        val savingsPts: Int = when {
            inc <= 0.0 -> 0
            savingsRate == null -> 0
            savingsRate >= 30.0 -> 35
            savingsRate >= 20.0 -> (28.0 + (savingsRate - 20.0) * 0.7).roundToInt()
            savingsRate >= 10.0 -> (20.0 + (savingsRate - 10.0) * 0.8).roundToInt()
            savingsRate >= 0.0 -> (10.0 + savingsRate * 1.0).roundToInt()
            else -> (10.0 + savingsRate * 0.25).roundToInt().coerceIn(0, 10)
        }.coerceIn(0, 35)
        val savingsDetailEn = if (savingsRate != null) {
            "Savings rate ${savingsRate.roundToInt()}% (30%+ for full 35 pts)"
        } else {
            "No income recorded this period"
        }
        val savingsDetailBn = if (savingsRate != null) {
            "সঞ্চয়ের হার ${CurrencyFormatter.convertToBanglaDigits(savingsRate.roundToInt().toString())}% (পূর্ণ ৩৫ পেতে ৩০%+ প্রয়োজন)"
        } else {
            "এই সময়ে কোনো আয় রেকর্ড করা হয়নি"
        }

        // 2. Budget Adherence (30 pts max)
        val adherencePct: Double?
        val budgetPts: Int
        val budgetDetailEn: String
        val budgetDetailBn: String
        if (budgets.isEmpty()) {
            adherencePct = null
            budgetPts = 15 // Conservative neutral baseline (NOT 100% bonus)
            budgetDetailEn = "No budgets configured (15/30 conservative baseline)"
            budgetDetailBn = "বাজেট সেট নেই (রক্ষণশীল ১৫/৩০ বেসলাইন)"
        } else {
            var withinCount = 0
            var overshootSum = 0.0
            for (b in budgets) {
                if (b.monthlyLimit <= 0.0) continue
                val spent = periodTxs.filter {
                    FinancialIntegrityValidator.isMatchingBudgetTransaction(it, b)
                }.sumOf { it.amount }
                if (spent <= b.monthlyLimit + 0.009) {
                    withinCount++
                } else {
                    overshootSum += ((spent / b.monthlyLimit) - 1.0).coerceIn(0.0, 1.0)
                }
            }
            val validCount = budgets.count { it.monthlyLimit > 0.0 }.coerceAtLeast(1)
            val ratio = withinCount.toDouble() / validCount.toDouble()
            adherencePct = (ratio * 100.0).coerceIn(0.0, 100.0)
            val overshootPenalty = (overshootSum / validCount.toDouble()) * 12.0
            budgetPts = (ratio * 30.0 - overshootPenalty).roundToInt().coerceIn(0, 30)
            budgetDetailEn = "$withinCount/$validCount budgets on track (${adherencePct.roundToInt()}%)"
            budgetDetailBn = "${CurrencyFormatter.convertToBanglaDigits(withinCount.toString())}/${CurrencyFormatter.convertToBanglaDigits(validCount.toString())} টি বাজেট সীমার মধ্যে (${CurrencyFormatter.convertToBanglaDigits(adherencePct.roundToInt().toString())}%)"
        }

        // 3. Debt & Credit Card Utilization (25 pts max)
        val hasUtilData = hasCreditCardData || hasDebtHistory
        val debtCardPts: Int
        val debtCardDetailEn: String
        val debtCardDetailBn: String
        if (!hasUtilData) {
            debtCardPts = 16 // Conservative baseline when neither credit card nor debt records exist
            debtCardDetailEn = "No card or debt records (16/25 baseline)"
            debtCardDetailBn = "কার্ড বা ঋণের তথ্য নেই (১৬/২৫ বেসলাইন)"
        } else {
            val cardPenalty: Double = if (cardUtilPct != null) {
                when {
                    cardUtilPct <= 10.0 -> 0.0
                    cardUtilPct <= 30.0 -> ((cardUtilPct - 10.0) / 20.0) * 3.0
                    cardUtilPct <= 50.0 -> 3.0 + ((cardUtilPct - 30.0) / 20.0) * 6.0
                    cardUtilPct <= 80.0 -> 9.0 + ((cardUtilPct - 50.0) / 30.0) * 6.0
                    else -> (15.0 + ((cardUtilPct - 80.0) / 20.0) * 4.0).coerceAtMost(19.0)
                }
            } else 0.0
            val debtPenalty: Double = if (debtToIncomePct != null && totalBorrowedRemaining > 0.0) {
                when {
                    debtToIncomePct <= 20.0 -> (debtToIncomePct / 20.0) * 2.0
                    debtToIncomePct <= 50.0 -> 2.0 + ((debtToIncomePct - 20.0) / 30.0) * 5.0
                    debtToIncomePct <= 100.0 -> 7.0 + ((debtToIncomePct - 50.0) / 50.0) * 5.0
                    else -> (12.0 + ((debtToIncomePct - 100.0) / 100.0) * 4.0).coerceAtMost(16.0)
                }
            } else 0.0
            val totalPenalty = (cardPenalty + if (cardPenalty > 0.0) debtPenalty * 0.75 else debtPenalty).roundToInt()
            debtCardPts = (25 - totalPenalty).coerceIn(0, 25)
            val partsEn = mutableListOf<String>()
            val partsBn = mutableListOf<String>()
            if (cardUtilPct != null) {
                partsEn.add("Card ${cardUtilPct.roundToInt()}% used")
                partsBn.add("কার্ড ${CurrencyFormatter.convertToBanglaDigits(cardUtilPct.roundToInt().toString())}% ব্যবহৃত")
            }
            if (totalBorrowedRemaining > 0.0) {
                val dtiStr = debtToIncomePct?.roundToInt()?.toString() ?: "100+"
                partsEn.add("Debt ${dtiStr}% of income")
                partsBn.add("ঋণ আয়ের ${CurrencyFormatter.convertToBanglaDigits(dtiStr)}%")
            }
            if (partsEn.isEmpty()) {
                partsEn.add("No active borrowed debt or card usage")
                partsBn.add("কোনো বকেয়া ঋণ বা কার্ড ব্যবহার নেই")
            }
            debtCardDetailEn = partsEn.joinToString(" • ")
            debtCardDetailBn = partsBn.joinToString(" • ")
        }

        // 4. Consistency & Completeness (10 pts max)
        var consistencyPts = 0
        if (inc > 0.0 && exp > 0.0) consistencyPts += 3
        if (activeGoals.isNotEmpty()) consistencyPts += 3 else if (hasAnyGoals) consistencyPts += 2
        if (budgets.isNotEmpty()) consistencyPts += 2
        if (hasPriorMonthHistory) consistencyPts += 2
        consistencyPts = consistencyPts.coerceIn(0, 10)
        val consistencyDetailEn = "$consistencyPts/10 profile signals tracked"
        val consistencyDetailBn = "${CurrencyFormatter.convertToBanglaDigits(consistencyPts.toString())}/১০ টি প্রোফাইল সূচক সক্রিয়"

        val rawSum = (savingsPts + budgetPts + debtCardPts + consistencyPts).coerceIn(0, 100)

        // Conservative completeness cap so incomplete profiles cannot silently score 90+
        val missingIncomeOrExpense = (inc <= 0.0 || exp <= 0.0)
        val scoreCap = when {
            missingIncomeOrExpense -> 68
            budgets.isEmpty() && !hasAnyGoals -> 74
            budgets.isEmpty() || !hasAnyGoals || !hasPriorMonthHistory -> 84
            !hasUtilData -> 89
            else -> 100
        }
        val finalScore = minOf(rawSum, scoreCap).coerceIn(0, 100)
        val isCapped = rawSum > scoreCap

        val (rating, ratingBn, letter) = when {
            finalScore >= 85 -> Triple("Excellent", "চমৎকার", "A")
            finalScore >= 70 -> Triple("Good", "ভালো", "B")
            finalScore >= 50 -> Triple("Fair", "মোটামুটি", "C")
            else -> Triple("Needs Attention", "মনোযোগ প্রয়োজন", "D")
        }

        val (explanation, explanationBn) = when {
            net < 0 -> (
                "Expenses exceeded income this period. Reducing top discretionary categories will recover score fast." to
                    "এই সময়ে ব্যয় আয়ের চেয়ে বেশি। অপ্রয়োজনীয় খরচ কমালে স্কোর দ্রুত বাড়বে।"
                )
            isCapped -> (
                "Raw score is $rawSum/100, capped at $scoreCap until key profile data (goals, budgets, or history) is complete." to
                    "মূল স্কোর ${CurrencyFormatter.convertToBanglaDigits(rawSum.toString())}/১০০, তবে অসম্পূর্ণ তথ্যের কারণে ${CurrencyFormatter.convertToBanglaDigits(scoreCap.toString())}-এ সীমাবদ্ধ।"
                )
            finalScore >= 85 -> (
                "Strong savings retention, controlled budgets, and healthy utilization across your full profile." to
                    "উচ্চ সঞ্চয়ের হার, নিয়ন্ত্রিত বাজেট ও স্বাস্থ্যকর কার্ড/ঋণ ব্যবহার রয়েছে।"
                )
            finalScore >= 70 -> (
                "Solid financial balance. Tighten budget overruns or trim debt/card usage to reach Grade A (85+)." to
                    "ভালো আর্থিক ভারসাম্য। গ্রেড A (৮৫+) পেতে বাজেট ও কার্ড/ঋণের ব্যবহার আরও কমান।"
                )
            finalScore >= 50 -> (
                "Moderate cushion. Boosting income retention toward 20–30% will lift your score significantly." to
                    "মাঝারি স্থিতি। সঞ্চয়ের হার ২০–৩০%-এ বাড়ালে স্কোর উল্লেখযোগ্যভাবে বাড়বে।"
                )
            else -> (
                "High spending relative to income or elevated debt/card utilization is weighing on your score." to
                    "আয়ের তুলনায় অতিরিক্ত ব্যয় বা বেশি ঋণ/কার্ড ব্যবহার স্কোর কমিয়ে দিচ্ছে।"
                )
        }

        // Concrete steps to reach 95–100
        val stepsEn = mutableListOf<String>()
        val stepsBn = mutableListOf<String>()
        if ((savingsRate ?: 0.0) < 30.0) {
            stepsEn.add("Lift your savings rate to 30%+ to earn full 35/35 on Income Retention.")
            stepsBn.add("আয় সংরক্ষণে পূর্ণ ৩৫/৩৫ পেতে সঞ্চয়ের হার ৩০%+ করুন।")
        }
        if (budgets.isEmpty()) {
            stepsEn.add("Create monthly category budgets and stay within limits for 30/30.")
            stepsBn.add("পূর্ণ ৩০/৩০ পেতে মাসিক বাজেট তৈরি করুন ও সীমার মধ্যে থাকুন।")
        } else if (budgetPts < 28) {
            stepsEn.add("Bring over-budget categories back under limit to unlock up to ${30 - budgetPts} more pts.")
            stepsBn.add("বাজেট-অতিক্রান্ত খাতগুলো নিয়ন্ত্রণে এনে আরও ${CurrencyFormatter.convertToBanglaDigits((30 - budgetPts).toString())} পয়েন্ট যোগ করুন।")
        }
        if ((cardUtilPct ?: 0.0) > 10.0) {
            stepsEn.add("Keep credit card utilization at or below 10% for top utilization points.")
            stepsBn.add("সর্বোচ্চ পয়েন্ট পেতে ক্রেডিট কার্ড ব্যবহার ১০% বা তার নিচে রাখুন।")
        }
        if (totalBorrowedRemaining > 0.0) {
            stepsEn.add("Pay down active borrowed debt below 20% of monthly income.")
            stepsBn.add("সক্রিয় ঋণের পরিমাণ মাসিক আয়ের ২০%-এর নিচে নামিয়ে আনুন।")
        }
        if (activeGoals.isEmpty()) {
            stepsEn.add("Add at least one active savings goal to remove the completeness cap.")
            stepsBn.add("স্কোরের সীমা তুলতে অন্তত একটি সক্রিয় সঞ্চয় লক্ষ্য যোগ করুন।")
        }
        if (!hasPriorMonthHistory) {
            stepsEn.add("Keep logging consistently into a second month to complete history scoring.")
            stepsBn.add("ইতিহাস স্কোর সম্পূর্ণ করতে ধারাবাহিকভাবে পরের মাসেও লেনদেন যুক্ত করুন।")
        }
        if (stepsEn.isEmpty()) {
            stepsEn.add("Maintain your current savings rate, budgets, and low utilization to stay at 95–100.")
            stepsBn.add("৯৫–১০০ স্কোর ধরে রাখতে বর্তমান সঞ্চয়, বাজেট ও কম কার্ড ব্যবহার বজায় রাখুন।")
        }

        val subScores = listOf(
            HealthSubScore(
                key = "savings",
                label = "Income Retention / Savings Rate",
                labelBn = "আয় সংরক্ষণ / সঞ্চয়ের হার",
                pointsEarned = savingsPts,
                maxPoints = 35,
                weightPct = 35,
                detail = savingsDetailEn,
                detailBn = savingsDetailBn,
                hasData = inc > 0.0
            ),
            HealthSubScore(
                key = "budget",
                label = "Budget Adherence",
                labelBn = "বাজেট অনুসরণ",
                pointsEarned = budgetPts,
                maxPoints = 30,
                weightPct = 30,
                detail = budgetDetailEn,
                detailBn = budgetDetailBn,
                hasData = budgets.isNotEmpty()
            ),
            HealthSubScore(
                key = "debt_card",
                label = "Debt & Card Utilization",
                labelBn = "ঋণ ও কার্ড ব্যবহার",
                pointsEarned = debtCardPts,
                maxPoints = 25,
                weightPct = 25,
                detail = debtCardDetailEn,
                detailBn = debtCardDetailBn,
                hasData = hasUtilData
            ),
            HealthSubScore(
                key = "consistency",
                label = "Consistency & Completeness",
                labelBn = "ধারাবাহিকতা ও সম্পূর্ণতা",
                pointsEarned = consistencyPts,
                maxPoints = 10,
                weightPct = 10,
                detail = consistencyDetailEn,
                detailBn = consistencyDetailBn,
                hasData = consistencyPts >= 8
            )
        )

        return FinancialHealthData(
            score = finalScore,
            rating = rating,
            ratingBn = ratingBn,
            totalIncome = inc,
            totalExpenses = exp,
            netSavings = net,
            savingsRate = savingsRate,
            expenseToIncomeRatio = expToInc,
            budgetAdherencePct = adherencePct,
            explanation = explanation,
            explanationBn = explanationBn,
            letterGrade = letter,
            hasActivity = true,
            subScores = subScores,
            rawScoreUncapped = rawSum,
            scoreCap = scoreCap,
            isCappedByCompleteness = isCapped,
            missingDataNotes = missingNotesEn,
            missingDataNotesBn = missingNotesBn,
            creditCardUtilizationPct = cardUtilPct,
            totalBorrowedRemaining = totalBorrowedRemaining,
            debtToIncomePct = debtToIncomePct,
            activeSavingsGoalsCount = activeGoals.size,
            hasPriorMonthHistory = hasPriorMonthHistory,
            nextGradeSteps = stepsEn,
            nextGradeStepsBn = stepsBn
        )
    }

    fun generateSmartInsights(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange,
        categories: List<CategoryEntity>,
        currencySymbol: String,
        language: AppLanguage = AppLanguage.ENGLISH
    ): List<SmartInsightItem> {
        val comparison = calculatePeriodComparison(transactions, dateRange)
        val catExpenses = calculateCategoryExpenses(transactions, dateRange, categories)
        val items = mutableListOf<SmartInsightItem>()

        if (comparison.currentExpense <= 0.0 && comparison.currentIncome <= 0.0) {
            items.add(
                SmartInsightItem(
                    title = "No Data Yet",
                    titleBn = "কোন তথ্য নেই",
                    description = "Add income and expense transactions in this period to see automated smart insights.",
                    descriptionBn = "এই সময়ের জন্য স্বয়ংক্রিয় তথ্য দেখতে লেনদেন যোগ করুন।",
                    isPositive = true
                )
            )
            return items
        }

        if (comparison.previousExpense > 0.0) {
            val expChange = comparison.expenseChangePct
            val pct = String.format(Locale.US, "%.1f", abs(expChange))
            if (expChange <= -1.0) {
                items.add(
                    SmartInsightItem(
                        title = "Spending Decreased",
                        titleBn = "ব্যয় হ্রাস পেয়েছে",
                        description = "Your spending decreased by $pct% compared with the previous period.",
                        descriptionBn = "আগের সময়ের তুলনায় আপনার খরচ ${CurrencyFormatter.localizeDigits(pct, AppLanguage.BANGLA)}% কমেছে।",
                        isPositive = true
                    )
                )
            } else if (expChange >= 1.0) {
                items.add(
                    SmartInsightItem(
                        title = "Spending Increased",
                        titleBn = "ব্যয় বৃদ্ধি পেয়েছে",
                        description = "Your spending is up by $pct% compared with the previous period.",
                        descriptionBn = "আগের সময়ের চেয়ে আপনার ব্যয় ${CurrencyFormatter.localizeDigits(pct, AppLanguage.BANGLA)}% বৃদ্ধি পেয়েছে।",
                        isPositive = false
                    )
                )
            }
        }

        val top = catExpenses.firstOrNull()
        if (top != null) {
            val amtFmt = "$currencySymbol${String.format(Locale.US, "%.0f", top.amount)}"
            val pctFmt = String.format(Locale.US, "%.0f", top.percentage)
            items.add(
                SmartInsightItem(
                    title = "Highest Spending Category",
                    titleBn = "সর্বোচ্চ খরচের খাত",
                    description = "Your highest spending category is ${top.categoryName} at $amtFmt ($pctFmt% of total).",
                    descriptionBn = "আপনার সর্বোচ্চ খরচের খাত হলো ${top.categoryName} ($amtFmt, মোট ব্যয়ের ${CurrencyFormatter.localizeDigits(pctFmt, AppLanguage.BANGLA)}%)।",
                    isPositive = top.percentage < 50f
                )
            )
        }

        if (comparison.currentIncome > 0.0) {
            val savingsRate = ((comparison.currentNet / comparison.currentIncome) * 100.0)
            val sFmt = String.format(Locale.US, "%.1f", savingsRate)
            items.add(
                SmartInsightItem(
                    title = "Savings Performance",
                    titleBn = "সঞ্চয় অগ্রগতি",
                    description = "Your savings rate is $sFmt% for the selected period.",
                    descriptionBn = "নির্বাচিত সময়ের জন্য আপনার সঞ্চয় হার ${CurrencyFormatter.localizeDigits(sFmt, AppLanguage.BANGLA)}%।",
                    isPositive = savingsRate >= 20.0
                )
            )
        }

        return items
    }

    fun escapeCsvField(raw: String): String {
        val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        if (!needsQuotes) return raw
        return "\"${raw.replace("\"", "\"\"")}\""
    }

    fun filterTransactionsForExport(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange,
        filterContext: ExportFilterContext? = null
    ): List<TransactionEntity> {
        val base = if (filterContext?.isPreFiltered == true) {
            transactions
        } else {
            transactions.filter { it.timestamp in dateRange.startMillis..dateRange.endMillis }
        }
        if (filterContext == null) return base.sortedByDescending { it.timestamp }

        return base.filter { tx ->
            val catOk = filterContext.categoryFilter.isNullOrBlank() ||
                tx.category.equals(filterContext.categoryFilter, ignoreCase = true)
            val subOk = filterContext.subcategoryFilter.isNullOrBlank() ||
                (tx.subcategory ?: "").equals(filterContext.subcategoryFilter, ignoreCase = true)
            val queryOk = filterContext.searchQuery.isNullOrBlank() ||
                tx.title.contains(filterContext.searchQuery, ignoreCase = true) ||
                tx.category.contains(filterContext.searchQuery, ignoreCase = true) ||
                stripInternalDebtTags(tx.notes).contains(filterContext.searchQuery, ignoreCase = true)
            catOk && subOk && queryOk
        }.sortedByDescending { it.timestamp }
    }

    fun getExportableTransactionsForScope(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange,
        scope: ExportScope,
        filterContext: ExportFilterContext? = null
    ): List<TransactionEntity> {
        val filtered = filterTransactionsForExport(transactions, dateRange, filterContext)
        return when (scope) {
            ExportScope.EXPENSES_BY_CATEGORY -> filtered.filter { !isTransfer(it) && isExpense(it) }
            ExportScope.TRANSACTIONS_IN_DATE_RANGE -> filtered
        }
    }

    fun hasExportableData(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange,
        scope: ExportScope,
        filterContext: ExportFilterContext? = null
    ): Boolean = getExportableTransactionsForScope(transactions, dateRange, scope, filterContext).isNotEmpty()

    fun buildExportFileName(
        scope: ExportScope,
        periodLabel: String,
        format: ExportFormat
    ): String {
        val cleanPeriod = periodLabel.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "Report" }
        val formatTag = if (format == ExportFormat.EXCEL) "_Excel" else ""
        return "HishabPati_${scope.fileSlug}_${cleanPeriod}$formatTag.${format.extension}"
    }

    fun buildCsvReport(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange,
        currencySymbol: String,
        scope: ExportScope,
        filterContext: ExportFilterContext? = null,
        accounts: List<AccountEntity> = emptyList(),
        includeUtf8Bom: Boolean = false
    ): String {
        val sb = StringBuilder()
        if (includeUtf8Bom) {
            sb.append('\uFEFF')
        }
        val scopedTxs = getExportableTransactionsForScope(transactions, dateRange, scope, filterContext)
        val accountMap = accounts.associateBy({ it.id }, { it.name })

        if (scope == ExportScope.EXPENSES_BY_CATEGORY) {
            sb.append("Category,Subcategories,Transactions,Amount ($currencySymbol),Percentage (%)\n")
            val total = scopedTxs.sumOf { it.amount }
            val grouped = scopedTxs.groupBy { it.category.ifBlank { "Uncategorized" } }
                .entries
                .sortedByDescending { e -> e.value.sumOf { it.amount } }
            for ((cat, list) in grouped) {
                val sum = list.sumOf { it.amount }
                val pct = if (total > 0.0) (sum / total) * 100.0 else 0.0
                val subs = list.mapNotNull { it.subcategory?.takeIf { s -> s.isNotBlank() } }
                    .distinct()
                    .joinToString("; ")
                sb.append(
                    listOf(
                        escapeCsvField(cat),
                        escapeCsvField(subs),
                        list.size.toString(),
                        String.format(Locale.US, "%.2f", sum),
                        String.format(Locale.US, "%.2f%%", pct)
                    ).joinToString(",")
                ).append('\n')
            }
            sb.append(
                listOf(
                    "Total",
                    "All matching expense categories",
                    scopedTxs.size.toString(),
                    String.format(Locale.US, "%.2f", total),
                    "100.00%"
                ).joinToString(",")
            ).append('\n')
        } else {
            sb.append("Date,Type,Title,Category,Subcategory,Wallet,Amount ($currencySymbol),Notes\n")
            val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH)
            for (tx in scopedTxs) {
                val walletName = accountMap[tx.accountId] ?: tx.accountId
                sb.append(
                    listOf(
                        escapeCsvField(df.format(Date(tx.timestamp))),
                        escapeCsvField(tx.type.name),
                        escapeCsvField(tx.title),
                        escapeCsvField(tx.category),
                        escapeCsvField(tx.subcategory ?: ""),
                        escapeCsvField(walletName),
                        String.format(Locale.US, "%.2f", tx.amount),
                        escapeCsvField(stripInternalDebtTags(tx.notes))
                    ).joinToString(",")
                ).append('\n')
            }
        }
        return sb.toString()
    }

    fun buildSummaryTextReport(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange,
        currencySymbol: String,
        categories: List<CategoryEntity> = emptyList(),
        scope: ExportScope = ExportScope.EXPENSES_BY_CATEGORY,
        filterContext: ExportFilterContext? = null,
        accounts: List<AccountEntity> = emptyList()
    ): String {
        val scopedTxs = getExportableTransactionsForScope(transactions, dateRange, scope, filterContext)
        val sb = StringBuilder()
        val periodTitle = filterContext?.periodLabel ?: dateRange.formattedDisplay
        sb.appendLine("Hishab Pati — ${scope.title}")
        sb.appendLine("Period: $periodTitle")
        sb.appendLine("Total Matching Records: ${scopedTxs.size}")
        sb.appendLine("----------------------------------------")

        if (scope == ExportScope.EXPENSES_BY_CATEGORY) {
            val total = scopedTxs.sumOf { it.amount }
            sb.appendLine("Total Expenses: $currencySymbol${String.format(Locale.US, "%.2f", total)}")
            sb.appendLine()
            val grouped = scopedTxs.groupBy { it.category.ifBlank { "Uncategorized" } }
                .entries
                .sortedByDescending { e -> e.value.sumOf { it.amount } }
            grouped.forEachIndexed { idx, (cat, list) ->
                val sum = list.sumOf { it.amount }
                val pct = if (total > 0.0) (sum / total) * 100.0 else 0.0
                sb.appendLine("${idx + 1}. $cat: $currencySymbol${String.format(Locale.US, "%.2f", sum)} (${String.format(Locale.US, "%.1f", pct)}%, ${list.size} tx)")
            }
        } else {
            val accountMap = accounts.associateBy({ it.id }, { it.name })
            val df = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            for (tx in scopedTxs) {
                val walletName = accountMap[tx.accountId] ?: "Wallet"
                sb.appendLine("${df.format(Date(tx.timestamp))} | ${tx.type.name} | ${tx.title.ifBlank { tx.category }} | $walletName | $currencySymbol${String.format(Locale.US, "%.2f", tx.amount)}")
            }
        }
        return sb.toString().trimEnd()
    }

    fun generatePdfReportBytes(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange,
        currencySymbol: String,
        categories: List<CategoryEntity> = emptyList(),
        scope: ExportScope = ExportScope.EXPENSES_BY_CATEGORY,
        filterContext: ExportFilterContext? = null,
        accounts: List<AccountEntity> = emptyList()
    ): ByteArray {
        val summary = buildSummaryTextReport(
            transactions = transactions,
            dateRange = dateRange,
            currencySymbol = currencySymbol,
            categories = categories,
            scope = scope,
            filterContext = filterContext,
            accounts = accounts
        )
        return buildStandardPdf14Bytes(summary.lines())
    }

    private fun escapePdfLiteral(text: String): String {
        val sb = StringBuilder()
        for (ch in text) {
            when {
                ch == '\\' || ch == '(' || ch == ')' -> {
                    sb.append('\\').append(ch)
                }
                ch.code in 32..126 -> sb.append(ch)
                else -> sb.append('?')
            }
        }
        return sb.toString()
    }

    private fun buildStandardPdf14Bytes(lines: List<String>): ByteArray {
        val streamBuilder = StringBuilder()
        streamBuilder.append("BT\n/F1 10 Tf\n50 760 Td\n14 TL\n")
        for (line in lines.take(48)) {
            streamBuilder.append("(${escapePdfLiteral(line)}) Tj T*\n")
        }
        streamBuilder.append("ET\n")
        val contentBytes = streamBuilder.toString().toByteArray(Charsets.US_ASCII)

        val out = ByteArrayOutputStream()
        fun writeAscii(s: String) {
            out.write(s.toByteArray(Charsets.US_ASCII))
        }

        val offsets = IntArray(6)
        writeAscii("%PDF-1.4\n")
        offsets[1] = out.size()
        writeAscii("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n")
        offsets[2] = out.size()
        writeAscii("2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n")
        offsets[3] = out.size()
        writeAscii("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >> endobj\n")
        offsets[4] = out.size()
        writeAscii("4 0 obj << /Length ${contentBytes.size} >> stream\n")
        out.write(contentBytes)
        writeAscii("endstream endobj\n")
        offsets[5] = out.size()
        writeAscii("5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n")

        val xrefOffset = out.size()
        writeAscii("xref\n0 6\n0000000000 65535 f \n")
        for (i in 1..5) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", offsets[i]))
        }
        writeAscii("trailer << /Size 6 /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
        return out.toByteArray()
    }

    fun calculateCategoryIncomes(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange,
        categories: List<CategoryEntity> = emptyList()
    ): List<CategoryExpenseItem> {
        val incomes = transactions.filter {
            !isTransfer(it) && isIncome(it) && it.timestamp in dateRange.startMillis..dateRange.endMillis
        }
        val total = incomes.sumOf { it.amount }
        if (total <= 0.0) return emptyList()

        return incomes
            .groupBy { it.category.ifBlank { "Uncategorized Income" } }
            .entries
            .sortedByDescending { entry -> entry.value.sumOf { it.amount } }
            .mapIndexed { idx, (catName, txs) ->
                val sum = txs.sumOf { it.amount }
                val pct = ((sum / total) * 100.0).toFloat()
                CategoryExpenseItem(
                    categoryName = catName,
                    amount = sum,
                    percentage = pct,
                    count = txs.size,
                    color = getCategoryColor(catName, categories, idx)
                )
            }
    }

    fun calculateSubcategoryIncomes(
        transactions: List<TransactionEntity>,
        categoryName: String,
        dateRange: InsightsDateRange,
        subcategories: List<SubcategoryEntity> = emptyList()
    ): List<SubcategoryExpenseItem> {
        val matching = transactions.filter {
            !isTransfer(it) &&
                isIncome(it) &&
                it.timestamp in dateRange.startMillis..dateRange.endMillis &&
                it.category.equals(categoryName, ignoreCase = true)
        }
        val total = matching.sumOf { it.amount }
        if (total <= 0.0) return emptyList()

        return matching
            .groupBy { it.subcategory?.takeIf { s -> s.isNotBlank() } ?: "Income" }
            .entries
            .sortedByDescending { entry -> entry.value.sumOf { it.amount } }
            .mapIndexed { idx, (subName, txs) ->
                val sum = txs.sumOf { it.amount }
                val pct = ((sum / total) * 100.0).toFloat()
                SubcategoryExpenseItem(
                    subcategoryName = subName,
                    amount = sum,
                    percentageOfCategory = pct,
                    count = txs.size,
                    color = subcategoryPalette[idx % subcategoryPalette.size]
                )
            }
    }

    fun calculateIncomeTrend(
        transactions: List<TransactionEntity>,
        period: InsightsPeriod,
        dateRange: InsightsDateRange
    ): SpendingTrendSummary {
        val incomes = transactions.filter {
            !isTransfer(it) && isIncome(it) && it.timestamp in dateRange.startMillis..dateRange.endMillis
        }
        val totalIncome = incomes.sumOf { it.amount }
        val points = mutableListOf<SpendingTrendPoint>()

        when (period) {
            InsightsPeriod.DAILY -> {
                val hourFormat = SimpleDateFormat("h a", Locale.ENGLISH)
                val stepMillis = 4L * 3600L * 1000L
                for (i in 0 until 6) {
                    val s = dateRange.startMillis + i * stepMillis
                    val e = if (i == 5) dateRange.endMillis else (s + stepMillis - 1)
                    val blockIncomes = incomes.filter { it.timestamp in s..e }.sumOf { it.amount }
                    val label = hourFormat.format(Date(s))
                    points.add(SpendingTrendPoint(label = label, amount = blockIncomes, timestamp = s))
                }
            }
            InsightsPeriod.THIS_YEAR, InsightsPeriod.LAST_YEAR -> {
                val cal = Calendar.getInstance().apply { timeInMillis = dateRange.startMillis }
                val monthFmt = SimpleDateFormat("MMM", Locale.ENGLISH)
                for (m in 0 until 12) {
                    cal.set(Calendar.MONTH, m)
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    val s = cal.timeInMillis
                    cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                    cal.set(Calendar.HOUR_OF_DAY, 23)
                    cal.set(Calendar.MINUTE, 59)
                    cal.set(Calendar.SECOND, 59)
                    cal.set(Calendar.MILLISECOND, 999)
                    val e = cal.timeInMillis
                    val sum = incomes.filter { it.timestamp in s..e }.sumOf { it.amount }
                    points.add(SpendingTrendPoint(label = monthFmt.format(Date(s)), amount = sum, timestamp = s))
                }
            }
            else -> {
                val dayFmt = if (period == InsightsPeriod.THIS_WEEK) {
                    SimpleDateFormat("EEE", Locale.ENGLISH)
                } else {
                    SimpleDateFormat("dd/MM", Locale.ENGLISH)
                }
                val cal = Calendar.getInstance().apply { timeInMillis = dateRange.startMillis }
                while (cal.timeInMillis <= dateRange.endMillis) {
                    val s = cal.timeInMillis
                    val endOfDay = Calendar.getInstance().apply {
                        timeInMillis = s
                        set(Calendar.HOUR_OF_DAY, 23)
                        set(Calendar.MINUTE, 59)
                        set(Calendar.SECOND, 59)
                        set(Calendar.MILLISECOND, 999)
                    }.timeInMillis
                    val sum = incomes.filter { it.timestamp in s..endOfDay }.sumOf { it.amount }
                    points.add(SpendingTrendPoint(label = dayFmt.format(Date(s)), amount = sum, timestamp = s))
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
            }
        }

        val maxPt = points.maxByOrNull { it.amount }
        val dayCount = (((dateRange.endMillis - dateRange.startMillis) / (24L * 3600L * 1000L)).toInt() + 1).coerceAtLeast(1)
        return SpendingTrendSummary(
            points = points,
            totalExpense = totalIncome,
            highestDayLabel = if ((maxPt?.amount ?: 0.0) > 0.0) maxPt?.label ?: "-" else "-",
            highestDayAmount = maxPt?.amount ?: 0.0,
            averageDailySpending = totalIncome / dayCount
        )
    }

    fun calculateTopIncomePayers(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange,
        limit: Int = 5
    ): List<MerchantExpenseItem> {
        val incomes = transactions.filter {
            !isTransfer(it) && isIncome(it) && it.timestamp in dateRange.startMillis..dateRange.endMillis
        }
        return incomes
            .groupBy { it.title.trim().ifBlank { it.category.ifBlank { "Income" } } }
            .map { (name, txs) ->
                MerchantExpenseItem(
                    merchantName = name,
                    amount = txs.sumOf { it.amount },
                    count = txs.size
                )
            }
            .sortedByDescending { it.amount }
            .take(limit)
    }

    fun generateSmartIncomeInsights(
        transactions: List<TransactionEntity>,
        dateRange: InsightsDateRange,
        categories: List<CategoryEntity>,
        currencySymbol: String,
        language: AppLanguage = AppLanguage.ENGLISH
    ): List<SmartInsightItem> {
        val comparison = calculatePeriodComparison(transactions, dateRange)
        val catIncomes = calculateCategoryIncomes(transactions, dateRange, categories)
        val items = mutableListOf<SmartInsightItem>()

        if (comparison.currentIncome <= 0.0) {
            items.add(
                SmartInsightItem(
                    title = "No Data Yet",
                    titleBn = "কোন তথ্য নেই",
                    description = "Add income transactions in this period to see automated income insights.",
                    descriptionBn = "এই সময়ের জন্য স্বয়ংক্রিয় আয়ের তথ্য দেখতে লেনদেন যোগ করুন।",
                    isPositive = true
                )
            )
            return items
        }

        if (comparison.previousIncome > 0.0) {
            val incChange = comparison.incomeChangePct
            val pct = String.format(Locale.US, "%.1f", abs(incChange))
            if (incChange >= 1.0) {
                items.add(
                    SmartInsightItem(
                        title = "Income Increased",
                        titleBn = "আয় বৃদ্ধি পেয়েছে",
                        description = "Your income increased by $pct% compared with the previous period.",
                        descriptionBn = "আগের সময়ের তুলনায় আপনার আয় ${CurrencyFormatter.localizeDigits(pct, AppLanguage.BANGLA)}% বৃদ্ধি পেয়েছে।",
                        isPositive = true
                    )
                )
            } else if (incChange <= -1.0) {
                items.add(
                    SmartInsightItem(
                        title = "Income Decreased",
                        titleBn = "আয় হ্রাস পেয়েছে",
                        description = "Your income decreased by $pct% compared with the previous period.",
                        descriptionBn = "আগের সময়ের তুলনায় আপনার আয় ${CurrencyFormatter.localizeDigits(pct, AppLanguage.BANGLA)}% হ্রাস পেয়েছে।",
                        isPositive = false
                    )
                )
            }
        }

        val top = catIncomes.firstOrNull()
        if (top != null) {
            val amtFmt = "$currencySymbol${String.format(Locale.US, "%.0f", top.amount)}"
            val pctFmt = String.format(Locale.US, "%.0f", top.percentage)
            items.add(
                SmartInsightItem(
                    title = "Top Income Source",
                    titleBn = "প্রধান আয়ের উৎস",
                    description = "Your primary income source is ${top.categoryName} at $amtFmt ($pctFmt% of total).",
                    descriptionBn = "আপনার প্রধান আয়ের উৎস হলো ${top.categoryName} ($amtFmt, মোট আয়ের ${CurrencyFormatter.localizeDigits(pctFmt, AppLanguage.BANGLA)}%)।",
                    isPositive = true
                )
            )
        }

        return items
    }
}

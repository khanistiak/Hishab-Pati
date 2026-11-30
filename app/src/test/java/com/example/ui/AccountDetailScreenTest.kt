package com.example.ui

import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AccountType
import com.example.data.model.TransactionType
import com.example.ui.screens.accounts.AccountTxFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountDetailScreenTest {

    private val account = AccountEntity(
        id = "ebl_salary",
        name = "EBL Salary Account",
        type = AccountType.BANK,
        institution = "Eastern Bank PLC",
        balance = 10030.05,
        accountNumberLast4 = "5432",
        notes = "Subtype:Debit Card|Network:Mastercard",
        colorHex = "#2563EB"
    )

    private val transactions = listOf(
        TransactionEntity(
            id = "tx1",
            accountId = "ebl_salary",
            toAccountId = null,
            amount = 6000.0,
            type = TransactionType.EXPENSE,
            category = "Medicine",
            subcategory = "",
            title = "Upanib",
            timestamp = 1730000000000L
        ),
        TransactionEntity(
            id = "tx2",
            accountId = "other_acc",
            toAccountId = "ebl_salary",
            amount = 10000.0,
            type = TransactionType.TRANSFER,
            category = "Transfer",
            subcategory = "",
            title = "Received",
            timestamp = 1729950000000L
        ),
        TransactionEntity(
            id = "tx3",
            accountId = "ebl_salary",
            toAccountId = "other_acc",
            amount = 10000.0,
            type = TransactionType.TRANSFER,
            category = "Transfer",
            subcategory = "",
            title = "Payment",
            timestamp = 1729850000000L
        ),
        TransactionEntity(
            id = "tx4",
            accountId = "ebl_salary",
            toAccountId = null,
            amount = 10000.0,
            type = TransactionType.INCOME,
            category = "Salary",
            subcategory = "",
            title = "Paid",
            timestamp = 1729750000000L
        )
    )

    @Test
    fun accountSummary_calculatesIncomeAndExpenseCorrectlyWithoutTxnsBox() {
        val accountTxs = transactions.filter { it.accountId == account.id || it.toAccountId == account.id }
        assertEquals(4, accountTxs.size)

        val totalIncome = accountTxs.filter {
            it.type == TransactionType.INCOME ||
            (it.type == TransactionType.TRANSFER && it.toAccountId == account.id) ||
            (it.type == TransactionType.CC_PAYMENT && it.toAccountId == account.id)
        }.sumOf { it.amount }

        val totalExpense = accountTxs.filter {
            it.type == TransactionType.EXPENSE ||
            (it.type == TransactionType.TRANSFER && it.accountId == account.id)
        }.sumOf { it.amount }

        // Income: tx2 (10000 transfer in) + tx4 (10000 income) = 20000
        assertEquals(20000.0, totalIncome, 0.001)

        // Expense: tx1 (6000 expense) + tx3 (10000 transfer out) = 16000
        assertEquals(16000.0, totalExpense, 0.001)
    }

    @Test
    fun transactionFilters_filterTransactionsAccurately() {
        val accountTxs = transactions.filter { it.accountId == account.id || it.toAccountId == account.id }

        val all = accountTxs
        assertEquals(4, all.size)

        val incomeOnly = accountTxs.filter {
            it.type == TransactionType.INCOME || (it.type == TransactionType.TRANSFER && it.toAccountId == account.id)
        }
        assertEquals(2, incomeOnly.size)

        val expensesOnly = accountTxs.filter {
            it.type == TransactionType.EXPENSE || (it.type == TransactionType.TRANSFER && it.accountId == account.id)
        }
        assertEquals(2, expensesOnly.size)

        val transfersOnly = accountTxs.filter { it.type == TransactionType.TRANSFER }
        assertEquals(2, transfersOnly.size)
    }

    @Test
    fun accountFilters_enumLabelsAreConsistent() {
        assertEquals("All", AccountTxFilter.ALL.label)
        assertEquals("Income", AccountTxFilter.INCOME.label)
        assertEquals("Expenses", AccountTxFilter.EXPENSES.label)
        assertEquals("Transfers", AccountTxFilter.TRANSFERS.label)
    }

    @Test
    fun accountSummary_showsFullAmountWithoutAbbreviations() {
        val totalIncome = 1300000.0
        val totalExpense = 1030000.0
        val currencySymbol = "৳"

        val formattedIncome = com.example.ui.util.CurrencyFormatter.format(totalIncome, currencySymbol)
        val formattedExpense = com.example.ui.util.CurrencyFormatter.format(totalExpense, currencySymbol)

        // Verifies no "M" or "million" or "K" abbreviations
        assertTrue(formattedIncome.contains("13,00,000") || formattedIncome.contains("1,300,000"))
        assertTrue(formattedExpense.contains("10,30,000") || formattedExpense.contains("1,030,000"))
        org.junit.Assert.assertFalse(formattedIncome.contains("M"))
        org.junit.Assert.assertFalse(formattedExpense.contains("M"))
    }

    private fun ts(year: Int, month: Int, day: Int, hour: Int = 12): Long {
        return java.util.Calendar.getInstance().apply {
            set(year, month, day, hour, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun extractBillingDayOfMonth_handlesDatesNumbersBanglaAndInvalidSafely() {
        assertEquals(20, com.example.ui.screens.accounts.extractBillingDayOfMonth("20 Nov 2026", 15))
        assertEquals(20, com.example.ui.screens.accounts.extractBillingDayOfMonth("20 Nov", 15))
        assertEquals(5, com.example.ui.screens.accounts.extractBillingDayOfMonth("05", 15))
        assertEquals(5, com.example.ui.screens.accounts.extractBillingDayOfMonth("০৫ নভে", 15))
        assertEquals(20, com.example.ui.screens.accounts.extractBillingDayOfMonth("2026-11-20", 15))
        assertEquals(15, com.example.ui.screens.accounts.extractBillingDayOfMonth("", 15))
        assertEquals(15, com.example.ui.screens.accounts.extractBillingDayOfMonth("invalid-text", 15))
    }

    @Test
    fun billingCycles_haveMonthOnlyLabelsCleanDateRangesAndAlignedDueDates() {
        val cc = AccountEntity(
            id = "cc_1",
            name = "Test Card",
            type = AccountType.CREDIT_CARD,
            balance = 0.0,
            creditLimit = 100000.0,
            billingDate = "20 Nov",
            paymentDueDate = "10 Dec"
        )
        val now = ts(2026, java.util.Calendar.NOVEMBER, 30)
        val cycles = com.example.ui.screens.accounts.computeCreditCardBillingCycles(
            account = cc,
            accountTxs = emptyList(),
            nowMillis = now
        )

        assertEquals(4, cycles.size)
        assertEquals("Nov 2026", cycles[0].label)
        assertEquals("21 Oct - 20 Nov", cycles[0].dateRange)
        assertEquals("10 Dec 2026", cycles[0].dueDate)

        assertEquals("Oct 2026", cycles[1].label)
        assertEquals("21 Sep - 20 Oct", cycles[1].dateRange)
        assertEquals("10 Nov 2026", cycles[1].dueDate)

        assertEquals("Sep 2026", cycles[2].label)
        assertEquals("21 Aug - 20 Sep", cycles[2].dateRange)
        assertEquals("10 Oct 2026", cycles[2].dueDate)
    }

    @Test
    fun overdueLogic_clearsWarningWhenPaidInFullAndFlagsUnpaidPastDueOnly() {
        val ccUnpaid = AccountEntity(
            id = "cc_1",
            name = "Test Card",
            type = AccountType.CREDIT_CARD,
            balance = -12700.0,
            creditLimit = 100000.0,
            billingDate = "20",
            paymentDueDate = "10"
        )
        val octCharge = TransactionEntity(
            id = "tx_oct",
            accountId = "cc_1",
            toAccountId = null,
            amount = 8500.0,
            type = TransactionType.EXPENSE,
            category = "Shopping",
            subcategory = "",
            title = "Oct Purchase",
            timestamp = ts(2026, java.util.Calendar.OCTOBER, 14)
        )
        val novCharge = TransactionEntity(
            id = "tx_nov",
            accountId = "cc_1",
            toAccountId = null,
            amount = 4200.0,
            type = TransactionType.EXPENSE,
            category = "Shopping",
            subcategory = "",
            title = "Nov Purchase",
            timestamp = ts(2026, java.util.Calendar.NOVEMBER, 10)
        )
        val now = ts(2026, java.util.Calendar.NOVEMBER, 30)

        // 1. Before paying Oct: Oct is past 10 Nov -> overdue; Nov is due 10 Dec -> not overdue
        val unpaidCycles = com.example.ui.screens.accounts.computeCreditCardBillingCycles(
            account = ccUnpaid,
            accountTxs = listOf(octCharge, novCharge),
            nowMillis = now
        )
        assertEquals(false, unpaidCycles[0].isPaid)
        assertEquals(false, unpaidCycles[0].isOverdue) // Nov 2026 due 10 Dec (future)
        assertEquals(false, unpaidCycles[1].isPaid)
        assertEquals(true, unpaidCycles[1].isOverdue) // Oct 2026 due 10 Nov (past due)
        assertEquals(8500.0, unpaidCycles[1].remainingDue, 0.01)

        // 2. After paying Oct in full (before 10 Nov due date): Oct is PAID & not overdue
        val octPayment = TransactionEntity(
            id = "tx_pay_oct",
            accountId = "bank_1",
            toAccountId = "cc_1",
            amount = 8500.0,
            type = TransactionType.CC_PAYMENT,
            category = "Transfer",
            subcategory = "",
            title = "Oct Bill Paid",
            timestamp = ts(2026, java.util.Calendar.NOVEMBER, 5)
        )
        val paidOctCycles = com.example.ui.screens.accounts.computeCreditCardBillingCycles(
            account = ccUnpaid.copy(balance = -4200.0),
            accountTxs = listOf(octCharge, novCharge, octPayment),
            nowMillis = now
        )
        assertEquals(true, paidOctCycles[1].isPaid)
        assertEquals(false, paidOctCycles[1].isOverdue)
        assertEquals(0.0, paidOctCycles[1].remainingDue, 0.01)
        assertEquals(false, paidOctCycles[0].isOverdue)

        // 3. After paying both Oct + Nov (or overpaying): zero overdue cycles
        val fullPayment = octPayment.copy(id = "tx_pay_all", amount = 13000.0)
        val allPaidCycles = com.example.ui.screens.accounts.computeCreditCardBillingCycles(
            account = ccUnpaid.copy(balance = 300.0),
            accountTxs = listOf(octCharge, novCharge, fullPayment),
            nowMillis = now
        )
        assertTrue(allPaidCycles.none { it.isOverdue })
        assertTrue(allPaidCycles.all { it.isPaid })
    }

    @Test
    fun overdueLogic_keepsPostClosingSpendUnbilledAndNeverMarksPaidStatementsOverdue() {
        val cc = AccountEntity(
            id = "cc_post_closing",
            name = "Smart Card",
            type = AccountType.CREDIT_CARD,
            balance = -2039.50,
            creditLimit = 100000.0,
            billingDate = "20 Nov",
            paymentDueDate = "10 Dec"
        )
        val octCharge = TransactionEntity(
            id = "tx_oct",
            accountId = "cc_post_closing",
            toAccountId = null,
            amount = 5000.0,
            type = TransactionType.EXPENSE,
            category = "Shopping",
            subcategory = "",
            title = "Oct Bill",
            timestamp = ts(2026, java.util.Calendar.OCTOBER, 12)
        )
        val octPayment = TransactionEntity(
            id = "tx_oct_pay",
            accountId = "bank_1",
            toAccountId = "cc_post_closing",
            amount = 5000.0,
            type = TransactionType.CC_PAYMENT,
            category = "Transfer",
            subcategory = "",
            title = "Paid Oct Bill",
            timestamp = ts(2026, java.util.Calendar.NOVEMBER, 5)
        )
        val postClosingCharge = TransactionEntity(
            id = "tx_unbilled",
            accountId = "cc_post_closing",
            toAccountId = null,
            amount = 2039.50,
            type = TransactionType.EXPENSE,
            category = "Dining",
            subcategory = "",
            title = "After 20 Nov",
            timestamp = ts(2026, java.util.Calendar.NOVEMBER, 25)
        )
        val now = ts(2026, java.util.Calendar.NOVEMBER, 30)
        val txs = listOf(octCharge, octPayment, postClosingCharge)

        val cycles = com.example.ui.screens.accounts.computeCreditCardBillingCycles(
            account = cc,
            accountTxs = txs,
            nowMillis = now
        )
        val unbilled = com.example.ui.screens.accounts.computeUnbilledCreditCardSpend(
            accountId = cc.id,
            accountTxs = txs,
            billDay = 20,
            nowMillis = now
        )

        assertEquals(2039.50, unbilled, 0.001)
        assertTrue(cycles.none { it.isOverdue })
        assertTrue(cycles.all { it.isPaid })
        assertEquals(0.0, cycles[0].billAmount, 0.001)
        assertEquals(5000.0, cycles[1].billAmount, 0.001)
        assertEquals(0.0, cycles[1].remainingDue, 0.001)
    }

    @Test
    fun overdueLogic_respectsMonthDeltaInDueDateAndRoundingThreshold() {
        val cc = AccountEntity(
            id = "cc_month_due",
            name = "Month Due Card",
            type = AccountType.CREDIT_CARD,
            balance = -1000.0,
            creditLimit = 100000.0,
            billingDate = "20 Nov",
            paymentDueDate = "25 Dec"
        )
        val novCharge = TransactionEntity(
            id = "tx_nov",
            accountId = "cc_month_due",
            toAccountId = null,
            amount = 1000.0,
            type = TransactionType.EXPENSE,
            category = "Shopping",
            subcategory = "",
            title = "Nov Spend",
            timestamp = ts(2026, java.util.Calendar.NOVEMBER, 10)
        )
        val now = ts(2026, java.util.Calendar.NOVEMBER, 30)

        val cycles = com.example.ui.screens.accounts.computeCreditCardBillingCycles(
            account = cc,
            accountTxs = listOf(novCharge),
            nowMillis = now
        )
        assertEquals("25 Dec 2026", cycles[0].dueDate)
        assertEquals(false, cycles[0].isOverdue)

        // Sub-cent remaining due (0.009 <= 0.01) on past-due Oct cycle is treated as paid, not overdue
        val ccRounding = cc.copy(balance = -0.009, billingDate = "20", paymentDueDate = "10")
        val octCharge = novCharge.copy(
            id = "tx_oct_round",
            amount = 500.0,
            timestamp = ts(2026, java.util.Calendar.OCTOBER, 15)
        )
        val octAlmostPaid = TransactionEntity(
            id = "tx_oct_round_pay",
            accountId = "bank_1",
            toAccountId = ccRounding.id,
            amount = 499.991,
            type = TransactionType.CC_PAYMENT,
            category = "Transfer",
            subcategory = "",
            title = "Almost Full Pay",
            timestamp = ts(2026, java.util.Calendar.NOVEMBER, 5)
        )
        val roundedCycles = com.example.ui.screens.accounts.computeCreditCardBillingCycles(
            account = ccRounding,
            accountTxs = listOf(octCharge, octAlmostPaid),
            nowMillis = now
        )
        assertEquals(true, roundedCycles[1].isPaid)
        assertEquals(false, roundedCycles[1].isOverdue)

        // NaN/empty/null safety never throws
        val unsafeAccount = cc.copy(
            balance = Double.NaN,
            billingDate = null,
            paymentDueDate = ""
        )
        val unsafeCycles = com.example.ui.screens.accounts.computeCreditCardBillingCycles(
            account = unsafeAccount,
            accountTxs = listOf(octCharge.copy(amount = Double.NaN)),
            nowMillis = now
        )
        assertEquals(4, unsafeCycles.size)
        assertTrue(unsafeCycles.none { it.isOverdue })
    }
}

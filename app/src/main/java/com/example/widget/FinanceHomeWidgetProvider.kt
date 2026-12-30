package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.RemoteViews
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.AppDatabase
import com.example.data.local.UserSettingsPreferences
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.DebtType
import com.example.data.model.ThemeColorOption
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionType
import com.example.ui.screens.plan.calculateDebtRemaining
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class WidgetBudgetItem(
    val id: String,
    val title: String,
    val spent: Double,
    val limit: Double,
    val alertPercentage: Int = 80
)

data class WidgetLoanItem(
    val id: String,
    val personName: String,
    val type: DebtType,
    val remaining: Double,
    val dueLabel: String
)

data class WidgetBillItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val isCreditCard: Boolean
)

data class WidgetGoalItem(
    val id: String,
    val name: String,
    val savedAmount: Double,
    val targetAmount: Double,
    val isCompleted: Boolean
)

/**
 * Immutable snapshot rendered into the home-screen finance widget.
 */
data class FinanceWidgetSnapshot(
    val totalBalance: Double = 0.0,
    val selectedWalletName: String? = null,
    val hideBalance: Boolean = false,
    val expandedSection: WidgetExpandedSection = WidgetExpandedSection.LATEST_TRANSACTIONS,
    val cashflowPeriod: WidgetCashflowPeriod = WidgetCashflowPeriod.THIS_MONTH,
    val monthIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val todayIncome: Double = 0.0,
    val todayExpense: Double = 0.0,
    val currencySymbol: String = "৳",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val themeColor: ThemeColorOption = ThemeColorOption.ROYAL_INDIGO,
    val latestTransactions: List<TransactionEntity> = emptyList(),
    val budgetItems: List<WidgetBudgetItem> = emptyList(),
    val hasBudget: Boolean = false,
    val safeToSpendDaily: Double = 0.0,
    val daysRemaining: Int = 0,
    val isOverBudget: Boolean = false,
    val isFinalDayOfMonth: Boolean = false,
    val loanItems: List<WidgetLoanItem> = emptyList(),
    val billItems: List<WidgetBillItem> = emptyList(),
    val goalItems: List<WidgetGoalItem> = emptyList()
)

/**
 * Resizable Android home-screen finance widget rendering a clean Hero Card when compact
 * and a single unified Bento box (hero top band + selectable expanded section) when expanded taller,
 * featuring true Royal Indigo / Settings-synced gradients, balance source selection,
 * inline hide-balance eye toggle, and clip-free responsive sizing.
 */
class FinanceHomeWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context?, intent: Intent?) {
        val safeContext = context ?: return
        val safeIntent = intent ?: return
        if (safeIntent.action == FinanceWidgetContracts.ACTION_TOGGLE_HIDE_BALANCE ||
            safeIntent.action == FinanceWidgetContracts.ACTION_TOGGLE_CASHFLOW_PERIOD
        ) {
            val action = safeIntent.action
            val appContext = safeContext.applicationContext ?: safeContext
            val pendingResult = goAsync()
            widgetScope.launch {
                try {
                    withTimeoutOrNull(8_000L) {
                        if (action == FinanceWidgetContracts.ACTION_TOGGLE_CASHFLOW_PERIOD) {
                            WidgetSettingsStore.toggleCashflowPeriod(appContext)
                        } else {
                            WidgetSettingsStore.toggleHideBalance(appContext)
                        }
                        FinanceWidgetUpdater.refreshAllSync(appContext)
                    }
                } catch (_: Throwable) {
                    // Never allow a broadcast exception to crash the launcher or app
                } finally {
                    runCatching { pendingResult.finish() }
                }
            }
            return
        }
        super.onReceive(safeContext, safeIntent)
    }

    override fun onUpdate(
        context: Context?,
        appWidgetManager: AppWidgetManager?,
        appWidgetIds: IntArray?
    ) {
        val safeContext = context ?: return
        val safeManager = appWidgetManager ?: return
        val ids = appWidgetIds?.takeIf { it.isNotEmpty() } ?: return
        val appContext = safeContext.applicationContext ?: safeContext

        val initialSnapshot = FinanceWidgetDataLoader.getFreshCachedSnapshot(maxAgeMs = 60_000L)
            ?: FinanceWidgetSnapshot()
        for (appWidgetId in ids) {
            runCatching {
                val options = runCatching { safeManager.getAppWidgetOptions(appWidgetId) }.getOrNull()
                val views = FinanceWidgetRenderer.buildRemoteViews(
                    context = appContext,
                    appWidgetId = appWidgetId,
                    options = options,
                    snapshot = initialSnapshot
                )
                safeManager.updateAppWidget(appWidgetId, views)
            }
        }

        val pendingResult = runCatching { goAsync() }.getOrNull()
        widgetScope.launch {
            try {
                withTimeoutOrNull(8_000L) {
                    val snapshot = FinanceWidgetDataLoader.loadSnapshot(appContext)
                    for (appWidgetId in ids) {
                        runCatching {
                            val options = runCatching { safeManager.getAppWidgetOptions(appWidgetId) }.getOrNull()
                            val views = FinanceWidgetRenderer.buildRemoteViews(
                                context = appContext,
                                appWidgetId = appWidgetId,
                                options = options,
                                snapshot = snapshot
                            )
                            safeManager.updateAppWidget(appWidgetId, views)
                        }
                    }
                }
            } catch (_: Throwable) {
                // Never allow a broadcast exception to crash the launcher or app
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context?,
        appWidgetManager: AppWidgetManager?,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        val safeContext = context ?: return
        val safeManager = appWidgetManager ?: return
        val appContext = safeContext.applicationContext ?: safeContext
        val managerOptions = runCatching { safeManager.getAppWidgetOptions(appWidgetId) }.getOrNull()
        val resolvedOptions = when {
            newOptions != null && !newOptions.isEmpty -> newOptions
            managerOptions != null && !managerOptions.isEmpty -> managerOptions
            else -> newOptions ?: managerOptions
        }
        val cached = FinanceWidgetDataLoader.getFreshCachedSnapshot(maxAgeMs = 10_000L)
        if (cached != null) {
            runCatching {
                val views = FinanceWidgetRenderer.buildRemoteViews(
                    context = appContext,
                    appWidgetId = appWidgetId,
                    options = resolvedOptions,
                    snapshot = cached
                )
                safeManager.updateAppWidget(appWidgetId, views)
            }
            if (FinanceWidgetDataLoader.isCacheFresh(maxAgeMs = 2_000L)) return
        }
        val pendingResult = runCatching { goAsync() }.getOrNull()
        widgetScope.launch {
            try {
                withTimeoutOrNull(8_000L) {
                    val snapshot = FinanceWidgetDataLoader.loadSnapshot(appContext)
                    runCatching {
                        val latestOptions = runCatching { safeManager.getAppWidgetOptions(appWidgetId) }
                            .getOrNull()
                            ?.takeIf { !it.isEmpty }
                            ?: resolvedOptions
                        val views = FinanceWidgetRenderer.buildRemoteViews(
                            context = appContext,
                            appWidgetId = appWidgetId,
                            options = latestOptions,
                            snapshot = snapshot
                        )
                        safeManager.updateAppWidget(appWidgetId, views)
                    }
                }
            } catch (_: Throwable) {
                // Guard against launcher resize race conditions
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        FinanceWidgetUpdater.refreshAll(context)
    }

    companion object {
        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

/**
 * Triggers safe asynchronous or synchronous updates for all active home-screen finance widgets
 * whenever in-app financial data, widget settings, or widget eye toggles change.
 */
object FinanceWidgetUpdater {
    private val updaterScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext ?: return
        updaterScope.launch {
            refreshAllSync(appContext)
        }
    }

    suspend fun refreshAllSync(context: Context) {
        val appContext = context.applicationContext ?: return
        runCatching {
            val manager = AppWidgetManager.getInstance(appContext) ?: return@runCatching
            val homeComponent = ComponentName(appContext, FinanceHomeWidgetProvider::class.java)
            val homeIds = manager.getAppWidgetIds(homeComponent)
            val compactComponent = ComponentName(appContext, FinanceCompactWidgetProvider::class.java)
            val compactIds = manager.getAppWidgetIds(compactComponent)

            val hasHome = homeIds != null && homeIds.isNotEmpty()
            val hasCompact = compactIds != null && compactIds.isNotEmpty()
            if (!hasHome && !hasCompact) return@runCatching

            val snapshot = withTimeoutOrNull(6_000L) {
                FinanceWidgetDataLoader.loadSnapshot(appContext)
            } ?: return@runCatching

            if (hasHome) {
                for (appWidgetId in homeIds) {
                    runCatching {
                        val options = manager.getAppWidgetOptions(appWidgetId)
                        val views = FinanceWidgetRenderer.buildRemoteViews(
                            context = appContext,
                            appWidgetId = appWidgetId,
                            options = options,
                            snapshot = snapshot
                        )
                        manager.updateAppWidget(appWidgetId, views)
                    }
                }
            }

            if (hasCompact) {
                for (appWidgetId in compactIds) {
                    runCatching {
                        val options = manager.getAppWidgetOptions(appWidgetId)
                        val views = FinanceCompactWidgetRenderer.buildRemoteViews(
                            context = appContext,
                            appWidgetId = appWidgetId,
                            options = options,
                            snapshot = snapshot
                        )
                        manager.updateAppWidget(appWidgetId, views)
                    }
                }
            }
        }
    }
}

internal object FinanceWidgetDataLoader {

    @Volatile
    private var cachedSnapshot: FinanceWidgetSnapshot? = null

    @Volatile
    private var cachedSnapshotAtMs: Long = 0L

    fun getFreshCachedSnapshot(maxAgeMs: Long): FinanceWidgetSnapshot? {
        val snap = cachedSnapshot ?: return null
        return if ((System.currentTimeMillis() - cachedSnapshotAtMs) <= maxAgeMs) snap else null
    }

    fun isCacheFresh(maxAgeMs: Long): Boolean {
        return cachedSnapshot != null && (System.currentTimeMillis() - cachedSnapshotAtMs) <= maxAgeMs
    }

    suspend fun loadSnapshot(context: Context): FinanceWidgetSnapshot {
        return try {
            val appCtx = context.applicationContext ?: context
            val widgetSettings = WidgetSettingsStore.load(appCtx)
            val db = AppDatabase.getDatabase(appCtx)
            val accounts = runCatching { db.accountDao().getAllAccounts().first() }.getOrDefault(emptyList())
            val transactions = runCatching { db.transactionDao().getAllTransactions().first() }.getOrDefault(emptyList())
            val debts = runCatching { db.debtDao().getAllDebtsList() }.getOrDefault(emptyList())
            val budgets = runCatching { db.budgetDao().getAllBudgets().first() }.getOrDefault(emptyList())
            val savingsGoals = runCatching { db.savingsGoalDao().getAllGoals().first() }.getOrDefault(emptyList())
            val settings = runCatching { db.settingsDao().getSettings() }.getOrNull()

            val currencySymbol = settings?.currencySymbol?.trim()?.takeIf { it.isNotEmpty() } ?: "৳"
            val language = settings?.language ?: AppLanguage.ENGLISH
            val themeMode = settings?.themeMode ?: ThemeMode.AUTO
            val themeColor = settings?.themeColor ?: ThemeColorOption.ROYAL_INDIGO
            val isBn = language == AppLanguage.BANGLA

            // Resolve Balance Source (Total Balance vs. Selected Wallet) with safe fallback
            val selectedWallet = WidgetSettingsStore.resolveSelectedWallet(accounts, widgetSettings)
            val displayBalance: Double
            val selectedWalletName: String?

            if (selectedWallet != null) {
                displayBalance = selectedWallet.balance.takeIf { it.isFinite() } ?: 0.0
                selectedWalletName = selectedWallet.name.trim().takeIf { it.isNotEmpty() }
            } else {
                val activeAccounts = accounts.filter { !it.isHidden && it.includeInTotal }
                val accountAssets = activeAccounts
                    .filter { it.type != AccountType.CREDIT_CARD && it.balance.isFinite() && it.balance > 0.0 }
                    .sumOf { it.balance }
                val lentAssets = debts
                    .filter { it.type == DebtType.LENT && !it.isSettled && it.includeInBalance }
                    .sumOf { debt ->
                        val remaining = runCatching { calculateDebtRemaining(debt) }.getOrDefault(0.0)
                        if (remaining.isFinite() && remaining > 0.0) remaining else 0.0
                    }
                displayBalance = (accountAssets + lentAssets).takeIf { it.isFinite() } ?: 0.0
                selectedWalletName = null
            }

            val (refYear, refMonth) = FinancialIntegrityValidator.resolveActiveYearMonth()
            val todayCal = FinancialIntegrityValidator.resolveActiveCalendar()
            val todayYear = todayCal.get(Calendar.YEAR)
            val todayMonth = todayCal.get(Calendar.MONTH)
            val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
            val txCal = Calendar.getInstance(todayCal.timeZone)

            var monthIncome = 0.0
            var monthExpense = 0.0
            var todayIncome = 0.0
            var todayExpense = 0.0
            transactions.forEach { tx ->
                val amount = tx.amount
                if (!amount.isFinite() || amount < 0.0) return@forEach
                if (selectedWallet != null && tx.accountId != selectedWallet.id) return@forEach
                val isEligibleExp = FinancialIntegrityValidator.isEligibleExpense(tx)
                val isEligibleInc = !isEligibleExp && FinancialIntegrityValidator.isEligibleIncome(tx)
                if (isEligibleExp || isEligibleInc) {
                    txCal.timeInMillis = tx.timestamp
                    if (txCal.get(Calendar.YEAR) == todayYear &&
                        txCal.get(Calendar.MONTH) == todayMonth &&
                        txCal.get(Calendar.DAY_OF_MONTH) == todayDay
                    ) {
                        if (isEligibleExp) {
                            todayExpense += amount
                        } else if (isEligibleInc) {
                            todayIncome += amount
                        }
                    }
                }
                if (FinancialIntegrityValidator.isInYearMonth(tx.timestamp, refYear, refMonth)) {
                    if (isEligibleExp) {
                        monthExpense += amount
                    } else if (isEligibleInc) {
                        monthIncome += amount
                    }
                }
            }

            // Always populate Latest Transactions across all wallets/accounts regardless of balance source selection
            val latestTransactions = transactions
                .sortedByDescending { it.timestamp }
                .take(FinanceWidgetRenderer.MAX_EXPANDED_ROWS)

            // Budgets summary
            val refMonthKey = FinancialIntegrityValidator.formatYearMonthKey(refYear, refMonth)
            val allMonthExpenses = transactions.filter { tx ->
                tx.amount.isFinite() && tx.amount >= 0.0 &&
                    FinancialIntegrityValidator.isInYearMonth(tx.timestamp, refYear, refMonth) &&
                    FinancialIntegrityValidator.isEligibleExpense(tx)
            }
            val validMonthBudgets = FinancialIntegrityValidator.resolveBudgetsForMonth(budgets, refMonthKey).filter {
                it.monthlyLimit.isFinite() &&
                    it.monthlyLimit > 0.0
            }
            val nonOverallBudgets = validMonthBudgets.filter {
                !it.isOverall && !it.categoryName.equals("Overall", ignoreCase = true)
            }
            val targetBudgets = if (nonOverallBudgets.isNotEmpty()) nonOverallBudgets else validMonthBudgets
            val budgetItems = targetBudgets.map { budget ->
                val spent = allMonthExpenses
                    .filter { tx ->
                        runCatching { FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, budget) }
                            .getOrDefault(false)
                    }
                    .sumOf { it.amount }
                    .takeIf { it.isFinite() } ?: 0.0
                val title = budget.name.trim()
                    .ifBlank { budget.subcategoryName.trim() }
                    .ifBlank { budget.categoryName.trim() }
                    .ifBlank { if (isBn) "বাজেট" else "Budget" }
                WidgetBudgetItem(
                    id = budget.id,
                    title = title,
                    spent = spent,
                    limit = budget.monthlyLimit,
                    alertPercentage = budget.alertPercentage.coerceIn(1, 100)
                )
            }.sortedByDescending { item ->
                if (item.limit > 0.0) item.spent / item.limit else 0.0
            }.take(FinanceWidgetRenderer.MAX_EXPANDED_ROWS)

            // Safe-to-Spend Daily Allowance & Days Remaining in current billing cycle
            val extendedPrefs = runCatching { UserSettingsPreferences.load(appCtx) }.getOrNull()
            val billingCycleStartDay = extendedPrefs?.effectiveBillingCycleStartDay ?: 1
            val activeCyclePeriod = FinancialIntegrityValidator.getBillingCyclePeriod(
                anchorYear = refYear,
                anchorMonthZeroBased = refMonth,
                billingCycleStartDay = billingCycleStartDay
            )
            val daysRemainingInclusive = FinancialIntegrityValidator.daysRemainingInBillingCycle(activeCyclePeriod)
                .coerceAtLeast(1)
            val isFinalDayOfMonth = daysRemainingInclusive == 1
            val explicitOverallBudget = validMonthBudgets.firstOrNull {
                it.isOverall || it.categoryName.equals("Overall", ignoreCase = true)
            }
            val effectiveBudgetLimit = explicitOverallBudget?.monthlyLimit
                ?: nonOverallBudgets.sumOf { it.monthlyLimit }.takeIf { it.isFinite() }
                ?: 0.0
            val hasBudget = effectiveBudgetLimit > 0.0
            val effectiveBudgetSpent = if (!hasBudget) {
                0.0
            } else if (explicitOverallBudget != null) {
                allMonthExpenses.filter { tx ->
                    runCatching {
                        FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, explicitOverallBudget)
                    }.getOrDefault(false)
                }.sumOf { it.amount }.takeIf { it.isFinite() } ?: 0.0
            } else {
                val matchedIds = mutableSetOf<String>()
                var sum = 0.0
                nonOverallBudgets.forEach { b ->
                    allMonthExpenses.forEach { tx ->
                        if (runCatching {
                                FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, b)
                            }.getOrDefault(false) && matchedIds.add(tx.id)
                        ) {
                            sum += tx.amount
                        }
                    }
                }
                sum.takeIf { it.isFinite() } ?: 0.0
            }
            val budgetRemaining = effectiveBudgetLimit - effectiveBudgetSpent
            val isOverBudget = hasBudget && budgetRemaining < -0.009
            val safeToSpendDaily = if (hasBudget && budgetRemaining > 0.0) {
                (budgetRemaining / daysRemainingInclusive).coerceAtLeast(0.0)
            } else {
                0.0
            }

            // Active Loans (Borrowed & Lent)
            val loanItems = debts
                .filter { !it.isSettled }
                .mapNotNull { debt ->
                    val remaining = runCatching { calculateDebtRemaining(debt) }.getOrDefault(debt.amount)
                    if (!remaining.isFinite() || remaining <= 0.0) return@mapNotNull null
                    val dueStr = debt.resolvedDueDateStr(language)
                    WidgetLoanItem(
                        id = debt.id,
                        personName = debt.personName.trim().ifBlank { if (isBn) "অজানা" else "Unknown" },
                        type = debt.type,
                        remaining = remaining,
                        dueLabel = dueStr
                    )
                }
                .take(FinanceWidgetRenderer.MAX_EXPANDED_ROWS)

            // Upcoming Bills (Credit cards due + payable borrowed loans)
            val ccBills = accounts
                .filter { cc ->
                    !cc.isHidden &&
                        cc.type == AccountType.CREDIT_CARD &&
                        (cc.paymentDueDate.isNotBlank() || cc.balance < 0.0 || cc.minPayment > 0.0)
                }
                .mapNotNull { cc ->
                    val rawAmount = com.example.data.repository.CardLedgerHelper.computeCreditCardOutstanding(cc.balance)
                    val safeAmount = rawAmount.takeIf { it.isFinite() && it > 0.0 } ?: return@mapNotNull null
                    val dueLabel = cc.paymentDueDate.trim()
                    val sub = if (dueLabel.isNotBlank()) {
                        if (isBn) "কার্ড বিল · $dueLabel" else "Card · Due $dueLabel"
                    } else {
                        if (isBn) "ক্রেডিট কার্ড বিল" else "Credit card bill"
                    }
                    WidgetBillItem(
                        id = "cc_${cc.id}",
                        title = cc.name.trim().ifBlank { if (isBn) "ক্রেডিট কার্ড" else "Credit Card" },
                        subtitle = sub,
                        amount = safeAmount,
                        isCreditCard = true
                    )
                }

            val borrowedBills = debts
                .filter { it.type == DebtType.BORROWED && !it.isSettled }
                .mapNotNull { debt ->
                    val remaining = runCatching { calculateDebtRemaining(debt) }.getOrDefault(debt.amount)
                    if (!remaining.isFinite() || remaining <= 0.0) return@mapNotNull null
                    val dueStr = debt.resolvedDueDateStr(language)
                    val sub = if (dueStr.isNotBlank()) {
                        if (isBn) "ধার পরিশোধ · $dueStr" else "Payable · Due $dueStr"
                    } else {
                        if (isBn) "পরিশোধযোগ্য ঋণ" else "Payable loan"
                    }
                    WidgetBillItem(
                        id = "debt_${debt.id}",
                        title = debt.personName.trim().ifBlank { if (isBn) "ঋণ" else "Loan" },
                        subtitle = sub,
                        amount = remaining,
                        isCreditCard = false
                    )
                }
            val billItems = (ccBills + borrowedBills).take(FinanceWidgetRenderer.MAX_EXPANDED_ROWS)

            // Savings Goals
            val goalItems = savingsGoals
                .sortedWith(compareBy<SavingsGoalEntity> { it.isCompleted }.thenByDescending { it.createdAt })
                .take(FinanceWidgetRenderer.MAX_EXPANDED_ROWS)
                .map { goal ->
                    WidgetGoalItem(
                        id = goal.id,
                        name = goal.name.trim().ifBlank { if (isBn) "সঞ্চয় লক্ষ্য" else "Savings Goal" },
                        savedAmount = goal.savedAmount.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                        targetAmount = goal.targetAmount.takeIf { it.isFinite() && it > 0.0 } ?: 1.0,
                        isCompleted = goal.isCompleted
                    )
                }

            val snapshot = FinanceWidgetSnapshot(
                totalBalance = displayBalance,
                selectedWalletName = selectedWalletName,
                hideBalance = widgetSettings.hideBalance,
                expandedSection = widgetSettings.expandedSection,
                cashflowPeriod = widgetSettings.cashflowPeriod,
                monthIncome = monthIncome.takeIf { it.isFinite() } ?: 0.0,
                monthExpense = monthExpense.takeIf { it.isFinite() } ?: 0.0,
                todayIncome = todayIncome.takeIf { it.isFinite() } ?: 0.0,
                todayExpense = todayExpense.takeIf { it.isFinite() } ?: 0.0,
                currencySymbol = currencySymbol,
                language = language,
                themeMode = themeMode,
                themeColor = themeColor,
                latestTransactions = latestTransactions,
                budgetItems = budgetItems,
                hasBudget = hasBudget,
                safeToSpendDaily = safeToSpendDaily,
                daysRemaining = daysRemainingInclusive,
                isOverBudget = isOverBudget,
                isFinalDayOfMonth = isFinalDayOfMonth,
                loanItems = loanItems,
                billItems = billItems,
                goalItems = goalItems
            )
            cachedSnapshot = snapshot
            cachedSnapshotAtMs = System.currentTimeMillis()
            snapshot
        } catch (_: Throwable) {
            cachedSnapshot ?: FinanceWidgetSnapshot()
        }
    }
}

internal object FinanceWidgetRenderer {

    private data class TxRowIds(
        val rowId: Int,
        val badgeId: Int,
        val iconId: Int,
        val dateColId: Int,
        val dayId: Int,
        val weekdayId: Int,
        val verticalDividerId: Int,
        val titleId: Int,
        val subtitleId: Int,
        val amountId: Int,
        val dividerId: Int?
    )

    internal data class ThemeVisual(
        val heroCompactBgRes: Int,
        val heroExpandedTopBgRes: Int,
        val accentColor: Int
    )

    internal const val MAX_EXPANDED_ROWS = 12

    private val txRowSlots = listOf(
        TxRowIds(
            rowId = R.id.widget_tx_row_1,
            badgeId = R.id.widget_tx_badge_1,
            iconId = R.id.widget_tx_icon_1,
            dateColId = R.id.widget_tx_date_col_1,
            dayId = R.id.widget_tx_day_1,
            weekdayId = R.id.widget_tx_weekday_1,
            verticalDividerId = R.id.widget_tx_vdiv_1,
            titleId = R.id.widget_tx_title_1,
            subtitleId = R.id.widget_tx_subtitle_1,
            amountId = R.id.widget_tx_amount_1,
            dividerId = R.id.widget_tx_div_1
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_2,
            badgeId = R.id.widget_tx_badge_2,
            iconId = R.id.widget_tx_icon_2,
            dateColId = R.id.widget_tx_date_col_2,
            dayId = R.id.widget_tx_day_2,
            weekdayId = R.id.widget_tx_weekday_2,
            verticalDividerId = R.id.widget_tx_vdiv_2,
            titleId = R.id.widget_tx_title_2,
            subtitleId = R.id.widget_tx_subtitle_2,
            amountId = R.id.widget_tx_amount_2,
            dividerId = R.id.widget_tx_div_2
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_3,
            badgeId = R.id.widget_tx_badge_3,
            iconId = R.id.widget_tx_icon_3,
            dateColId = R.id.widget_tx_date_col_3,
            dayId = R.id.widget_tx_day_3,
            weekdayId = R.id.widget_tx_weekday_3,
            verticalDividerId = R.id.widget_tx_vdiv_3,
            titleId = R.id.widget_tx_title_3,
            subtitleId = R.id.widget_tx_subtitle_3,
            amountId = R.id.widget_tx_amount_3,
            dividerId = R.id.widget_tx_div_3
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_4,
            badgeId = R.id.widget_tx_badge_4,
            iconId = R.id.widget_tx_icon_4,
            dateColId = R.id.widget_tx_date_col_4,
            dayId = R.id.widget_tx_day_4,
            weekdayId = R.id.widget_tx_weekday_4,
            verticalDividerId = R.id.widget_tx_vdiv_4,
            titleId = R.id.widget_tx_title_4,
            subtitleId = R.id.widget_tx_subtitle_4,
            amountId = R.id.widget_tx_amount_4,
            dividerId = R.id.widget_tx_div_4
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_5,
            badgeId = R.id.widget_tx_badge_5,
            iconId = R.id.widget_tx_icon_5,
            dateColId = R.id.widget_tx_date_col_5,
            dayId = R.id.widget_tx_day_5,
            weekdayId = R.id.widget_tx_weekday_5,
            verticalDividerId = R.id.widget_tx_vdiv_5,
            titleId = R.id.widget_tx_title_5,
            subtitleId = R.id.widget_tx_subtitle_5,
            amountId = R.id.widget_tx_amount_5,
            dividerId = R.id.widget_tx_div_5
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_6,
            badgeId = R.id.widget_tx_badge_6,
            iconId = R.id.widget_tx_icon_6,
            dateColId = R.id.widget_tx_date_col_6,
            dayId = R.id.widget_tx_day_6,
            weekdayId = R.id.widget_tx_weekday_6,
            verticalDividerId = R.id.widget_tx_vdiv_6,
            titleId = R.id.widget_tx_title_6,
            subtitleId = R.id.widget_tx_subtitle_6,
            amountId = R.id.widget_tx_amount_6,
            dividerId = R.id.widget_tx_div_6
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_7,
            badgeId = R.id.widget_tx_badge_7,
            iconId = R.id.widget_tx_icon_7,
            dateColId = R.id.widget_tx_date_col_7,
            dayId = R.id.widget_tx_day_7,
            weekdayId = R.id.widget_tx_weekday_7,
            verticalDividerId = R.id.widget_tx_vdiv_7,
            titleId = R.id.widget_tx_title_7,
            subtitleId = R.id.widget_tx_subtitle_7,
            amountId = R.id.widget_tx_amount_7,
            dividerId = R.id.widget_tx_div_7
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_8,
            badgeId = R.id.widget_tx_badge_8,
            iconId = R.id.widget_tx_icon_8,
            dateColId = R.id.widget_tx_date_col_8,
            dayId = R.id.widget_tx_day_8,
            weekdayId = R.id.widget_tx_weekday_8,
            verticalDividerId = R.id.widget_tx_vdiv_8,
            titleId = R.id.widget_tx_title_8,
            subtitleId = R.id.widget_tx_subtitle_8,
            amountId = R.id.widget_tx_amount_8,
            dividerId = R.id.widget_tx_div_8
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_9,
            badgeId = R.id.widget_tx_badge_9,
            iconId = R.id.widget_tx_icon_9,
            dateColId = R.id.widget_tx_date_col_9,
            dayId = R.id.widget_tx_day_9,
            weekdayId = R.id.widget_tx_weekday_9,
            verticalDividerId = R.id.widget_tx_vdiv_9,
            titleId = R.id.widget_tx_title_9,
            subtitleId = R.id.widget_tx_subtitle_9,
            amountId = R.id.widget_tx_amount_9,
            dividerId = R.id.widget_tx_div_9
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_10,
            badgeId = R.id.widget_tx_badge_10,
            iconId = R.id.widget_tx_icon_10,
            dateColId = R.id.widget_tx_date_col_10,
            dayId = R.id.widget_tx_day_10,
            weekdayId = R.id.widget_tx_weekday_10,
            verticalDividerId = R.id.widget_tx_vdiv_10,
            titleId = R.id.widget_tx_title_10,
            subtitleId = R.id.widget_tx_subtitle_10,
            amountId = R.id.widget_tx_amount_10,
            dividerId = R.id.widget_tx_div_10
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_11,
            badgeId = R.id.widget_tx_badge_11,
            iconId = R.id.widget_tx_icon_11,
            dateColId = R.id.widget_tx_date_col_11,
            dayId = R.id.widget_tx_day_11,
            weekdayId = R.id.widget_tx_weekday_11,
            verticalDividerId = R.id.widget_tx_vdiv_11,
            titleId = R.id.widget_tx_title_11,
            subtitleId = R.id.widget_tx_subtitle_11,
            amountId = R.id.widget_tx_amount_11,
            dividerId = R.id.widget_tx_div_11
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_12,
            badgeId = R.id.widget_tx_badge_12,
            iconId = R.id.widget_tx_icon_12,
            dateColId = R.id.widget_tx_date_col_12,
            dayId = R.id.widget_tx_day_12,
            weekdayId = R.id.widget_tx_weekday_12,
            verticalDividerId = R.id.widget_tx_vdiv_12,
            titleId = R.id.widget_tx_title_12,
            subtitleId = R.id.widget_tx_subtitle_12,
            amountId = R.id.widget_tx_amount_12,
            dividerId = null
        )
    )

    private val COLOR_EXPENSE = Color.parseColor("#DC2626")
    private val COLOR_INCOME = Color.parseColor("#059669")
    private val COLOR_TRANSFER = Color.parseColor("#2563EB")
    private val COLOR_AMBER = Color.parseColor("#D97706")
    private val COLOR_INDIGO = Color.parseColor("#4F46E5")
    private val COLOR_EXPENSE_DARK = Color.parseColor("#F87171")
    private val COLOR_INCOME_DARK = Color.parseColor("#34D399")
    private val COLOR_TRANSFER_DARK = Color.parseColor("#60A5FA")
    private val COLOR_AMBER_DARK = Color.parseColor("#FBBF24")

    fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        options: Bundle?,
        snapshot: FinanceWidgetSnapshot
    ): RemoteViews {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val validSizes = extractValidWidgetSizes(options)
            if (validSizes.size >= 2) {
                val sizeMap = linkedMapOf<SizeF, RemoteViews>()
                for (size in validSizes) {
                    val wDp = size.width.roundToInt().coerceIn(105, 900)
                    val hDp = size.height.roundToInt().coerceIn(105, 900)
                    sizeMap[size] = buildSingleSizeRemoteViews(
                        context = context,
                        appWidgetId = appWidgetId,
                        effectiveWidthDp = wDp,
                        effectiveHeightDp = hDp,
                        snapshot = snapshot
                    )
                }
                if (sizeMap.isNotEmpty()) {
                    return runCatching { RemoteViews(sizeMap) }.getOrElse {
                        val (w, h) = resolveEffectiveWidgetSizeDp(context, options, 280, 156)
                        buildSingleSizeRemoteViews(context, appWidgetId, w, h, snapshot)
                    }
                }
            }
        }

        val (effectiveWidthDp, effectiveHeightDp) = resolveEffectiveWidgetSizeDp(
            context = context,
            options = options,
            defaultWidthDp = 280,
            defaultHeightDp = 156
        )
        return buildSingleSizeRemoteViews(
            context = context,
            appWidgetId = appWidgetId,
            effectiveWidthDp = effectiveWidthDp,
            effectiveHeightDp = effectiveHeightDp,
            snapshot = snapshot
        )
    }

    internal fun buildSingleSizeRemoteViews(
        context: Context,
        appWidgetId: Int,
        effectiveWidthDp: Int,
        effectiveHeightDp: Int,
        snapshot: FinanceWidgetSnapshot
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_finance_home)
        val isBn = snapshot.language == AppLanguage.BANGLA
        val symbol = snapshot.currencySymbol.ifBlank { "৳" }

        val safeWidthDp = effectiveWidthDp.coerceIn(105, 900)
        val safeHeightDp = effectiveHeightDp.coerceIn(105, 900)

        val device = resolveDeviceMetrics(context)
        val density = device.density

        val isNarrow = safeWidthDp < 245
        val useStackedPills = isNarrow

        // Step 1: Compute expanded typography spec & exact actual balance / pill heights to budget lower section accurately
        val expandedTypo = computeHomeTypography(
            widthDp = safeWidthDp,
            heightDp = safeHeightDp,
            isExpanded = true,
            useStackedPills = useStackedPills,
            device = device
        )
        val expandedBalanceWidthDp = (safeWidthDp - expandedTypo.padStartDp - expandedTypo.padEndDp - 4).coerceAtLeast(88)
        val expandedBalancePair = computeBalanceDisplay(
            snapshot = snapshot,
            symbol = symbol,
            availableWidthDp = expandedBalanceWidthDp.toFloat(),
            density = density,
            preferredDp = expandedTypo.balancePreferredDp,
            minFullDp = expandedTypo.balanceMinFullDp
        )
        val expandedPillRowWidthDp = (safeWidthDp - expandedTypo.padStartDp - expandedTypo.padEndDp).coerceAtLeast(88)
        val expandedPillInnerWidthDp = if (useStackedPills) {
            (expandedPillRowWidthDp - expandedTypo.stackedPillPadHorizDp * 2f - 21f).coerceAtLeast(40f)
        } else {
            ((expandedPillRowWidthDp - 1f) / 2f - (expandedTypo.sidePillPadHorizDp * 2f + 21f)).coerceAtLeast(32f)
        }
        val (expandedInSpec, expandedOutSpec) = computeCashflowSpecs(
            snapshot = snapshot,
            symbol = symbol,
            isBn = isBn,
            innerRowWidthDp = expandedPillInnerWidthDp,
            density = density,
            typo = expandedTypo
        )
        val expandedUniformPillValDp = minOf(expandedInSpec.valueSp, expandedOutSpec.valueSp)
        val expandedUniformPillLblDp = minOf(expandedInSpec.labelSp, expandedOutSpec.labelSp)

        val actualExpandedHeroDp = estimateHomeHeroHeightDp(
            spec = expandedTypo,
            useStackedPills = useStackedPills,
            actualBalanceDp = expandedBalancePair.second,
            actualPillValueDp = expandedUniformPillValDp,
            actualPillLabelDp = expandedUniformPillLblDp
        )

        val sectionPadTopDp = expandedTypo.sectionPadTopDp
        val sectionPadBottomDp = expandedTypo.sectionPadBottomDp
        val sectionHeaderRowDp = maxOf(
            expandedTypo.sectionTitleDp * 1.22f,
            expandedTypo.seeAllDp * 1.22f + 8f
        )
        val firstRowTopMarginDp = 4f
        val txHeaderChromeDp = sectionPadTopDp + sectionHeaderRowDp + firstRowTopMarginDp + sectionPadBottomDp

        val rowContentHeightDp = maxOf(
            29f,
            (expandedTypo.rowTitleDp * 1.20f) + 2f + (expandedTypo.rowSubtitleDp * 1.20f)
        )
        val baseRowPadVertDp = expandedTypo.baseRowPadVertDp
        val lastRowBaseBottomPadDp = (baseRowPadVertDp * 0.50f).coerceIn(2.2f, 3.8f)
        val subPixelSafetyDp = 2f
        val availableForListDp = safeHeightDp - actualExpandedHeroDp - txHeaderChromeDp - subPixelSafetyDp

        fun rowsTotalHeightDp(rowCount: Int, rowPadVertDp: Float, lastBottomDp: Float): Float {
            if (rowCount <= 0) return 0f
            val dividersDp = (rowCount - 1) * 1f
            val padCount = (rowCount * 2) - 1
            return (rowCount * rowContentHeightDp) + dividersDp + (padCount * rowPadVertDp) + lastBottomDp
        }

        val minComfortRowPadVertDp = 3.8f
        val (maxRows, effectiveBaseRowPadVertDp) = run {
            var fittedCount = 0
            for (n in MAX_EXPANDED_ROWS downTo 1) {
                if (rowsTotalHeightDp(n, baseRowPadVertDp, lastRowBaseBottomPadDp) <= availableForListDp) {
                    fittedCount = n
                    break
                }
            }
            if (fittedCount in 1 until MAX_EXPANDED_ROWS) {
                val nextN = fittedCount + 1
                val nextHalfPads = (nextN * 2) - 1
                val nextContentAndDividers = (nextN * rowContentHeightDp) + (nextN - 1) * 1f + lastRowBaseBottomPadDp
                val candidatePad = (availableForListDp - nextContentAndDividers) / nextHalfPads
                if (candidatePad >= minComfortRowPadVertDp) {
                    nextN to candidatePad.coerceAtMost(baseRowPadVertDp)
                } else {
                    fittedCount to baseRowPadVertDp
                }
            } else if (fittedCount >= 1) {
                fittedCount to baseRowPadVertDp
            } else {
                // Allow 1 cleanly fitted row on compact 4x3 heights with slightly tighter row padding if it truly fits
                val singleMinNeeded = rowContentHeightDp + minComfortRowPadVertDp + lastRowBaseBottomPadDp
                if (availableForListDp >= singleMinNeeded) {
                    val tightPad = (availableForListDp - rowContentHeightDp - lastRowBaseBottomPadDp)
                        .coerceIn(minComfortRowPadVertDp, baseRowPadVertDp)
                    1 to tightPad
                } else {
                    0 to baseRowPadVertDp
                }
            }
        }

        val isExpanded = maxRows > 0

        // When resized down to 2x2 / compact narrow dimensions, delegate directly to the native 2x2 layout
        if (useStackedPills && !isExpanded) {
            return FinanceCompactWidgetRenderer.buildSingleSizeRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                effectiveWidthDp = safeWidthDp,
                effectiveHeightDp = safeHeightDp,
                snapshot = snapshot,
                providerClass = FinanceHomeWidgetProvider::class.java,
                defaultBalanceTitle = if (isBn) "মোট ব্যালেন্স" else "TOTAL BALANCE"
            )
        }

        val typo = if (isExpanded) {
            expandedTypo
        } else {
            computeHomeTypography(
                widthDp = safeWidthDp,
                heightDp = safeHeightDp,
                isExpanded = false,
                useStackedPills = false,
                device = device
            )
        }

        // 1. Unified Bento Box Container & Theme Sync (translucent Liquid Glass lower section when expanded)
        val isSystemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isDarkWidget = when (snapshot.themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.AUTO -> isSystemDark
        }
        val lowerGlassBgRes = if (isDarkWidget) {
            R.drawable.bg_widget_bento_bottom_dark
        } else {
            R.drawable.bg_widget_bento_bottom
        }
        val lowerFrostRimRes = if (isDarkWidget) {
            R.drawable.bg_widget_bento_rim_dark
        } else {
            R.drawable.bg_widget_bento_rim
        }
        val lowerTitleColor = if (isDarkWidget) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
        val lowerSubtitleColor = if (isDarkWidget) Color.parseColor("#E2E8F0") else Color.parseColor("#1E293B")
        val lowerDividerColor = if (isDarkWidget) Color.parseColor("#26FFFFFF") else Color.parseColor("#1F0F172A")

        val themeVisual = resolveThemeVisual(snapshot.themeColor)
        val seeAllColor = if (isDarkWidget) {
            ColorUtils.blendARGB(themeVisual.accentColor, Color.WHITE, 0.45f)
        } else {
            themeVisual.accentColor
        }
        runCatching {
            views.setInt(R.id.widget_root_container, "setBackgroundResource", android.R.color.transparent)
            if (isExpanded) {
                views.setInt(R.id.widget_hero_card, "setBackgroundResource", themeVisual.heroExpandedTopBgRes)
                views.setInt(R.id.widget_transactions_section, "setBackgroundResource", lowerGlassBgRes)
                val frostBitmap = WidgetGlassBitmapHelper.getOrCreateFrostedGlassBitmap(
                    isDark = isDarkWidget,
                    accentColor = themeVisual.accentColor
                )
                views.setImageViewBitmap(R.id.widget_transactions_frost_overlay, frostBitmap)
                views.setImageViewResource(R.id.widget_transactions_rim, lowerFrostRimRes)
            } else {
                views.setInt(R.id.widget_hero_card, "setBackgroundResource", themeVisual.heroCompactBgRes)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val heroHeightMode = if (isExpanded) {
                    ViewGroup.LayoutParams.WRAP_CONTENT.toFloat()
                } else {
                    ViewGroup.LayoutParams.MATCH_PARENT.toFloat()
                }
                views.setViewLayoutHeight(R.id.widget_hero_card, heroHeightMode, TypedValue.COMPLEX_UNIT_PX)
            }
            views.setTextColor(R.id.widget_latest_title, lowerTitleColor)
            views.setTextColor(R.id.widget_see_all_button, seeAllColor)
            views.setTextColor(R.id.widget_tx_empty_state, lowerSubtitleColor)
        }

        // 2. Crisp Proportional Hero Padding & Size/Density-Adaptive Typography
        runCatching {
            views.setViewPadding(
                R.id.widget_hero_content,
                (typo.padStartDp * density).roundToInt(),
                (typo.padVertDp * density).roundToInt(),
                (typo.padEndDp * density).roundToInt(),
                (typo.padVertDp * density).roundToInt()
            )
        }

        val balanceLabelText = if (!snapshot.selectedWalletName.isNullOrBlank()) {
            val clean = snapshot.selectedWalletName.trim()
            if (isBn) clean else clean.uppercase(Locale.US)
        } else {
            if (isBn) "মোট ব্যালেন্স" else "TOTAL BALANCE"
        }
        val maxLabelWidthDp = (safeWidthDp - typo.padStartDp - typo.padEndDp - 28 - 6 - 28 - 10 - 33)
            .coerceAtLeast(44)
            .toFloat()
        val labelDp = fitHeaderTitleForEye(
            titleText = balanceLabelText,
            maxLabelWidthDp = maxLabelWidthDp,
            density = density,
            preferredDp = typo.headerLabelPreferredDp,
            minDp = typo.headerLabelMinDp
        )

        views.setTextViewText(R.id.widget_total_balance_label, balanceLabelText)
        views.setTextViewTextSize(
            R.id.widget_total_balance_label,
            TypedValue.COMPLEX_UNIT_DIP,
            labelDp
        )
        runCatching {
            val maxLabelWidthPx = (maxLabelWidthDp * density).toInt().coerceAtLeast(1)
            views.setInt(R.id.widget_total_balance_label, "setMaxWidth", maxLabelWidthPx)
        }

        runCatching {
            views.setImageViewResource(
                R.id.widget_hero_eye_icon,
                if (snapshot.hideBalance) R.drawable.ic_widget_visibility_off else R.drawable.ic_widget_visibility
            )
        }

        val availableBalanceWidthDp = (safeWidthDp - typo.padStartDp - typo.padEndDp - 4).coerceAtLeast(88)
        val (balanceText, balanceDp) = if (isExpanded) {
            expandedBalancePair
        } else {
            computeBalanceDisplay(
                snapshot = snapshot,
                symbol = symbol,
                availableWidthDp = availableBalanceWidthDp.toFloat(),
                density = density,
                preferredDp = typo.balancePreferredDp,
                minFullDp = typo.balanceMinFullDp
            )
        }
        views.setTextViewText(R.id.widget_total_balance_value, boldText(balanceText))
        applyAutoSizedTextBox(
            views = views,
            viewId = R.id.widget_total_balance_value,
            desiredTextDp = balanceDp,
            density = density,
            lineHeightFactor = 1.24f,
            minBoxDp = 22f
        )

        val isTodayPeriod = snapshot.cashflowPeriod == WidgetCashflowPeriod.TODAY
        val periodHeaderText = if (isTodayPeriod) {
            if (isBn) "আজ" else "TODAY"
        } else {
            if (isBn) "এই মাস" else "THIS MONTH"
        }
        views.setTextViewText(R.id.widget_this_month_label, periodHeaderText)
        views.setTextViewTextSize(
            R.id.widget_this_month_label,
            TypedValue.COMPLEX_UNIT_DIP,
            typo.thisMonthDp
        )
        views.setViewVisibility(R.id.widget_this_month_label, View.VISIBLE)
        views.setViewVisibility(R.id.widget_today_expense_label, View.GONE)

        val pillRowWidthDp = (safeWidthDp - typo.padStartDp - typo.padEndDp).coerceAtLeast(88)
        val singlePillInnerWidthDp = if (useStackedPills) {
            (pillRowWidthDp - typo.stackedPillPadHorizDp * 2f - 21f).coerceAtLeast(40f)
        } else {
            ((pillRowWidthDp - 1f) / 2f - (typo.sidePillPadHorizDp * 2f + 21f)).coerceAtLeast(32f)
        }
        val (inSpec, outSpec) = if (isExpanded) {
            expandedInSpec to expandedOutSpec
        } else {
            computeCashflowSpecs(
                snapshot = snapshot,
                symbol = symbol,
                isBn = isBn,
                innerRowWidthDp = singlePillInnerWidthDp,
                density = density,
                typo = typo
            )
        }
        val uniformPillLabelDp = minOf(inSpec.labelSp, outSpec.labelSp)
        val uniformPillValueDp = minOf(inSpec.valueSp, outSpec.valueSp)

        if (useStackedPills) {
            views.setViewVisibility(R.id.widget_month_summary_row, View.GONE)
            views.setViewVisibility(R.id.widget_month_summary_stacked, View.VISIBLE)
            runCatching {
                val hPadPx = (typo.stackedPillPadHorizDp * density).roundToInt()
                val vPadPx = (typo.stackedPillPadVertDp * density).roundToInt()
                views.setViewPadding(R.id.widget_month_in_pill_stacked, hPadPx, vPadPx, hPadPx, vPadPx)
                views.setViewPadding(R.id.widget_month_out_pill_stacked, hPadPx, vPadPx, hPadPx, vPadPx)
            }
            views.setTextViewText(R.id.widget_month_in_label_stacked, inSpec.labelText)
            views.setTextViewTextSize(R.id.widget_month_in_label_stacked, TypedValue.COMPLEX_UNIT_DIP, uniformPillLabelDp)
            views.setTextViewText(R.id.widget_month_in_value_stacked, inSpec.valueText)
            applyAutoSizedTextBox(views, R.id.widget_month_in_value_stacked, uniformPillValueDp, density, 1.28f, 15f)

            views.setTextViewText(R.id.widget_month_out_label_stacked, outSpec.labelText)
            views.setTextViewTextSize(R.id.widget_month_out_label_stacked, TypedValue.COMPLEX_UNIT_DIP, uniformPillLabelDp)
            views.setTextViewText(R.id.widget_month_out_value_stacked, outSpec.valueText)
            applyAutoSizedTextBox(views, R.id.widget_month_out_value_stacked, uniformPillValueDp, density, 1.28f, 15f)
        } else {
            views.setViewVisibility(R.id.widget_month_summary_row, View.VISIBLE)
            views.setViewVisibility(R.id.widget_month_summary_stacked, View.GONE)
            runCatching {
                val hPadPx = (typo.sidePillPadHorizDp * density).roundToInt()
                val vPadPx = (typo.sidePillPadVertDp * density).roundToInt()
                views.setViewPadding(R.id.widget_month_in_pill, hPadPx, vPadPx, hPadPx, vPadPx)
                views.setViewPadding(R.id.widget_month_out_pill, hPadPx, vPadPx, hPadPx, vPadPx)
            }
            views.setTextViewText(R.id.widget_month_in_label, inSpec.labelText)
            views.setTextViewTextSize(R.id.widget_month_in_label, TypedValue.COMPLEX_UNIT_DIP, uniformPillLabelDp)
            views.setTextViewText(R.id.widget_month_in_value, inSpec.valueText)
            applyAutoSizedTextBox(views, R.id.widget_month_in_value, uniformPillValueDp, density, 1.28f, 15f)

            views.setTextViewText(R.id.widget_month_out_label, outSpec.labelText)
            views.setTextViewTextSize(R.id.widget_month_out_label, TypedValue.COMPLEX_UNIT_DIP, uniformPillLabelDp)
            views.setTextViewText(R.id.widget_month_out_value, outSpec.valueText)
            applyAutoSizedTextBox(views, R.id.widget_month_out_value, uniformPillValueDp, density, 1.28f, 15f)
        }

        // 3. Selectable Lower Section Inside Unified Bento Box
        val (sectionTitle, emptyStateText, seeAllAction) = when (snapshot.expandedSection) {
            WidgetExpandedSection.LATEST_TRANSACTIONS -> Triple(
                if (isBn) "সাম্প্রতিক লেনদেন" else "Latest Transactions",
                if (isBn) "কোনো লেনদেন নেই। নতুন লেনদেন যোগ করতে + ট্যাপ করুন।" else "No transactions yet. Tap + to add one.",
                FinanceWidgetContracts.ACTION_SEE_ALL
            )
            WidgetExpandedSection.BUDGET -> {
                val budgetHeaderText = if (snapshot.hasBudget) {
                    val prefix = AppStrings.t("safe_to_spend_inline_label", snapshot.language)
                    val amountText = when {
                        snapshot.hideBalance -> "${symbol}••••"
                        snapshot.isOverBudget -> safeFormatAmount(0.0, symbol, snapshot.language, compact = true)
                        else -> safeFormatAmount(snapshot.safeToSpendDaily, symbol, snapshot.language, compact = true)
                    }
                    val daysLeftText = if (snapshot.isFinalDayOfMonth) {
                        if (isBn) "শেষ দিন" else "Last day"
                    } else if (isBn) {
                        "${CurrencyFormatter.convertToBanglaDigits(snapshot.daysRemaining.toString())} দিন"
                    } else {
                        "${snapshot.daysRemaining}d"
                    }
                    val unitText = if (snapshot.isFinalDayOfMonth || snapshot.hideBalance) "" else if (isBn) "/দিন" else "/d"
                    "$prefix $amountText$unitText · $daysLeftText"
                } else {
                    if (isBn) "বাজেট" else "Budgets"
                }
                Triple(
                    budgetHeaderText,
                    if (isBn) "এই মাসের জন্য কোনো বাজেট সেট করা নেই।" else "No budgets set for this month.",
                    FinanceWidgetContracts.ACTION_OPEN_BUDGETS
                )
            }
            WidgetExpandedSection.LOAN -> Triple(
                if (isBn) "ঋণ ও পাওনা" else "Loans & Debts",
                if (isBn) "কোনো সক্রিয় ঋণ বা পাওনা নেই।" else "No active loans or debts.",
                FinanceWidgetContracts.ACTION_OPEN_DEBTS
            )
            WidgetExpandedSection.BILLS -> Triple(
                if (isBn) "আসন্ন বিল" else "Upcoming Bills",
                if (isBn) "কোনো আসন্ন বিল বকেয়া নেই।" else "No upcoming bills due.",
                FinanceWidgetContracts.ACTION_OPEN_BILLS
            )
            WidgetExpandedSection.SAVINGS_GOALS -> Triple(
                if (isBn) "সঞ্চয় লক্ষ্য" else "Savings Goals",
                if (isBn) "এখনো কোনো সঞ্চয় লক্ষ্য নেই।" else "No savings goals yet.",
                FinanceWidgetContracts.ACTION_OPEN_SAVINGS_GOALS
            )
        }

        views.setTextViewText(R.id.widget_latest_title, sectionTitle)
        views.setTextViewTextSize(R.id.widget_latest_title, TypedValue.COMPLEX_UNIT_DIP, typo.sectionTitleDp)
        views.setTextViewText(R.id.widget_see_all_button, if (isBn) "সব দেখুন" else "See all")
        views.setTextViewTextSize(R.id.widget_see_all_button, TypedValue.COMPLEX_UNIT_DIP, typo.seeAllDp)
        views.setTextViewText(R.id.widget_tx_empty_state, emptyStateText)
        views.setTextViewTextSize(R.id.widget_tx_empty_state, TypedValue.COMPLEX_UNIT_DIP, typo.emptyStateDp)

        if (!isExpanded) {
            views.setViewVisibility(R.id.widget_transactions_section, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_transactions_section, View.VISIBLE)
            val availableSectionItemCount = when (snapshot.expandedSection) {
                WidgetExpandedSection.LATEST_TRANSACTIONS -> snapshot.latestTransactions.size
                WidgetExpandedSection.BUDGET -> snapshot.budgetItems.size
                WidgetExpandedSection.LOAN -> snapshot.loanItems.size
                WidgetExpandedSection.BILLS -> snapshot.billItems.size
                WidgetExpandedSection.SAVINGS_GOALS -> snapshot.goalItems.size
            }
            val shownCount = availableSectionItemCount.coerceIn(0, maxRows)
            val usedByRowsDp = rowsTotalHeightDp(shownCount, effectiveBaseRowPadVertDp, lastRowBaseBottomPadDp)
            val leftoverDp = (availableForListDp - usedByRowsDp).coerceAtLeast(0f)
            // Distribute remaining vertical slack cleanly across interior row padding while keeping
            // the bottom area below the last row minimal and intentional.
            val activeHalfPads = ((shownCount * 2) - 1).coerceAtLeast(1)
            val extraRowPadEachSideDp = if (shownCount > 0 && shownCount == maxRows) {
                ((leftoverDp * 0.90f) / activeHalfPads).coerceIn(0f, 7.5f)
            } else {
                0f
            }
            val sectionPadHorizPx = (typo.sectionPadHorizDp * density).roundToInt()
            val sectionPadTopPx = (sectionPadTopDp * density).roundToInt()
            val sectionPadBottomPx = (sectionPadBottomDp * density).roundToInt()
            val rowPadHorizPx = (2f * density).roundToInt()
            val rowPadVertPx = ((effectiveBaseRowPadVertDp + extraRowPadEachSideDp) * density).roundToInt()
            val lastRowBottomPadDp = lastRowBaseBottomPadDp + (extraRowPadEachSideDp * 0.25f).coerceAtMost(2.0f)
            val lastRowBottomPadPx = (lastRowBottomPadDp * density).roundToInt()

            runCatching {
                views.setViewPadding(
                    R.id.widget_transactions_content,
                    sectionPadHorizPx,
                    sectionPadTopPx,
                    sectionPadHorizPx,
                    sectionPadBottomPx
                )
            }

            when (snapshot.expandedSection) {
                WidgetExpandedSection.LATEST_TRANSACTIONS -> {
                    val items = snapshot.latestTransactions.take(maxRows)
                    renderRows(
                        views,
                        items.size,
                        rowPadHorizPx,
                        rowPadVertPx,
                        lastRowBottomPadPx,
                        lowerTitleColor,
                        lowerSubtitleColor,
                        lowerDividerColor
                    ) { index, slot ->
                        bindTransactionRow(
                            context = context,
                            views = views,
                            appWidgetId = appWidgetId,
                            index = index,
                            slot = slot,
                            tx = items[index],
                            symbol = symbol,
                            language = snapshot.language,
                            hideBalance = snapshot.hideBalance,
                            effectiveWidthDp = safeWidthDp,
                            density = density,
                            typo = typo,
                            isDark = isDarkWidget
                        )
                    }
                }
                WidgetExpandedSection.BUDGET -> {
                    val items = snapshot.budgetItems.take(maxRows)
                    renderRows(
                        views,
                        items.size,
                        rowPadHorizPx,
                        rowPadVertPx,
                        lastRowBottomPadPx,
                        lowerTitleColor,
                        lowerSubtitleColor,
                        lowerDividerColor
                    ) { index, slot ->
                        bindBudgetRow(
                            context = context,
                            views = views,
                            appWidgetId = appWidgetId,
                            index = index,
                            slot = slot,
                            item = items[index],
                            symbol = symbol,
                            language = snapshot.language,
                            hideBalance = snapshot.hideBalance,
                            effectiveWidthDp = safeWidthDp,
                            density = density,
                            typo = typo,
                            isDark = isDarkWidget
                        )
                    }
                }
                WidgetExpandedSection.LOAN -> {
                    val items = snapshot.loanItems.take(maxRows)
                    renderRows(
                        views,
                        items.size,
                        rowPadHorizPx,
                        rowPadVertPx,
                        lastRowBottomPadPx,
                        lowerTitleColor,
                        lowerSubtitleColor,
                        lowerDividerColor
                    ) { index, slot ->
                        bindLoanRow(
                            context = context,
                            views = views,
                            appWidgetId = appWidgetId,
                            index = index,
                            slot = slot,
                            item = items[index],
                            symbol = symbol,
                            language = snapshot.language,
                            hideBalance = snapshot.hideBalance,
                            effectiveWidthDp = safeWidthDp,
                            density = density,
                            typo = typo,
                            isDark = isDarkWidget
                        )
                    }
                }
                WidgetExpandedSection.BILLS -> {
                    val items = snapshot.billItems.take(maxRows)
                    renderRows(
                        views,
                        items.size,
                        rowPadHorizPx,
                        rowPadVertPx,
                        lastRowBottomPadPx,
                        lowerTitleColor,
                        lowerSubtitleColor,
                        lowerDividerColor
                    ) { index, slot ->
                        bindBillRow(
                            context = context,
                            views = views,
                            appWidgetId = appWidgetId,
                            index = index,
                            slot = slot,
                            item = items[index],
                            symbol = symbol,
                            language = snapshot.language,
                            hideBalance = snapshot.hideBalance,
                            effectiveWidthDp = safeWidthDp,
                            density = density,
                            typo = typo,
                            isDark = isDarkWidget
                        )
                    }
                }
                WidgetExpandedSection.SAVINGS_GOALS -> {
                    val items = snapshot.goalItems.take(maxRows)
                    renderRows(
                        views,
                        items.size,
                        rowPadHorizPx,
                        rowPadVertPx,
                        lastRowBottomPadPx,
                        lowerTitleColor,
                        lowerSubtitleColor,
                        lowerDividerColor
                    ) { index, slot ->
                        bindGoalRow(
                            context = context,
                            views = views,
                            appWidgetId = appWidgetId,
                            index = index,
                            slot = slot,
                            item = items[index],
                            symbol = symbol,
                            language = snapshot.language,
                            hideBalance = snapshot.hideBalance,
                            effectiveWidthDp = safeWidthDp,
                            density = density,
                            typo = typo,
                            isDark = isDarkWidget
                        )
                    }
                }
            }
        }

        // 4. Wire all PendingIntents safely with unique requestCodes & FLAG_IMMUTABLE / FLAG_UPDATE_CURRENT
        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_HERO,
            widgetAction = FinanceWidgetContracts.ACTION_OPEN_HOME
        )?.let { views.setOnClickPendingIntent(R.id.widget_hero_card, it) }

        FinanceWidgetContracts.createBroadcastPendingIntent(
            context = context,
            providerClass = FinanceHomeWidgetProvider::class.java,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_EYE_TOGGLE,
            widgetAction = FinanceWidgetContracts.ACTION_TOGGLE_HIDE_BALANCE
        )?.let { views.setOnClickPendingIntent(R.id.widget_hero_eye_button, it) }

        FinanceWidgetContracts.createBroadcastPendingIntent(
            context = context,
            providerClass = FinanceHomeWidgetProvider::class.java,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_CASHFLOW_PERIOD_TOGGLE,
            widgetAction = FinanceWidgetContracts.ACTION_TOGGLE_CASHFLOW_PERIOD
        )?.let { togglePeriodPi ->
            views.setOnClickPendingIntent(R.id.widget_this_month_header_row, togglePeriodPi)
            views.setOnClickPendingIntent(R.id.widget_this_month_label, togglePeriodPi)
            views.setOnClickPendingIntent(R.id.widget_month_summary_row, togglePeriodPi)
            views.setOnClickPendingIntent(R.id.widget_month_in_pill, togglePeriodPi)
            views.setOnClickPendingIntent(R.id.widget_month_out_pill, togglePeriodPi)
            views.setOnClickPendingIntent(R.id.widget_month_summary_stacked, togglePeriodPi)
            views.setOnClickPendingIntent(R.id.widget_month_in_pill_stacked, togglePeriodPi)
            views.setOnClickPendingIntent(R.id.widget_month_out_pill_stacked, togglePeriodPi)
        }

        runCatching {
            views.setContentDescription(
                R.id.widget_hero_voice_button,
                if (isBn) "ভয়েস এন্ট্রি" else "Voice Entry"
            )
            views.setContentDescription(
                R.id.widget_hero_add_button,
                if (isBn) "নতুন লেনদেন" else "Add Transaction"
            )
        }

        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_VOICE,
            widgetAction = FinanceWidgetContracts.ACTION_VOICE
        )?.let { views.setOnClickPendingIntent(R.id.widget_hero_voice_button, it) }

        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_ADD,
            widgetAction = FinanceWidgetContracts.ACTION_ADD_TRANSACTION
        )?.let { views.setOnClickPendingIntent(R.id.widget_hero_add_button, it) }

        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_SEE_ALL,
            widgetAction = seeAllAction
        )?.let { views.setOnClickPendingIntent(R.id.widget_see_all_button, it) }

        return views
    }

    private inline fun renderRows(
        views: RemoteViews,
        itemCount: Int,
        rowPadHorizPx: Int,
        rowPadVertPx: Int,
        lastRowBottomPadPx: Int,
        titleColor: Int,
        subtitleColor: Int,
        dividerColor: Int,
        bindAt: (index: Int, slot: TxRowIds) -> Unit
    ) {
        if (itemCount <= 0) {
            views.setViewVisibility(R.id.widget_tx_empty_state, View.VISIBLE)
            txRowSlots.forEach { slot ->
                views.setViewVisibility(slot.rowId, View.GONE)
                slot.dividerId?.let { views.setViewVisibility(it, View.GONE) }
            }
        } else {
            views.setViewVisibility(R.id.widget_tx_empty_state, View.GONE)
            txRowSlots.forEachIndexed { index, slot ->
                if (index >= itemCount) {
                    views.setViewVisibility(slot.rowId, View.GONE)
                    slot.dividerId?.let { views.setViewVisibility(it, View.GONE) }
                } else {
                    val isLastRow = index == itemCount - 1
                    views.setViewVisibility(slot.rowId, View.VISIBLE)
                    runCatching {
                        views.setViewPadding(
                            slot.rowId,
                            rowPadHorizPx,
                            rowPadVertPx,
                            rowPadHorizPx,
                            if (isLastRow) lastRowBottomPadPx else rowPadVertPx
                        )
                    }
                    views.setTextColor(slot.titleId, titleColor)
                    views.setTextColor(slot.subtitleId, subtitleColor)
                    val showDivider = !isLastRow
                    slot.dividerId?.let { divId ->
                        views.setViewVisibility(divId, if (showDivider) View.VISIBLE else View.GONE)
                        if (showDivider) {
                            runCatching {
                                views.setInt(divId, "setBackgroundColor", dividerColor)
                            }
                        }
                    }
                    bindAt(index, slot)
                }
            }
        }
    }

    internal fun resolveThemeVisual(option: ThemeColorOption): ThemeVisual {
        return when (option) {
            ThemeColorOption.ROYAL_INDIGO,
            ThemeColorOption.INDIGO_NIGHT -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_card,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_card_top,
                accentColor = Color.parseColor("#4F46E5")
            )
            ThemeColorOption.ROYAL_VIOLET -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_royal_violet,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_royal_violet_top,
                accentColor = Color.parseColor("#7C3AED")
            )
            ThemeColorOption.EMERALD_GREEN -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_emerald_green,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_emerald_green_top,
                accentColor = Color.parseColor("#059669")
            )
            ThemeColorOption.OCEAN_BLUE -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_ocean_blue,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_ocean_blue_top,
                accentColor = Color.parseColor("#2563EB")
            )
            ThemeColorOption.SUNSET_ORANGE -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_sunset_orange,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_sunset_orange_top,
                accentColor = Color.parseColor("#EA580C")
            )
            ThemeColorOption.ROSE_PINK -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_rose_pink,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_rose_pink_top,
                accentColor = Color.parseColor("#E11D48")
            )
            ThemeColorOption.AQUA_TEAL -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_aqua_teal,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_aqua_teal_top,
                accentColor = Color.parseColor("#0D9488")
            )
            ThemeColorOption.GOLDEN_AMBER -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_golden_amber,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_golden_amber_top,
                accentColor = Color.parseColor("#D97706")
            )
            ThemeColorOption.CRIMSON_RED -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_crimson_red,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_crimson_red_top,
                accentColor = Color.parseColor("#9333EA")
            )
            ThemeColorOption.LIME_FRESH -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_lime_fresh,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_lime_fresh_top,
                accentColor = Color.parseColor("#65A30D")
            )
            ThemeColorOption.SKY_CYAN -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_sky_cyan,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_sky_cyan_top,
                accentColor = Color.parseColor("#0284C7")
            )
            ThemeColorOption.CORAL_PEACH -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_coral_peach,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_coral_peach_top,
                accentColor = Color.parseColor("#F43F5E")
            )
            ThemeColorOption.GRAPHITE -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_graphite,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_graphite_top,
                accentColor = Color.parseColor("#334155")
            )
            ThemeColorOption.MIDNIGHT_ROSE -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_midnight_rose,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_midnight_rose_top,
                accentColor = Color.parseColor("#9F1239")
            )
            ThemeColorOption.TEAL_AURORA -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_teal_aurora,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_teal_aurora_top,
                accentColor = Color.parseColor("#0891B2")
            )
            ThemeColorOption.WARM_TERRACOTTA -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_warm_terracotta,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_warm_terracotta_top,
                accentColor = Color.parseColor("#C2410C")
            )
            ThemeColorOption.NORDIC_SLATE -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_nordic_slate,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_nordic_slate_top,
                accentColor = Color.parseColor("#2B4C7E")
            )
            ThemeColorOption.ROYAL_PLUM -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_royal_violet,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_royal_violet_top,
                accentColor = Color.parseColor("#701A75")
            )
            ThemeColorOption.COPPER_BRONZE -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_warm_terracotta,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_warm_terracotta_top,
                accentColor = Color.parseColor("#9A5523")
            )
            ThemeColorOption.COBALT_BLUE -> ThemeVisual(
                heroCompactBgRes = R.drawable.bg_widget_hero_ocean_blue,
                heroExpandedTopBgRes = R.drawable.bg_widget_hero_ocean_blue_top,
                accentColor = Color.parseColor("#2563EB")
            )
        }
    }

    internal fun extractValidWidgetSizes(options: Bundle?): List<SizeF> {
        if (options == null || options.isEmpty) return emptyList()
        val sizeList: List<SizeF>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
            }.getOrNull()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            runCatching {
                options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            }.getOrNull()
        } else {
            null
        }
        return sizeList
            ?.filter { it != null && it.width.isFinite() && it.height.isFinite() && it.width > 0f && it.height > 0f }
            .orEmpty()
    }

    internal fun applyAutoSizedTextBox(
        views: RemoteViews,
        viewId: Int,
        desiredTextDp: Float,
        density: Float,
        lineHeightFactor: Float = 1.24f,
        minBoxDp: Float = 15f,
        minTextDp: Float = 10f
    ) {
        val safeDesiredDp = desiredTextDp.takeIf { it.isFinite() && it > 0f } ?: 14f
        val safeDensity = density.takeIf { it.isFinite() && it > 0f } ?: 1f
        val boxDp = (safeDesiredDp * lineHeightFactor).coerceAtLeast(minBoxDp)
        val boxPx = (boxDp * safeDensity).roundToInt().coerceAtLeast(1)
        runCatching {
            views.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_DIP, safeDesiredDp)
            views.setInt(viewId, "setHeight", boxPx)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setViewLayoutHeight(viewId, boxDp, TypedValue.COMPLEX_UNIT_DIP)
            }
        }
    }

    private fun computeBalanceDisplay(
        snapshot: FinanceWidgetSnapshot,
        symbol: String,
        availableWidthDp: Float,
        density: Float,
        preferredDp: Float,
        minFullDp: Float
    ): Pair<String, Float> {
        return if (snapshot.hideBalance) {
            val masked = "${symbol}••••••"
            masked to fitTextForWidth(
                text = masked,
                availableWidthDp = availableWidthDp,
                density = density,
                preferredDp = preferredDp,
                minDp = minFullDp,
                isBold = true
            )
        } else {
            fitAmountForWidth(
                amount = snapshot.totalBalance,
                symbol = symbol,
                language = snapshot.language,
                suffix = "",
                availableWidthDp = availableWidthDp,
                density = density,
                preferredDp = preferredDp,
                minFullDp = minFullDp
            )
        }
    }

    private fun computeCashflowSpecs(
        snapshot: FinanceWidgetSnapshot,
        symbol: String,
        isBn: Boolean,
        innerRowWidthDp: Float,
        density: Float,
        typo: HomeTypographySpec
    ): Pair<CashflowPillSpec, CashflowPillSpec> {
        val isTodayPeriod = snapshot.cashflowPeriod == WidgetCashflowPeriod.TODAY
        val incomeLabelText = if (isBn) "আয়" else "Income"
        val expenseLabelText = if (isBn) "ব্যয়" else "Expense"
        val activeIncomeAmount = if (isTodayPeriod) snapshot.todayIncome else snapshot.monthIncome
        val activeExpenseAmount = if (isTodayPeriod) snapshot.todayExpense else snapshot.monthExpense

        val inSpec = if (snapshot.hideBalance) {
            fitCashflowMaskedRow(
                labelText = incomeLabelText,
                maskedValue = "${symbol}••••",
                innerRowWidthDp = innerRowWidthDp,
                density = density,
                preferredLabelDp = typo.pillLabelPreferredDp,
                minLabelDp = typo.pillLabelMinDp,
                preferredValueDp = typo.pillValuePreferredDp,
                minValueDp = typo.pillValueMinFullDp
            )
        } else {
            fitCashflowRow(
                prefixSign = "",
                amount = activeIncomeAmount,
                symbol = symbol,
                language = snapshot.language,
                labelText = incomeLabelText,
                innerRowWidthDp = innerRowWidthDp,
                density = density,
                preferredLabelDp = typo.pillLabelPreferredDp,
                minLabelDp = typo.pillLabelMinDp,
                preferredValueDp = typo.pillValuePreferredDp,
                minFullValueDp = typo.pillValueMinFullDp
            )
        }
        val outSpec = if (snapshot.hideBalance) {
            fitCashflowMaskedRow(
                labelText = expenseLabelText,
                maskedValue = "${symbol}••••",
                innerRowWidthDp = innerRowWidthDp,
                density = density,
                preferredLabelDp = typo.pillLabelPreferredDp,
                minLabelDp = typo.pillLabelMinDp,
                preferredValueDp = typo.pillValuePreferredDp,
                minValueDp = typo.pillValueMinFullDp
            )
        } else {
            fitCashflowRow(
                prefixSign = "",
                amount = activeExpenseAmount,
                symbol = symbol,
                language = snapshot.language,
                labelText = expenseLabelText,
                innerRowWidthDp = innerRowWidthDp,
                density = density,
                preferredLabelDp = typo.pillLabelPreferredDp,
                minLabelDp = typo.pillLabelMinDp,
                preferredValueDp = typo.pillValuePreferredDp,
                minFullValueDp = typo.pillValueMinFullDp
            )
        }
        return inSpec to outSpec
    }

    internal fun resolveEffectiveWidgetSizeDp(
        context: Context,
        options: Bundle?,
        defaultWidthDp: Int,
        defaultHeightDp: Int
    ): Pair<Int, Int> {
        val isLandscape = runCatching {
            context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        }.getOrDefault(false)

        val validSizes = extractValidWidgetSizes(options)
        if (validSizes.isNotEmpty()) {
            val picked = if (validSizes.size == 1) {
                validSizes[0]
            } else if (isLandscape) {
                validSizes.maxWithOrNull(compareBy<SizeF> { it.width }.thenBy { -it.height })
            } else {
                validSizes.minWithOrNull(compareBy<SizeF> { it.width }.thenBy { -it.height })
            }
            if (picked != null) {
                return picked.width.roundToInt().coerceAtLeast(1) to picked.height.roundToInt().coerceAtLeast(1)
            }
        }

        val minW = runCatching {
            options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        }.getOrDefault(0)
        val maxW = runCatching {
            options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0) ?: 0
        }.getOrDefault(0)
        val minH = runCatching {
            options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        }.getOrDefault(0)
        val maxH = runCatching {
            options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0
        }.getOrDefault(0)

        val widthDp = if (isLandscape) {
            when {
                maxW > 0 -> maxW
                minW > 0 -> minW
                else -> defaultWidthDp
            }
        } else {
            when {
                minW > 0 -> minW
                maxW > 0 -> maxW
                else -> defaultWidthDp
            }
        }

        val heightDp = if (isLandscape) {
            when {
                minH > 0 -> minH
                maxH > 0 -> maxH
                else -> defaultHeightDp
            }
        } else {
            when {
                maxH > 0 -> maxH
                minH > 0 -> minH
                else -> defaultHeightDp
            }
        }

        return widthDp to heightDp
    }

    internal data class WidgetDeviceMetrics(
        val density: Float,
        val densityDpi: Int,
        val rawFontScale: Float,
        val userFontFactor: Float,
        val dpiLegibilityFactor: Float,
        val smallestScreenWidthDp: Int
    )

    internal data class CompactTypographySpec(
        val padHorizDp: Int,
        val padVertDp: Float,
        val pillPadHorizDp: Int,
        val pillPadVertDp: Float,
        val headerLabelPreferredDp: Float,
        val headerLabelMinDp: Float,
        val balancePreferredDp: Float,
        val balanceMinFullDp: Float,
        val thisMonthDp: Float,
        val pillLabelPreferredDp: Float,
        val pillLabelMinDp: Float,
        val pillValuePreferredDp: Float,
        val pillValueMinFullDp: Float
    )

    internal data class HomeTypographySpec(
        val padStartDp: Int,
        val padEndDp: Int,
        val padVertDp: Float,
        val sidePillPadHorizDp: Float,
        val sidePillPadVertDp: Float,
        val stackedPillPadHorizDp: Float,
        val stackedPillPadVertDp: Float,
        val sectionPadHorizDp: Float,
        val sectionPadTopDp: Float,
        val sectionPadBottomDp: Float,
        val baseRowPadVertDp: Float,
        val headerLabelPreferredDp: Float,
        val headerLabelMinDp: Float,
        val balancePreferredDp: Float,
        val balanceMinFullDp: Float,
        val thisMonthDp: Float,
        val pillLabelPreferredDp: Float,
        val pillLabelMinDp: Float,
        val pillValuePreferredDp: Float,
        val pillValueMinFullDp: Float,
        val sectionTitleDp: Float,
        val seeAllDp: Float,
        val emptyStateDp: Float,
        val rowTitleDp: Float,
        val rowSubtitleDp: Float,
        val rowAmountPreferredDp: Float,
        val rowAmountMinDp: Float
    )

    internal fun resolveDeviceMetrics(context: Context): WidgetDeviceMetrics {
        val metrics = runCatching { context.resources.displayMetrics }.getOrNull()
        val config = runCatching { context.resources.configuration }.getOrNull()

        val density = metrics?.density?.takeIf { it.isFinite() && it > 0f } ?: 1f
        val densityDpi = metrics?.densityDpi?.takeIf { it > 0 } ?: 160
        val rawFontScale = config?.fontScale?.takeIf { it.isFinite() && it > 0f } ?: 1f
        val smallestScreenWidthDp = config?.smallestScreenWidthDp?.takeIf { it > 0 } ?: 360

        // Gently dampen system fontScale extremes so phone display/font scaling keeps widget
        // typography refined and proportional across devices without clipping bounds.
        val userFontFactor = (1f + (rawFontScale - 1f) * 0.36f).coerceIn(0.94f, 1.08f)

        // Smooth cross-device screen-width normalization (referenced to standard sw392dp)
        // so phones with smaller display zoom (higher swDp -> physically smaller 1dp) don't look tiny
        // and phones with larger display zoom (lower swDp -> physically larger 1dp) don't look oversized.
        val swNorm = kotlin.math.sqrt((smallestScreenWidthDp / 392f).coerceIn(0.78f, 1.25f))
            .coerceIn(0.93f, 1.08f)
        val dpiLegibilityFactor = swNorm

        return WidgetDeviceMetrics(
            density = density,
            densityDpi = densityDpi,
            rawFontScale = rawFontScale,
            userFontFactor = userFontFactor,
            dpiLegibilityFactor = dpiLegibilityFactor,
            smallestScreenWidthDp = smallestScreenWidthDp
        )
    }

    internal fun computeCompactTypography(
        widthDp: Int,
        heightDp: Int,
        device: WidgetDeviceMetrics
    ): CompactTypographySpec {
        val w = widthDp.toFloat().coerceAtLeast(105f)
        val h = heightDp.toFloat().coerceAtLeast(105f)

        // Normalize widget width relative to this device's typical 2-column cell width
        // so standard 2x2 widgets share a consistent proportion across phones while still
        // adapting smoothly when the user manually resizes the widget.
        val expectedTwoColDp = (device.smallestScreenWidthDp * 0.42f).coerceIn(138f, 185f)
        val wRatio = (w / expectedTwoColDp).coerceIn(0.78f, 1.28f)
        val hRatio = (h / 162f).coerceIn(0.74f, 1.24f)
        val sizeFactor = (wRatio * 0.56f + hRatio * 0.44f).coerceIn(0.80f, 1.24f)

        val padHorizDp = when {
            w < 132f -> 9
            w < 146f -> 10
            w >= 210f -> 16
            w >= 184f -> 14
            else -> 12
        }
        val padVertDp = if (h <= 122f) {
            5.0f
        } else {
            (((h - 110f) / 60f) * 6.5f + 6.5f).coerceIn(6.5f, 15.0f)
        }

        val pillPadHorizDp = when {
            w < 132f -> 6
            w < 146f -> 7
            w >= 210f -> 11
            w >= 184f -> 10
            else -> 9
        }
        val pillPadVertDp = if (h <= 122f) {
            2.8f
        } else {
            (((h - 110f) / 60f) * 2.8f + 4.0f).coerceIn(4.0f, 7.5f)
        }

        val labelScale = (0.84f + 0.16f * sizeFactor) * device.dpiLegibilityFactor * device.userFontFactor

        val headerLabelPreferredDp = (10.8f * labelScale).coerceIn(9.6f, 12.6f)
        val headerLabelMinDp = (8.6f * device.dpiLegibilityFactor).coerceIn(8.2f, 9.5f)

        val thisMonthBaseDp = (10.0f * labelScale).coerceIn(9.0f, 11.6f)
        val pillLabelPreferredDp = (11.2f * labelScale).coerceIn(9.8f, 13.0f)
        val pillLabelMinDp = (8.5f * device.dpiLegibilityFactor).coerceIn(8.0f, 9.4f)
        val pillValueBaseDp = (12.5f * labelScale).coerceIn(10.6f, 14.5f)
        val pillValueMinFullDp = (9.2f * device.dpiLegibilityFactor).coerceIn(8.6f, 10.2f)

        val isUltraShort = h < 126f
        val thisMonthDp = if (isUltraShort) thisMonthBaseDp.coerceAtMost(9.6f) else thisMonthBaseDp
        val pillValuePreferredDp = if (isUltraShort) pillValueBaseDp.coerceAtMost(11.4f) else pillValueBaseDp

        // Ensure primary balance figure fits inside remaining vertical height without bottom clipping
        val innerHeightDp = (h - (padVertDp * 2f + 1.5f)).coerceAtLeast(78f)
        val topRowChromeDp = 23f + 4f
        val pillHeightDp = (pillPadVertDp * 2f) + maxOf(15f, pillValuePreferredDp * 1.28f)
        val bottomSectionHeightDp = (thisMonthDp * 1.22f) + 5f + (pillHeightDp * 2f) + 1f
        val maxBalanceBoxDp = (innerHeightDp - topRowChromeDp - bottomSectionHeightDp - 5f).coerceAtLeast(20f)
        val maxSafeBalanceDp = (maxBalanceBoxDp / 1.24f).coerceIn(18.5f, 29.5f)

        val rawBalancePreferredDp = (24.5f * (0.84f + 0.16f * sizeFactor) * device.dpiLegibilityFactor * device.userFontFactor)
            .coerceIn(19.0f, 29.5f)
        val balancePreferredDp = minOf(rawBalancePreferredDp, maxSafeBalanceDp).coerceAtLeast(18.5f)
        val balanceMinFullDp = (12.6f * (0.88f + 0.12f * wRatio)).coerceIn(11.4f, 14.5f)

        return CompactTypographySpec(
            padHorizDp = padHorizDp,
            padVertDp = padVertDp,
            pillPadHorizDp = pillPadHorizDp,
            pillPadVertDp = pillPadVertDp,
            headerLabelPreferredDp = headerLabelPreferredDp,
            headerLabelMinDp = headerLabelMinDp,
            balancePreferredDp = balancePreferredDp,
            balanceMinFullDp = balanceMinFullDp,
            thisMonthDp = thisMonthDp,
            pillLabelPreferredDp = pillLabelPreferredDp,
            pillLabelMinDp = pillLabelMinDp,
            pillValuePreferredDp = pillValuePreferredDp,
            pillValueMinFullDp = pillValueMinFullDp
        )
    }

    internal fun computeHomeTypography(
        widthDp: Int,
        heightDp: Int,
        isExpanded: Boolean,
        useStackedPills: Boolean,
        device: WidgetDeviceMetrics
    ): HomeTypographySpec {
        val w = widthDp.toFloat().coerceAtLeast(150f)
        val h = heightDp.toFloat().coerceAtLeast(110f)

        // Normalize widget width against this device's expected 4-column width so the same
        // 4x2 / 4x4 widget looks consistently sized across sw360dp..sw440dp phones while
        // still scaling smoothly when resized wider or narrower.
        val expectedFourColDp = (device.smallestScreenWidthDp * 0.84f).coerceIn(275f, 365f)
        val wRatio = (w / expectedFourColDp).coerceIn(0.76f, 1.30f)
        val hRatio = if (isExpanded) {
            (h / 300f).coerceIn(0.88f, 1.24f)
        } else {
            (h / 156f).coerceIn(0.78f, 1.20f)
        }
        val heroScale = (wRatio * 0.64f + hRatio * 0.36f).coerceIn(0.82f, 1.22f)
        val textScale = (0.84f + 0.16f * heroScale) * device.dpiLegibilityFactor * device.userFontFactor

        val padStartDp = when {
            w < 185f -> 14
            w < 245f -> 16
            w >= 380f -> 24
            w >= 320f -> 20
            else -> 18
        }
        val padEndDp = when {
            w < 185f -> 14
            w < 245f -> 15
            w >= 380f -> 22
            w >= 320f -> 19
            else -> 17
        }
        val padVertDp = when {
            w < 185f -> 10f
            !isExpanded -> if (h <= 122f) 6.5f else (((h - 120f) / 48f) * 7.5f + 8.5f).coerceIn(7.5f, 18.0f)
            else -> (11.0f + (heroScale - 1f) * 8.0f).coerceIn(10.5f, 16.0f)
        }

        val sidePillPadHorizDp = when {
            w < 270f -> 8.0f
            w >= 380f -> 13.5f
            w >= 325f -> 11.5f
            else -> 10.0f
        }
        val sidePillPadVertDp = when {
            !isExpanded && h < 126f -> 4.5f
            !isExpanded && h < 142f -> 5.5f
            !isExpanded && h >= 174f -> 8.5f
            isExpanded && h >= 360f -> 8.5f
            else -> 7.0f
        }
        val stackedPillPadHorizDp = if (w < 185f) 7.5f else 9.5f
        val stackedPillPadVertDp = 5.5f

        val sectionPadHorizDp = when {
            w < 245f -> 14f
            w >= 380f -> 20f
            w >= 320f -> 18f
            else -> 16f
        }
        val sectionPadTopDp = (9.5f + (heroScale - 1f) * 4.0f).coerceIn(9.0f, 13.0f)
        val sectionPadBottomDp = (4.5f + (heroScale - 1f) * 2.0f).coerceIn(4.0f, 6.5f)
        val baseRowPadVertDp = (4.8f + (hRatio - 1f) * 2.5f).coerceIn(4.5f, 6.8f)

        val headerLabelPreferredDp = (11.0f * textScale).coerceIn(9.8f, 12.8f)
        val headerLabelMinDp = (8.8f * device.dpiLegibilityFactor).coerceIn(8.4f, 9.6f)
        val thisMonthDp = (10.2f * textScale).coerceIn(9.2f, 11.8f)
        val pillLabelPreferredDp = (11.6f * textScale).coerceIn(10.0f, 13.4f)
        val pillLabelMinDp = (8.8f * device.dpiLegibilityFactor).coerceIn(8.2f, 9.6f)
        val pillValuePreferredDp = (13.0f * textScale).coerceIn(11.0f, 15.0f)
        val pillValueMinFullDp = (9.5f * device.dpiLegibilityFactor).coerceIn(8.8f, 10.4f)

        val rawBalancePreferredDp = (28.5f * (0.84f + 0.16f * heroScale) * device.dpiLegibilityFactor * device.userFontFactor)
            .coerceIn(21.5f, 33.5f)
        val balancePreferredDp = if (!isExpanded && !useStackedPills) {
            val innerH = (h - padVertDp * 2f).coerceAtLeast(86f)
            val topChrome = 28f + 4f
            val bottomChrome = (9f + thisMonthDp * 1.20f) +
                (6f + sidePillPadVertDp * 2f + maxOf(16f, pillValuePreferredDp * 1.28f))
            val maxSafeBalanceDp = ((innerH - topChrome - bottomChrome - 4f) / 1.24f).coerceIn(20.0f, 33.5f)
            minOf(rawBalancePreferredDp, maxSafeBalanceDp)
        } else {
            rawBalancePreferredDp
        }
        val balanceMinFullDp = (13.5f * (0.88f + 0.12f * wRatio)).coerceIn(12.0f, 15.5f)

        val listFactor = (wRatio * 0.65f + hRatio * 0.35f).coerceIn(0.84f, 1.24f)
        val listScale = (0.84f + 0.16f * listFactor) * device.dpiLegibilityFactor * device.userFontFactor
        val sectionTitleDp = (13.4f * listScale).coerceIn(11.8f, 15.0f)
        val seeAllDp = (12.0f * listScale).coerceIn(10.6f, 13.4f)
        val emptyStateDp = (11.8f * listScale).coerceIn(10.4f, 13.2f)
        val rowTitleDp = (13.2f * listScale).coerceIn(11.8f, 14.8f)
        val rowSubtitleDp = (11.0f * listScale).coerceIn(9.8f, 12.4f)
        val rowAmountPreferredDp = (13.2f * listScale).coerceIn(11.6f, 14.8f)
        val rowAmountMinDp = (9.8f * device.dpiLegibilityFactor).coerceIn(9.2f, 11.0f)

        return HomeTypographySpec(
            padStartDp = padStartDp,
            padEndDp = padEndDp,
            padVertDp = padVertDp,
            sidePillPadHorizDp = sidePillPadHorizDp,
            sidePillPadVertDp = sidePillPadVertDp,
            stackedPillPadHorizDp = stackedPillPadHorizDp,
            stackedPillPadVertDp = stackedPillPadVertDp,
            sectionPadHorizDp = sectionPadHorizDp,
            sectionPadTopDp = sectionPadTopDp,
            sectionPadBottomDp = sectionPadBottomDp,
            baseRowPadVertDp = baseRowPadVertDp,
            headerLabelPreferredDp = headerLabelPreferredDp,
            headerLabelMinDp = headerLabelMinDp,
            balancePreferredDp = balancePreferredDp,
            balanceMinFullDp = balanceMinFullDp,
            thisMonthDp = thisMonthDp,
            pillLabelPreferredDp = pillLabelPreferredDp,
            pillLabelMinDp = pillLabelMinDp,
            pillValuePreferredDp = pillValuePreferredDp,
            pillValueMinFullDp = pillValueMinFullDp,
            sectionTitleDp = sectionTitleDp,
            seeAllDp = seeAllDp,
            emptyStateDp = emptyStateDp,
            rowTitleDp = rowTitleDp,
            rowSubtitleDp = rowSubtitleDp,
            rowAmountPreferredDp = rowAmountPreferredDp,
            rowAmountMinDp = rowAmountMinDp
        )
    }

    internal fun boldText(text: String): CharSequence {
        if (text.isEmpty()) return text
        return android.text.SpannableString(text).apply {
            setSpan(
                android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                0,
                length,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    private fun estimateHomeHeroHeightDp(
        spec: HomeTypographySpec,
        useStackedPills: Boolean,
        actualBalanceDp: Float = spec.balancePreferredDp,
        actualPillValueDp: Float = spec.pillValuePreferredDp,
        actualPillLabelDp: Float = spec.pillLabelPreferredDp
    ): Float {
        val topRowDp = 28f
        val balanceBlockDp = 4f + (actualBalanceDp * 1.24f).coerceAtLeast(22f)
        val thisMonthBlockDp = 9f + (spec.thisMonthDp * 1.20f)
        val pillTextH = maxOf(15f, actualPillValueDp * 1.28f, actualPillLabelDp * 1.22f)
        val pillsBlockDp = if (useStackedPills) {
            val singlePillH = (spec.stackedPillPadVertDp * 2f) + pillTextH
            5f + (singlePillH * 2f) + 5f
        } else {
            val singlePillH = (spec.sidePillPadVertDp * 2f) + pillTextH
            6f + singlePillH
        }
        return (spec.padVertDp * 2f) + topRowDp + balanceBlockDp + thisMonthBlockDp + pillsBlockDp + 2f
    }

    internal data class CashflowPillSpec(
        val labelText: String,
        val labelSp: Float,
        val valueText: String,
        val valueSp: Float
    )

    internal fun measureTextWidthDp(
        text: String,
        sizeDp: Float,
        isBold: Boolean,
        density: Float,
        letterSpacing: Float = 0f
    ): Float {
        if (text.isEmpty()) return 0f
        val safeDensity = density.takeIf { it.isFinite() && it > 0f } ?: 1f
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            typeface = android.graphics.Typeface.create(
                "sans-serif-medium",
                if (isBold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL
            )
            textSize = sizeDp * safeDensity
            if (letterSpacing != 0f) {
                this.letterSpacing = letterSpacing
            }
        }
        return (paint.measureText(text) / safeDensity) * 1.04f
    }

    internal fun fitTextForWidth(
        text: String,
        availableWidthDp: Float,
        density: Float,
        preferredDp: Float,
        minDp: Float,
        isBold: Boolean = true
    ): Float {
        var sizeDp = preferredDp
        while (sizeDp > minDp &&
            measureTextWidthDp(text, sizeDp, isBold = isBold, density = density) > availableWidthDp
        ) {
            sizeDp -= 0.5f
        }
        return sizeDp.coerceAtLeast(minDp)
    }

    internal fun fitHeaderTitleForEye(
        titleText: String,
        maxLabelWidthDp: Float,
        density: Float,
        preferredDp: Float,
        minDp: Float
    ): Float {
        var sizeDp = preferredDp
        while (sizeDp > minDp &&
            measureTextWidthDp(
                text = titleText,
                sizeDp = sizeDp,
                isBold = true,
                density = density,
                letterSpacing = 0.03f
            ) > maxLabelWidthDp
        ) {
            sizeDp -= 0.5f
        }
        return sizeDp.coerceAtLeast(minDp)
    }

    /**
     * Scales text size smoothly (using device density & clamped dp bounds) so full whole-number
     * currency amounts stay legible without right-edge clipping, falling back to compact notation only if needed.
     */
    internal fun fitAmountForWidth(
        amount: Double,
        symbol: String,
        language: AppLanguage,
        suffix: String,
        availableWidthDp: Float,
        density: Float,
        preferredDp: Float,
        minFullDp: Float
    ): Pair<String, Float> {
        val safeVal = if (amount.isFinite()) amount else 0.0
        val wholeAmount = kotlin.math.round(safeVal).let { if (it == 0.0) 0.0 else it }
        val fullText = safeFormatAmount(wholeAmount, symbol, language, compact = false, wholeNumber = true) + suffix

        if (measureTextWidthDp(fullText, minFullDp, isBold = true, density = density) <= availableWidthDp) {
            var sizeDp = preferredDp
            while (sizeDp > minFullDp && measureTextWidthDp(fullText, sizeDp, isBold = true, density = density) > availableWidthDp) {
                sizeDp -= 0.75f
            }
            return fullText to sizeDp.coerceAtLeast(minFullDp)
        }

        val compactText = safeFormatAmount(wholeAmount, symbol, language, compact = true, wholeNumber = true) + suffix
        var sizeDp = preferredDp.coerceAtMost(26f)
        val absoluteFloorDp = (minFullDp - 1.0f).coerceAtLeast(10.0f)
        while (sizeDp > absoluteFloorDp && measureTextWidthDp(compactText, sizeDp, isBold = true, density = density) > availableWidthDp) {
            sizeDp -= 0.5f
        }
        return compactText to sizeDp.coerceAtLeast(absoluteFloorDp)
    }

    internal fun fitCashflowMaskedRow(
        labelText: String,
        maskedValue: String,
        innerRowWidthDp: Float,
        density: Float,
        preferredLabelDp: Float,
        minLabelDp: Float,
        preferredValueDp: Float,
        minValueDp: Float
    ): CashflowPillSpec {
        val prefLabelW = measureTextWidthDp(labelText, preferredLabelDp, isBold = false, density = density)
        val prefValueW = measureTextWidthDp(maskedValue, preferredValueDp, isBold = true, density = density)
        if (prefLabelW + prefValueW <= innerRowWidthDp) {
            return CashflowPillSpec(labelText, preferredLabelDp, maskedValue, preferredValueDp)
        }
        var lDp = preferredLabelDp - 0.5f
        while (lDp >= minLabelDp) {
            val lW = measureTextWidthDp(labelText, lDp, isBold = false, density = density)
            if (lW + prefValueW <= innerRowWidthDp) {
                return CashflowPillSpec(labelText, lDp, maskedValue, preferredValueDp)
            }
            lDp -= 0.5f
        }
        val minLabelW = measureTextWidthDp(labelText, minLabelDp, isBold = false, density = density)
        var vDp = preferredValueDp - 0.5f
        while (vDp >= minValueDp) {
            val vW = measureTextWidthDp(maskedValue, vDp, isBold = true, density = density)
            if (minLabelW + vW <= innerRowWidthDp) {
                return CashflowPillSpec(labelText, minLabelDp, maskedValue, vDp)
            }
            vDp -= 0.5f
        }
        return CashflowPillSpec(labelText, minLabelDp, maskedValue, minValueDp)
    }

    internal fun fitCashflowRow(
        prefixSign: String,
        amount: Double,
        symbol: String,
        language: AppLanguage,
        labelText: String,
        innerRowWidthDp: Float,
        density: Float,
        preferredLabelDp: Float,
        minLabelDp: Float,
        preferredValueDp: Float,
        minFullValueDp: Float
    ): CashflowPillSpec {
        val safeVal = if (amount.isFinite() && amount >= 0.0) amount else 0.0
        val wholeAmount = kotlin.math.round(safeVal).let { if (it == 0.0) 0.0 else it }
        val fullFormatted = prefixSign + safeFormatAmount(
            amount = wholeAmount,
            symbol = symbol,
            language = language,
            compact = false,
            wholeNumber = true
        )

        val prefLabelW = measureTextWidthDp(labelText, preferredLabelDp, isBold = false, density = density)
        val prefValueW = measureTextWidthDp(fullFormatted, preferredValueDp, isBold = true, density = density)
        if (prefLabelW + prefValueW <= innerRowWidthDp) {
            return CashflowPillSpec(labelText, preferredLabelDp, fullFormatted, preferredValueDp)
        }

        // Shrink Income / Expense label text size FIRST so the numeric amount remains full-sized and legible
        var lDp = preferredLabelDp - 0.5f
        while (lDp >= minLabelDp) {
            val lW = measureTextWidthDp(labelText, lDp, isBold = false, density = density)
            if (lW + prefValueW <= innerRowWidthDp) {
                return CashflowPillSpec(labelText, lDp, fullFormatted, preferredValueDp)
            }
            lDp -= 0.5f
        }

        // Only after label reaches minLabelDp, step down the numeric amount size gently
        val minLabelW = measureTextWidthDp(labelText, minLabelDp, isBold = false, density = density)
        var vDp = preferredValueDp - 0.5f
        while (vDp >= minFullValueDp) {
            val vW = measureTextWidthDp(fullFormatted, vDp, isBold = true, density = density)
            if (minLabelW + vW <= innerRowWidthDp) {
                return CashflowPillSpec(labelText, minLabelDp, fullFormatted, vDp)
            }
            vDp -= 0.5f
        }

        val compactFormatted = prefixSign + safeFormatAmount(
            amount = wholeAmount,
            symbol = symbol,
            language = language,
            compact = true,
            wholeNumber = true
        )
        var compactVDp = preferredValueDp
        while (compactVDp > 9.0f) {
            val cW = measureTextWidthDp(compactFormatted, compactVDp, isBold = true, density = density)
            if (minLabelW + cW <= innerRowWidthDp) {
                return CashflowPillSpec(labelText, minLabelDp, compactFormatted, compactVDp)
            }
            compactVDp -= 0.5f
        }
        return CashflowPillSpec(labelText, minLabelDp, compactFormatted, 9.0f)
    }

    private fun computeRightValueDp(
        text: String,
        effectiveWidthDp: Int,
        density: Float,
        typo: HomeTypographySpec
    ): Float {
        val maxAmountWidthDp = (effectiveWidthDp * 0.34f).coerceAtLeast(48f)
        var amountDp = typo.rowAmountPreferredDp
        while (amountDp > typo.rowAmountMinDp &&
            measureTextWidthDp(text, amountDp, isBold = true, density = density) > maxAmountWidthDp
        ) {
            amountDp -= 0.5f
        }
        return amountDp.coerceAtLeast(typo.rowAmountMinDp)
    }

    private fun bindTransactionRow(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        index: Int,
        slot: TxRowIds,
        tx: TransactionEntity,
        symbol: String,
        language: AppLanguage,
        hideBalance: Boolean,
        effectiveWidthDp: Int,
        density: Float,
        typo: HomeTypographySpec,
        isDark: Boolean = false
    ) {
        val isBn = language == AppLanguage.BANGLA
        val fallbackLabel = when (tx.type) {
            TransactionType.INCOME -> if (isBn) "আয়" else "Income"
            TransactionType.TRANSFER, TransactionType.CC_PAYMENT -> if (isBn) "ট্রান্সফার" else "Transfer"
            else -> if (isBn) "খরচ" else "Expense"
        }

        val displayTitle = tx.title.trim().ifBlank {
            tx.category.trim().ifBlank { fallbackLabel }
        }
        val categoryPart = tx.category.trim().ifBlank { fallbackLabel }
        val subCategoryPart = tx.subcategory.trim()
        val subtitle = when {
            !categoryPart.equals(displayTitle, ignoreCase = true) -> categoryPart
            subCategoryPart.isNotEmpty() && !subCategoryPart.equals(displayTitle, ignoreCase = true) -> subCategoryPart
            else -> fallbackLabel
        }
        val (dayText, weekdayText) = formatWidgetDayAndWeekday(tx.timestamp, language)

        val safeAmount = tx.amount.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        val useCompactAmount = effectiveWidthDp < 200 && safeAmount >= 100_000.0
        val formattedBase = safeFormatAmount(safeAmount, symbol, language, compact = useCompactAmount)

        val (amountColor, rawSignedAmount) = when (tx.type) {
            TransactionType.INCOME -> (if (isDark) COLOR_INCOME_DARK else COLOR_INCOME) to "+$formattedBase"
            TransactionType.TRANSFER, TransactionType.CC_PAYMENT ->
                (if (isDark) COLOR_TRANSFER_DARK else COLOR_TRANSFER) to formattedBase
            else -> (if (isDark) COLOR_EXPENSE_DARK else COLOR_EXPENSE) to "-$formattedBase"
        }
        val displayAmount = if (hideBalance) "${symbol}••••" else rawSignedAmount
        val amountDp = computeRightValueDp(displayAmount, effectiveWidthDp, density, typo)

        val dayColor = if (isDark) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
        val weekdayColor = if (isDark) Color.parseColor("#CBD5E1") else Color.parseColor("#475569")
        val verticalDividerRes = if (isDark) {
            R.drawable.ic_widget_vertical_dotted_divider_dark
        } else {
            R.drawable.ic_widget_vertical_dotted_divider
        }
        val dayTextDp = (typo.rowTitleDp * 1.03f).coerceIn(12.2f, 15.2f)
        val weekdayTextDp = (typo.rowSubtitleDp * 0.86f).coerceIn(8.8f, 10.6f)

        runCatching {
            views.setViewVisibility(slot.badgeId, View.GONE)
            views.setViewVisibility(slot.dateColId, View.VISIBLE)
            views.setViewVisibility(slot.verticalDividerId, View.VISIBLE)
            views.setImageViewResource(slot.verticalDividerId, verticalDividerRes)
        }
        views.setTextViewText(slot.dayId, boldText(dayText))
        views.setTextColor(slot.dayId, dayColor)
        views.setTextViewTextSize(slot.dayId, TypedValue.COMPLEX_UNIT_DIP, dayTextDp)
        views.setTextViewText(slot.weekdayId, weekdayText)
        views.setTextColor(slot.weekdayId, weekdayColor)
        views.setTextViewTextSize(slot.weekdayId, TypedValue.COMPLEX_UNIT_DIP, weekdayTextDp)

        views.setTextViewText(slot.titleId, displayTitle)
        views.setTextViewTextSize(slot.titleId, TypedValue.COMPLEX_UNIT_DIP, typo.rowTitleDp)
        views.setTextViewText(slot.subtitleId, subtitle)
        views.setTextViewTextSize(slot.subtitleId, TypedValue.COMPLEX_UNIT_DIP, typo.rowSubtitleDp)
        views.setTextViewText(slot.amountId, displayAmount)
        views.setTextColor(slot.amountId, amountColor)
        applyAutoSizedTextBox(
            views = views,
            viewId = slot.amountId,
            desiredTextDp = amountDp,
            density = density,
            lineHeightFactor = 1.26f,
            minBoxDp = 16f,
            minTextDp = typo.rowAmountMinDp
        )

        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_TX_BASE + index,
            widgetAction = FinanceWidgetContracts.ACTION_OPEN_TRANSACTION,
            transactionId = tx.id
        )?.let { views.setOnClickPendingIntent(slot.rowId, it) }
    }

    private fun bindBudgetRow(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        index: Int,
        slot: TxRowIds,
        item: WidgetBudgetItem,
        symbol: String,
        language: AppLanguage,
        hideBalance: Boolean,
        effectiveWidthDp: Int,
        density: Float,
        typo: HomeTypographySpec,
        isDark: Boolean = false
    ) {
        val isBn = language == AppLanguage.BANGLA
        val pct = if (item.limit > 0.0) ((item.spent / item.limit) * 100.0).roundToInt().coerceAtLeast(0) else 0
        val pctText = CurrencyFormatter.formatPercent(pct, language)
        val remaining = item.limit - item.spent
        val isOver = remaining < 0.0
        val isNear = !isOver && pct >= item.alertPercentage

        val badgeRes = when {
            isOver -> R.drawable.bg_widget_badge_expense
            isNear -> R.drawable.bg_widget_badge_amber
            else -> R.drawable.bg_widget_badge_indigo
        }
        val rightColor = when {
            isOver -> if (isDark) COLOR_EXPENSE_DARK else COLOR_EXPENSE
            isNear -> if (isDark) COLOR_AMBER_DARK else COLOR_AMBER
            else -> if (isDark) COLOR_INCOME_DARK else COLOR_INCOME
        }

        val subtitle = if (hideBalance) {
            if (isBn) "$pctText ব্যবহৃত" else "$pctText used"
        } else {
            val spentFmt = safeFormatAmount(item.spent, symbol, language, compact = true)
            val limitFmt = safeFormatAmount(item.limit, symbol, language, compact = true)
            "$spentFmt / $limitFmt • $pctText"
        }

        val rightText = if (hideBalance) {
            "${symbol}••••"
        } else if (isOver) {
            "-" + safeFormatAmount(abs(remaining), symbol, language, compact = true)
        } else {
            safeFormatAmount(remaining, symbol, language, compact = effectiveWidthDp < 220 || remaining >= 100_000.0)
        }
        val rightDp = computeRightValueDp(rightText, effectiveWidthDp, density, typo)

        runCatching {
            views.setViewVisibility(slot.dateColId, View.GONE)
            views.setViewVisibility(slot.verticalDividerId, View.GONE)
            views.setViewVisibility(slot.badgeId, View.VISIBLE)
            views.setInt(slot.badgeId, "setBackgroundResource", badgeRes)
            views.setImageViewResource(slot.iconId, R.drawable.ic_widget_budget)
        }
        views.setTextViewText(slot.titleId, item.title)
        views.setTextViewTextSize(slot.titleId, TypedValue.COMPLEX_UNIT_DIP, typo.rowTitleDp)
        views.setTextViewText(slot.subtitleId, subtitle)
        views.setTextViewTextSize(slot.subtitleId, TypedValue.COMPLEX_UNIT_DIP, typo.rowSubtitleDp)
        views.setTextViewText(slot.amountId, rightText)
        views.setTextColor(slot.amountId, rightColor)
        applyAutoSizedTextBox(
            views = views,
            viewId = slot.amountId,
            desiredTextDp = rightDp,
            density = density,
            lineHeightFactor = 1.26f,
            minBoxDp = 15f,
            minTextDp = typo.rowAmountMinDp
        )

        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_SECTION_ROW_BASE + index,
            widgetAction = FinanceWidgetContracts.ACTION_OPEN_BUDGETS
        )?.let { views.setOnClickPendingIntent(slot.rowId, it) }
    }

    private fun bindLoanRow(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        index: Int,
        slot: TxRowIds,
        item: WidgetLoanItem,
        symbol: String,
        language: AppLanguage,
        hideBalance: Boolean,
        effectiveWidthDp: Int,
        density: Float,
        typo: HomeTypographySpec,
        isDark: Boolean = false
    ) {
        val isBn = language == AppLanguage.BANGLA
        val isBorrowed = item.type == DebtType.BORROWED
        val typeText = if (isBorrowed) {
            if (isBn) "ধার নেওয়া" else "Borrowed"
        } else {
            if (isBn) "পাওনা" else "Lent"
        }
        val subtitle = if (item.dueLabel.isNotBlank()) {
            "$typeText • ${item.dueLabel}"
        } else {
            typeText
        }

        val badgeRes = if (isBorrowed) R.drawable.bg_widget_badge_expense else R.drawable.bg_widget_badge_income
        val iconRes = if (isBorrowed) R.drawable.ic_widget_expense else R.drawable.ic_widget_income
        val amountColor = if (isBorrowed) {
            if (isDark) COLOR_EXPENSE_DARK else COLOR_EXPENSE
        } else {
            if (isDark) COLOR_INCOME_DARK else COLOR_INCOME
        }

        val rightText = if (hideBalance) {
            "${symbol}••••"
        } else {
            safeFormatAmount(
                item.remaining,
                symbol,
                language,
                compact = effectiveWidthDp < 210 && item.remaining >= 100_000.0
            )
        }
        val rightDp = computeRightValueDp(rightText, effectiveWidthDp, density, typo)

        runCatching {
            views.setViewVisibility(slot.dateColId, View.GONE)
            views.setViewVisibility(slot.verticalDividerId, View.GONE)
            views.setViewVisibility(slot.badgeId, View.VISIBLE)
            views.setInt(slot.badgeId, "setBackgroundResource", badgeRes)
            views.setImageViewResource(slot.iconId, iconRes)
        }
        views.setTextViewText(slot.titleId, item.personName)
        views.setTextViewTextSize(slot.titleId, TypedValue.COMPLEX_UNIT_DIP, typo.rowTitleDp)
        views.setTextViewText(slot.subtitleId, subtitle)
        views.setTextViewTextSize(slot.subtitleId, TypedValue.COMPLEX_UNIT_DIP, typo.rowSubtitleDp)
        views.setTextViewText(slot.amountId, rightText)
        views.setTextColor(slot.amountId, amountColor)
        applyAutoSizedTextBox(
            views = views,
            viewId = slot.amountId,
            desiredTextDp = rightDp,
            density = density,
            lineHeightFactor = 1.26f,
            minBoxDp = 15f,
            minTextDp = typo.rowAmountMinDp
        )

        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_SECTION_ROW_BASE + index,
            widgetAction = FinanceWidgetContracts.ACTION_OPEN_DEBTS
        )?.let { views.setOnClickPendingIntent(slot.rowId, it) }
    }

    private fun bindBillRow(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        index: Int,
        slot: TxRowIds,
        item: WidgetBillItem,
        symbol: String,
        language: AppLanguage,
        hideBalance: Boolean,
        effectiveWidthDp: Int,
        density: Float,
        typo: HomeTypographySpec,
        isDark: Boolean = false
    ) {
        val badgeRes = if (item.isCreditCard) R.drawable.bg_widget_badge_amber else R.drawable.bg_widget_badge_expense
        val rightText = if (hideBalance) {
            "${symbol}••••"
        } else {
            safeFormatAmount(
                item.amount,
                symbol,
                language,
                compact = effectiveWidthDp < 210 && item.amount >= 100_000.0
            )
        }
        val rightDp = computeRightValueDp(rightText, effectiveWidthDp, density, typo)

        runCatching {
            views.setViewVisibility(slot.dateColId, View.GONE)
            views.setViewVisibility(slot.verticalDividerId, View.GONE)
            views.setViewVisibility(slot.badgeId, View.VISIBLE)
            views.setInt(slot.badgeId, "setBackgroundResource", badgeRes)
            views.setImageViewResource(slot.iconId, R.drawable.ic_widget_bill)
        }
        views.setTextViewText(slot.titleId, item.title)
        views.setTextViewTextSize(slot.titleId, TypedValue.COMPLEX_UNIT_DIP, typo.rowTitleDp)
        views.setTextViewText(slot.subtitleId, item.subtitle)
        views.setTextViewTextSize(slot.subtitleId, TypedValue.COMPLEX_UNIT_DIP, typo.rowSubtitleDp)
        views.setTextViewText(slot.amountId, rightText)
        views.setTextColor(slot.amountId, if (isDark) COLOR_EXPENSE_DARK else COLOR_EXPENSE)
        applyAutoSizedTextBox(
            views = views,
            viewId = slot.amountId,
            desiredTextDp = rightDp,
            density = density,
            lineHeightFactor = 1.26f,
            minBoxDp = 15f,
            minTextDp = typo.rowAmountMinDp
        )

        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_SECTION_ROW_BASE + index,
            widgetAction = FinanceWidgetContracts.ACTION_OPEN_BILLS
        )?.let { views.setOnClickPendingIntent(slot.rowId, it) }
    }

    private fun bindGoalRow(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        index: Int,
        slot: TxRowIds,
        item: WidgetGoalItem,
        symbol: String,
        language: AppLanguage,
        hideBalance: Boolean,
        effectiveWidthDp: Int,
        density: Float,
        typo: HomeTypographySpec,
        isDark: Boolean = false
    ) {
        val isBn = language == AppLanguage.BANGLA
        val pct = if (item.targetAmount > 0.0) {
            ((item.savedAmount / item.targetAmount) * 100.0).roundToInt().coerceIn(0, 100)
        } else {
            0
        }
        val pctText = CurrencyFormatter.formatPercent(pct, language)

        val subtitle = if (hideBalance) {
            if (item.isCompleted) {
                if (isBn) "সম্পন্ন" else "Completed"
            } else {
                if (isBn) "সঞ্চয় লক্ষ্য · $pctText" else "Goal progress · $pctText"
            }
        } else {
            val savedFmt = safeFormatAmount(item.savedAmount, symbol, language, compact = true)
            val targetFmt = safeFormatAmount(item.targetAmount, symbol, language, compact = true)
            "$savedFmt / $targetFmt"
        }

        val rightText = if (hideBalance) "${symbol}••••" else pctText
        val rightDp = computeRightValueDp(rightText, effectiveWidthDp, density, typo)

        runCatching {
            views.setViewVisibility(slot.dateColId, View.GONE)
            views.setViewVisibility(slot.verticalDividerId, View.GONE)
            views.setViewVisibility(slot.badgeId, View.VISIBLE)
            views.setInt(slot.badgeId, "setBackgroundResource", R.drawable.bg_widget_badge_income)
            views.setImageViewResource(slot.iconId, R.drawable.ic_widget_goal)
        }
        views.setTextViewText(slot.titleId, item.name)
        views.setTextViewTextSize(slot.titleId, TypedValue.COMPLEX_UNIT_DIP, typo.rowTitleDp)
        views.setTextViewText(slot.subtitleId, subtitle)
        views.setTextViewTextSize(slot.subtitleId, TypedValue.COMPLEX_UNIT_DIP, typo.rowSubtitleDp)
        views.setTextViewText(slot.amountId, rightText)
        views.setTextColor(slot.amountId, if (isDark) COLOR_INCOME_DARK else COLOR_INCOME)
        applyAutoSizedTextBox(
            views = views,
            viewId = slot.amountId,
            desiredTextDp = rightDp,
            density = density,
            lineHeightFactor = 1.26f,
            minBoxDp = 15f,
            minTextDp = typo.rowAmountMinDp
        )

        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_SECTION_ROW_BASE + index,
            widgetAction = FinanceWidgetContracts.ACTION_OPEN_SAVINGS_GOALS
        )?.let { views.setOnClickPendingIntent(slot.rowId, it) }
    }

    internal fun formatAndFitTodayExpensePill(
        todayExpense: Double,
        symbol: String,
        language: AppLanguage,
        hideBalance: Boolean,
        rowWidthDp: Float,
        density: Float,
        preferredDp: Float,
        minDp: Float,
        isCompactWidget: Boolean = false
    ): Pair<String, Float> {
        val isBn = language == AppLanguage.BANGLA
        val thisMonthReserveDp = if (isCompactWidget) {
            if (isBn) 40f else 62f
        } else {
            if (isBn) 46f else 68f
        }
        val pillHorizPadDp = if (isCompactWidget) 14f else 16f
        val availableTextWidthDp = (rowWidthDp - thisMonthReserveDp - pillHorizPadDp).coerceAtLeast(44f)

        val fullPrefix = if (isBn) "আজকের খরচ: " else "Today: "
        val shortPrefix = if (isBn) "আজ: " else "Today: "
        val useShortPrefix = isCompactWidget && isBn && rowWidthDp < 155f
        val prefix = if (useShortPrefix) shortPrefix else fullPrefix

        if (hideBalance) {
            val maskedText = "${prefix}${symbol}••••"
            val dp = fitTextForWidth(
                text = maskedText,
                availableWidthDp = availableTextWidthDp,
                density = density,
                preferredDp = preferredDp,
                minDp = minDp,
                isBold = true
            ).takeIf { it.isFinite() && it > 0f } ?: preferredDp
            return maskedText to dp
        }

        val fullVal = safeFormatAmount(todayExpense, symbol, language, compact = false, wholeNumber = true)
        val fullText = "$prefix$fullVal"
        val fullWidthAtMinDp = measureTextWidthDp(fullText, minDp, isBold = true, density = density)

        if (fullWidthAtMinDp <= availableTextWidthDp) {
            val dp = fitTextForWidth(
                text = fullText,
                availableWidthDp = availableTextWidthDp,
                density = density,
                preferredDp = preferredDp,
                minDp = minDp,
                isBold = true
            ).takeIf { it.isFinite() && it > 0f } ?: preferredDp
            return fullText to dp
        }

        val compactVal = safeFormatAmount(todayExpense, symbol, language, compact = true, wholeNumber = true)
        val compactPrefix = if (isBn && rowWidthDp < 165f) shortPrefix else prefix
        val compactText = "$compactPrefix$compactVal"
        val dp = fitTextForWidth(
            text = compactText,
            availableWidthDp = availableTextWidthDp,
            density = density,
            preferredDp = preferredDp,
            minDp = minDp,
            isBold = true
        ).takeIf { it.isFinite() && it > 0f } ?: minDp
        return compactText to dp
    }

    internal fun safeFormatAmount(
        amount: Double,
        symbol: String,
        language: AppLanguage,
        compact: Boolean,
        wholeNumber: Boolean = true
    ): String {
        val safeVal = if (amount.isFinite()) amount else 0.0
        val normalized = if (wholeNumber) {
            kotlin.math.round(safeVal).let { if (it == 0.0) 0.0 else it }
        } else {
            safeVal
        }
        return runCatching {
            if (compact) {
                CurrencyFormatter.formatCompact(normalized, symbol = symbol, language = language)
                    .replace(".0Cr", "Cr")
                    .replace(".0L", "L")
                    .replace(".0K", "K")
                    .replace(".০Cr", "Cr")
                    .replace(".০L", "L")
                    .replace(".০K", "K")
            } else {
                CurrencyFormatter.format(normalized, symbol = symbol, showSign = false, language = language)
            }
        }.getOrElse { "${symbol}0" }
    }

    private fun formatWidgetDayAndWeekday(timestamp: Long, language: AppLanguage): Pair<String, String> {
        val safeTimestamp = if (timestamp > 0L) timestamp else System.currentTimeMillis()
        return runCatching {
            val txCal = Calendar.getInstance().apply { timeInMillis = safeTimestamp }
            val rawDay = txCal.get(Calendar.DAY_OF_MONTH).toString()
            val dayLabel = if (language == AppLanguage.BANGLA) {
                CurrencyFormatter.convertToBanglaDigits(rawDay)
            } else {
                rawDay
            }
            val weekdayLabel = if (language == AppLanguage.BANGLA) {
                when (txCal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.SUNDAY -> "রবি"
                    Calendar.MONDAY -> "সোম"
                    Calendar.TUESDAY -> "মঙ্গল"
                    Calendar.WEDNESDAY -> "বুধ"
                    Calendar.THURSDAY -> "বৃহঃ"
                    Calendar.FRIDAY -> "শুক্র"
                    Calendar.SATURDAY -> "শনি"
                    else -> ""
                }
            } else {
                when (txCal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.SUNDAY -> "SUN"
                    Calendar.MONDAY -> "MON"
                    Calendar.TUESDAY -> "TUE"
                    Calendar.WEDNESDAY -> "WED"
                    Calendar.THURSDAY -> "THU"
                    Calendar.FRIDAY -> "FRI"
                    Calendar.SATURDAY -> "SAT"
                    else -> ""
                }
            }
            dayLabel to weekdayLabel
        }.getOrDefault("" to "")
    }
}

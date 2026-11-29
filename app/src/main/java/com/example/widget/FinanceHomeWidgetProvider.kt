package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.AppDatabase
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.DebtType
import com.example.data.model.ThemeColorOption
import com.example.data.model.TransactionType
import com.example.ui.screens.plan.calculateDebtRemaining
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
    val monthIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val currencySymbol: String = "৳",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeColor: ThemeColorOption = ThemeColorOption.ROYAL_INDIGO,
    val latestTransactions: List<TransactionEntity> = emptyList(),
    val budgetItems: List<WidgetBudgetItem> = emptyList(),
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

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == FinanceWidgetContracts.ACTION_TOGGLE_HIDE_BALANCE) {
            val appContext = context.applicationContext ?: context
            val pendingResult = goAsync()
            widgetScope.launch {
                try {
                    withTimeoutOrNull(8_000L) {
                        WidgetSettingsStore.toggleHideBalance(appContext)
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
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val appContext = context.applicationContext ?: context
        val pendingResult = goAsync()
        widgetScope.launch {
            try {
                withTimeoutOrNull(8_000L) {
                    val snapshot = FinanceWidgetDataLoader.loadSnapshot(appContext)
                    for (appWidgetId in appWidgetIds) {
                        runCatching {
                            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                            val views = FinanceWidgetRenderer.buildRemoteViews(
                                context = appContext,
                                appWidgetId = appWidgetId,
                                options = options,
                                snapshot = snapshot
                            )
                            appWidgetManager.updateAppWidget(appWidgetId, views)
                        }
                    }
                }
            } catch (_: Throwable) {
                // Never allow a broadcast exception to crash the launcher or app
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val appContext = context.applicationContext ?: context
        val pendingResult = goAsync()
        widgetScope.launch {
            try {
                withTimeoutOrNull(8_000L) {
                    val snapshot = FinanceWidgetDataLoader.loadSnapshot(appContext)
                    runCatching {
                        val views = FinanceWidgetRenderer.buildRemoteViews(
                            context = appContext,
                            appWidgetId = appWidgetId,
                            options = newOptions,
                            snapshot = snapshot
                        )
                        appWidgetManager.updateAppWidget(appWidgetId, views)
                    }
                }
            } catch (_: Throwable) {
                // Guard against launcher resize race conditions
            } finally {
                runCatching { pendingResult.finish() }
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

            val (refYear, refMonth) = runCatching {
                FinancialIntegrityValidator.resolveReferenceYearMonth(transactions, budgets)
            }.getOrElse {
                val cal = Calendar.getInstance()
                cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
            }

            var monthIncome = 0.0
            var monthExpense = 0.0
            transactions.forEach { tx ->
                val amount = tx.amount
                if (!amount.isFinite() || amount < 0.0) return@forEach
                if (selectedWallet != null && tx.accountId != selectedWallet.id) return@forEach
                if (FinancialIntegrityValidator.isInYearMonth(tx.timestamp, refYear, refMonth)) {
                    if (FinancialIntegrityValidator.isEligibleExpense(tx)) {
                        monthExpense += amount
                    } else if (FinancialIntegrityValidator.isEligibleIncome(tx)) {
                        monthIncome += amount
                    }
                }
            }

            val latestTransactions = transactions
                .let { list ->
                    if (selectedWallet != null) {
                        list.filter { it.accountId == selectedWallet.id || it.toAccountId == selectedWallet.id }
                    } else {
                        list
                    }
                }
                .sortedByDescending { it.timestamp }
                .take(5)

            // Budgets summary
            val refMonthKey = String.format(Locale.US, "%04d-%02d", refYear, refMonth + 1)
            val allMonthExpenses = transactions.filter { tx ->
                tx.amount.isFinite() && tx.amount >= 0.0 &&
                    FinancialIntegrityValidator.isInYearMonth(tx.timestamp, refYear, refMonth) &&
                    FinancialIntegrityValidator.isEligibleExpense(tx)
            }
            val validMonthBudgets = budgets.filter {
                (it.monthYear == refMonthKey || it.monthYear == "ALL") &&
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
            }.take(5)

            // Active Loans (Borrowed & Lent)
            val loanItems = debts
                .filter { !it.isSettled }
                .mapNotNull { debt ->
                    val remaining = runCatching { calculateDebtRemaining(debt) }.getOrDefault(debt.amount)
                    if (!remaining.isFinite() || remaining <= 0.0) return@mapNotNull null
                    val dueStr = debt.tentativeCloseDateStr.trim().ifBlank { debt.dueDate.trim() }
                    WidgetLoanItem(
                        id = debt.id,
                        personName = debt.personName.trim().ifBlank { if (isBn) "অজানা" else "Unknown" },
                        type = debt.type,
                        remaining = remaining,
                        dueLabel = dueStr
                    )
                }
                .take(5)

            // Upcoming Bills (Credit cards due + payable borrowed loans)
            val ccBills = accounts
                .filter { cc ->
                    !cc.isHidden &&
                        cc.type == AccountType.CREDIT_CARD &&
                        (cc.paymentDueDate.isNotBlank() || cc.balance < 0.0 || cc.minPayment > 0.0)
                }
                .mapNotNull { cc ->
                    val rawAmount = if (cc.balance < 0.0) abs(cc.balance) else cc.minPayment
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
                    val dueStr = debt.tentativeCloseDateStr.trim().ifBlank { debt.dueDate.trim() }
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
            val billItems = (ccBills + borrowedBills).take(5)

            // Savings Goals
            val goalItems = savingsGoals
                .sortedWith(compareBy<SavingsGoalEntity> { it.isCompleted }.thenByDescending { it.createdAt })
                .take(5)
                .map { goal ->
                    WidgetGoalItem(
                        id = goal.id,
                        name = goal.name.trim().ifBlank { if (isBn) "সঞ্চয় লক্ষ্য" else "Savings Goal" },
                        savedAmount = goal.savedAmount.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                        targetAmount = goal.targetAmount.takeIf { it.isFinite() && it > 0.0 } ?: 1.0,
                        isCompleted = goal.isCompleted
                    )
                }

            FinanceWidgetSnapshot(
                totalBalance = displayBalance,
                selectedWalletName = selectedWalletName,
                hideBalance = widgetSettings.hideBalance,
                expandedSection = widgetSettings.expandedSection,
                monthIncome = monthIncome.takeIf { it.isFinite() } ?: 0.0,
                monthExpense = monthExpense.takeIf { it.isFinite() } ?: 0.0,
                currencySymbol = currencySymbol,
                language = language,
                themeColor = themeColor,
                latestTransactions = latestTransactions,
                budgetItems = budgetItems,
                loanItems = loanItems,
                billItems = billItems,
                goalItems = goalItems
            )
        } catch (_: Throwable) {
            FinanceWidgetSnapshot()
        }
    }
}

internal object FinanceWidgetRenderer {

    private data class TxRowIds(
        val rowId: Int,
        val badgeId: Int,
        val iconId: Int,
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

    private val txRowSlots = listOf(
        TxRowIds(
            rowId = R.id.widget_tx_row_1,
            badgeId = R.id.widget_tx_badge_1,
            iconId = R.id.widget_tx_icon_1,
            titleId = R.id.widget_tx_title_1,
            subtitleId = R.id.widget_tx_subtitle_1,
            amountId = R.id.widget_tx_amount_1,
            dividerId = R.id.widget_tx_div_1
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_2,
            badgeId = R.id.widget_tx_badge_2,
            iconId = R.id.widget_tx_icon_2,
            titleId = R.id.widget_tx_title_2,
            subtitleId = R.id.widget_tx_subtitle_2,
            amountId = R.id.widget_tx_amount_2,
            dividerId = R.id.widget_tx_div_2
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_3,
            badgeId = R.id.widget_tx_badge_3,
            iconId = R.id.widget_tx_icon_3,
            titleId = R.id.widget_tx_title_3,
            subtitleId = R.id.widget_tx_subtitle_3,
            amountId = R.id.widget_tx_amount_3,
            dividerId = R.id.widget_tx_div_3
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_4,
            badgeId = R.id.widget_tx_badge_4,
            iconId = R.id.widget_tx_icon_4,
            titleId = R.id.widget_tx_title_4,
            subtitleId = R.id.widget_tx_subtitle_4,
            amountId = R.id.widget_tx_amount_4,
            dividerId = R.id.widget_tx_div_4
        ),
        TxRowIds(
            rowId = R.id.widget_tx_row_5,
            badgeId = R.id.widget_tx_badge_5,
            iconId = R.id.widget_tx_icon_5,
            titleId = R.id.widget_tx_title_5,
            subtitleId = R.id.widget_tx_subtitle_5,
            amountId = R.id.widget_tx_amount_5,
            dividerId = null
        )
    )

    private val COLOR_EXPENSE = Color.parseColor("#DC2626")
    private val COLOR_INCOME = Color.parseColor("#059669")
    private val COLOR_TRANSFER = Color.parseColor("#2563EB")
    private val COLOR_AMBER = Color.parseColor("#D97706")
    private val COLOR_INDIGO = Color.parseColor("#4F46E5")

    fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        options: Bundle?,
        snapshot: FinanceWidgetSnapshot
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_finance_home)
        val isBn = snapshot.language == AppLanguage.BANGLA
        val symbol = snapshot.currencySymbol.ifBlank { "৳" }

        val minWidthDp = runCatching {
            options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        }.getOrDefault(0)
        val minHeightDp = runCatching {
            options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        }.getOrDefault(0)
        val effectiveWidthDp = if (minWidthDp > 0) minWidthDp else 280
        val effectiveHeightDp = if (minHeightDp > 0) minHeightDp else 136

        val fontScale = runCatching {
            context.resources.configuration.fontScale
        }.getOrDefault(1f).coerceIn(1.0f, 1.5f)
        val density = runCatching {
            context.resources.displayMetrics.density
        }.getOrDefault(1f).coerceAtLeast(1f)

        val isNarrow = effectiveWidthDp < 235
        val isUltraNarrow = effectiveWidthDp < 185

        // Compute conservative row capacity accounting for system fontScale so rows are never sliced mid-line
        val estimatedHeroDp = 76f + 54f * fontScale
        val txHeaderChromeDp = 24f + 18f * fontScale
        val rowHeightDp = 10f + maxOf(28f, 23f * fontScale)
        val remainingForRowsDp = effectiveHeightDp - estimatedHeroDp - txHeaderChromeDp - 10f
        val maxRows = if (remainingForRowsDp < rowHeightDp) {
            0
        } else {
            (remainingForRowsDp / rowHeightDp).toInt().coerceIn(0, 5)
        }

        // 1. Unified Bento Box Container & Theme Sync
        val themeVisual = resolveThemeVisual(snapshot.themeColor)
        val isExpanded = maxRows > 0
        runCatching {
            if (isExpanded) {
                views.setInt(R.id.widget_root_container, "setBackgroundResource", R.drawable.bg_widget_bento_shell)
                views.setInt(R.id.widget_hero_card, "setBackgroundResource", themeVisual.heroExpandedTopBgRes)
            } else {
                views.setInt(R.id.widget_root_container, "setBackgroundResource", android.R.color.transparent)
                views.setInt(R.id.widget_hero_card, "setBackgroundResource", themeVisual.heroCompactBgRes)
            }
            views.setTextColor(R.id.widget_see_all_button, themeVisual.accentColor)
        }

        // 2. Crisp Compact Hero Padding & Width-Adaptive Typography
        val padStartDp = if (isUltraNarrow) 14 else if (isNarrow) 17 else 20
        val padEndDp = if (isUltraNarrow) 14 else if (isNarrow) 16 else 18
        val padVertDp = if (isUltraNarrow) 10 else 12
        runCatching {
            views.setViewPadding(
                R.id.widget_hero_content,
                (padStartDp * density).toInt(),
                (padVertDp * density).toInt(),
                (padEndDp * density).toInt(),
                (padVertDp * density).toInt()
            )
        }

        val balanceLabelText = if (!snapshot.selectedWalletName.isNullOrBlank()) {
            val clean = snapshot.selectedWalletName.trim()
            if (isBn) clean else clean.uppercase(Locale.US)
        } else {
            if (isBn) "মোট ব্যালেন্স" else "TOTAL BALANCE"
        }
        val labelSp = if (isUltraNarrow) 9f else 10f
        val maxLabelWidthDp = (effectiveWidthDp - padStartDp - padEndDp - 38 - 27 - 6).coerceAtLeast(44)
        val maxLabelWidthPx = (maxLabelWidthDp * density).toInt().coerceAtLeast(1)

        views.setTextViewText(R.id.widget_total_balance_label, balanceLabelText)
        views.setTextViewTextSize(
            R.id.widget_total_balance_label,
            TypedValue.COMPLEX_UNIT_SP,
            labelSp
        )
        runCatching {
            views.setInt(R.id.widget_total_balance_label, "setMaxWidth", maxLabelWidthPx)
        }

        runCatching {
            views.setImageViewResource(
                R.id.widget_hero_eye_icon,
                if (snapshot.hideBalance) R.drawable.ic_widget_visibility_off else R.drawable.ic_widget_visibility
            )
        }

        val preferredBalanceSp = when {
            isUltraNarrow -> 19.5f
            isNarrow -> 22f
            else -> 24f
        }
        val availableBalanceWidthDp = (effectiveWidthDp - padStartDp - padEndDp - 6).coerceAtLeast(88)
        val (balanceText, balanceSp) = if (snapshot.hideBalance) {
            "${symbol}••••••" to preferredBalanceSp
        } else {
            fitAmountForWidth(
                amount = snapshot.totalBalance,
                symbol = symbol,
                language = snapshot.language,
                suffix = "",
                availableWidthDp = availableBalanceWidthDp.toFloat(),
                fontScale = fontScale,
                preferredSp = preferredBalanceSp,
                minFullSp = 12f
            )
        }
        views.setTextViewText(R.id.widget_total_balance_value, balanceText)
        views.setTextViewTextSize(R.id.widget_total_balance_value, TypedValue.COMPLEX_UNIT_SP, balanceSp)

        views.setTextViewText(
            R.id.widget_this_month_label,
            if (isBn) "এই মাস" else "THIS MONTH"
        )
        views.setTextViewTextSize(
            R.id.widget_this_month_label,
            TypedValue.COMPLEX_UNIT_SP,
            if (isUltraNarrow) 8.5f else 9f
        )
        views.setViewVisibility(R.id.widget_this_month_label, View.VISIBLE)

        val pillRowWidthDp = (effectiveWidthDp - padStartDp - padEndDp).coerceAtLeast(96)
        val singlePillInnerWidthDp = ((pillRowWidthDp - 8f) / 2f - 33f).coerceAtLeast(48f)
        val fullIncomeLabel = if (isBn) "আয়" else "Income"
        val fullExpenseLabel = if (isBn) "ব্যয়" else "Expense"
        val shortIncomeLabel = if (isBn) "আয়" else "In"
        val shortExpenseLabel = if (isBn) "ব্যয়" else "Out"
        val pillLabelSp = if (isUltraNarrow) 9f else if (isNarrow) 9.5f else 10f
        val preferredPillSp = if (isUltraNarrow) 9.5f else if (isNarrow) 10.5f else 11f

        val (inLabel, inValueText, inValueSp) = if (snapshot.hideBalance) {
            Triple(fullIncomeLabel, "${symbol}••••", preferredPillSp)
        } else {
            fitCashflowRow(
                prefixSign = "+",
                amount = snapshot.monthIncome,
                symbol = symbol,
                language = snapshot.language,
                fullLabel = fullIncomeLabel,
                shortLabel = shortIncomeLabel,
                innerRowWidthDp = singlePillInnerWidthDp,
                fontScale = fontScale,
                labelSp = pillLabelSp,
                preferredValueSp = preferredPillSp
            )
        }
        val (outLabel, outValueText, outValueSp) = if (snapshot.hideBalance) {
            Triple(fullExpenseLabel, "${symbol}••••", preferredPillSp)
        } else {
            fitCashflowRow(
                prefixSign = "-",
                amount = snapshot.monthExpense,
                symbol = symbol,
                language = snapshot.language,
                fullLabel = fullExpenseLabel,
                shortLabel = shortExpenseLabel,
                innerRowWidthDp = singlePillInnerWidthDp,
                fontScale = fontScale,
                labelSp = pillLabelSp,
                preferredValueSp = preferredPillSp
            )
        }
        val uniformPillSp = minOf(inValueSp, outValueSp)
        views.setTextViewText(R.id.widget_month_in_label, inLabel)
        views.setTextViewTextSize(R.id.widget_month_in_label, TypedValue.COMPLEX_UNIT_SP, pillLabelSp)
        views.setTextViewText(R.id.widget_month_in_value, inValueText)
        views.setTextViewTextSize(R.id.widget_month_in_value, TypedValue.COMPLEX_UNIT_SP, uniformPillSp)

        views.setTextViewText(R.id.widget_month_out_label, outLabel)
        views.setTextViewTextSize(R.id.widget_month_out_label, TypedValue.COMPLEX_UNIT_SP, pillLabelSp)
        views.setTextViewText(R.id.widget_month_out_value, outValueText)
        views.setTextViewTextSize(R.id.widget_month_out_value, TypedValue.COMPLEX_UNIT_SP, uniformPillSp)

        // 3. Selectable Lower Section Inside Unified Bento Box
        val (sectionTitle, emptyStateText, seeAllAction) = when (snapshot.expandedSection) {
            WidgetExpandedSection.LATEST_TRANSACTIONS -> Triple(
                if (isBn) "সাম্প্রতিক লেনদেন" else "Latest Transactions",
                if (isBn) "কোনো লেনদেন নেই। নতুন লেনদেন যোগ করতে + ট্যাপ করুন।" else "No transactions yet. Tap + to add one.",
                FinanceWidgetContracts.ACTION_SEE_ALL
            )
            WidgetExpandedSection.BUDGET -> Triple(
                if (isBn) "বাজেট" else "Budgets",
                if (isBn) "এই মাসের জন্য কোনো বাজেট সেট করা নেই।" else "No budgets set for this month.",
                FinanceWidgetContracts.ACTION_OPEN_BUDGETS
            )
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
        views.setTextViewText(R.id.widget_see_all_button, if (isBn) "সব দেখুন" else "See all")
        views.setTextViewText(R.id.widget_tx_empty_state, emptyStateText)

        if (!isExpanded) {
            views.setViewVisibility(R.id.widget_transactions_section, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_transactions_section, View.VISIBLE)
            when (snapshot.expandedSection) {
                WidgetExpandedSection.LATEST_TRANSACTIONS -> {
                    val items = snapshot.latestTransactions.take(maxRows)
                    renderRows(views, items.size) { index, slot ->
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
                            effectiveWidthDp = effectiveWidthDp,
                            fontScale = fontScale
                        )
                    }
                }
                WidgetExpandedSection.BUDGET -> {
                    val items = snapshot.budgetItems.take(maxRows)
                    renderRows(views, items.size) { index, slot ->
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
                            effectiveWidthDp = effectiveWidthDp,
                            fontScale = fontScale
                        )
                    }
                }
                WidgetExpandedSection.LOAN -> {
                    val items = snapshot.loanItems.take(maxRows)
                    renderRows(views, items.size) { index, slot ->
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
                            effectiveWidthDp = effectiveWidthDp,
                            fontScale = fontScale
                        )
                    }
                }
                WidgetExpandedSection.BILLS -> {
                    val items = snapshot.billItems.take(maxRows)
                    renderRows(views, items.size) { index, slot ->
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
                            effectiveWidthDp = effectiveWidthDp,
                            fontScale = fontScale
                        )
                    }
                }
                WidgetExpandedSection.SAVINGS_GOALS -> {
                    val items = snapshot.goalItems.take(maxRows)
                    renderRows(views, items.size) { index, slot ->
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
                            effectiveWidthDp = effectiveWidthDp,
                            fontScale = fontScale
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
                    views.setViewVisibility(slot.rowId, View.VISIBLE)
                    val showDivider = index < itemCount - 1
                    slot.dividerId?.let {
                        views.setViewVisibility(it, if (showDivider) View.VISIBLE else View.GONE)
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
        }
    }

    /**
     * Scales text size smoothly (factoring system fontScale) so full currency amounts stay
     * legible without right-edge clipping, falling back to compact notation only if needed.
     */
    internal fun fitAmountForWidth(
        amount: Double,
        symbol: String,
        language: AppLanguage,
        suffix: String,
        availableWidthDp: Float,
        fontScale: Float,
        preferredSp: Float,
        minFullSp: Float
    ): Pair<String, Float> {
        val effectiveAvailDp = (availableWidthDp / fontScale).coerceAtLeast(32f)
        val charWidthFactor = 0.62f

        val fullText = safeFormatAmount(amount, symbol, language, compact = false) + suffix
        if ((fullText.length * minFullSp * charWidthFactor) <= effectiveAvailDp) {
            var sp = preferredSp
            while (sp > minFullSp && (fullText.length * sp * charWidthFactor) > effectiveAvailDp) {
                sp -= 0.75f
            }
            return fullText to sp.coerceAtLeast(minFullSp)
        }

        val compactText = safeFormatAmount(amount, symbol, language, compact = true) + suffix
        var sp = preferredSp.coerceAtMost(18f)
        val absoluteFloorSp = (minFullSp - 0.5f).coerceAtLeast(7.5f)
        while (sp > absoluteFloorSp && (compactText.length * sp * charWidthFactor) > effectiveAvailDp) {
            sp -= 0.5f
        }
        return compactText to sp.coerceAtLeast(absoluteFloorSp)
    }

    internal fun fitCashflowRow(
        prefixSign: String,
        amount: Double,
        symbol: String,
        language: AppLanguage,
        fullLabel: String,
        shortLabel: String,
        innerRowWidthDp: Float,
        fontScale: Float,
        labelSp: Float,
        preferredValueSp: Float
    ): Triple<String, String, Float> {
        val safeVal = if (amount.isFinite() && amount >= 0.0) amount else 0.0
        val effectiveRowWidthDp = (innerRowWidthDp / fontScale).coerceAtLeast(52f)
        val charWidthFactor = 0.62f

        val fullFormatted = prefixSign + safeFormatAmount(
            amount = safeVal,
            symbol = symbol,
            language = language,
            compact = false
        )

        val fullLabelWidth = fullLabel.length * labelSp * 0.56f + 6f
        val availWithFullLabel = (effectiveRowWidthDp - fullLabelWidth).coerceAtLeast(28f)
        if (fullFormatted.length * 8.5f * charWidthFactor <= availWithFullLabel) {
            var sp = preferredValueSp
            while (sp > 8.5f && (fullFormatted.length * sp * charWidthFactor) > availWithFullLabel) {
                sp -= 0.5f
            }
            return Triple(fullLabel, fullFormatted, sp.coerceAtLeast(8.5f))
        }

        val shortLabelWidth = shortLabel.length * labelSp * 0.56f + 6f
        val availWithShortLabel = (effectiveRowWidthDp - shortLabelWidth).coerceAtLeast(34f)
        if (fullFormatted.length * 8.2f * charWidthFactor <= availWithShortLabel) {
            var sp = preferredValueSp
            while (sp > 8.2f && (fullFormatted.length * sp * charWidthFactor) > availWithShortLabel) {
                sp -= 0.5f
            }
            return Triple(shortLabel, fullFormatted, sp.coerceAtLeast(8.2f))
        }

        val compactFormatted = prefixSign + safeFormatAmount(
            amount = safeVal,
            symbol = symbol,
            language = language,
            compact = true
        )
        var sp = preferredValueSp
        while (sp > 8.0f && (compactFormatted.length * sp * charWidthFactor) > availWithFullLabel) {
            sp -= 0.5f
        }
        return Triple(fullLabel, compactFormatted, sp.coerceAtLeast(8.0f))
    }

    private fun computeRightValueSp(
        text: String,
        effectiveWidthDp: Int,
        fontScale: Float
    ): Float {
        val maxAmountWidthDp = (effectiveWidthDp * 0.34f / fontScale).coerceAtLeast(48f)
        var amountSp = 11.0f
        while (amountSp > 9.0f && (text.length * amountSp * 0.62f) > maxAmountWidthDp) {
            amountSp -= 0.5f
        }
        return amountSp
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
        fontScale: Float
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
        val datePart = formatShortWidgetDate(tx.timestamp, language)
        val subtitle = if (categoryPart.equals(displayTitle, ignoreCase = true)) {
            datePart
        } else if (datePart.isNotEmpty()) {
            "$categoryPart • $datePart"
        } else {
            categoryPart
        }

        val safeAmount = tx.amount.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        val useCompactAmount = effectiveWidthDp < 200 && safeAmount >= 100_000.0
        val formattedBase = safeFormatAmount(safeAmount, symbol, language, compact = useCompactAmount)

        val (badgeRes, iconRes, amountColor, rawSignedAmount) = when (tx.type) {
            TransactionType.INCOME -> Quad(
                R.drawable.bg_widget_badge_income,
                R.drawable.ic_widget_income,
                COLOR_INCOME,
                "+$formattedBase"
            )
            TransactionType.TRANSFER, TransactionType.CC_PAYMENT -> Quad(
                R.drawable.bg_widget_badge_transfer,
                R.drawable.ic_widget_transfer,
                COLOR_TRANSFER,
                formattedBase
            )
            else -> Quad(
                R.drawable.bg_widget_badge_expense,
                R.drawable.ic_widget_expense,
                COLOR_EXPENSE,
                "-$formattedBase"
            )
        }
        val displayAmount = if (hideBalance) "${symbol}••••" else rawSignedAmount
        val amountSp = computeRightValueSp(displayAmount, effectiveWidthDp, fontScale)

        runCatching {
            views.setInt(slot.badgeId, "setBackgroundResource", badgeRes)
            views.setImageViewResource(slot.iconId, iconRes)
        }
        views.setTextViewText(slot.titleId, displayTitle)
        views.setTextViewText(slot.subtitleId, subtitle)
        views.setTextViewText(slot.amountId, displayAmount)
        views.setTextColor(slot.amountId, amountColor)
        views.setTextViewTextSize(slot.amountId, TypedValue.COMPLEX_UNIT_SP, amountSp)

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
        fontScale: Float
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
            isOver -> COLOR_EXPENSE
            isNear -> COLOR_AMBER
            else -> COLOR_INCOME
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
        val rightSp = computeRightValueSp(rightText, effectiveWidthDp, fontScale)

        runCatching {
            views.setInt(slot.badgeId, "setBackgroundResource", badgeRes)
            views.setImageViewResource(slot.iconId, R.drawable.ic_widget_budget)
        }
        views.setTextViewText(slot.titleId, item.title)
        views.setTextViewText(slot.subtitleId, subtitle)
        views.setTextViewText(slot.amountId, rightText)
        views.setTextColor(slot.amountId, rightColor)
        views.setTextViewTextSize(slot.amountId, TypedValue.COMPLEX_UNIT_SP, rightSp)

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
        fontScale: Float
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
        val amountColor = if (isBorrowed) COLOR_EXPENSE else COLOR_INCOME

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
        val rightSp = computeRightValueSp(rightText, effectiveWidthDp, fontScale)

        runCatching {
            views.setInt(slot.badgeId, "setBackgroundResource", badgeRes)
            views.setImageViewResource(slot.iconId, iconRes)
        }
        views.setTextViewText(slot.titleId, item.personName)
        views.setTextViewText(slot.subtitleId, subtitle)
        views.setTextViewText(slot.amountId, rightText)
        views.setTextColor(slot.amountId, amountColor)
        views.setTextViewTextSize(slot.amountId, TypedValue.COMPLEX_UNIT_SP, rightSp)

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
        fontScale: Float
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
        val rightSp = computeRightValueSp(rightText, effectiveWidthDp, fontScale)

        runCatching {
            views.setInt(slot.badgeId, "setBackgroundResource", badgeRes)
            views.setImageViewResource(slot.iconId, R.drawable.ic_widget_bill)
        }
        views.setTextViewText(slot.titleId, item.title)
        views.setTextViewText(slot.subtitleId, item.subtitle)
        views.setTextViewText(slot.amountId, rightText)
        views.setTextColor(slot.amountId, COLOR_EXPENSE)
        views.setTextViewTextSize(slot.amountId, TypedValue.COMPLEX_UNIT_SP, rightSp)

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
        fontScale: Float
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
        val rightSp = computeRightValueSp(rightText, effectiveWidthDp, fontScale)

        runCatching {
            views.setInt(slot.badgeId, "setBackgroundResource", R.drawable.bg_widget_badge_income)
            views.setImageViewResource(slot.iconId, R.drawable.ic_widget_goal)
        }
        views.setTextViewText(slot.titleId, item.name)
        views.setTextViewText(slot.subtitleId, subtitle)
        views.setTextViewText(slot.amountId, rightText)
        views.setTextColor(slot.amountId, COLOR_INCOME)
        views.setTextViewTextSize(slot.amountId, TypedValue.COMPLEX_UNIT_SP, rightSp)

        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_SECTION_ROW_BASE + index,
            widgetAction = FinanceWidgetContracts.ACTION_OPEN_SAVINGS_GOALS
        )?.let { views.setOnClickPendingIntent(slot.rowId, it) }
    }

    internal fun safeFormatAmount(
        amount: Double,
        symbol: String,
        language: AppLanguage,
        compact: Boolean
    ): String {
        val safeVal = if (amount.isFinite()) amount else 0.0
        return runCatching {
            if (compact) {
                CurrencyFormatter.formatCompact(safeVal, symbol = symbol, language = language)
            } else {
                CurrencyFormatter.format(safeVal, symbol = symbol, showSign = false, language = language)
            }
        }.getOrElse { "${symbol}0" }
    }

    private fun formatShortWidgetDate(timestamp: Long, language: AppLanguage): String {
        if (timestamp <= 0L) return ""
        return runCatching {
            val now = Calendar.getInstance()
            val txCal = Calendar.getInstance().apply { timeInMillis = timestamp }
            val sameYear = now.get(Calendar.YEAR) == txCal.get(Calendar.YEAR)
            val dayDiff = now.get(Calendar.DAY_OF_YEAR) - txCal.get(Calendar.DAY_OF_YEAR)

            when {
                sameYear && dayDiff == 0 -> if (language == AppLanguage.BANGLA) "আজ" else "Today"
                sameYear && dayDiff == 1 -> if (language == AppLanguage.BANGLA) "গতকাল" else "Yesterday"
                else -> {
                    val formatted = SimpleDateFormat("dd MMM", Locale.US).format(Date(timestamp))
                    if (language == AppLanguage.BANGLA) {
                        DateFormatter.localizeText(formatted, language)
                    } else {
                        formatted
                    }
                }
            }
        }.getOrDefault("")
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}

package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import com.example.R
import com.example.data.model.AppLanguage
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Compact 2×2 Android home-screen finance widget displaying total or selected-wallet BALANCE,
 * an inline eye visibility toggle beside the balance title, a top-right `+` quick-add button,
 * and THIS MONTH's Income & Expense pills with Settings-synced theme gradient.
 */
class FinanceCompactWidgetProvider : AppWidgetProvider() {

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
                            val views = FinanceCompactWidgetRenderer.buildRemoteViews(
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
                // Guard against launcher or database exceptions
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
                        val views = FinanceCompactWidgetRenderer.buildRemoteViews(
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

internal object FinanceCompactWidgetRenderer {

    fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        options: Bundle?,
        snapshot: FinanceWidgetSnapshot
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_compact_finance)
        val isBn = snapshot.language == AppLanguage.BANGLA
        val symbol = snapshot.currencySymbol.ifBlank { "৳" }

        val minWidthDp = runCatching {
            options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        }.getOrDefault(0)
        val minHeightDp = runCatching {
            options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        }.getOrDefault(0)

        val effectiveWidthDp = if (minWidthDp > 0) minWidthDp else 148
        val effectiveHeightDp = if (minHeightDp > 0) minHeightDp else 148

        val fontScale = runCatching {
            context.resources.configuration.fontScale
        }.getOrDefault(1f).coerceIn(1.0f, 1.5f)
        val density = runCatching {
            context.resources.displayMetrics.density
        }.getOrDefault(1f).coerceAtLeast(1f)

        val isTightHeight = effectiveHeightDp < 130
        val isTallHeight = effectiveHeightDp >= 158
        val isTightWidth = effectiveWidthDp < 132

        // 1. Dynamic Settings Theme Color Sync
        val themeVisual = FinanceWidgetRenderer.resolveThemeVisual(snapshot.themeColor)
        runCatching {
            views.setInt(R.id.widget_compact_root, "setBackgroundResource", themeVisual.heroCompactBgRes)
        }

        // 2. Height-aware padding & pill breathing room so vertical space distributes evenly
        val padHorizDp = if (isTightWidth) 11 else 13
        val padVertDp = when {
            isTightHeight -> 8f
            isTallHeight -> 12f
            else -> 10f
        }
        val pillPadHorizDp = if (isTightWidth) 7 else 8
        val pillPadVertDp = when {
            isTightHeight -> 3.5f
            isTallHeight -> 5.5f
            else -> 4.5f
        }
        runCatching {
            views.setViewPadding(
                R.id.widget_compact_content,
                (padHorizDp * density).toInt(),
                (padVertDp * density).toInt(),
                (padHorizDp * density).toInt(),
                (padVertDp * density).toInt()
            )
            views.setViewPadding(
                R.id.widget_compact_income_row,
                (pillPadHorizDp * density).toInt(),
                (pillPadVertDp * density).toInt(),
                (pillPadHorizDp * density).toInt(),
                (pillPadVertDp * density).toInt()
            )
            views.setViewPadding(
                R.id.widget_compact_expense_row,
                (pillPadHorizDp * density).toInt(),
                (pillPadVertDp * density).toInt(),
                (pillPadHorizDp * density).toInt(),
                (pillPadVertDp * density).toInt()
            )
        }

        // 3. Upper Section: BALANCE / Wallet Label + Eye Toggle + Prominent Balance Value
        val balanceLabelText = if (!snapshot.selectedWalletName.isNullOrBlank()) {
            val clean = snapshot.selectedWalletName.trim()
            if (isBn) clean else clean.uppercase(Locale.US)
        } else {
            if (isBn) "ব্যালেন্স" else "BALANCE"
        }
        val headerLabelSp = if (isTightHeight) 9f else 9.5f
        val maxLabelWidthDp = (effectiveWidthDp - padHorizDp * 2 - 34 - 26 - 4).coerceAtLeast(28)
        val maxLabelWidthPx = (maxLabelWidthDp * density).toInt().coerceAtLeast(1)

        views.setTextViewText(R.id.widget_compact_balance_label, balanceLabelText)
        views.setTextViewTextSize(
            R.id.widget_compact_balance_label,
            TypedValue.COMPLEX_UNIT_SP,
            headerLabelSp
        )
        runCatching {
            views.setInt(R.id.widget_compact_balance_label, "setMaxWidth", maxLabelWidthPx)
        }

        runCatching {
            views.setImageViewResource(
                R.id.widget_compact_eye_icon,
                if (snapshot.hideBalance) R.drawable.ic_widget_visibility_off else R.drawable.ic_widget_visibility
            )
        }

        val preferredBalanceSp = when {
            isTightHeight || isTightWidth -> 18.5f
            effectiveWidthDp >= 165 -> 23f
            else -> 21.5f
        }
        val balanceAvailWidthDp = (effectiveWidthDp - padHorizDp * 2 - 4).coerceAtLeast(78).toFloat()
        val (balanceText, balanceSp) = if (snapshot.hideBalance) {
            "${symbol}••••••" to preferredBalanceSp
        } else {
            FinanceWidgetRenderer.fitAmountForWidth(
                amount = snapshot.totalBalance,
                symbol = symbol,
                language = snapshot.language,
                suffix = "",
                availableWidthDp = balanceAvailWidthDp,
                fontScale = fontScale,
                preferredSp = preferredBalanceSp,
                minFullSp = 11.5f
            )
        }
        views.setTextViewText(R.id.widget_compact_balance_value, balanceText)
        views.setTextViewTextSize(R.id.widget_compact_balance_value, TypedValue.COMPLEX_UNIT_SP, balanceSp)

        // 4. Lower Section: THIS MONTH + Income & Expense Pills
        views.setTextViewText(
            R.id.widget_compact_this_month_label,
            if (isBn) "এই মাস" else "THIS MONTH"
        )
        views.setTextViewTextSize(
            R.id.widget_compact_this_month_label,
            TypedValue.COMPLEX_UNIT_SP,
            if (isTightHeight) 8f else 8.5f
        )

        val fullIncomeLabel = if (isBn) "আয়" else "Income"
        val fullExpenseLabel = if (isBn) "ব্যয়" else "Expense"
        val shortIncomeLabel = if (isBn) "আয়" else "In"
        val shortExpenseLabel = if (isBn) "ব্যয়" else "Out"

        val innerRowWidthDp = (effectiveWidthDp - padHorizDp * 2 - pillPadHorizDp * 2 - 14).coerceAtLeast(62).toFloat()
        val labelSp = if (isTightHeight || isTightWidth) 9.5f else 10f
        val preferredPillSp = if (isTightHeight) 10f else 11f

        val (incomeLabel, incomeValueText, incomeValueSp) = if (snapshot.hideBalance) {
            Triple(fullIncomeLabel, "${symbol}••••", preferredPillSp)
        } else {
            FinanceWidgetRenderer.fitCashflowRow(
                prefixSign = "+",
                amount = snapshot.monthIncome,
                symbol = symbol,
                language = snapshot.language,
                fullLabel = fullIncomeLabel,
                shortLabel = shortIncomeLabel,
                innerRowWidthDp = innerRowWidthDp,
                fontScale = fontScale,
                labelSp = labelSp,
                preferredValueSp = preferredPillSp
            )
        }
        val (expenseLabel, expenseValueText, expenseValueSp) = if (snapshot.hideBalance) {
            Triple(fullExpenseLabel, "${symbol}••••", preferredPillSp)
        } else {
            FinanceWidgetRenderer.fitCashflowRow(
                prefixSign = "-",
                amount = snapshot.monthExpense,
                symbol = symbol,
                language = snapshot.language,
                fullLabel = fullExpenseLabel,
                shortLabel = shortExpenseLabel,
                innerRowWidthDp = innerRowWidthDp,
                fontScale = fontScale,
                labelSp = labelSp,
                preferredValueSp = preferredPillSp
            )
        }

        val uniformRowValueSp = minOf(incomeValueSp, expenseValueSp)
        views.setTextViewText(R.id.widget_compact_income_label, incomeLabel)
        views.setTextViewTextSize(R.id.widget_compact_income_label, TypedValue.COMPLEX_UNIT_SP, labelSp)
        views.setTextViewText(R.id.widget_compact_income_value, incomeValueText)
        views.setTextViewTextSize(R.id.widget_compact_income_value, TypedValue.COMPLEX_UNIT_SP, uniformRowValueSp)

        views.setTextViewText(R.id.widget_compact_expense_label, expenseLabel)
        views.setTextViewTextSize(R.id.widget_compact_expense_label, TypedValue.COMPLEX_UNIT_SP, labelSp)
        views.setTextViewText(R.id.widget_compact_expense_value, expenseValueText)
        views.setTextViewTextSize(R.id.widget_compact_expense_value, TypedValue.COMPLEX_UNIT_SP, uniformRowValueSp)

        // 5. Working Tap PendingIntents (Card -> Home, Eye -> Toggle Hide, Top-Right + -> Add Transaction)
        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_COMPACT_ROOT,
            widgetAction = FinanceWidgetContracts.ACTION_OPEN_HOME
        )?.let { views.setOnClickPendingIntent(R.id.widget_compact_root, it) }

        FinanceWidgetContracts.createBroadcastPendingIntent(
            context = context,
            providerClass = FinanceCompactWidgetProvider::class.java,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_COMPACT_EYE_TOGGLE,
            widgetAction = FinanceWidgetContracts.ACTION_TOGGLE_HIDE_BALANCE
        )?.let { views.setOnClickPendingIntent(R.id.widget_compact_eye_button, it) }

        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_COMPACT_ADD,
            widgetAction = FinanceWidgetContracts.ACTION_ADD_TRANSACTION
        )?.let { views.setOnClickPendingIntent(R.id.widget_compact_add_button, it) }

        return views
    }
}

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

        val (effectiveWidthDp, effectiveHeightDp) = FinanceWidgetRenderer.resolveEffectiveWidgetSizeDp(
            context = context,
            options = options,
            defaultWidthDp = 156,
            defaultHeightDp = 162
        )

        val fontScale = runCatching {
            context.resources.configuration.fontScale
        }.getOrDefault(1f).coerceIn(1.0f, 1.5f)
        val density = runCatching {
            context.resources.displayMetrics.density
        }.getOrDefault(1f).coerceAtLeast(1f)

        val layoutHeightDp = effectiveHeightDp / fontScale
        val layoutWidthDp = effectiveWidthDp / fontScale
        val isTightHeight = layoutHeightDp < 138f
        val isTallHeight = layoutHeightDp >= 162f
        val isTightWidth = layoutWidthDp < 134f

        // 1. Dynamic Settings Theme Color Sync
        val themeVisual = FinanceWidgetRenderer.resolveThemeVisual(snapshot.themeColor)
        runCatching {
            views.setInt(R.id.widget_compact_root, "setBackgroundResource", themeVisual.heroCompactBgRes)
        }

        // 2. Height-aware padding & pill breathing room so vertical space distributes evenly
        val padHorizDp = if (isTightWidth) 10 else 12
        val padVertDp = when {
            isTightHeight -> 8f
            isTallHeight -> 13f
            else -> 10.5f
        }
        val pillPadHorizDp = if (isTightWidth) 7 else 9
        val pillPadVertDp = when {
            isTightHeight -> 4f
            isTallHeight -> 6.5f
            else -> 5f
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

        // 3. Upper Section: BALANCE / Wallet Label + Dynamic Inline Eye Toggle + Prominent Balance Value
        val balanceLabelText = if (!snapshot.selectedWalletName.isNullOrBlank()) {
            val clean = snapshot.selectedWalletName.trim()
            if (isBn) clean else clean.uppercase(Locale.US)
        } else {
            if (isBn) "ব্যালেন্স" else "BALANCE"
        }
        val maxLabelWidthDp = (effectiveWidthDp - padHorizDp * 2 - 28 - 10 - 27)
            .coerceAtLeast(52)
            .toFloat()
        val headerLabelSp = FinanceWidgetRenderer.fitHeaderTitleForEye(
            titleText = balanceLabelText,
            maxLabelWidthDp = maxLabelWidthDp,
            fontScale = fontScale,
            preferredSp = if (isTightHeight || isTightWidth) 10f else 11.5f,
            minSp = 9.5f
        )

        views.setTextViewText(R.id.widget_compact_balance_label, balanceLabelText)
        views.setTextViewTextSize(
            R.id.widget_compact_balance_label,
            TypedValue.COMPLEX_UNIT_SP,
            headerLabelSp
        )
        runCatching {
            val maxLabelWidthPx = (maxLabelWidthDp * density).toInt().coerceAtLeast(1)
            views.setInt(R.id.widget_compact_balance_label, "setMaxWidth", maxLabelWidthPx)
        }

        runCatching {
            views.setImageViewResource(
                R.id.widget_compact_eye_icon,
                if (snapshot.hideBalance) R.drawable.ic_widget_visibility_off else R.drawable.ic_widget_visibility
            )
        }

        val preferredBalanceSp = when {
            isTightHeight || isTightWidth -> 22f
            effectiveWidthDp >= 168 -> 27.5f
            else -> 25f
        }
        val balanceAvailWidthDp = (effectiveWidthDp - padHorizDp * 2 - 2).coerceAtLeast(82).toFloat()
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
                minFullSp = 13f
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
            if (isTightHeight) 9.5f else 10.5f
        )

        val incomeLabelText = if (isBn) "আয়" else "Income"
        val expenseLabelText = if (isBn) "ব্যয়" else "Expense"

        val innerRowWidthDp = (effectiveWidthDp - padHorizDp * 2 - pillPadHorizDp * 2 - 21)
            .coerceAtLeast(62)
            .toFloat()
        val preferredLabelSp = if (isTightHeight || isTightWidth) 10.5f else 11.5f
        val preferredValueSp = if (isTightHeight) 11.5f else 12.5f

        val inSpec = if (snapshot.hideBalance) {
            FinanceWidgetRenderer.CashflowPillSpec(incomeLabelText, preferredLabelSp, "${symbol}••••", preferredValueSp)
        } else {
            FinanceWidgetRenderer.fitCashflowRow(
                prefixSign = "+",
                amount = snapshot.monthIncome,
                symbol = symbol,
                language = snapshot.language,
                labelText = incomeLabelText,
                innerRowWidthDp = innerRowWidthDp,
                fontScale = fontScale,
                preferredLabelSp = preferredLabelSp,
                minLabelSp = 8.0f,
                preferredValueSp = preferredValueSp,
                minFullValueSp = 9.5f
            )
        }
        val outSpec = if (snapshot.hideBalance) {
            FinanceWidgetRenderer.CashflowPillSpec(expenseLabelText, preferredLabelSp, "${symbol}••••", preferredValueSp)
        } else {
            FinanceWidgetRenderer.fitCashflowRow(
                prefixSign = "-",
                amount = snapshot.monthExpense,
                symbol = symbol,
                language = snapshot.language,
                labelText = expenseLabelText,
                innerRowWidthDp = innerRowWidthDp,
                fontScale = fontScale,
                preferredLabelSp = preferredLabelSp,
                minLabelSp = 8.0f,
                preferredValueSp = preferredValueSp,
                minFullValueSp = 9.5f
            )
        }

        val uniformRowLabelSp = minOf(inSpec.labelSp, outSpec.labelSp)
        val uniformRowValueSp = minOf(inSpec.valueSp, outSpec.valueSp)
        views.setTextViewText(R.id.widget_compact_income_label, inSpec.labelText)
        views.setTextViewTextSize(R.id.widget_compact_income_label, TypedValue.COMPLEX_UNIT_SP, uniformRowLabelSp)
        views.setTextViewText(R.id.widget_compact_income_value, inSpec.valueText)
        views.setTextViewTextSize(R.id.widget_compact_income_value, TypedValue.COMPLEX_UNIT_SP, uniformRowValueSp)

        views.setTextViewText(R.id.widget_compact_expense_label, outSpec.labelText)
        views.setTextViewTextSize(R.id.widget_compact_expense_label, TypedValue.COMPLEX_UNIT_SP, uniformRowLabelSp)
        views.setTextViewText(R.id.widget_compact_expense_value, outSpec.valueText)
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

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

    override fun onReceive(context: Context?, intent: Intent?) {
        val safeContext = context ?: return
        val safeIntent = intent ?: return
        if (safeIntent.action == FinanceWidgetContracts.ACTION_TOGGLE_HIDE_BALANCE) {
            val appContext = safeContext.applicationContext ?: safeContext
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
        val pendingResult = goAsync()
        widgetScope.launch {
            try {
                withTimeoutOrNull(8_000L) {
                    val snapshot = FinanceWidgetDataLoader.loadSnapshot(appContext)
                    for (appWidgetId in ids) {
                        runCatching {
                            val options = runCatching { safeManager.getAppWidgetOptions(appWidgetId) }.getOrNull()
                            val views = FinanceCompactWidgetRenderer.buildRemoteViews(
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
                // Guard against launcher or database exceptions
            } finally {
                runCatching { pendingResult.finish() }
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
        val resolvedOptions = if (newOptions != null && !newOptions.isEmpty) {
            newOptions
        } else {
            runCatching { safeManager.getAppWidgetOptions(appWidgetId) }.getOrNull()
        }
        val cached = FinanceWidgetDataLoader.getFreshCachedSnapshot(maxAgeMs = 10_000L)
        if (cached != null) {
            runCatching {
                val views = FinanceCompactWidgetRenderer.buildRemoteViews(
                    context = appContext,
                    appWidgetId = appWidgetId,
                    options = resolvedOptions,
                    snapshot = cached
                )
                safeManager.updateAppWidget(appWidgetId, views)
            }
            if (FinanceWidgetDataLoader.isCacheFresh(maxAgeMs = 2_000L)) return
        }
        val pendingResult = goAsync()
        widgetScope.launch {
            try {
                withTimeoutOrNull(8_000L) {
                    val snapshot = FinanceWidgetDataLoader.loadSnapshot(appContext)
                    runCatching {
                        val latestOptions = runCatching { safeManager.getAppWidgetOptions(appWidgetId) }
                            .getOrNull()
                            ?.takeIf { !it.isEmpty }
                            ?: resolvedOptions
                        val views = FinanceCompactWidgetRenderer.buildRemoteViews(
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
        snapshot: FinanceWidgetSnapshot,
        providerClass: Class<*> = FinanceCompactWidgetProvider::class.java,
        defaultBalanceTitle: String? = null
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

        val device = FinanceWidgetRenderer.resolveDeviceMetrics(context)
        val density = device.density
        val typo = FinanceWidgetRenderer.computeCompactTypography(
            widthDp = effectiveWidthDp,
            heightDp = effectiveHeightDp,
            device = device
        )

        // 1. Dynamic Settings Theme Color Sync
        val themeVisual = FinanceWidgetRenderer.resolveThemeVisual(snapshot.themeColor)
        runCatching {
            views.setInt(R.id.widget_compact_root, "setBackgroundResource", themeVisual.heroCompactBgRes)
        }

        // 2. Height-aware padding & pill breathing room so vertical space distributes evenly
        runCatching {
            views.setViewPadding(
                R.id.widget_compact_content,
                (typo.padHorizDp * density).toInt(),
                (typo.padVertDp * density).toInt(),
                (typo.padHorizDp * density).toInt(),
                (typo.padVertDp * density).toInt()
            )
            views.setViewPadding(
                R.id.widget_compact_income_row,
                (typo.pillPadHorizDp * density).toInt(),
                (typo.pillPadVertDp * density).toInt(),
                (typo.pillPadHorizDp * density).toInt(),
                (typo.pillPadVertDp * density).toInt()
            )
            views.setViewPadding(
                R.id.widget_compact_expense_row,
                (typo.pillPadHorizDp * density).toInt(),
                (typo.pillPadVertDp * density).toInt(),
                (typo.pillPadHorizDp * density).toInt(),
                (typo.pillPadVertDp * density).toInt()
            )
        }

        // 3. Upper Section: BALANCE / Wallet Label + Dynamic Inline Eye Toggle + Prominent Balance Value
        val balanceLabelText = if (!snapshot.selectedWalletName.isNullOrBlank()) {
            val clean = snapshot.selectedWalletName.trim()
            if (isBn) clean else clean.uppercase(Locale.US)
        } else {
            defaultBalanceTitle ?: if (isBn) "ব্যালেন্স" else "BALANCE"
        }
        val maxLabelWidthDp = (effectiveWidthDp - typo.padHorizDp * 2 - 28 - 10 - 27)
            .coerceAtLeast(48)
            .toFloat()
        val headerLabelDp = FinanceWidgetRenderer.fitHeaderTitleForEye(
            titleText = balanceLabelText,
            maxLabelWidthDp = maxLabelWidthDp,
            density = density,
            preferredDp = typo.headerLabelPreferredDp,
            minDp = typo.headerLabelMinDp
        )

        views.setTextViewText(R.id.widget_compact_balance_label, balanceLabelText)
        views.setTextViewTextSize(
            R.id.widget_compact_balance_label,
            TypedValue.COMPLEX_UNIT_DIP,
            headerLabelDp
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

        val balanceAvailWidthDp = (effectiveWidthDp - typo.padHorizDp * 2 - 4).coerceAtLeast(82).toFloat()
        val (balanceText, balanceDp) = if (snapshot.hideBalance) {
            val masked = "${symbol}••••••"
            masked to FinanceWidgetRenderer.fitTextForWidth(
                text = masked,
                availableWidthDp = balanceAvailWidthDp,
                density = density,
                preferredDp = typo.balancePreferredDp,
                minDp = typo.balanceMinFullDp,
                isBold = true
            )
        } else {
            FinanceWidgetRenderer.fitAmountForWidth(
                amount = snapshot.totalBalance,
                symbol = symbol,
                language = snapshot.language,
                suffix = "",
                availableWidthDp = balanceAvailWidthDp,
                density = density,
                preferredDp = typo.balancePreferredDp,
                minFullDp = typo.balanceMinFullDp
            )
        }
        views.setTextViewText(R.id.widget_compact_balance_value, balanceText)
        views.setTextViewTextSize(R.id.widget_compact_balance_value, TypedValue.COMPLEX_UNIT_DIP, balanceDp)

        // 4. Lower Section: THIS MONTH + Income & Expense Pills
        views.setTextViewText(
            R.id.widget_compact_this_month_label,
            if (isBn) "এই মাস" else "THIS MONTH"
        )
        views.setTextViewTextSize(
            R.id.widget_compact_this_month_label,
            TypedValue.COMPLEX_UNIT_DIP,
            typo.thisMonthDp
        )

        val incomeLabelText = if (isBn) "আয়" else "Income"
        val expenseLabelText = if (isBn) "ব্যয়" else "Expense"

        val innerRowWidthDp = (effectiveWidthDp - typo.padHorizDp * 2 - typo.pillPadHorizDp * 2 - 21)
            .coerceAtLeast(40)
            .toFloat()

        val inSpec = if (snapshot.hideBalance) {
            FinanceWidgetRenderer.fitCashflowMaskedRow(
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
            FinanceWidgetRenderer.fitCashflowRow(
                prefixSign = "",
                amount = snapshot.monthIncome,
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
            FinanceWidgetRenderer.fitCashflowMaskedRow(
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
            FinanceWidgetRenderer.fitCashflowRow(
                prefixSign = "",
                amount = snapshot.monthExpense,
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

        val uniformRowLabelDp = minOf(inSpec.labelSp, outSpec.labelSp)
        val uniformRowValueDp = minOf(inSpec.valueSp, outSpec.valueSp)
        views.setTextViewText(R.id.widget_compact_income_label, inSpec.labelText)
        views.setTextViewTextSize(R.id.widget_compact_income_label, TypedValue.COMPLEX_UNIT_DIP, uniformRowLabelDp)
        views.setTextViewText(R.id.widget_compact_income_value, inSpec.valueText)
        views.setTextViewTextSize(R.id.widget_compact_income_value, TypedValue.COMPLEX_UNIT_DIP, uniformRowValueDp)

        views.setTextViewText(R.id.widget_compact_expense_label, outSpec.labelText)
        views.setTextViewTextSize(R.id.widget_compact_expense_label, TypedValue.COMPLEX_UNIT_DIP, uniformRowLabelDp)
        views.setTextViewText(R.id.widget_compact_expense_value, outSpec.valueText)
        views.setTextViewTextSize(R.id.widget_compact_expense_value, TypedValue.COMPLEX_UNIT_DIP, uniformRowValueDp)

        // 5. Working Tap PendingIntents (Card -> Home, Eye -> Toggle Hide, Top-Right + -> Add Transaction)
        FinanceWidgetContracts.createLaunchPendingIntent(
            context = context,
            appWidgetId = appWidgetId,
            slot = FinanceWidgetContracts.SLOT_COMPACT_ROOT,
            widgetAction = FinanceWidgetContracts.ACTION_OPEN_HOME
        )?.let { views.setOnClickPendingIntent(R.id.widget_compact_root, it) }

        FinanceWidgetContracts.createBroadcastPendingIntent(
            context = context,
            providerClass = providerClass,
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

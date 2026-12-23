package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.widget.RemoteViews
import kotlin.math.roundToInt
import com.example.R
import com.example.data.model.AppLanguage
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Compact 2×2 Android home-screen finance widget displaying total or selected-wallet BALANCE,
 * an inline eye visibility toggle beside the balance title, compact top-right Voice & `+` quick actions,
 * and THIS MONTH's Income & Expense pills with Settings-synced theme gradient.
 */
class FinanceCompactWidgetProvider : AppWidgetProvider() {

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

        // Immediately push a valid RemoteViews using cached or default snapshot so launcher preview/placement never fails
        val initialSnapshot = FinanceWidgetDataLoader.getFreshCachedSnapshot(maxAgeMs = 60_000L)
            ?: FinanceWidgetSnapshot()
        for (appWidgetId in ids) {
            runCatching {
                val options = runCatching { safeManager.getAppWidgetOptions(appWidgetId) }.getOrNull()
                val views = FinanceCompactWidgetRenderer.buildRemoteViews(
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

internal object FinanceCompactWidgetRenderer {

    fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        options: Bundle?,
        snapshot: FinanceWidgetSnapshot,
        providerClass: Class<*> = FinanceCompactWidgetProvider::class.java,
        defaultBalanceTitle: String? = null
    ): RemoteViews {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val validSizes = FinanceWidgetRenderer.extractValidWidgetSizes(options)
            if (validSizes.size >= 2) {
                val sizeMap = linkedMapOf<SizeF, RemoteViews>()
                for (size in validSizes) {
                    val wDp = size.width.roundToInt().coerceIn(105, 600)
                    val hDp = size.height.roundToInt().coerceIn(105, 600)
                    sizeMap[size] = buildSingleSizeRemoteViews(
                        context = context,
                        appWidgetId = appWidgetId,
                        effectiveWidthDp = wDp,
                        effectiveHeightDp = hDp,
                        snapshot = snapshot,
                        providerClass = providerClass,
                        defaultBalanceTitle = defaultBalanceTitle
                    )
                }
                if (sizeMap.isNotEmpty()) {
                    return runCatching { RemoteViews(sizeMap) }.getOrElse {
                        val (w, h) = FinanceWidgetRenderer.resolveEffectiveWidgetSizeDp(context, options, 156, 162)
                        buildSingleSizeRemoteViews(context, appWidgetId, w, h, snapshot, providerClass, defaultBalanceTitle)
                    }
                }
            }
        }

        val (rawWidthDp, rawHeightDp) = FinanceWidgetRenderer.resolveEffectiveWidgetSizeDp(
            context = context,
            options = options,
            defaultWidthDp = 156,
            defaultHeightDp = 162
        )
        return buildSingleSizeRemoteViews(
            context = context,
            appWidgetId = appWidgetId,
            effectiveWidthDp = rawWidthDp,
            effectiveHeightDp = rawHeightDp,
            snapshot = snapshot,
            providerClass = providerClass,
            defaultBalanceTitle = defaultBalanceTitle
        )
    }

    internal fun buildSingleSizeRemoteViews(
        context: Context,
        appWidgetId: Int,
        effectiveWidthDp: Int,
        effectiveHeightDp: Int,
        snapshot: FinanceWidgetSnapshot,
        providerClass: Class<*> = FinanceCompactWidgetProvider::class.java,
        defaultBalanceTitle: String? = null
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_compact_finance)
        return try {
            val isBn = snapshot.language == AppLanguage.BANGLA
            val symbol = snapshot.currencySymbol.ifBlank { "৳" }

            val safeWidthDp = effectiveWidthDp.coerceIn(105, 600)
            val safeHeightDp = effectiveHeightDp.coerceIn(105, 600)

            val device = FinanceWidgetRenderer.resolveDeviceMetrics(context)
            val density = device.density.takeIf { it.isFinite() && it > 0f } ?: 1f
            val typo = FinanceWidgetRenderer.computeCompactTypography(
                widthDp = safeWidthDp,
                heightDp = safeHeightDp,
                device = device
            )

            // 1. Dynamic Settings Theme Color Sync
            val themeVisual = FinanceWidgetRenderer.resolveThemeVisual(snapshot.themeColor)
            runCatching {
                views.setInt(R.id.widget_compact_root, "setBackgroundResource", themeVisual.heroCompactBgRes)
            }

            // 2. Height-aware padding & pill breathing room so vertical space distributes evenly without bottom clipping
            runCatching {
                val padH = (typo.padHorizDp * density).toInt().coerceAtLeast(0)
                val padTop = (typo.padVertDp * density).toInt().coerceAtLeast(0)
                val padBottom = ((typo.padVertDp + 1.5f) * density).toInt().coerceAtLeast(0)
                views.setViewPadding(
                    R.id.widget_compact_content,
                    padH,
                    padTop,
                    padH,
                    padBottom
                )
                val pillPadH = (typo.pillPadHorizDp * density).toInt().coerceAtLeast(0)
                val pillPadV = (typo.pillPadVertDp * density).toInt().coerceAtLeast(0)
                views.setViewPadding(
                    R.id.widget_compact_income_row,
                    pillPadH,
                    pillPadV,
                    pillPadH,
                    pillPadV
                )
                views.setViewPadding(
                    R.id.widget_compact_expense_row,
                    pillPadH,
                    pillPadV,
                    pillPadH,
                    pillPadV
                )
            }

            // 3. Upper Section: BALANCE / Wallet Label + Dynamic Inline Eye Toggle + Prominent Bold Balance Value
            val balanceLabelText = if (!snapshot.selectedWalletName.isNullOrBlank()) {
                val clean = snapshot.selectedWalletName.trim()
                if (isBn) clean else clean.uppercase(Locale.US)
            } else {
                defaultBalanceTitle ?: if (isBn) "ব্যালেন্স" else "BALANCE"
            }
            val maxLabelWidthDp = (safeWidthDp - typo.padHorizDp * 2 - 23 - 5 - 23 - 6 - 27)
                .coerceAtLeast(28)
                .toFloat()
            val headerLabelDp = FinanceWidgetRenderer.fitHeaderTitleForEye(
                titleText = balanceLabelText,
                maxLabelWidthDp = maxLabelWidthDp,
                density = density,
                preferredDp = typo.headerLabelPreferredDp,
                minDp = typo.headerLabelMinDp
            ).takeIf { it.isFinite() && it > 0f } ?: 11f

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

            val balanceAvailWidthDp = (safeWidthDp - typo.padHorizDp * 2 - 4).coerceAtLeast(82).toFloat()
            val (balanceText, rawBalanceDp) = if (snapshot.hideBalance) {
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
            val balanceDp = rawBalanceDp.takeIf { it.isFinite() && it > 0f } ?: 22f
            views.setTextViewText(R.id.widget_compact_balance_value, FinanceWidgetRenderer.boldText(balanceText))
            FinanceWidgetRenderer.applyAutoSizedTextBox(
                views = views,
                viewId = R.id.widget_compact_balance_value,
                desiredTextDp = balanceDp,
                density = density,
                lineHeightFactor = 1.24f,
                minBoxDp = 20f
            )

        // 4. Lower Section: Clickable THIS MONTH / TODAY toggle + Income & Expense Pills
        val isTodayPeriod = snapshot.cashflowPeriod == WidgetCashflowPeriod.TODAY
        val periodHeaderText = if (isTodayPeriod) {
            if (isBn) "আজ" else "TODAY"
        } else {
            if (isBn) "এই মাস" else "THIS MONTH"
        }
        views.setTextViewText(R.id.widget_compact_this_month_label, periodHeaderText)
        views.setTextViewTextSize(
            R.id.widget_compact_this_month_label,
            TypedValue.COMPLEX_UNIT_DIP,
            typo.thisMonthDp
        )
        if (snapshot.hasBudget) {
            val safeValueText = when {
                snapshot.hideBalance -> "${symbol}••••"
                snapshot.isOverBudget -> FinanceWidgetRenderer.safeFormatAmount(0.0, symbol, snapshot.language, compact = true)
                else -> FinanceWidgetRenderer.safeFormatAmount(snapshot.safeToSpendDaily, symbol, snapshot.language, compact = true)
            }
            val daysPart = when {
                snapshot.isFinalDayOfMonth -> if (isBn) "শেষ দিন" else "1d"
                isBn -> "${CurrencyFormatter.convertToBanglaDigits(snapshot.daysRemaining.toString())} দিন"
                else -> "${snapshot.daysRemaining}d"
            }
            val pillText = if (safeWidthDp >= 210) {
                val labelPrefix = AppStrings.t("safe_to_spend_inline_label", snapshot.language)
                "$labelPrefix $safeValueText · $daysPart"
            } else {
                "$safeValueText · $daysPart"
            }
            views.setTextViewText(R.id.widget_compact_today_expense_label, pillText)
            views.setTextViewTextSize(
                R.id.widget_compact_today_expense_label,
                TypedValue.COMPLEX_UNIT_DIP,
                (typo.thisMonthDp - 0.5f).coerceAtLeast(8.5f)
            )
            views.setViewVisibility(R.id.widget_compact_today_expense_label, android.view.View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_compact_today_expense_label, android.view.View.GONE)
        }

        val incomeLabelText = if (isBn) "আয়" else "Income"
        val expenseLabelText = if (isBn) "ব্যয়" else "Expense"
        val activeIncomeAmount = if (isTodayPeriod) snapshot.todayIncome else snapshot.monthIncome
        val activeExpenseAmount = if (isTodayPeriod) snapshot.todayExpense else snapshot.monthExpense

        val innerRowWidthDp = (safeWidthDp - typo.padHorizDp * 2 - typo.pillPadHorizDp * 2 - 21)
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

            val uniformRowLabelDp = minOf(inSpec.labelSp, outSpec.labelSp).takeIf { it.isFinite() && it > 0f } ?: 11f
            val uniformRowValueDp = minOf(inSpec.valueSp, outSpec.valueSp).takeIf { it.isFinite() && it > 0f } ?: 12f
            views.setTextViewText(R.id.widget_compact_income_label, inSpec.labelText)
            views.setTextViewTextSize(R.id.widget_compact_income_label, TypedValue.COMPLEX_UNIT_DIP, uniformRowLabelDp)
            views.setTextViewText(R.id.widget_compact_income_value, inSpec.valueText)
            FinanceWidgetRenderer.applyAutoSizedTextBox(
                views = views,
                viewId = R.id.widget_compact_income_value,
                desiredTextDp = uniformRowValueDp,
                density = density,
                lineHeightFactor = 1.28f,
                minBoxDp = 15f
            )

            views.setTextViewText(R.id.widget_compact_expense_label, outSpec.labelText)
            views.setTextViewTextSize(R.id.widget_compact_expense_label, TypedValue.COMPLEX_UNIT_DIP, uniformRowLabelDp)
            views.setTextViewText(R.id.widget_compact_expense_value, outSpec.valueText)
            FinanceWidgetRenderer.applyAutoSizedTextBox(
                views = views,
                viewId = R.id.widget_compact_expense_value,
                desiredTextDp = uniformRowValueDp,
                density = density,
                lineHeightFactor = 1.28f,
                minBoxDp = 15f
            )

            runCatching {
                views.setContentDescription(
                    R.id.widget_compact_voice_button,
                    if (isBn) "ভয়েস এন্ট্রি" else "Voice Entry"
                )
                views.setContentDescription(
                    R.id.widget_compact_add_button,
                    if (isBn) "নতুন লেনদেন" else "Add Transaction"
                )
            }

            // 5. Working Tap PendingIntents (Card -> Home, Eye -> Toggle Hide, Top-Right Voice -> Voice Entry, + -> Add Transaction)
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

            FinanceWidgetContracts.createBroadcastPendingIntent(
                context = context,
                providerClass = providerClass,
                appWidgetId = appWidgetId,
                slot = FinanceWidgetContracts.SLOT_COMPACT_CASHFLOW_PERIOD_TOGGLE,
                widgetAction = FinanceWidgetContracts.ACTION_TOGGLE_CASHFLOW_PERIOD
            )?.let { togglePeriodPi ->
                views.setOnClickPendingIntent(R.id.widget_compact_bottom_section, togglePeriodPi)
                views.setOnClickPendingIntent(R.id.widget_compact_this_month_header_row, togglePeriodPi)
                views.setOnClickPendingIntent(R.id.widget_compact_this_month_label, togglePeriodPi)
                views.setOnClickPendingIntent(R.id.widget_compact_summary_strip, togglePeriodPi)
                views.setOnClickPendingIntent(R.id.widget_compact_income_row, togglePeriodPi)
                views.setOnClickPendingIntent(R.id.widget_compact_expense_row, togglePeriodPi)
            }

            FinanceWidgetContracts.createLaunchPendingIntent(
                context = context,
                appWidgetId = appWidgetId,
                slot = FinanceWidgetContracts.SLOT_COMPACT_VOICE,
                widgetAction = FinanceWidgetContracts.ACTION_VOICE
            )?.let { views.setOnClickPendingIntent(R.id.widget_compact_voice_button, it) }

            FinanceWidgetContracts.createLaunchPendingIntent(
                context = context,
                appWidgetId = appWidgetId,
                slot = FinanceWidgetContracts.SLOT_COMPACT_ADD,
                widgetAction = FinanceWidgetContracts.ACTION_ADD_TRANSACTION
            )?.let { views.setOnClickPendingIntent(R.id.widget_compact_add_button, it) }

            views
        } catch (_: Throwable) {
            views
        }
    }
}

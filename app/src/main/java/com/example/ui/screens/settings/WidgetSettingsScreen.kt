package com.example.ui.screens.settings

import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.ui.components.CompactSwitch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.DebtType
import com.example.data.model.ThemeColorOption
import com.example.data.model.TransactionType
import com.example.data.model.getDisplayName
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.screens.plan.calculateDebtRemaining
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppHaptics
import com.example.ui.util.CurrencyFormatter
import com.example.widget.FinanceWidgetRenderer
import com.example.widget.WidgetBalanceSource
import com.example.widget.WidgetCashflowPeriod
import com.example.widget.WidgetExpandedSection
import com.example.widget.WidgetGlassBitmapHelper
import com.example.widget.WidgetSettingsStore
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun WidgetSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBack()
    }

    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val widgetSettings by viewModel.widgetSettings.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val debts by viewModel.debts.collectAsState()
    val savingsGoals by viewModel.savingsGoals.collectAsState()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshWidgetSettingsFromStore()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBangla = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val hapticsEnabled = extendedSettings.hapticFeedbackEnabled
    val currencySymbol = settings?.currencySymbol?.trim()?.takeIf { it.isNotEmpty() } ?: "৳"
    val themeColor = settings?.themeColor ?: ThemeColorOption.ROYAL_INDIGO

    val visibleAccounts = remember(accounts) {
        accounts.filter { !it.isHidden }
    }

    val resolvedWallet = remember(visibleAccounts, widgetSettings) {
        WidgetSettingsStore.resolveSelectedWallet(visibleAccounts, widgetSettings)
    }

    val hasStaleSelectedWallet = widgetSettings.balanceSource == WidgetBalanceSource.SELECTED_WALLET &&
        widgetSettings.selectedWalletId.isNotBlank() &&
        resolvedWallet == null

    val previewBalance = remember(resolvedWallet, visibleAccounts, debts) {
        if (resolvedWallet != null) {
            resolvedWallet.balance.takeIf { it.isFinite() } ?: 0.0
        } else {
            val activeAccounts = visibleAccounts.filter { it.includeInTotal }
            val accountAssets = activeAccounts
                .filter { it.type != AccountType.CREDIT_CARD && it.balance.isFinite() && it.balance > 0.0 }
                .sumOf { it.balance }
            val lentAssets = debts
                .filter { it.type == DebtType.LENT && !it.isSettled && it.includeInBalance }
                .sumOf { debt ->
                    val remaining = runCatching { calculateDebtRemaining(debt) }.getOrDefault(0.0)
                    if (remaining.isFinite() && remaining > 0.0) remaining else 0.0
                }
            (accountAssets + lentAssets).takeIf { it.isFinite() } ?: 0.0
        }
    }

    val (previewCashflowIncome, previewCashflowExpense) = remember(
        transactions,
        resolvedWallet,
        widgetSettings.cashflowPeriod
    ) {
        val (refYear, refMonth) = FinancialIntegrityValidator.resolveActiveYearMonth()
        val todayCal = FinancialIntegrityValidator.resolveActiveCalendar()
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayMonth = todayCal.get(Calendar.MONTH)
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
        val txCal = Calendar.getInstance(todayCal.timeZone)
        val isToday = widgetSettings.cashflowPeriod == WidgetCashflowPeriod.TODAY

        var income = 0.0
        var expense = 0.0
        transactions.forEach { tx ->
            val amt = tx.amount
            if (!amt.isFinite() || amt < 0.0) return@forEach
            if (resolvedWallet != null && tx.accountId != resolvedWallet.id) return@forEach
            val isEligibleExp = FinancialIntegrityValidator.isEligibleExpense(tx)
            val isEligibleInc = !isEligibleExp && FinancialIntegrityValidator.isEligibleIncome(tx)
            if (!isEligibleExp && !isEligibleInc) return@forEach

            val matchesPeriod = if (isToday) {
                txCal.timeInMillis = tx.timestamp
                txCal.get(Calendar.YEAR) == todayYear &&
                    txCal.get(Calendar.MONTH) == todayMonth &&
                    txCal.get(Calendar.DAY_OF_MONTH) == todayDay
            } else {
                FinancialIntegrityValidator.isInYearMonth(tx.timestamp, refYear, refMonth)
            }

            if (matchesPeriod) {
                if (isEligibleExp) {
                    expense += amt
                } else {
                    income += amt
                }
            }
        }
        income to expense
    }

    val previewRows = remember(
        widgetSettings.expandedSection,
        transactions,
        budgets,
        debts,
        visibleAccounts,
        savingsGoals,
        widgetSettings.hideBalance,
        currencySymbol,
        language,
        isDark
    ) {
        buildWidgetPreviewRows(
            section = widgetSettings.expandedSection,
            transactions = transactions,
            budgets = budgets,
            debts = debts,
            accounts = visibleAccounts,
            savingsGoals = savingsGoals,
            hideBalance = widgetSettings.hideBalance,
            currencySymbol = currencySymbol,
            language = language,
            isDark = isDark
        )
    }

    val listState = viewModel.rememberScreenLazyListState(
        screenOverride = SubScreen.WIDGET_SETTINGS
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 58.dp,
        extraTopGap = 4.dp,
        bottomNavClearance = 32.dp
    )

    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("widget_settings_screen")
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                )
                .testTag("widget_settings_lazy_column"),
            contentPadding = scrollLayout.contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Live Widget Preview Card
            item(key = "widget_live_preview") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WidgetSectionLabel(
                        text = if (isBangla) "উইজেট প্রিভিউ" else "LIVE WIDGET PREVIEW"
                    )
                    WidgetLivePreviewCard(
                        themeColor = themeColor,
                        selectedWalletName = resolvedWallet?.name,
                        balance = previewBalance,
                        cashflowPeriod = widgetSettings.cashflowPeriod,
                        cashflowIncome = previewCashflowIncome,
                        cashflowExpense = previewCashflowExpense,
                        hideBalance = widgetSettings.hideBalance,
                        expandedSection = widgetSettings.expandedSection,
                        previewRows = previewRows,
                        currencySymbol = currencySymbol,
                        language = language,
                        isDark = isDark,
                        onToggleHideBalance = {
                            AppHaptics.performToggle(view, hapticsEnabled)
                            viewModel.setWidgetHideBalance(!widgetSettings.hideBalance)
                        }
                    )
                }
            }

            // 2. Balance Source Section (Total Balance vs Selected Wallet)
            item(key = "widget_balance_source") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WidgetSectionLabel(
                        text = if (isBangla) "ব্যালেন্স উৎস" else "BALANCE SOURCE"
                    )

                    WidgetBentoCard(
                        isDark = isDark,
                        modifier = Modifier.testTag("widget_balance_source_card")
                    ) {
                        WidgetSelectableOptionRow(
                            icon = Icons.Default.AccountBalance,
                            iconTint = primaryColor,
                            title = if (isBangla) "মোট ব্যালেন্স" else "Total Balance",
                            subtitle = if (isBangla) {
                                "সব অন্তর্ভুক্ত ওয়ালেট ও পাওনার সম্মিলিত ব্যালেন্স"
                            } else {
                                "Combined balance across all included wallets"
                            },
                            trailingText = if (widgetSettings.hideBalance) {
                                "${currencySymbol}••••"
                            } else {
                                CurrencyFormatter.format(
                                    amount = visibleAccounts
                                        .filter { it.includeInTotal && it.type != AccountType.CREDIT_CARD && it.balance.isFinite() && it.balance > 0.0 }
                                        .sumOf { it.balance } +
                                        debts.filter { it.type == DebtType.LENT && !it.isSettled && it.includeInBalance }
                                            .sumOf { d -> runCatching { calculateDebtRemaining(d) }.getOrDefault(0.0).coerceAtLeast(0.0) },
                                    symbol = currencySymbol,
                                    showSign = false,
                                    language = language
                                )
                            },
                            selected = widgetSettings.balanceSource == WidgetBalanceSource.TOTAL_BALANCE,
                            isDark = isDark,
                            testTag = "widget_source_total_balance",
                            onClick = {
                                AppHaptics.performTap(view, hapticsEnabled)
                                viewModel.setWidgetBalanceSource(WidgetBalanceSource.TOTAL_BALANCE)
                            }
                        )

                        WidgetBentoDivider(isDark = isDark)

                        WidgetSelectableOptionRow(
                            icon = Icons.Default.AccountBalanceWallet,
                            iconTint = Color(0xFF059669),
                            title = if (isBangla) "নির্বাচিত ওয়ালেট" else "Selected Wallet",
                            subtitle = resolvedWallet?.name?.takeIf { it.isNotBlank() } ?: if (isBangla) {
                                "নির্দিষ্ট একটি ওয়ালেটের ব্যালেন্স দেখান"
                            } else {
                                "Display balance from a single wallet"
                            },
                            trailingText = null,
                            selected = widgetSettings.balanceSource == WidgetBalanceSource.SELECTED_WALLET,
                            isDark = isDark,
                            testTag = "widget_source_selected_wallet",
                            onClick = {
                                AppHaptics.performTap(view, hapticsEnabled)
                                viewModel.setWidgetBalanceSource(WidgetBalanceSource.SELECTED_WALLET)
                            }
                        )

                        AnimatedVisibility(
                            visible = widgetSettings.balanceSource == WidgetBalanceSource.SELECTED_WALLET,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                WidgetBentoDivider(isDark = isDark)

                                if (hasStaleSelectedWallet && visibleAccounts.isNotEmpty()) {
                                    Text(
                                        text = if (isBangla) {
                                            "আগের নির্বাচিত ওয়ালেটটি আর পাওয়া যাচ্ছে না — নিচে থেকে একটি বেছে নিন।"
                                        } else {
                                            "Previously selected wallet is unavailable — please choose a wallet below."
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 11.5.sp,
                                            color = Color(0xFFD97706)
                                        ),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }

                                if (visibleAccounts.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                            .testTag("widget_no_wallets_empty_state"),
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        Text(
                                            text = if (isBangla) "কোনো সক্রিয় ওয়ালেট পাওয়া যায়নি" else "No active wallets available",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (isBangla) {
                                                "নতুন ওয়ালেট যোগ না হওয়া পর্যন্ত উইজেটে মোট ব্যালেন্স দেখানো হবে।"
                                            } else {
                                                "The widget will safely fall back to Total Balance until a wallet is available."
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 11.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("widget_wallet_picker_list"),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isBangla) "ওয়ালেট নির্বাচন করুন" else "Choose Wallet",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )

                                        visibleAccounts.forEach { account ->
                                            val isWalletSelected = resolvedWallet?.id == account.id
                                            WidgetWalletChoiceRow(
                                                account = account,
                                                isSelected = isWalletSelected,
                                                hideBalance = widgetSettings.hideBalance,
                                                currencySymbol = currencySymbol,
                                                language = language,
                                                isDark = isDark,
                                                onClick = {
                                                    AppHaptics.performTap(view, hapticsEnabled)
                                                    viewModel.setWidgetSelectedWallet(account.id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Privacy (Hide Balance) Section
            item(key = "widget_privacy_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WidgetSectionLabel(
                        text = if (isBangla) "গোপনীয়তা" else "PRIVACY"
                    )

                    WidgetBentoCard(
                        isDark = isDark,
                        modifier = Modifier.testTag("widget_privacy_card")
                    ) {
                        val hideBalanceInteractionSource = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .toggleable(
                                    value = widgetSettings.hideBalance,
                                    role = Role.Switch,
                                    interactionSource = hideBalanceInteractionSource,
                                    indication = ripple(),
                                    onValueChange = { hidden ->
                                        AppHaptics.performToggle(view, hapticsEnabled)
                                        viewModel.setWidgetHideBalance(hidden)
                                    }
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("widget_toggle_hide_balance"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = primaryColor.copy(alpha = if (isDark) 0.18f else 0.11f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (widgetSettings.hideBalance) {
                                            Icons.Default.VisibilityOff
                                        } else {
                                            Icons.Default.Visibility
                                        },
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) "ব্যালেন্স লুকান" else "Hide Balance",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isBangla) {
                                        "উইজেটের ব্যালেন্স ও অঙ্ক লুকিয়ে রাখুন (উইজেটের চোখের আইকনের সাথে সিঙ্ক হয়)"
                                    } else {
                                        "Mask figures on your home-screen widget (syncs with the widget eye icon)"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.8.sp,
                                        lineHeight = 15.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            CompactSwitch(
                                checked = widgetSettings.hideBalance,
                                onCheckedChange = null,
                                interactionSource = hideBalanceInteractionSource,
                                checkedTrackColor = primaryColor
                            )
                        }
                    }
                }
            }

            // 4. Expanded Widget Section Picker
            item(key = "widget_expanded_section_picker") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WidgetSectionLabel(
                        text = if (isBangla) "বিস্তারিত উইজেট সেকশন" else "EXPANDED WIDGET SECTION"
                    )

                    Text(
                        text = if (isBangla) {
                            "বড় উইজেটে সাম্প্রতিক লেনদেনের পরিবর্তে কোন তথ্য দেখাবেন তা বেছে নিন"
                        } else {
                            "Choose which section appears below the balance card when the widget is expanded"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )

                    WidgetBentoCard(
                        isDark = isDark,
                        modifier = Modifier.testTag("widget_section_picker_card")
                    ) {
                        val sectionOptions = listOf(
                            WidgetSectionMeta(
                                section = WidgetExpandedSection.LATEST_TRANSACTIONS,
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                tint = MaterialTheme.colorScheme.primary,
                                title = if (isBangla) "সাম্প্রতিক লেনদেন" else "Latest Transactions",
                                subtitle = if (isBangla) "সর্বশেষ আয়, ব্যয় ও স্থানান্তরের তালিকা" else "Your most recent income, expenses & transfers"
                            ),
                            WidgetSectionMeta(
                                section = WidgetExpandedSection.BUDGET,
                                icon = Icons.Default.PieChart,
                                tint = Color(0xFF059669),
                                title = if (isBangla) "বাজেট" else "Budget",
                                subtitle = if (isBangla) "এই মাসের বাজেট ব্যবহার ও অবশিষ্ট সীমা" else "Monthly budget progress & remaining limits"
                            ),
                            WidgetSectionMeta(
                                section = WidgetExpandedSection.LOAN,
                                icon = Icons.Default.Handshake,
                                tint = Color(0xFFD97706),
                                title = if (isBangla) "ঋণ ও পাওনা" else "Loan",
                                subtitle = if (isBangla) "সক্রিয় ধার ও পাওনা হিসাবের সারাংশ" else "Active borrowed & lent balances"
                            ),
                            WidgetSectionMeta(
                                section = WidgetExpandedSection.BILLS,
                                icon = Icons.Default.CreditCard,
                                tint = Color(0xFFE11D48),
                                title = if (isBangla) "আসন্ন বিল" else "Bills",
                                subtitle = if (isBangla) "ক্রেডিট কার্ড ও পরিশোধযোগ্য বিলের তালিকা" else "Upcoming credit card & payable bills"
                            ),
                            WidgetSectionMeta(
                                section = WidgetExpandedSection.SAVINGS_GOALS,
                                icon = Icons.Default.Savings,
                                tint = Color(0xFF0284C7),
                                title = if (isBangla) "সঞ্চয় লক্ষ্য" else "Savings Goals",
                                subtitle = if (isBangla) "আপনার সঞ্চয় লক্ষ্যের অগ্রগতি" else "Progress toward your savings goals"
                            )
                        )

                        sectionOptions.forEachIndexed { index, option ->
                            if (index > 0) {
                                WidgetBentoDivider(isDark = isDark)
                            }
                            WidgetSelectableOptionRow(
                                icon = option.icon,
                                iconTint = option.tint,
                                title = option.title,
                                subtitle = option.subtitle,
                                trailingText = null,
                                selected = widgetSettings.expandedSection == option.section,
                                isDark = isDark,
                                testTag = "widget_section_option_${option.section.storageKey.lowercase(Locale.US)}",
                                onClick = {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    viewModel.setWidgetExpandedSection(option.section)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Fixed Frosted-Glass Top Header matching Settings & Notification Manager
        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "widget_settings_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF262B3D) else Color.White,
                    border = BentoCardDefaults.borderStroke(isDark),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("widget_settings_back_button"),
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        onBack()
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isBangla) "পেছনে" else "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = if (isBangla) "উইজেট সেটিং" else "Widget Setting",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 21.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class WidgetSectionMeta(
    val section: WidgetExpandedSection,
    val icon: ImageVector,
    val tint: Color,
    val title: String,
    val subtitle: String
)

private const val MAX_PREVIEW_ROWS = 4

private sealed interface WidgetPreviewRow {
    val key: String
    val title: String
    val subtitle: String
    val amountText: String
    val amountColor: Color

    data class TransactionRow(
        override val key: String,
        val dayText: String,
        val weekdayText: String,
        override val title: String,
        override val subtitle: String,
        override val amountText: String,
        override val amountColor: Color
    ) : WidgetPreviewRow

    data class BadgeRow(
        override val key: String,
        val badgeBackground: Color,
        val iconRes: Int,
        override val title: String,
        override val subtitle: String,
        override val amountText: String,
        override val amountColor: Color
    ) : WidgetPreviewRow
}

@Composable
private fun WidgetLivePreviewCard(
    themeColor: ThemeColorOption,
    selectedWalletName: String?,
    balance: Double,
    cashflowPeriod: WidgetCashflowPeriod,
    cashflowIncome: Double,
    cashflowExpense: Double,
    hideBalance: Boolean,
    expandedSection: WidgetExpandedSection,
    previewRows: List<WidgetPreviewRow>,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    onToggleHideBalance: () -> Unit
) {
    val isBangla = language == AppLanguage.BANGLA
    val isRoyalIndigo = themeColor == ThemeColorOption.ROYAL_INDIGO ||
        themeColor == ThemeColorOption.INDIGO_NIGHT
    val themeItem = remember(themeColor) {
        ColourThemesList.firstOrNull {
            it.option == themeColor ||
                (it.option == ThemeColorOption.ROYAL_INDIGO && themeColor == ThemeColorOption.INDIGO_NIGHT)
        } ?: ColourThemesList[0]
    }
    val heroGradientColors = remember(themeItem, isRoyalIndigo) {
        if (isRoyalIndigo) {
            listOf(Color(0xFF4F46E5), Color(0xFF5B4EEB), Color(0xFF6E60F3))
        } else {
            themeItem.gradient
        }
    }
    val heroGradient = remember(heroGradientColors) {
        Brush.linearGradient(
            colors = heroGradientColors,
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    // Exact 2-layer borderless soft-tint glass fills from bg_widget_hero_add_btn.xml & bg_widget_soft_tint_strip.xml
    val softTintContrastBacking = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0x120B1026), Color(0x180B1026), Color(0x200B1026))
        )
    }
    val softTintFrostWash = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0x2CFFFFFF), Color(0x1CFFFFFF), Color(0x16FFFFFF))
        )
    }
    val stripCenterDividerBrush = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0x00FFFFFF), Color(0x54FFFFFF), Color(0x00FFFFFF))
        )
    }

    val headerLabel = if (!selectedWalletName.isNullOrBlank()) {
        if (isBangla) selectedWalletName.trim() else selectedWalletName.trim().uppercase(Locale.US)
    } else {
        if (isBangla) "মোট ব্যালেন্স" else "TOTAL BALANCE"
    }

    val wholeBalance = kotlin.math.round(if (balance.isFinite()) balance else 0.0).let { if (it == 0.0) 0.0 else it }
    val wholeIncome = kotlin.math.round(if (cashflowIncome.isFinite() && cashflowIncome >= 0.0) cashflowIncome else 0.0)
        .let { if (it == 0.0) 0.0 else it }
    val wholeExpense = kotlin.math.round(if (cashflowExpense.isFinite() && cashflowExpense >= 0.0) cashflowExpense else 0.0)
        .let { if (it == 0.0) 0.0 else it }

    val balanceDisplay = if (hideBalance) {
        "${currencySymbol}••••••"
    } else {
        FinanceWidgetRenderer.safeFormatAmount(
            amount = wholeBalance,
            symbol = currencySymbol,
            language = language,
            compact = false,
            wholeNumber = true
        )
    }

    val inText = if (hideBalance) {
        "${currencySymbol}••••"
    } else {
        FinanceWidgetRenderer.safeFormatAmount(
            amount = wholeIncome,
            symbol = currencySymbol,
            language = language,
            compact = wholeIncome >= 10_000_000.0,
            wholeNumber = true
        )
    }

    val outText = if (hideBalance) {
        "${currencySymbol}••••"
    } else {
        FinanceWidgetRenderer.safeFormatAmount(
            amount = wholeExpense,
            symbol = currencySymbol,
            language = language,
            compact = wholeExpense >= 10_000_000.0,
            wholeNumber = true
        )
    }

    val periodLabel = if (cashflowPeriod == WidgetCashflowPeriod.TODAY) {
        if (isBangla) "আজ" else "TODAY"
    } else {
        if (isBangla) "এই মাস" else "THIS MONTH"
    }

    val (sectionHeading, emptyStateText) = when (expandedSection) {
        WidgetExpandedSection.LATEST_TRANSACTIONS -> (
            if (isBangla) "সাম্প্রতিক লেনদেন" else "Latest Transactions"
            ) to (
            if (isBangla) "কোনো লেনদেন নেই। নতুন লেনদেন যোগ করতে + ট্যাপ করুন।" else "No transactions yet. Tap + to add one."
            )
        WidgetExpandedSection.BUDGET -> (
            if (isBangla) "বাজেট" else "Budgets"
            ) to (
            if (isBangla) "এই মাসের জন্য কোনো বাজেট সেট করা নেই।" else "No budgets set for this month."
            )
        WidgetExpandedSection.LOAN -> (
            if (isBangla) "ঋণ ও পাওনা" else "Loans & Debts"
            ) to (
            if (isBangla) "কোনো সক্রিয় ঋণ বা পাওনা নেই।" else "No active loans or debts."
            )
        WidgetExpandedSection.BILLS -> (
            if (isBangla) "আসন্ন বিল" else "Upcoming Bills"
            ) to (
            if (isBangla) "কোনো আসন্ন বিল বকেয়া নেই।" else "No upcoming bills due."
            )
        WidgetExpandedSection.SAVINGS_GOALS -> (
            if (isBangla) "সঞ্চয় লক্ষ্য" else "Savings Goals"
            ) to (
            if (isBangla) "এখনো কোনো সঞ্চয় লক্ষ্য নেই।" else "No savings goals yet."
            )
    }

    val previewShape = RoundedCornerShape(24.dp)
    val lowerTitleColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val lowerSubtitleColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF475569)
    val lowerDividerColor = if (isDark) Color(0x26FFFFFF) else Color(0x1F0F172A)
    val seeAllColor = if (isDark) {
        androidx.compose.ui.graphics.lerp(themeItem.primaryColor, Color.White, 0.45f)
    } else {
        themeItem.primaryColor
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .bentoCardDepth(shape = previewShape, isDarkTheme = isDark)
            .testTag("widget_live_preview_card"),
        shape = previewShape,
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        border = BorderStroke(
            width = 0.85.dp,
            color = if (isDark) Color(0x3DFFFFFF) else Color(0x1F1E293B)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Hero Top Band matching widget_finance_home.xml (gradient + soft glow orbs + borderless soft-tint controls & strip)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .background(heroGradient)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x261E1B4B), Color(0x10312E81), Color.Transparent),
                            center = Offset(w * 0.16f, h * 0.13f),
                            radius = w * 0.32f
                        ),
                        radius = w * 0.32f,
                        center = Offset(w * 0.16f, h * 0.13f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x301E1B4B), Color(0x14312E81), Color.Transparent),
                            center = Offset(w * 0.85f, h * 0.87f),
                            radius = w * 0.34f
                        ),
                        radius = w * 0.34f,
                        center = Offset(w * 0.85f, h * 0.87f)
                    )
                    drawCircle(
                        color = Color(0x29312E81),
                        radius = w * 0.28f,
                        center = Offset(w * 0.24f, h * 0.86f)
                    )
                    drawCircle(
                        color = Color(0x1F3730A3),
                        radius = w * 0.255f,
                        center = Offset(w * 0.49f, h * 0.24f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x16A5B4FC), Color.Transparent),
                            center = Offset(w * 0.51f, h * 0.87f),
                            radius = w * 0.27f
                        ),
                        radius = w * 0.27f,
                        center = Offset(w * 0.51f, h * 0.87f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x26FFFFFF), Color(0x0AE0E7FF), Color.Transparent),
                            center = Offset(w * 0.91f, h * 0.09f),
                            radius = w * 0.37f
                        ),
                        radius = w * 0.37f,
                        center = Offset(w * 0.91f, h * 0.09f)
                    )
                    drawCircle(
                        color = Color(0x17312E81),
                        radius = w * 0.145f,
                        center = Offset(w * 0.66f, h * 0.12f)
                    )
                    drawCircle(
                        color = Color(0x16FFFFFF),
                        radius = w * 0.29f,
                        center = Offset(w * 0.87f, h * 0.16f)
                    )
                    drawCircle(
                        color = Color(0x13FFFFFF),
                        radius = w * 0.22f,
                        center = Offset(w * 0.74f, h * 0.62f)
                    )
                    drawCircle(
                        color = Color(0x12DDD6FE),
                        radius = w * 0.17f,
                        center = Offset(w * 0.93f, h * 0.60f)
                    )
                    drawCircle(
                        color = Color(0x11EDE9FE),
                        radius = w * 0.23f,
                        center = Offset(w * 0.55f, h * 0.82f)
                    )
                    drawCircle(
                        color = Color(0x11C7D2FE),
                        radius = w * 0.19f,
                        center = Offset(w * 0.06f, h * 0.93f)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 13.dp)
                ) {
                    // Top Row: TOTAL BALANCE / Selected Wallet + Eye Toggle + Borderless Mic & + Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = headerLabel,
                                style = TextStyle(
                                    color = Color(0xFFF1F0FF),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    fontFamily = bilingualFontFamily(headerLabel, OutfitFontFamily)
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            val eyeDesc = if (hideBalance) {
                                if (isBangla) "ব্যালেন্স দেখান" else "Show balance on widget"
                            } else {
                                if (isBangla) "ব্যালেন্স লুকান" else "Hide balance on widget"
                            }

                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onToggleHideBalance)
                                    .semantics { contentDescription = eyeDesc }
                                    .testTag("widget_preview_eye_toggle"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (hideBalance) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = eyeDesc,
                                    tint = Color(0xFFF1F0FF),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Borderless soft-tint circular Mic & + buttons matching bg_widget_hero_add_btn.xml
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(softTintContrastBacking)
                                    .background(softTintFrostWash),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = if (isBangla) "ভয়েস এন্ট্রি" else "Voice Entry",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(softTintContrastBacking)
                                    .background(softTintFrostWash),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = if (isBangla) "নতুন লেনদেন" else "Add Transaction",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Hero Balance Value
                    Text(
                        text = balanceDisplay,
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 31.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                            fontFamily = bilingualFontFamily(balanceDisplay, OutfitFontFamily),
                            shadow = Shadow(
                                color = Color(0x281E1B4B),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 3f
                            )
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("widget_preview_balance_text")
                    )

                    Spacer(modifier = Modifier.height(9.dp))

                    // Period label (THIS MONTH / TODAY)
                    Text(
                        text = periodLabel,
                        style = TextStyle(
                            color = Color(0xFFE9E7FF),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            fontFamily = bilingualFontFamily(periodLabel, OutfitFontFamily)
                        ),
                        maxLines = 1
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Unified Borderless Soft Tint Strip matching bg_widget_soft_tint_strip.xml + widget_month_summary_row
                    val maxAmountLen = maxOf(inText.length, outText.length)
                    val stripLabelSp = when {
                        maxAmountLen >= 13 -> 9.5.sp
                        maxAmountLen >= 10 -> 10.5.sp
                        else -> 11.5.sp
                    }
                    val stripValueSp = when {
                        maxAmountLen >= 13 -> 11.sp
                        maxAmountLen >= 10 -> 12.sp
                        else -> 13.sp
                    }
                    val stripTextShadow = remember {
                        Shadow(
                            color = Color(0x330B1026),
                            offset = Offset(0f, 1f),
                            blurRadius = 2f
                        )
                    }
                    val incomeLabel = if (isBangla) "আয়" else "Income"
                    val expenseLabel = if (isBangla) "ব্যয়" else "Expense"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(softTintContrastBacking)
                            .background(softTintFrostWash)
                            .testTag("widget_preview_cashflow_strip"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Half: Income
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_widget_arrow_in_light),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = incomeLabel,
                                style = TextStyle(
                                    color = Color(0xFFF8FAFC),
                                    fontSize = stripLabelSp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = bilingualFontFamily(incomeLabel, OutfitFontFamily),
                                    shadow = stripTextShadow
                                ),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = inText,
                                style = TextStyle(
                                    color = Color.White,
                                    fontSize = stripValueSp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    fontFamily = bilingualFontFamily(inText, OutfitFontFamily),
                                    shadow = stripTextShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Subtle Center Vertical Hairline Divider matching bg_widget_strip_divider.xml
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(18.dp)
                                .background(stripCenterDividerBrush)
                        )

                        // Right Half: Expense
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_widget_arrow_out_light),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = expenseLabel,
                                style = TextStyle(
                                    color = Color(0xFFF8FAFC),
                                    fontSize = stripLabelSp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = bilingualFontFamily(expenseLabel, OutfitFontFamily),
                                    shadow = stripTextShadow
                                ),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = outText,
                                style = TextStyle(
                                    color = Color.White,
                                    fontSize = stripValueSp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    fontFamily = bilingualFontFamily(outText, OutfitFontFamily),
                                    shadow = stripTextShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Seamless Lower Frosted Glass Panel matching widget_transactions_section + WidgetGlassBitmapHelper
            val previewFrostBitmap = remember(isDark, themeItem.primaryColor) {
                WidgetGlassBitmapHelper
                    .getOrCreateFrostedGlassBitmap(
                        isDark = isDark,
                        accentColor = themeItem.primaryColor.toArgb()
                    )
                    .asImageBitmap()
            }
            val lowerBottomShape = RoundedCornerShape(
                topStart = 0.dp,
                topEnd = 0.dp,
                bottomStart = 24.dp,
                bottomEnd = 24.dp
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(lowerBottomShape)
                    .background(if (isDark) Color(0x0C0F172A) else Color(0x08FFFFFF))
            ) {
                Image(
                    bitmap = previewFrostBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.matchParentSize()
                )

                // Subtle specular frosted glass inner rim matching bg_widget_bento_rim.xml
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .border(
                            width = 1.dp,
                            color = if (isDark) Color(0x38FFFFFF) else Color(0xCCFFFFFF),
                            shape = lowerBottomShape
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 11.dp, end = 16.dp, bottom = 7.dp)
                ) {
                    // Section Header: Latest Transactions | See all
                    val seeAllText = if (isBangla) "সব দেখুন" else "See all"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = sectionHeading,
                            style = TextStyle(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = lowerTitleColor,
                                fontFamily = bilingualFontFamily(sectionHeading, OutfitFontFamily)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                                .testTag("widget_preview_section_heading")
                        )
                        Text(
                            text = seeAllText,
                            style = TextStyle(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = seeAllColor,
                                fontFamily = bilingualFontFamily(seeAllText, OutfitFontFamily)
                            ),
                            maxLines = 1
                        )
                    }

                    if (previewRows.isEmpty()) {
                        Text(
                            text = emptyStateText,
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = lowerSubtitleColor,
                                textAlign = TextAlign.Center,
                                fontFamily = bilingualFontFamily(emptyStateText, OutfitFontFamily)
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 14.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                        previewRows.forEachIndexed { index, row ->
                            WidgetPreviewRowItem(
                                row = row,
                                index = index,
                                isDark = isDark,
                                titleColor = lowerTitleColor,
                                subtitleColor = lowerSubtitleColor
                            )
                            if (index < previewRows.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(
                                        start = if (row is WidgetPreviewRow.TransactionRow) 38.dp else 36.dp
                                    ),
                                    thickness = 0.85.dp,
                                    color = lowerDividerColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetPreviewRowItem(
    row: WidgetPreviewRow,
    index: Int,
    isDark: Boolean,
    titleColor: Color,
    subtitleColor: Color
) {
    val dayColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val weekdayColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 7.dp)
            .testTag("widget_preview_row_$index"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (row) {
            is WidgetPreviewRow.TransactionRow -> {
                Column(
                    modifier = Modifier.width(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = row.dayText,
                        style = TextStyle(
                            color = dayColor,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            fontFamily = bilingualFontFamily(row.dayText, OutfitFontFamily)
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(1.5.dp))
                    Text(
                        text = row.weekdayText,
                        style = TextStyle(
                            color = weekdayColor,
                            fontSize = 8.8.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.4.sp,
                            fontFamily = bilingualFontFamily(row.weekdayText, OutfitFontFamily)
                        ),
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Image(
                    painter = painterResource(
                        id = if (isDark) {
                            R.drawable.ic_widget_vertical_dotted_divider_dark
                        } else {
                            R.drawable.ic_widget_vertical_dotted_divider
                        }
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(3.dp)
                        .height(28.dp)
                )
            }

            is WidgetPreviewRow.BadgeRow -> {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(row.badgeBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = row.iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = row.title,
                style = TextStyle(
                    color = titleColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = bilingualFontFamily(row.title, OutfitFontFamily)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = row.subtitle,
                style = TextStyle(
                    color = subtitleColor,
                    fontSize = 10.8.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = bilingualFontFamily(row.subtitle, OutfitFontFamily)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = row.amountText,
            style = TextStyle(
                color = row.amountColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
                fontFamily = bilingualFontFamily(row.amountText, OutfitFontFamily)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End
        )
    }
}

private fun formatPreviewDayAndWeekday(timestamp: Long, language: AppLanguage): Pair<String, String> {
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

private fun buildWidgetPreviewRows(
    section: WidgetExpandedSection,
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    debts: List<DebtEntity>,
    accounts: List<AccountEntity>,
    savingsGoals: List<SavingsGoalEntity>,
    hideBalance: Boolean,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean
): List<WidgetPreviewRow> {
    val isBn = language == AppLanguage.BANGLA
    val expenseColor = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
    val incomeColor = if (isDark) Color(0xFF34D399) else Color(0xFF059669)
    val transferColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
    val amberColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)

    val badgeExpenseBg = Color(0xFFFEE2E2)
    val badgeIncomeBg = Color(0xFFD1FAE5)
    val badgeAmberBg = Color(0xFFFEF3C7)
    val badgeIndigoBg = Color(0xFFE0E7FF)

    return when (section) {
        WidgetExpandedSection.LATEST_TRANSACTIONS -> {
            transactions
                .sortedByDescending { it.timestamp }
                .take(MAX_PREVIEW_ROWS)
                .map { tx ->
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
                    val (dayText, weekdayText) = formatPreviewDayAndWeekday(tx.timestamp, language)
                    val safeAmount = tx.amount.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
                    val formattedBase = FinanceWidgetRenderer.safeFormatAmount(
                        amount = safeAmount,
                        symbol = currencySymbol,
                        language = language,
                        compact = false,
                        wholeNumber = true
                    )
                    val (amountColor, rawSigned) = when (tx.type) {
                        TransactionType.INCOME -> incomeColor to "+$formattedBase"
                        TransactionType.TRANSFER, TransactionType.CC_PAYMENT -> transferColor to formattedBase
                        else -> expenseColor to "-$formattedBase"
                    }
                    WidgetPreviewRow.TransactionRow(
                        key = "tx_${tx.id}",
                        dayText = dayText,
                        weekdayText = weekdayText,
                        title = displayTitle,
                        subtitle = subtitle,
                        amountText = if (hideBalance) "${currencySymbol}••••" else rawSigned,
                        amountColor = amountColor
                    )
                }
        }

        WidgetExpandedSection.BUDGET -> {
            val (refYear, refMonth) = FinancialIntegrityValidator.resolveActiveYearMonth()
            val refMonthKey = FinancialIntegrityValidator.formatYearMonthKey(refYear, refMonth)
            val allMonthExpenses = transactions.filter { tx ->
                tx.amount.isFinite() && tx.amount >= 0.0 &&
                    FinancialIntegrityValidator.isInYearMonth(tx.timestamp, refYear, refMonth) &&
                    FinancialIntegrityValidator.isEligibleExpense(tx)
            }
            val validMonthBudgets = FinancialIntegrityValidator.resolveBudgetsForMonth(budgets, refMonthKey).filter {
                it.monthlyLimit.isFinite() && it.monthlyLimit > 0.0
            }
            val nonOverall = validMonthBudgets.filter {
                !it.isOverall && !it.categoryName.equals("Overall", ignoreCase = true)
            }
            val targetBudgets = if (nonOverall.isNotEmpty()) nonOverall else validMonthBudgets
            targetBudgets.map { budget ->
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
                Triple(budget, title, spent)
            }.sortedByDescending { (budget, _, spent) ->
                if (budget.monthlyLimit > 0.0) spent / budget.monthlyLimit else 0.0
            }.take(MAX_PREVIEW_ROWS).map { (budget, title, spent) ->
                val limit = budget.monthlyLimit
                val pct = if (limit > 0.0) ((spent / limit) * 100.0).roundToInt().coerceAtLeast(0) else 0
                val pctText = CurrencyFormatter.formatPercent(pct, language)
                val remaining = limit - spent
                val isOver = remaining < 0.0
                val isNear = !isOver && pct >= budget.alertPercentage.coerceIn(1, 100)

                val badgeBg = when {
                    isOver -> badgeExpenseBg
                    isNear -> badgeAmberBg
                    else -> badgeIndigoBg
                }
                val rightColor = when {
                    isOver -> expenseColor
                    isNear -> amberColor
                    else -> incomeColor
                }
                val subtitle = if (hideBalance) {
                    if (isBn) "$pctText ব্যবহৃত" else "$pctText used"
                } else {
                    val spentFmt = FinanceWidgetRenderer.safeFormatAmount(spent, currencySymbol, language, compact = true)
                    val limitFmt = FinanceWidgetRenderer.safeFormatAmount(limit, currencySymbol, language, compact = true)
                    "$spentFmt / $limitFmt • $pctText"
                }
                val rightText = if (hideBalance) {
                    "${currencySymbol}••••"
                } else if (isOver) {
                    "-" + FinanceWidgetRenderer.safeFormatAmount(abs(remaining), currencySymbol, language, compact = true)
                } else {
                    FinanceWidgetRenderer.safeFormatAmount(remaining, currencySymbol, language, compact = remaining >= 100_000.0)
                }
                WidgetPreviewRow.BadgeRow(
                    key = "budget_${budget.id}",
                    badgeBackground = badgeBg,
                    iconRes = R.drawable.ic_widget_budget,
                    title = title,
                    subtitle = subtitle,
                    amountText = rightText,
                    amountColor = rightColor
                )
            }
        }

        WidgetExpandedSection.LOAN -> {
            debts
                .filter { !it.isSettled }
                .mapNotNull { debt ->
                    val remaining = runCatching { calculateDebtRemaining(debt) }.getOrDefault(debt.amount)
                    if (!remaining.isFinite() || remaining <= 0.0) return@mapNotNull null
                    val isBorrowed = debt.type == DebtType.BORROWED
                    val typeText = if (isBorrowed) {
                        if (isBn) "ধার নেওয়া" else "Borrowed"
                    } else {
                        if (isBn) "পাওনা" else "Lent"
                    }
                    val dueStr = debt.resolvedDueDateStr(language)
                    val subtitle = if (dueStr.isNotBlank()) "$typeText • $dueStr" else typeText
                    val rightText = if (hideBalance) {
                        "${currencySymbol}••••"
                    } else {
                        FinanceWidgetRenderer.safeFormatAmount(remaining, currencySymbol, language, compact = false)
                    }
                    WidgetPreviewRow.BadgeRow(
                        key = "loan_${debt.id}",
                        badgeBackground = if (isBorrowed) badgeExpenseBg else badgeIncomeBg,
                        iconRes = if (isBorrowed) R.drawable.ic_widget_expense else R.drawable.ic_widget_income,
                        title = debt.personName.trim().ifBlank { if (isBn) "অজানা" else "Unknown" },
                        subtitle = subtitle,
                        amountText = rightText,
                        amountColor = if (isBorrowed) expenseColor else incomeColor
                    )
                }
                .take(MAX_PREVIEW_ROWS)
        }

        WidgetExpandedSection.BILLS -> {
            val ccRows = accounts
                .filter { cc ->
                    !cc.isHidden &&
                        cc.type == AccountType.CREDIT_CARD &&
                        (cc.paymentDueDate.isNotBlank() || cc.balance < 0.0 || cc.minPayment > 0.0)
                }
                .mapNotNull { cc ->
                    val rawAmount = if (cc.balance < 0.0) abs(cc.balance) else cc.minPayment
                    val safeAmount = rawAmount.takeIf { it.isFinite() && it > 0.0 } ?: return@mapNotNull null
                    val dueLabel = cc.paymentDueDate.trim()
                    val subtitle = if (dueLabel.isNotBlank()) {
                        if (isBn) "কার্ড বিল · $dueLabel" else "Card · Due $dueLabel"
                    } else {
                        if (isBn) "ক্রেডিট কার্ড বিল" else "Credit card bill"
                    }
                    WidgetPreviewRow.BadgeRow(
                        key = "bill_cc_${cc.id}",
                        badgeBackground = badgeAmberBg,
                        iconRes = R.drawable.ic_widget_bill,
                        title = cc.name.trim().ifBlank { if (isBn) "ক্রেডিট কার্ড" else "Credit Card" },
                        subtitle = subtitle,
                        amountText = if (hideBalance) {
                            "${currencySymbol}••••"
                        } else {
                            FinanceWidgetRenderer.safeFormatAmount(safeAmount, currencySymbol, language, compact = false)
                        },
                        amountColor = expenseColor
                    )
                }
            val borrowedRows = debts
                .filter { it.type == DebtType.BORROWED && !it.isSettled }
                .mapNotNull { debt ->
                    val remaining = runCatching { calculateDebtRemaining(debt) }.getOrDefault(debt.amount)
                    if (!remaining.isFinite() || remaining <= 0.0) return@mapNotNull null
                    val dueStr = debt.resolvedDueDateStr(language)
                    val subtitle = if (dueStr.isNotBlank()) {
                        if (isBn) "ধার পরিশোধ · $dueStr" else "Payable · Due $dueStr"
                    } else {
                        if (isBn) "পরিশোধযোগ্য ঋণ" else "Payable loan"
                    }
                    WidgetPreviewRow.BadgeRow(
                        key = "bill_debt_${debt.id}",
                        badgeBackground = badgeExpenseBg,
                        iconRes = R.drawable.ic_widget_bill,
                        title = debt.personName.trim().ifBlank { if (isBn) "ঋণ" else "Loan" },
                        subtitle = subtitle,
                        amountText = if (hideBalance) {
                            "${currencySymbol}••••"
                        } else {
                            FinanceWidgetRenderer.safeFormatAmount(remaining, currencySymbol, language, compact = false)
                        },
                        amountColor = expenseColor
                    )
                }
            (ccRows + borrowedRows).take(MAX_PREVIEW_ROWS)
        }

        WidgetExpandedSection.SAVINGS_GOALS -> {
            savingsGoals
                .sortedWith(compareBy<SavingsGoalEntity> { it.isCompleted }.thenByDescending { it.createdAt })
                .take(MAX_PREVIEW_ROWS)
                .map { goal ->
                    val saved = goal.savedAmount.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
                    val target = goal.targetAmount.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
                    val pct = ((saved / target) * 100.0).roundToInt().coerceIn(0, 100)
                    val pctText = CurrencyFormatter.formatPercent(pct, language)
                    val subtitle = if (hideBalance) {
                        if (goal.isCompleted) {
                            if (isBn) "সম্পন্ন" else "Completed"
                        } else {
                            if (isBn) "সঞ্চয় লক্ষ্য · $pctText" else "Goal progress · $pctText"
                        }
                    } else {
                        val savedFmt = FinanceWidgetRenderer.safeFormatAmount(saved, currencySymbol, language, compact = true)
                        val targetFmt = FinanceWidgetRenderer.safeFormatAmount(target, currencySymbol, language, compact = true)
                        "$savedFmt / $targetFmt"
                    }
                    WidgetPreviewRow.BadgeRow(
                        key = "goal_${goal.id}",
                        badgeBackground = badgeIncomeBg,
                        iconRes = R.drawable.ic_widget_goal,
                        title = goal.name.trim().ifBlank { if (isBn) "সঞ্চয় লক্ষ্য" else "Savings Goal" },
                        subtitle = subtitle,
                        amountText = if (hideBalance) "${currencySymbol}••••" else pctText,
                        amountColor = incomeColor
                    )
                }
        }
    }
}

@Composable
private fun WidgetSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f),
            letterSpacing = 0.9.sp,
            fontSize = 11.sp
        ),
        modifier = modifier.padding(start = 6.dp, top = 2.dp)
    )
}

@Composable
private fun WidgetBentoCard(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val cardShape = RoundedCornerShape(BentoCardDefaults.CompactCornerRadius)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .bentoCardDepth(shape = cardShape, isDarkTheme = isDark),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = BentoCardDefaults.containerColor(isDark)
        ),
        border = BentoCardDefaults.borderStroke(isDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun WidgetBentoDivider(isDark: Boolean) {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 14.dp),
        thickness = 1.dp,
        color = if (isDark) Color(0x18FFFFFF) else Color(0x0F0F172A)
    )
}

@Composable
private fun WidgetSelectableOptionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailingText: String?,
    selected: Boolean,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val effectiveTint = if (selected) iconTint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = effectiveTint.copy(alpha = if (isDark) 0.18f else 0.11f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = effectiveTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = if (selected) primaryColor else MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.8.sp,
                    lineHeight = 15.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        WidgetRadioIndicator(
            selected = selected,
            primaryColor = primaryColor
        )
    }
}

@Composable
private fun WidgetWalletChoiceRow(
    account: AccountEntity,
    isSelected: Boolean,
    hideBalance: Boolean,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val parsedColor = remember(account.colorHex, primaryColor) {
        runCatching { Color(AndroidColor.parseColor(account.colorHex)) }.getOrElse { primaryColor }
    }

    val containerColor = when {
        isSelected && isDark -> primaryColor.copy(alpha = 0.16f)
        isSelected -> primaryColor.copy(alpha = 0.08f)
        isDark -> Color(0xFF1E2434)
        else -> Color(0xFFF8FAFC)
    }
    val borderColor = when {
        isSelected -> primaryColor.copy(alpha = if (isDark) 0.55f else 0.45f)
        isDark -> Color(0x22FFFFFF)
        else -> Color(0xFFE2E8F0)
    }

    val safeBalance = account.balance.takeIf { it.isFinite() } ?: 0.0
    val formattedBalance = if (hideBalance) {
        "${currencySymbol}••••"
    } else {
        CurrencyFormatter.format(safeBalance, currencySymbol, showSign = false, language = language)
    }
    val typeText = account.institution.trim().takeIf { it.isNotEmpty() }
        ?: account.type.getDisplayName(language)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        shadowElevation = if (isSelected) 3.dp else 1.dp,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .testTag("widget_wallet_option_${account.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = parsedColor.copy(alpha = if (isDark) 0.24f else 0.14f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Wallet,
                        contentDescription = null,
                        tint = parsedColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.name.trim().ifBlank { typeText },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 13.8.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = typeText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.2.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = formattedBalance,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1
            )

            Spacer(modifier = Modifier.width(10.dp))

            WidgetRadioIndicator(
                selected = isSelected,
                primaryColor = primaryColor
            )
        }
    }
}

@Composable
private fun WidgetRadioIndicator(
    selected: Boolean,
    primaryColor: Color
) {
    if (selected) {
        Surface(
            shape = CircleShape,
            color = primaryColor,
            modifier = Modifier.size(22.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    } else {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            ),
            modifier = Modifier.size(22.dp)
        ) {}
    }
}

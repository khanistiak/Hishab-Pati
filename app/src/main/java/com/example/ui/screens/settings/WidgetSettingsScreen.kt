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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.entity.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.DebtType
import com.example.data.model.ThemeColorOption
import com.example.data.model.getDisplayName
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.screens.plan.calculateDebtRemaining
import com.example.ui.util.AppHaptics
import com.example.ui.util.CurrencyFormatter
import com.example.widget.WidgetBalanceSource
import com.example.widget.WidgetExpandedSection
import com.example.widget.WidgetGlassBitmapHelper
import com.example.widget.WidgetSettingsStore
import java.util.Calendar
import java.util.Locale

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

    val (previewMonthIncome, previewMonthExpense) = remember(transactions, budgets, resolvedWallet) {
        val cal = Calendar.getInstance()
        val refYear = cal.get(Calendar.YEAR)
        val refMonth = cal.get(Calendar.MONTH)
        var income = 0.0
        var expense = 0.0
        transactions.forEach { tx ->
            val amt = tx.amount
            if (!amt.isFinite() || amt < 0.0) return@forEach
            if (resolvedWallet != null && tx.accountId != resolvedWallet.id) return@forEach
            if (FinancialIntegrityValidator.isInYearMonth(tx.timestamp, refYear, refMonth)) {
                if (FinancialIntegrityValidator.isEligibleExpense(tx)) {
                    expense += amt
                } else if (FinancialIntegrityValidator.isEligibleIncome(tx)) {
                    income += amt
                }
            }
        }
        income to expense
    }

    val sectionPreviewSummary = remember(
        widgetSettings.expandedSection,
        transactions,
        budgets,
        debts,
        visibleAccounts,
        savingsGoals,
        widgetSettings.hideBalance,
        currencySymbol,
        language
    ) {
        buildSectionPreviewSummary(
            section = widgetSettings.expandedSection,
            transactions = transactions,
            budgets = budgets,
            debts = debts,
            accounts = visibleAccounts,
            savingsGoals = savingsGoals,
            hideBalance = widgetSettings.hideBalance,
            currencySymbol = currencySymbol,
            language = language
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
                        monthIncome = previewMonthIncome,
                        monthExpense = previewMonthExpense,
                        hideBalance = widgetSettings.hideBalance,
                        expandedSection = widgetSettings.expandedSection,
                        sectionPreviewPrimary = sectionPreviewSummary.first,
                        sectionPreviewAmount = sectionPreviewSummary.second,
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

@Composable
private fun WidgetLivePreviewCard(
    themeColor: ThemeColorOption,
    selectedWalletName: String?,
    balance: Double,
    monthIncome: Double,
    monthExpense: Double,
    hideBalance: Boolean,
    expandedSection: WidgetExpandedSection,
    sectionPreviewPrimary: String,
    sectionPreviewAmount: String,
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

    val headerLabel = if (!selectedWalletName.isNullOrBlank()) {
        if (isBangla) selectedWalletName.trim() else selectedWalletName.trim().uppercase(Locale.US)
    } else {
        if (isBangla) "মোট ব্যালেন্স" else "TOTAL BALANCE"
    }

    val wholeBalance = kotlin.math.round(if (balance.isFinite()) balance else 0.0).let { if (it == 0.0) 0.0 else it }
    val wholeIncome = kotlin.math.round(if (monthIncome.isFinite() && monthIncome >= 0.0) monthIncome else 0.0).let { if (it == 0.0) 0.0 else it }
    val wholeExpense = kotlin.math.round(if (monthExpense.isFinite() && monthExpense >= 0.0) monthExpense else 0.0).let { if (it == 0.0) 0.0 else it }

    val balanceDisplay = if (hideBalance) {
        "${currencySymbol}••••••"
    } else {
        CurrencyFormatter.format(wholeBalance, currencySymbol, showSign = false, language = language)
    }

    val inText = if (hideBalance) {
        "${currencySymbol}••••"
    } else {
        CurrencyFormatter.format(wholeIncome, currencySymbol, showSign = false, language = language)
    }

    val outText = if (hideBalance) {
        "${currencySymbol}••••"
    } else {
        CurrencyFormatter.format(wholeExpense, currencySymbol, showSign = false, language = language)
    }

    val sectionHeading = when (expandedSection) {
        WidgetExpandedSection.LATEST_TRANSACTIONS -> if (isBangla) "সাম্প্রতিক লেনদেন" else "Latest Transactions"
        WidgetExpandedSection.BUDGET -> if (isBangla) "বাজেট" else "Budgets"
        WidgetExpandedSection.LOAN -> if (isBangla) "ঋণ ও পাওনা" else "Loans & Debts"
        WidgetExpandedSection.BILLS -> if (isBangla) "আসন্ন বিল" else "Upcoming Bills"
        WidgetExpandedSection.SAVINGS_GOALS -> if (isBangla) "সঞ্চয় লক্ষ্য" else "Savings Goals"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_live_preview_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) Color(0x4DFFFFFF) else Color(0x99FFFFFF)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Hero Top Band mimicking FinanceHomeWidgetProvider (Royal Indigo light gradient + circular layers + frosted liquid glass)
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
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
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
                                color = Color(0xFFF1F0FF),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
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
                                    .size(22.dp)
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
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color(0x0D0F172A), Color(0x1A0F172A))
                                        )
                                    )
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color(0x45FFFFFF), Color(0x22FFFFFF), Color(0x2CFFFFFF))
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color(0x99FFFFFF), Color(0x52FFFFFF), Color(0x6EFFFFFF))
                                        ),
                                        shape = CircleShape
                                    ),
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
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color(0x0D0F172A), Color(0x1A0F172A))
                                        )
                                    )
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color(0x45FFFFFF), Color(0x22FFFFFF), Color(0x2CFFFFFF))
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color(0x99FFFFFF), Color(0x52FFFFFF), Color(0x6EFFFFFF))
                                        ),
                                        shape = CircleShape
                                    ),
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

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = balanceDisplay,
                        color = Color.White,
                        fontSize = 29.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("widget_preview_balance_text")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (isBangla) "এই মাস" else "THIS MONTH",
                        color = Color(0xFFE9E7FF),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val maxAmountLen = maxOf(inText.length, outText.length)
                    val previewPillLabelSp = when {
                        maxAmountLen >= 13 -> 9.5.sp
                        maxAmountLen >= 10 -> 10.5.sp
                        else -> 11.5.sp
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val previewPillShape = RoundedCornerShape(999.dp)
                        val previewPillBaseBrush = remember {
                            Brush.verticalGradient(
                                colors = listOf(Color(0x0E0F172A), Color(0x180F172A))
                            )
                        }
                        val previewPillGlassBrush = remember {
                            Brush.verticalGradient(
                                colors = listOf(Color(0x3BFFFFFF), Color(0x1EFFFFFF), Color(0x28FFFFFF))
                            )
                        }
                        val previewPillRimBrush = remember {
                            Brush.verticalGradient(
                                colors = listOf(Color(0x94FFFFFF), Color(0x48FFFFFF), Color(0x66FFFFFF))
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(previewPillShape)
                                .background(previewPillBaseBrush)
                                .background(previewPillGlassBrush)
                                .border(0.9.dp, previewPillRimBrush, previewPillShape)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    tint = Color(0xFF6EE7B7),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isBangla) "আয়" else "Income",
                                    color = Color(0xFFF1F0FF),
                                    fontSize = previewPillLabelSp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = inText,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(previewPillShape)
                                .background(previewPillBaseBrush)
                                .background(previewPillGlassBrush)
                                .border(0.9.dp, previewPillRimBrush, previewPillShape)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = null,
                                    tint = Color(0xFFFDA4AF),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isBangla) "ব্যয়" else "Expense",
                                    color = Color(0xFFF1F0FF),
                                    fontSize = previewPillLabelSp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = outText,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Expanded Lower Band Preview (66%-75% frosted glass matching the AppWidget)
            val previewFrostBitmap = remember(isDark, themeItem.primaryColor) {
                WidgetGlassBitmapHelper
                    .getOrCreateFrostedGlassBitmap(
                        isDark = isDark,
                        accentColor = themeItem.primaryColor.toArgb()
                    )
                    .asImageBitmap()
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .background(if (isDark) Color(0x0C0F172A) else Color(0x08FFFFFF))
            ) {
                Image(
                    bitmap = previewFrostBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.matchParentSize()
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = sectionHeading,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("widget_preview_section_heading")
                        )
                        Text(
                            text = if (isBangla) "সব দেখুন" else "See all",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = if (isDark) {
                                    androidx.compose.ui.graphics.lerp(themeItem.primaryColor, Color.White, 0.45f)
                                } else {
                                    themeItem.primaryColor
                                }
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = sectionPreviewPrimary,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (sectionPreviewAmount.isNotBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = sectionPreviewAmount,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildSectionPreviewSummary(
    section: WidgetExpandedSection,
    transactions: List<com.example.data.local.entity.TransactionEntity>,
    budgets: List<com.example.data.local.entity.BudgetEntity>,
    debts: List<com.example.data.local.entity.DebtEntity>,
    accounts: List<AccountEntity>,
    savingsGoals: List<com.example.data.local.entity.SavingsGoalEntity>,
    hideBalance: Boolean,
    currencySymbol: String,
    language: AppLanguage
): Pair<String, String> {
    val isBn = language == AppLanguage.BANGLA
    return when (section) {
        WidgetExpandedSection.LATEST_TRANSACTIONS -> {
            val latest = transactions.maxByOrNull { it.timestamp }
            if (latest == null) {
                (if (isBn) "কোনো লেনদেন নেই" else "No transactions yet") to ""
            } else {
                val title = latest.title.trim().ifBlank { latest.category.trim() }.ifBlank {
                    if (isBn) "লেনদেন" else "Transaction"
                }
                val amt = if (hideBalance) {
                    "${currencySymbol}••••"
                } else {
                    CurrencyFormatter.format(latest.amount, currencySymbol, showSign = false, language = language)
                }
                title to amt
            }
        }
        WidgetExpandedSection.BUDGET -> {
            val budget = budgets.firstOrNull { it.monthlyLimit.isFinite() && it.monthlyLimit > 0.0 }
            if (budget == null) {
                (if (isBn) "কোনো বাজেট সেট করা নেই" else "No budgets set for this month") to ""
            } else {
                val title = budget.name.trim()
                    .ifBlank { budget.subcategoryName.trim() }
                    .ifBlank { budget.categoryName.trim() }
                    .ifBlank { if (isBn) "বাজেট" else "Budget" }
                val amt = if (hideBalance) {
                    "${currencySymbol}••••"
                } else {
                    CurrencyFormatter.format(budget.monthlyLimit, currencySymbol, showSign = false, language = language)
                }
                title to amt
            }
        }
        WidgetExpandedSection.LOAN -> {
            val activeDebt = debts.firstOrNull {
                !it.isSettled && runCatching { calculateDebtRemaining(it) }.getOrDefault(0.0) > 0.0
            }
            if (activeDebt == null) {
                (if (isBn) "কোনো সক্রিয় ঋণ বা পাওনা নেই" else "No active loans or debts") to ""
            } else {
                val rem = runCatching { calculateDebtRemaining(activeDebt) }.getOrDefault(activeDebt.amount)
                val amt = if (hideBalance) {
                    "${currencySymbol}••••"
                } else {
                    CurrencyFormatter.format(rem, currencySymbol, showSign = false, language = language)
                }
                activeDebt.personName.ifBlank { if (isBn) "ঋণ" else "Loan" } to amt
            }
        }
        WidgetExpandedSection.BILLS -> {
            val cc = accounts.firstOrNull {
                !it.isHidden && it.type == AccountType.CREDIT_CARD &&
                    (it.paymentDueDate.isNotBlank() || it.balance < 0.0 || it.minPayment > 0.0)
            }
            val borrowed = debts.firstOrNull {
                it.type == DebtType.BORROWED && !it.isSettled &&
                    runCatching { calculateDebtRemaining(it) }.getOrDefault(0.0) > 0.0
            }
            when {
                cc != null -> {
                    val raw = if (cc.balance < 0.0) kotlin.math.abs(cc.balance) else cc.minPayment
                    val amt = if (hideBalance) "${currencySymbol}••••"
                    else CurrencyFormatter.format(raw.coerceAtLeast(0.0), currencySymbol, showSign = false, language = language)
                    cc.name to amt
                }
                borrowed != null -> {
                    val rem = runCatching { calculateDebtRemaining(borrowed) }.getOrDefault(borrowed.amount)
                    val amt = if (hideBalance) "${currencySymbol}••••"
                    else CurrencyFormatter.format(rem.coerceAtLeast(0.0), currencySymbol, showSign = false, language = language)
                    borrowed.personName to amt
                }
                else -> (if (isBn) "কোনো আসন্ন বিল নেই" else "No upcoming bills due") to ""
            }
        }
        WidgetExpandedSection.SAVINGS_GOALS -> {
            val goal = savingsGoals.firstOrNull()
            if (goal == null) {
                (if (isBn) "এখনো কোনো সঞ্চয় লক্ষ্য নেই" else "No savings goals yet") to ""
            } else {
                val amt = if (hideBalance) {
                    "${currencySymbol}••••"
                } else {
                    CurrencyFormatter.format(goal.savedAmount.coerceAtLeast(0.0), currencySymbol, showSign = false, language = language)
                }
                goal.name to amt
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

package com.example.ui.screens.accounts

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import com.example.ui.components.FlatEditorialIconBadge
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contactless
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.SavingsAccountKind
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.isSavingsAccount
import com.example.data.local.entity.isSpendingEligible
import com.example.data.local.entity.savingsInstallmentAmount
import com.example.data.local.entity.savingsKind
import com.example.data.local.entity.savingsNextDueDateMillis
import com.example.data.local.entity.savingsPaidInstallments
import com.example.data.local.entity.savingsTotalInstallments
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.TransactionType
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.AppSpacing
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CategoryIcon
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.navigation.LocalNavAnimatedVisibilityScope
import com.example.ui.navigation.walletCardSharedBounds
import com.example.ui.screens.plan.AddRecurringCommitmentSheet
import com.example.ui.screens.plan.DpsInstallmentPayBottomSheet
import com.example.ui.screens.plan.RecurringCommitmentRule
import com.example.ui.screens.plan.formatDpsDueDateDisplay
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TransferBlue
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.util.Calendar
import java.util.Locale

enum class AccountTxFilter(val label: String) {
    ALL("All"),
    INCOME("Income"),
    EXPENSES("Expenses"),
    TRANSFERS("Transfers")
}

data class BillingCycleOption(
    val id: String,
    val label: String,
    val dateRange: String = "",
    val billAmount: Double,
    val remainingDue: Double = billAmount,
    val paidAmount: Double = 0.0,
    val isPaid: Boolean,
    val isOverdue: Boolean,
    val dueDate: String,
    val dueEndMillis: Long = 0L,
    val cycleSpend: Double,
    val minPayment: Double,
    val apr: String,
    val refundsApplied: Double = 0.0,
    val statementTotal: Double = (cycleSpend - refundsApplied).coerceAtLeast(0.0),
    val carryoverCreditIn: Double = 0.0,
    val carryoverCreditOut: Double = 0.0,
    val isPartial: Boolean = !isPaid && paidAmount > CREDIT_CARD_DUE_THRESHOLD && remainingDue > CREDIT_CARD_DUE_THRESHOLD,
    val startMillis: Long = 0L,
    val endMillis: Long = 0L
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onEditAccount: (AccountEntity) -> Unit,
    initialAccountId: String? = null,
    enableSharedCardTransition: Boolean = true,
    modifier: Modifier = Modifier
) {
    val accounts by viewModel.accounts.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val subcategories by viewModel.subcategories.collectAsState()
    val recurringRules by viewModel.recurringRules.collectAsState()
    val savingsInstruments by viewModel.savingsInstruments.collectAsState()
    val liveSelectedAccountId by viewModel.selectedAccountId.collectAsState()
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val widgetSettings by viewModel.widgetSettings.collectAsState()
    val isBalanceVisible = !widgetSettings.hideBalance

    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val incomeColor = semanticIncomeColor(isDark)

    // Pin the account ID for this composed detail instance so clearing selectedAccountId
    // on Back never swaps the exiting card to accounts.firstOrNull() mid-transition.
    var pinnedAccountId by remember(initialAccountId) {
        mutableStateOf(initialAccountId ?: liveSelectedAccountId)
    }
    if (initialAccountId == null && !liveSelectedAccountId.isNullOrBlank()) {
        pinnedAccountId = liveSelectedAccountId
    }
    val effectiveAccountId = initialAccountId ?: pinnedAccountId ?: liveSelectedAccountId
    val account = remember(accounts, effectiveAccountId) {
        accounts.firstOrNull { it.id == effectiveAccountId }
            ?: if (effectiveAccountId.isNullOrBlank()) accounts.firstOrNull() else null
    }

    var selectedFilter by remember { mutableStateOf(AccountTxFilter.ALL) }
    var selectedCycleIndex by remember { mutableStateOf(0) }
    var showPayBillDialog by remember { mutableStateOf(false) }
    var showBillingCycleDialog by remember { mutableStateOf(false) }
    var showDpsRecurringSheet by remember { mutableStateOf(false) }
    var editingDpsRecurringRule by remember { mutableStateOf<RecurringCommitmentRule?>(null) }
    var showDpsPaySheet by remember { mutableStateOf(false) }

    BackHandler(enabled = !showPayBillDialog && !showBillingCycleDialog && !showDpsRecurringSheet && !showDpsPaySheet) {
        onBack()
    }

    if (account == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No account selected")
        }
        return
    }

    val isCreditCard = account.type == AccountType.CREDIT_CARD
    val pendingPayBillAccountId by viewModel.pendingPayBillAccountId.collectAsState()
    LaunchedEffect(pendingPayBillAccountId, account.id, isCreditCard) {
        if (pendingPayBillAccountId == account.id) {
            if (isCreditCard) {
                showPayBillDialog = true
            }
            viewModel.consumePendingPayBillAccountId()
        }
    }
    val isDpsAccount = account.savingsKind() == SavingsAccountKind.DPS
    val linkedDpsRule = remember(recurringRules, account.id, isDpsAccount) {
        if (!isDpsAccount) null
        else recurringRules.firstOrNull { it.linkedDpsAccountId == account.id }
    }
    val spendingWallets = remember(accounts) {
        accounts.filter { !it.isHidden && !it.isSavingsAccount() }
    }
    val savingsCategoryName = remember(categories) {
        categories.firstOrNull { !it.isIncome && !it.isTransfer && it.name.contains("Saving", ignoreCase = true) }?.name
            ?: categories.firstOrNull { !it.isIncome && !it.isTransfer }?.name
            ?: "Savings"
    }

    // Filter transactions strictly for this account
    val accountTxs = remember(transactions, account.id) {
        transactions.filter { it.accountId == account.id || it.toAccountId == account.id }
            .sortedByDescending { it.timestamp }
    }

    // Calculate specific stats for this account
    val totalIncome = remember(accountTxs, account.id) {
        accountTxs.filter {
            it.type == TransactionType.INCOME ||
            (it.type == TransactionType.TRANSFER && it.toAccountId == account.id) ||
            (it.type == TransactionType.CC_PAYMENT && it.toAccountId == account.id)
        }.sumOf { it.amount }
    }

    val totalExpense = remember(accountTxs, account.id) {
        accountTxs.filter {
            it.type == TransactionType.EXPENSE ||
            (it.type == TransactionType.TRANSFER && it.accountId == account.id)
        }.sumOf { it.amount }
    }

    val filteredTxs = remember(accountTxs, selectedFilter, account.id, isCreditCard) {
        when (selectedFilter) {
            AccountTxFilter.ALL -> accountTxs
            AccountTxFilter.INCOME -> accountTxs.filter {
                it.type == TransactionType.INCOME || (it.type == TransactionType.TRANSFER && it.toAccountId == account.id)
            }
            AccountTxFilter.EXPENSES -> accountTxs.filter {
                it.type == TransactionType.EXPENSE || (it.type == TransactionType.TRANSFER && it.accountId == account.id)
            }
            AccountTxFilter.TRANSFERS -> accountTxs.filter {
                if (isCreditCard) {
                    it.type == TransactionType.CC_PAYMENT || (it.type == TransactionType.TRANSFER && it.toAccountId == account.id)
                } else {
                    it.type == TransactionType.TRANSFER
                }
            }
        }
    }

    // Group transactions by date
    val groupedTxs = remember(filteredTxs) {
        filteredTxs.groupBy { DateFormatter.formatDateGroup(it.timestamp) }
    }

    val cardColor = remember(account.colorHex) {
        try {
            Color(android.graphics.Color.parseColor(account.colorHex))
        } catch (_: Exception) {
            if (isCreditCard) Color(0xFFEA580C) else Color(0xFF2563EB)
        }
    }

    // Canonical Single-Source-of-Truth Credit Card Ledger Reconciliation
    val ccLedger = remember(account, accountTxs) {
        reconcileCreditCardLedger(
            account = account,
            accountTxs = accountTxs
        )
    }
    val outstandingAmount = ccLedger.creditSpent
    val creditLimit = ccLedger.creditLimit
    val availableCredit = ccLedger.availableCredit
    val utilizationRatio = ccLedger.utilizationRatio
    val utilizationPercent = ccLedger.utilizationPercent
    val billingCycles = ccLedger.cycles
    val upcomingBillAmount = ccLedger.unbilledSpend
    val selectedCycle = billingCycles.getOrNull(selectedCycleIndex) ?: billingCycles.first()
    val overdueCycle = ccLedger.overdueCycle
    val lastPaymentTx = ccLedger.lastPaymentTx

    val listState = viewModel.rememberScreenLazyListState(
        subKey = account.id,
        screenOverride = com.example.ui.SubScreen.ACCOUNT_DETAIL
    )
    val isScreenActive = currentSubScreen == SubScreen.ACCOUNT_DETAIL
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 66.dp,
        extraTopGap = 6.dp,
        bottomNavClearance = 32.dp,
        isActive = isScreenActive
    )

    val navAnimatedScope = LocalNavAnimatedVisibilityScope.current
    val reducedMotion = rememberReducedMotionEnabled()
    val detailEnterModifier = if (enableSharedCardTransition && navAnimatedScope != null && !reducedMotion) {
        with(navAnimatedScope) {
            Modifier.animateEnterExit(
                enter = fadeIn(tween(durationMillis = 240, delayMillis = 40)) +
                    slideInVertically(tween(durationMillis = 260)) { it / 16 },
                exit = fadeOut(tween(durationMillis = 200))
            )
        }
    } else {
        Modifier
    }

    val flowStats = remember(account, accountTxs) {
        computeAccountFlowStats(account = account, accountTxs = accountTxs)
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer,
                    isActive = isScreenActive
                )
                .testTag("account_detail_lazy_column"),
            contentPadding = scrollLayout.contentPadding
        ) {
            // 1. Shared-Element Hero Account Card (shared bounds only when transitioning with Home)
            item(key = "account_hero_card") {
                val heroBoundsModifier = if (enableSharedCardTransition) {
                    Modifier.walletCardSharedBounds(
                        accountId = account.id,
                        cornerRadius = 22.dp
                    )
                } else {
                    Modifier
                }
                HeroAccountCardContent(
                    account = account,
                    isCreditCard = isCreditCard,
                    cardColor = cardColor,
                    outstandingAmount = outstandingAmount,
                    currencySymbol = currencySymbol,
                    language = language,
                    modifier = heroBoundsModifier
                )
            }

            // 2. Quick-Action Pills
            item(key = "account_quick_actions") {
                Column(modifier = detailEnterModifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    AccountQuickActionBar(
                        isCreditCard = isCreditCard,
                        language = language,
                        onAddClick = { viewModel.openAddTransactionForAccount(account.id) },
                        onTransferClick = { viewModel.openTransferFromAccount(account.id) },
                        onPayBillClick = { showPayBillDialog = true },
                        onStatementClick = { showBillingCycleDialog = true }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // 2a. Pay DPS Installment Card (shown for DPS savings accounts)
            if (isDpsAccount) {
                item(key = "account_dps_pay_strip") {
                    val paidInst = account.savingsPaidInstallments()
                    val totalInst = account.savingsTotalInstallments()
                    val isDpsComplete = totalInst > 0 && paidInst >= totalInst
                    val nextDueText = formatDpsDueDateDisplay(
                        nextDueDateMillis = account.savingsNextDueDateMillis(),
                        fallbackRuleDayOfMonth = linkedDpsRule?.dayOfMonth,
                        language = language
                    )
                    val progressLine = buildString {
                        if (totalInst > 0) {
                            val p = CurrencyFormatter.formatNumber(paidInst, language)
                            val t = CurrencyFormatter.formatNumber(totalInst, language)
                            append(if (isBn) "কিস্তি $p/$t" else "Paid $p/$t")
                        } else {
                            val p = CurrencyFormatter.formatNumber(paidInst, language)
                            append(if (isBn) "পরিশোধিত কিস্তি: $p" else "Paid installments: $p")
                        }
                        if (nextDueText != null && !isDpsComplete) {
                            append(" • ")
                            append(if (isBn) "পরবর্তী: $nextDueText" else "Next due: $nextDueText")
                        }
                    }
                    val payTitle = AppStrings.t("pay_installment_label", language)
                    val payCtaText = when {
                        isDpsComplete -> if (isBn) "সম্পন্ন" else "Completed"
                        else -> if (isBn) "পরিশোধ" else "Pay"
                    }
                    Surface(
                        onClick = { if (!isDpsComplete) showDpsPaySheet = true },
                        shape = RoundedCornerShape(18.dp),
                        color = BentoCardDefaults.containerColor(isDark),
                        border = BorderStroke(1.dp, BentoCardDefaults.borderColor(isDark)),
                        modifier = detailEnterModifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .testTag("account_dps_pay_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FlatEditorialIconBadge(
                                icon = Icons.Default.Payments,
                                tint = MaterialTheme.colorScheme.primary,
                                size = 36.dp,
                                iconSize = 18.dp,
                                isDark = isDark
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = payTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = bilingualFontFamily(payTitle, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = progressLine,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(progressLine, OutfitFontFamily),
                                        color = if (isDpsComplete) incomeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                onClick = { if (!isDpsComplete) showDpsPaySheet = true },
                                enabled = !isDpsComplete,
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDpsComplete) {
                                    incomeColor.copy(alpha = if (isDark) 0.20f else 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .testTag("account_dps_pay_btn")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = payCtaText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(payCtaText, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDpsComplete) incomeColor else Color.White
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2b. Recurring DPS Installment Card (shown for DPS savings accounts)
            if (isDpsAccount) {
                item(key = "account_dps_recurring_strip") {
                    val recurringTitle = if (linkedDpsRule != null) {
                        AppStrings.t("manage_dps_recurring", language)
                    } else {
                        AppStrings.t("add_dps_recurring", language)
                    }
                    val recurringSub = if (linkedDpsRule != null) {
                        val dayStr = CurrencyFormatter.formatNumber(linkedDpsRule.dayOfMonth, language)
                        val amtStr = CurrencyFormatter.format(linkedDpsRule.amount, currencySymbol, language = language)
                        if (isBn) "প্রতি মাসের $dayStr তারিখ • $amtStr" else "Monthly on day $dayStr • $amtStr"
                    } else {
                        if (isBn) "মাসিক ডিপিএস কিস্তির রিমাইন্ডার ও ১-ট্যাপ লগ সেট করুন"
                        else "Schedule monthly DPS installment for 1-tap logging"
                    }
                    Surface(
                        onClick = {
                            editingDpsRecurringRule = linkedDpsRule ?: RecurringCommitmentRule(
                                id = "",
                                title = account.name,
                                amount = account.savingsInstallmentAmount(),
                                type = TransactionType.EXPENSE,
                                category = savingsCategoryName,
                                subcategory = "DPS",
                                accountId = spendingWallets.firstOrNull()?.id ?: "",
                                dayOfMonth = Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
                                notes = "",
                                linkedDpsAccountId = account.id
                            )
                            showDpsRecurringSheet = true
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = if (linkedDpsRule != null) {
                            incomeColor.copy(alpha = if (isDark) 0.16f else 0.09f)
                        } else {
                            BentoCardDefaults.containerColor(isDark)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (linkedDpsRule != null) {
                                incomeColor.copy(alpha = if (isDark) 0.35f else 0.25f)
                            } else {
                                BentoCardDefaults.borderColor(isDark)
                            }
                        ),
                        modifier = detailEnterModifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .testTag("account_dps_recurring_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FlatEditorialIconBadge(
                                icon = Icons.Default.Autorenew,
                                tint = incomeColor,
                                size = 36.dp,
                                iconSize = 18.dp,
                                isDark = isDark
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = recurringTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = bilingualFontFamily(recurringTitle, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = recurringSub,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(recurringSub, OutfitFontFamily),
                                        color = if (linkedDpsRule != null) incomeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (linkedDpsRule != null) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

        // ==========================================
        // 3. CREDIT CARD SPECIFIC RICH DASHBOARD
        // ==========================================
        if (isCreditCard) {
            // A. Payment Overdue Banner (only when a cycle has unpaid remaining balance past its due date)
            if (overdueCycle != null) {
                item(key = "cc_overdue_banner") {
                    val activeOverdue = if (selectedCycle.isOverdue) selectedCycle else overdueCycle
                    val overdueAmountText = if (isBalanceVisible) {
                        CurrencyFormatter.format(
                            safeAmount(activeOverdue.remainingDue),
                            currencySymbol,
                            language = language
                        )
                    } else {
                        "$currencySymbol••••"
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ExpenseRed.copy(alpha = if (isDark) 0.14f else 0.08f),
                            border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.24f)),
                            onClick = {
                                val targetIndex = billingCycles.indexOfFirst { it.id == activeOverdue.id }
                                if (targetIndex >= 0 && targetIndex != selectedCycleIndex) {
                                    selectedCycleIndex = targetIndex
                                } else {
                                    showPayBillDialog = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cc_payment_overdue_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = ExpenseRed.copy(alpha = 0.18f),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = "Payment overdue",
                                            tint = ExpenseRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Payment Overdue",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = ExpenseRed
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "${activeOverdue.label} bill ($overdueAmountText) past due. Pay now to avoid interest & late fees.",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                            fontSize = 11.5.sp,
                                            lineHeight = 15.sp
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // B. Credit Utilization Section
            item(key = "cc_credit_utilization") {
                val utilColor = if (utilizationPercent > 70) {
                    ExpenseRed
                } else if (utilizationPercent > 30) {
                    Color(0xFFEA580C)
                } else {
                    IncomeGreen
                }
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    cornerRadius = BentoCardDefaults.CompactCornerRadius,
                    isDarkTheme = isDark
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Credit utilization",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = utilColor.copy(alpha = if (isDark) 0.18f else 0.12f)
                            ) {
                                Text(
                                    text = "$utilizationPercent%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum",
                                        color = utilColor
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LinearProgressIndicator(
                            progress = { utilizationRatio.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = utilColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.35f else 0.45f)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // 3 numbers row: Spent | Available | Limit
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Spent",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1
                                )
                                Text(
                                    text = if (isBalanceVisible) {
                                        CurrencyFormatter.format(safeAmount(ccLedger.creditSpent), currencySymbol, language = language)
                                    } else {
                                        "$currencySymbol••••"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = ExpenseRed,
                                        fontSize = 13.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(BentoCardDefaults.borderColor(isDark))
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isBn) "অব্যবহৃত" else "Available",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(if (isBn) "অব্যবহৃত" else "Available", OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1
                                )
                                Text(
                                    text = if (isBalanceVisible) {
                                        CurrencyFormatter.format(safeAmount(availableCredit), currencySymbol, language = language)
                                    } else {
                                        "$currencySymbol••••"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = IncomeGreen,
                                        fontSize = 13.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(BentoCardDefaults.borderColor(isDark))
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = if (isBn) "লিমিট" else "Limit",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(if (isBn) "লিমিট" else "Limit", OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1
                                )
                                Text(
                                    text = if (isBalanceVisible) {
                                        CurrencyFormatter.format(safeAmount(creditLimit), currencySymbol, language = language)
                                    } else {
                                        "$currencySymbol••••"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 13.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // C. Billing Cycles Horizontal Chips
            item(key = "cc_billing_cycles_chips") {
                val sectionTitle = if (isBn) "বিলিং সাইকেল" else "Billing cycles"
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AppSpacing.sectionGap)
                ) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bilingualFontFamily(sectionTitle, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier.padding(
                            start = AppSpacing.screenHorizontal,
                            end = AppSpacing.screenHorizontal,
                            bottom = AppSpacing.headerToCardGap
                        )
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = AppSpacing.screenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(billingCycles.indices.toList()) { index ->
                            val cycle = billingCycles[index]
                            val isSelected = selectedCycleIndex == index
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else BentoCardDefaults.containerColor(isDark),
                                shadowElevation = 0.dp,
                                border = if (isSelected) null else BentoCardDefaults.borderStroke(isDark),
                                onClick = { selectedCycleIndex = index },
                                modifier = Modifier.testTag("billing_cycle_chip_${cycle.id}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cycle.label,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = bilingualFontFamily(cycle.label, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // D. Selected Billing Cycle Card (single unified Bento card, zero nested boxes)
            item(key = "cc_selected_billing_cycle") {
                val safeRemainingDue = safeAmount(selectedCycle.remainingDue).coerceAtLeast(0.0)
                val safePaidAmount = safeAmount(selectedCycle.paidAmount).coerceAtLeast(0.0)
                val safeRefundsApplied = safeAmount(selectedCycle.refundsApplied).coerceAtLeast(0.0)
                val safeCycleSpend = safeAmount(selectedCycle.cycleSpend).coerceAtLeast(0.0)
                val safeUpcomingBill = safeAmount(upcomingBillAmount).coerceAtLeast(0.0)
                val headlineAmount = if (selectedCycle.isPaid) 0.0 else safeRemainingDue
                val cycleStatusColor = when {
                    selectedCycle.isPaid -> incomeColor
                    selectedCycle.isOverdue -> ExpenseRed
                    selectedCycle.isPartial -> Color(0xFFD97706)
                    else -> Color(0xFFF97316)
                }

                val shortDateRange = remember(selectedCycle.dateRange) {
                    selectedCycle.dateRange.replace(" - ", " – ")
                }
                val shortDueDate = remember(selectedCycle.dueDate) {
                    selectedCycle.dueDate.replace(Regex("\\s+\\d{4}$"), "").trim()
                }
                val cycleTitle = selectedCycle.label
                val statusLabel = when {
                    selectedCycle.isPaid -> if (isBn) "পরিশোধিত" else "PAID"
                    selectedCycle.isOverdue -> if (isBn) "বকেয়া" else "OVERDUE"
                    selectedCycle.isPartial -> if (isBn) "আংশিক" else "PARTIAL"
                    else -> if (isBn) "প্রদেয়" else "DUE"
                }
                val formattedHeadline = if (isBalanceVisible) {
                    CurrencyFormatter.format(headlineAmount, currencySymbol, language = language)
                } else {
                    "$currencySymbol••••"
                }

                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.screenHorizontal)
                        .padding(
                            top = AppSpacing.headerToCardGap,
                            bottom = AppSpacing.sectionGap
                        ),
                    cornerRadius = BentoCardDefaults.CornerRadius,
                    isDarkTheme = isDark
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = AppSpacing.cardPaddingHorizontal,
                                vertical = AppSpacing.cardPaddingVertical
                            ),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                    ) {
                        // Top row: Cycle label + date range left, status badge flush right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = AppSpacing.rowGap),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = cycleTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = bilingualFontFamily(cycleTitle, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (shortDateRange.isNotBlank()) {
                                    Text(
                                        text = shortDateRange,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(shortDateRange, OutfitFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.5.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = cycleStatusColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                                border = BorderStroke(1.dp, cycleStatusColor.copy(alpha = 0.26f)),
                                modifier = Modifier.testTag("cc_cycle_status_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            selectedCycle.isPaid -> Icons.Default.CheckCircle
                                            selectedCycle.isOverdue -> Icons.Default.Warning
                                            else -> Icons.Default.Info
                                        },
                                        contentDescription = null,
                                        tint = cycleStatusColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(statusLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.5.sp,
                                            color = cycleStatusColor
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Primary remaining statement balance in crisp tabular numerals
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = formattedHeadline,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = bilingualFontFamily(formattedHeadline, OutfitFontFamily),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 24.sp,
                                    fontFeatureSettings = "tnum",
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val dueSubtitle = when {
                                selectedCycle.isPaid -> if (isBn) "স্টেটমেন্ট পরিশোধিত" else "Statement settled"
                                shortDueDate.isBlank() -> null
                                isBn && selectedCycle.isOverdue -> "বকেয়া $shortDueDate"
                                isBn -> "শেষ তারিখ $shortDueDate"
                                selectedCycle.isOverdue -> "Was due $shortDueDate"
                                else -> "Due $shortDueDate"
                            }
                            if (dueSubtitle != null) {
                                Text(
                                    text = dueSubtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(dueSubtitle, OutfitFontFamily),
                                        color = when {
                                            selectedCycle.isPaid -> incomeColor
                                            selectedCycle.isOverdue -> ExpenseRed
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontSize = 11.5.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(
                            color = BentoCardDefaults.borderColor(isDark),
                            thickness = 1.dp
                        )

                        // Canonical 2-column summary row: Statement (remaining) | Cycle spend (gross)
                        val leftLabel = if (isBn) "স্টেটমেন্ট" else "Statement"
                        val rightLabel = if (isBn) "সাইকেল খরচ" else "Cycle spend"
                        val formattedLeftAmount = if (isBalanceVisible) {
                            CurrencyFormatter.format(safeRemainingDue, currencySymbol, language = language)
                        } else {
                            "$currencySymbol••••"
                        }
                        val formattedRightAmount = if (isBalanceVisible) {
                            CurrencyFormatter.format(safeCycleSpend, currencySymbol, language = language)
                        } else {
                            "$currencySymbol••••"
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = leftLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(leftLabel, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.5.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formattedLeftAmount,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = bilingualFontFamily(formattedLeftAmount, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedCycle.isPaid) incomeColor else MaterialTheme.colorScheme.primary,
                                        fontSize = 14.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .width(1.dp)
                                    .height(28.dp)
                                    .background(BentoCardDefaults.borderColor(isDark))
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = rightLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(rightLabel, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.5.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formattedRightAmount,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = bilingualFontFamily(formattedRightAmount, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Payments applied inside/towards this cycle (canonical breakdown)
                        if (safePaidAmount > CREDIT_CARD_DUE_THRESHOLD) {
                            HorizontalDivider(
                                color = BentoCardDefaults.borderColor(isDark),
                                thickness = 1.dp
                            )
                            val appliedLabel = if (isBn) "এই সাইকেলে পরিশোধ" else "Payments applied"
                            val formattedApplied = if (isBalanceVisible) {
                                CurrencyFormatter.format(safePaidAmount, currencySymbol, language = language)
                            } else {
                                "$currencySymbol••••"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = appliedLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(appliedLabel, OutfitFontFamily),
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(AppSpacing.rowGap))
                                Text(
                                    text = formattedApplied,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(formattedApplied, OutfitFontFamily),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                        color = incomeColor
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        // Refunds / reversals applied in this cycle
                        if (safeRefundsApplied > CREDIT_CARD_DUE_THRESHOLD) {
                            HorizontalDivider(
                                color = BentoCardDefaults.borderColor(isDark),
                                thickness = 1.dp
                            )
                            val refundLabel = if (isBn) "রিফান্ড" else "Refunds"
                            val formattedRefund = if (isBalanceVisible) {
                                "-${CurrencyFormatter.format(safeRefundsApplied, currencySymbol, language = language)}"
                            } else {
                                "$currencySymbol••••"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = refundLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(refundLabel, OutfitFontFamily),
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(AppSpacing.rowGap))
                                Text(
                                    text = formattedRefund,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(formattedRefund, OutfitFontFamily),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                        color = incomeColor
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        HorizontalDivider(
                            color = BentoCardDefaults.borderColor(isDark),
                            thickness = 1.dp
                        )

                        // Compact metadata row: Unbilled (no pill border)
                        val unbilledLabel = if (isBn) "আনবিল্ড" else "Unbilled"
                        val formattedUnbilled = if (isBalanceVisible) {
                            CurrencyFormatter.format(safeUpcomingBill, currencySymbol, language = language)
                        } else {
                            "$currencySymbol••••"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = unbilledLabel,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(unbilledLabel, OutfitFontFamily),
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(AppSpacing.rowGap))
                            Text(
                                text = formattedUnbilled,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(formattedUnbilled, OutfitFontFamily),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1
                            )
                        }

                        // Compact metadata row: Last paid (only shown when a real payment exists, no pill border)
                        if (lastPaymentTx != null) {
                            HorizontalDivider(
                                color = BentoCardDefaults.borderColor(isDark),
                                thickness = 1.dp
                            )
                            val lastPayDateText = remember(lastPaymentTx.timestamp, language) {
                                val raw = DateFormatter.formatDayMonth(lastPaymentTx.timestamp, language)
                                if (language == AppLanguage.BANGLA) raw else raw.trimStart('0')
                            }
                            val lastPayLabel = if (isBn) "সর্বশেষ পরিশোধ · $lastPayDateText" else "Last paid · $lastPayDateText"
                            val lastPayAmtText = if (isBalanceVisible) {
                                CurrencyFormatter.format(safeAmount(lastPaymentTx.amount), currencySymbol, language = language)
                            } else {
                                "$currencySymbol••••"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = lastPayLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(lastPayLabel, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = incomeColor,
                                        fontSize = 12.5.sp
                                    ),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(AppSpacing.rowGap))
                                Text(
                                    text = lastPayAmtText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(lastPayAmtText, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                        color = incomeColor,
                                        fontSize = 13.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // E. Credit Card Quick Action Note (Pay bill & Statement pills reside directly under hero card)

            // F. 3 Summary Stat Pills for Credit Card (Paid, Expenses, Due)
            item(key = "cc_summary_metrics") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .testTag("cc_summary_metrics"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TranslucentCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 16.dp,
                        isDarkTheme = isDark
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val paidTileLabel = if (isBn) "পরিশোধিত" else "Paid"
                            Text(
                                text = paidTileLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(paidTileLabel, OutfitFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isBalanceVisible) {
                                    formatCompactMoney(safeAmount(ccLedger.totalPaid), currencySymbol)
                                } else {
                                    "$currencySymbol••••"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = IncomeGreen,
                                    fontSize = 14.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    TranslucentCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 16.dp,
                        isDarkTheme = isDark
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val expTileLabel = if (isBn) "খরচ" else "Expenses"
                            Text(
                                text = expTileLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(expTileLabel, OutfitFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isBalanceVisible) {
                                    formatCompactMoney(safeAmount(ccLedger.totalExpenses), currencySymbol)
                                } else {
                                    "$currencySymbol••••"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = ExpenseRed,
                                    fontSize = 14.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    TranslucentCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 16.dp,
                        isDarkTheme = isDark
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val dueTileLabel = if (isBn) "বকেয়া" else "Due"
                            Text(
                                text = dueTileLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(dueTileLabel, OutfitFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isBalanceVisible) {
                                    formatCompactMoney(safeAmount(ccLedger.totalDue), currencySymbol)
                                } else {
                                    "$currencySymbol••••"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 14.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // G. Filter Chips for Credit Card: [All] [Expenses] [Payments] + Entries Period Totals Row
            item(key = "cc_filters") {
                Column(modifier = detailEnterModifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val ccFilters = listOf(
                            AccountTxFilter.ALL to AppStrings.t("all_filter", language),
                            AccountTxFilter.EXPENSES to AppStrings.t("expenses", language),
                            AccountTxFilter.TRANSFERS to AppStrings.t("payments_filter", language)
                        )
                        ccFilters.forEach { (filter, label) ->
                            val isSelected = selectedFilter == filter
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedFilter = filter },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White,
                                    containerColor = BentoCardDefaults.containerColor(isDark),
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(16.dp),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = if (isSelected) MaterialTheme.colorScheme.primary else BentoCardDefaults.borderColor(isDark)
                                )
                            )
                        }
                    }

                    AccountEntriesSummaryRow(
                        filteredTxs = filteredTxs,
                        accountId = account.id,
                        currencySymbol = currencySymbol,
                        language = language
                    )
                }
            }
        } else {
            // ==========================================
            // DEBIT CARD, CASH, MFS: MONTHLY FLOW & 90-DAY SPARKLINE CARD
            // (NO Balance Check Banner)
            // ==========================================
            item(key = "account_monthly_flow_sparkline") {
                AccountMonthlyFlowSparklineCard(
                    stats = flowStats,
                    currencySymbol = currencySymbol,
                    language = language,
                    accentColor = cardColor,
                    modifier = detailEnterModifier
                )
            }

            // Filter Chips + Entries Summary Row for standard accounts
            item(key = "account_standard_filters") {
                Column(modifier = detailEnterModifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccountTxFilter.values().forEach { filter ->
                            val isSelected = selectedFilter == filter
                            val chipLabel = when (filter) {
                                AccountTxFilter.ALL -> AppStrings.t("all_filter", language)
                                AccountTxFilter.INCOME -> AppStrings.t("income", language)
                                AccountTxFilter.EXPENSES -> AppStrings.t("expenses", language)
                                AccountTxFilter.TRANSFERS -> AppStrings.t("transfers", language)
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedFilter = filter },
                                label = {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White,
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(20.dp),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                            )
                        }
                    }

                    AccountEntriesSummaryRow(
                        filteredTxs = filteredTxs,
                        accountId = account.id,
                        currencySymbol = currencySymbol,
                        language = language
                    )
                }
            }
        }

        // ==========================================
        // 4. TRANSACTION HISTORY LIST
        // ==========================================
        if (groupedTxs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = AppStrings.t("no_transactions_found", language),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        )
                        Text(
                            text = AppStrings.t("tap_plus_to_add_tx", language),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f)
                            )
                        )
                    }
                }
            }
        } else {
            groupedTxs.forEach { (dateHeader, txsInDate) ->
                item {
                    Text(
                        text = DateFormatter.localizeText(dateHeader, language),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                            letterSpacing = 0.8.sp,
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                    )
                }

                item {
                    TranslucentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        cornerRadius = 20.dp
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp, horizontal = 14.dp)) {
                            txsInDate.forEachIndexed { index, tx ->
                                AccountTransactionRow(
                                    tx = tx,
                                    account = account,
                                    currencySymbol = currencySymbol,
                                    enableSubcategories = extendedSettings.enableSubcategories,
                                    onClick = {
                                        viewModel.transactionToEdit.value = tx
                                        viewModel.openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
                                    }
                                )
                                if (index < txsInDate.size - 1) {
                                    Spacer(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(0.6.dp)
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

        val headerBtnBg = if (isDark) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        } else {
            Color.White.copy(alpha = 0.85f)
        }
        val headerBtnBorder = BorderStroke(1.dp, if (isDark) Color(0x33FFFFFF) else Color(0xFFE2E8F0))
        val headerBtnElevation = if (isDark) 0.dp else 1.dp

        // Fixed Pinned Shared Liquid Glass Top Action Bar (< Back, Title, +, ✎)
        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            modifier = Modifier.zIndex(10f),
            testTag = "account_detail_pinned_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = headerBtnBg,
                    border = headerBtnBorder,
                    shadowElevation = headerBtnElevation,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("account_detail_back_button"),
                    onClick = onBack
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = account.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = bilingualFontFamily(account.name, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 18.sp
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Quick add transaction for this account (+)
                    Surface(
                        shape = CircleShape,
                        color = headerBtnBg,
                        border = headerBtnBorder,
                        shadowElevation = headerBtnElevation,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("account_detail_add_tx_button"),
                        onClick = { viewModel.openAddTransactionForAccount(account.id) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Transaction to Account",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Edit Account Button (✎)
                    Surface(
                        shape = CircleShape,
                        color = headerBtnBg,
                        border = headerBtnBorder,
                        shadowElevation = headerBtnElevation,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("account_detail_edit_account_button"),
                        onClick = { onEditAccount(account) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Account",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDpsRecurringSheet) {
        AddRecurringCommitmentSheet(
            accounts = accounts,
            categories = categories,
            subcategories = subcategories,
            savingsInstruments = savingsInstruments,
            currencySymbol = currencySymbol,
            language = language,
            editingRule = editingDpsRecurringRule,
            onDismiss = {
                showDpsRecurringSheet = false
                editingDpsRecurringRule = null
            },
            onSave = { rule ->
                viewModel.saveRecurringRule(rule)
                showDpsRecurringSheet = false
                editingDpsRecurringRule = null
            }
        )
    }

    // Pay Credit Card Bill Bottom Sheet
    if (showPayBillDialog) {
        val nonCcAccounts = remember(accounts) {
            accounts.filter { it.type != AccountType.CREDIT_CARD && it.isSpendingEligible() }
        }
        val statementDueTarget = if (selectedCycle.remainingDue > CREDIT_CARD_DUE_THRESHOLD) {
            selectedCycle.remainingDue
        } else {
            billingCycles.firstOrNull { it.remainingDue > CREDIT_CARD_DUE_THRESHOLD }?.remainingDue ?: 0.0
        }

        PayCreditCardBillSheet(
            creditCardAccount = account,
            sourceAccounts = nonCcAccounts,
            outstandingAmount = ccLedger.totalDue,
            statementDueTarget = statementDueTarget,
            currencySymbol = currencySymbol,
            language = language,
            onDismiss = { showPayBillDialog = false },
            onConfirmPayment = { fromAccountId, amount, note ->
                viewModel.recordCreditCardPayment(
                    fromAccountId = fromAccountId,
                    creditCardId = account.id,
                    amount = amount,
                    note = note
                )
                showPayBillDialog = false
            }
        )
    }

    // View Billing Cycle Details Dialog
    if (showBillingCycleDialog) {
        val statusText = when {
            selectedCycle.isPaid -> if (isBn) "পরিশোধিত" else "Paid"
            selectedCycle.isOverdue -> if (isBn) "বকেয়া" else "Overdue"
            selectedCycle.isPartial -> if (isBn) "আংশিক" else "Partial"
            else -> if (isBn) "প্রদেয়" else "Due"
        }
        val statusColor = when {
            selectedCycle.isPaid -> incomeColor
            selectedCycle.isOverdue -> ExpenseRed
            selectedCycle.isPartial -> Color(0xFFD97706)
            else -> Color(0xFFF97316)
        }

        AlertDialog(
            onDismissRequest = { showBillingCycleDialog = false },
            containerColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else Color(0xFFF4F6F9),
            shape = RoundedCornerShape(28.dp),
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = account.name,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Text(
                            text = selectedCycle.label,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(statusText, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Summary Card (Bento Style)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = BentoCardDefaults.containerColor(isDark),
                        shadowElevation = 1.dp,
                        border = BorderStroke(1.dp, BentoCardDefaults.borderColor(isDark))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBn) "বকেয়া স্টেটমেন্ট" else "Statement Balance",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = bilingualFontFamily(if (isBn) "বকেয়া স্টেটমেন্ট" else "Statement Balance", OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                                Text(
                                    text = if (isBalanceVisible) {
                                        CurrencyFormatter.format(selectedCycle.remainingDue, currencySymbol, language = language)
                                    } else {
                                        "$currencySymbol••••"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                        color = if (selectedCycle.isPaid) incomeColor else MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBn) "সাইকেল সময়কাল" else "Cycle Date Range",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = bilingualFontFamily(if (isBn) "সাইকেল সময়কাল" else "Cycle Date Range", OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                                Text(
                                    text = selectedCycle.dateRange.ifBlank { selectedCycle.label },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBn) "শেষ তারিখ" else "Due Date",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = bilingualFontFamily(if (isBn) "শেষ তারিখ" else "Due Date", OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                                Text(
                                    text = selectedCycle.dueDate,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, color = if (selectedCycle.isOverdue) ExpenseRed else MaterialTheme.colorScheme.onSurface)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBn) "সাইকেল খরচ" else "Total Cycle Spend",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = bilingualFontFamily(if (isBn) "সাইকেল খরচ" else "Total Cycle Spend", OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                                Text(
                                    text = if (isBalanceVisible) {
                                        CurrencyFormatter.format(selectedCycle.cycleSpend, currencySymbol, language = language)
                                    } else {
                                        "$currencySymbol••••"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum",
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }

                            if (selectedCycle.paidAmount > CREDIT_CARD_DUE_THRESHOLD) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isBn) "পরিশোধিত" else "Payments Applied",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = bilingualFontFamily(if (isBn) "পরিশোধিত" else "Payments Applied", OutfitFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                    Text(
                                        text = if (isBalanceVisible) {
                                            CurrencyFormatter.format(selectedCycle.paidAmount, currencySymbol, language = language)
                                        } else {
                                            "$currencySymbol••••"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                            color = incomeColor
                                        )
                                    )
                                }
                            }

                            if (selectedCycle.refundsApplied > CREDIT_CARD_DUE_THRESHOLD) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isBn) "রিফান্ড" else "Refunds",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = bilingualFontFamily(if (isBn) "রিফান্ড" else "Refunds", OutfitFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                    Text(
                                        text = if (isBalanceVisible) {
                                            "-${CurrencyFormatter.format(selectedCycle.refundsApplied, currencySymbol, language = language)}"
                                        } else {
                                            "$currencySymbol••••"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum",
                                            color = incomeColor
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Share PDF Statement action button
                    OutlinedButton(
                        onClick = {
                            shareCreditCardStatement(
                                context = context,
                                account = account,
                                cycle = selectedCycle,
                                accountTxs = accountTxs,
                                currencySymbol = currencySymbol,
                                language = language
                            )
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppStrings.t("share_statement", language),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showBillingCycleDialog = false },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            },
            dismissButton = {}
        )
    }

    if (showDpsPaySheet && isDpsAccount) {
        val walletChoices = remember(spendingWallets, accounts, account.id) {
            spendingWallets.ifEmpty { accounts.filter { !it.isHidden && it.id != account.id } }
        }
        val preferredWalletId = remember(linkedDpsRule, walletChoices) {
            linkedDpsRule?.accountId?.takeIf { id -> walletChoices.any { it.id == id } }
                ?: walletChoices.firstOrNull()?.id
        }
        DpsInstallmentPayBottomSheet(
            dpsTitle = account.name,
            defaultInstallmentAmount = account.savingsInstallmentAmount(),
            paidInstallments = account.savingsPaidInstallments(),
            totalInstallments = account.savingsTotalInstallments(),
            nextDueDateMillis = account.savingsNextDueDateMillis(),
            fallbackRuleDayOfMonth = linkedDpsRule?.dayOfMonth,
            accounts = walletChoices,
            defaultAccountId = preferredWalletId,
            currencySymbol = currencySymbol,
            language = language,
            isDark = isDark,
            accent = MaterialTheme.colorScheme.primary,
            isDps = true,
            onDismiss = { showDpsPaySheet = false },
            onConfirm = { amount, note, selectedAccount ->
                viewModel.payDpsAccountInstallment(
                    dpsAccountId = account.id,
                    sourceAccountId = selectedAccount?.id,
                    amount = amount,
                    note = note
                )
                showDpsPaySheet = false
            }
        )
    }
}

@Composable
private fun HeroAccountCardContent(
    account: AccountEntity,
    isCreditCard: Boolean,
    cardColor: Color,
    outstandingAmount: Double,
    currencySymbol: String,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val model = remember(account, cardColor, isCreditCard, outstandingAmount) {
        account.toCardVisualModel().copy(
            baseColor = cardColor,
            balance = if (isCreditCard) outstandingAmount else account.balance
        )
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        val cardWidth = maxWidth.coerceAtMost(380.dp)
        val cardHeight = resolveLargePaymentCardHeight(cardWidth)
        HishabPatiAccountCard(
            model = model,
            currencySymbol = currencySymbol,
            language = language,
            cornerRadius = 22.dp,
            shadowElevation = 6.dp,
            cardDesignOverride = account.cardDesignOverride(),
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
        )
    }
}

@Composable
private fun AccountTransactionRow(
    tx: TransactionEntity,
    account: AccountEntity,
    currencySymbol: String,
    enableSubcategories: Boolean = true,
    onClick: () -> Unit
) {
    val isIncoming = tx.type == TransactionType.INCOME ||
            (tx.type == TransactionType.TRANSFER && tx.toAccountId == account.id) ||
            (tx.type == TransactionType.CC_PAYMENT && tx.toAccountId == account.id)

    val isTransfer = tx.type == TransactionType.TRANSFER || tx.type == TransactionType.CC_PAYMENT

    val amountColor = when {
        isIncoming -> IncomeGreen
        isTransfer -> TransferBlue
        else -> MaterialTheme.colorScheme.onBackground
    }

    val amountPrefix = if (isIncoming) "+" else "-"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIcon(
            iconName = when {
                tx.type == TransactionType.CC_PAYMENT -> "credit_card"
                isTransfer -> "compare_arrows"
                tx.type == TransactionType.INCOME -> "payments"
                else -> "category"
            },
            colorHex = when {
                tx.type == TransactionType.CC_PAYMENT -> "#10B981"
                isIncoming -> "#10B981"
                isTransfer -> "#3B82F6"
                else -> "#6366F1"
            },
            size = 42.dp
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.title.ifBlank { tx.category },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )

            val subtitleText = listOfNotNull(
                if (enableSubcategories && tx.subcategory.isNotBlank()) tx.subcategory else tx.category,
                DateFormatter.formatTime(tx.timestamp)
            ).joinToString(" · ")

            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                    fontSize = 11.sp
                )
            )
        }

        Text(
            text = "$amountPrefix${CurrencyFormatter.format(tx.amount, currencySymbol)}",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                color = amountColor,
                fontSize = 14.sp
            )
        )
    }
}

private fun safeAmount(amount: Double?): Double =
    if (amount != null && amount.isFinite()) amount else 0.0

private fun formatCompactMoney(amount: Double, symbol: String): String {
    val safe = safeAmount(amount)
    val abs = kotlin.math.abs(safe)
    val text = when {
        abs >= 10000000 -> String.format(Locale.US, "%.2fCr", abs / 10000000.0)
        abs >= 1000000 -> String.format(Locale.US, "%.2fM", abs / 1000000.0)
        abs >= 1000 -> String.format(Locale.US, "%.1fK", abs / 1000.0)
        else -> String.format(Locale.US, "%.0f", abs)
    }
    return "$symbol$text"
}

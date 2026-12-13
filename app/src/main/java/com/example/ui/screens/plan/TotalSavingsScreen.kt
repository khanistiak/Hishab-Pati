package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.SavingsAccountKind
import com.example.data.local.entity.isSavingsAccount
import com.example.data.local.entity.savingsInstallmentAmount
import com.example.data.local.entity.savingsKind
import com.example.data.local.entity.savingsMaturityDate
import com.example.data.local.entity.savingsMaturityValue
import com.example.data.local.entity.savingsNextDueDateMillis
import com.example.data.local.entity.savingsPaidInstallments
import com.example.data.local.entity.savingsProfitRate
import com.example.data.local.entity.savingsTenureMonths
import com.example.data.local.entity.savingsTotalInstallments
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.SavingsInstrument
import com.example.data.model.SavingsInstrumentType
import com.example.data.model.SavingsProviderType
import com.example.data.model.TransactionType
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.navigation.rememberScreenLazyListState
import com.example.ui.theme.CardBackgroundDark
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.util.Calendar
import java.util.Locale

private enum class TotalSavingsFilter(val labelEn: String, val labelBn: String) {
    ALL("All", "সব"),
    DPS("DPS", "ডিপিএস"),
    FDR("FDR", "এফডিআর"),
    SANCHOYPOTRO("Sanchoypotro", "সঞ্চয়পত্র")
}

private data class UnifiedSavingsEntry(
    val id: String,
    val kind: SavingsAccountKind,
    val isMfs: Boolean,
    val providerName: String,
    val title: String,
    val last4: String,
    val currentBalance: Double,
    val installmentAmount: Double,
    val maturityValue: Double,
    val maturityDateRaw: String,
    val profitRate: Double,
    val tenureMonths: Int,
    val paidInstallments: Int = 0,
    val totalInstallments: Int = 0,
    val nextDueDateMillis: Long? = null,
    val includeInTotal: Boolean,
    val colorHex: String,
    val backingAccount: AccountEntity? = null,
    val backingInstrument: SavingsInstrument? = null
) {
    fun effectiveTargetAmount(): Double {
        if (maturityValue > 0.0) return maturityValue
        if (kind == SavingsAccountKind.DPS && installmentAmount > 0.0 && tenureMonths > 0) {
            return installmentAmount * tenureMonths
        }
        return 0.0
    }

    fun progressFraction(): Float {
        val target = effectiveTargetAmount()
        if (target > 0.0) {
            return (currentBalance / target).toFloat().coerceIn(0f, 1f)
        }
        if (totalInstallments > 0) {
            return (paidInstallments.toFloat() / totalInstallments.toFloat()).coerceIn(0f, 1f)
        }
        return 0f
    }

    fun kindDisplayLabel(language: AppLanguage): String {
        val isBn = language == AppLanguage.BANGLA
        return when (kind) {
            SavingsAccountKind.SANCHOYPOTRO -> if (isBn) "সঞ্চয়পত্র" else "Sanchoypotro"
            SavingsAccountKind.FDR -> if (isBn) "এফডিআর" else "FDR"
            SavingsAccountKind.DPS -> if (isBn) "ডিপিএস" else "DPS"
            SavingsAccountKind.NONE -> if (isBn) "সঞ্চয়" else "Savings"
        }
    }
}

@Composable
fun TotalSavingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    var editingDpsRecurringRule by remember { mutableStateOf<RecurringCommitmentRule?>(null) }
    var showDpsRecurringSheet by remember { mutableStateOf(false) }
    var payingDpsEntry by remember { mutableStateOf<UnifiedSavingsEntry?>(null) }

    BackHandler(
        enabled = currentSubScreen == SubScreen.TOTAL_SAVINGS && !showDpsRecurringSheet && payingDpsEntry == null,
        onBack = onBack
    )

    val accounts by viewModel.accounts.collectAsState()
    val instruments by viewModel.savingsInstruments.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val subcategories by viewModel.subcategories.collectAsState()
    val recurringRules by viewModel.recurringRules.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val incomeColor = semanticIncomeColor(isDark)
    val primary = MaterialTheme.colorScheme.primary
    val primaryGradient = LocalPrimaryCtaGradient.current

    var selectedFilter by remember { mutableStateOf(TotalSavingsFilter.ALL) }
    var hideAmounts by remember { mutableStateOf(false) }

    val maskedText = "••••••"
    fun displayMoney(amount: Double): String {
        return if (hideAmounts) maskedText
        else CurrencyFormatter.format(amount, currencySymbol, language = language)
    }

    val unifiedEntries = remember(accounts, instruments) {
        val fromAccounts = accounts
            .filter { !it.isHidden && it.isSavingsAccount() }
            .map { acc ->
                UnifiedSavingsEntry(
                    id = "acc_${acc.id}",
                    kind = acc.savingsKind(),
                    isMfs = acc.type == AccountType.MFS,
                    providerName = acc.institution.trim(),
                    title = acc.name.ifBlank { acc.institution.ifBlank { "Savings" } },
                    last4 = acc.accountNumberLast4,
                    currentBalance = acc.balance.coerceAtLeast(0.0),
                    installmentAmount = acc.savingsInstallmentAmount(),
                    maturityValue = acc.savingsMaturityValue(),
                    maturityDateRaw = acc.savingsMaturityDate(),
                    profitRate = acc.savingsProfitRate(),
                    tenureMonths = acc.savingsTenureMonths(),
                    paidInstallments = acc.savingsPaidInstallments(),
                    totalInstallments = acc.savingsTotalInstallments(),
                    nextDueDateMillis = acc.savingsNextDueDateMillis(),
                    includeInTotal = acc.includeInTotal,
                    colorHex = acc.colorHex,
                    backingAccount = acc
                )
            }
        val fromLegacyInstruments = instruments.map { inst ->
            UnifiedSavingsEntry(
                id = "si_${inst.id}",
                kind = if (inst.instrumentType == SavingsInstrumentType.DPS) SavingsAccountKind.DPS else SavingsAccountKind.FDR,
                isMfs = inst.providerType == SavingsProviderType.MFS,
                providerName = inst.providerName.trim(),
                title = inst.title.ifBlank {
                    if (inst.providerName.isNotBlank()) "${inst.providerName} ${inst.instrumentType.name}"
                    else inst.instrumentType.name
                },
                last4 = inst.accountNumberLast4,
                currentBalance = inst.depositedAmount.coerceAtLeast(0.0),
                installmentAmount = inst.installmentAmount.coerceAtLeast(0.0),
                maturityValue = inst.totalAmount.coerceAtLeast(0.0),
                maturityDateRaw = inst.maturityDateStr.ifBlank {
                    inst.maturityDateMillis?.let {
                        java.text.SimpleDateFormat("dd MMM yyyy", Locale.US).format(java.util.Date(it))
                    }.orEmpty()
                },
                profitRate = inst.interestRate.coerceAtLeast(0.0),
                tenureMonths = inst.tenureMonths,
                paidInstallments = inst.effectivePaidInstallments(),
                totalInstallments = inst.effectiveTotalInstallments(),
                nextDueDateMillis = inst.nextDueDateMillis,
                includeInTotal = inst.includeInTotal,
                colorHex = inst.resolvedColorHex(),
                backingInstrument = inst
            )
        }
        fromAccounts + fromLegacyInstruments
    }

    val filteredEntries = remember(unifiedEntries, selectedFilter) {
        when (selectedFilter) {
            TotalSavingsFilter.ALL -> unifiedEntries
            TotalSavingsFilter.DPS -> unifiedEntries.filter { it.kind == SavingsAccountKind.DPS }
            TotalSavingsFilter.FDR -> unifiedEntries.filter { it.kind == SavingsAccountKind.FDR }
            TotalSavingsFilter.SANCHOYPOTRO -> unifiedEntries.filter { it.kind == SavingsAccountKind.SANCHOYPOTRO }
        }
    }

    val sanchoypotroItems = remember(unifiedEntries) { unifiedEntries.filter { it.kind == SavingsAccountKind.SANCHOYPOTRO } }
    val fdrItems = remember(unifiedEntries) { unifiedEntries.filter { it.kind == SavingsAccountKind.FDR } }
    val dpsItems = remember(unifiedEntries) { unifiedEntries.filter { it.kind == SavingsAccountKind.DPS } }

    val sanchoypotroTotal = remember(sanchoypotroItems) { sanchoypotroItems.sumOf { it.currentBalance } }
    val fdrPrincipalTotal = remember(fdrItems) { fdrItems.sumOf { it.currentBalance } }
    val dpsDeposited = remember(dpsItems) { dpsItems.sumOf { it.currentBalance } }

    // Savings Details reflects strictly DPS, FDR & Sanchoypotro instruments (separate from Savings Goals)
    val overallSavingsTotal = sanchoypotroTotal + fdrPrincipalTotal + dpsDeposited

    val spendingAccounts = remember(accounts) {
        accounts.filter { !it.isHidden && !it.isSavingsAccount() }
    }
    val savingsCategoryName = remember(categories) {
        categories.firstOrNull { !it.isIncome && !it.isTransfer && it.name.contains("Saving", ignoreCase = true) }?.name
            ?: categories.firstOrNull { !it.isIncome && !it.isTransfer }?.name
            ?: "Savings"
    }

    fun openRecurringSheetForDps(entry: UnifiedSavingsEntry, existingRule: RecurringCommitmentRule?) {
        editingDpsRecurringRule = existingRule ?: RecurringCommitmentRule(
            id = "",
            title = entry.title,
            amount = entry.installmentAmount,
            type = TransactionType.EXPENSE,
            category = savingsCategoryName,
            subcategory = "DPS",
            accountId = spendingAccounts.firstOrNull()?.id ?: "",
            dayOfMonth = Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
            notes = "",
            linkedDpsAccountId = entry.backingAccount?.id ?: "",
            linkedDpsInstrumentId = entry.backingInstrument?.id ?: ""
        )
        showDpsRecurringSheet = true
    }

    val listState = viewModel.rememberScreenLazyListState(
        screenOverride = SubScreen.TOTAL_SAVINGS
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 6.dp
    )

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Box(modifier = modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .recordFrostedBackdrop(
                        scrollLayout.backdropState,
                        listState,
                        scrollLayout.contentGraphicsLayer
                    )
                    .testTag("total_savings_lazy_column"),
                contentPadding = PaddingValues(
                    top = scrollLayout.contentPadding.calculateTopPadding() + 4.dp,
                    bottom = maxOf(scrollLayout.contentPadding.calculateBottomPadding(), 124.dp)
                )
            ) {
                // 1. Clean Lightweight Savings Summary Card (DPS, FDR, Sanchoypotro only)
                item(key = "total_savings_hero") {
                    TranslucentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        cornerRadius = BentoCardDefaults.CornerRadius,
                        isDarkTheme = isDark
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val heroLabel = AppStrings.t("total_savings_title", language)
                                Text(
                                    text = heroLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = bilingualFontFamily(heroLabel, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                    )
                                )
                                val countLabel = if (isBn) {
                                    "${CurrencyFormatter.formatNumber(unifiedEntries.size, language)}টি অ্যাকাউন্ট"
                                } else {
                                    val count = unifiedEntries.size
                                    "$count ${if (count == 1) "account" else "accounts"}"
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = incomeColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = countLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(countLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = incomeColor
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            val heroAmountText = displayMoney(overallSavingsTotal)
                            Text(
                                text = heroAmountText,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = bilingualFontFamily(heroAmountText, OutfitFontFamily),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = incomeColor,
                                    fontSize = 28.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("total_savings_hero_amount")
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BreakdownColumn(
                                    title = "DPS",
                                    amount = displayMoney(dpsDeposited),
                                    subtext = if (isBn) "${CurrencyFormatter.formatNumber(dpsItems.size, language)}টি" else "${dpsItems.size}",
                                    modifier = Modifier.weight(1f)
                                )
                                BreakdownColumn(
                                    title = "FDR",
                                    amount = displayMoney(fdrPrincipalTotal),
                                    subtext = if (isBn) "${CurrencyFormatter.formatNumber(fdrItems.size, language)}টি" else "${fdrItems.size}",
                                    modifier = Modifier.weight(1f)
                                )
                                BreakdownColumn(
                                    title = AppStrings.t("sanchoypotro_label", language),
                                    amount = displayMoney(sanchoypotroTotal),
                                    subtext = if (isBn) "${CurrencyFormatter.formatNumber(sanchoypotroItems.size, language)}টি" else "${sanchoypotroItems.size}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 2. Simplified Filter Pills (All / DPS / FDR / Sanchoypotro)
                if (unifiedEntries.isNotEmpty()) {
                    item(key = "savings_filter_chips") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(TotalSavingsFilter.entries.toList(), key = { it.name }) { filter ->
                                val isSelected = selectedFilter == filter
                                val filterLabel = if (isBn) filter.labelBn else filter.labelEn
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) primary else {
                                        if (isDark) CardBackgroundDark else MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedFilter = filter }
                                        .testTag("total_savings_filter_${filter.name.lowercase()}")
                                ) {
                                    Text(
                                        text = filterLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(filterLabel, OutfitFontFamily),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                        ),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Savings Accounts / Instruments List or Clean Empty State
                if (filteredEntries.isEmpty()) {
                    item(key = "savings_instruments_empty") {
                        TranslucentCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            cornerRadius = BentoCardDefaults.CornerRadius,
                            isDarkTheme = isDark
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = primary.copy(alpha = 0.12f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Savings,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                val emptyTitle = AppStrings.t("no_savings_details_title", language)
                                val emptyDesc = AppStrings.t("no_savings_details_desc", language)
                                Text(
                                    text = emptyTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = bilingualFontFamily(emptyTitle, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = emptyDesc,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(emptyDesc, OutfitFontFamily),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredEntries, key = { it.id }) { entry ->
                        val linkedRule = remember(recurringRules, entry.id) {
                            if (entry.kind != SavingsAccountKind.DPS) null
                            else recurringRules.firstOrNull { rule ->
                                (entry.backingAccount != null && rule.linkedDpsAccountId == entry.backingAccount.id) ||
                                    (entry.backingInstrument != null && rule.linkedDpsInstrumentId == entry.backingInstrument.id)
                            }
                        }
                        UnifiedSavingsDetailCard(
                            entry = entry,
                            linkedRecurringRule = linkedRule,
                            currencySymbol = currencySymbol,
                            language = language,
                            hideAmounts = hideAmounts,
                            onClick = {
                                when {
                                    entry.backingAccount != null -> viewModel.openAccountDetail(entry.backingAccount.id)
                                    entry.backingInstrument != null -> viewModel.openSavingsInstrumentDetail(entry.backingInstrument)
                                }
                            },
                            onPayAction = if (entry.kind == SavingsAccountKind.DPS) {
                                { payingDpsEntry = entry }
                            } else {
                                null
                            },
                            onRecurringAction = if (entry.kind == SavingsAccountKind.DPS) {
                                { openRecurringSheetForDps(entry, linkedRule) }
                            } else {
                                null
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }

            // Fixed Header with Back & Privacy Toggle
            ScrollAwareFixedHeader(
                layoutState = scrollLayout,
                testTag = "total_savings_fixed_header"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.7f else 0.9f),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("total_savings_back_button"),
                            onClick = onBack
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = AppStrings.t("back", language),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        val headerTitle = AppStrings.t("savings_details_title", language)
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = bilingualFontFamily(headerTitle, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.7f else 0.9f),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("total_savings_privacy_toggle"),
                        onClick = { hideAmounts = !hideAmounts }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (hideAmounts) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = AppStrings.t(
                                    if (hideAmounts) "show_amounts" else "hide_amounts",
                                    language
                                ),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Unclipped Pill CTA (+ Add Account) with full navigation-bar & edge clearance
            val addAccountLabel = AppStrings.t("add_account", language)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(28.dp),
                        clip = false
                    )
                    .clip(RoundedCornerShape(28.dp))
                    .background(primaryGradient)
                    .clickable { viewModel.openAddAccount() }
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 22.dp, vertical = 13.dp)
                    .testTag("total_savings_add_fab"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = addAccountLabel,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = addAccountLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = bilingualFontFamily(addAccountLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showDpsRecurringSheet) {
        AddRecurringCommitmentSheet(
            accounts = accounts,
            categories = categories,
            subcategories = subcategories,
            savingsInstruments = instruments,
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

    val activePayEntry = payingDpsEntry
    if (activePayEntry != null) {
        val linkedRuleForPay = remember(recurringRules, activePayEntry.id) {
            recurringRules.firstOrNull { rule ->
                (activePayEntry.backingAccount != null && rule.linkedDpsAccountId == activePayEntry.backingAccount.id) ||
                    (activePayEntry.backingInstrument != null && rule.linkedDpsInstrumentId == activePayEntry.backingInstrument.id)
            }
        }
        val walletChoices = remember(spendingAccounts, accounts, activePayEntry.backingAccount?.id) {
            spendingAccounts.ifEmpty {
                accounts.filter { !it.isHidden && it.id != activePayEntry.backingAccount?.id }
            }
        }
        val preferredWalletId = remember(linkedRuleForPay, walletChoices) {
            linkedRuleForPay?.accountId?.takeIf { id -> walletChoices.any { it.id == id } }
                ?: walletChoices.firstOrNull()?.id
        }
        DpsInstallmentPayBottomSheet(
            dpsTitle = activePayEntry.title,
            defaultInstallmentAmount = activePayEntry.installmentAmount,
            paidInstallments = activePayEntry.paidInstallments,
            totalInstallments = activePayEntry.totalInstallments,
            nextDueDateMillis = activePayEntry.nextDueDateMillis,
            fallbackRuleDayOfMonth = linkedRuleForPay?.dayOfMonth,
            accounts = walletChoices,
            defaultAccountId = preferredWalletId,
            currencySymbol = currencySymbol,
            language = language,
            isDark = isDark,
            accent = parseSavingsHexColor(activePayEntry.colorHex, primary),
            isDps = true,
            onDismiss = { payingDpsEntry = null },
            onConfirm = { amount, note, selectedAccount ->
                when {
                    activePayEntry.backingAccount != null -> {
                        viewModel.payDpsAccountInstallment(
                            dpsAccountId = activePayEntry.backingAccount.id,
                            sourceAccountId = selectedAccount?.id,
                            amount = amount,
                            note = note
                        )
                    }
                    activePayEntry.backingInstrument != null -> {
                        viewModel.recordSavingsInstrumentDeposit(
                            instrumentId = activePayEntry.backingInstrument.id,
                            amount = amount,
                            note = note,
                            account = selectedAccount
                        )
                    }
                }
                payingDpsEntry = null
            }
        )
    }
}

@Composable
private fun UnifiedSavingsDetailCard(
    entry: UnifiedSavingsEntry,
    linkedRecurringRule: RecurringCommitmentRule?,
    currencySymbol: String,
    language: AppLanguage,
    hideAmounts: Boolean,
    onClick: () -> Unit,
    onPayAction: (() -> Unit)?,
    onRecurringAction: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val isBn = language == AppLanguage.BANGLA
    val accent = parseSavingsHexColor(entry.colorHex, MaterialTheme.colorScheme.primary)
    val incomeColor = semanticIncomeColor(isDark)
    val targetAmount = entry.effectiveTargetAmount()
    val progress = entry.progressFraction()
    val pct = (progress * 100f).toInt().coerceIn(0, 100)

    val masked = "••••••"
    fun fmt(amount: Double): String = if (hideAmounts) masked else CurrencyFormatter.format(amount, currencySymbol, language = language)

    val providerIcon = if (entry.isMfs) Icons.Default.Smartphone else Icons.Default.AccountBalance
    val providerTypeLabel = if (entry.isMfs) {
        if (isBn) "এমএফএস" else "MFS"
    } else {
        if (isBn) "ব্যাংক" else "Bank"
    }
    val providerLabel = buildString {
        append(providerTypeLabel)
        if (entry.providerName.isNotBlank()) {
            append(" · ")
            append(entry.providerName)
        }
    }

    val maturityDisplay = if (entry.maturityDateRaw.isNotBlank()) {
        DateFormatter.localizeText(entry.maturityDateRaw, language)
    } else {
        "—"
    }

    TranslucentCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("savings_detail_card_${entry.id}"),
        onClick = onClick,
        cornerRadius = BentoCardDefaults.CornerRadius,
        isDarkTheme = isDark
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Row 1: Icon + Title/Provider + Instrument Type pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = if (isDark) 0.20f else 0.12f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = providerIcon,
                                contentDescription = providerLabel,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = bilingualFontFamily(entry.title, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = providerLabel,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(providerLabel, OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                fontSize = 12.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                val kindLabel = entry.kindDisplayLabel(language)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = if (isDark) 0.20f else 0.12f)
                ) {
                    Text(
                        text = kindLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(kindLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Row 2: Essential Balance / Amount + optional progress pct
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                val balText = fmt(entry.currentBalance)
                Text(
                    text = balText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = bilingualFontFamily(balText, OutfitFontFamily),
                        fontWeight = FontWeight.ExtraBold,
                        color = incomeColor,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (targetAmount > 0.0) {
                    val pctText = CurrencyFormatter.formatPercent(pct, language)
                    Text(
                        text = pctText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bilingualFontFamily(pctText, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            if (targetAmount > 0.0 || entry.totalInstallments > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (pct >= 100) incomeColor else accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                        alpha = if (isDark) 0.5f else 0.8f
                    ),
                    strokeCap = StrokeCap.Round
                )
            }

            if (entry.kind == SavingsAccountKind.DPS) {
                val isCompleted = entry.totalInstallments > 0 && entry.paidInstallments >= entry.totalInstallments
                val nextDueDisplay = formatDpsDueDateDisplay(
                    nextDueDateMillis = entry.nextDueDateMillis,
                    fallbackRuleDayOfMonth = linkedRecurringRule?.dayOfMonth,
                    language = language
                )
                val paidSummary = when {
                    entry.totalInstallments > 0 -> {
                        val p = CurrencyFormatter.formatNumber(entry.paidInstallments, language)
                        val t = CurrencyFormatter.formatNumber(entry.totalInstallments, language)
                        if (isBn) "কিস্তি $p/$t" else "Paid $p/$t"
                    }
                    entry.paidInstallments > 0 -> {
                        val p = CurrencyFormatter.formatNumber(entry.paidInstallments, language)
                        if (isBn) "পরিশোধিত ${p}টি কিস্তি" else "$p paid"
                    }
                    else -> null
                }
                if (paidSummary != null || nextDueDisplay != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (paidSummary != null) {
                            Text(
                                text = paidSummary,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(paidSummary, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCompleted) incomeColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (nextDueDisplay != null && !isCompleted) {
                            val nextText = if (isBn) "পরবর্তী: $nextDueDisplay" else "Next due: $nextDueDisplay"
                            Text(
                                text = nextText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(nextText, OutfitFontFamily),
                                    fontWeight = FontWeight.Medium,
                                    color = accent,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(10.dp))

            // Row 3: Flat inline key details (no nested boxes)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (entry.kind == SavingsAccountKind.DPS) {
                    InlineKeyValue(
                        label = AppStrings.t("dps_amount_label", language),
                        value = if (entry.installmentAmount > 0.0) fmt(entry.installmentAmount) else "—",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    InlineKeyValue(
                        label = AppStrings.t("maturity_value_label", language),
                        value = if (targetAmount > 0.0) fmt(targetAmount) else "—",
                        valueColor = if (targetAmount > 0.0) incomeColor else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                InlineKeyValue(
                    label = AppStrings.t("maturity_date_label", language),
                    value = maturityDisplay,
                    alignEnd = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // Inline DPS actions: recurring schedule + Pay installment pill
            if (onRecurringAction != null || onPayAction != null) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f))
                Spacer(modifier = Modifier.height(8.dp))
                val primary = MaterialTheme.colorScheme.primary
                val isConfigured = linkedRecurringRule != null
                val stripAccent = if (isConfigured) incomeColor else primary
                val isCompleted = entry.totalInstallments > 0 && entry.paidInstallments >= entry.totalInstallments
                val actionText = if (linkedRecurringRule != null) {
                    val dayStr = RecurringRadarCalculator.formatOrdinalDay(linkedRecurringRule.dayOfMonth, language)
                    "$dayStr · ${fmt(linkedRecurringRule.amount)}"
                } else {
                    AppStrings.t("add_dps_recurring", language)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (onRecurringAction != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onRecurringAction)
                                .padding(vertical = 6.dp)
                                .testTag("dps_recurring_action_${entry.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Autorenew,
                                contentDescription = null,
                                tint = stripAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = actionText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = bilingualFontFamily(actionText, OutfitFontFamily),
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    if (onPayAction != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        val payText = when {
                            isCompleted -> if (isBn) "সম্পন্ন" else "Completed"
                            else -> if (isBn) "পরিশোধ" else "Pay"
                        }
                        Surface(
                            onClick = onPayAction,
                            enabled = !isCompleted,
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCompleted) {
                                incomeColor.copy(alpha = if (isDark) 0.18f else 0.12f)
                            } else {
                                accent
                            },
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("dps_pay_action_${entry.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = payText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = bilingualFontFamily(payText, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCompleted) incomeColor else Color.White
                                    ),
                                    maxLines = 1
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
private fun InlineKeyValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = bilingualFontFamily(value, OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = valueColor,
                fontSize = 13.sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BreakdownColumn(
    title: String,
    amount: String,
    subtext: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                fontSize = 11.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = amount,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = bilingualFontFamily(amount, OutfitFontFamily),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtext,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = bilingualFontFamily(subtext, OutfitFontFamily),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                fontSize = 10.5.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

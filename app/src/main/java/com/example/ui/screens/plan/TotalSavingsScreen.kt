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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.graphics.Brush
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
import com.example.data.local.entity.savingsProfitRate
import com.example.data.local.entity.savingsTenureMonths
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.SavingsInstrument
import com.example.data.model.SavingsInstrumentType
import com.example.data.model.SavingsProviderType
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.navigation.rememberScreenLazyListState
import com.example.ui.theme.CardBackgroundDark
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.util.Locale

private enum class TotalSavingsFilter(val labelEn: String, val labelBn: String) {
    ALL("All", "সব"),
    SANCHOYPOTRO("Sanchoypotro", "সঞ্চয়পত্র"),
    FDR("FDR", "এফডিআর"),
    DPS("DPS", "ডিপিএস"),
    BANK("Bank", "ব্যাংক"),
    MFS("MFS", "এমএফএস")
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
        if (target <= 0.0) return 0f
        return (currentBalance / target).toFloat().coerceIn(0f, 1f)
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
    BackHandler(
        enabled = currentSubScreen == SubScreen.TOTAL_SAVINGS,
        onBack = onBack
    )

    val accounts by viewModel.accounts.collectAsState()
    val instruments by viewModel.savingsInstruments.collectAsState()
    val goals by viewModel.savingsGoals.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val incomeColor = semanticIncomeColor(isDark)
    val primary = MaterialTheme.colorScheme.primary
    val primaryGradient = LocalPrimaryCtaGradient.current

    var selectedFilter by remember { mutableStateOf(TotalSavingsFilter.ALL) }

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
            TotalSavingsFilter.SANCHOYPOTRO -> unifiedEntries.filter { it.kind == SavingsAccountKind.SANCHOYPOTRO }
            TotalSavingsFilter.FDR -> unifiedEntries.filter { it.kind == SavingsAccountKind.FDR }
            TotalSavingsFilter.DPS -> unifiedEntries.filter { it.kind == SavingsAccountKind.DPS }
            TotalSavingsFilter.BANK -> unifiedEntries.filter { !it.isMfs }
            TotalSavingsFilter.MFS -> unifiedEntries.filter { it.isMfs }
        }
    }

    val sanchoypotroItems = remember(unifiedEntries) { unifiedEntries.filter { it.kind == SavingsAccountKind.SANCHOYPOTRO } }
    val fdrItems = remember(unifiedEntries) { unifiedEntries.filter { it.kind == SavingsAccountKind.FDR } }
    val dpsItems = remember(unifiedEntries) { unifiedEntries.filter { it.kind == SavingsAccountKind.DPS } }

    val sanchoypotroTotal = remember(sanchoypotroItems) { sanchoypotroItems.sumOf { it.currentBalance } }
    val sanchoypotroMaturityTotal = remember(sanchoypotroItems) {
        sanchoypotroItems.sumOf { it.effectiveTargetAmount().takeIf { v -> v > 0.0 } ?: it.currentBalance }
    }

    val fdrPrincipalTotal = remember(fdrItems) { fdrItems.sumOf { it.currentBalance } }
    val fdrMaturityTotal = remember(fdrItems) {
        fdrItems.sumOf { it.effectiveTargetAmount().takeIf { v -> v > 0.0 } ?: it.currentBalance }
    }

    val dpsDeposited = remember(dpsItems) { dpsItems.sumOf { it.currentBalance } }
    val dpsProjectedTotal = remember(dpsItems) {
        dpsItems.sumOf { it.effectiveTargetAmount().takeIf { v -> v > 0.0 } ?: it.currentBalance }
    }
    val dpsRemainingTotal = remember(dpsItems) {
        dpsItems.sumOf { item ->
            val target = item.effectiveTargetAmount()
            if (target > 0.0) (target - item.currentBalance).coerceAtLeast(0.0) else 0.0
        }
    }
    val dpsMonthlyTotal = remember(dpsItems) { dpsItems.sumOf { it.installmentAmount } }

    val goalsSavedTotal = remember(goals) { goals.sumOf { it.savedAmount.coerceAtLeast(0.0) } }
    val overallSavingsTotal = sanchoypotroTotal + fdrPrincipalTotal + dpsDeposited + goalsSavedTotal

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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.openAddAccount() },
                containerColor = Color.Transparent,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp)
                    .testTag("total_savings_add_fab")
            ) {
                Box(
                    modifier = Modifier
                        .background(primaryGradient)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = AppStrings.t("add_account", language),
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = AppStrings.t("add_account", language),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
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
                    bottom = maxOf(scrollLayout.contentPadding.calculateBottomPadding(), 96.dp)
                )
            ) {
                // 1. Overall Savings Details Hero Card
                item(key = "total_savings_hero") {
                    TranslucentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        cornerRadius = BentoCardDefaults.CornerRadius,
                        isDarkTheme = isDark
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = AppStrings.t("total_savings_title", language).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                        letterSpacing = 0.8.sp
                                    )
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = incomeColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isBn) {
                                            "${CurrencyFormatter.formatNumber(unifiedEntries.size + goals.size, language)}টি খাত"
                                        } else {
                                            "${unifiedEntries.size + goals.size} items"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = incomeColor
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = CurrencyFormatter.format(overallSavingsTotal, currencySymbol, language = language),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = incomeColor,
                                    fontSize = 30.sp
                                ),
                                modifier = Modifier.testTag("total_savings_hero_amount")
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BreakdownColumn(
                                    title = AppStrings.t("sanchoypotro_label", language),
                                    amount = CurrencyFormatter.format(sanchoypotroTotal, currencySymbol, language = language),
                                    subtext = if (isBn) "${CurrencyFormatter.formatNumber(sanchoypotroItems.size, language)}টি" else "${sanchoypotroItems.size} active",
                                    modifier = Modifier.weight(1f)
                                )
                                BreakdownColumn(
                                    title = "FDR",
                                    amount = CurrencyFormatter.format(fdrPrincipalTotal, currencySymbol, language = language),
                                    subtext = if (isBn) "${CurrencyFormatter.formatNumber(fdrItems.size, language)}টি" else "${fdrItems.size} active",
                                    modifier = Modifier.weight(1f)
                                )
                                BreakdownColumn(
                                    title = "DPS",
                                    amount = CurrencyFormatter.format(dpsDeposited, currencySymbol, language = language),
                                    subtext = if (isBn) "${CurrencyFormatter.formatNumber(dpsItems.size, language)}টি" else "${dpsItems.size} active",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (goals.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { viewModel.openAllSavingsGoals() }
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isBn) "সঞ্চয় লক্ষ্য (${CurrencyFormatter.formatNumber(goals.size, language)})" else "Savings Goals (${goals.size})",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                    Text(
                                        text = CurrencyFormatter.format(goalsSavedTotal, currencySymbol, language = language),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = primary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Aggregate Sanchoypotro Breakdown Card (when any Sanchoypotro exists)
                if (sanchoypotroItems.isNotEmpty()) {
                    item(key = "total_sanchoypotro_summary_card") {
                        val ratesWithVal = sanchoypotroItems.mapNotNull { it.profitRate.takeIf { r -> r > 0.0 } }
                        val avgRateText = if (ratesWithVal.isNotEmpty()) {
                            val avg = ratesWithVal.average()
                            "${CurrencyFormatter.localizeDigits(String.format(Locale.US, "%.2f", avg).trimEnd('0').trimEnd('.'), language)}%"
                        } else {
                            "—"
                        }
                        TranslucentCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            cornerRadius = 18.dp,
                            isDarkTheme = isDark
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (isBn) "সঞ্চয়পত্র সারসংক্ষেপ" else "Sanchoypotro Portfolio",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    BreakdownColumn(
                                        title = AppStrings.t("principal_amount_label", language),
                                        amount = CurrencyFormatter.format(sanchoypotroTotal, currencySymbol, language = language),
                                        subtext = if (isBn) "${CurrencyFormatter.formatNumber(sanchoypotroItems.size, language)}টি" else "${sanchoypotroItems.size} active",
                                        modifier = Modifier.weight(1f)
                                    )
                                    BreakdownColumn(
                                        title = AppStrings.t("maturity_value_label", language),
                                        amount = CurrencyFormatter.format(sanchoypotroMaturityTotal, currencySymbol, language = language),
                                        subtext = if (isBn) "মেয়াদপূর্তিতে" else "At maturity",
                                        modifier = Modifier.weight(1f)
                                    )
                                    BreakdownColumn(
                                        title = AppStrings.t("profit_rate_label", language),
                                        amount = avgRateText,
                                        subtext = if (isBn) "গড় হার" else "Avg rate",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Aggregate DPS Breakdown Card (shown when at least one DPS exists)
                if (dpsItems.isNotEmpty()) {
                    item(key = "total_dps_summary_card") {
                        TranslucentCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            cornerRadius = 18.dp,
                            isDarkTheme = isDark
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (isBn) "ডিপিএস সারসংক্ষেপ" else "DPS Portfolio Breakdown",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    BreakdownColumn(
                                        title = AppStrings.t("dps_amount_label", language),
                                        amount = CurrencyFormatter.format(dpsMonthlyTotal, currencySymbol, language = language),
                                        subtext = if (isBn) "মোট কিস্তি" else "Total installment",
                                        modifier = Modifier.weight(1f)
                                    )
                                    BreakdownColumn(
                                        title = AppStrings.t("total_amount_label", language),
                                        amount = CurrencyFormatter.format(dpsProjectedTotal, currencySymbol, language = language),
                                        subtext = if (isBn) "মোট লক্ষ্য/মূল্য" else "Maturity/Target",
                                        modifier = Modifier.weight(1f)
                                    )
                                    BreakdownColumn(
                                        title = AppStrings.t("remaining_amount_label", language),
                                        amount = CurrencyFormatter.format(dpsRemainingTotal, currencySymbol, language = language),
                                        subtext = if (isBn) "বাকি আছে" else "Remaining",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Aggregate FDR Summary (if any)
                if (fdrItems.isNotEmpty()) {
                    item(key = "total_fdr_summary_card") {
                        TranslucentCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            cornerRadius = 18.dp,
                            isDarkTheme = isDark
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (isBn) "এফডিআর সারসংক্ষেপ" else "FDR Portfolio Breakdown",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BreakdownColumn(
                                        title = AppStrings.t("principal_amount_label", language),
                                        amount = CurrencyFormatter.format(fdrPrincipalTotal, currencySymbol, language = language),
                                        subtext = if (isBn) "${CurrencyFormatter.formatNumber(fdrItems.size, language)}টি এফডিআর" else "${fdrItems.size} FDR",
                                        modifier = Modifier.weight(1f)
                                    )
                                    BreakdownColumn(
                                        title = AppStrings.t("maturity_value_label", language),
                                        amount = CurrencyFormatter.format(fdrMaturityTotal, currencySymbol, language = language),
                                        subtext = if (isBn) "মেয়াদপূর্তিতে" else "At maturity",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Filter Pills (All / Sanchoypotro / FDR / DPS / Bank / MFS)
                item(key = "savings_filter_chips") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(TotalSavingsFilter.entries.toList(), key = { it.name }) { filter ->
                            val isSelected = selectedFilter == filter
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
                                    text = if (isBn) filter.labelBn else filter.labelEn,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // 6. Savings Detail Cards List or Empty State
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
                                    modifier = Modifier.size(50.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Savings,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = AppStrings.t("no_savings_details_title", language),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = AppStrings.t("no_savings_details_desc", language),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Surface(
                                    onClick = { viewModel.openAddAccount() },
                                    shape = RoundedCornerShape(12.dp),
                                    color = primary.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, primary.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Add, null, tint = primary, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = AppStrings.t("add_account", language),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = primary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredEntries, key = { it.id }) { entry ->
                        UnifiedSavingsDetailCard(
                            entry = entry,
                            currencySymbol = currencySymbol,
                            language = language,
                            onClick = {
                                when {
                                    entry.backingAccount != null -> viewModel.openAccountDetail(entry.backingAccount.id)
                                    entry.backingInstrument != null -> viewModel.openSavingsInstrumentDetail(entry.backingInstrument)
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                // 7. Savings Goals Summary Link (if any)
                if (goals.isNotEmpty()) {
                    item(key = "total_savings_goals_section_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = AppStrings.t("savings_goals", language),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = AppStrings.t("explore_all", language),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = primary
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.openAllSavingsGoals() }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                    items(goals.take(3), key = { "ts_goal_${it.id}" }) { goal ->
                        SavingsGoalCard(
                            goal = goal,
                            currencySymbol = currencySymbol,
                            language = language,
                            onClick = { viewModel.openGoalDetails(goal.id) }
                        )
                    }
                }
            }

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
                        Text(
                            text = AppStrings.t("savings_details_title", language),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedSavingsDetailCard(
    entry: UnifiedSavingsEntry,
    currencySymbol: String,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val isBn = language == AppLanguage.BANGLA
    val accent = parseSavingsHexColor(entry.colorHex, MaterialTheme.colorScheme.primary)
    val incomeColor = semanticIncomeColor(isDark)
    val targetAmount = entry.effectiveTargetAmount()
    val progress = entry.progressFraction()
    val pct = (progress * 100f).toInt().coerceIn(0, 100)

    val providerIcon = if (entry.isMfs) Icons.Default.Smartphone else Icons.Default.AccountBalance
    val providerTypeLabel = if (entry.isMfs) {
        if (isBn) "এমএফএস" else "MFS"
    } else {
        if (isBn) "ব্যাংক" else "Bank"
    }
    val providerLabel = buildString {
        append(providerTypeLabel)
        if (entry.providerName.isNotBlank()) {
            append(" • ")
            append(entry.providerName)
        }
    }

    val maturityDisplay = if (entry.maturityDateRaw.isNotBlank()) {
        DateFormatter.localizeText(entry.maturityDateRaw, language)
    } else {
        if (isBn) "নির্ধারিত নয়" else "Not set"
    }

    val rateDisplay = if (entry.profitRate > 0.0) {
        "${CurrencyFormatter.localizeDigits(String.format(Locale.US, "%.2f", entry.profitRate).trimEnd('0').trimEnd('.'), language)}%"
    } else {
        if (isBn) "নির্ধারিত নয়" else "—"
    }

    TranslucentCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("savings_detail_card_${entry.id}"),
        onClick = onClick,
        cornerRadius = BentoCardDefaults.CornerRadius,
        isDarkTheme = isDark
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent, accent.copy(alpha = 0.5f))
                        )
                    )
            )

            Column(modifier = Modifier.padding(16.dp)) {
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
                            shape = RoundedCornerShape(13.dp),
                            color = accent.copy(alpha = if (isDark) 0.22f else 0.12f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = providerIcon,
                                    contentDescription = providerLabel,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (entry.last4.isNotBlank()) {
                                    Text(
                                        text = "••${CurrencyFormatter.localizeDigits(entry.last4, language)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = providerLabel,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    fontSize = 12.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = if (isDark) 0.24f else 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f))
                    ) {
                        Text(
                            text = entry.kindDisplayLabel(language),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = accent,
                                fontSize = 11.sp
                            ),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (entry.kind == SavingsAccountKind.DPS) {
                                AppStrings.t("deposited_so_far_label", language)
                            } else {
                                AppStrings.t("principal_amount_label", language)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.60f),
                                fontSize = 11.sp
                            )
                        )
                        Text(
                            text = CurrencyFormatter.format(entry.currentBalance, currencySymbol, language = language),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = incomeColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!entry.includeInTotal) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = if (isBn) "মোটের বাইরে" else "Excluded",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else if (targetAmount > 0.0) {
                        Text(
                            text = CurrencyFormatter.formatPercent(pct, language),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = accent
                            )
                        )
                    }
                }

                if (targetAmount > 0.0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (pct >= 100) IncomeGreen else accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                            alpha = if (isDark) 0.5f else 0.8f
                        ),
                        strokeCap = StrokeCap.Round
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (entry.kind == SavingsAccountKind.DPS) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailMetricTile(
                            label = AppStrings.t("dps_amount_label", language),
                            value = if (entry.installmentAmount > 0.0) {
                                CurrencyFormatter.format(entry.installmentAmount, currencySymbol, language = language)
                            } else "—",
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        DetailMetricTile(
                            label = AppStrings.t("maturity_date_label", language),
                            value = maturityDisplay,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailMetricTile(
                            label = AppStrings.t("total_amount_label", language),
                            value = if (targetAmount > 0.0) {
                                CurrencyFormatter.format(targetAmount, currencySymbol, language = language)
                            } else "—",
                            valueColor = if (targetAmount > 0.0) incomeColor else MaterialTheme.colorScheme.onSurface,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        val remainingAmt = if (targetAmount > 0.0) (targetAmount - entry.currentBalance).coerceAtLeast(0.0) else 0.0
                        DetailMetricTile(
                            label = if (targetAmount > 0.0) AppStrings.t("remaining_amount_label", language) else AppStrings.t("profit_rate_label", language),
                            value = if (targetAmount > 0.0) {
                                CurrencyFormatter.format(remainingAmt, currencySymbol, language = language)
                            } else rateDisplay,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailMetricTile(
                            label = AppStrings.t("maturity_value_label", language),
                            value = if (targetAmount > 0.0) {
                                CurrencyFormatter.format(targetAmount, currencySymbol, language = language)
                            } else "—",
                            valueColor = if (targetAmount > 0.0) incomeColor else MaterialTheme.colorScheme.onSurface,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        DetailMetricTile(
                            label = AppStrings.t("maturity_date_label", language),
                            value = maturityDisplay,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DetailMetricTile(
                            label = AppStrings.t("profit_rate_label", language),
                            value = rateDisplay,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                        val expectedGain = if (targetAmount > entry.currentBalance) targetAmount - entry.currentBalance else 0.0
                        DetailMetricTile(
                            label = if (isBn) "প্রত্যাশিত মুনাফা" else "Expected Return",
                            value = if (expectedGain > 0.0) {
                                "+${CurrencyFormatter.format(expectedGain, currencySymbol, language = language)}"
                            } else "—",
                            valueColor = if (expectedGain > 0.0) incomeColor else MaterialTheme.colorScheme.onSurface,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailMetricTile(
    label: String,
    value: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isDark) {
            Color.White.copy(alpha = 0.05f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        },
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = valueColor,
                    fontSize = 12.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtext,
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                fontSize = 10.5.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

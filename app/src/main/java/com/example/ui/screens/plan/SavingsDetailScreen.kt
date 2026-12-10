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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.data.model.AppLanguage
import com.example.data.model.SavingsInstrument
import com.example.data.model.SavingsInstrumentEntry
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
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsDetailScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    BackHandler(
        enabled = currentSubScreen == SubScreen.SAVINGS_ITEM_DETAIL,
        onBack = onBack
    )

    val instruments by viewModel.savingsInstruments.collectAsState()
    val selectedState by viewModel.selectedSavingsInstrument.collectAsState()
    val allEntries by viewModel.savingsInstrumentEntries.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val incomeColor = semanticIncomeColor(isDark)

    val liveItem = instruments.firstOrNull { it.id == selectedState?.id } ?: selectedState
    var lastKnown by remember { mutableStateOf(liveItem) }
    if (liveItem != null) {
        lastKnown = liveItem
    }
    val item = liveItem ?: lastKnown

    if (item == null) {
        LaunchedEffect(currentSubScreen) {
            if (currentSubScreen == SubScreen.SAVINGS_ITEM_DETAIL) {
                onBack()
            }
        }
        return
    }

    var showDepositSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val itemEntries = remember(allEntries, item.id) {
        allEntries.filter { it.instrumentId == item.id }.sortedByDescending { it.timestamp }
    }
    val activeAccounts = remember(accounts) { accounts.filter { !it.isHidden } }

    val accent = parseSavingsHexColor(item.resolvedColorHex(), MaterialTheme.colorScheme.primary)
    val progress = item.progressFraction()
    val pct = (progress * 100f).toInt().coerceIn(0, 100)
    val maturityDisplay = remember(item.maturityDateMillis, item.maturityDateStr, language) {
        resolveSavingsMaturityDisplay(item, language)
    }
    val remainingInstallments = remember(item) { item.remainingInstallments() }

    val providerIcon = if (item.providerType == SavingsProviderType.MFS) {
        Icons.Default.Smartphone
    } else {
        Icons.Default.AccountBalance
    }
    val providerSubtitle = buildString {
        append(item.providerType.getDisplayName(language))
        if (item.providerName.isNotBlank()) {
            append(" • ")
            append(item.providerName)
        }
        if (item.accountNumberLast4.isNotBlank()) {
            append(" •••• ")
            append(CurrencyFormatter.localizeDigits(item.accountNumberLast4, language))
        }
    }

    val listState = viewModel.rememberScreenLazyListState(
        screenOverride = SubScreen.SAVINGS_ITEM_DETAIL
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 6.dp
    )

    Scaffold(
        containerColor = Color.Transparent
    ) { _ ->
        Box(modifier = modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .recordFrostedBackdrop(
                        scrollLayout.backdropState,
                        listState,
                        scrollLayout.contentGraphicsLayer
                    )
                    .testTag("savings_detail_lazy_column"),
                contentPadding = PaddingValues(
                    top = scrollLayout.contentPadding.calculateTopPadding() + 4.dp,
                    bottom = maxOf(scrollLayout.contentPadding.calculateBottomPadding(), 32.dp)
                )
            ) {
                // 1. Custom Savings / DPS Hero Card
                item(key = "savings_detail_hero") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (isDark) CardBackgroundDark else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, accent.copy(alpha = if (isDark) 0.35f else 0.22f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                accent.copy(alpha = if (isDark) 0.28f else 0.14f),
                                                accent.copy(alpha = if (isDark) 0.10f else 0.04f)
                                            )
                                        )
                                    )
                                    .padding(20.dp)
                            ) {
                                Column {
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
                                                shape = RoundedCornerShape(14.dp),
                                                color = accent,
                                                modifier = Modifier.size(46.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = providerIcon,
                                                        contentDescription = providerSubtitle,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(23.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.title.ifBlank { item.providerName.ifBlank { item.instrumentType.name } },
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = providerSubtitle,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = accent.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                                        ) {
                                            Text(
                                                text = item.instrumentType.getDisplayName(language),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = accent
                                                ),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))

                                    Text(
                                        text = AppStrings.t("deposited_so_far_label", language),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                        )
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Text(
                                            text = CurrencyFormatter.format(
                                                item.depositedAmount,
                                                currencySymbol,
                                                language = language
                                            ),
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = incomeColor,
                                                fontSize = 28.sp
                                            )
                                        )
                                        Text(
                                            text = CurrencyFormatter.formatPercent(pct, language),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = accent
                                            )
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(9.dp)
                                            .clip(RoundedCornerShape(5.dp)),
                                        color = if (pct >= 100) IncomeGreen else accent,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                            alpha = if (isDark) 0.5f else 0.8f
                                        ),
                                        strokeCap = StrokeCap.Round
                                    )

                                    if (remainingInstallments != null && item.instrumentType == SavingsInstrumentType.DPS) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = if (remainingInstallments == 0) {
                                                if (isBn) "সকল কিস্তি সম্পন্ন হয়েছে" else "All installments completed"
                                            } else if (isBn) {
                                                "বাকি কিস্তি: প্রায় ${CurrencyFormatter.formatNumber(remainingInstallments, language)}টি"
                                            } else {
                                                "Remaining installments: ~$remainingInstallments"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Full Dedicated DPS Details Grid (DPS Amount, Maturity Date, Total Amount, Remaining Amount)
                item(key = "savings_detail_metrics") {
                    TranslucentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        cornerRadius = BentoCardDefaults.CornerRadius,
                        isDarkTheme = isDark
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = if (item.instrumentType == SavingsInstrumentType.DPS) {
                                    if (isBn) "ডিপিএস বিস্তারিত তথ্য" else "DPS Details"
                                } else {
                                    if (isBn) "এফডিআর বিস্তারিত তথ্য" else "FDR Details"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            if (item.instrumentType == SavingsInstrumentType.DPS) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DetailBentoMetric(
                                        icon = Icons.Default.Payments,
                                        label = AppStrings.t("dps_amount_label", language),
                                        value = CurrencyFormatter.format(
                                            item.installmentAmount,
                                            currencySymbol,
                                            language = language
                                        ),
                                        accentColor = accent,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        tag = "dps_detail_installment_amount"
                                    )
                                    DetailBentoMetric(
                                        icon = Icons.Default.CalendarMonth,
                                        label = AppStrings.t("maturity_date_label", language),
                                        value = maturityDisplay,
                                        accentColor = accent,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        tag = "dps_detail_maturity_date"
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DetailBentoMetric(
                                        icon = Icons.Default.Savings,
                                        label = AppStrings.t("total_amount_label", language),
                                        value = CurrencyFormatter.format(
                                            item.effectiveTotalAmount(),
                                            currencySymbol,
                                            language = language
                                        ),
                                        accentColor = incomeColor,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        tag = "dps_detail_total_amount"
                                    )
                                    DetailBentoMetric(
                                        icon = Icons.Default.AccountBalanceWallet,
                                        label = AppStrings.t("remaining_amount_label", language),
                                        value = CurrencyFormatter.format(
                                            item.remainingAmount(),
                                            currencySymbol,
                                            language = language
                                        ),
                                        accentColor = if (item.remainingAmount() <= 0.001) incomeColor else accent,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        tag = "dps_detail_remaining_amount"
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DetailBentoMetric(
                                        icon = Icons.Default.Payments,
                                        label = AppStrings.t("principal_amount_label", language),
                                        value = CurrencyFormatter.format(
                                            item.depositedAmount,
                                            currencySymbol,
                                            language = language
                                        ),
                                        accentColor = accent,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        tag = "fdr_detail_principal"
                                    )
                                    DetailBentoMetric(
                                        icon = Icons.Default.CalendarMonth,
                                        label = AppStrings.t("maturity_date_label", language),
                                        value = maturityDisplay,
                                        accentColor = accent,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        tag = "fdr_detail_maturity_date"
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DetailBentoMetric(
                                        icon = Icons.Default.Savings,
                                        label = AppStrings.t("maturity_value_label", language),
                                        value = CurrencyFormatter.format(
                                            item.effectiveTotalAmount(),
                                            currencySymbol,
                                            language = language
                                        ),
                                        accentColor = incomeColor,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        tag = "fdr_detail_maturity_value"
                                    )
                                    val rateText = if (item.interestRate > 0.0) {
                                        "${CurrencyFormatter.localizeDigits(String.format(java.util.Locale.US, "%.2f", item.interestRate).trimEnd('0').trimEnd('.'), language)}%"
                                    } else {
                                        if (isBn) "নির্ধারিত নয়" else "—"
                                    }
                                    DetailBentoMetric(
                                        icon = Icons.Default.AccountBalance,
                                        label = AppStrings.t("profit_rate_label", language),
                                        value = rateText,
                                        accentColor = accent,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        tag = "fdr_detail_profit_rate"
                                    )
                                }
                            }

                            if (item.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = item.notes,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                )
                            }
                        }
                    }
                }

                // 3. Pay Installment / Add Deposit Action Button
                item(key = "savings_detail_action") {
                    Button(
                        onClick = { showDepositSheet = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(52.dp)
                            .testTag("savings_detail_pay_installment_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = AppStrings.t("pay_installment_label", language),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                // 4. Deposit / Installment History
                item(key = "savings_detail_history_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isBn) "কিস্তি ও জমার ইতিহাস" else "Installment & Deposit History",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }

                if (itemEntries.isEmpty()) {
                    item(key = "savings_detail_history_empty") {
                        TranslucentCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            cornerRadius = 18.dp,
                            isDarkTheme = isDark
                        ) {
                            Text(
                                text = if (isBn) "এখনো কোনো কিস্তি/জমা লেনদেন রেকর্ড হয়নি" else "No installments or deposits recorded yet",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(itemEntries, key = { it.id }) { entry ->
                        SavingsInstrumentEntryRow(
                            entry = entry,
                            currencySymbol = currencySymbol,
                            language = language,
                            isDark = isDark,
                            incomeColor = incomeColor,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }

            // Fixed Header
            ScrollAwareFixedHeader(
                layoutState = scrollLayout,
                testTag = "savings_detail_fixed_header"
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
                                .testTag("savings_detail_back_btn"),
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
                            text = item.title.ifBlank { item.instrumentType.getDisplayName(language) },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("savings_detail_edit_btn"),
                            onClick = { viewModel.openEditSavingsInstrument(item) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = AppStrings.t("edit", language),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = ExpenseRed.copy(alpha = if (isDark) 0.18f else 0.10f),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("savings_detail_delete_btn"),
                            onClick = { showDeleteConfirm = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = AppStrings.t("delete", language),
                                    tint = ExpenseRed,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDepositSheet) {
        SavingsDepositBottomSheet(
            item = item,
            accounts = activeAccounts,
            currencySymbol = currencySymbol,
            language = language,
            isDark = isDark,
            accent = accent,
            onDismiss = { showDepositSheet = false },
            onConfirm = { amount, note, selectedAccount ->
                viewModel.recordSavingsInstrumentDeposit(
                    instrumentId = item.id,
                    amount = amount,
                    note = note,
                    account = selectedAccount
                )
                showDepositSheet = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                Text(
                    text = if (isBn) "সঞ্চয় অ্যাকাউন্ট মুছে ফেলুন?" else "Delete Savings Account?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isBn) {
                        "এই ${item.instrumentType.getDisplayName(language)} অ্যাকাউন্টটি তালিকা থেকে মুছে ফেলা হবে।"
                    } else {
                        "This will remove this ${item.instrumentType.getDisplayName(language)} entry from your savings list."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteSavingsInstrument(item.id)
                        onBack()
                    }
                ) {
                    Text(
                        text = AppStrings.t("delete", language),
                        color = ExpenseRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(AppStrings.t("cancel", language))
                }
            }
        )
    }
}

@Composable
private fun DetailBentoMetric(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    isDark: Boolean,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) {
            Color.White.copy(alpha = 0.05f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        },
        modifier = modifier.testTag(tag)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SavingsInstrumentEntryRow(
    entry: SavingsInstrumentEntry,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    incomeColor: Color,
    modifier: Modifier = Modifier
) {
    TranslucentCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        isDarkTheme = isDark
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = incomeColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = incomeColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.note.ifBlank { AppStrings.t("savings_deposit", language) },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = DateFormatter.formatFull(entry.timestamp, language),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.walletName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.08f)
                        ) {
                            Text(
                                text = entry.walletName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = CurrencyFormatter.format(entry.amount, currencySymbol, showSign = true, language = language),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = incomeColor
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavingsDepositBottomSheet(
    item: SavingsInstrument,
    accounts: List<AccountEntity>,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    accent: Color,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, note: String, account: AccountEntity?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isBn = language == AppLanguage.BANGLA

    val defaultInput = remember(item.id) {
        if (item.installmentAmount > 0.0) {
            if (item.installmentAmount % 1.0 == 0.0) item.installmentAmount.toLong().toString()
            else item.installmentAmount.toString()
        } else ""
    }
    var amountInput by remember { mutableStateOf(defaultInput) }
    var noteInput by remember { mutableStateOf("") }
    var selectedAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) CardBackgroundDark else Color(0xFFFDFDFF),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppStrings.t("pay_installment_label", language),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .size(32.dp)
                        .clickable { onDismiss() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }

            OutlinedTextField(
                value = amountInput,
                onValueChange = {
                    amountInput = it.filter { ch -> ch.isDigit() || ch == '.' }
                    errorMsg = null
                },
                label = { Text(if (isBn) "পরিমাণ ($currencySymbol)" else "Amount ($currencySymbol)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                label = { Text(if (isBn) "নোট (ঐচ্ছিক)" else "Note (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (accounts.isNotEmpty()) {
                Text(
                    text = if (isBn) "ওয়ালেট থেকে কাটুন (ঐচ্ছিক)" else "Deduct from Wallet (Optional)",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    )
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "wallet_none") {
                        FilterChip(
                            selected = selectedAccount == null,
                            onClick = { selectedAccount = null },
                            label = { Text(if (isBn) "শুধু রেকর্ড করুন" else "Record Only") }
                        )
                    }
                    items(accounts, key = { it.id }) { acc ->
                        FilterChip(
                            selected = selectedAccount?.id == acc.id,
                            onClick = { selectedAccount = acc },
                            label = { Text(acc.name) }
                        )
                    }
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall.copy(color = ExpenseRed)
                )
            }

            Button(
                onClick = {
                    val parsed = amountInput.toDoubleOrNull()
                    if (parsed == null || parsed <= 0.0) {
                        errorMsg = if (isBn) "সঠিক পরিমাণ লিখুন" else "Please enter a valid amount"
                    } else {
                        onConfirm(parsed, noteInput.trim(), selectedAccount)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = AppStrings.t("save", language),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

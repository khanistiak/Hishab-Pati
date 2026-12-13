package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Calculate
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
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.isSavingsAccount
import com.example.data.model.AppLanguage
import com.example.data.model.SavingsInstrument
import com.example.data.model.SavingsInstrumentEntry
import com.example.data.model.SavingsInstrumentType
import com.example.data.model.SavingsProviderType
import com.example.data.model.TransactionType
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CalculatorEvaluator
import com.example.ui.components.CalculatorKeypad
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.formatCalculatorDisplayExpression
import com.example.ui.components.formatEvaluatedNumber
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.navigation.rememberScreenLazyListState
import com.example.ui.theme.CardBackgroundDark
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsDetailScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    val instruments by viewModel.savingsInstruments.collectAsState()
    val selectedState by viewModel.selectedSavingsInstrument.collectAsState()
    val allEntries by viewModel.savingsInstrumentEntries.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val subcategories by viewModel.subcategories.collectAsState()
    val recurringRules by viewModel.recurringRules.collectAsState()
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
    var showRecurringSheet by remember { mutableStateOf(false) }
    var editingRecurringRule by remember { mutableStateOf<RecurringCommitmentRule?>(null) }

    BackHandler(
        enabled = currentSubScreen == SubScreen.SAVINGS_ITEM_DETAIL &&
            !showDepositSheet &&
            !showDeleteConfirm &&
            !showRecurringSheet,
        onBack = onBack
    )

    val itemEntries = remember(allEntries, item.id) {
        allEntries.filter { it.instrumentId == item.id }.sortedByDescending { it.timestamp }
    }
    val activeAccounts = remember(accounts) { accounts.filter { !it.isHidden } }
    val spendingAccounts = remember(accounts) { accounts.filter { !it.isHidden && !it.isSavingsAccount() } }
    val linkedRecurringRule = remember(recurringRules, item.id) {
        if (item.instrumentType != SavingsInstrumentType.DPS) null
        else recurringRules.firstOrNull { it.linkedDpsInstrumentId == item.id }
    }
    val savingsCategoryName = remember(categories) {
        categories.firstOrNull { !it.isIncome && !it.isTransfer && it.name.contains("Saving", ignoreCase = true) }?.name
            ?: categories.firstOrNull { !it.isIncome && !it.isTransfer }?.name
            ?: "Savings"
    }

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
                // 1. Clean Savings / DPS Hero Card
                item(key = "savings_detail_hero") {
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
                                        color = accent.copy(alpha = if (isDark) 0.22f else 0.14f),
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = providerIcon,
                                                contentDescription = providerSubtitle,
                                                tint = accent,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        val titleText = item.title.ifBlank { item.providerName.ifBlank { item.instrumentType.name } }
                                        Text(
                                            text = titleText,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = bilingualFontFamily(titleText, OutfitFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = providerSubtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = bilingualFontFamily(providerSubtitle, OutfitFontFamily),
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                val typeLabel = item.instrumentType.getDisplayName(language)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.copy(alpha = if (isDark) 0.22f else 0.13f)
                                ) {
                                    Text(
                                        text = typeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(typeLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            val depositedLabel = if (item.instrumentType == SavingsInstrumentType.DPS) {
                                AppStrings.t("deposited_so_far_label", language)
                            } else {
                                AppStrings.t("principal_amount_label", language)
                            }
                            Text(
                                text = depositedLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(depositedLabel, OutfitFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                val depositedText = CurrencyFormatter.format(
                                    item.depositedAmount,
                                    currencySymbol,
                                    language = language
                                )
                                Text(
                                    text = depositedText,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = bilingualFontFamily(depositedText, OutfitFontFamily),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = incomeColor,
                                        fontSize = 27.sp,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                                val pctText = CurrencyFormatter.formatPercent(pct, language)
                                Text(
                                    text = pctText,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = bilingualFontFamily(pctText, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (pct >= 100) incomeColor else accent,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = if (isDark) 0.5f else 0.8f
                                ),
                                strokeCap = StrokeCap.Round
                            )

                            if (item.instrumentType == SavingsInstrumentType.DPS) {
                                val paidCount = item.effectivePaidInstallments()
                                val totalCount = item.effectiveTotalInstallments()
                                val nextDueLabel = formatDpsDueDateDisplay(
                                    nextDueDateMillis = item.nextDueDateMillis,
                                    fallbackRuleDayOfMonth = linkedRecurringRule?.dayOfMonth,
                                    language = language
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val progressText = when {
                                        totalCount > 0 && paidCount >= totalCount ->
                                            if (isBn) "সকল কিস্তি সম্পন্ন (${CurrencyFormatter.formatNumber(paidCount, language)}/${CurrencyFormatter.formatNumber(totalCount, language)})"
                                            else "All installments paid ($paidCount/$totalCount)"
                                        totalCount > 0 ->
                                            if (isBn) "পরিশোধিত কিস্তি: ${CurrencyFormatter.formatNumber(paidCount, language)}/${CurrencyFormatter.formatNumber(totalCount, language)}"
                                            else "Paid installments: $paidCount/$totalCount"
                                        remainingInstallments == 0 ->
                                            if (isBn) "সকল কিস্তি সম্পন্ন হয়েছে" else "All installments completed"
                                        remainingInstallments != null ->
                                            if (isBn) "বাকি কিস্তি: প্রায় ${CurrencyFormatter.formatNumber(remainingInstallments, language)}টি"
                                            else "Remaining installments: ~$remainingInstallments"
                                        else ->
                                            if (isBn) "পরিশোধিত কিস্তি: ${CurrencyFormatter.formatNumber(paidCount, language)}"
                                            else "Paid installments: $paidCount"
                                    }
                                    Text(
                                        text = progressText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(progressText, OutfitFontFamily),
                                            color = if (totalCount > 0 && paidCount >= totalCount) incomeColor
                                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .testTag("dps_detail_paid_installments")
                                    )
                                    if (nextDueLabel != null && (totalCount <= 0 || paidCount < totalCount)) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        val dueChipText = if (isBn) "পরবর্তী: $nextDueLabel" else "Next due: $nextDueLabel"
                                        Text(
                                            text = dueChipText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(dueChipText, OutfitFontFamily),
                                                color = accent,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("dps_detail_next_due_date")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Clean Flat Key Details Card (No nested boxes)
                item(key = "savings_detail_metrics") {
                    TranslucentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        cornerRadius = BentoCardDefaults.CornerRadius,
                        isDarkTheme = isDark
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            if (item.instrumentType == SavingsInstrumentType.DPS) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = item.notes,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(item.notes, OutfitFontFamily),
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
                            .height(50.dp)
                            .testTag("savings_detail_pay_installment_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val payLabel = AppStrings.t("pay_installment_label", language)
                        Text(
                            text = payLabel,
                            fontFamily = bilingualFontFamily(payLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                // 3b. Clean Recurring DPS Installment Row (DPS only)
                if (item.instrumentType == SavingsInstrumentType.DPS) {
                    item(key = "savings_detail_dps_recurring") {
                        val recurringTitle = if (linkedRecurringRule != null) {
                            AppStrings.t("manage_dps_recurring", language)
                        } else {
                            AppStrings.t("add_dps_recurring", language)
                        }
                        val recurringSubtitle = if (linkedRecurringRule != null) {
                            val dayStr = CurrencyFormatter.formatNumber(linkedRecurringRule.dayOfMonth, language)
                            val amtStr = CurrencyFormatter.format(linkedRecurringRule.amount, currencySymbol, language = language)
                            if (isBn) "প্রতি মাসের $dayStr তারিখ · $amtStr" else "Monthly on day $dayStr · $amtStr"
                        } else {
                            if (isBn) "মাসিক ডিপিএস কিস্তির রিমাইন্ডার সেট করুন"
                            else "Schedule monthly DPS installment"
                        }
                        TranslucentCard(
                            onClick = {
                                editingRecurringRule = linkedRecurringRule ?: RecurringCommitmentRule(
                                    id = "",
                                    title = item.title.ifBlank { item.providerName.ifBlank { "DPS" } },
                                    amount = item.installmentAmount,
                                    type = TransactionType.EXPENSE,
                                    category = savingsCategoryName,
                                    subcategory = "DPS",
                                    accountId = spendingAccounts.firstOrNull()?.id ?: "",
                                    dayOfMonth = Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
                                    notes = "",
                                    linkedDpsInstrumentId = item.id
                                )
                                showRecurringSheet = true
                            },
                            cornerRadius = 18.dp,
                            isDarkTheme = isDark,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("savings_detail_dps_recurring_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = incomeColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Autorenew,
                                            contentDescription = null,
                                            tint = incomeColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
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
                                        text = recurringSubtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = bilingualFontFamily(recurringSubtitle, OutfitFontFamily),
                                            color = if (linkedRecurringRule != null) incomeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (linkedRecurringRule != null) FontWeight.SemiBold else FontWeight.Normal,
                                            fontFeatureSettings = "tnum"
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
        val walletChoices = remember(spendingAccounts, activeAccounts) {
            spendingAccounts.ifEmpty { activeAccounts }
        }
        val preferredWalletId = remember(linkedRecurringRule, walletChoices) {
            linkedRecurringRule?.accountId?.takeIf { id -> walletChoices.any { it.id == id } }
                ?: walletChoices.firstOrNull()?.id
        }
        DpsInstallmentPayBottomSheet(
            dpsTitle = item.title.ifBlank { item.providerName.ifBlank { item.instrumentType.getDisplayName(language) } },
            defaultInstallmentAmount = item.installmentAmount,
            paidInstallments = item.effectivePaidInstallments(),
            totalInstallments = item.effectiveTotalInstallments(),
            nextDueDateMillis = item.nextDueDateMillis,
            fallbackRuleDayOfMonth = linkedRecurringRule?.dayOfMonth,
            accounts = walletChoices,
            defaultAccountId = preferredWalletId,
            currencySymbol = currencySymbol,
            language = language,
            isDark = isDark,
            accent = accent,
            isDps = item.instrumentType == SavingsInstrumentType.DPS,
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

    if (showRecurringSheet) {
        AddRecurringCommitmentSheet(
            accounts = accounts,
            categories = categories,
            subcategories = subcategories,
            savingsInstruments = instruments,
            currencySymbol = currencySymbol,
            language = language,
            editingRule = editingRecurringRule,
            onDismiss = {
                showRecurringSheet = false
                editingRecurringRule = null
            },
            onSave = { rule ->
                viewModel.saveRecurringRule(rule)
                showRecurringSheet = false
                editingRecurringRule = null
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
    Column(modifier = modifier.testTag(tag)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = bilingualFontFamily(value, OutfitFontFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.5.sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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

internal fun formatDpsDueDateDisplay(
    nextDueDateMillis: Long?,
    fallbackRuleDayOfMonth: Int? = null,
    language: AppLanguage
): String? {
    val resolvedMillis = nextDueDateMillis?.takeIf { it > 0L } ?: fallbackRuleDayOfMonth?.let { day ->
        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val clampedDay = day.coerceIn(1, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        if (clampedDay < today) {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.add(Calendar.MONTH, 1)
            val maxNext = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
            cal.set(Calendar.DAY_OF_MONTH, day.coerceIn(1, maxNext))
        } else {
            cal.set(Calendar.DAY_OF_MONTH, clampedDay)
        }
        cal.timeInMillis
    } ?: return null
    val raw = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US).format(java.util.Date(resolvedMillis))
    return DateFormatter.localizeText(raw, language)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DpsInstallmentPayBottomSheet(
    dpsTitle: String,
    defaultInstallmentAmount: Double,
    paidInstallments: Int,
    totalInstallments: Int,
    nextDueDateMillis: Long?,
    fallbackRuleDayOfMonth: Int? = null,
    accounts: List<AccountEntity>,
    defaultAccountId: String?,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    accent: Color,
    isDps: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, note: String, account: AccountEntity?) -> Unit
) {
    var isCalculatorVisible by remember { mutableStateOf(false) }
    val latestCalcVisibleForSheet by rememberUpdatedState(isCalculatorVisible)
    val sheetCoroutineScope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { targetValue ->
            !(targetValue == SheetValue.Hidden && latestCalcVisibleForSheet)
        }
    )
    val isBn = language == AppLanguage.BANGLA

    val defaultInput = remember(dpsTitle, defaultInstallmentAmount) {
        if (defaultInstallmentAmount > 0.0) {
            formatEvaluatedNumber(defaultInstallmentAmount)
        } else ""
    }
    var amountExpression by remember { mutableStateOf(defaultInput) }
    var noteInput by remember { mutableStateOf("") }
    var selectedAccount by remember(accounts, defaultAccountId) {
        mutableStateOf(
            defaultAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
                ?: accounts.firstOrNull()
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val evaluatedAmount = remember(amountExpression) {
        CalculatorEvaluator.evaluate(amountExpression).takeIf { !it.isNaN() && !it.isInfinite() } ?: 0.0
    }
    val commitAndCloseCalculator: () -> Unit = {
        val evaluated = CalculatorEvaluator.evaluate(amountExpression)
        if (!evaluated.isNaN() && !evaluated.isInfinite()) {
            amountExpression = if (evaluated > 0.0) formatEvaluatedNumber(evaluated) else ""
        }
        isCalculatorVisible = false
    }

    val hostDensity = LocalDensity.current
    val isHostImeVisible = WindowInsets.ime.getBottom(hostDensity) > 0
    var isDialogImeVisible by remember { mutableStateOf(false) }
    var isNoteFocused by remember { mutableStateOf(false) }
    val isAnyImeVisible = isHostImeVisible || isDialogImeVisible
    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    ModalBottomSheet(
        onDismissRequest = {
            if (isCalculatorVisible) {
                commitAndCloseCalculator()
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = if (isDark) CardBackgroundDark else Color(0xFFFDFDFF),
        shape = sheetShape,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.statusBarsPadding(),
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = false
        )
    ) {
        val dialogDensity = LocalDensity.current
        val currentDialogImeVisible = WindowInsets.ime.getBottom(dialogDensity) > 0
        SideEffect {
            if (isDialogImeVisible != currentDialogImeVisible) {
                isDialogImeVisible = currentDialogImeVisible
            }
        }

        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current

        var wasImeVisible by remember { mutableStateOf(false) }
        LaunchedEffect(isAnyImeVisible) {
            if (wasImeVisible && !isAnyImeVisible && isNoteFocused) {
                focusManager.clearFocus(force = true)
            }
            wasImeVisible = isAnyImeVisible
        }

        ModalBottomSheetBackHandler {
            when {
                isCalculatorVisible -> commitAndCloseCalculator()
                isAnyImeVisible || isNoteFocused -> {
                    keyboardController?.hide()
                    focusManager.clearFocus(force = true)
                }
                else -> {
                    if (!isDismissing) {
                        isDismissing = true
                        sheetCoroutineScope.launch {
                            try {
                                sheetState.hide()
                            } finally {
                                onDismiss()
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .heightIn(min = if (isCalculatorVisible) 440.dp else 0.dp)
                .animateContentSize(animationSpec = tween(durationMillis = 200))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .then(if (!isAnyImeVisible) Modifier.navigationBarsPadding() else Modifier)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val sheetTitle = if (isDps) {
                            if (isBn) "ডিপিএস কিস্তি পরিশোধ" else "Pay DPS Installment"
                        } else {
                            AppStrings.t("pay_installment_label", language)
                        }
                        Text(
                            text = sheetTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = bilingualFontFamily(sheetTitle, OutfitFontFamily),
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (dpsTitle.isNotBlank()) {
                            val nextInstNum = if (totalInstallments > 0) {
                                (paidInstallments + 1).coerceAtMost(totalInstallments)
                            } else {
                                paidInstallments + 1
                            }
                            val subText = if (isDps) {
                                val instBadge = if (totalInstallments > 0) {
                                    if (isBn) "কিস্তি ${CurrencyFormatter.formatNumber(nextInstNum, language)}/${CurrencyFormatter.formatNumber(totalInstallments, language)}"
                                    else "Installment $nextInstNum/$totalInstallments"
                                } else {
                                    if (isBn) "কিস্তি #${CurrencyFormatter.formatNumber(nextInstNum, language)}"
                                    else "Installment #$nextInstNum"
                                }
                                "$dpsTitle · $instBadge"
                            } else {
                                dpsTitle
                            }
                            Text(
                                text = subText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(subText, OutfitFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .size(32.dp)
                            .clickable {
                                keyboardController?.hide()
                                focusManager.clearFocus(force = true)
                                isCalculatorVisible = false
                                onDismiss()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Tappable Amount field that opens the in-app CalculatorKeypad
                val amountLabel = if (isBn) "পরিমাণ ($currencySymbol)" else "Amount ($currencySymbol)"
                val formattedAmountDisplay = remember(amountExpression, language) {
                    if (amountExpression.isBlank()) ""
                    else formatCalculatorDisplayExpression(amountExpression, language)
                }
                val hasExprOp = amountExpression.any { it in "+-×÷%" }
                val amountPlaceholder = if (isBn) "ট্যাপ করে পরিমাণ লিখুন" else "Tap to calculate amount"

                Surface(
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus(force = true)
                        errorMsg = null
                        isCalculatorVisible = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCalculatorVisible) {
                        accent.copy(alpha = if (isDark) 0.14f else 0.06f)
                    } else if (isDark) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isCalculatorVisible) 1.6.dp else 1.dp,
                        color = when {
                            errorMsg != null -> ExpenseRed
                            isCalculatorVisible -> accent
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.65f else 0.95f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_deposit_amount_input")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = amountLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(amountLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCalculatorVisible) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = currencySymbol,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = bilingualFontFamily(currencySymbol, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = if (formattedAmountDisplay.isEmpty()) {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        } else {
                                            accent
                                        }
                                    )
                                )
                                Text(
                                    text = if (formattedAmountDisplay.isEmpty()) amountPlaceholder else formattedAmountDisplay,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = if (formattedAmountDisplay.isEmpty()) {
                                            bilingualFontFamily(amountPlaceholder, OutfitFontFamily)
                                        } else {
                                            bilingualFontFamily(formattedAmountDisplay, OutfitFontFamily)
                                        },
                                        fontWeight = if (formattedAmountDisplay.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                                        fontSize = if (formattedAmountDisplay.isEmpty()) 14.sp else 18.sp,
                                        color = if (formattedAmountDisplay.isEmpty()) {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (hasExprOp && evaluatedAmount > 0.0) {
                                    val eqLabel = "= ${CurrencyFormatter.format(evaluatedAmount, currencySymbol, language = language)}"
                                    Text(
                                        text = eqLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(eqLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = if (isDark) 0.22f else 0.12f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Calculate,
                                    contentDescription = amountLabel,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                val noteLabel = if (isBn) "নোট (ঐচ্ছিক)" else "Note (Optional)"
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = {
                        Text(
                            text = noteLabel,
                            fontFamily = bilingualFontFamily(noteLabel, OutfitFontFamily)
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = bilingualFontFamily(noteInput, OutfitFontFamily)
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            keyboardController?.hide()
                            focusManager.clearFocus(force = true)
                        }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            isNoteFocused = focusState.isFocused
                            if (focusState.isFocused && isCalculatorVisible) {
                                commitAndCloseCalculator()
                            }
                        }
                )

                if (accounts.isNotEmpty()) {
                    val deductLabel = if (isBn) "ওয়ালেট থেকে পরিশোধ করুন" else "Pay from Wallet"
                    Text(
                        text = deductLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bilingualFontFamily(deductLabel, OutfitFontFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                        )
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(accounts, key = { it.id }) { acc ->
                            FilterChip(
                                selected = selectedAccount?.id == acc.id,
                                onClick = {
                                    selectedAccount = acc
                                    keyboardController?.hide()
                                    focusManager.clearFocus(force = true)
                                },
                                label = {
                                    Text(
                                        text = acc.name,
                                        fontFamily = bilingualFontFamily(acc.name, OutfitFontFamily)
                                    )
                                }
                            )
                        }
                        item(key = "wallet_none") {
                            val noneText = if (isBn) "শুধু রেকর্ড করুন" else "Record Only"
                            FilterChip(
                                selected = selectedAccount == null,
                                onClick = {
                                    selectedAccount = null
                                    keyboardController?.hide()
                                    focusManager.clearFocus(force = true)
                                },
                                label = {
                                    Text(
                                        text = noneText,
                                        fontFamily = bilingualFontFamily(noneText, OutfitFontFamily)
                                    )
                                }
                            )
                        }
                    }

                    val chosenWallet = selectedAccount
                    if (chosenWallet != null) {
                        val transferPreview = if (isBn) {
                            "সেভিংস ট্রান্সফার: ${chosenWallet.name} → $dpsTitle"
                        } else {
                            "Savings Transfer: ${chosenWallet.name} → $dpsTitle"
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = if (isDark) 0.16f else 0.08f),
                            border = BorderStroke(1.dp, accent.copy(alpha = if (isDark) 0.28f else 0.18f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = transferPreview,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(transferPreview, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = bilingualFontFamily(errorMsg!!, OutfitFontFamily),
                            color = ExpenseRed
                        )
                    )
                }

                Button(
                    onClick = {
                        if (isCalculatorVisible) {
                            commitAndCloseCalculator()
                        }
                        val parsed = CalculatorEvaluator.evaluate(amountExpression)
                            .takeIf { !it.isNaN() && !it.isInfinite() }
                        if (parsed == null || parsed <= 0.0) {
                            errorMsg = if (isBn) "সঠিক পরিমাণ লিখুন" else "Please enter a valid amount"
                        } else {
                            keyboardController?.hide()
                            focusManager.clearFocus(force = true)
                            onConfirm(parsed, noteInput.trim(), selectedAccount)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_dps_pay_button")
                ) {
                    val confirmLabel = if (isDps) {
                        if (isBn) "পরিশোধ করুন" else "Pay"
                    } else {
                        AppStrings.t("save", language)
                    }
                    Text(
                        text = confirmLabel,
                        fontFamily = bilingualFontFamily(confirmLabel, OutfitFontFamily),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Soft dim scrim + In-App Calculator Keypad overlay
            val scrimTargetColor = when {
                !isCalculatorVisible -> Color.Transparent
                isDark -> Color.Black.copy(alpha = 0.56f)
                else -> Color.Black.copy(alpha = 0.34f)
            }
            val animatedScrimColor by animateColorAsState(
                targetValue = scrimTargetColor,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                label = "savings_deposit_calc_scrim"
            )
            if (isCalculatorVisible || animatedScrimColor.alpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(animatedScrimColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            commitAndCloseCalculator()
                        }
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isCalculatorVisible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(durationMillis = 160)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(durationMillis = 140)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                CalculatorKeypad(
                    expression = amountExpression,
                    onExpressionChange = {
                        amountExpression = it
                        errorMsg = null
                    },
                    onDone = { evaluated ->
                        amountExpression = if (evaluated > 0.0) formatEvaluatedNumber(evaluated) else ""
                        isCalculatorVisible = false
                    },
                    onDismiss = commitAndCloseCalculator,
                    language = language,
                    currencySymbol = currencySymbol
                )
            }
        }
    }
}

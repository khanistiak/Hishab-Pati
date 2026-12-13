package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.SavingsInstrument
import com.example.data.model.SavingsInstrumentType
import com.example.data.model.SavingsProviderType
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.HishabPatiDatePickerDialog
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.navigation.rememberScreenLazyListState
import com.example.ui.screens.accounts.BankInstitutionPickerSheet
import com.example.ui.screens.accounts.MfsProviderPickerSheet
import com.example.ui.theme.CardBackgroundDark
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

private fun formatCleanDecimal(value: Double): String {
    if (value <= 0.0) return ""
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditSavingsInstrumentScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    val editingItem by viewModel.savingsInstrumentToEdit.collectAsState()
    val defaultType by viewModel.defaultSavingsInstrumentType.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val accounts by viewModel.accounts.collectAsState()

    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val primary = MaterialTheme.colorScheme.primary
    val primaryGradient = LocalPrimaryCtaGradient.current

    var instrumentType by remember(editingItem?.id, defaultType) {
        mutableStateOf(editingItem?.instrumentType ?: defaultType)
    }
    var providerType by remember(editingItem?.id) {
        mutableStateOf(editingItem?.providerType ?: SavingsProviderType.BANK)
    }
    var title by remember(editingItem?.id) { mutableStateOf(editingItem?.title ?: "") }
    var providerName by remember(editingItem?.id) { mutableStateOf(editingItem?.providerName ?: "") }
    var last4 by remember(editingItem?.id) { mutableStateOf(editingItem?.accountNumberLast4 ?: "") }
    var installmentInput by remember(editingItem?.id) {
        mutableStateOf(formatCleanDecimal(editingItem?.installmentAmount ?: 0.0))
    }
    var depositedInput by remember(editingItem?.id) {
        mutableStateOf(formatCleanDecimal(editingItem?.depositedAmount ?: 0.0))
    }
    var totalInput by remember(editingItem?.id) {
        mutableStateOf(formatCleanDecimal(editingItem?.totalAmount ?: 0.0))
    }
    var tenureMonths by remember(editingItem?.id) { mutableStateOf(editingItem?.tenureMonths ?: 0) }
    var interestRateInput by remember(editingItem?.id) {
        mutableStateOf(formatCleanDecimal(editingItem?.interestRate ?: 0.0))
    }
    var maturityMillis by remember(editingItem?.id) { mutableStateOf(editingItem?.maturityDateMillis) }
    var notes by remember(editingItem?.id) { mutableStateOf(editingItem?.notes ?: "") }
    var selectedColorHex by remember(editingItem?.id) { mutableStateOf(editingItem?.colorHex ?: "") }

    var showBankPicker by remember { mutableStateOf(false) }
    var showMfsPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var hasFocusedInput by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var wasImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible && hasFocusedInput) {
            focusManager.clearFocus(force = true)
        }
        wasImeVisible = isImeVisible
    }

    BackHandler(
        enabled = currentSubScreen == SubScreen.ADD_EDIT_SAVINGS &&
            !showBankPicker &&
            !showMfsPicker &&
            !showDatePicker
    ) {
        if (isImeVisible || hasFocusedInput) {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        } else {
            onBack()
        }
    }

    val customBanks = remember(accounts) {
        accounts.mapNotNull { it.institution.takeIf { b -> b.isNotBlank() } }.distinct()
    }

    val colorChoices = remember {
        listOf("#4F46E5", "#059669", "#0EA5E9", "#E2136E", "#F26522", "#8C3494", "#D97706")
    }

    val maturityStrPreview = remember(maturityMillis) {
        maturityMillis?.let { SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(it)) } ?: ""
    }

    val previewItem = remember(
        editingItem,
        title,
        instrumentType,
        providerType,
        providerName,
        last4,
        installmentInput,
        depositedInput,
        totalInput,
        tenureMonths,
        interestRateInput,
        maturityMillis,
        maturityStrPreview,
        selectedColorHex
    ) {
        SavingsInstrument(
            id = editingItem?.id ?: "preview",
            title = title,
            instrumentType = instrumentType,
            providerType = providerType,
            providerName = providerName,
            accountNumberLast4 = last4,
            installmentAmount = installmentInput.toDoubleOrNull() ?: 0.0,
            depositedAmount = depositedInput.toDoubleOrNull() ?: 0.0,
            totalAmount = totalInput.toDoubleOrNull() ?: 0.0,
            tenureMonths = tenureMonths,
            interestRate = interestRateInput.toDoubleOrNull() ?: 0.0,
            maturityDateMillis = maturityMillis,
            maturityDateStr = maturityStrPreview,
            colorHex = selectedColorHex,
            notes = notes
        )
    }

    val listState = viewModel.rememberScreenLazyListState(
        screenOverride = SubScreen.ADD_EDIT_SAVINGS
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 6.dp
    )

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            Surface(
                color = if (isDark) CardBackgroundDark.copy(alpha = 0.96f) else Color.White.copy(alpha = 0.96f),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            val cleanProvider = providerName.trim()
                            val instAmt = installmentInput.toDoubleOrNull() ?: 0.0
                            val depAmt = depositedInput.toDoubleOrNull() ?: 0.0
                            val totAmt = totalInput.toDoubleOrNull() ?: 0.0
                            val rate = interestRateInput.toDoubleOrNull() ?: 0.0

                            if (instrumentType == SavingsInstrumentType.DPS && instAmt <= 0.0 && depAmt <= 0.0) {
                                errorMessage = if (isBn) "ডিপিএস কিস্তির পরিমাণ লিখুন" else "Please enter the DPS installment amount"
                                return@Button
                            }
                            if (instrumentType == SavingsInstrumentType.FDR && depAmt <= 0.0) {
                                errorMessage = if (isBn) "মূল আমানতের পরিমাণ লিখুন" else "Please enter the principal amount"
                                return@Button
                            }

                            val computedTotal = when {
                                totAmt > 0.0 -> totAmt
                                instrumentType == SavingsInstrumentType.DPS && instAmt > 0.0 && tenureMonths > 0 ->
                                    instAmt * tenureMonths
                                else -> depAmt
                            }
                            val resolvedTitle = title.trim().ifBlank {
                                if (cleanProvider.isNotBlank()) "$cleanProvider ${instrumentType.name}"
                                else instrumentType.getDisplayName(language)
                            }
                            val item = SavingsInstrument(
                                id = editingItem?.id ?: "si_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
                                title = resolvedTitle,
                                instrumentType = instrumentType,
                                providerType = providerType,
                                providerName = cleanProvider,
                                accountNumberLast4 = last4.trim(),
                                installmentAmount = if (instrumentType == SavingsInstrumentType.DPS) instAmt else 0.0,
                                depositedAmount = depAmt,
                                totalAmount = computedTotal,
                                tenureMonths = tenureMonths,
                                interestRate = rate,
                                maturityDateMillis = maturityMillis,
                                maturityDateStr = maturityStrPreview,
                                colorHex = selectedColorHex,
                                notes = notes.trim(),
                                createdAt = editingItem?.createdAt ?: System.currentTimeMillis()
                            )
                            viewModel.saveSavingsInstrument(item)
                            onBack()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(primaryGradient)
                            .testTag("save_savings_instrument_button")
                    ) {
                        Text(
                            text = AppStrings.t("save", language),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .onFocusChanged { hasFocusedInput = it.hasFocus }
                    .recordFrostedBackdrop(
                        scrollLayout.backdropState,
                        listState,
                        scrollLayout.contentGraphicsLayer
                    )
                    .testTag("add_edit_savings_lazy_column"),
                contentPadding = PaddingValues(
                    top = scrollLayout.contentPadding.calculateTopPadding() + 4.dp,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp
                )
            ) {
                // Live Card Preview
                item(key = "savings_card_preview") {
                    SavingsInstrumentCard(
                        item = previewItem,
                        currencySymbol = currencySymbol,
                        language = language,
                        onClick = {},
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // Instrument Type (DPS / FDR) & Provider Type (Bank / MFS)
                item(key = "savings_type_selector") {
                    TranslucentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        cornerRadius = BentoCardDefaults.CornerRadius,
                        isDarkTheme = isDark
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isBn) "সঞ্চয়ের ধরন ও মাধ্যম" else "Savings Type & Provider",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SavingsInstrumentType.entries.forEach { t ->
                                    val selected = instrumentType == t
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(1.dp, if (selected) primary else Color.Transparent),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { instrumentType = t }
                                            .testTag("savings_type_${t.name.lowercase()}")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = t.getDisplayName(language),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SavingsProviderType.entries.forEach { p ->
                                    val selected = providerType == p
                                    val pIcon = if (p == SavingsProviderType.MFS) {
                                        Icons.Default.Smartphone
                                    } else {
                                        Icons.Default.AccountBalance
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                if (providerType != p) {
                                                    providerType = p
                                                    providerName = ""
                                                }
                                            }
                                            .testTag("savings_provider_${p.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = pIcon,
                                                contentDescription = null,
                                                tint = if (selected) primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = p.getDisplayName(language),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Provider Picker + Account Name / Last 4
                item(key = "savings_provider_fields") {
                    TranslucentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        cornerRadius = BentoCardDefaults.CornerRadius,
                        isDarkTheme = isDark
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val pickerLabel = if (providerType == SavingsProviderType.BANK) {
                                if (isBn) "ব্যাংক নির্বাচন করুন" else "Select Bank"
                            } else {
                                if (isBn) "এমএফএস প্রোভাইডার নির্বাচন করুন (bKash, Nagad...)" else "Select MFS Provider (bKash, Nagad...)"
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.35f else 0.48f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (providerType == SavingsProviderType.BANK) {
                                            showBankPicker = true
                                        } else {
                                            showMfsPicker = true
                                        }
                                    }
                                    .testTag("savings_provider_picker_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pickerLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = providerName.ifBlank {
                                                if (isBn) "তালিকা থেকে বাছাই করুন" else "Tap to choose"
                                            },
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = primary
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = title,
                                onValueChange = {
                                    title = it
                                    errorMessage = null
                                },
                                label = {
                                    Text(if (isBn) "অ্যাকাউন্টের নাম / শিরোনাম" else "Account Title (e.g. Monthly DPS)")
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("savings_title_input")
                            )

                            OutlinedTextField(
                                value = last4,
                                onValueChange = { last4 = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = { Text(if (isBn) "শেষ ৪ ডিজিট (ঐচ্ছিক)" else "Last 4 Digits (Optional)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Core Amounts & Maturity Date
                item(key = "savings_amounts_fields") {
                    TranslucentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        cornerRadius = BentoCardDefaults.CornerRadius,
                        isDarkTheme = isDark
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (instrumentType == SavingsInstrumentType.DPS) {
                                    if (isBn) "ডিপিএস ও মেয়াদপূর্তির তথ্য" else "DPS & Maturity Details"
                                } else {
                                    if (isBn) "এফডিআর ও মেয়াদপূর্তির তথ্য" else "FDR & Maturity Details"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )

                            if (instrumentType == SavingsInstrumentType.DPS) {
                                OutlinedTextField(
                                    value = installmentInput,
                                    onValueChange = {
                                        installmentInput = it.filter { ch -> ch.isDigit() || ch == '.' }
                                        errorMessage = null
                                    },
                                    label = { Text("${AppStrings.t("dps_amount_label", language)} ($currencySymbol)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("savings_dps_amount_input")
                                )

                                // Tenure helper chips for fast DPS maturity & total computation
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (isBn) "মেয়াদ (মাস) — ঐচ্ছিক" else "Tenure Presets (Months)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                        )
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(12, 24, 36, 60, 120).forEach { m ->
                                            FilterChip(
                                                selected = tenureMonths == m,
                                                onClick = {
                                                    tenureMonths = m
                                                    val cal = Calendar.getInstance().apply { add(Calendar.MONTH, m) }
                                                    maturityMillis = cal.timeInMillis
                                                    val inst = installmentInput.toDoubleOrNull() ?: 0.0
                                                    if (inst > 0.0 && totalInput.isBlank()) {
                                                        totalInput = formatCleanDecimal(inst * m)
                                                    }
                                                },
                                                label = {
                                                    Text(
                                                        if (isBn) "${CurrencyFormatter.formatNumber(m, language)} মাস" else "$m mo"
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = depositedInput,
                                onValueChange = {
                                    depositedInput = it.filter { ch -> ch.isDigit() || ch == '.' }
                                    errorMessage = null
                                },
                                label = {
                                    val lbl = if (instrumentType == SavingsInstrumentType.DPS) {
                                        AppStrings.t("deposited_so_far_label", language)
                                    } else {
                                        AppStrings.t("principal_amount_label", language)
                                    }
                                    Text("$lbl ($currencySymbol)")
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("savings_deposited_input")
                            )

                            OutlinedTextField(
                                value = totalInput,
                                onValueChange = {
                                    totalInput = it.filter { ch -> ch.isDigit() || ch == '.' }
                                    errorMessage = null
                                },
                                label = {
                                    val lbl = if (instrumentType == SavingsInstrumentType.DPS) {
                                        AppStrings.t("total_amount_label", language)
                                    } else {
                                        AppStrings.t("maturity_value_label", language)
                                    }
                                    Text("$lbl ($currencySymbol)")
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("savings_total_amount_input")
                            )

                            // Maturity Date Picker trigger
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.35f else 0.48f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showDatePicker = true }
                                    .testTag("savings_maturity_date_picker_btn")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = AppStrings.t("maturity_date_label", language),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                                )
                                            )
                                            Text(
                                                text = resolveSavingsMaturityDisplay(previewItem, language),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = interestRateInput,
                                onValueChange = { interestRateInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("${AppStrings.t("profit_rate_label", language)} (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text(if (isBn) "নোট (ঐচ্ছিক)" else "Notes (Optional)") },
                                singleLine = false,
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Accent Color Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                colorChoices.forEach { hex ->
                                    val c = parseSavingsHexColor(hex, primary)
                                    val selected = selectedColorHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(if (selected) 30.dp else 24.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .clickable { selectedColorHex = hex }
                                    )
                                }
                            }

                            if (!errorMessage.isNullOrBlank()) {
                                Text(
                                    text = errorMessage!!,
                                    style = MaterialTheme.typography.bodySmall.copy(color = ExpenseRed)
                                )
                            }
                        }
                    }
                }
            }

            ScrollAwareFixedHeader(
                layoutState = scrollLayout,
                testTag = "add_edit_savings_fixed_header"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.7f else 0.9f),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("add_edit_savings_back_btn"),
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
                        text = if (editingItem != null) {
                            AppStrings.t("edit_savings_item", language)
                        } else {
                            AppStrings.t("add_savings_item", language)
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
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

    if (showBankPicker) {
        BankInstitutionPickerSheet(
            currentInstitution = providerName,
            customInstitutions = customBanks,
            onSelectBank = { bank ->
                providerName = bank
                showBankPicker = false
            },
            onDismiss = { showBankPicker = false }
        )
    }

    if (showMfsPicker) {
        MfsProviderPickerSheet(
            currentProviderName = providerName,
            onSelectProvider = { info ->
                providerName = info.name
                showMfsPicker = false
            },
            onDismiss = { showMfsPicker = false }
        )
    }

    if (showDatePicker) {
        HishabPatiDatePickerDialog(
            initialSelectedDateMillis = maturityMillis ?: System.currentTimeMillis(),
            onDateSelected = { selectedMillis ->
                maturityMillis = selectedMillis
                showDatePicker = false
            },
            onDismissRequest = { showDatePicker = false },
            language = language,
            titleText = AppStrings.t("maturity_date_label", language)
        )
    }
}

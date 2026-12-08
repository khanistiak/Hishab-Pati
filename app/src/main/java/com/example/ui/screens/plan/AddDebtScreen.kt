package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserSettingsPreferences
import com.example.data.local.entity.DebtEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.DebtType
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.HishabPatiDatePickerDialog
import com.example.ui.components.TranslucentCard
import com.example.ui.screens.home.resolveAccountCardColor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class DebtDurationPreset(val label: String, val months: Int, val years: Int = 0) {
    M1("1M", months = 1),
    M2("2M", months = 2),
    M3("3M", months = 3),
    M6("6M", months = 6),
    Y1("1Y", months = 0, years = 1),
    CUSTOM("Custom Date", months = 0)
}

private fun sanitizeAddDebtAmountInput(raw: String): String {
    val ascii = raw.map { ch ->
        when (ch) {
            '০' -> '0'
            '১' -> '1'
            '২' -> '2'
            '৩' -> '3'
            '৪' -> '4'
            '৫' -> '5'
            '৬' -> '6'
            '৭' -> '7'
            '৮' -> '8'
            '৯' -> '9'
            else -> ch
        }
    }.joinToString("")

    val cleaned = StringBuilder()
    var hasDot = false
    var decimalDigits = 0
    var integerDigits = 0

    for (ch in ascii) {
        when {
            ch.isDigit() -> {
                if (hasDot) {
                    if (decimalDigits < 2) {
                        cleaned.append(ch)
                        decimalDigits++
                    }
                } else {
                    if (integerDigits < 12) {
                        cleaned.append(ch)
                        integerDigits++
                    }
                }
            }
            ch == '.' && !hasDot -> {
                if (cleaned.isEmpty()) {
                    cleaned.append('0')
                    integerDigits = 1
                }
                cleaned.append('.')
                hasDot = true
            }
        }
    }
    return cleaned.toString()
}

private fun formatInitialDebtAmountForInput(amount: Double): String {
    if (amount <= 0.0) return ""
    return if (amount % 1.0 == 0.0) {
        amount.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", amount).trimEnd('0').trimEnd('.')
    }
}

private fun localizedPresetLabel(preset: DebtDurationPreset, isBn: Boolean): String {
    return when (preset) {
        DebtDurationPreset.M1 -> if (isBn) "১ম" else "1M"
        DebtDurationPreset.M2 -> if (isBn) "২ম" else "2M"
        DebtDurationPreset.M3 -> if (isBn) "৩ম" else "3M"
        DebtDurationPreset.M6 -> if (isBn) "৬ম" else "6M"
        DebtDurationPreset.Y1 -> if (isBn) "১ব" else "1Y"
        DebtDurationPreset.CUSTOM -> if (isBn) "কাস্টম" else "Custom"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDebtScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    BackHandler(
        enabled = currentSubScreen == SubScreen.ADD_DEBT,
        onBack = onBack
    )

    val debtToEdit by viewModel.debtToEdit.collectAsState()
    val initialType by viewModel.debtFilterType.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)

    val visibleAccounts = remember(accounts, debtToEdit?.accountId) {
        val nonHidden = accounts.filter { !it.isHidden }.ifEmpty { accounts }
        val boundAcc = debtToEdit?.accountId?.takeIf { it.isNotBlank() }?.let { id ->
            accounts.firstOrNull { it.id == id }
        }
        if (boundAcc != null && nonHidden.none { it.id == boundAcc.id }) {
            listOf(boundAcc) + nonHidden
        } else {
            nonHidden
        }
    }
    val defaultWallet = remember(visibleAccounts, extendedSettings.defaultWalletId) {
        UserSettingsPreferences.resolveDefaultWallet(visibleAccounts, extendedSettings.defaultWalletId)
            ?: visibleAccounts.firstOrNull()
    }

    val editKey = debtToEdit?.id ?: "new"
    var debtType by remember(editKey) { mutableStateOf(debtToEdit?.type ?: initialType) }
    var personName by remember(editKey) { mutableStateOf(debtToEdit?.personName ?: "") }
    var reason by remember(editKey) { mutableStateOf(debtToEdit?.reason ?: "") }
    var initialAmountStr by remember(editKey) {
        mutableStateOf(
            debtToEdit?.let { formatInitialDebtAmountForInput(it.totalAmount) } ?: ""
        )
    }
    var amountError by remember(editKey) { mutableStateOf<String?>(null) }

    var selectedWalletId by remember(editKey) {
        val initialWallet = debtToEdit?.accountId?.takeIf { it.isNotBlank() }
            ?: defaultWallet?.id
            ?: accounts.firstOrNull()?.id
            ?: ""
        mutableStateOf(initialWallet)
    }

    LaunchedEffect(visibleAccounts, defaultWallet?.id) {
        if (selectedWalletId.isBlank() || accounts.none { it.id == selectedWalletId }) {
            selectedWalletId = defaultWallet?.id ?: visibleAccounts.firstOrNull()?.id ?: ""
        }
    }

    val colorOptions = remember {
        listOf(
            Color(0xFF3B82F6) to "#3B82F6",
            Color(0xFF8B5CF6) to "#8B5CF6",
            Color(0xFFEC4899) to "#EC4899",
            Color(0xFFEF4444) to "#EF4444",
            Color(0xFFF97316) to "#F97316",
            Color(0xFFF59E0B) to "#F59E0B"
        )
    }
    var selectedColorIndex by remember(editKey) {
        val idx = colorOptions.indexOfFirst { it.second.equals(debtToEdit?.colorHex, ignoreCase = true) }
        mutableIntStateOf(if (idx >= 0) idx else 0)
    }

    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }
    var createdDateMillis by remember(editKey) {
        val initialCreated = debtToEdit?.createdAt?.takeIf { it > 0L }
            ?: debtToEdit?.createdDateStr?.let { DebtEntity.parseFlexibleDebtDateMillis(it) }
            ?: System.currentTimeMillis()
        mutableLongStateOf(initialCreated)
    }
    var tentativeCloseMillis by remember(editKey) {
        mutableStateOf(debtToEdit?.resolvedDueDateMillis())
    }

    fun startOfDayMillis(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun calculateClosing(startMillis: Long, preset: DebtDurationPreset): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            if (preset.years > 0) add(Calendar.YEAR, preset.years)
            else if (preset.months > 0) add(Calendar.MONTH, preset.months)
        }
        return cal.timeInMillis
    }

    var activePreset by remember(editKey) {
        val resolvedClose = debtToEdit?.resolvedDueDateMillis()
        val initialPreset: DebtDurationPreset? = if (resolvedClose != null) {
            val start = debtToEdit?.createdAt?.takeIf { it > 0L } ?: System.currentTimeMillis()
            val matching = DebtDurationPreset.entries.filter { it != DebtDurationPreset.CUSTOM }.find {
                val expected = calculateClosing(start, it)
                kotlin.math.abs(expected - resolvedClose) <= 86400000L * 2
            }
            matching ?: DebtDurationPreset.CUSTOM
        } else null
        mutableStateOf(initialPreset)
    }

    var showCreatedDatePicker by remember { mutableStateOf(false) }
    var showTentativeDatePicker by remember { mutableStateOf(false) }

    var isAmountFocused by remember { mutableStateOf(false) }
    var isPersonFocused by remember { mutableStateOf(false) }
    var isReasonFocused by remember { mutableStateOf(false) }

    val amountFocusRequester = remember { FocusRequester() }
    val personFocusRequester = remember { FocusRequester() }
    val reasonFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val listState = viewModel.rememberScreenLazyListState(
        subKey = debtToEdit?.id ?: "new",
        screenOverride = SubScreen.ADD_DEBT
    )

    val isPayable = debtType == DebtType.BORROWED
    val activeFlowAccent = if (isPayable) ExpenseRed else IncomeGreen
    val activeFlowAccentTint = if (isDark) {
        if (isPayable) Color(0xFFF87171) else Color(0xFF34D399)
    } else {
        if (isPayable) Color(0xFFDC2626) else Color(0xFF059669)
    }
    val activeColor = colorOptions[selectedColorIndex].first
    val activeColorHex = colorOptions[selectedColorIndex].second
    val parsedAmount = initialAmountStr.toDoubleOrNull() ?: 0.0
    val cardBg = BentoCardDefaults.containerColor(isDark)

    // Start Date Picker (Theme-matched Liquid Glass Dialog)
    if (showCreatedDatePicker) {
        HishabPatiDatePickerDialog(
            initialSelectedDateMillis = createdDateMillis,
            language = language,
            titleText = if (isBn) "শুরুর তারিখ" else "Start Date",
            firstDayOfWeek = extendedSettings.startOfWeek,
            onDateSelected = { newStart ->
                createdDateMillis = newStart
                activePreset?.let { p ->
                    if (p != DebtDurationPreset.CUSTOM) {
                        tentativeCloseMillis = calculateClosing(newStart, p)
                    } else if (
                        tentativeCloseMillis != null &&
                        startOfDayMillis(tentativeCloseMillis!!) < startOfDayMillis(newStart)
                    ) {
                        tentativeCloseMillis = newStart
                    }
                }
                showCreatedDatePicker = false
            },
            onDismissRequest = { showCreatedDatePicker = false }
        )
    }

    // Due / Target Date Picker (Theme-matched Liquid Glass Dialog)
    if (showTentativeDatePicker) {
        HishabPatiDatePickerDialog(
            initialSelectedDateMillis = tentativeCloseMillis ?: createdDateMillis,
            language = language,
            titleText = if (isBn) "নির্ধারিত তারিখ" else "Due / Target Date",
            minDateMillis = createdDateMillis,
            firstDayOfWeek = extendedSettings.startOfWeek,
            onDateSelected = { chosen ->
                tentativeCloseMillis = if (startOfDayMillis(chosen) < startOfDayMillis(createdDateMillis)) {
                    createdDateMillis
                } else {
                    chosen
                }
                activePreset = DebtDurationPreset.CUSTOM
                showTentativeDatePicker = false
            },
            onDismissRequest = { showTentativeDatePicker = false }
        )
    }

    val submitDebt: () -> Unit = {
        val amt = initialAmountStr.toDoubleOrNull() ?: 0.0
        if (amt <= 0.0) {
            amountError = AppStrings.t("invalid_amount_error", language)
            coroutineScope.launch {
                listState.animateScrollToItem(1)
                runCatching { amountFocusRequester.requestFocus() }
                keyboardController?.show()
            }
        } else {
            amountError = null
            runCatching { focusManager.clearFocus() }
            keyboardController?.hide()

            val fallbackName = if (isBn) "অজানা" else "Unknown"
            val name = if (personName.isBlank()) fallbackName else personName.trim()
            val createdStr = dateFormatter.format(Date(createdDateMillis))
            val tentativeStr = tentativeCloseMillis?.let { dateFormatter.format(Date(it)) } ?: ""
            val resolvedAccountId = if (accounts.any { it.id == selectedWalletId }) {
                selectedWalletId
            } else {
                defaultWallet?.id ?: visibleAccounts.firstOrNull()?.id ?: ""
            }
            val shouldBindWallet = resolvedAccountId.isNotBlank()

            val newDebt = if (debtToEdit != null) {
                val newRemaining = (amt - debtToEdit!!.paidAmount).coerceAtLeast(0.0)
                debtToEdit!!.copy(
                    personName = name,
                    amount = newRemaining,
                    totalAmount = amt,
                    isSettled = amt > 0.0 && newRemaining <= 0.001,
                    type = debtType,
                    reason = reason.trim(),
                    dueDate = tentativeStr,
                    colorHex = activeColorHex,
                    createdAt = createdDateMillis,
                    createdDateStr = createdStr,
                    tentativeCloseDate = tentativeCloseMillis,
                    tentativeCloseDateStr = tentativeStr,
                    notes = debtToEdit?.notes ?: "",
                    tags = debtToEdit?.tags ?: "",
                    includeInBalance = true,
                    bindToWallet = shouldBindWallet,
                    accountId = resolvedAccountId
                )
            } else {
                DebtEntity(
                    id = "debt_${UUID.randomUUID().toString().take(8)}",
                    personName = name,
                    amount = amt,
                    totalAmount = amt,
                    paidAmount = 0.0,
                    type = debtType,
                    reason = reason.trim(),
                    dueDate = tentativeStr,
                    colorHex = activeColorHex,
                    createdAt = createdDateMillis,
                    createdDateStr = createdStr,
                    tentativeCloseDate = tentativeCloseMillis,
                    tentativeCloseDateStr = tentativeStr,
                    notes = "",
                    tags = "",
                    includeInBalance = true,
                    bindToWallet = shouldBindWallet,
                    accountId = resolvedAccountId,
                    isSettled = false
                )
            }

            if (debtToEdit != null) {
                viewModel.updateDebt(newDebt)
            } else {
                viewModel.insertDebt(newDebt)
            }
            onBack()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        modifier = modifier.imePadding(),
        topBar = {
            val headerTitle = if (debtToEdit != null) {
                if (isBn) "ঋণ সম্পাদনা" else "Edit Debt"
            } else {
                if (isBn) "নতুন ঋণ" else "Add Debt"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.85f),
                    border = BorderStroke(
                        1.dp,
                        if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.72f)
                    ),
                    modifier = Modifier.size(42.dp),
                    onClick = {
                        runCatching { focusManager.clearFocus() }
                        keyboardController?.hide()
                        onBack()
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = AppStrings.t("back", language),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = bilingualFontFamily(headerTitle, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        },
        bottomBar = {
            val primaryColor = MaterialTheme.colorScheme.primary
            val primaryDeep = lerp(primaryColor, Color(0xFF0F172A), 0.24f)
            val ctaGradient = Brush.horizontalGradient(
                colors = listOf(primaryColor, primaryDeep)
            )
            val saveLabel = if (debtToEdit != null) {
                if (isBn) "ঋণ আপডেট করুন" else "Update Debt"
            } else {
                if (isBn) "ঋণ সংরক্ষণ করুন" else "Save Debt"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = primaryColor.copy(alpha = 0.28f),
                            spotColor = primaryColor.copy(alpha = 0.36f)
                        )
                        .clip(CircleShape)
                        .background(ctaGradient, CircleShape)
                        .clickable(onClick = submitDebt)
                        .testTag("save_debt_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = saveLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(saveLabel, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                    )
                }
            }
        }
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .testTag("add_debt_lazy_column"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Sleek Liquid Glass Sliding Segmented Switch: Borrowed vs Lent
            item(key = "debt_type_switcher") {
                DebtTypeGlassSwitcher(
                    isPayable = isPayable,
                    language = language,
                    isDark = isDark,
                    onSelectType = { debtType = it }
                )
            }

            // 2. Hero Amount Bento Card
            item(key = "debt_amount_card") {
                val amountLabel = if (isPayable) {
                    if (isBn) "ধার নেওয়ার পরিমাণ" else "Amount Borrowed"
                } else {
                    if (isBn) "ধার দেওয়ার পরিমাণ" else "Amount Lent"
                }
                DebtBentoInputCard(
                    leadingIcon = Icons.Rounded.Payments,
                    iconTint = activeFlowAccentTint,
                    badgeTint = activeFlowAccent,
                    activeAccentColor = activeFlowAccent,
                    isFocused = isAmountFocused,
                    isError = amountError != null,
                    iconContentDescription = AppStrings.t("amount", language),
                    testTag = "debt_amount_card",
                    onClick = {
                        runCatching { amountFocusRequester.requestFocus() }
                        keyboardController?.show()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = amountLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(amountLabel, OutfitFontFamily),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    amountError != null -> ExpenseRed
                                    isAmountFocused -> activeFlowAccentTint
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                }
                            )
                        )
                        if (parsedAmount > 0.0) {
                            val formattedPreview = CurrencyFormatter.format(parsedAmount, currencySymbol, language = language)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = activeFlowAccent.copy(alpha = if (isDark) 0.20f else 0.11f)
                            ) {
                                Text(
                                    text = formattedPreview,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = bilingualFontFamily(formattedPreview, OutfitFontFamily),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = activeFlowAccentTint,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currencySymbol,
                            style = LocalTextStyle.current.copy(
                                fontFamily = bilingualFontFamily(currencySymbol, OutfitFontFamily),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isAmountFocused) activeFlowAccentTint else MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        BasicTextField(
                            value = initialAmountStr,
                            onValueChange = { raw ->
                                initialAmountStr = sanitizeAddDebtAmountInput(raw)
                                if (amountError != null) amountError = null
                            },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(
                                fontFamily = bilingualFontFamily(initialAmountStr, OutfitFontFamily),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFeatureSettings = "tnum"
                            ),
                            cursorBrush = SolidColor(activeFlowAccent),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { runCatching { personFocusRequester.requestFocus() } }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(amountFocusRequester)
                                .onFocusChanged { isAmountFocused = it.isFocused }
                                .testTag("debt_amount_input"),
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (initialAmountStr.isEmpty()) {
                                        val zeroPlaceholder = if (isBn) "০.০০" else "0.00"
                                        Text(
                                            text = zeroPlaceholder,
                                            style = LocalTextStyle.current.copy(
                                                fontFamily = bilingualFontFamily(zeroPlaceholder, OutfitFontFamily),
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f),
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }
                }
                if (amountError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = amountError ?: "",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = bilingualFontFamily(amountError ?: "", OutfitFontFamily),
                            color = ExpenseRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }

            // 3. Single Person Name + Reason / Purpose + Color Swatches (No duplicate person field, no Notes)
            item(key = "debt_person_and_purpose") {
                val primaryAccent = MaterialTheme.colorScheme.primary
                val personLabel = if (isBn) "ব্যক্তির নাম" else "Person Name"
                val personPlaceholder = if (isPayable) {
                    if (isBn) "কার কাছ থেকে ধার নিচ্ছেন?" else "Who you borrowed from"
                } else {
                    if (isBn) "কাকে ধার দিচ্ছেন?" else "Who you lent to"
                }

                DebtBentoInputCard(
                    leadingIcon = Icons.Rounded.Person,
                    iconTint = if (isDark) lerp(activeColor, Color.White, 0.25f) else activeColor,
                    badgeTint = activeColor,
                    activeAccentColor = activeColor,
                    isFocused = isPersonFocused,
                    iconContentDescription = personLabel,
                    testTag = "debt_person_card",
                    onClick = {
                        runCatching { personFocusRequester.requestFocus() }
                        keyboardController?.show()
                    }
                ) {
                    Text(
                        text = personLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bilingualFontFamily(personLabel, OutfitFontFamily),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isPersonFocused) activeColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    BasicTextField(
                        value = personName,
                        onValueChange = { personName = it },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(
                            fontFamily = bilingualFontFamily(personName, OutfitFontFamily),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(activeColor),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { runCatching { reasonFocusRequester.requestFocus() } }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(personFocusRequester)
                            .onFocusChanged { isPersonFocused = it.isFocused }
                            .testTag("debt_person_name_input"),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (personName.isEmpty()) {
                                    Text(
                                        text = personPlaceholder,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = bilingualFontFamily(personPlaceholder, OutfitFontFamily),
                                            fontSize = 14.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        )
                                    )
                                }
                                inner()
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val reasonLabel = if (isBn) "কারণ / উদ্দেশ্য" else "Reason / Purpose"
                val reasonPlaceholder = if (isBn) "যেমন: লোন, কেনাকাটা, জরুরি" else "e.g. Loan, Shopping, Emergency"
                DebtBentoInputCard(
                    leadingIcon = Icons.Rounded.EditNote,
                    iconTint = if (isDark) lerp(primaryAccent, Color.White, 0.25f) else primaryAccent,
                    badgeTint = primaryAccent,
                    activeAccentColor = primaryAccent,
                    isFocused = isReasonFocused,
                    iconContentDescription = reasonLabel,
                    testTag = "debt_reason_card",
                    onClick = {
                        runCatching { reasonFocusRequester.requestFocus() }
                        keyboardController?.show()
                    }
                ) {
                    Text(
                        text = reasonLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = bilingualFontFamily(reasonLabel, OutfitFontFamily),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isReasonFocused) primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    BasicTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(
                            fontFamily = bilingualFontFamily(reason, OutfitFontFamily),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(primaryAccent),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                isReasonFocused = false
                                runCatching { focusManager.clearFocus() }
                                keyboardController?.hide()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(reasonFocusRequester)
                            .onFocusChanged { isReasonFocused = it.isFocused }
                            .testTag("debt_reason_input"),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (reason.isEmpty()) {
                                    Text(
                                        text = reasonPlaceholder,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = bilingualFontFamily(reasonPlaceholder, OutfitFontFamily),
                                            fontSize = 14.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        )
                                    )
                                }
                                inner()
                            }
                        }
                    )
                }
            }

            // 4. Dates & Duration + Color Accent Card (Clean Liquid Glass Hierarchy)
            item(key = "debt_dates_duration_color") {
                TranslucentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val startLabel = if (isBn) "শুরুর তারিখ" else "Start Date"
                        val dueLabel = if (isBn) "নির্ধারিত তারিখ" else "Due / Target Date"
                        val startDateFormatted = DateFormatter.localizeText(
                            dateFormatter.format(Date(createdDateMillis)),
                            language
                        )
                        val dueDateFormatted = tentativeCloseMillis?.let {
                            DateFormatter.localizeText(dateFormatter.format(Date(it)), language)
                        } ?: (if (isBn) "তারিখ দিন" else "Set Date")

                        // Start Date & Due Date Dual Tiles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.28f else 0.35f),
                                border = BorderStroke(
                                    0.75.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        keyboardController?.hide()
                                        showCreatedDatePicker = true
                                    }
                                    .testTag("debt_start_date_selector")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarToday,
                                            contentDescription = startLabel,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(9.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = startLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(startLabel, OutfitFontFamily),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                                fontSize = 11.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = startDateFormatted,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = bilingualFontFamily(startDateFormatted, OutfitFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (tentativeCloseMillis != null) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.08f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.28f else 0.35f)
                                },
                                border = BorderStroke(
                                    0.75.dp,
                                    if (tentativeCloseMillis != null) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.35f else 0.28f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        keyboardController?.hide()
                                        showTentativeDatePicker = true
                                    }
                                    .testTag("debt_due_date_selector")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Event,
                                            contentDescription = dueLabel,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(9.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dueLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(dueLabel, OutfitFontFamily),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                                fontSize = 11.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = dueDateFormatted,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = bilingualFontFamily(dueDateFormatted, OutfitFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = if (tentativeCloseMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Compact Duration Presets Row
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val durationLabel = if (isBn) "মেয়াদ" else "Duration"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = durationLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = bilingualFontFamily(durationLabel, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                                    )
                                )
                                if (tentativeCloseMillis != null) {
                                    val clearLabel = if (isBn) "মুছুন" else "Clear"
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                tentativeCloseMillis = null
                                                activePreset = null
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = clearLabel,
                                            tint = ExpenseRed,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = clearLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(clearLabel, OutfitFontFamily),
                                                fontWeight = FontWeight.SemiBold,
                                                color = ExpenseRed,
                                                fontSize = 11.5.sp
                                            )
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(7.dp))
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(DebtDurationPreset.entries) { preset ->
                                    val isSelected = activePreset == preset
                                    val chipLabel = localizedPresetLabel(preset, isBn)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.30f else 0.42f)
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.25.dp else 0.75.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (preset == DebtDurationPreset.CUSTOM) {
                                                    showTentativeDatePicker = true
                                                } else {
                                                    activePreset = preset
                                                    tentativeCloseMillis = calculateClosing(createdDateMillis, preset)
                                                }
                                            }
                                            .testTag("duration_preset_${preset.name}")
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = bilingualFontFamily(chipLabel, OutfitFontFamily),
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                            ),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                            thickness = 0.75.dp
                        )

                        // Sleek Color Swatch Picker Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val colorLabel = if (isBn) "রঙ" else "Color"
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = colorLabel,
                                    tint = activeColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = colorLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = bilingualFontFamily(colorLabel, OutfitFontFamily),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                    )
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                colorOptions.forEachIndexed { index, (color, _) ->
                                    val isSelected = selectedColorIndex == index
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .clickable { selectedColorIndex = index }
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(
                                                        2.5.dp,
                                                        if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                                                        CircleShape
                                                    )
                                                } else Modifier
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Always-Visible Liquid Glass Wallet Selector (No Bind-to-Wallet Toggle)
            item(key = "debt_wallet_selector") {
                val walletLabel = AppStrings.t("wallet", language)
                val walletFlowBadge = if (isPayable) {
                    if (isBn) "+ ওয়ালেটে যোগ হবে" else "+ Credited to wallet"
                } else {
                    if (isBn) "− ওয়ালেট থেকে বিয়োগ" else "− Debited from wallet"
                }
                val badgeAccent = if (isPayable) IncomeGreen else ExpenseRed
                val badgeTextTint = if (isDark) {
                    if (isPayable) Color(0xFF34D399) else Color(0xFFF87171)
                } else {
                    if (isPayable) Color(0xFF059669) else Color(0xFFDC2626)
                }

                TranslucentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = walletLabel,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = bilingualFontFamily(walletLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = badgeAccent.copy(alpha = if (isDark) 0.18f else 0.11f)
                            ) {
                                Text(
                                    text = walletFlowBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(walletFlowBadge, OutfitFontFamily),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = badgeTextTint
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (visibleAccounts.isEmpty()) {
                            val noWalletsMsg = if (isBn) {
                                "কোনো ওয়ালেট পাওয়া যায়নি। প্রথমে একটি ওয়ালেট তৈরি করুন।"
                            } else {
                                "No wallets available. Please create an account in Wallets first."
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Wallet,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = noWalletsMsg,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = bilingualFontFamily(noWalletsMsg, OutfitFontFamily),
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    )
                                }
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
                            ) {
                                items(visibleAccounts, key = { it.id }) { acc ->
                                    val isSelected = selectedWalletId == acc.id
                                    val rawWalletColor = remember(acc.id, acc.colorHex, acc.type, acc.institution, acc.name) {
                                        resolveAccountCardColor(acc)
                                    }
                                    val walletAccent = remember(rawWalletColor, isDark) {
                                        if (isDark && rawWalletColor.luminance() < 0.25f) {
                                            lerp(rawWalletColor, Color.White, 0.45f)
                                        } else {
                                            rawWalletColor
                                        }
                                    }
                                    val tileSurface = if (isSelected) {
                                        lerp(cardBg, walletAccent, if (isDark) 0.20f else 0.11f)
                                    } else {
                                        lerp(cardBg, walletAccent, if (isDark) 0.06f else 0.03f)
                                    }
                                    val tileBorderColor = if (isSelected) {
                                        walletAccent
                                    } else {
                                        walletAccent.copy(alpha = if (isDark) 0.30f else 0.24f)
                                    }
                                    val tileShape = RoundedCornerShape(16.dp)
                                    val badgeShape = RoundedCornerShape(10.dp)
                                    val formattedBalance = CurrencyFormatter.format(acc.balance, currencySymbol, language = language)

                                    Surface(
                                        shape = tileShape,
                                        color = tileSurface,
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = tileBorderColor
                                        ),
                                        shadowElevation = 0.dp,
                                        modifier = Modifier
                                            .width(184.dp)
                                            .height(72.dp)
                                            .clip(tileShape)
                                            .clickable { selectedWalletId = acc.id }
                                            .testTag("wallet_option_${acc.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(badgeShape)
                                                    .background(walletAccent.copy(alpha = if (isDark) 0.24f else 0.14f))
                                                    .border(
                                                        width = 0.75.dp,
                                                        color = walletAccent.copy(alpha = if (isDark) 0.34f else 0.28f),
                                                        shape = badgeShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = when (acc.type) {
                                                        AccountType.CREDIT_CARD -> Icons.Default.CreditCard
                                                        AccountType.BANK -> Icons.Default.AccountBalance
                                                        AccountType.CASH -> Icons.Default.Payments
                                                        AccountType.MFS -> Icons.Default.PhoneAndroid
                                                        else -> Icons.Default.Wallet
                                                    },
                                                    contentDescription = acc.name,
                                                    tint = walletAccent,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = acc.name,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFamily = bilingualFontFamily(acc.name, OutfitFontFamily),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = formattedBalance,
                                                    style = LocalTextStyle.current.copy(
                                                        fontFamily = bilingualFontFamily(formattedBalance, OutfitFontFamily),
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (acc.balance >= 0) IncomeGreen else ExpenseRed,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(walletAccent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DebtTypeGlassSwitcher(
    isPayable: Boolean,
    language: AppLanguage,
    isDark: Boolean,
    onSelectType: (DebtType) -> Unit
) {
    val selectedIndex = if (isPayable) 0 else 1
    val borrowedLabel = AppStrings.t("borrowed_tab", language)
    val lentLabel = AppStrings.t("lent_tab", language)

    val borrowedAccent = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
    val lentAccent = if (isDark) Color(0xFF34D399) else Color(0xFF059669)
    val mutedSlate = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    val activeGlow by animateColorAsState(
        targetValue = if (isPayable) Color(0xFFDC2626) else Color(0xFF059669),
        animationSpec = tween(durationMillis = 220),
        label = "debtTypeActiveGlow"
    )
    val trackBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
    } else {
        Color.White.copy(alpha = 0.58f)
    }
    val trackBorder = Color.White.copy(alpha = if (isDark) 0.14f else 0.52f)
    val pillSurface = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else Color.White
    val pillRimBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.02f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                Color.White.copy(alpha = 0.40f)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(trackBg, CircleShape)
            .border(width = 1.dp, color = trackBorder, shape = CircleShape)
            .padding(4.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val tabWidth = maxWidth / 2
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "debtTypeIndicatorOffset"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .shadow(
                        elevation = 4.dp,
                        shape = CircleShape,
                        ambientColor = activeGlow.copy(alpha = if (isDark) 0.22f else 0.14f),
                        spotColor = activeGlow.copy(alpha = if (isDark) 0.30f else 0.22f)
                    )
                    .clip(CircleShape)
                    .background(pillSurface, CircleShape)
                    .border(width = 1.dp, brush = pillRimBrush, shape = CircleShape)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable { onSelectType(DebtType.BORROWED) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = borrowedLabel,
                        tint = if (isPayable) borrowedAccent else mutedSlate,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = borrowedLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bilingualFontFamily(borrowedLabel, OutfitFontFamily),
                            fontWeight = if (isPayable) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 14.sp,
                            color = if (isPayable) MaterialTheme.colorScheme.onSurface else mutedSlate
                        )
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable { onSelectType(DebtType.LENT) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = lentLabel,
                        tint = if (!isPayable) lentAccent else mutedSlate,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = lentLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bilingualFontFamily(lentLabel, OutfitFontFamily),
                            fontWeight = if (!isPayable) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 14.sp,
                            color = if (!isPayable) MaterialTheme.colorScheme.onSurface else mutedSlate
                        )
                    )
                }
            }
        }
    }
}

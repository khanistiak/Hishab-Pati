package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ui.components.pill3DActive
import com.example.ui.components.segmentedTrackBackground
import com.example.ui.components.segmentedTrackBorder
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import com.example.data.local.UserSettingsPreferences
import com.example.data.local.entity.DebtEntity
import com.example.data.model.AppLanguage
import com.example.data.model.DebtType
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CalculatorEvaluator
import com.example.ui.components.CalculatorKeypad
import com.example.ui.components.HishabPatiDatePickerDialog
import com.example.ui.components.TranslucentCard
import com.example.ui.components.formatCalculatorDisplayExpression
import com.example.ui.components.rememberMotionEnabled
import com.example.ui.screens.home.resolveAccountCardColor
import kotlinx.coroutines.delay
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

enum class DebtDurationPreset(val label: String, val months: Int, val years: Int = 0) {
    M1("1M", months = 1),
    M2("2M", months = 2),
    M3("3M", months = 3),
    M6("6M", months = 6),
    Y1("1Y", months = 0, years = 1),
    CUSTOM("Custom Date", months = 0)
}

private enum class ActiveDebtCalcField {
    AMOUNT,
    FEE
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

private fun evalNonNegative(expr: String): Double {
    if (expr.isBlank()) return 0.0
    val evaluated = CalculatorEvaluator.evaluate(expr)
    return if (evaluated.isNaN() || evaluated.isInfinite() || evaluated < 0.0) 0.0 else evaluated
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDebtScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    val debtToEdit by viewModel.debtToEdit.collectAsState()
    val initialType by viewModel.debtFilterType.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)

    val editKey = debtToEdit?.id ?: "new"
    var debtType by remember(editKey) { mutableStateOf(debtToEdit?.type ?: initialType) }
    var personName by remember(editKey) { mutableStateOf(debtToEdit?.personName ?: "") }
    var reason by remember(editKey) { mutableStateOf(debtToEdit?.reason ?: "") }

    var amountExpression by remember(editKey) {
        mutableStateOf(debtToEdit?.let { formatInitialDebtAmountForInput(it.totalAmount) } ?: "")
    }
    var isFeePercentMode by remember(editKey) {
        mutableStateOf(debtToEdit?.type == DebtType.BORROWED && debtToEdit?.isProcessingFeePercent == true)
    }
    var feeExpression by remember(editKey) {
        mutableStateOf(
            debtToEdit?.takeIf { it.type == DebtType.BORROWED }?.let { d ->
                val raw = if (d.isProcessingFeePercent) d.processingFeeRate else d.processingFee
                formatInitialDebtAmountForInput(raw)
            } ?: ""
        )
    }
    var activeCalcField by remember(editKey) { mutableStateOf<ActiveDebtCalcField?>(null) }
    var amountError by remember(editKey) { mutableStateOf<String?>(null) }
    var feeError by remember(editKey) { mutableStateOf<String?>(null) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // First back press closes the embedded calculator; second back press exits Add Debt.
    BackHandler(enabled = currentSubScreen == SubScreen.ADD_DEBT) {
        if (activeCalcField != null) {
            activeCalcField = null
            runCatching { focusManager.clearFocus() }
            keyboardController?.hide()
        } else {
            onBack()
        }
    }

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
            Color(0xFF2E3FA8) to "#2E3FA8", // Royal Indigo (Default)
            Color(0xFF7C3AED) to "#7C3AED", // Violet
            Color(0xFFDB2777) to "#DB2777", // Magenta Pink
            Color(0xFFEF4444) to "#EF4444", // Coral Red
            Color(0xFFEA580C) to "#EA580C", // Sunset Orange
            Color(0xFFF59E0B) to "#F59E0B", // Warm Amber
            Color(0xFFCA8A04) to "#CA8A04", // Gold
            Color(0xFF65A30D) to "#65A30D", // Olive Moss
            Color(0xFF10B981) to "#10B981", // Emerald
            Color(0xFF0D9488) to "#0D9488", // Teal
            Color(0xFF06B6D4) to "#06B6D4", // Cyan
            Color(0xFF0284C7) to "#0284C7", // Sky Blue
            Color(0xFF9D174D) to "#9D174D", // Berry
            Color(0xFF6B21A8) to "#6B21A8", // Deep Plum
            Color(0xFF475569) to "#475569", // Slate
            Color(0xFF1E293B) to "#1E293B"  // Charcoal
        )
    }
    val colorAccessibilityNames = remember(isBn) {
        if (isBn) {
            listOf(
                "রয়্যাল ইন্ডিগো", "ভায়োলেট", "ম্যাজেন্টা", "কোরাল রেড",
                "কমলা", "অ্যাম্বার", "সোনালি", "অলিভ",
                "এমেরাল্ড", "টিল", "সায়ান", "স্কাই ব্লু",
                "বেরি", "ডিপ প্লাম", "স্লেট", "চারকোল"
            )
        } else {
            listOf(
                "Royal Indigo", "Violet", "Magenta", "Coral Red",
                "Orange", "Amber", "Gold", "Olive",
                "Emerald", "Teal", "Cyan", "Sky Blue",
                "Berry", "Deep Plum", "Slate", "Charcoal"
            )
        }
    }
    val legacyColorMap = remember {
        mapOf(
            "#3B82F6" to "#2E3FA8",
            "#8B5CF6" to "#7C3AED",
            "#EC4899" to "#DB2777",
            "#FB7185" to "#EF4444",
            "#F97316" to "#EA580C",
            "#7E22CE" to "#6B21A8",
            "#334155" to "#1E293B"
        )
    }
    var selectedColorIndex by remember(editKey) {
        val savedHex = debtToEdit?.colorHex?.trim()?.uppercase()
        val directIdx = colorOptions.indexOfFirst { it.second.equals(savedHex, ignoreCase = true) }
        val resolvedIdx = if (directIdx >= 0) directIdx else {
            val mappedHex = savedHex?.let { legacyColorMap[it] }
            colorOptions.indexOfFirst { it.second.equals(mappedHex, ignoreCase = true) }
        }
        mutableIntStateOf(if (resolvedIdx >= 0) resolvedIdx else 0)
    }
    val colorListState = rememberLazyListState()
    LaunchedEffect(editKey) {
        if (selectedColorIndex > 3) {
            colorListState.scrollToItem((selectedColorIndex - 1).coerceAtLeast(0))
        }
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
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun calculateClosing(startMillis: Long, preset: DebtDurationPreset): Long {
        return Calendar.getInstance().apply {
            timeInMillis = startMillis
            if (preset.years > 0) add(Calendar.YEAR, preset.years)
            else if (preset.months > 0) add(Calendar.MONTH, preset.months)
        }.timeInMillis
    }

    var activePreset by remember(editKey) {
        val resolvedClose = debtToEdit?.resolvedDueDateMillis()
        val initialPreset: DebtDurationPreset? = if (resolvedClose != null) {
            val start = debtToEdit?.createdAt?.takeIf { it > 0L } ?: System.currentTimeMillis()
            val matching = DebtDurationPreset.entries.filter { it != DebtDurationPreset.CUSTOM }.find {
                abs(calculateClosing(start, it) - resolvedClose) <= 86400000L * 2
            }
            matching ?: DebtDurationPreset.CUSTOM
        } else null
        mutableStateOf(initialPreset)
    }

    var showCreatedDatePicker by remember { mutableStateOf(false) }
    var showTentativeDatePicker by remember { mutableStateOf(false) }

    var isPersonFocused by remember { mutableStateOf(false) }
    var isReasonFocused by remember { mutableStateOf(false) }

    val personFocusRequester = remember { FocusRequester() }
    val reasonFocusRequester = remember { FocusRequester() }

    val isPayable = debtType == DebtType.BORROWED
    val activeFlowAccent = if (isPayable) ExpenseRed else IncomeGreen
    val activeFlowAccentTint = if (isDark) {
        if (isPayable) Color(0xFFF87171) else Color(0xFF34D399)
    } else {
        if (isPayable) Color(0xFFDC2626) else Color(0xFF059669)
    }
    val activeColor = colorOptions[selectedColorIndex].first
    val activeColorHex = colorOptions[selectedColorIndex].second
    val cardBg = BentoCardDefaults.containerColor(isDark)

    val parsedAmount = remember(amountExpression) { evalNonNegative(amountExpression) }
    val rawFeeValue = remember(feeExpression) { evalNonNegative(feeExpression) }
    val computedFeeAmount = remember(isPayable, parsedAmount, rawFeeValue, isFeePercentMode) {
        if (!isPayable || rawFeeValue <= 0.0) {
            0.0
        } else if (isFeePercentMode) {
            (parsedAmount * (rawFeeValue / 100.0)).coerceAtLeast(0.0)
        } else {
            rawFeeValue
        }
    }
    val netDisbursedAmount = remember(isPayable, parsedAmount, computedFeeAmount) {
        if (isPayable) (parsedAmount - computedFeeAmount).coerceAtLeast(0.0) else parsedAmount
    }
    val isFeeOverLimit = isPayable && (
        (isFeePercentMode && rawFeeValue > 100.0) ||
            (!isFeePercentMode && parsedAmount > 0.0 && rawFeeValue > parsedAmount)
        )

    LaunchedEffect(isPayable) {
        if (!isPayable && activeCalcField == ActiveDebtCalcField.FEE) {
            activeCalcField = null
        }
        if (!isPayable) {
            feeError = null
        }
    }

    val openCalculator: (ActiveDebtCalcField) -> Unit = { target ->
        runCatching { focusManager.clearFocus() }
        keyboardController?.hide()
        isPersonFocused = false
        isReasonFocused = false
        activeCalcField = target
    }

    val finalizeCalculatorField: (ActiveDebtCalcField, Double) -> Unit = { target, evaluated ->
        val safeVal = if (evaluated.isNaN() || evaluated.isInfinite() || evaluated < 0.0) 0.0 else evaluated
        when (target) {
            ActiveDebtCalcField.AMOUNT -> {
                amountExpression = formatInitialDebtAmountForInput(safeVal)
                if (safeVal > 0.0) amountError = null
            }
            ActiveDebtCalcField.FEE -> {
                feeExpression = formatInitialDebtAmountForInput(safeVal)
                feeError = null
            }
        }
        activeCalcField = null
    }

    // Start Date Picker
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

    // Due / Target Date Picker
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

    val motionEnabled = rememberMotionEnabled()
    var isSaveSuccess by remember { mutableStateOf(false) }
    LaunchedEffect(isSaveSuccess) {
        if (isSaveSuccess) {
            delay(230L)
            onBack()
        }
    }

    val submitDebt: () -> Unit = {
        if (!isSaveSuccess) {
            val amt = evalNonNegative(amountExpression)
        val feeInput = evalNonNegative(feeExpression)
        val finalFeeAmount = when {
            !isPayable || feeInput <= 0.0 -> 0.0
            isFeePercentMode -> amt * (feeInput / 100.0)
            else -> feeInput
        }

        when {
            amt <= 0.0 -> {
                amountError = AppStrings.t("invalid_amount_error", language)
                openCalculator(ActiveDebtCalcField.AMOUNT)
            }
            isPayable && isFeePercentMode && feeInput > 100.0 -> {
                feeError = if (isBn) "ফি ১০০%-এর বেশি হতে পারবে না" else "Fee cannot exceed 100%"
                openCalculator(ActiveDebtCalcField.FEE)
            }
            isPayable && !isFeePercentMode && feeInput > amt -> {
                feeError = if (isBn) "ফি মূল টাকার বেশি হতে পারবে না" else "Fee cannot exceed borrowed amount"
                openCalculator(ActiveDebtCalcField.FEE)
            }
            else -> {
                amountError = null
                feeError = null
                activeCalcField = null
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
                val savedFee = if (isPayable) finalFeeAmount.coerceIn(0.0, amt) else 0.0
                val savedIsPercent = isPayable && isFeePercentMode
                val savedFeeRate = if (savedIsPercent) feeInput.coerceIn(0.0, 100.0) else 0.0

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
                        accountId = resolvedAccountId,
                        processingFee = savedFee,
                        processingFeeRate = savedFeeRate,
                        isProcessingFeePercent = savedIsPercent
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
                        isSettled = false,
                        processingFee = savedFee,
                        processingFeeRate = savedFeeRate,
                        isProcessingFeePercent = savedIsPercent
                    )
                }

                if (debtToEdit != null) {
                    viewModel.updateDebt(newDebt)
                } else {
                    viewModel.insertDebt(newDebt)
                }
                if (motionEnabled) {
                    isSaveSuccess = true
                } else {
                    onBack()
                }
            }
        }
    }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier,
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
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.85f),
                    border = BorderStroke(
                        1.dp,
                        if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.72f)
                    ),
                    modifier = Modifier.size(40.dp),
                    onClick = {
                        activeCalcField = null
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
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = bilingualFontFamily(headerTitle, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        },
        bottomBar = {
            var lastCalcTarget by remember { mutableStateOf(ActiveDebtCalcField.AMOUNT) }
            if (activeCalcField != null) {
                lastCalcTarget = activeCalcField!!
            }
            val calcVisible = activeCalcField != null
            val saveButtonPulseScale by animateFloatAsState(
                targetValue = if (isSaveSuccess && motionEnabled) 0.97f else 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                label = "save_debt_pulse_scale"
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(
                    visible = !calcVisible,
                    enter = if (motionEnabled) fadeIn(tween(150)) else EnterTransition.None,
                    exit = if (motionEnabled) fadeOut(tween(100)) else ExitTransition.None
                ) {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val primaryDeep = lerp(primaryColor, Color(0xFF0F172A), 0.24f)
                    val ctaGradient = Brush.horizontalGradient(colors = listOf(primaryColor, primaryDeep))
                    val saveLabel = if (debtToEdit != null) {
                        if (isBn) "ঋণ আপডেট করুন" else "Update Debt"
                    } else {
                        if (isBn) "ঋণ সংরক্ষণ করুন" else "Save Debt"
                    }
                    val savedLabel = if (isBn) "সংরক্ষিত" else "Saved"
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .graphicsLayer {
                                    scaleX = saveButtonPulseScale
                                    scaleY = saveButtonPulseScale
                                }
                                .shadow(
                                    elevation = 6.dp,
                                    shape = CircleShape,
                                    ambientColor = primaryColor.copy(alpha = 0.28f),
                                    spotColor = primaryColor.copy(alpha = 0.36f)
                                )
                                .clip(CircleShape)
                                .background(ctaGradient, CircleShape)
                                .clickable(enabled = !isSaveSuccess, onClick = submitDebt)
                                .testTag("save_debt_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!motionEnabled) {
                                Text(
                                    text = saveLabel,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = bilingualFontFamily(saveLabel, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = Color.White
                                    )
                                )
                            } else {
                                AnimatedContent(
                                    targetState = isSaveSuccess,
                                    transitionSpec = {
                                        (fadeIn(tween(140)) + scaleIn(initialScale = 0.85f, animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f)))
                                            .togetherWith(fadeOut(tween(100)))
                                            .using(SizeTransform(clip = false))
                                    },
                                    label = "save_debt_button_content"
                                ) { succeeded ->
                                    if (succeeded) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = savedLabel,
                                                tint = Color.White,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Text(
                                                text = savedLabel,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = bilingualFontFamily(savedLabel, OutfitFontFamily),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.5.sp,
                                                    color = Color.White
                                                )
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = saveLabel,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = bilingualFontFamily(saveLabel, OutfitFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.5.sp,
                                                color = Color.White
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = calcVisible,
                    enter = if (motionEnabled) {
                        expandVertically(tween(200, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 2 } +
                            fadeIn(tween(180))
                    } else {
                        EnterTransition.None
                    },
                    exit = if (motionEnabled) {
                        shrinkVertically(tween(180, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 2 } +
                            fadeOut(tween(150))
                    } else {
                        ExitTransition.None
                    }
                ) {
                    val target = lastCalcTarget
                    val activeExpr = if (target == ActiveDebtCalcField.AMOUNT) amountExpression else feeExpression
                    val activeUnit = if (target == ActiveDebtCalcField.FEE && isFeePercentMode) "%" else currencySymbol
                    val targetLabel = when (target) {
                        ActiveDebtCalcField.AMOUNT -> if (isPayable) {
                            if (isBn) "ধার নেওয়ার পরিমাণ" else "Amount Borrowed"
                        } else {
                            if (isBn) "ধার দেওয়ার পরিমাণ" else "Amount Lent"
                        }
                        ActiveDebtCalcField.FEE -> {
                            if (isBn) "প্রসেসিং ফি / সুদ" else "Processing Fee / Interest"
                        }
                    }
                    val accent = if (target == ActiveDebtCalcField.AMOUNT) activeFlowAccentTint else MaterialTheme.colorScheme.primary

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = accent.copy(alpha = if (isDark) 0.16f else 0.11f),
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                            border = BorderStroke(0.75.dp, accent.copy(alpha = if (isDark) 0.30f else 0.24f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("debt_calculator_target_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Calculate,
                                        contentDescription = targetLabel,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isBn) "সম্পাদনা: $targetLabel" else "Editing: $targetLabel",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = bilingualFontFamily(targetLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = accent
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isPayable && target == ActiveDebtCalcField.FEE) {
                                    val netTxt = CurrencyFormatter.format(netDisbursedAmount, currencySymbol, language = language)
                                    val netBadge = if (isBn) "প্রাপ্ত: $netTxt" else "Net: $netTxt"
                                    Text(
                                        text = netBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(netBadge, OutfitFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            color = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }

                        CalculatorKeypad(
                            expression = activeExpr,
                            onExpressionChange = { nextExpr ->
                                if (target == ActiveDebtCalcField.AMOUNT) {
                                    amountExpression = nextExpr
                                    if (amountError != null && evalNonNegative(nextExpr) > 0.0) {
                                        amountError = null
                                    }
                                } else {
                                    feeExpression = nextExpr
                                    if (feeError != null) feeError = null
                                }
                            },
                            onDone = { evaluated ->
                                finalizeCalculatorField(target, evaluated)
                            },
                            onDismiss = {
                                activeCalcField = null
                            },
                            language = language,
                            currencySymbol = activeUnit,
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                            compactMode = true,
                            applyNavigationBarsPadding = true
                        )
                    }
                }
            }
        }
    ) { contentPadding ->
        val scrollState = rememberScrollState()
        LaunchedEffect(activeCalcField) {
            if (activeCalcField != null) {
                scrollState.animateScrollTo(0)
            }
        }
        val isCalcOpen = activeCalcField != null
        val badgeSize = 34.dp
        val iconSize = 17.dp
        val layoutAnimSpec = tween<Dp>(durationMillis = 200, easing = FastOutSlowInEasing)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding)
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (activeCalcField == null) {
                        runCatching { focusManager.clearFocus() }
                        keyboardController?.hide()
                    }
                }
        ) {
            val numGaps = if (isPayable) 6 else 5
            val bnBufferDp = if (isBn) 8.dp else 0.dp
            // Comfortable non-cramped minimum total heights:
            // Lent: outer(12) + switcher(44) + hero(58) + person(48) + reason(48) + dates(184) + walletChrome(54) + walletTile(92) + gaps(30) = 570.dp
            // Borrowed adds Processing Fee (~54.dp) + 1 gap (6.dp) = 630.dp
            val minTotalForViewport = (if (isPayable) 630.dp else 570.dp) + bnBufferDp
            val maxComfortableTotal = (if (isPayable) 814.dp else 734.dp) + bnBufferDp
            val spanDp = (maxComfortableTotal - minTotalForViewport).coerceAtLeast(1.dp)
            val comfortFactor = if (isCalcOpen) {
                0f
            } else {
                ((maxHeight - minTotalForViewport) / spanDp).coerceIn(0f, 1f)
            }
            val extraGapBonus = if (isCalcOpen) {
                0.dp
            } else {
                ((maxHeight - maxComfortableTotal).coerceAtLeast(0.dp) / numGaps).coerceAtMost(10.dp)
            }
            val isTight = !isCalcOpen && maxHeight < (minTotalForViewport + 28.dp)

            val outerTopPad by animateDpAsState(
                targetValue = if (isCalcOpen) 4.dp else lerpDp(4.dp, 6.dp, comfortFactor),
                animationSpec = layoutAnimSpec,
                label = "debt_outer_top_pad"
            )
            val outerBottomPad by animateDpAsState(
                targetValue = if (isCalcOpen) 8.dp else lerpDp(8.dp, 10.dp, comfortFactor),
                animationSpec = layoutAnimSpec,
                label = "debt_outer_bottom_pad"
            )
            val switcherHeight by animateDpAsState(
                targetValue = if (isCalcOpen) 44.dp else lerpDp(44.dp, 48.dp, comfortFactor),
                animationSpec = layoutAnimSpec,
                label = "debt_switcher_height"
            )
            val sectionGap by animateDpAsState(
                targetValue = if (isCalcOpen) 8.dp else (lerpDp(6.dp, 14.dp, comfortFactor) + extraGapBonus),
                animationSpec = layoutAnimSpec,
                label = "debt_section_gap"
            )
            val heroMinHeight by animateDpAsState(
                targetValue = if (isCalcOpen) 56.dp else lerpDp(58.dp, 74.dp, comfortFactor),
                animationSpec = layoutAnimSpec,
                label = "debt_hero_min_height"
            )
            val heroVertPad by animateDpAsState(
                targetValue = if (isCalcOpen) 8.dp else lerpDp(8.dp, 11.dp, comfortFactor),
                animationSpec = layoutAnimSpec,
                label = "debt_hero_vert_pad"
            )
            val fieldMinHeight by animateDpAsState(
                targetValue = if (isCalcOpen) 48.dp else lerpDp(48.dp, 60.dp, comfortFactor),
                animationSpec = layoutAnimSpec,
                label = "debt_field_min_height"
            )
            val fieldVertPad by animateDpAsState(
                targetValue = if (isCalcOpen) 7.dp else lerpDp(7.dp, 10.dp, comfortFactor),
                animationSpec = layoutAnimSpec,
                label = "debt_field_vert_pad"
            )
            val cardInnerPad by animateDpAsState(
                targetValue = if (isCalcOpen) 10.dp else lerpDp(10.dp, 13.dp, comfortFactor),
                animationSpec = layoutAnimSpec,
                label = "debt_card_inner_pad"
            )
            val datesVertGap by animateDpAsState(
                targetValue = if (isCalcOpen) 7.dp else lerpDp(7.dp, 9.dp, comfortFactor),
                animationSpec = layoutAnimSpec,
                label = "debt_dates_vert_gap"
            )
            val walletHeaderGap by animateDpAsState(
                targetValue = if (isCalcOpen) 6.dp else lerpDp(6.dp, 8.dp, comfortFactor),
                animationSpec = layoutAnimSpec,
                label = "debt_wallet_header_gap"
            )
            val walletTileHeight by animateDpAsState(
                targetValue = if (isCalcOpen) 92.dp else lerpDp(92.dp, 128.dp, comfortFactor),
                animationSpec = layoutAnimSpec,
                label = "debt_wallet_tile_height"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(start = 16.dp, end = 16.dp, top = outerTopPad, bottom = outerBottomPad)
                    .testTag("add_debt_single_page_column"),
                verticalArrangement = Arrangement.spacedBy(sectionGap)
            ) {
                // 1. Borrowed vs Lent Liquid Glass Switcher
                DebtTypeGlassSwitcher(
                    isPayable = isPayable,
                    language = language,
                    isDark = isDark,
                    height = switcherHeight,
                    onSelectType = { nextType ->
                        debtType = nextType
                        if (nextType == DebtType.LENT && activeCalcField == ActiveDebtCalcField.FEE) {
                            activeCalcField = null
                        }
                    }
                )

                // 2. Hero Amount Borrowed / Lent Bento Card (IME suppressed -> opens embedded CalculatorKeypad)
                val amountLabel = if (isPayable) {
                    if (isBn) "ধার নেওয়ার পরিমাণ" else "Amount Borrowed"
                } else {
                    if (isBn) "ধার দেওয়ার পরিমাণ" else "Amount Lent"
                }
                val isAmountCalcActive = activeCalcField == ActiveDebtCalcField.AMOUNT
                val amountDisplayStr = if (amountExpression.isBlank()) {
                    if (isBn) "০.০০" else "0.00"
                } else {
                    formatCalculatorDisplayExpression(amountExpression, language)
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    DebtBentoInputCard(
                        leadingIcon = Icons.Rounded.Payments,
                        iconTint = activeFlowAccentTint,
                        badgeTint = activeFlowAccent,
                        activeAccentColor = activeFlowAccent,
                        isFocused = isAmountCalcActive,
                        isError = amountError != null,
                        minHeight = heroMinHeight,
                        verticalPadding = heroVertPad,
                        badgeSize = badgeSize,
                        iconSize = iconSize,
                        iconContentDescription = AppStrings.t("amount", language),
                        testTag = "debt_amount_card",
                        onClick = { openCalculator(ActiveDebtCalcField.AMOUNT) },
                        trailingContent = {
                            Surface(
                                shape = CircleShape,
                                color = if (isAmountCalcActive) {
                                    activeFlowAccent.copy(alpha = if (isDark) 0.25f else 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.6f)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Calculate,
                                        contentDescription = if (isBn) "ক্যালকুলেটর" else "Calculator",
                                        tint = if (isAmountCalcActive) activeFlowAccentTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    ) {
                        Text(
                            text = amountLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(amountLabel, OutfitFontFamily),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    amountError != null -> ExpenseRed
                                    isAmountCalcActive -> activeFlowAccentTint
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                }
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currencySymbol,
                                style = LocalTextStyle.current.copy(
                                    fontFamily = bilingualFontFamily(currencySymbol, OutfitFontFamily),
                                    fontSize = if (isTight) 20.sp else 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAmountCalcActive) activeFlowAccentTint else MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = amountDisplayStr,
                                style = LocalTextStyle.current.copy(
                                    fontFamily = bilingualFontFamily(amountDisplayStr, OutfitFontFamily),
                                    fontSize = if (amountDisplayStr.length > 12) 18.sp else if (isTight) 20.sp else 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (amountExpression.isBlank()) {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("debt_amount_input")
                            )
                        }
                    }

                    if (amountError != null) {
                        Text(
                            text = amountError ?: "",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(amountError ?: "", OutfitFontFamily),
                                color = ExpenseRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                        )
                    }
                }

                // 3. Compact Processing Fee / Interest Bento Card (Borrowed mode only; safely hidden in Lent mode)
                AnimatedVisibility(
                    visible = isPayable,
                    enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                ) {
                    val primaryAccent = MaterialTheme.colorScheme.primary
                    val feeLabel = if (isBn) "প্রসেসিং ফি / সুদ (ঐচ্ছিক)" else "Processing Fee / Interest (Optional)"
                    val isFeeCalcActive = activeCalcField == ActiveDebtCalcField.FEE
                    val feeUnitSymbol = if (isFeePercentMode) "%" else currencySymbol
                    val feeDisplayStr = if (feeExpression.isBlank()) {
                        if (isBn) "০" else "0"
                    } else {
                        formatCalculatorDisplayExpression(feeExpression, language)
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        DebtBentoInputCard(
                            leadingIcon = if (isFeePercentMode) Icons.Rounded.Percent else Icons.Rounded.ReceiptLong,
                            iconTint = if (isDark) lerp(primaryAccent, Color.White, 0.25f) else primaryAccent,
                            badgeTint = primaryAccent,
                            activeAccentColor = primaryAccent,
                            isFocused = isFeeCalcActive,
                            isError = feeError != null || isFeeOverLimit,
                            minHeight = fieldMinHeight,
                            verticalPadding = fieldVertPad,
                            badgeSize = badgeSize,
                            iconSize = iconSize,
                            iconContentDescription = feeLabel,
                            testTag = "debt_fee_card",
                            onClick = { openCalculator(ActiveDebtCalcField.FEE) },
                            trailingContent = {
                                // Compact ৳ / % mode segmented toggle
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.48f else 0.65f),
                                    border = BorderStroke(
                                        0.75.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.30f else 0.45f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val flatSelected = !isFeePercentMode
                                        val pctSelected = isFeePercentMode
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (flatSelected) primaryAccent else Color.Transparent)
                                                .clickable {
                                                    if (isFeePercentMode) {
                                                        // Convert current % fee into flat currency if principal is set
                                                        val converted = if (parsedAmount > 0.0 && rawFeeValue > 0.0) {
                                                            parsedAmount * (rawFeeValue / 100.0)
                                                        } else rawFeeValue
                                                        isFeePercentMode = false
                                                        feeExpression = formatInitialDebtAmountForInput(converted)
                                                        feeError = null
                                                    }
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                                .testTag("debt_fee_mode_flat"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = currencySymbol,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = bilingualFontFamily(currencySymbol, OutfitFontFamily),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (flatSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (pctSelected) primaryAccent else Color.Transparent)
                                                .clickable {
                                                    if (!isFeePercentMode) {
                                                        val converted = if (parsedAmount > 0.0 && rawFeeValue > 0.0) {
                                                            ((rawFeeValue / parsedAmount) * 100.0).coerceAtMost(100.0)
                                                        } else rawFeeValue
                                                        isFeePercentMode = true
                                                        feeExpression = formatInitialDebtAmountForInput(converted)
                                                        feeError = null
                                                    }
                                                }
                                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                                .testTag("debt_fee_mode_percent"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "%",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = OutfitFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (pctSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        ) {
                            Text(
                                text = feeLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = bilingualFontFamily(feeLabel, OutfitFontFamily),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = when {
                                        feeError != null || isFeeOverLimit -> ExpenseRed
                                        isFeeCalcActive -> primaryAccent
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                    }
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!isFeePercentMode) {
                                        Text(
                                            text = feeUnitSymbol,
                                            style = LocalTextStyle.current.copy(
                                                fontFamily = bilingualFontFamily(feeUnitSymbol, OutfitFontFamily),
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (feeExpression.isBlank()) {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                    }
                                    Text(
                                        text = feeDisplayStr,
                                        style = LocalTextStyle.current.copy(
                                            fontFamily = bilingualFontFamily(feeDisplayStr, OutfitFontFamily),
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (feeExpression.isBlank()) {
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isFeePercentMode) {
                                        Text(
                                            text = "%",
                                            style = LocalTextStyle.current.copy(
                                                fontFamily = OutfitFontFamily,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (feeExpression.isBlank()) {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                                } else {
                                                    primaryAccent
                                                }
                                            ),
                                            modifier = Modifier.padding(start = 1.dp)
                                        )
                                    }
                                }

                                if (parsedAmount > 0.0 && (computedFeeAmount > 0.0 || !isCalcOpen)) {
                                    val netFmt = CurrencyFormatter.format(netDisbursedAmount, currencySymbol, language = language)
                                    val feeFmt = CurrencyFormatter.format(computedFeeAmount, currencySymbol, language = language)
                                    val summaryTxt = if (computedFeeAmount > 0.0) {
                                        if (isBn) "প্রাপ্ত $netFmt (ফি $feeFmt)" else "Net $netFmt · Fee $feeFmt"
                                    } else {
                                        if (isBn) "প্রাপ্ত $netFmt" else "Net $netFmt"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = IncomeGreen.copy(alpha = if (isDark) 0.16f else 0.10f),
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .testTag("debt_net_summary_pill")
                                    ) {
                                        Text(
                                            text = summaryTxt,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(summaryTxt, OutfitFontFamily),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (feeError != null || isFeeOverLimit) {
                            val errMsg = feeError ?: if (isFeePercentMode) {
                                if (isBn) "ফি ১০০%-এর বেশি হতে পারবে না" else "Fee cannot exceed 100%"
                            } else {
                                if (isBn) "ফি মূল টাকার বেশি হতে পারবে না" else "Fee cannot exceed borrowed amount"
                            }
                            Text(
                                text = errMsg,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(errMsg, OutfitFontFamily),
                                    color = ExpenseRed,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                            )
                        }
                    }
                }

                // Keep lower sections cleanly mounted inside the scrollable form so switching Borrowed/Lent or opening the calculator leaves zero blank gaps.
                run {
                    val primaryAccent = MaterialTheme.colorScheme.primary
                    val personLabel = if (isBn) "ব্যক্তির নাম" else "Person Name"
                    val personPlaceholder = if (isPayable) {
                        if (isBn) "কার কাছ থেকে ধার নিচ্ছেন?" else "Who you borrowed from"
                    } else {
                        if (isBn) "কাকে ধার দিচ্ছেন?" else "Who you lent to"
                    }

                    // 4. Person Name
                    DebtBentoInputCard(
                        leadingIcon = Icons.Rounded.Person,
                        iconTint = if (isDark) lerp(activeColor, Color.White, 0.25f) else activeColor,
                        badgeTint = activeColor,
                        activeAccentColor = activeColor,
                        isFocused = isPersonFocused,
                        minHeight = fieldMinHeight,
                        verticalPadding = fieldVertPad,
                        badgeSize = badgeSize,
                        iconSize = iconSize,
                        iconContentDescription = personLabel,
                        testTag = "debt_person_card",
                        onClick = {
                            activeCalcField = null
                            runCatching { personFocusRequester.requestFocus() }
                            keyboardController?.show()
                        }
                    ) {
                        Text(
                            text = personLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(personLabel, OutfitFontFamily),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isPersonFocused) activeColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                            )
                        )
                        BasicTextField(
                            value = personName,
                            onValueChange = { personName = it },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(
                                fontFamily = bilingualFontFamily(personName, OutfitFontFamily),
                                fontSize = 14.5.sp,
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
                                .onFocusChanged {
                                    isPersonFocused = it.isFocused
                                    if (it.isFocused) activeCalcField = null
                                }
                                .testTag("debt_person_name_input"),
                            decorationBox = { inner ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 1.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (personName.isEmpty()) {
                                        Text(
                                            text = personPlaceholder,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = bilingualFontFamily(personPlaceholder, OutfitFontFamily),
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                    }

                    // 5. Reason / Purpose
                    val reasonLabel = if (isBn) "কারণ / উদ্দেশ্য" else "Reason / Purpose"
                    val reasonPlaceholder = if (isBn) "যেমন: লোন, কেনাকাটা, জরুরি" else "e.g. Loan, Shopping, Emergency"
                    DebtBentoInputCard(
                        leadingIcon = Icons.Rounded.EditNote,
                        iconTint = if (isDark) lerp(primaryAccent, Color.White, 0.25f) else primaryAccent,
                        badgeTint = primaryAccent,
                        activeAccentColor = primaryAccent,
                        isFocused = isReasonFocused,
                        minHeight = fieldMinHeight,
                        verticalPadding = fieldVertPad,
                        badgeSize = badgeSize,
                        iconSize = iconSize,
                        iconContentDescription = reasonLabel,
                        testTag = "debt_reason_card",
                        onClick = {
                            activeCalcField = null
                            runCatching { reasonFocusRequester.requestFocus() }
                            keyboardController?.show()
                        }
                    ) {
                        Text(
                            text = reasonLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(reasonLabel, OutfitFontFamily),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isReasonFocused) primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                            )
                        )
                        BasicTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(
                                fontFamily = bilingualFontFamily(reason, OutfitFontFamily),
                                fontSize = 14.5.sp,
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
                                .onFocusChanged {
                                    isReasonFocused = it.isFocused
                                    if (it.isFocused) activeCalcField = null
                                }
                                .testTag("debt_reason_input"),
                            decorationBox = { inner ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 1.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (reason.isEmpty()) {
                                        Text(
                                            text = reasonPlaceholder,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = bilingualFontFamily(reasonPlaceholder, OutfitFontFamily),
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                    }

                    // 6. Dates, Duration Presets & Color Swatches Card
                    TranslucentCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(cardInnerPad),
                            verticalArrangement = Arrangement.spacedBy(datesVertGap)
                        ) {
                            val startLabel = if (isBn) "শুরুর তারিখ" else "Start Date"
                            val dueLabel = if (isBn) "নির্ধারিত তারিখ" else "Due Date"
                            val startDateFormatted = DateFormatter.localizeText(
                                dateFormatter.format(Date(createdDateMillis)),
                                language
                            )
                            val dueDateFormatted = tentativeCloseMillis?.let {
                                DateFormatter.localizeText(dateFormatter.format(Date(it)), language)
                            } ?: (if (isBn) "তারিখ দিন" else "Set Date")

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DebtDateMiniTile(
                                    label = startLabel,
                                    value = startDateFormatted,
                                    icon = Icons.Rounded.CalendarToday,
                                    highlighted = false,
                                    isDark = isDark,
                                    compact = isTight,
                                    testTag = "debt_start_date_selector",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        keyboardController?.hide()
                                        showCreatedDatePicker = true
                                    }
                                )
                                DebtDateMiniTile(
                                    label = dueLabel,
                                    value = dueDateFormatted,
                                    icon = Icons.Rounded.Event,
                                    highlighted = tentativeCloseMillis != null,
                                    isDark = isDark,
                                    compact = isTight,
                                    testTag = "debt_due_date_selector",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        keyboardController?.hide()
                                        showTentativeDatePicker = true
                                    }
                                )
                            }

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
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                                        )
                                    )
                                    if (tentativeCloseMillis != null) {
                                        val clearLabel = if (isBn) "মুছুন" else "Clear"
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    tentativeCloseMillis = null
                                                    activePreset = null
                                                }
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = clearLabel,
                                                tint = ExpenseRed,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = clearLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = bilingualFontFamily(clearLabel, OutfitFontFamily),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = ExpenseRed,
                                                    fontSize = 11.sp
                                                )
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(if (isTight) 4.dp else 6.dp))
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(DebtDurationPreset.entries) { preset ->
                                        val isSelected = activePreset == preset
                                        val chipLabel = localizedPresetLabel(preset, isBn)
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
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
                                                .clip(RoundedCornerShape(10.dp))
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
                                                    fontSize = 11.5.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                                ),
                                                modifier = Modifier.padding(
                                                    horizontal = if (isTight) 9.dp else 11.dp,
                                                    vertical = if (isTight) 5.dp else 6.dp
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                thickness = 0.75.dp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val colorLabel = if (isBn) "রঙ" else "Color"
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(end = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Palette,
                                        contentDescription = colorLabel,
                                        tint = activeColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = colorLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = bilingualFontFamily(colorLabel, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                        ),
                                        maxLines = 1
                                    )
                                }

                                LazyRow(
                                    state = colorListState,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("debt_color_picker_row"),
                                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    contentPadding = PaddingValues(horizontal = 2.dp)
                                ) {
                                    itemsIndexed(colorOptions) { index, (color, hex) ->
                                        val isSelected = selectedColorIndex == index
                                        val swatchName = colorAccessibilityNames.getOrElse(index) { hex }
                                        val ringColor = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
                                        val checkTint = if (color.luminance() > 0.55f) Color(0xFF0F172A) else Color.White

                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { selectedColorIndex = index }
                                                .testTag("debt_color_swatch_${hex.removePrefix("#")}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .then(
                                                        if (isSelected) {
                                                            Modifier.border(2.dp, ringColor, CircleShape)
                                                        } else {
                                                            Modifier
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(if (isSelected) 24.dp else 27.dp)
                                                        .clip(CircleShape)
                                                        .background(color)
                                                        .then(
                                                            if (!isSelected) {
                                                                Modifier.border(
                                                                    0.75.dp,
                                                                    Color.White.copy(alpha = if (isDark) 0.16f else 0.35f),
                                                                    CircleShape
                                                                )
                                                            } else {
                                                                Modifier
                                                            }
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = swatchName,
                                                            tint = checkTint,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    } else {
                                                        Spacer(
                                                            modifier = Modifier.size(1.dp)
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

                    // 7. Always-Visible Liquid Glass Wallet Selector
                    val walletLabel = AppStrings.t("wallet", language)
                    val walletFlowBadge = if (isPayable) {
                        if (computedFeeAmount > 0.0 && parsedAmount > 0.0) {
                            val netFmt = CurrencyFormatter.format(netDisbursedAmount, currencySymbol, language = language)
                            if (isBn) "+ $netFmt যোগ হবে" else "+ $netFmt credited"
                        } else {
                            if (isBn) "+ ওয়ালেটে যোগ হবে" else "+ Credited to wallet"
                        }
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
                                .padding(cardInnerPad),
                            verticalArrangement = Arrangement.spacedBy(walletHeaderGap)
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
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = badgeAccent.copy(alpha = if (isDark) 0.18f else 0.11f)
                                ) {
                                    Text(
                                        text = walletFlowBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(walletFlowBadge, OutfitFontFamily),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = badgeTextTint,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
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
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Wallet,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = noWalletsMsg,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = bilingualFontFamily(noWalletsMsg, OutfitFontFamily),
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                fontSize = 12.sp
                                            )
                                        )
                                    }
                                }
                            } else {
                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val tileSpacing = 10.dp
                                    val rowHorizontalPad = 2.dp
                                    val innerWidth = (maxWidth - rowHorizontalPad * 2f).coerceAtLeast(160.dp)
                                    val tileWidth = when (visibleAccounts.size) {
                                        1 -> innerWidth
                                        2 -> (innerWidth - tileSpacing) / 2f
                                        else -> ((innerWidth - tileSpacing * 2f) * 0.47f).coerceIn(148.dp, 168.dp)
                                    }
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(tileSpacing),
                                        contentPadding = PaddingValues(horizontal = rowHorizontalPad, vertical = 2.dp)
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
                                            val tileShape = RoundedCornerShape(18.dp)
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
                                                    .width(tileWidth)
                                                    .height(walletTileHeight)
                                                    .clip(tileShape)
                                                    .clickable { selectedWalletId = acc.id }
                                                    .testTag("wallet_option_${acc.id}")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 13.dp, vertical = 11.dp),
                                                    verticalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        com.example.ui.screens.accounts.HishabPatiMiniAccountCard(
                                                            account = acc,
                                                            currencySymbol = currencySymbol,
                                                            width = 50.dp,
                                                            height = 33.dp,
                                                            cornerRadius = 7.dp
                                                        )
                                                        if (isSelected) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(22.dp)
                                                                    .clip(CircleShape)
                                                                    .background(walletAccent),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Check,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Column(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            text = acc.name,
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontFamily = bilingualFontFamily(acc.name, OutfitFontFamily),
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 14.sp,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = formattedBalance,
                                                            style = LocalTextStyle.current.copy(
                                                                fontFamily = bilingualFontFamily(formattedBalance, OutfitFontFamily),
                                                                fontSize = 13.5.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = if (acc.balance >= 0) IncomeGreen else ExpenseRed,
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
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebtDateMiniTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    isDark: Boolean,
    compact: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.28f else 0.35f)
        },
        border = BorderStroke(
            0.75.dp,
            if (highlighted) {
                MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.35f else 0.28f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)
            }
        ),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 7.dp else 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 26.dp else 30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (compact) 14.dp else 15.dp)
                )
            }
            Spacer(modifier = Modifier.width(7.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        fontSize = 10.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = bilingualFontFamily(value, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 12.sp else 12.5.sp,
                        color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DebtTypeGlassSwitcher(
    isPayable: Boolean,
    language: AppLanguage,
    isDark: Boolean,
    height: Dp = 46.dp,
    onSelectType: (DebtType) -> Unit
) {
    val selectedIndex = if (isPayable) 0 else 1
    val borrowedLabel = AppStrings.t("borrowed_tab", language)
    val lentLabel = AppStrings.t("lent_tab", language)

    val borrowedFill = if (isDark) Color(0xFFEF4444) else Color(0xFFDC2626)
    val lentFill = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    val unselectedContent = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)

    val activePillColor by animateColorAsState(
        targetValue = if (isPayable) borrowedFill else lentFill,
        animationSpec = tween(durationMillis = 220),
        label = "debtTypeActivePillColor"
    )
    val trackBg = segmentedTrackBackground(isDark)
    val trackBorder = segmentedTrackBorder(isDark)

    val borrowedContentColor by animateColorAsState(
        targetValue = if (isPayable) Color.White else unselectedContent,
        animationSpec = tween(durationMillis = 200),
        label = "debtTypeBorrowedContentColor"
    )
    val lentContentColor by animateColorAsState(
        targetValue = if (!isPayable) Color.White else unselectedContent,
        animationSpec = tween(durationMillis = 200),
        label = "debtTypeLentContentColor"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(trackBg, CircleShape)
            .border(width = 1.dp, color = trackBorder, shape = CircleShape)
            .padding(3.dp)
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
                    .pill3DActive(
                        baseColor = activePillColor,
                        cornerRadius = 999.dp,
                        isDark = isDark
                    )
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
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectType(DebtType.BORROWED) }
                        ),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = borrowedLabel,
                        tint = borrowedContentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = borrowedLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bilingualFontFamily(borrowedLabel, OutfitFontFamily),
                            fontWeight = if (isPayable) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = borrowedContentColor
                        )
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectType(DebtType.LENT) }
                        ),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = lentLabel,
                        tint = lentContentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = lentLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = bilingualFontFamily(lentLabel, OutfitFontFamily),
                            fontWeight = if (!isPayable) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = lentContentColor
                        )
                    )
                }
            }
        }
    }
}

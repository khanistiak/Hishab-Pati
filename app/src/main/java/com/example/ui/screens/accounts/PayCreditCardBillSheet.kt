package com.example.ui.screens.accounts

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.data.model.AppLanguage
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CalculatorEvaluator
import com.example.ui.components.CalculatorKeypad
import com.example.ui.components.CategoryIcon
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.formatCalculatorDisplayExpression
import com.example.ui.components.formatEvaluatedNumber
import com.example.ui.screens.plan.ModalBottomSheetBackHandler
import com.example.ui.theme.CardBackgroundDark
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.CurrencyFormatter
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Bento-styled Pay Credit Card Bill bottom sheet with:
 * 1. Custom in-app CalculatorKeypad triggered on payment amount tap (no system keyboard).
 * 2. Smart back-gesture interception that dismisses only the calculator first before the sheet.
 * 3. App-matched Bento Pay From Account selector with minimal wallet-tinted strokes & 3D bento depth.
 * 4. Balanced side-by-side Cancel and Confirm Payment action buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PayCreditCardBillSheet(
    creditCardAccount: AccountEntity,
    sourceAccounts: List<AccountEntity>,
    outstandingAmount: Double,
    statementDueTarget: Double,
    currencySymbol: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirmPayment: (fromAccountId: String, amount: Double, note: String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val themeColor = LocalThemeColorOption.current
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val primaryColor = MaterialTheme.colorScheme.primary
    val incomeColor = semanticIncomeColor(isDark)
    val expenseColor = semanticExpenseColor(isDark)
    val isBn = language == AppLanguage.BANGLA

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

    var selectedSourceAccountId by remember(sourceAccounts) {
        mutableStateOf(sourceAccounts.firstOrNull()?.id ?: "")
    }
    val initialAmountExpr = remember(creditCardAccount.id, outstandingAmount) {
        if (outstandingAmount > 0.0) formatEvaluatedNumber(outstandingAmount) else ""
    }
    var amountExpression by remember { mutableStateOf(initialAmountExpr) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val paymentNote = remember(creditCardAccount.name) {
        "Bill payment for ${creditCardAccount.name}"
    }

    val evaluatedAmount = remember(amountExpression) {
        CalculatorEvaluator.evaluate(amountExpression)
            .takeIf { !it.isNaN() && !it.isInfinite() }
            ?: 0.0
    }

    val commitAndCloseCalculator: () -> Unit = {
        val evaluated = CalculatorEvaluator.evaluate(amountExpression)
        if (!evaluated.isNaN() && !evaluated.isInfinite()) {
            amountExpression = if (evaluated > 0.0) formatEvaluatedNumber(evaluated) else ""
        }
        isCalculatorVisible = false
    }

    val dismissSheetSmoothly: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            isCalculatorVisible = false
            sheetCoroutineScope.launch {
                try {
                    sheetState.hide()
                } finally {
                    onDismiss()
                }
            }
        }
    }

    val sheetContainerColor = remember(isDark, primaryColor, isRoyalIndigo, themeColor) {
        if (isRoyalIndigo) {
            if (isDark) CardBackgroundDark else Color(0xFFF6F7FB)
        } else {
            if (isDark) {
                lerp(Color(0xFF131720), primaryColor, 0.08f)
            } else {
                lerp(Color(0xFFF7F8FA), primaryColor, 0.032f)
            }
        }
    }
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val cardAccentColor = remember(creditCardAccount.colorHex, primaryColor) {
        try {
            Color(android.graphics.Color.parseColor(creditCardAccount.colorHex))
        } catch (_: Exception) {
            primaryColor
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (isCalculatorVisible) {
                commitAndCloseCalculator()
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = sheetContainerColor,
        shape = sheetShape,
        dragHandle = null,
        tonalElevation = 0.dp,
        scrimColor = if (isDark) Color.Black.copy(alpha = 0.62f) else Color.Black.copy(alpha = 0.42f),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.statusBarsPadding(),
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = false
        )
    ) {
        // Intercept back gesture / button inside the modal window so the in-app calculator
        // always closes first without dismissing the Pay Credit Card Bill sheet.
        ModalBottomSheetBackHandler {
            if (isCalculatorVisible) {
                commitAndCloseCalculator()
            } else {
                dismissSheetSmoothly()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .heightIn(min = if (isCalculatorVisible) 460.dp else 0.dp)
                .animateContentSize(animationSpec = tween(durationMillis = 200))
                .testTag("pay_cc_bill_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Sleek sheet drag pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
                    )
                }

                // Header: Credit Card Badge + Title + Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = cardAccentColor.copy(alpha = if (isDark) 0.22f else 0.12f),
                            border = BorderStroke(
                                width = 0.85.dp,
                                color = cardAccentColor.copy(alpha = if (isDark) 0.42f else 0.24f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CreditCard,
                                    contentDescription = null,
                                    tint = if (isDark) lerp(cardAccentColor, Color.White, 0.28f) else cardAccentColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = creditCardAccount.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = bilingualFontFamily(creditCardAccount.name, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) lerp(cardAccentColor, Color.White, 0.28f) else cardAccentColor
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val titleText = if (isBn) "ক্রেডিট কার্ড বিল পরিশোধ" else "Pay Credit Card Bill"
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = bilingualFontFamily(titleText, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        onClick = dismissSheetSmoothly,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.65f),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("pay_cc_bill_close_icon")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isBn) "বন্ধ করুন" else "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Section 1: App-Matched Bento "Pay From Account" Selector
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val payFromTitle = if (isBn) "অ্যাকাউন্ট থেকে পরিশোধ" else "Pay From Account"
                    val selectedSource = remember(sourceAccounts, selectedSourceAccountId) {
                        sourceAccounts.firstOrNull { it.id == selectedSourceAccountId }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = payFromTitle,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = bilingualFontFamily(payFromTitle, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }

                        if (selectedSource != null) {
                            val selectedBal = CurrencyFormatter.format(
                                selectedSource.balance,
                                currencySymbol,
                                language = language
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = primaryColor.copy(alpha = if (isDark) 0.16f else 0.09f)
                            ) {
                                Text(
                                    text = selectedBal,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = bilingualFontFamily(selectedBal, OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedSource.balance >= 0) incomeColor else expenseColor,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (sourceAccounts.isEmpty()) {
                        val emptyText = if (isBn) {
                            "পরিশোধের জন্য কোনো সক্রিয় অ্যাকাউন্ট পাওয়া যায়নি।"
                        } else {
                            "No eligible accounts available to pay from."
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = BentoCardDefaults.containerColor(isDark, primaryColor, isRoyalIndigo),
                            border = BentoCardDefaults.borderStroke(isDark, primaryColor, isRoyalIndigo),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = emptyText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(emptyText, OutfitFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }
                    } else {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pay_cc_source_accounts_row"),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                        ) {
                            items(sourceAccounts, key = { it.id }) { acc ->
                                val isSelected = acc.id == selectedSourceAccountId
                                PayFromAccountBentoCard(
                                    account = acc,
                                    currencySymbol = currencySymbol,
                                    language = language,
                                    isSelected = isSelected,
                                    isDark = isDark,
                                    isRoyalIndigo = isRoyalIndigo,
                                    primaryColor = primaryColor,
                                    incomeColor = incomeColor,
                                    expenseColor = expenseColor,
                                    onClick = {
                                        selectedSourceAccountId = acc.id
                                        errorMessage = null
                                    }
                                )
                            }
                        }
                    }
                }

                // Section 2: Frosted Bento Payment Amount Card (Tapping opens In-App Calculator)
                val amountCardShape = RoundedCornerShape(22.dp)
                val amountContainerColor = remember(isDark, primaryColor, isRoyalIndigo, isCalculatorVisible) {
                    val base = BentoCardDefaults.containerColor(isDark, primaryColor, isRoyalIndigo)
                    if (isCalculatorVisible) {
                        lerp(base, primaryColor, if (isDark) 0.14f else 0.055f)
                    } else {
                        base
                    }
                }
                val amountBorder = when {
                    errorMessage != null -> BorderStroke(1.35.dp, ExpenseRed)
                    isCalculatorVisible -> BorderStroke(1.5.dp, primaryColor)
                    else -> BentoCardDefaults.borderStroke(isDark, primaryColor, isRoyalIndigo, width = 1.dp)
                }

                Surface(
                    shape = amountCardShape,
                    color = amountContainerColor,
                    border = amountBorder,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .bentoCardDepth(
                            shape = amountCardShape,
                            isDarkTheme = isDark,
                            elevation = 3.dp,
                            accentColor = primaryColor,
                            isRoyalIndigo = isRoyalIndigo
                        )
                ) {
                    val innerSheen = remember(isDark, primaryColor, isRoyalIndigo) {
                        if (isDark) {
                            Brush.verticalGradient(
                                0f to lerp(Color.White, primaryColor, 0.18f).copy(alpha = 0.08f),
                                0.35f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.14f)
                            )
                        } else {
                            Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.65f),
                                0.45f to Color.Transparent,
                                1f to primaryColor.copy(alpha = 0.025f)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(innerSheen)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val amountSectionLabel = if (isBn) "পরিশোধের পরিমাণ" else "Payment Amount"
                        val tapCalcHint = if (isBn) "ক্যালকুলেটর খুলতে ট্যাপ করুন" else "Tap for calculator"

                        // Tappable amount display region -> opens in-app CalculatorKeypad
                        val amountDisplayShape = RoundedCornerShape(16.dp)
                        val amountDisplayBg = if (isDark) {
                            lerp(MaterialTheme.colorScheme.surface, primaryColor, if (isCalculatorVisible) 0.16f else 0.07f)
                                .copy(alpha = 0.72f)
                        } else {
                            lerp(Color.White, primaryColor, if (isCalculatorVisible) 0.06f else 0.02f)
                        }
                        val formattedDisplay = remember(amountExpression, language) {
                            if (amountExpression.isBlank()) ""
                            else formatCalculatorDisplayExpression(amountExpression, language)
                        }
                        val hasCalcOp = remember(amountExpression) {
                            amountExpression.any { it in "+-×÷%" }
                        }
                        val zeroPlaceholder = remember(language) {
                            if (isBn) CurrencyFormatter.convertToBanglaDigits("0") else "0"
                        }

                        Surface(
                            onClick = {
                                errorMessage = null
                                isCalculatorVisible = true
                            },
                            shape = amountDisplayShape,
                            color = amountDisplayBg,
                            border = BorderStroke(
                                width = if (isCalculatorVisible) 1.4.dp else 1.dp,
                                color = if (isCalculatorVisible) {
                                    primaryColor.copy(alpha = 0.85f)
                                } else {
                                    primaryColor.copy(alpha = if (isDark) 0.24f else 0.16f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pay_cc_bill_amount_field")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 68.dp)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = amountSectionLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(amountSectionLabel, OutfitFontFamily),
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isCalculatorVisible) {
                                                    primaryColor
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        )
                                        Text(
                                            text = "· $tapCalcHint",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = bilingualFontFamily(tapCalcHint, OutfitFontFamily),
                                                fontSize = 10.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = currencySymbol,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = bilingualFontFamily(currencySymbol, OutfitFontFamily),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 22.sp,
                                                color = if (formattedDisplay.isEmpty()) {
                                                    primaryColor.copy(alpha = 0.45f)
                                                } else {
                                                    primaryColor
                                                }
                                            )
                                        )
                                        val displayText = formattedDisplay.ifEmpty { zeroPlaceholder }
                                        Text(
                                            text = displayText,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontFamily = bilingualFontFamily(displayText, OutfitFontFamily),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = if (displayText.length > 11) 21.sp else 26.sp,
                                                color = if (formattedDisplay.isEmpty()) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (hasCalcOp && evaluatedAmount > 0.0) {
                                        val eqText = "= ${CurrencyFormatter.format(evaluatedAmount, currencySymbol, language = language)}"
                                        Text(
                                            text = eqText,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = bilingualFontFamily(eqText, OutfitFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                color = primaryColor,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = primaryColor.copy(alpha = if (isDark) 0.22f else 0.12f),
                                    border = BorderStroke(
                                        width = 0.8.dp,
                                        color = primaryColor.copy(alpha = if (isDark) 0.36f else 0.22f)
                                    ),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Calculate,
                                            contentDescription = if (isBn) "ক্যালকুলেটর খুলুন" else "Open Calculator",
                                            tint = primaryColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Quick Amount Preset Chips (Full Outstanding & Statement Bill)
                        val isFullSelected = outstandingAmount > 0.0 &&
                            abs(evaluatedAmount - outstandingAmount) < 0.01
                        val isStatementSelected = statementDueTarget > 0.0 &&
                            abs(evaluatedAmount - statementDueTarget) < 0.01 &&
                            !isFullSelected

                        val fullLabel = if (isBn) {
                            "সম্পূর্ণ (${CurrencyFormatter.format(outstandingAmount, currencySymbol, language = language)})"
                        } else {
                            "Full (${CurrencyFormatter.format(outstandingAmount, currencySymbol, language = language)})"
                        }
                        val statementLabel = if (isBn) {
                            "স্টেটমেন্ট বিল (${CurrencyFormatter.format(statementDueTarget, currencySymbol, language = language)})"
                        } else {
                            "Statement (${CurrencyFormatter.format(statementDueTarget, currencySymbol, language = language)})"
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickAmountPill(
                                text = fullLabel,
                                selected = isFullSelected,
                                primaryColor = primaryColor,
                                isDark = isDark,
                                onClick = {
                                    amountExpression = if (outstandingAmount > 0.0) {
                                        formatEvaluatedNumber(outstandingAmount)
                                    } else {
                                        ""
                                    }
                                    errorMessage = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pay_cc_quick_full_chip")
                            )

                            QuickAmountPill(
                                text = statementLabel,
                                selected = isStatementSelected,
                                primaryColor = primaryColor,
                                isDark = isDark,
                                onClick = {
                                    amountExpression = if (statementDueTarget > 0.0) {
                                        formatEvaluatedNumber(statementDueTarget)
                                    } else {
                                        ""
                                    }
                                    errorMessage = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pay_cc_quick_statement_chip")
                            )
                        }
                    }
                }

                // Inline validation message if needed
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = bilingualFontFamily(errorMessage!!, OutfitFontFamily),
                            fontWeight = FontWeight.Medium,
                            color = expenseColor
                        ),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                // Section 3: Balanced Side-by-Side Cancel & Confirm Payment Row
                val cancelText = if (isBn) "বাতিল" else "Cancel"
                val confirmText = if (isBn) "পরিশোধ নিশ্চিত করুন" else "Confirm Payment"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = dismissSheetSmoothly,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.42f else 0.35f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = BentoCardDefaults.containerColor(isDark, primaryColor, isRoyalIndigo)
                                .copy(alpha = if (isDark) 0.55f else 0.85f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(50.dp)
                            .testTag("pay_cc_bill_cancel_button")
                    ) {
                        Text(
                            text = cancelText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = bilingualFontFamily(cancelText, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            if (isCalculatorVisible) {
                                commitAndCloseCalculator()
                            }
                            val finalAmount = CalculatorEvaluator.evaluate(amountExpression)
                                .takeIf { !it.isNaN() && !it.isInfinite() }
                                ?: 0.0
                            when {
                                selectedSourceAccountId.isBlank() -> {
                                    errorMessage = if (isBn) {
                                        "অনুগ্রহ করে একটি অ্যাকাউন্ট নির্বাচন করুন"
                                    } else {
                                        "Please select an account to pay from"
                                    }
                                }
                                finalAmount <= 0.0 -> {
                                    errorMessage = if (isBn) {
                                        "অনুগ্রহ করে সঠিক পরিমাণ লিখুন"
                                    } else {
                                        "Please enter a valid payment amount"
                                    }
                                }
                                else -> {
                                    onConfirmPayment(selectedSourceAccountId, finalAmount, paymentNote)
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(50.dp)
                            .testTag("pay_cc_bill_confirm_button")
                    ) {
                        Text(
                            text = confirmText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = bilingualFontFamily(confirmText, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Soft dim scrim over payment sheet while custom in-app calculator is active
            val scrimTargetColor = when {
                !isCalculatorVisible -> Color.Transparent
                isDark -> Color.Black.copy(alpha = 0.56f)
                else -> Color.Black.copy(alpha = 0.34f)
            }
            val animatedScrimColor by animateColorAsState(
                targetValue = scrimTargetColor,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                label = "pay_cc_calc_scrim"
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

            // Custom In-App CalculatorKeypad overlay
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
            ) {
                CalculatorKeypad(
                    expression = amountExpression,
                    onExpressionChange = { updated ->
                        amountExpression = updated
                        errorMessage = null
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

@Composable
private fun PayFromAccountBentoCard(
    account: AccountEntity,
    currencySymbol: String,
    language: AppLanguage,
    isSelected: Boolean,
    isDark: Boolean,
    isRoyalIndigo: Boolean,
    primaryColor: Color,
    incomeColor: Color,
    expenseColor: Color,
    onClick: () -> Unit
) {
    val walletColor = remember(account.colorHex, primaryColor) {
        try {
            Color(android.graphics.Color.parseColor(account.colorHex))
        } catch (_: Exception) {
            primaryColor
        }
    }
    val cardShape = RoundedCornerShape(18.dp)
    val baseSurface = remember(isDark, primaryColor, isRoyalIndigo) {
        BentoCardDefaults.containerColor(isDark, primaryColor, isRoyalIndigo)
    }
    val containerColor = if (isSelected) {
        lerp(baseSurface, walletColor, if (isDark) 0.22f else 0.11f)
    } else {
        baseSurface
    }
    val borderStroke = if (isSelected) {
        BorderStroke(
            width = 1.25.dp,
            color = walletColor.copy(alpha = if (isDark) 0.78f else 0.65f)
        )
    } else {
        BorderStroke(
            width = 0.95.dp,
            color = walletColor.copy(alpha = if (isDark) 0.30f else 0.24f)
        )
    }

    Surface(
        shape = cardShape,
        color = containerColor,
        border = borderStroke,
        shadowElevation = 0.dp,
        modifier = Modifier
            .width(152.dp)
            .bentoCardDepth(
                shape = cardShape,
                isDarkTheme = isDark,
                elevation = if (isSelected) 3.5.dp else 2.2.dp,
                accentColor = walletColor,
                isRoyalIndigo = isRoyalIndigo
            )
            .clickable(onClick = onClick)
            .testTag("pay_cc_source_account_${account.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 96.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HishabPatiMiniAccountCard(
                    account = account,
                    currencySymbol = currencySymbol,
                    width = 44.dp,
                    height = 29.dp,
                    cornerRadius = 6.5.dp
                )

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(walletColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(walletColor.copy(alpha = if (isDark) 0.16f else 0.10f))
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = bilingualFontFamily(account.name, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val formattedBalance = CurrencyFormatter.format(
                    account.balance,
                    currencySymbol,
                    language = language
                )
                Text(
                    text = formattedBalance,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bilingualFontFamily(formattedBalance, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = if (account.balance >= 0) incomeColor else expenseColor,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickAmountPill(
    text: String,
    selected: Boolean,
    primaryColor: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) {
        primaryColor.copy(alpha = if (isDark) 0.24f else 0.13f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.35f else 0.55f)
    }
    val borderStroke = BorderStroke(
        width = if (selected) 1.15.dp else 0.85.dp,
        color = if (selected) {
            primaryColor.copy(alpha = if (isDark) 0.70f else 0.55f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.50f)
        }
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = borderStroke,
        modifier = modifier.height(38.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = bilingualFontFamily(text, OutfitFontFamily),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = if (selected) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

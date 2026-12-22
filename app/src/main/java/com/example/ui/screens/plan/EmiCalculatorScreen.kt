package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CalculatorEvaluator
import com.example.ui.components.CalculatorKeypad
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.formatCalculatorDisplayExpression
import com.example.ui.components.pill3DActive
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.components.segmentedTrackBackground
import com.example.ui.components.segmentedTrackBorder
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

private enum class EmiTenureUnit {
    MONTHS,
    YEARS
}

private enum class EmiCalcField {
    PRINCIPAL,
    ANNUAL_RATE,
    TENURE
}

private data class EmiCalculationResult(
    val monthlyEmi: Double,
    val totalInterest: Double,
    val totalPayable: Double,
    val totalMonths: Int,
    val firstMonthInterest: Double,
    val firstMonthPrincipal: Double
)

private fun computeEmi(
    principal: Double,
    annualRatePercent: Double,
    totalMonths: Int
): EmiCalculationResult? {
    if (!principal.isFinite() || principal <= 0.0 || totalMonths <= 0) return null
    val safeRate = annualRatePercent.coerceIn(0.0, 100.0)
    val monthlyRate = safeRate / (12.0 * 100.0)
    val emi = if (monthlyRate <= 0.0) {
        principal / totalMonths.toDouble()
    } else {
        val factor = (1.0 + monthlyRate).pow(totalMonths.toDouble())
        if (!factor.isFinite() || factor <= 1.0) {
            principal / totalMonths.toDouble()
        } else {
            (principal * monthlyRate * factor) / (factor - 1.0)
        }
    }
    if (!emi.isFinite() || emi <= 0.0) return null
    val totalPayable = (emi * totalMonths).coerceAtLeast(principal)
    val totalInterest = (totalPayable - principal).coerceAtLeast(0.0)
    val firstMonthInterest = (principal * monthlyRate).coerceAtLeast(0.0)
    val firstMonthPrincipal = (emi - firstMonthInterest).coerceAtLeast(0.0)
    return EmiCalculationResult(
        monthlyEmi = emi,
        totalInterest = totalInterest,
        totalPayable = totalPayable,
        totalMonths = totalMonths,
        firstMonthInterest = firstMonthInterest,
        firstMonthPrincipal = firstMonthPrincipal
    )
}

internal fun formatPlannerNumericInput(value: Double): String {
    if (!value.isFinite() || value <= 0.0) return ""
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmiCalculatorScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)

    val primaryColor = MaterialTheme.colorScheme.primary
    val expenseColor = semanticExpenseColor(isDark)
    val incomeColor = semanticIncomeColor(isDark)
    val tealAccent = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isImeVisible = WindowInsets.isImeVisible

    var principalExpr by remember { mutableStateOf("") }
    var rateExpr by remember { mutableStateOf("") }
    var tenureExpr by remember { mutableStateOf("12") }
    var tenureUnit by remember { mutableStateOf(EmiTenureUnit.MONTHS) }

    var activeCalcField by remember { mutableStateOf<EmiCalcField?>(null) }

    fun getFieldExpression(field: EmiCalcField): String = when (field) {
        EmiCalcField.PRINCIPAL -> principalExpr
        EmiCalcField.ANNUAL_RATE -> rateExpr
        EmiCalcField.TENURE -> tenureExpr
    }

    fun setFieldExpression(field: EmiCalcField, expr: String) {
        when (field) {
            EmiCalcField.PRINCIPAL -> principalExpr = expr
            EmiCalcField.ANNUAL_RATE -> rateExpr = expr
            EmiCalcField.TENURE -> tenureExpr = expr
        }
    }

    fun commitAndCloseCalculator() {
        val current = activeCalcField ?: return
        val evaluated = CalculatorEvaluator.evaluate(getFieldExpression(current)).coerceAtLeast(0.0)
        val clamped = when (current) {
            EmiCalcField.ANNUAL_RATE -> evaluated.coerceAtMost(100.0)
            EmiCalcField.TENURE -> {
                val maxVal = if (tenureUnit == EmiTenureUnit.YEARS) 50.0 else 600.0
                evaluated.coerceAtMost(maxVal)
            }
            EmiCalcField.PRINCIPAL -> evaluated
        }
        setFieldExpression(current, formatPlannerNumericInput(clamped))
        activeCalcField = null
    }

    fun openCalculatorFor(field: EmiCalcField) {
        keyboardController?.hide()
        focusManager.clearFocus()
        if (activeCalcField != null && activeCalcField != field) {
            commitAndCloseCalculator()
        }
        activeCalcField = field
    }

    // Strict smart Back priority: Calculator -> Soft Keyboard/Focus -> Navigate Back
    val handleSmartBack: () -> Unit = {
        when {
            activeCalcField != null -> commitAndCloseCalculator()
            isImeVisible -> {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
            else -> onBack()
        }
    }

    BackHandler(enabled = true) {
        handleSmartBack()
    }

    val principalVal = remember(principalExpr) {
        CalculatorEvaluator.evaluate(principalExpr).coerceAtLeast(0.0)
    }
    val rateVal = remember(rateExpr) {
        CalculatorEvaluator.evaluate(rateExpr).coerceIn(0.0, 100.0)
    }
    val rawTenureVal = remember(tenureExpr) {
        CalculatorEvaluator.evaluate(tenureExpr).coerceAtLeast(0.0)
    }
    val totalMonths = remember(rawTenureVal, tenureUnit) {
        val months = if (tenureUnit == EmiTenureUnit.YEARS) {
            (rawTenureVal * 12.0).roundToInt()
        } else {
            rawTenureVal.roundToInt()
        }
        months.coerceIn(0, 600)
    }

    val emiResult = remember(principalVal, rateVal, totalMonths) {
        computeEmi(principalVal, rateVal, totalMonths)
    }

    val hasCustomInputs = principalExpr.isNotBlank() || rateExpr.isNotBlank() || tenureExpr != "12" || tenureUnit != EmiTenureUnit.MONTHS

    val listState = rememberLazyListState()
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 6.dp
    )

    val activeCalcFieldLabel = activeCalcField?.let { field ->
        when (field) {
            EmiCalcField.PRINCIPAL -> if (isBn) "ঋণের মূল পরিমাণ" else "Loan Principal"
            EmiCalcField.ANNUAL_RATE -> if (isBn) "বার্ষিক সুদের হার (%)" else "Annual Interest Rate (%)"
            EmiCalcField.TENURE -> if (tenureUnit == EmiTenureUnit.YEARS) {
                if (isBn) "মেয়াদ (বছর)" else "Tenure (Years)"
            } else {
                if (isBn) "মেয়াদ (মাস)" else "Tenure (Months)"
            }
        }
    }

    val activeCalcSymbol = when (activeCalcField) {
        EmiCalcField.PRINCIPAL -> currencySymbol
        else -> ""
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("emi_calculator_screen")
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                ),
            contentPadding = scrollLayout.contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Live Monthly EMI Result Hero Card
            item(key = "emi_result_hero") {
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("emi_result_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val emiLabel = if (isBn) "মাসিক কিস্তি (EMI)" else "Monthly EMI"
                            Text(
                                text = emiLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = bilingualFontFamily(emiLabel, OutfitFontFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                )
                            )

                            if (emiResult != null) {
                                val monthsNum = CurrencyFormatter.formatNumber(emiResult.totalMonths, language)
                                val pillText = if (isBn) "${monthsNum} কিস্তি" else "$monthsNum months"
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = tealAccent.copy(alpha = if (isDark) 0.20f else 0.12f)
                                ) {
                                    Text(
                                        text = pillText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(pillText, OutfitFontFamily),
                                            fontWeight = FontWeight.SemiBold,
                                            color = tealAccent,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        val monthlyEmiText = if (emiResult != null) {
                            CurrencyFormatter.format(emiResult.monthlyEmi, currencySymbol, language = language)
                        } else {
                            CurrencyFormatter.format(0.0, currencySymbol, language = language)
                        }
                        Text(
                            text = monthlyEmiText,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = bilingualFontFamily(monthlyEmiText, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                fontSize = 31.sp,
                                color = if (emiResult != null) primaryColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.testTag("emi_monthly_amount")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Principal vs Total Interest Split Bar
                        val principalShare = if (emiResult != null && emiResult.totalPayable > 0.0) {
                            (principalVal / emiResult.totalPayable).toFloat().coerceIn(0.05f, 1f)
                        } else {
                            1f
                        }
                        val interestShare = (1f - principalShare).coerceAtLeast(0f)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(9.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (interestShare > 0.005f) 4.dp else 0.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(principalShare.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(primaryColor)
                            )
                            if (interestShare > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .weight(interestShare)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(expenseColor)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        Spacer(modifier = Modifier.height(12.dp))

                        val principalPct = if (emiResult != null && emiResult.totalPayable > 0.0) {
                            ((principalVal / emiResult.totalPayable) * 100.0).roundToInt()
                        } else 0
                        val interestPct = if (emiResult != null && emiResult.totalPayable > 0.0) {
                            (100 - principalPct).coerceAtLeast(0)
                        } else 0

                        EmiSummaryRow(
                            label = if (emiResult != null) {
                                val pct = CurrencyFormatter.formatPercent(principalPct, language)
                                if (isBn) "মূল ঋণ ($pct)" else "Principal ($pct)"
                            } else {
                                if (isBn) "মূল ঋণ" else "Loan principal"
                            },
                            value = CurrencyFormatter.format(principalVal, currencySymbol, language = language),
                            valueColor = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        EmiSummaryRow(
                            label = if (emiResult != null) {
                                val pct = CurrencyFormatter.formatPercent(interestPct, language)
                                if (isBn) "মোট সুদ ($pct)" else "Total interest ($pct)"
                            } else {
                                if (isBn) "মোট সুদ" else "Total interest"
                            },
                            value = CurrencyFormatter.format(emiResult?.totalInterest ?: 0.0, currencySymbol, language = language),
                            valueColor = if ((emiResult?.totalInterest ?: 0.0) > 0.0) expenseColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        EmiSummaryRow(
                            label = if (isBn) "মোট পরিশোধযোগ্য" else "Total payable",
                            value = CurrencyFormatter.format(emiResult?.totalPayable ?: 0.0, currencySymbol, language = language),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            emphasize = true
                        )
                    }
                }
            }

            // 2. Loan Inputs Card (Every field opens In-App Calculator)
            item(key = "emi_inputs_card") {
                TranslucentCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val inputsHeading = if (isBn) "ঋণের তথ্য" else "Loan Details"
                        Text(
                            text = inputsHeading,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = bilingualFontFamily(inputsHeading, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )

                        PlanToolAmountField(
                            label = if (isBn) "ঋণের পরিমাণ (আসল)" else "Loan principal",
                            subtitle = if (isBn) "মোট ঋণ বা কিস্তির মূল টাকা" else "Total borrowed amount",
                            expression = principalExpr,
                            evaluatedValue = principalVal,
                            currencySymbol = currencySymbol,
                            language = language,
                            isActive = activeCalcField == EmiCalcField.PRINCIPAL,
                            placeholder = if (isBn) "পরিমাণ দিন" else "Enter amount",
                            onClick = { openCalculatorFor(EmiCalcField.PRINCIPAL) },
                            testTag = "emi_principal_input"
                        )

                        val formattedRateDisplay = when {
                            activeCalcField == EmiCalcField.ANNUAL_RATE && rateExpr.isNotBlank() -> {
                                "${formatCalculatorDisplayExpression(rateExpr, language)}%"
                            }
                            rateExpr.isNotBlank() -> {
                                val raw = formatPlannerNumericInput(rateVal).ifBlank { "0" }
                                val localized = if (isBn) CurrencyFormatter.convertToBanglaDigits(raw) else raw
                                "$localized%"
                            }
                            else -> if (isBn) "০%" else "0%"
                        }
                        PlanToolCustomValueField(
                            label = if (isBn) "বার্ষিক সুদের হার" else "Annual interest rate",
                            subtitle = if (isBn) "০% হলে সুদমুক্ত কিস্তি হিসাব হবে" else "Use 0% for interest-free installment plans",
                            displayText = formattedRateDisplay,
                            hasValue = rateExpr.isNotBlank(),
                            isActive = activeCalcField == EmiCalcField.ANNUAL_RATE,
                            language = language,
                            onClick = { openCalculatorFor(EmiCalcField.ANNUAL_RATE) },
                            testTag = "emi_rate_input"
                        )

                        // Tenure Unit 3D Sliding Segmented Toggle (Months / Years)
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .background(segmentedTrackBackground(isDark), RoundedCornerShape(15.dp))
                                .border(1.dp, segmentedTrackBorder(isDark), RoundedCornerShape(15.dp))
                                .padding(4.dp)
                        ) {
                            val tabWidth = maxWidth / 2f
                            val isYearsSelected = tenureUnit == EmiTenureUnit.YEARS
                            val indicatorOffsetX by animateDpAsState(
                                targetValue = if (isYearsSelected) tabWidth else 0.dp,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "emi_tenure_unit_pill_offset"
                            )

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(indicatorOffsetX.roundToPx(), 0) }
                                    .width(tabWidth)
                                    .fillMaxHeight()
                                    .pill3DActive(
                                        baseColor = tealAccent,
                                        cornerRadius = 11.dp,
                                        isDark = isDark
                                    )
                            )

                            Row(modifier = Modifier.fillMaxSize()) {
                                listOf(
                                    EmiTenureUnit.MONTHS to (if (isBn) "মাস" else "Months"),
                                    EmiTenureUnit.YEARS to (if (isBn) "বছর" else "Years")
                                ).forEach { (unit, label) ->
                                    val selected = tenureUnit == unit
                                    val textColor by animateColorAsState(
                                        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                                        animationSpec = tween(durationMillis = 200),
                                        label = "emi_tenure_text_${unit.name}"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(11.dp))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                if (tenureUnit != unit) {
                                                    if (activeCalcField == EmiCalcField.TENURE) {
                                                        commitAndCloseCalculator()
                                                    }
                                                    val currentVal = CalculatorEvaluator.evaluate(tenureExpr).coerceAtLeast(0.0)
                                                    tenureUnit = unit
                                                    if (currentVal > 0.0) {
                                                        val converted = if (unit == EmiTenureUnit.YEARS) {
                                                            (currentVal / 12.0).coerceIn(0.5, 50.0)
                                                        } else {
                                                            (currentVal * 12.0).roundToInt().coerceIn(1, 600).toDouble()
                                                        }
                                                        tenureExpr = formatPlannerNumericInput(converted)
                                                    }
                                                }
                                            }
                                            .testTag("emi_tenure_unit_${unit.name.lowercase(Locale.US)}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = textColor
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        val unitSuffix = if (tenureUnit == EmiTenureUnit.YEARS) {
                            if (isBn) "বছর" else "yrs"
                        } else {
                            if (isBn) "মাস" else "mos"
                        }
                        val formattedTenureDisplay = when {
                            activeCalcField == EmiCalcField.TENURE && tenureExpr.isNotBlank() -> {
                                "${formatCalculatorDisplayExpression(tenureExpr, language)} $unitSuffix"
                            }
                            rawTenureVal > 0.0 -> {
                                val raw = formatPlannerNumericInput(rawTenureVal)
                                val localized = if (isBn) CurrencyFormatter.convertToBanglaDigits(raw) else raw
                                "$localized $unitSuffix"
                            }
                            else -> if (isBn) "মেয়াদ দিন" else "Enter tenure"
                        }
                        PlanToolCustomValueField(
                            label = if (isBn) "ঋণের মেয়াদ" else "Loan tenure",
                            subtitle = if (totalMonths > 0) {
                                val mStr = CurrencyFormatter.formatNumber(totalMonths, language)
                                if (isBn) "মোট $mStr মাসিক কিস্তি" else "$mStr total monthly installments"
                            } else null,
                            displayText = formattedTenureDisplay,
                            hasValue = rawTenureVal > 0.0,
                            isActive = activeCalcField == EmiCalcField.TENURE,
                            language = language,
                            onClick = { openCalculatorFor(EmiCalcField.TENURE) },
                            testTag = "emi_tenure_input"
                        )

                        // Quick tenure preset pills
                        val presets = if (tenureUnit == EmiTenureUnit.YEARS) {
                            listOf(1, 2, 3, 5, 10, 15)
                        } else {
                            listOf(6, 12, 18, 24, 36, 60)
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(presets, key = { it }) { preset ->
                                val isSelected = rawTenureVal == preset.toDouble()
                                val numText = CurrencyFormatter.formatNumber(preset, language)
                                val chipText = "$numText $unitSuffix"
                                Surface(
                                    onClick = {
                                        if (activeCalcField == EmiCalcField.TENURE) activeCalcField = null
                                        tenureExpr = preset.toString()
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isSelected) {
                                        primaryColor.copy(alpha = if (isDark) 0.24f else 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.60f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.dp else 0.6.dp,
                                        color = if (isSelected) primaryColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Text(
                                        text = chipText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = bilingualFontFamily(chipText, OutfitFontFamily),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. First-Month & Yearly Breakdown Insight Card
            if (emiResult != null) {
                item(key = "emi_breakdown_card") {
                    TranslucentCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .testTag("emi_breakdown_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val title = if (isBn) "কিস্তি বিশ্লেষণ" else "Installment Breakdown"
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = bilingualFontFamily(title, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            EmiSummaryRow(
                                label = if (isBn) "১ম মাসের আসল পরিশোধ" else "Month 1 principal share",
                                value = CurrencyFormatter.format(emiResult.firstMonthPrincipal, currencySymbol, language = language),
                                valueColor = incomeColor
                            )
                            EmiSummaryRow(
                                label = if (isBn) "১ম মাসের সুদ" else "Month 1 interest share",
                                value = CurrencyFormatter.format(emiResult.firstMonthInterest, currencySymbol, language = language),
                                valueColor = if (emiResult.firstMonthInterest > 0.0) expenseColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                            EmiSummaryRow(
                                label = if (isBn) "বার্ষিক কিস্তি ব্যয় (১২ মাস)" else "Annualized EMI outlay",
                                value = CurrencyFormatter.format(
                                    emiResult.monthlyEmi * emiResult.totalMonths.coerceAtMost(12),
                                    currencySymbol,
                                    language = language
                                ),
                                valueColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item(key = "emi_bottom_spacer") {
                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        // Fixed frosted header
        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "emi_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        onClick = handleSmartBack,
                        shape = CircleShape,
                        color = BentoCardDefaults.containerColor(isDark),
                        border = BentoCardDefaults.borderStroke(isDark),
                        shadowElevation = BentoCardDefaults.DefaultElevation,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("emi_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (isBn) "পেছনে যান" else "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column {
                        val headerTitle = AppStrings.t("emi_calculator", language)
                        val headerSub = if (isBn) "মাসিক কিস্তি ও সুদের হিসাব" else "Monthly installment & interest"
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = bilingualFontFamily(headerTitle, OutfitFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 18.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = headerSub,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = bilingualFontFamily(headerSub, OutfitFontFamily),
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                fontSize = 11.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (hasCustomInputs) {
                    Surface(
                        onClick = {
                            activeCalcField = null
                            principalExpr = ""
                            rateExpr = ""
                            tenureExpr = "12"
                            tenureUnit = EmiTenureUnit.MONTHS
                        },
                        shape = CircleShape,
                        color = BentoCardDefaults.containerColor(isDark),
                        border = BentoCardDefaults.borderStroke(isDark),
                        shadowElevation = BentoCardDefaults.DefaultElevation,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("emi_reset_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = if (isBn) "রিসেট করুন" else "Reset",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // In-App Calculator Overlay with Dim Scrim
        PlanToolCalculatorOverlay(
            visible = activeCalcField != null,
            fieldLabel = activeCalcFieldLabel.orEmpty(),
            expression = activeCalcField?.let(::getFieldExpression).orEmpty(),
            currencySymbol = activeCalcSymbol,
            language = language,
            onExpressionChange = { nextExpr ->
                activeCalcField?.let { setFieldExpression(it, nextExpr) }
            },
            onDone = { evaluated ->
                activeCalcField?.let { field ->
                    val clamped = when (field) {
                        EmiCalcField.ANNUAL_RATE -> evaluated.coerceIn(0.0, 100.0)
                        EmiCalcField.TENURE -> {
                            val maxVal = if (tenureUnit == EmiTenureUnit.YEARS) 50.0 else 600.0
                            evaluated.coerceIn(0.0, maxVal)
                        }
                        EmiCalcField.PRINCIPAL -> evaluated.coerceAtLeast(0.0)
                    }
                    setFieldExpression(field, formatPlannerNumericInput(clamped))
                }
                activeCalcField = null
            },
            onDismiss = { commitAndCloseCalculator() }
        )
    }
}

@Composable
private fun EmiSummaryRow(
    label: String,
    value: String,
    valueColor: Color,
    emphasize: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                fontWeight = if (emphasize) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (emphasize) 0.90f else 0.65f)
            ),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = bilingualFontFamily(value, OutfitFontFamily),
                fontWeight = if (emphasize) FontWeight.Bold else FontWeight.SemiBold,
                color = valueColor,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
internal fun PlanToolCustomValueField(
    label: String,
    subtitle: String? = null,
    displayText: String,
    hasValue: Boolean,
    isActive: Boolean,
    language: AppLanguage,
    onClick: () -> Unit,
    testTag: String,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isBn = language == AppLanguage.BANGLA

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) {
            accentColor.copy(alpha = if (isDark) 0.14f else 0.07f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.34f else 0.48f)
        },
        border = BorderStroke(
            width = if (isActive) 1.4.dp else 0.8.dp,
            color = if (isActive) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(subtitle, OutfitFontFamily),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                            lineHeight = 14.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = bilingualFontFamily(displayText, OutfitFontFamily),
                        fontWeight = if (hasValue) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isActive -> accentColor
                            hasValue -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
                        },
                        textAlign = TextAlign.End,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Default.Calculate,
                    contentDescription = if (isBn) "ক্যালকুলেটর খুলুন" else "Open calculator",
                    tint = if (isActive) accentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
internal fun PlanToolAmountField(
    label: String,
    subtitle: String? = null,
    expression: String,
    evaluatedValue: Double,
    currencySymbol: String,
    language: AppLanguage,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String,
    placeholder: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val isBn = language == AppLanguage.BANGLA
    val displayText = when {
        isActive && expression.isNotBlank() -> "$currencySymbol${formatCalculatorDisplayExpression(expression, language)}"
        evaluatedValue > 0.0 -> CurrencyFormatter.format(evaluatedValue, currencySymbol, language = language)
        else -> placeholder ?: (if (isBn) "${currencySymbol}০" else "${currencySymbol}0")
    }
    val hasValue = evaluatedValue > 0.0 || (isActive && expression.isNotBlank())

    PlanToolCustomValueField(
        label = label,
        subtitle = subtitle,
        displayText = displayText,
        hasValue = hasValue,
        isActive = isActive,
        language = language,
        onClick = onClick,
        testTag = testTag,
        accentColor = accentColor
    )
}

@Composable
internal fun PlanToolCalculatorOverlay(
    visible: Boolean,
    fieldLabel: String,
    expression: String,
    currencySymbol: String,
    language: AppLanguage,
    onExpressionChange: (String) -> Unit,
    onDone: (Double) -> Unit,
    onDismiss: () -> Unit,
    alignTop: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val scrimTargetColor = when {
        !visible -> Color.Transparent
        alignTop -> if (isDark) Color.Black.copy(alpha = 0.42f) else Color.Black.copy(alpha = 0.24f)
        isDark -> Color.Black.copy(alpha = 0.60f)
        else -> Color.Black.copy(alpha = 0.40f)
    }
    val animatedScrimColor by animateColorAsState(
        targetValue = scrimTargetColor,
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "plan_tool_calc_scrim"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(12f)
    ) {
        if (visible || animatedScrimColor.alpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .background(animatedScrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (visible) onDismiss()
                    }
                    .testTag("plan_tool_calculator_scrim")
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(
                initialOffsetY = { if (alignTop) -it else it },
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(durationMillis = 160)),
            exit = slideOutVertically(
                targetOffsetY = { if (alignTop) -it else it },
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(durationMillis = 140)),
            modifier = Modifier
                .align(if (alignTop) Alignment.TopCenter else Alignment.BottomCenter)
                .fillMaxWidth()
                .then(
                    if (alignTop) {
                        Modifier
                            .statusBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    } else {
                        Modifier
                    }
                )
                .zIndex(2f)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (fieldLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) Color(0xFF1E293B) else Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = fieldLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = bilingualFontFamily(fieldLabel, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                CalculatorKeypad(
                    expression = expression,
                    onExpressionChange = onExpressionChange,
                    onDone = onDone,
                    onDismiss = onDismiss,
                    language = language,
                    currencySymbol = currencySymbol,
                    shape = if (alignTop) {
                        RoundedCornerShape(26.dp)
                    } else {
                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    },
                    applyNavigationBarsPadding = !alignTop,
                    compactMode = alignTop
                )
            }
        }
    }
}

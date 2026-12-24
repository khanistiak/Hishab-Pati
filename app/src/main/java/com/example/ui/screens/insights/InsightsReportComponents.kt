package com.example.ui.screens.insights

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.TransactionType
import com.example.ui.ActivityFilterType
import com.example.ui.InsightsPeriod
import com.example.ui.components.AppSpacing
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.TranslucentCard
import com.example.ui.components.getIconForName
import com.example.ui.components.pill3DActive
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.components.segmentedTrackBackground
import com.example.ui.components.segmentedTrackBorder
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticExpenseButtonColor
import com.example.ui.theme.semanticExpenseButtonGradient
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticExpenseEndColor
import com.example.ui.theme.semanticExpenseHorizontalGradient
import com.example.ui.theme.semanticIncomeButtonColor
import com.example.ui.theme.semanticIncomeButtonGradient
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.theme.semanticIncomeEndColor
import com.example.ui.util.CurrencyFormatter
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt

import androidx.compose.ui.graphics.lerp

@Composable
private fun rememberInsightsThemeGradient(): Brush {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    return remember(primary, secondary) {
        Brush.linearGradient(colors = listOf(primary, secondary))
    }
}

@Composable
private fun rememberInsightsAccentTint(isDark: Boolean): Color {
    val primary = MaterialTheme.colorScheme.primary
    return remember(primary, isDark) {
        if (isDark) lerp(primary, Color.White, 0.32f) else primary
    }
}

private data class DonutSliceArc(
    val startAngle: Float,
    val sweepAngle: Float,
    val color: Color,
    val strokeWidth: Float,
    val isSelected: Boolean
)

/**
 * 1. Period Controls: Dynamic Theme Gradient active chips + Frosted Glass date capsule (< Month >).
 * Highlights a quick-filter chip ONLY when it accurately matches the active calendar range.
 */
@Composable
fun ReportPeriodControls(
    selectedPeriod: InsightsPeriod,
    periodOffset: Int,
    dateRange: InsightsDateRange,
    language: AppLanguage,
    onPeriodSelected: (InsightsPeriod) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val themePrimary = MaterialTheme.colorScheme.primary
    val themeGradient = rememberInsightsThemeGradient()
    val themeAccentTint = rememberInsightsAccentTint(isDark)

    val displayedPeriods = listOf(
        InsightsPeriod.DAILY,
        InsightsPeriod.THIS_WEEK,
        InsightsPeriod.THIS_MONTH,
        InsightsPeriod.LAST_MONTH,
        InsightsPeriod.THREE_MONTHS,
        InsightsPeriod.SIX_MONTHS,
        InsightsPeriod.THIS_YEAR,
        InsightsPeriod.LAST_YEAR
    )

    // Determine whether the user has stepped away from a quick preset into a custom navigated period
    val isCustomNavigatedPeriod = selectedPeriod == InsightsPeriod.CUSTOM ||
        (
            periodOffset != 0 &&
                !(selectedPeriod == InsightsPeriod.THIS_MONTH && periodOffset == -1) &&
                !(selectedPeriod == InsightsPeriod.THIS_YEAR && periodOffset == -1)
            )

    val themeOption = com.example.ui.theme.LocalThemeColorOption.current
    val isRoyalIndigo = themeOption == com.example.data.model.ThemeColorOption.ROYAL_INDIGO ||
        themeOption == com.example.data.model.ThemeColorOption.INDIGO_NIGHT
    val glassFill = if (isDark) {
        val base = if (isRoyalIndigo) Color(0xFF1E293B) else androidx.compose.ui.graphics.lerp(Color(0xFF1E293B), themePrimary, 0.08f)
        base.copy(alpha = 0.62f)
    } else {
        val base = if (isRoyalIndigo) Color.White else androidx.compose.ui.graphics.lerp(Color.White, themePrimary, 0.04f)
        base.copy(alpha = 0.68f)
    }
    val glassBorder = if (isDark) {
        if (isRoyalIndigo) Color.White.copy(alpha = 0.14f) else themePrimary.copy(alpha = 0.24f)
    } else {
        if (isRoyalIndigo) Color.White.copy(alpha = 0.82f) else themePrimary.copy(alpha = 0.18f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("report_period_controls")
    ) {
        // Horizontally scrollable period filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = AppSpacing.screenHorizontal, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.progressGap)
        ) {
            items(displayedPeriods) { p ->
                val isSelected = when (p) {
                    InsightsPeriod.LAST_MONTH ->
                        (selectedPeriod == InsightsPeriod.LAST_MONTH && periodOffset == 0) ||
                            (selectedPeriod == InsightsPeriod.THIS_MONTH && periodOffset == -1)
                    InsightsPeriod.THIS_MONTH ->
                        selectedPeriod == InsightsPeriod.THIS_MONTH && periodOffset == 0
                    InsightsPeriod.LAST_YEAR ->
                        (selectedPeriod == InsightsPeriod.LAST_YEAR && periodOffset == 0) ||
                            (selectedPeriod == InsightsPeriod.THIS_YEAR && periodOffset == -1)
                    InsightsPeriod.THIS_YEAR ->
                        selectedPeriod == InsightsPeriod.THIS_YEAR && periodOffset == 0
                    else ->
                        selectedPeriod == p && periodOffset == 0
                }
                val chipLabel = if (language == AppLanguage.BANGLA) p.bnLabel else p.label
                val chipShape = CircleShape

                Box(
                    modifier = Modifier
                        .then(
                            if (isSelected) {
                                Modifier.shadow(
                                    elevation = 6.dp,
                                    shape = chipShape,
                                    ambientColor = themePrimary.copy(alpha = 0.28f),
                                    spotColor = themePrimary.copy(alpha = 0.42f)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clip(chipShape)
                        .then(
                            if (isSelected) {
                                Modifier.background(themeGradient, chipShape)
                            } else {
                                Modifier
                                    .background(glassFill, chipShape)
                                    .border(1.dp, glassBorder, chipShape)
                            }
                        )
                        .clickable { onPeriodSelected(p) }
                        .padding(horizontal = 15.dp, vertical = 8.dp)
                        .testTag("period_chip_${p.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = chipLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Floating Frosted Glass Date Selector (< November 2026 >)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.screenHorizontal, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(glassFill, CircleShape)
                    .border(1.dp, glassBorder, CircleShape)
                    .clickable(onClick = onPreviousPeriod)
                    .testTag("period_prev_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous Period",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }

            val dateBorderColor = if (isCustomNavigatedPeriod) {
                themePrimary.copy(alpha = if (isDark) 0.55f else 0.45f)
            } else {
                glassBorder
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(glassFill, CircleShape)
                    .border(1.dp, dateBorderColor, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 7.dp)
                    .testTag("period_date_capsule")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = themeAccentTint,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (language == AppLanguage.BANGLA) dateRange.formattedDisplayBn else dateRange.formattedDisplay,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            val canGoForward = (
                periodOffset < 0 ||
                    selectedPeriod == InsightsPeriod.LAST_MONTH ||
                    selectedPeriod == InsightsPeriod.LAST_YEAR
                ) && selectedPeriod != InsightsPeriod.CUSTOM
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (canGoForward) glassFill else glassFill.copy(alpha = 0.35f),
                        CircleShape
                    )
                    .border(1.dp, glassBorder, CircleShape)
                    .clickable(enabled = canGoForward, onClick = onNextPeriod)
                    .testTag("period_next_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next Period",
                    tint = if (canGoForward) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * 2. Financial Overview Card: 20.dp Bento with subtle glass rim, vertical hairline dividers,
 * FontWeight.ExtraBold tabular figures, and compact period comparison badge.
 */
@Composable
fun FinancialOverviewCard(
    transactions: List<TransactionEntity>,
    dateRange: InsightsDateRange,
    currencySymbol: String,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val comparison = remember(transactions, dateRange) {
        InsightsCalculator.calculatePeriodComparison(transactions, dateRange)
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isBn = language == AppLanguage.BANGLA
    val incomeColor = semanticIncomeColor(isDark)
    val expenseColor = semanticExpenseColor(isDark)
    val hairlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f)

    // Summary comparison badge prioritizing net cash flow delta (fallback to expense delta)
    val headlineDelta: Pair<Double, Boolean>? = when {
        abs(comparison.previousNet) > 0.0 -> comparison.netChangePct to (comparison.netChangePct >= 0)
        comparison.previousExpense > 0.0 -> comparison.expenseChangePct to (comparison.expenseChangePct <= 0)
        else -> null
    }

    TranslucentCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .testTag("financial_overview_card"),
        cornerRadius = BentoCardDefaults.CornerRadius
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBn) "আর্থিক সারসংক্ষেপ" else "Financial Overview",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )

                if (headlineDelta != null) {
                    val (pctVal, isFavorable) = headlineDelta
                    val badgeColor = if (isFavorable) incomeColor else expenseColor
                    val sign = if (pctVal > 0) "+" else if (pctVal < 0) "-" else ""
                    val roundedPct = abs(pctVal).roundToInt()
                    val localizedPct = if (isBn) {
                        CurrencyFormatter.convertToBanglaDigits(roundedPct.toString())
                    } else {
                        roundedPct.toString()
                    }
                    val badgeLabel = if (isBn) {
                        "$sign$localizedPct% পূর্বের তুলনায়"
                    } else {
                        "$sign$localizedPct% vs prev"
                    }
                    Surface(
                        shape = CircleShape,
                        color = badgeColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                        border = BorderStroke(0.75.dp, badgeColor.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                                fontSize = 10.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OverviewMetricColumn(
                    title = if (isBn) "মোট আয়" else "Income",
                    amount = comparison.currentIncome,
                    color = incomeColor,
                    icon = Icons.Default.TrendingUp,
                    changePct = if (comparison.previousIncome > 0) comparison.incomeChangePct else null,
                    isExpenseMetric = false,
                    currencySymbol = currencySymbol,
                    language = language,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .width(1.dp)
                        .height(44.dp)
                        .background(hairlineColor)
                )

                OverviewMetricColumn(
                    title = if (isBn) "মোট ব্যয়" else "Expenses",
                    amount = comparison.currentExpense,
                    color = expenseColor,
                    icon = Icons.Default.TrendingDown,
                    changePct = if (comparison.previousExpense > 0) comparison.expenseChangePct else null,
                    isExpenseMetric = true,
                    currencySymbol = currencySymbol,
                    language = language,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .width(1.dp)
                        .height(44.dp)
                        .background(hairlineColor)
                )

                val netColor = if (comparison.currentNet >= 0) incomeColor else expenseColor
                OverviewMetricColumn(
                    title = if (isBn) "নিট ফ্লো" else "Net Flow",
                    amount = comparison.currentNet,
                    color = netColor,
                    icon = Icons.Default.AccountBalanceWallet,
                    changePct = if (abs(comparison.previousNet) > 0) comparison.netChangePct else null,
                    isExpenseMetric = false,
                    showSign = true,
                    currencySymbol = currencySymbol,
                    language = language,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun OverviewMetricColumn(
    title: String,
    amount: Double,
    color: Color,
    icon: ImageVector,
    changePct: Double?,
    isExpenseMetric: Boolean,
    currencySymbol: String,
    language: AppLanguage,
    showSign: Boolean = false,
    modifier: Modifier = Modifier
) {
    val formatted = CurrencyFormatter.format(amount, currencySymbol, showSign = showSign, language = language)
    var fontSizeSp by remember(formatted) { mutableFloatStateOf(15.5f) }
    val isBn = language == AppLanguage.BANGLA

    Column(
        modifier = modifier.padding(vertical = 2.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = formatted,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp + 3f).sp,
                color = color,
                letterSpacing = (-0.3).sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                if (result.didOverflowWidth && fontSizeSp > 11.5f) {
                    fontSizeSp = (fontSizeSp - 0.5f).coerceAtLeast(11.5f)
                }
            }
        )

        Spacer(modifier = Modifier.height(3.dp))

        if (changePct != null) {
            val isDarkMetric = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val isFavorable = if (isExpenseMetric) changePct <= 0 else changePct >= 0
            val deltaColor = if (isFavorable) semanticIncomeColor(isDarkMetric) else semanticExpenseColor(isDarkMetric)
            val signStr = if (changePct > 0) "+" else if (changePct < 0) "-" else ""
            val rounded = abs(changePct).roundToInt()
            val numStr = if (isBn) CurrencyFormatter.convertToBanglaDigits(rounded.toString()) else rounded.toString()
            Text(
                text = if (isBn) "$signStr$numStr% পূর্বে" else "$signStr$numStr% vs prev",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = deltaColor,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Text(
                text = "—",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f)
                )
            )
        }
    }
}

/**
 * 3. Budget Status: Shown only if applicable budgets exist for the period.
 * Clearly displays a micro-subtitle ("Tracked budget categories only") when tracking specific category budgets
 * so the user immediately sees why budgeted spend differs from total expenses (e.g., Debt Repayment).
 */
@Composable
fun BudgetStatusCard(
    budgets: List<BudgetEntity>,
    transactions: List<TransactionEntity>,
    period: InsightsPeriod = InsightsPeriod.THIS_MONTH,
    dateRange: InsightsDateRange,
    currencySymbol: String,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    if (period == InsightsPeriod.DAILY || period == InsightsPeriod.THIS_WEEK) {
        return
    }

    val monthYearKeys = remember(dateRange) {
        val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val keys = linkedSetOf<String>()
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = dateRange.startMillis
        cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        while (cal.timeInMillis <= dateRange.endMillis && keys.size < 24) {
            keys.add(fmt.format(cal.time))
            cal.add(java.util.Calendar.MONTH, 1)
        }
        if (keys.isEmpty()) {
            cal.timeInMillis = dateRange.startMillis
            keys.add(fmt.format(cal.time))
        }
        keys.toList()
    }

    val primaryMonthYearStr = remember(monthYearKeys) {
        monthYearKeys.lastOrNull() ?: ""
    }

    val applicableBudgets = remember(budgets, primaryMonthYearStr) {
        FinancialIntegrityValidator.resolveBudgetsForMonth(budgets, primaryMonthYearStr)
    }

    if (applicableBudgets.isEmpty()) {
        return
    }

    val overallBudget = remember(applicableBudgets) {
        applicableBudgets.find { it.isOverall }
    }

    val (budgetLimit, amountSpent) = remember(budgets, applicableBudgets, overallBudget, transactions, dateRange, monthYearKeys) {
        val limit = monthYearKeys.sumOf { mKey ->
            val mBudgets = FinancialIntegrityValidator.resolveBudgetsForMonth(budgets, mKey)
            FinancialIntegrityValidator.computeTotalMonthlyBudget(mBudgets, mKey)
        }

        val periodExpenses = transactions.filter {
            FinancialIntegrityValidator.isEligibleExpense(it) &&
                it.timestamp in dateRange.startMillis..dateRange.endMillis
        }

        val spent = if (overallBudget != null) {
            periodExpenses.sumOf { it.amount }
        } else {
            val categoryBudgets = applicableBudgets.filter { !it.isOverall }
            periodExpenses.filter { tx ->
                categoryBudgets.any { budget ->
                    FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, budget)
                }
            }.sumOf { it.amount }
        }

        Pair(limit, spent)
    }

    if (budgetLimit <= 0) return

    val remaining = (budgetLimit - amountSpent).coerceAtLeast(0.0)
    val percentageUsed = ((amountSpent / budgetLimit) * 100).toFloat()
    val targetProgress = (amountSpent / budgetLimit).toFloat().coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "budget_status_progress"
    )
    val isOverBudget = amountSpent > budgetLimit

    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val expenseColor = semanticExpenseColor(isDark)
    val incomeColor = semanticIncomeColor(isDark)

    val progressColor = when {
        isOverBudget -> expenseColor
        percentageUsed > 80f -> Color(0xFFF59E0B)
        else -> expenseColor
    }
    val progressBrush = when {
        isOverBudget -> semanticExpenseHorizontalGradient(isDark)
        percentageUsed > 80f -> Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFFBBF24)))
        else -> semanticExpenseHorizontalGradient(isDark)
    }

    val pctStr = if (isBn) {
        "${CurrencyFormatter.convertToBanglaDigits(percentageUsed.roundToInt().toString())}% ব্যবহৃত"
    } else {
        "${percentageUsed.roundToInt()}% used"
    }

    TranslucentCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .testTag("budget_status_card"),
        cornerRadius = BentoCardDefaults.CornerRadius
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "বাজেট অগ্রগতি" else "Budget Status",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (overallBudget == null) {
                            if (isBn) "শুধুমাত্র বাজেটভুক্ত খাতসমূহ" else "Tracked budget categories only"
                        } else {
                            if (isBn) "মাসিক সকল ব্যয় অন্তর্ভুক্ত" else "All monthly expenses tracked"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.testTag("budget_status_scope_subtitle")
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = progressColor.copy(alpha = if (isDark) 0.20f else 0.13f)
                ) {
                    Text(
                        text = if (isOverBudget) {
                            if (isBn) "সীমা অতিক্রান্ত" else "Over Budget"
                        } else {
                            pctStr
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = progressColor,
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (isBn) "মোট বাজেট" else "Budget",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                        )
                    )
                    Text(
                        text = CurrencyFormatter.format(budgetLimit, currencySymbol, language = language),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isBn) "ব্যয় হয়েছে" else "Spent",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                        )
                    )
                    Text(
                        text = CurrencyFormatter.format(amountSpent, currencySymbol, language = language),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = expenseColor,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isBn) "অবশিষ্ট" else "Remaining",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                        )
                    )
                    Text(
                        text = CurrencyFormatter.format(remaining, currencySymbol, language = language),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isOverBudget) expenseColor else incomeColor,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(4.5.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = animatedProgress)
                        .height(9.dp)
                        .clip(RoundedCornerShape(4.5.dp))
                        .background(progressBrush)
                )
            }
        }
    }
}

/**
 * 4. Spending Trend: Smooth cubic-bezier curve in Royal Indigo-to-Electric Violet gradient stroke (2.5.dp)
 * with soft vertical area fill, interactive touch/drag scrubber tooltip ("09/11 • ৳18,000"),
 * and Daily Average / Peak Spending metrics.
 */
@Composable
fun SpendingTrendCard(
    transactions: List<TransactionEntity>,
    period: InsightsPeriod,
    dateRange: InsightsDateRange,
    currencySymbol: String,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val summary = remember(transactions, period, dateRange) {
        InsightsCalculator.calculateSpendingTrend(transactions, period, dateRange)
    }

    val points = summary.points
    val defaultIndex = remember(points) {
        if (points.isEmpty()) null
        else {
            val peakIdx = points.indices.maxByOrNull { points[it].amount }
            if (peakIdx != null && points[peakIdx].amount > 0) peakIdx else points.lastIndex
        }
    }

    var selectedIndex by remember(summary) {
        mutableStateOf(defaultIndex)
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isBn = language == AppLanguage.BANGLA
    val maxAmount = points.maxOfOrNull { it.amount }?.coerceAtLeast(1.0) ?: 1.0
    val themePrimary = MaterialTheme.colorScheme.primary
    val expenseColor = semanticExpenseColor(isDark)
    val expenseEndColor = semanticExpenseEndColor(isDark)
    val expensePillBrush = semanticExpenseButtonGradient(isDark)

    TranslucentCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .testTag("spending_trend_card"),
        cornerRadius = BentoCardDefaults.CornerRadius
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "ব্যয় প্রবণতা" else "Spending Trend",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = if (isBn) "খরচ দেখতে চার্টে ট্যাপ বা স্লাইড করুন" else "Tap or scrub along the curve to inspect",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                            fontSize = 11.sp
                        )
                    )
                }

                // Active scrubber tooltip pill ("09/11 • ৳18,000")
                val activePoint = selectedIndex?.let { points.getOrNull(it) }
                if (activePoint != null && summary.totalExpense > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(expensePillBrush, CircleShape)
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                            .testTag("spending_trend_tooltip")
                    ) {
                        Text(
                            text = "${activePoint.label} • ${CurrencyFormatter.format(activePoint.amount, currencySymbol, language = language)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = expenseColor.copy(alpha = 0.14f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = null,
                            tint = expenseColor,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Daily Average & Peak Spending Tiles
            val trendThemeOption = com.example.ui.theme.LocalThemeColorOption.current
            val trendIsRoyalIndigo = trendThemeOption == com.example.data.model.ThemeColorOption.ROYAL_INDIGO ||
                trendThemeOption == com.example.data.model.ThemeColorOption.INDIGO_NIGHT
            val metricTileBg = if (isDark) {
                val base = if (trendIsRoyalIndigo) Color(0xFF1E293B) else androidx.compose.ui.graphics.lerp(Color(0xFF1E293B), themePrimary, 0.07f)
                base.copy(alpha = 0.54f)
            } else {
                val base = if (trendIsRoyalIndigo) Color.White else androidx.compose.ui.graphics.lerp(Color.White, themePrimary, 0.03f)
                base.copy(alpha = 0.60f)
            }
            val metricTileBorder = if (isDark) {
                if (trendIsRoyalIndigo) Color.White.copy(alpha = 0.08f) else themePrimary.copy(alpha = 0.18f)
            } else {
                if (trendIsRoyalIndigo) Color.White.copy(alpha = 0.80f) else themePrimary.copy(alpha = 0.14f)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(13.dp))
                        .background(metricTileBg)
                        .border(1.dp, metricTileBorder, RoundedCornerShape(13.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = if (isBn) "দৈনিক গড়" else "Daily Average",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = CurrencyFormatter.format(summary.averageDailySpending, currencySymbol, language = language),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(13.dp))
                        .background(metricTileBg)
                        .border(1.dp, metricTileBorder, RoundedCornerShape(13.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = if (isBn) "সর্বোচ্চ ব্যয়" else "Peak Spending",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (summary.highestDayAmount > 0) {
                            "${summary.highestDayLabel} • ${CurrencyFormatter.format(summary.highestDayAmount, currencySymbol, language = language)}"
                        } else "—",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = expenseColor,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (points.size < 2 || summary.totalExpense <= 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isBn) "এই সময়ের মধ্যে ব্যয়ের পর্যাপ্ত তথ্য নেই" else "No spending recorded for this period",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    )
                }
            } else {
                val guideLineColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF94A3B8).copy(alpha = 0.22f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(138.dp)
                        .pointerInput(points) {
                            detectTapGestures { tapOffset ->
                                val stepX = size.width.toFloat() / (points.size - 1).coerceAtLeast(1)
                                val index = ((tapOffset.x + stepX / 2f) / stepX).toInt()
                                selectedIndex = index.coerceIn(0, points.lastIndex)
                            }
                        }
                        .pointerInput(points) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val stepX = size.width.toFloat() / (points.size - 1).coerceAtLeast(1)
                                val index = ((change.position.x + stepX / 2f) / stepX).toInt()
                                selectedIndex = index.coerceIn(0, points.lastIndex)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height
                        val topPad = 14.dp.toPx()
                        val bottomPad = 10.dp.toPx()
                        val availableH = (height - bottomPad).coerceAtLeast(24f)
                        val plotH = (availableH - topPad).coerceAtLeast(16f)
                        val stepX = width / (points.size - 1).coerceAtLeast(1)

                        // Subtle horizontal reference grid lines
                        for (g in 0..2) {
                            val gy = topPad + (plotH * g / 2f)
                            drawLine(
                                color = guideLineColor,
                                start = Offset(0f, gy),
                                end = Offset(width, gy),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val path = Path()
                        val fillPath = Path()

                        points.forEachIndexed { i, p ->
                            val x = i * stepX
                            val y = availableH - ((p.amount / maxAmount).toFloat() * plotH)

                            if (i == 0) {
                                path.moveTo(x, y)
                                fillPath.moveTo(x, availableH)
                                fillPath.lineTo(x, y)
                            } else {
                                val prevX = (i - 1) * stepX
                                val prevY = availableH - ((points[i - 1].amount / maxAmount).toFloat() * plotH)
                                val cx = (prevX + x) / 2f
                                path.cubicTo(cx, prevY, cx, y, x, y)
                                fillPath.cubicTo(cx, prevY, cx, y, x, y)
                            }

                            if (i == points.lastIndex) {
                                fillPath.lineTo(x, availableH)
                                fillPath.close()
                            }
                        }

                        // Soft vertical semantic expense area fill
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    expenseColor.copy(alpha = if (isDark) 0.30f else 0.24f),
                                    expenseEndColor.copy(alpha = if (isDark) 0.10f else 0.07f),
                                    Color.Transparent
                                ),
                                startY = topPad,
                                endY = availableH
                            )
                        )

                        // Smooth 2.5.dp semantic Expense Red gradient curve
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(
                                colors = listOf(expenseColor, expenseEndColor)
                            ),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Active touch scrubber indicator
                        selectedIndex?.let { selIdx ->
                            if (selIdx in points.indices) {
                                val pt = points[selIdx]
                                val ptX = selIdx * stepX
                                val ptY = availableH - ((pt.amount / maxAmount).toFloat() * plotH)

                                drawLine(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            expenseEndColor.copy(alpha = 0.55f),
                                            expenseColor.copy(alpha = 0.12f)
                                        ),
                                        startY = ptY,
                                        endY = availableH
                                    ),
                                    start = Offset(ptX, ptY),
                                    end = Offset(ptX, availableH),
                                    strokeWidth = 1.5.dp.toPx()
                                )

                                drawCircle(
                                    color = expenseEndColor.copy(alpha = 0.26f),
                                    radius = 8.5.dp.toPx(),
                                    center = Offset(ptX, ptY)
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 5.dp.toPx(),
                                    center = Offset(ptX, ptY)
                                )
                                drawCircle(
                                    color = expenseColor,
                                    radius = 3.2.dp.toPx(),
                                    center = Offset(ptX, ptY)
                                )
                            }
                        }
                    }
                }

                // Bottom axis labels
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val firstLabel = points.firstOrNull()?.label ?: ""
                    val midLabel = points.getOrNull(points.size / 2)?.label ?: ""
                    val lastLabel = points.lastOrNull()?.label ?: ""

                    Text(
                        text = firstLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            fontFeatureSettings = "tnum"
                        )
                    )
                    if (points.size > 2) {
                        Text(
                            text = midLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    Text(
                        text = lastLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }
    }
}

/**
 * 5. Category Breakdown (Expend-style Interactive Category-Wise Donut & Subcategory Breakdown):
 * - Top `↓ Expense` / `↑ Income` segmented pill toggle to switch cleanly between expense & income breakdowns
 * - Interactive Segmented Donut Ring (22.dp stroke, rounded caps) with direct slice tap hit-testing
 *   (tapping a slice dims unselected slices to alpha = 0.25f and updates center hub to Category Name • Share % + Amount)
 * - Horizontal scrollable category icon strip (`All Categories` + category icons) synced with the Donut
 * - Smoothly expanding Subcategory Breakdown list directly below the Donut when a category is selected
 * - Sleek `Open Filtered Report →` button opening FilteredReportsScreen with active type, date range, and category
 * - Clean category rows (no #1/#2/#3 rank numbers) tapping directly into FilteredReportsScreen
 */
@Composable
fun CategorySpendingCard(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    dateRange: InsightsDateRange,
    selectedCategory: String?,
    onSelectCategory: (String?) -> Unit,
    onViewTransactions: (
        category: String?,
        dateRange: Pair<Long, Long>?,
        dateRangeLabel: String?,
        filterType: ActivityFilterType
    ) -> Unit,
    currencySymbol: String,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    enableSubcategories: Boolean = true
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isBn = language == AppLanguage.BANGLA

    var activeType by remember { mutableStateOf(TransactionType.EXPENSE) }

    val activeFilterType = if (activeType == TransactionType.INCOME) {
        ActivityFilterType.INCOME
    } else {
        ActivityFilterType.EXPENSES
    }

    // Compute category breakdown for either Expense or Income (strictly excluding transfers)
    val categoryItems = remember(transactions, dateRange, categories, activeType) {
        if (activeType == TransactionType.EXPENSE) {
            InsightsCalculator.calculateCategoryExpenses(transactions, dateRange, categories)
        } else {
            val incomes = transactions.filter {
                !InsightsCalculator.isTransfer(it) &&
                    it.type == TransactionType.INCOME &&
                    it.timestamp in dateRange.startMillis..dateRange.endMillis
            }
            val total = incomes.sumOf { it.amount }
            if (total <= 0.0) {
                emptyList()
            } else {
                val incomePalette = listOf(
                    Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFF3B82F6),
                    Color(0xFF6366F1), Color(0xFF8B5CF6), Color(0xFFF59E0B),
                    Color(0xFF14B8A6), Color(0xFFEC4899), Color(0xFF0EA5E9),
                    Color(0xFFF97316), Color(0xFF84CC16), Color(0xFFD946EF),
                    Color(0xFFEAB308), Color(0xFFF43F5E)
                )
                incomes
                    .groupBy { it.category.ifBlank { "Income" } }
                    .entries
                    .sortedByDescending { entry -> entry.value.sumOf { it.amount } }
                    .mapIndexed { idx, (catName, txs) ->
                        val sum = txs.sumOf { it.amount }
                        val catEntity = categories.find { it.name.equals(catName, ignoreCase = true) }
                        val parsedColor = catEntity?.colorHex?.let { hex ->
                            try {
                                Color(android.graphics.Color.parseColor(hex))
                            } catch (_: Exception) {
                                null
                            }
                        } ?: incomePalette[idx % incomePalette.size]
                        CategoryExpenseItem(
                            categoryName = catName,
                            amount = sum,
                            percentage = ((sum / total) * 100.0).toFloat(),
                            count = txs.size,
                            color = parsedColor
                        )
                    }
            }
        }
    }

    val totalAmount = remember(categoryItems) {
        categoryItems.sumOf { it.amount }
    }

    // Keep selected category valid for current list
    val activeSelectedItem = remember(categoryItems, selectedCategory) {
        selectedCategory?.let { sel ->
            categoryItems.find { it.categoryName.equals(sel, ignoreCase = true) }
        }
    }

    // Subcategory breakdown for the selected category (for both Expense and Income)
    val selectedSubcategories = remember(transactions, dateRange, activeType, activeSelectedItem, isBn) {
        val sel = activeSelectedItem ?: return@remember emptyList()
        val matching = transactions.filter { tx ->
            !InsightsCalculator.isTransfer(tx) &&
                tx.timestamp in dateRange.startMillis..dateRange.endMillis &&
                tx.category.equals(sel.categoryName, ignoreCase = true) &&
                if (activeType == TransactionType.EXPENSE) {
                    tx.type == TransactionType.EXPENSE
                } else {
                    tx.type == TransactionType.INCOME
                }
        }
        val catTotal = matching.sumOf { it.amount }
        if (catTotal <= 0.0) return@remember emptyList()

        val generalLabel = if (isBn) "সাধারণ" else "General"
        val subPalette = listOf(
            Color(0xFF4F46E5), Color(0xFF7C3AED), Color(0xFF06B6D4),
            Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEC4899)
        )
        matching
            .groupBy { it.subcategory.ifBlank { generalLabel } }
            .entries
            .sortedByDescending { entry -> entry.value.sumOf { it.amount } }
            .mapIndexed { idx, (subName, txs) ->
                val sum = txs.sumOf { it.amount }
                SubcategoryExpenseItem(
                    subcategoryName = subName,
                    amount = sum,
                    percentageOfCategory = ((sum / catTotal) * 100.0).toFloat(),
                    count = txs.size,
                    color = subPalette[idx % subPalette.size]
                )
            }
    }

    // Smooth continuous sweep animation for donut chart & category progress bars
    val sweepAnim = remember(dateRange, activeType, categoryItems.size, totalAmount) { Animatable(0f) }
    LaunchedEffect(dateRange, activeType, categoryItems.size, totalAmount) {
        sweepAnim.snapTo(0f)
        sweepAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 660, easing = FastOutSlowInEasing)
        )
    }
    val selectedStrokeBoost by animateFloatAsState(
        targetValue = if (activeSelectedItem != null) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "donut_selected_stroke_boost"
    )

    val centerDisplayAmount = activeSelectedItem?.amount ?: totalAmount
    val centerFormatted = CurrencyFormatter.format(centerDisplayAmount, currencySymbol, language = language)
    var centerTotalFontSizeSp by remember(centerFormatted) { mutableFloatStateOf(16.5f) }

    val openFilteredReport: (String?) -> Unit = { categoryName ->
        val datePair = Pair(dateRange.startMillis, dateRange.endMillis)
        val dateLabel = if (isBn) dateRange.formattedDisplayBn else dateRange.formattedDisplay
        onViewTransactions(categoryName, datePair, dateLabel, activeFilterType)
    }

    TranslucentCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .testTag("category_spending_card"),
        cornerRadius = BentoCardDefaults.CornerRadius
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                )
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.85f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
        ) {
            val expenseColor = semanticExpenseColor(isDark)
            val incomeColor = semanticIncomeColor(isDark)
            val modeColor = if (activeType == TransactionType.EXPENSE) expenseColor else incomeColor

            // Card Header + Category Count Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeType == TransactionType.EXPENSE) {
                            if (isBn) "খাতভিত্তিক ব্যয়" else "Spending by Category"
                        } else {
                            if (isBn) "খাতভিত্তিক আয়" else "Income by Category"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = if (isBn) "উপ-খাত ও রিপোর্ট দেখতে চার্ট বা খাতে ট্যাপ করুন" else "Tap a slice or category row to inspect subcategories",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                            fontSize = 11.sp
                        )
                    )
                }

                val countLabel = if (isBn) {
                    "${CurrencyFormatter.convertToBanglaDigits(categoryItems.size.toString())}টি খাত"
                } else {
                    if (categoryItems.size == 1) "1 category" else "${categoryItems.size} categories"
                }
                Surface(
                    shape = CircleShape,
                    color = modeColor.copy(alpha = if (isDark) 0.18f else 0.10f)
                ) {
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = modeColor,
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Top ↓ Expense / ↑ Income 3D Sliding Segmented Pill Toggle
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(segmentedTrackBackground(isDark), RoundedCornerShape(15.dp))
                    .border(1.dp, segmentedTrackBorder(isDark), RoundedCornerShape(15.dp))
                    .padding(4.dp)
                    .testTag("category_type_segmented_toggle")
            ) {
                val isExpenseSelected = activeType == TransactionType.EXPENSE
                val isIncomeSelected = activeType == TransactionType.INCOME
                val tabWidth = maxWidth / 2f
                val indicatorOffsetX by animateDpAsState(
                    targetValue = if (isIncomeSelected) tabWidth else 0.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "insights_category_type_pill_offset"
                )
                val activePillColor by animateColorAsState(
                    targetValue = if (isExpenseSelected) {
                        semanticExpenseButtonColor(isDark)
                    } else {
                        semanticIncomeButtonColor(isDark)
                    },
                    animationSpec = tween(durationMillis = 220),
                    label = "insights_category_type_pill_color"
                )
                val expLabel = if (isBn) "ব্যয়" else "Expense"
                val incLabel = if (isBn) "আয়" else "Income"
                val expContentColor by animateColorAsState(
                    targetValue = if (isExpenseSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    animationSpec = tween(durationMillis = 200),
                    label = "insights_exp_label_color"
                )
                val expIconColor by animateColorAsState(
                    targetValue = if (isExpenseSelected) Color.White else expenseColor,
                    animationSpec = tween(durationMillis = 200),
                    label = "insights_exp_icon_color"
                )
                val incContentColor by animateColorAsState(
                    targetValue = if (isIncomeSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    animationSpec = tween(durationMillis = 200),
                    label = "insights_inc_label_color"
                )
                val incIconColor by animateColorAsState(
                    targetValue = if (isIncomeSelected) Color.White else incomeColor,
                    animationSpec = tween(durationMillis = 200),
                    label = "insights_inc_icon_color"
                )

                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorOffsetX.roundToPx(), 0) }
                        .width(tabWidth)
                        .fillMaxHeight()
                        .pill3DActive(
                            baseColor = activePillColor,
                            cornerRadius = 11.dp,
                            isDark = isDark
                        )
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(11.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (activeType != TransactionType.EXPENSE) {
                                    activeType = TransactionType.EXPENSE
                                    onSelectCategory(null)
                                }
                            }
                            .testTag("category_toggle_expense"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = expIconColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = expLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = bilingualFontFamily(expLabel, OutfitFontFamily),
                                    fontWeight = if (isExpenseSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = expContentColor,
                                    fontSize = 12.5.sp
                                )
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(11.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (activeType != TransactionType.INCOME) {
                                    activeType = TransactionType.INCOME
                                    onSelectCategory(null)
                                }
                            }
                            .testTag("category_toggle_income"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = null,
                                tint = incIconColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = incLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = bilingualFontFamily(incLabel, OutfitFontFamily),
                                    fontWeight = if (isIncomeSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = incContentColor,
                                    fontSize = 12.5.sp
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (categoryItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (activeType == TransactionType.EXPENSE) {
                            if (isBn) "এই সময়ের মধ্যে কোনো ব্যয়ের তথ্য নেই" else "No expense records for this period"
                        } else {
                            if (isBn) "এই সময়ের মধ্যে কোনো আয়ের তথ্য নেই" else "No income records for this period"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    )
                }
            } else {
                // 1. Minimalist Premium Donut Chart (Top) — smooth arcs, subtle slice spacing, soft refined depth
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .pointerInput(categoryItems, activeSelectedItem) {
                                detectTapGestures { tapOffset ->
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val dx = tapOffset.x - cx
                                    val dy = tapOffset.y - cy
                                    val dist = hypot(dx, dy)
                                    val outerR = minOf(cx, cy)
                                    val innerR = outerR * 0.45f
                                    if (dist < innerR) {
                                        // Center tap clears selection
                                        onSelectCategory(null)
                                    } else if (dist <= outerR && categoryItems.isNotEmpty()) {
                                        var angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                                        // Convert so -90° (top 12 o'clock) maps to 0°..360° clockwise
                                        angleDeg = (angleDeg + 90f + 360f) % 360f
                                        val totalPct = categoryItems.sumOf { it.percentage.toDouble() }.toFloat().coerceAtLeast(1f)
                                        var cumulative = 0f
                                        var tappedCat: String? = null
                                        for (item in categoryItems) {
                                            val sweep = (item.percentage / totalPct) * 360f
                                            if (angleDeg in cumulative..(cumulative + sweep)) {
                                                tappedCat = item.categoryName
                                                break
                                            }
                                            cumulative += sweep
                                        }
                                        if (tappedCat != null) {
                                            val alreadySelected = activeSelectedItem?.categoryName.equals(tappedCat, ignoreCase = true)
                                            onSelectCategory(if (alreadySelected) null else tappedCat)
                                        }
                                    }
                                }
                            }
                            .testTag("category_segmented_donut"),
                        contentAlignment = Alignment.Center
                    ) {
                        val trackColor = if (isDark) {
                            Color.White.copy(alpha = 0.06f)
                        } else {
                            Color(0xFFE2E8F0).copy(alpha = 0.55f)
                        }

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 23.dp.toPx()
                            val selectedExtraPx = 3.5.dp.toPx() * selectedStrokeBoost
                            val maxStrokePx = strokePx + 3.5.dp.toPx()
                            val inset = maxStrokePx / 2f + 2.dp.toPx()
                            val arcSize = Size(
                                width = (size.width - inset * 2f).coerceAtLeast(10f),
                                height = (size.height - inset * 2f).coerceAtLeast(10f)
                            )
                            val topLeft = Offset(inset, inset)

                            // Soft ambient halo track for refined depth
                            drawArc(
                                color = if (isDark) Color.Black.copy(alpha = 0.22f) else Color(0xFF94A3B8).copy(alpha = 0.14f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset + 1.5.dp.toPx()),
                                size = arcSize,
                                style = Stroke(width = strokePx + 2.dp.toPx(), cap = StrokeCap.Butt)
                            )

                            // Subtle continuous base track
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                            )

                            val gapDegrees = if (categoryItems.size > 1) 1.6f else 0f
                            val totalPct = categoryItems.sumOf { it.percentage.toDouble() }.toFloat().coerceAtLeast(1f)
                            val totalAnimatedAngle = 360f * sweepAnim.value
                            val hasSelection = activeSelectedItem != null

                            val slicesToDraw = ArrayList<DonutSliceArc>(categoryItems.size)
                            var cumulativeAngle = 0f
                            categoryItems.forEach { item ->
                                val rawSweep = (item.percentage / totalPct) * 360f
                                val effectiveGap = if (categoryItems.size > 1) {
                                    minOf(gapDegrees, rawSweep * 0.35f)
                                } else {
                                    0f
                                }
                                val sliceStart = cumulativeAngle + (effectiveGap / 2f)
                                val sliceEnd = cumulativeAngle + rawSweep - (effectiveGap / 2f)
                                val visibleEnd = minOf(sliceEnd, totalAnimatedAngle)
                                val drawnSweep = (visibleEnd - sliceStart).coerceAtLeast(0f)

                                val isSelected = activeSelectedItem?.categoryName.equals(item.categoryName, ignoreCase = true)
                                val segStroke = if (isSelected) strokePx + selectedExtraPx else strokePx
                                val sliceColor = if (hasSelection && !isSelected) {
                                    item.color.copy(alpha = 0.25f)
                                } else {
                                    item.color
                                }

                                if (drawnSweep > 0.05f) {
                                    slicesToDraw.add(
                                        DonutSliceArc(
                                            startAngle = -90f + sliceStart,
                                            sweepAngle = drawnSweep,
                                            color = sliceColor,
                                            strokeWidth = segStroke,
                                            isSelected = isSelected
                                        )
                                    )
                                }
                                cumulativeAngle += rawSweep
                            }

                            // Draw unselected slices first, then selected slice on top with soft inner-edge sheen
                            slicesToDraw.forEach { slice ->
                                if (!slice.isSelected) {
                                    drawArc(
                                        color = slice.color,
                                        startAngle = slice.startAngle,
                                        sweepAngle = slice.sweepAngle,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = slice.strokeWidth, cap = StrokeCap.Butt)
                                    )
                                }
                            }
                            slicesToDraw.forEach { slice ->
                                if (slice.isSelected) {
                                    drawArc(
                                        color = slice.color,
                                        startAngle = slice.startAngle,
                                        sweepAngle = slice.sweepAngle,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = slice.strokeWidth, cap = StrokeCap.Butt)
                                    )
                                }
                            }
                        }

                        // Clean luminous center hub (shows Category Name • % + Amount when selected)
                        val selItem = activeSelectedItem
                        val selCatEntity = selItem?.let { s ->
                            categories.find { it.name.equals(s.categoryName, ignoreCase = true) }
                        }
                        val hubTopLabel = if (selItem != null) {
                            val name = selCatEntity?.getDisplayName(language) ?: selItem.categoryName
                            val pct = if (isBn) {
                                "${CurrencyFormatter.convertToBanglaDigits(selItem.percentage.roundToInt().toString())}%"
                            } else {
                                "${selItem.percentage.roundToInt()}%"
                            }
                            "$name • $pct"
                        } else {
                            if (activeType == TransactionType.EXPENSE) {
                                if (isBn) "মোট ব্যয়" else "TOTAL SPENT"
                            } else {
                                if (isBn) "মোট আয়" else "TOTAL INCOME"
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(106.dp)
                                .shadow(
                                    elevation = if (isDark) 6.dp else 4.dp,
                                    shape = CircleShape,
                                    ambientColor = selItem?.color ?: Color.Black.copy(alpha = 0.12f),
                                    spotColor = selItem?.color ?: Color.Black.copy(alpha = 0.12f)
                                )
                                .clip(CircleShape)
                                .background(
                                    if (isDark) Color(0xFF0F172A).copy(alpha = 0.92f)
                                    else Color.White.copy(alpha = 0.95f),
                                    CircleShape
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selItem != null) selItem.color.copy(alpha = 0.45f)
                                    else modeColor.copy(alpha = if (isDark) 0.24f else 0.18f),
                                    shape = CircleShape
                                )
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = hubTopLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = if (selItem != null) 9.5.sp else 9.sp,
                                        letterSpacing = if (isBn || selItem != null) 0.sp else 0.55.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = selItem?.color ?: modeColor.copy(alpha = if (isDark) 0.88f else 0.82f)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = centerFormatted,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = centerTotalFontSizeSp.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        letterSpacing = (-0.3).sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    onTextLayout = { result ->
                                        if (result.didOverflowWidth && centerTotalFontSizeSp > 11f) {
                                            centerTotalFontSizeSp = (centerTotalFontSizeSp - 0.5f).coerceAtLeast(11f)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 2. Clean Category Summary Rows Below + Inline Expandable Subcategories & "View Full Report >" Pill
                val rowShape = RoundedCornerShape(16.dp)
                val tileBg = if (isDark) {
                    Color(0xFF1E293B).copy(alpha = 0.55f)
                } else {
                    Color.White.copy(alpha = 0.76f)
                }
                val tileBorder = if (isDark) {
                    Color.White.copy(alpha = 0.10f)
                } else {
                    Color.White.copy(alpha = 0.88f)
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    categoryItems.forEach { item ->
                        val isExpanded = activeSelectedItem?.categoryName.equals(item.categoryName, ignoreCase = true)
                        val categoryEntity = categories.find { it.name.equals(item.categoryName, ignoreCase = true) }
                        val displayName = categoryEntity?.getDisplayName(language) ?: item.categoryName
                        val iconName = categoryEntity?.iconName ?: "category"
                        val txCountLabel = if (isBn) {
                            "${CurrencyFormatter.convertToBanglaDigits(item.count.toString())}টি লেনদেন"
                        } else {
                            if (item.count == 1) "1 transaction" else "${item.count} transactions"
                        }
                        val pctLabel = if (isBn) {
                            "${CurrencyFormatter.convertToBanglaDigits(item.percentage.roundToInt().toString())}%"
                        } else {
                            "${item.percentage.roundToInt()}%"
                        }
                        val barFraction = (item.percentage / 100f).coerceIn(0.03f, 1f)

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                onClick = {
                                    onSelectCategory(if (isExpanded) null else item.categoryName)
                                },
                                shape = rowShape,
                                color = if (isExpanded) {
                                    item.color.copy(alpha = if (isDark) 0.16f else 0.10f)
                                } else {
                                    tileBg
                                },
                                border = BorderStroke(
                                    width = if (isExpanded) 1.25.dp else 1.dp,
                                    color = if (isExpanded) item.color.copy(alpha = 0.45f) else tileBorder
                                ),
                                shadowElevation = 0.dp,
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .testTag("category_spending_row_${item.categoryName}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Soft rounded icon badge on the left
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(item.color.copy(alpha = if (isDark) 0.22f else 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = getIconForName(iconName),
                                            contentDescription = displayName,
                                            tint = item.color,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    // Category title + transaction count + slim colored progress bar underneath
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontSize = 14.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(1.dp))
                                        Text(
                                            text = txCountLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f)
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Spacer(modifier = Modifier.height(7.dp))

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(2.5.dp))
                                                .background(
                                                    if (isDark) Color.White.copy(alpha = 0.08f)
                                                    else Color(0xFFE2E8F0).copy(alpha = 0.85f)
                                                )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(fraction = barFraction * sweepAnim.value)
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(2.5.dp))
                                                    .background(item.color)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    // Right-aligned total amount (৳) + soft percentage pill badge
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = CurrencyFormatter.format(item.amount, currencySymbol, language = language),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontSize = 14.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(item.color.copy(alpha = if (isDark) 0.22f else 0.14f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = pctLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = item.color,
                                                    fontSize = 10.5.sp,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Icon(
                                        imageVector = if (isExpanded) {
                                            Icons.Default.KeyboardArrowUp
                                        } else {
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight
                                        },
                                        contentDescription = if (isBn) "$displayName উপ-খাত দেখুন" else "Inspect $displayName subcategories",
                                        tint = if (isExpanded) item.color else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Inline Expandable Subcategory Section + "View Full Report >" Pill Directly Beneath the Tapped Row
                            AnimatedVisibility(
                                visible = isExpanded && selectedSubcategories.isNotEmpty(),
                                enter = expandVertically(
                                    animationSpec = spring(
                                        dampingRatio = 0.88f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) + fadeIn(tween(200)),
                                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(140))
                            ) {
                                val subPanelBg = if (isDark) {
                                    Color(0xFF0F172A).copy(alpha = 0.65f)
                                } else {
                                    Color(0xFFF8FAFC)
                                }
                                val subPanelBorder = item.color.copy(alpha = if (isDark) 0.35f else 0.25f)

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(subPanelBg)
                                        .border(1.dp, subPanelBorder, RoundedCornerShape(14.dp))
                                        .padding(12.dp)
                                        .testTag("insights_subcategory_breakdown_panel"),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Subcategory Header Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isBn) "$displayName • উপ-খাতসমূহ" else "$displayName • Subcategories",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = item.color,
                                                fontSize = 12.sp
                                            ),
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Text(
                                            text = CurrencyFormatter.format(item.amount, currencySymbol, language = language),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontFeatureSettings = "tnum",
                                                fontSize = 12.5.sp
                                            )
                                        )
                                    }

                                    // Each Subcategory's Name, Transaction Count, Share/Progress, and Amount
                                    selectedSubcategories.forEach { sub ->
                                        val subPctStr = if (isBn) {
                                            "${CurrencyFormatter.convertToBanglaDigits(sub.percentageOfCategory.roundToInt().toString())}%"
                                        } else {
                                            "${sub.percentageOfCategory.roundToInt()}%"
                                        }
                                        val subTxStr = if (isBn) {
                                            "${CurrencyFormatter.convertToBanglaDigits(sub.count.toString())}টি"
                                        } else {
                                            "${sub.count} tx"
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(sub.color)
                                                    )
                                                    Spacer(modifier = Modifier.width(7.dp))
                                                    Text(
                                                        text = sub.subcategoryName,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            fontSize = 12.5.sp
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "($subTxStr • $subPctStr)",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                                                            fontSize = 10.5.sp,
                                                            fontFeatureSettings = "tnum"
                                                        )
                                                    )
                                                }
                                                Text(
                                                    text = CurrencyFormatter.format(sub.amount, currencySymbol, language = language),
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        fontFeatureSettings = "tnum",
                                                        fontSize = 12.5.sp
                                                    )
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(
                                                        if (isDark) Color.White.copy(alpha = 0.08f)
                                                        else Color(0xFFE2E8F0)
                                                    )
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth((sub.percentageOfCategory / 100f).coerceIn(0.03f, 1f))
                                                        .height(4.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(sub.color)
                                                )
                                            }
                                        }
                                    }

                                    // Clean, Theme-Matched "View Full Report >" Pill Button at the Bottom of Expanded Subcategories
                                    val fullReportLabel = if (isBn) "পূর্ণাঙ্গ রিপোর্ট দেখুন" else "View Full Report"
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                brush = Brush.linearGradient(
                                                    colors = listOf(
                                                        item.color.copy(alpha = if (isDark) 0.24f else 0.14f),
                                                        modeColor.copy(alpha = if (isDark) 0.20f else 0.11f)
                                                    )
                                                )
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = item.color.copy(alpha = if (isDark) 0.42f else 0.28f),
                                                shape = RoundedCornerShape(50)
                                            )
                                            .clickable { openFilteredReport(item.categoryName) }
                                            .padding(horizontal = 14.dp, vertical = 9.dp)
                                            .testTag("open_selected_category_report_btn"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = fullReportLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = item.color,
                                                    fontSize = 12.sp
                                                )
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = fullReportLabel,
                                                tint = item.color,
                                                modifier = Modifier.size(16.dp)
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

private enum class HighlightDetailType {
    TOP_CATEGORY,
    PERIOD_COMPARISON,
    PEAK_DAY
}

private data class HighlightItem(
    val type: HighlightDetailType,
    val icon: ImageVector,
    val color: Color,
    val title: String,
    val description: String,
    val topCategoryName: String? = null,
    val topCategoryAmount: Double = 0.0,
    val topCategoryCount: Int = 0,
    val topCategoryPct: Float = 0f,
    val peakDayTimestamp: Long? = null,
    val peakDayLabel: String? = null,
    val peakDayAmount: Double = 0.0
)

/**
 * 6. Key Spending Highlights:
 * At most 2–3 short, data-backed highlights (highest-spending category, period change, highest-spending day).
 * Each highlight item is clickable with subtle touch feedback and expands to show contextual details and actions.
 */
@Composable
fun SpendingHighlightsCard(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity> = emptyList(),
    dateRange: InsightsDateRange,
    currencySymbol: String,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    period: InsightsPeriod = InsightsPeriod.THIS_MONTH,
    onViewTransactions: (
        category: String?,
        dateRange: Pair<Long, Long>?,
        dateRangeLabel: String?,
        filterType: ActivityFilterType
    ) -> Unit = { _, _, _, _ -> }
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isBn = language == AppLanguage.BANGLA
    val accentColor = rememberInsightsAccentTint(isDark)
    val expenseColor = semanticExpenseColor(isDark)
    val incomeColor = semanticIncomeColor(isDark)

    var expandedType by remember(dateRange, period) { mutableStateOf<HighlightDetailType?>(null) }

    val comparison = remember(transactions, dateRange) {
        InsightsCalculator.calculatePeriodComparison(transactions, dateRange)
    }
    val catExpenses = remember(transactions, dateRange, categories) {
        InsightsCalculator.calculateCategoryExpenses(transactions, dateRange, categories)
    }
    val trend = remember(transactions, period, dateRange) {
        InsightsCalculator.calculateSpendingTrend(transactions, period, dateRange)
    }

    val highlights = remember(comparison, catExpenses, trend, categories, expenseColor, incomeColor, language, currencySymbol) {
        val list = mutableListOf<HighlightItem>()

        // 1. Highest-spending category
        if (catExpenses.isNotEmpty()) {
            val top = catExpenses.first()
            if (top.amount > 0) {
                val catEntity = categories.find { it.name.equals(top.categoryName, ignoreCase = true) }
                val dispName = catEntity?.getDisplayName(language) ?: top.categoryName
                val pctStr = if (language == AppLanguage.BANGLA) {
                    CurrencyFormatter.convertToBanglaDigits(top.percentage.roundToInt().toString())
                } else {
                    top.percentage.roundToInt().toString()
                }
                list.add(
                    HighlightItem(
                        type = HighlightDetailType.TOP_CATEGORY,
                        icon = Icons.Default.Star,
                        color = Color(0xFFF59E0B),
                        title = if (language == AppLanguage.BANGLA) "শীর্ষ খরচের খাত" else "Top Expense Category",
                        description = if (language == AppLanguage.BANGLA) {
                            "$dispName খাতে সবচেয়ে বেশি ব্যয় হয়েছে ($pctStr%)"
                        } else {
                            "$dispName accounted for $pctStr% of your total spending"
                        },
                        topCategoryName = top.categoryName,
                        topCategoryAmount = top.amount,
                        topCategoryCount = top.count,
                        topCategoryPct = top.percentage
                    )
                )
            }
        }

        // 2. Change vs previous period
        if (comparison.previousExpense > 0 || comparison.currentExpense > 0) {
            val isDecrease = comparison.expenseDiff <= 0
            val pctAbs = abs(comparison.expenseChangePct).roundToInt()
            val pctStr = if (language == AppLanguage.BANGLA) {
                CurrencyFormatter.convertToBanglaDigits(pctAbs.toString())
            } else {
                pctAbs.toString()
            }
            val desc = if (comparison.previousExpense > 0 && comparison.currentExpense > 0) {
                if (language == AppLanguage.BANGLA) {
                    if (isDecrease) "পূর্ববর্তী সময়ের তুলনায় খরচ $pctStr% হ্রাস পেয়েছে"
                    else "পূর্ববর্তী সময়ের তুলনায় খরচ $pctStr% বৃদ্ধি পেয়েছে"
                } else {
                    if (isDecrease) "Spending is $pctStr% lower than the previous period"
                    else "Spending is $pctStr% higher than the previous period"
                }
            } else if (comparison.previousExpense <= 0 && comparison.currentExpense > 0) {
                if (language == AppLanguage.BANGLA) {
                    "পূর্ববর্তী সময়ে কোনো ব্যয় ছিল না • বর্তমান ব্যয় ${CurrencyFormatter.format(comparison.currentExpense, currencySymbol, language = language)}"
                } else {
                    "No expenses in previous period • Current spend ${CurrencyFormatter.format(comparison.currentExpense, currencySymbol, language = language)}"
                }
            } else {
                if (language == AppLanguage.BANGLA) {
                    "পূর্ববর্তী সময়ের তুলনায় খরচ ১০০% হ্রাস পেয়েছে"
                } else {
                    "Spending is 100% lower than the previous period"
                }
            }

            list.add(
                HighlightItem(
                    type = HighlightDetailType.PERIOD_COMPARISON,
                    icon = if (isDecrease) Icons.Default.TrendingDown else Icons.Default.TrendingUp,
                    color = if (isDecrease) incomeColor else expenseColor,
                    title = if (language == AppLanguage.BANGLA) "পূর্ববর্তী সময়ের তুলনা" else "Period Comparison",
                    description = desc
                )
            )
        }

        // 3. Peak spending day
        if (trend.highestDayAmount > 0) {
            val peakPoint = trend.points.maxByOrNull { it.amount }
            list.add(
                HighlightItem(
                    type = HighlightDetailType.PEAK_DAY,
                    icon = Icons.Default.ShowChart,
                    color = expenseColor,
                    title = if (language == AppLanguage.BANGLA) "সর্বোচ্চ খরচের দিন" else "Peak Spending Day",
                    description = if (language == AppLanguage.BANGLA) {
                        "${trend.highestDayLabel}-এ সর্বোচ্চ খরচ হয়েছে (${CurrencyFormatter.format(trend.highestDayAmount, currencySymbol, language = language)})"
                    } else {
                        "Highest single day was on ${trend.highestDayLabel} (${CurrencyFormatter.format(trend.highestDayAmount, currencySymbol, language = language)})"
                    },
                    peakDayTimestamp = peakPoint?.timestamp,
                    peakDayLabel = trend.highestDayLabel,
                    peakDayAmount = trend.highestDayAmount
                )
            )
        }

        list.take(3)
    }

    if (highlights.isEmpty()) return

    val itemBg = if (isDark) Color(0xFF1E293B).copy(alpha = 0.52f) else Color.White.copy(alpha = 0.62f)
    val itemBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.84f)

    TranslucentCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .testTag("spending_highlights_card"),
        cornerRadius = BentoCardDefaults.CornerRadius
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                )
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.85f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Insights,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isBn) "গুরুত্বপূর্ণ অন্তর্দৃষ্টি" else "Key Highlights",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

                Text(
                    text = if (isBn) "বিস্তারিত দেখতে ট্যাপ করুন" else "Tap for details",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f),
                        fontSize = 10.5.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.rowGap))

            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)) {
                highlights.forEach { h ->
                    val isExpanded = expandedType == h.type
                    val rowShape = RoundedCornerShape(14.dp)

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            onClick = {
                                expandedType = if (isExpanded) null else h.type
                            },
                            shape = rowShape,
                            color = if (isExpanded) {
                                h.color.copy(alpha = if (isDark) 0.16f else 0.10f)
                            } else {
                                itemBg
                            },
                            border = BorderStroke(
                                width = if (isExpanded) 1.25.dp else 1.dp,
                                color = if (isExpanded) h.color.copy(alpha = 0.45f) else itemBorder
                            ),
                            shadowElevation = 0.dp,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .testTag("highlight_row_${h.type.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 11.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(h.color.copy(alpha = if (isDark) 0.22f else 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = h.icon,
                                        contentDescription = null,
                                        tint = h.color,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = h.title,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = h.description,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Icon(
                                    imageVector = if (isExpanded) {
                                        Icons.Default.KeyboardArrowUp
                                    } else {
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight
                                    },
                                    contentDescription = h.title,
                                    tint = if (isExpanded) h.color else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        // Contextual Detail Expansion Panel for the Selected Highlight
                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically(
                                animationSpec = spring(
                                    dampingRatio = 0.88f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + fadeIn(tween(200)),
                            exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(140))
                        ) {
                            val panelBg = if (isDark) Color(0xFF0F172A).copy(alpha = 0.65f) else Color(0xFFF8FAFC)
                            val panelBorder = h.color.copy(alpha = if (isDark) 0.35f else 0.25f)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 7.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(panelBg)
                                    .border(1.dp, panelBorder, RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                                    .testTag("highlight_detail_panel_${h.type.name.lowercase()}"),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                when (h.type) {
                                    HighlightDetailType.TOP_CATEGORY -> {
                                        val topCatName = h.topCategoryName ?: ""
                                        val topCatEntity = categories.find { it.name.equals(topCatName, ignoreCase = true) }
                                        val topDisplayName = topCatEntity?.getDisplayName(language) ?: topCatName
                                        val generalLabel = if (isBn) "সাধারণ" else "General"
                                        val subPalette = listOf(
                                            Color(0xFFF59E0B), Color(0xFF4F46E5), Color(0xFF10B981),
                                            Color(0xFF06B6D4), Color(0xFFEC4899), Color(0xFF7C3AED)
                                        )

                                        val topSubcategories = remember(transactions, dateRange, topCatName, isBn) {
                                            val matching = transactions.filter { tx ->
                                                !InsightsCalculator.isTransfer(tx) &&
                                                    InsightsCalculator.isExpense(tx) &&
                                                    tx.timestamp in dateRange.startMillis..dateRange.endMillis &&
                                                    tx.category.equals(topCatName, ignoreCase = true)
                                            }
                                            val catTotal = matching.sumOf { it.amount }.coerceAtLeast(1.0)
                                            matching
                                                .groupBy { it.subcategory.ifBlank { generalLabel } }
                                                .entries
                                                .sortedByDescending { entry -> entry.value.sumOf { it.amount } }
                                                .mapIndexed { idx, (subName, txs) ->
                                                    val sum = txs.sumOf { it.amount }
                                                    SubcategoryExpenseItem(
                                                        subcategoryName = subName,
                                                        amount = sum,
                                                        percentageOfCategory = ((sum / catTotal) * 100.0).toFloat(),
                                                        count = txs.size,
                                                        color = subPalette[idx % subPalette.size]
                                                    )
                                                }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isBn) "$topDisplayName • উপ-খাত বিশ্লেষণ" else "$topDisplayName • Breakdown",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = h.color,
                                                    fontSize = 12.sp
                                                )
                                            )
                                            Text(
                                                text = CurrencyFormatter.format(h.topCategoryAmount, currencySymbol, language = language),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontFeatureSettings = "tnum",
                                                    fontSize = 12.5.sp
                                                )
                                            )
                                        }

                                        topSubcategories.forEach { sub ->
                                            val subPctStr = if (isBn) {
                                                "${CurrencyFormatter.convertToBanglaDigits(sub.percentageOfCategory.roundToInt().toString())}%"
                                            } else {
                                                "${sub.percentageOfCategory.roundToInt()}%"
                                            }
                                            val subTxStr = if (isBn) {
                                                "${CurrencyFormatter.convertToBanglaDigits(sub.count.toString())}টি"
                                            } else {
                                                "${sub.count} tx"
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(7.dp)
                                                                .clip(CircleShape)
                                                                .background(sub.color)
                                                        )
                                                        Spacer(modifier = Modifier.width(7.dp))
                                                        Text(
                                                            text = sub.subcategoryName,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                fontSize = 12.sp
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = "($subTxStr • $subPctStr)",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                                                                fontSize = 10.5.sp,
                                                                fontFeatureSettings = "tnum"
                                                            )
                                                        )
                                                    }
                                                    Text(
                                                        text = CurrencyFormatter.format(sub.amount, currencySymbol, language = language),
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            fontFeatureSettings = "tnum",
                                                            fontSize = 12.sp
                                                        )
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(4.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(
                                                            if (isDark) Color.White.copy(alpha = 0.08f)
                                                            else Color(0xFFE2E8F0)
                                                        )
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth((sub.percentageOfCategory / 100f).coerceIn(0.03f, 1f))
                                                            .height(4.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(sub.color)
                                                    )
                                                }
                                            }
                                        }

                                        val reportBtnLabel = if (isBn) "$topDisplayName এর পূর্ণাঙ্গ রিপোর্ট" else "View $topDisplayName Report"
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 2.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(h.color.copy(alpha = if (isDark) 0.22f else 0.14f))
                                                .border(1.dp, h.color.copy(alpha = 0.35f), RoundedCornerShape(50))
                                                .clickable {
                                                    val datePair = Pair(dateRange.startMillis, dateRange.endMillis)
                                                    val dateLabel = if (isBn) dateRange.formattedDisplayBn else dateRange.formattedDisplay
                                                    onViewTransactions(topCatName, datePair, dateLabel, ActivityFilterType.EXPENSES)
                                                }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                                .testTag("highlight_top_category_report_btn"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = reportBtnLabel,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = h.color,
                                                        fontSize = 11.5.sp
                                                    )
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = reportBtnLabel,
                                                    tint = h.color,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    HighlightDetailType.PERIOD_COMPARISON -> {
                                        val isDec = comparison.expenseDiff <= 0
                                        val diffColor = if (isDec) incomeColor else expenseColor
                                        val pctAbs = abs(comparison.expenseChangePct).roundToInt()
                                        val pctDisp = if (isBn) {
                                            "${CurrencyFormatter.convertToBanglaDigits(pctAbs.toString())}%"
                                        } else {
                                            "$pctAbs%"
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = if (isBn) "বর্তমান সময়কাল" else "Current Period",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                                        fontSize = 10.5.sp
                                                    )
                                                )
                                                Text(
                                                    text = CurrencyFormatter.format(comparison.currentExpense, currencySymbol, language = language),
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        fontFeatureSettings = "tnum"
                                                    )
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = if (isBn) "পূর্ববর্তী সময়কাল" else "Previous Period",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                                                        fontSize = 10.5.sp
                                                    )
                                                )
                                                Text(
                                                    text = CurrencyFormatter.format(comparison.previousExpense, currencySymbol, language = language),
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                                                        fontFeatureSettings = "tnum"
                                                    )
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(diffColor.copy(alpha = if (isDark) 0.16f else 0.10f))
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isBn) "ব্যয়ের পার্থক্য" else "Spending Difference",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                                    fontSize = 11.5.sp
                                                )
                                            )
                                            Text(
                                                text = "${CurrencyFormatter.format(comparison.expenseDiff, currencySymbol, showSign = true, language = language)} ($pctDisp)",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = diffColor,
                                                    fontFeatureSettings = "tnum",
                                                    fontSize = 12.sp
                                                )
                                            )
                                        }

                                        val viewPeriodReportLabel = if (isBn) "এই সময়ের সকল ব্যয় দেখুন" else "View Current Period Expenses"
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(50))
                                                .background(h.color.copy(alpha = if (isDark) 0.22f else 0.14f))
                                                .border(1.dp, h.color.copy(alpha = 0.35f), RoundedCornerShape(50))
                                                .clickable {
                                                    val datePair = Pair(dateRange.startMillis, dateRange.endMillis)
                                                    val dateLabel = if (isBn) dateRange.formattedDisplayBn else dateRange.formattedDisplay
                                                    onViewTransactions(null, datePair, dateLabel, ActivityFilterType.EXPENSES)
                                                }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                                .testTag("highlight_period_comparison_report_btn"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = viewPeriodReportLabel,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = h.color,
                                                        fontSize = 11.5.sp
                                                    )
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = viewPeriodReportLabel,
                                                    tint = h.color,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    HighlightDetailType.PEAK_DAY -> {
                                        val peakTs = h.peakDayTimestamp ?: dateRange.startMillis
                                        val (peakStart, peakEnd, formattedPeakDate) = remember(peakTs, period, isBn) {
                                            val calStart = java.util.Calendar.getInstance().apply {
                                                timeInMillis = peakTs
                                                if (period == InsightsPeriod.THIS_YEAR || period == InsightsPeriod.LAST_YEAR) {
                                                    set(java.util.Calendar.DAY_OF_MONTH, 1)
                                                }
                                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                                set(java.util.Calendar.MINUTE, 0)
                                                set(java.util.Calendar.SECOND, 0)
                                                set(java.util.Calendar.MILLISECOND, 0)
                                            }
                                            val calEnd = java.util.Calendar.getInstance().apply {
                                                timeInMillis = calStart.timeInMillis
                                                if (period == InsightsPeriod.THIS_YEAR || period == InsightsPeriod.LAST_YEAR) {
                                                    set(java.util.Calendar.DAY_OF_MONTH, getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
                                                }
                                                set(java.util.Calendar.HOUR_OF_DAY, 23)
                                                set(java.util.Calendar.MINUTE, 59)
                                                set(java.util.Calendar.SECOND, 59)
                                                set(java.util.Calendar.MILLISECOND, 999)
                                            }
                                            val rawFmt = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(java.util.Date(calStart.timeInMillis))
                                            val disp = if (isBn) CurrencyFormatter.localizeDigits(rawFmt, AppLanguage.BANGLA) else rawFmt
                                            Triple(calStart.timeInMillis, calEnd.timeInMillis, disp)
                                        }

                                        val peakTransactions = remember(transactions, peakStart, peakEnd) {
                                            transactions.filter { tx ->
                                                !InsightsCalculator.isTransfer(tx) &&
                                                    InsightsCalculator.isExpense(tx) &&
                                                    tx.timestamp in peakStart..peakEnd
                                            }.sortedByDescending { it.amount }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isBn) "$formattedPeakDate • লেনদেনসমূহ" else "$formattedPeakDate • Transactions",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = h.color,
                                                    fontSize = 12.sp
                                                )
                                            )
                                            Text(
                                                text = CurrencyFormatter.format(h.peakDayAmount, currencySymbol, language = language),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontFeatureSettings = "tnum",
                                                    fontSize = 12.5.sp
                                                )
                                            )
                                        }

                                        peakTransactions.take(4).forEach { tx ->
                                            val catEntity = categories.find { it.name.equals(tx.category, ignoreCase = true) }
                                            val catDisp = catEntity?.getDisplayName(language) ?: tx.category
                                            val titleDisp = tx.title.ifBlank { tx.subcategory.ifBlank { catDisp } }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(h.color)
                                                    )
                                                    Spacer(modifier = Modifier.width(7.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = titleDisp,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                fontSize = 12.sp
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = catDisp,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                                                                fontSize = 10.sp
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = CurrencyFormatter.format(tx.amount, currencySymbol, language = language),
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = expenseColor,
                                                        fontFeatureSettings = "tnum",
                                                        fontSize = 12.sp
                                                    )
                                                )
                                            }
                                        }

                                        val peakReportLabel = if (isBn) "এই দিনের রিপোর্ট দেখুন" else "View Peak Day Report"
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 2.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(h.color.copy(alpha = if (isDark) 0.22f else 0.14f))
                                                .border(1.dp, h.color.copy(alpha = 0.35f), RoundedCornerShape(50))
                                                .clickable {
                                                    onViewTransactions(null, Pair(peakStart, peakEnd), formattedPeakDate, ActivityFilterType.EXPENSES)
                                                }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                                .testTag("highlight_peak_day_report_btn"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = peakReportLabel,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = h.color,
                                                        fontSize = 11.5.sp
                                                    )
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = peakReportLabel,
                                                    tint = h.color,
                                                    modifier = Modifier.size(16.dp)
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

enum class CashFlowDetailMode {
    NET_OVERVIEW,
    INCOME,
    EXPENSES
}

private data class CashFlowCategorySlice(
    val categoryName: String,
    val displayName: String,
    val amount: Double,
    val count: Int,
    val percentageOfType: Float
)

private class CashFlowLayoutCoordsHolder {
    var coords: LayoutCoordinates? = null
}

/**
 * 7. Cash Flow Comparison:
 * Clean dual rounded progress bars comparing Income (#10B981) vs Expenses (#F43F5E)
 * with a crisp "Net: +৳49,670" pill badge.
 * - Tapping "Income" expands an Income-specific breakdown (total income, income transaction count & average,
 *   flow share, top income categories/sources, and an action to open the dedicated Income Flow Report sheet).
 * - Tapping "Expenses" expands an Expense-specific breakdown (total expenses, expense transaction count & average,
 *   share of income/flow, top expense categories, and an action to open the dedicated Expense Flow Report sheet).
 * - Tapping the card header / Net badge expands a distinct Net Cash Flow & Savings overview with a pill to open the Cash Flow Report sheet.
 * Uses clean rounded glass containers with `indication = null` and animated state colors so no circular shadow/ripple blob ever appears.
 */
@Composable
fun CashFlowCard(
    transactions: List<TransactionEntity>,
    dateRange: InsightsDateRange,
    currencySymbol: String,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    categories: List<CategoryEntity> = emptyList(),
    accounts: List<AccountEntity> = emptyList(),
    parentListState: LazyListState? = null,
    parentViewportTopInRoot: Float = 0f,
    onOpenCashFlowReport: ((CashFlowDetailMode) -> Unit)? = null,
    onViewTransactions: (
        category: String?,
        dateRange: Pair<Long, Long>?,
        dateRangeLabel: String?,
        filterType: ActivityFilterType
    ) -> Unit = { _, _, _, _ -> }
) {
    val isBn = language == AppLanguage.BANGLA
    val (income, expense, net, incomeCount, expenseCount, incomeSlices, expenseSlices) = remember(
        transactions,
        categories,
        dateRange,
        language
    ) {
        val periodTxs = transactions.filter {
            !InsightsCalculator.isTransfer(it) && it.timestamp in dateRange.startMillis..dateRange.endMillis
        }
        val incTxs = periodTxs.filter { InsightsCalculator.isIncome(it) }
        val expTxs = periodTxs.filter { InsightsCalculator.isExpense(it) }
        val inc = incTxs.sumOf { it.amount }
        val exp = expTxs.sumOf { it.amount }
        val defaultIncCat = if (isBn) "সাধারণ আয়" else "General Income"
        val defaultExpCat = if (isBn) "সাধারণ ব্যয়" else "General Expense"

        val incTotalBase = inc.coerceAtLeast(1.0)
        val incBreakdown = incTxs
            .groupBy { it.category.ifBlank { defaultIncCat } }
            .map { (catName, txs) ->
                val catEntity = categories.find { it.name.equals(catName, ignoreCase = true) }
                val disp = catEntity?.getDisplayName(language) ?: catName
                val sum = txs.sumOf { it.amount }
                CashFlowCategorySlice(
                    categoryName = catName,
                    displayName = disp,
                    amount = sum,
                    count = txs.size,
                    percentageOfType = ((sum / incTotalBase) * 100.0).toFloat()
                )
            }
            .sortedByDescending { it.amount }
            .take(4)

        val expTotalBase = exp.coerceAtLeast(1.0)
        val expBreakdown = expTxs
            .groupBy { it.category.ifBlank { defaultExpCat } }
            .map { (catName, txs) ->
                val catEntity = categories.find { it.name.equals(catName, ignoreCase = true) }
                val disp = catEntity?.getDisplayName(language) ?: catName
                val sum = txs.sumOf { it.amount }
                CashFlowCategorySlice(
                    categoryName = catName,
                    displayName = disp,
                    amount = sum,
                    count = txs.size,
                    percentageOfType = ((sum / expTotalBase) * 100.0).toFloat()
                )
            }
            .sortedByDescending { it.amount }
            .take(4)

        CashFlowPeriodStats(
            income = inc,
            expense = exp,
            net = inc - exp,
            incomeCount = incTxs.size,
            expenseCount = expTxs.size,
            incomeSlices = incBreakdown,
            expenseSlices = expBreakdown
        )
    }

    var expandedMode by remember(dateRange) { mutableStateOf<CashFlowDetailMode?>(null) }
    var expansionRequestId by remember { mutableIntStateOf(0) }

    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotionEnabled()

    val netHeaderCoords = remember { CashFlowLayoutCoordsHolder() }
    val netPanelCoords = remember { CashFlowLayoutCoordsHolder() }
    val incomeRowCoords = remember { CashFlowLayoutCoordsHolder() }
    val incomePanelCoords = remember { CashFlowLayoutCoordsHolder() }
    val expenseRowCoords = remember { CashFlowLayoutCoordsHolder() }
    val expensePanelCoords = remember { CashFlowLayoutCoordsHolder() }

    LaunchedEffect(expansionRequestId, parentListState) {
        if (expansionRequestId == 0 || parentListState == null) return@LaunchedEffect
        val targetMode = expandedMode ?: return@LaunchedEffect

        val sectionHolder = when (targetMode) {
            CashFlowDetailMode.NET_OVERVIEW -> netHeaderCoords
            CashFlowDetailMode.INCOME -> incomeRowCoords
            CashFlowDetailMode.EXPENSES -> expenseRowCoords
        }
        val panelHolder = when (targetMode) {
            CashFlowDetailMode.NET_OVERVIEW -> netPanelCoords
            CashFlowDetailMode.INCOME -> incomePanelCoords
            CashFlowDetailMode.EXPENSES -> expensePanelCoords
        }

        var userInterrupted = false
        val dragWatcher = launch {
            parentListState.interactionSource.interactions.collect { interaction ->
                if (interaction is DragInteraction.Start) {
                    userInterrupted = true
                }
            }
        }

        try {
            var readyFrames = 0
            while (readyFrames < 10 && !userInterrupted && expandedMode == targetMode) {
                withFrameNanos { }
                readyFrames++
                val pCoords = panelHolder.coords
                val sCoords = sectionHolder.coords
                if (pCoords != null && pCoords.isAttached && sCoords != null && sCoords.isAttached) {
                    break
                }
            }

            if (userInterrupted || expandedMode != targetMode) return@LaunchedEffect

            val topMarginPx = with(density) { 6.dp.toPx() }
            val bottomBreathingPx = with(density) { 10.dp.toPx() }
            val fallbackBottomClearancePx = with(density) { 104.dp.toPx() }

            fun computeDesiredScrollDelta(): Float {
                val pCoords = panelHolder.coords ?: return 0f
                val sCoords = sectionHolder.coords ?: return 0f
                if (!pCoords.isAttached || !sCoords.isAttached) return 0f

                val layoutInfo = parentListState.layoutInfo
                val viewportHeight = layoutInfo.viewportSize.height.toFloat()
                if (viewportHeight <= 0f) return 0f

                val bottomClearance = if (layoutInfo.afterContentPadding > 0) {
                    layoutInfo.afterContentPadding.toFloat()
                } else {
                    fallbackBottomClearancePx
                }

                val safeTopInRoot = parentViewportTopInRoot + layoutInfo.beforeContentPadding.toFloat() + topMarginPx
                val safeBottomInRoot = parentViewportTopInRoot + viewportHeight - bottomClearance
                if (safeBottomInRoot <= safeTopInRoot) return 0f

                val sectionTop = sCoords.positionInRoot().y
                val panelTop = pCoords.positionInRoot().y
                val panelBottom = panelTop + pCoords.size.height.toFloat()
                val desiredBottom = panelBottom + bottomBreathingPx

                val excessBottom = desiredBottom - safeBottomInRoot
                return if (excessBottom > 0f) {
                    val roomKeepingSectionTop = (sectionTop - safeTopInRoot).coerceAtLeast(0f)
                    val roomKeepingPanelTop = (panelTop - safeTopInRoot).coerceAtLeast(0f)
                    val maxDown = maxOf(roomKeepingSectionTop, roomKeepingPanelTop)
                    minOf(excessBottom, maxDown)
                } else if (sectionTop < safeTopInRoot) {
                    val neededUp = safeTopInRoot - sectionTop
                    val roomBelow = (safeBottomInRoot - desiredBottom).coerceAtLeast(0f)
                    -minOf(neededUp, roomBelow)
                } else {
                    0f
                }
            }

            if (reducedMotion) {
                val delta = computeDesiredScrollDelta()
                if (abs(delta) >= 1f) {
                    parentListState.scrollBy(delta)
                }
                return@LaunchedEffect
            }

            val startNanos = withFrameNanos { it }
            var lastNanos = startNanos
            var settledFrames = 0
            val maxDurationNanos = 800_000_000L
            val minTrackDurationNanos = 420_000_000L

            while (!userInterrupted && expandedMode == targetMode) {
                val frameNanos = withFrameNanos { it }
                val elapsedNanos = frameNanos - startNanos
                val dtSec = ((frameNanos - lastNanos).coerceIn(1_000_000L, 50_000_000L)) / 1_000_000_000f
                lastNanos = frameNanos

                val delta = computeDesiredScrollDelta()
                if (abs(delta) < 0.75f) {
                    settledFrames++
                } else {
                    settledFrames = 0
                    val step = if (abs(delta) <= 1.5f) {
                        delta
                    } else {
                        val factor = 1f - exp(-15f * dtSec)
                        delta * factor
                    }
                    if (step > 0f && parentListState.canScrollForward) {
                        parentListState.scrollBy(step)
                    } else if (step < 0f && parentListState.canScrollBackward) {
                        parentListState.scrollBy(step)
                    }
                }

                if (elapsedNanos >= maxDurationNanos ||
                    (elapsedNanos >= minTrackDurationNanos && settledFrames >= 6)
                ) {
                    break
                }
            }

            if (!userInterrupted && expandedMode == targetMode) {
                val remaining = computeDesiredScrollDelta()
                if (abs(remaining) >= 1f) {
                    val canMove = (remaining > 0f && parentListState.canScrollForward) ||
                        (remaining < 0f && parentListState.canScrollBackward)
                    if (canMove) {
                        parentListState.animateScrollBy(
                            value = remaining,
                            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                        )
                    }
                }
            }
        } finally {
            dragWatcher.cancel()
        }
    }

    val maxVal = maxOf(income, expense).coerceAtLeast(1.0)
    val incomeFraction by animateFloatAsState(
        targetValue = (income / maxVal).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "cash_flow_income_bar"
    )
    val expenseFraction by animateFloatAsState(
        targetValue = (expense / maxVal).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "cash_flow_expense_bar"
    )

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val incomeColor = semanticIncomeColor(isDark)
    val incomeEndColor = semanticIncomeEndColor(isDark)
    val expenseColor = semanticExpenseColor(isDark)
    val expenseEndColor = semanticExpenseEndColor(isDark)
    val netColor = if (net >= 0) incomeColor else expenseColor
    val themeAccentTint = rememberInsightsAccentTint(isDark)

    var fallbackReportSheetMode by remember(dateRange) { mutableStateOf<CashFlowDetailMode?>(null) }

    val openCashFlowReport: (CashFlowDetailMode) -> Unit = { mode ->
        if (onOpenCashFlowReport != null) {
            onOpenCashFlowReport(mode)
        } else {
            fallbackReportSheetMode = mode
        }
    }

    val totalFlow = (income + expense).coerceAtLeast(1.0)
    val incomeSharePct = if (income + expense > 0.0) ((income / totalFlow) * 100.0).roundToInt() else 0
    val expenseSharePct = if (income + expense > 0.0) ((expense / totalFlow) * 100.0).roundToInt() else 0
    val savingsRatePct = if (income > 0.0) ((net / income) * 100.0).roundToInt() else 0
    val expenseToIncomePct = if (income > 0.0) ((expense / income) * 100.0).roundToInt() else if (expense > 0.0) 100 else 0
    val avgIncomePerTx = if (incomeCount > 0) income / incomeCount else 0.0
    val avgExpensePerTx = if (expenseCount > 0) expense / expenseCount else 0.0

    val panelBg = if (isDark) Color(0xFF0F172A).copy(alpha = 0.65f) else Color(0xFFF8FAFC)
    val trackBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0).copy(alpha = 0.75f)
    val rowBg = if (isDark) Color(0xFF1E293B).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.66f)
    val rowBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.88f)
    val rowShape = RoundedCornerShape(14.dp)

    TranslucentCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .testTag("cash_flow_card"),
        cornerRadius = BentoCardDefaults.CornerRadius
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                )
        ) {
            val isNetOverviewExpanded = expandedMode == CashFlowDetailMode.NET_OVERVIEW

            // Clickable Header Row for Net Cash Flow & Savings Overview (no circular ripple blob)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { netHeaderCoords.coords = it }
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val next = if (isNetOverviewExpanded) null else CashFlowDetailMode.NET_OVERVIEW
                        expandedMode = next
                        if (next != null) expansionRequestId++
                    }
                    .testTag("cash_flow_header_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "ক্যাশ ফ্লো তুলনা" else "Cash Flow Comparison",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = if (isBn) "আয়, ব্যয় বা নিট সারসংক্ষেপ দেখতে ট্যাপ করুন" else "Tap Income, Expenses, or Net badge for details",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                            fontSize = 11.sp
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                netColor.copy(
                                    alpha = if (isNetOverviewExpanded) {
                                        if (isDark) 0.26f else 0.18f
                                    } else {
                                        if (isDark) 0.18f else 0.12f
                                    }
                                )
                            )
                            .border(
                                width = if (isNetOverviewExpanded) 1.dp else 0.75.dp,
                                color = netColor.copy(alpha = if (isNetOverviewExpanded) 0.48f else 0.28f),
                                shape = CircleShape
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${if (isBn) "নিট: " else "Net: "}${CurrencyFormatter.format(net, currencySymbol, showSign = true, language = language)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = netColor,
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }

                    Icon(
                        imageVector = if (isNetOverviewExpanded) {
                            Icons.Default.KeyboardArrowUp
                        } else {
                            Icons.AutoMirrored.Filled.KeyboardArrowRight
                        },
                        contentDescription = if (isBn) "ক্যাশ ফ্লো বিস্তারিত" else "Cash Flow Details",
                        tint = if (isNetOverviewExpanded) netColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Distinct Net Cash Flow & Savings Overview Panel when Header / Net Badge is clicked
            AnimatedVisibility(
                visible = isNetOverviewExpanded,
                modifier = Modifier.onGloballyPositioned { netPanelCoords.coords = it },
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(tween(200)),
                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(140))
            ) {
                val savingsRateStr = if (isBn) {
                    "${CurrencyFormatter.convertToBanglaDigits(savingsRatePct.toString())}%"
                } else {
                    "$savingsRatePct%"
                }
                val expRatioStr = if (isBn) {
                    "${CurrencyFormatter.convertToBanglaDigits(expenseToIncomePct.toString())}%"
                } else {
                    "$expenseToIncomePct%"
                }
                val totalTxCount = incomeCount + expenseCount
                val totalTxStr = if (isBn) {
                    "${CurrencyFormatter.convertToBanglaDigits(totalTxCount.toString())}টি মোট লেনদেন"
                } else {
                    if (totalTxCount == 1) "1 total transaction" else "$totalTxCount total transactions"
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(panelBg)
                        .border(1.dp, netColor.copy(alpha = if (isDark) 0.35f else 0.25f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                        .testTag("cash_flow_breakdown_panel"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBn) "নিট প্রবাহ ও সঞ্চয় সারসংক্ষেপ" else "Net Cash Flow & Savings Overview",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = netColor,
                                fontSize = 12.sp
                            )
                        )
                        Text(
                            text = if (isBn) dateRange.formattedDisplayBn else dateRange.formattedDisplay,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                                fontSize = 10.5.sp
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(netColor.copy(alpha = if (isDark) 0.14f else 0.09f))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (net >= 0) {
                                    if (isBn) "নিট উদ্বৃত্ত" else "Net Surplus"
                                } else {
                                    if (isBn) "নিট ঘাটতি" else "Net Deficit"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                    fontSize = 10.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = CurrencyFormatter.format(net, currencySymbol, showSign = true, language = language),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = netColor,
                                    fontFeatureSettings = "tnum",
                                    fontSize = 12.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = totalTxStr,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                                    fontSize = 10.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(themeAccentTint.copy(alpha = if (isDark) 0.14f else 0.09f))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isBn) "সঞ্চয়ের হার" else "Savings Rate",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                    fontSize = 10.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (income > 0.0) savingsRateStr else if (isBn) "প্রযোজ্য নয়" else "N/A",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFeatureSettings = "tnum",
                                    fontSize = 12.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (income > 0.0) {
                                    if (isBn) "আয়ের $expRatioStr ব্যয়" else "$expRatioStr of income spent"
                                } else {
                                    if (isBn) "আয় রেকর্ড নেই" else "No income recorded"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                                    fontSize = 10.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val allReportLabel = if (isBn) "এই সময়ের সব লেনদেন দেখুন" else "View All Period Transactions"
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(themeAccentTint.copy(alpha = if (isDark) 0.20f else 0.12f))
                            .border(
                                width = 1.dp,
                                color = themeAccentTint.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                openCashFlowReport(CashFlowDetailMode.NET_OVERVIEW)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("cash_flow_open_all_report_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = allReportLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = themeAccentTint,
                                    fontSize = 11.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = allReportLabel,
                                tint = themeAccentTint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // =========================================================================
                // 1. Clickable Income Row (#10B981) + Dedicated Income Details Panel
                // =========================================================================
                val isIncomeExpanded = expandedMode == CashFlowDetailMode.INCOME
                val incomeRowBg by animateColorAsState(
                    targetValue = if (isIncomeExpanded) {
                        incomeColor.copy(alpha = if (isDark) 0.16f else 0.10f)
                    } else {
                        rowBg
                    },
                    animationSpec = tween(180),
                    label = "cash_flow_income_row_bg"
                )
                val incomeRowBorder by animateColorAsState(
                    targetValue = if (isIncomeExpanded) {
                        incomeColor.copy(alpha = 0.45f)
                    } else {
                        rowBorder
                    },
                    animationSpec = tween(180),
                    label = "cash_flow_income_row_border"
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { incomeRowCoords.coords = it }
                            .clip(rowShape)
                            .background(incomeRowBg)
                            .border(
                                width = if (isIncomeExpanded) 1.25.dp else 1.dp,
                                color = incomeRowBorder,
                                shape = rowShape
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                val next = if (isIncomeExpanded) null else CashFlowDetailMode.INCOME
                                expandedMode = next
                                if (next != null) expansionRequestId++
                            }
                            .testTag("cash_flow_income_row")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(incomeColor)
                                    )
                                    Text(
                                        text = if (isBn) "মোট আয়" else "Income",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    val incCntText = if (isBn) {
                                        "(${CurrencyFormatter.convertToBanglaDigits(incomeCount.toString())}টি)"
                                    } else {
                                        "($incomeCount tx)"
                                    }
                                    Text(
                                        text = incCntText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f)
                                        )
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = CurrencyFormatter.format(income, currencySymbol, language = language),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = incomeColor,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                    Icon(
                                        imageVector = if (isIncomeExpanded) {
                                            Icons.Default.KeyboardArrowUp
                                        } else {
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight
                                        },
                                        contentDescription = if (isBn) "আয়ের বিবরণ" else "Income details",
                                        tint = incomeColor.copy(alpha = if (isIncomeExpanded) 0.95f else 0.75f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(7.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(4.5.dp))
                                    .background(trackBg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction = incomeFraction)
                                        .height(9.dp)
                                        .clip(RoundedCornerShape(4.5.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(incomeColor, incomeEndColor)
                                            )
                                        )
                                )
                            }
                        }
                    }

                    // Expandable Income-Specific Detail Panel
                    AnimatedVisibility(
                        visible = isIncomeExpanded,
                        modifier = Modifier.onGloballyPositioned { incomePanelCoords.coords = it },
                        enter = expandVertically(
                            animationSpec = spring(
                                dampingRatio = 0.88f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) + fadeIn(tween(200)),
                        exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(140))
                    ) {
                        val incomeShareStr = if (isBn) {
                            "${CurrencyFormatter.convertToBanglaDigits(incomeSharePct.toString())}%"
                        } else {
                            "$incomeSharePct%"
                        }
                        val incomeTxDetailStr = if (isBn) {
                            "${CurrencyFormatter.convertToBanglaDigits(incomeCount.toString())}টি আয়ের লেনদেন"
                        } else {
                            if (incomeCount == 1) "1 income transaction" else "$incomeCount income transactions"
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(panelBg)
                                .border(
                                    width = 1.dp,
                                    color = incomeColor.copy(alpha = if (isDark) 0.35f else 0.25f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(12.dp)
                                .testTag("cash_flow_breakdown_panel"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBn) "আয়ের বিস্তারিত বিশ্লেষণ" else "Income Breakdown",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = incomeColor,
                                        fontSize = 12.sp
                                    )
                                )
                                Text(
                                    text = if (isBn) dateRange.formattedDisplayBn else dateRange.formattedDisplay,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                                        fontSize = 10.5.sp
                                    )
                                )
                            }

                            // Income-Specific Metric Tiles (Total Income & Count | Flow Share & Average per Tx)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(incomeColor.copy(alpha = if (isDark) 0.14f else 0.09f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (isBn) "মোট আয়" else "Total Income",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                            fontSize = 10.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = CurrencyFormatter.format(income, currencySymbol, language = language),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = incomeColor,
                                            fontFeatureSettings = "tnum",
                                            fontSize = 12.5.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = incomeTxDetailStr,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                                            fontSize = 10.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(incomeColor.copy(alpha = if (isDark) 0.14f else 0.09f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (isBn) "প্রবাহের অংশ ও গড়" else "Flow Share & Avg",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                            fontSize = 10.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isBn) "মোট প্রবাহের $incomeShareStr" else "$incomeShareStr of cash flow",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontFeatureSettings = "tnum",
                                            fontSize = 11.5.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isBn) {
                                            "গড়: ${CurrencyFormatter.format(avgIncomePerTx, currencySymbol, language = language)}"
                                        } else {
                                            "Avg: ${CurrencyFormatter.format(avgIncomePerTx, currencySymbol, language = language)} / tx"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                                            fontFeatureSettings = "tnum",
                                            fontSize = 10.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Top Income Categories / Sources Breakdown
                            if (incomeSlices.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    incomeSlices.forEach { slice ->
                                        val pctStr = if (isBn) {
                                            "${CurrencyFormatter.convertToBanglaDigits(slice.percentageOfType.roundToInt().toString())}%"
                                        } else {
                                            "${slice.percentageOfType.roundToInt()}%"
                                        }
                                        val cntStr = if (isBn) {
                                            "${CurrencyFormatter.convertToBanglaDigits(slice.count.toString())}টি"
                                        } else {
                                            "${slice.count} tx"
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(incomeColor)
                                                    )
                                                    Spacer(modifier = Modifier.width(7.dp))
                                                    Text(
                                                        text = slice.displayName,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            fontSize = 12.sp
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "($cntStr • $pctStr)",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                                                            fontSize = 10.5.sp,
                                                            fontFeatureSettings = "tnum"
                                                        )
                                                    )
                                                }
                                                Text(
                                                    text = CurrencyFormatter.format(slice.amount, currencySymbol, language = language),
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = incomeColor,
                                                        fontFeatureSettings = "tnum",
                                                        fontSize = 12.sp
                                                    )
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(
                                                        if (isDark) Color.White.copy(alpha = 0.08f)
                                                        else Color(0xFFE2E8F0)
                                                    )
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth((slice.percentageOfType / 100f).coerceIn(0.03f, 1f))
                                                        .height(4.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(incomeColor)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = if (isBn) "এই সময়ে কোনো আয়ের লেনদেন নেই" else "No income transactions in this period",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                                        fontSize = 11.5.sp
                                    )
                                )
                            }

                            // Income Report Action Pill
                            val incomeReportLabel = if (isBn) "আয়ের পূর্ণাঙ্গ রিপোর্ট দেখুন" else "View Income Report"
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .background(incomeColor.copy(alpha = if (isDark) 0.20f else 0.12f))
                                    .border(
                                        width = 1.dp,
                                        color = incomeColor.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        openCashFlowReport(CashFlowDetailMode.INCOME)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("cash_flow_open_income_report_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = incomeReportLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = incomeColor,
                                            fontSize = 11.5.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = incomeReportLabel,
                                        tint = incomeColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // =========================================================================
                // 2. Clickable Expense Row (#EF4444 / #DC2626) + Dedicated Expense Details Panel
                // =========================================================================
                val isExpenseExpanded = expandedMode == CashFlowDetailMode.EXPENSES
                val expenseRowBg by animateColorAsState(
                    targetValue = if (isExpenseExpanded) {
                        expenseColor.copy(alpha = if (isDark) 0.16f else 0.10f)
                    } else {
                        rowBg
                    },
                    animationSpec = tween(180),
                    label = "cash_flow_expense_row_bg"
                )
                val expenseRowBorder by animateColorAsState(
                    targetValue = if (isExpenseExpanded) {
                        expenseColor.copy(alpha = 0.45f)
                    } else {
                        rowBorder
                    },
                    animationSpec = tween(180),
                    label = "cash_flow_expense_row_border"
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { expenseRowCoords.coords = it }
                            .clip(rowShape)
                            .background(expenseRowBg)
                            .border(
                                width = if (isExpenseExpanded) 1.25.dp else 1.dp,
                                color = expenseRowBorder,
                                shape = rowShape
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                val next = if (isExpenseExpanded) null else CashFlowDetailMode.EXPENSES
                                expandedMode = next
                                if (next != null) expansionRequestId++
                            }
                            .testTag("cash_flow_expense_row")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(expenseColor)
                                    )
                                    Text(
                                        text = if (isBn) "মোট ব্যয়" else "Expenses",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    val expCntText = if (isBn) {
                                        "(${CurrencyFormatter.convertToBanglaDigits(expenseCount.toString())}টি)"
                                    } else {
                                        "($expenseCount tx)"
                                    }
                                    Text(
                                        text = expCntText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f)
                                        )
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = CurrencyFormatter.format(expense, currencySymbol, language = language),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = expenseColor,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                    Icon(
                                        imageVector = if (isExpenseExpanded) {
                                            Icons.Default.KeyboardArrowUp
                                        } else {
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight
                                        },
                                        contentDescription = if (isBn) "ব্যয়ের বিবরণ" else "Expense details",
                                        tint = expenseColor.copy(alpha = if (isExpenseExpanded) 0.95f else 0.75f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(7.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(4.5.dp))
                                    .background(trackBg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction = expenseFraction)
                                        .height(9.dp)
                                        .clip(RoundedCornerShape(4.5.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(expenseColor, expenseEndColor)
                                            )
                                        )
                                )
                            }
                        }
                    }

                    // Expandable Expense-Specific Detail Panel
                    AnimatedVisibility(
                        visible = isExpenseExpanded,
                        modifier = Modifier.onGloballyPositioned { expensePanelCoords.coords = it },
                        enter = expandVertically(
                            animationSpec = spring(
                                dampingRatio = 0.88f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) + fadeIn(tween(200)),
                        exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(140))
                    ) {
                        val expRatioStr = if (isBn) {
                            "${CurrencyFormatter.convertToBanglaDigits(expenseToIncomePct.toString())}%"
                        } else {
                            "$expenseToIncomePct%"
                        }
                        val expenseShareStr = if (isBn) {
                            "${CurrencyFormatter.convertToBanglaDigits(expenseSharePct.toString())}%"
                        } else {
                            "$expenseSharePct%"
                        }
                        val expenseTxDetailStr = if (isBn) {
                            "${CurrencyFormatter.convertToBanglaDigits(expenseCount.toString())}টি ব্যয়ের লেনদেন"
                        } else {
                            if (expenseCount == 1) "1 expense transaction" else "$expenseCount expense transactions"
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(panelBg)
                                .border(
                                    width = 1.dp,
                                    color = expenseColor.copy(alpha = if (isDark) 0.35f else 0.25f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(12.dp)
                                .testTag("cash_flow_breakdown_panel"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBn) "ব্যয়ের বিস্তারিত বিশ্লেষণ" else "Expense Breakdown",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = expenseColor,
                                        fontSize = 12.sp
                                    )
                                )
                                Text(
                                    text = if (isBn) dateRange.formattedDisplayBn else dateRange.formattedDisplay,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                                        fontSize = 10.5.sp
                                    )
                                )
                            }

                            // Expense-Specific Metric Tiles (Total Expenses & Count | Income Ratio / Share & Avg per Tx)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(expenseColor.copy(alpha = if (isDark) 0.14f else 0.09f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (isBn) "মোট ব্যয়" else "Total Expenses",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                            fontSize = 10.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = CurrencyFormatter.format(expense, currencySymbol, language = language),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = expenseColor,
                                            fontFeatureSettings = "tnum",
                                            fontSize = 12.5.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = expenseTxDetailStr,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                                            fontSize = 10.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(expenseColor.copy(alpha = if (isDark) 0.14f else 0.09f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (income > 0.0) {
                                            if (isBn) "আয়ের তুলনায় ব্যয়" else "Share of Income"
                                        } else {
                                            if (isBn) "প্রবাহের অংশ ও গড়" else "Flow Share & Avg"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                                            fontSize = 10.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (income > 0.0) {
                                            if (isBn) "আয়ের $expRatioStr" else "$expRatioStr of income"
                                        } else {
                                            if (isBn) "মোট প্রবাহের $expenseShareStr" else "$expenseShareStr of cash flow"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontFeatureSettings = "tnum",
                                            fontSize = 11.5.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isBn) {
                                            "গড়: ${CurrencyFormatter.format(avgExpensePerTx, currencySymbol, language = language)}"
                                        } else {
                                            "Avg: ${CurrencyFormatter.format(avgExpensePerTx, currencySymbol, language = language)} / tx"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f),
                                            fontFeatureSettings = "tnum",
                                            fontSize = 10.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Top Expense Categories Breakdown
                            if (expenseSlices.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    expenseSlices.forEach { slice ->
                                        val pctStr = if (isBn) {
                                            "${CurrencyFormatter.convertToBanglaDigits(slice.percentageOfType.roundToInt().toString())}%"
                                        } else {
                                            "${slice.percentageOfType.roundToInt()}%"
                                        }
                                        val cntStr = if (isBn) {
                                            "${CurrencyFormatter.convertToBanglaDigits(slice.count.toString())}টি"
                                        } else {
                                            "${slice.count} tx"
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(expenseColor)
                                                    )
                                                    Spacer(modifier = Modifier.width(7.dp))
                                                    Text(
                                                        text = slice.displayName,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            fontSize = 12.sp
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "($cntStr • $pctStr)",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                                                            fontSize = 10.5.sp,
                                                            fontFeatureSettings = "tnum"
                                                        )
                                                    )
                                                }
                                                Text(
                                                    text = CurrencyFormatter.format(slice.amount, currencySymbol, language = language),
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = expenseColor,
                                                        fontFeatureSettings = "tnum",
                                                        fontSize = 12.sp
                                                    )
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(
                                                        if (isDark) Color.White.copy(alpha = 0.08f)
                                                        else Color(0xFFE2E8F0)
                                                    )
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth((slice.percentageOfType / 100f).coerceIn(0.03f, 1f))
                                                        .height(4.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(expenseColor)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = if (isBn) "এই সময়ে কোনো ব্যয়ের লেনদেন নেই" else "No expense transactions in this period",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                                        fontSize = 11.5.sp
                                    )
                                )
                            }

                            // Expense Report Action Pill
                            val expenseReportLabel = if (isBn) "ব্যয়ের পূর্ণাঙ্গ রিপোর্ট দেখুন" else "View Expense Report"
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .background(expenseColor.copy(alpha = if (isDark) 0.20f else 0.12f))
                                    .border(
                                        width = 1.dp,
                                        color = expenseColor.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        openCashFlowReport(CashFlowDetailMode.EXPENSES)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("cash_flow_open_expense_report_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = expenseReportLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = expenseColor,
                                            fontSize = 11.5.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = expenseReportLabel,
                                        tint = expenseColor,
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

    fallbackReportSheetMode?.let { mode ->
        CashFlowReportModalSheet(
            initialMode = mode,
            transactions = transactions,
            categories = categories,
            accounts = accounts,
            dateRange = dateRange,
            currencySymbol = currencySymbol,
            language = language,
            onDismiss = { fallbackReportSheetMode = null }
        )
    }
}

private data class CashFlowPeriodStats(
    val income: Double,
    val expense: Double,
    val net: Double,
    val incomeCount: Int,
    val expenseCount: Int,
    val incomeSlices: List<CashFlowCategorySlice>,
    val expenseSlices: List<CashFlowCategorySlice>
)



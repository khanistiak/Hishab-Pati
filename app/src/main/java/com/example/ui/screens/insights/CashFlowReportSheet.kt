package com.example.ui.screens.insights

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AppLanguage
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CategoryIcon
import com.example.ui.components.TranslucentCard
import com.example.ui.screens.transaction.DisableSheetForceDark
import com.example.ui.screens.transaction.SheetHeaderCircleActionButton
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.theme.semanticExpenseButtonGradient
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticExpenseEndColor
import com.example.ui.theme.semanticIncomeButtonGradient
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.theme.semanticIncomeEndColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import kotlin.math.roundToInt

private data class CashFlowReportCategorySlice(
    val categoryName: String,
    val displayName: String,
    val amount: Double,
    val count: Int,
    val percentageOfType: Float,
    val iconName: String,
    val colorHex: String,
    val isIncome: Boolean
)

private data class CashFlowReportComputedData(
    val totalIncome: Double,
    val totalExpense: Double,
    val net: Double,
    val incomeCount: Int,
    val expenseCount: Int,
    val incomeSlices: List<CashFlowReportCategorySlice>,
    val expenseSlices: List<CashFlowReportCategorySlice>,
    val incomeTransactions: List<TransactionEntity>,
    val expenseTransactions: List<TransactionEntity>,
    val allFlowTransactions: List<TransactionEntity>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashFlowReportModalSheet(
    initialMode: CashFlowDetailMode,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    dateRange: InsightsDateRange,
    currencySymbol: String,
    language: AppLanguage,
    enableSubcategories: Boolean = true,
    onDismiss: () -> Unit,
    onTransactionClick: ((TransactionEntity) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val isBn = language == AppLanguage.BANGLA
    val incomeColor = semanticIncomeColor(isDark)
    val incomeEndColor = semanticIncomeEndColor(isDark)
    val expenseColor = semanticExpenseColor(isDark)
    val expenseEndColor = semanticExpenseEndColor(isDark)

    val themePrimary = MaterialTheme.colorScheme.primary
    val themeSecondary = MaterialTheme.colorScheme.secondary
    val themeOption = LocalThemeColorOption.current
    val isRoyalIndigo = themeOption.isRoyalIndigoSignature()
    val themeAccentTint = remember(themePrimary, isDark) {
        if (isDark) lerp(themePrimary, Color.White, 0.32f) else themePrimary
    }
    val themeGradient = remember(themePrimary, themeSecondary) {
        Brush.linearGradient(colors = listOf(themePrimary, themeSecondary))
    }

    var activeMode by remember(initialMode, dateRange) { mutableStateOf(initialMode) }
    var selectedCategoryFilter by remember(activeMode, dateRange) {
        mutableStateOf<Pair<String, Boolean>?>(null)
    }

    val sheetContainerColor = remember(isDark, isRoyalIndigo, themePrimary) {
        if (isDark) {
            if (isRoyalIndigo) Color(0xFF0F1424) else lerp(Color(0xFF10151C), themePrimary, 0.08f)
        } else {
            if (isRoyalIndigo) Color(0xFFF6F7FE) else lerp(Color(0xFFF8FAFC), themePrimary, 0.04f)
        }
    }
    val glassPanelBg = remember(isDark, isRoyalIndigo, themePrimary) {
        if (isDark) {
            val base = if (isRoyalIndigo) Color(0xFF1E293B) else lerp(Color(0xFF1E293B), themePrimary, 0.08f)
            base.copy(alpha = 0.66f)
        } else {
            val base = if (isRoyalIndigo) Color.White else lerp(Color.White, themePrimary, 0.03f)
            base.copy(alpha = 0.86f)
        }
    }
    val glassPanelBorder = remember(isDark, isRoyalIndigo, themePrimary) {
        if (isDark) {
            if (isRoyalIndigo) Color.White.copy(alpha = 0.12f) else themePrimary.copy(alpha = 0.24f)
        } else {
            if (isRoyalIndigo) Color.White.copy(alpha = 0.92f) else themePrimary.copy(alpha = 0.16f)
        }
    }
    val trackBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0).copy(alpha = 0.78f)

    val reportData = remember(transactions, categories, dateRange, language) {
        val periodTxs = transactions
            .filter { !InsightsCalculator.isTransfer(it) && it.timestamp in dateRange.startMillis..dateRange.endMillis }
            .sortedByDescending { it.timestamp }
        val incTxs = periodTxs.filter { InsightsCalculator.isIncome(it) }
        val expTxs = periodTxs.filter { InsightsCalculator.isExpense(it) }
        val allFlow = periodTxs.filter { InsightsCalculator.isIncome(it) || InsightsCalculator.isExpense(it) }

        val incTotal = incTxs.sumOf { it.amount }
        val expTotal = expTxs.sumOf { it.amount }
        val defaultIncCat = if (isBn) "সাধারণ আয়" else "General Income"
        val defaultExpCat = if (isBn) "সাধারণ ব্যয়" else "General Expense"

        val incBase = incTotal.coerceAtLeast(1.0)
        val incSlices = incTxs
            .groupBy { it.category.ifBlank { defaultIncCat } }
            .map { (catName, txs) ->
                val catEntity = categories.firstOrNull { it.name.equals(catName, ignoreCase = true) }
                val sum = txs.sumOf { it.amount }
                CashFlowReportCategorySlice(
                    categoryName = catName,
                    displayName = catEntity?.getDisplayName(language) ?: catName,
                    amount = sum,
                    count = txs.size,
                    percentageOfType = ((sum / incBase) * 100.0).toFloat(),
                    iconName = catEntity?.iconName?.ifBlank { null } ?: "trending_up",
                    colorHex = catEntity?.colorHex?.ifBlank { null } ?: "#10B981",
                    isIncome = true
                )
            }
            .sortedByDescending { it.amount }

        val expBase = expTotal.coerceAtLeast(1.0)
        val expSlices = expTxs
            .groupBy { it.category.ifBlank { defaultExpCat } }
            .map { (catName, txs) ->
                val catEntity = categories.firstOrNull { it.name.equals(catName, ignoreCase = true) }
                val sum = txs.sumOf { it.amount }
                CashFlowReportCategorySlice(
                    categoryName = catName,
                    displayName = catEntity?.getDisplayName(language) ?: catName,
                    amount = sum,
                    count = txs.size,
                    percentageOfType = ((sum / expBase) * 100.0).toFloat(),
                    iconName = catEntity?.iconName?.ifBlank { null } ?: "category",
                    colorHex = catEntity?.colorHex?.ifBlank { null } ?: "#F43F5E",
                    isIncome = false
                )
            }
            .sortedByDescending { it.amount }

        CashFlowReportComputedData(
            totalIncome = incTotal,
            totalExpense = expTotal,
            net = incTotal - expTotal,
            incomeCount = incTxs.size,
            expenseCount = expTxs.size,
            incomeSlices = incSlices,
            expenseSlices = expSlices,
            incomeTransactions = incTxs,
            expenseTransactions = expTxs,
            allFlowTransactions = allFlow
        )
    }

    val netColor = if (reportData.net >= 0) incomeColor else expenseColor
    val maxComparison = maxOf(reportData.totalIncome, reportData.totalExpense).coerceAtLeast(1.0)
    val animatedIncomeFraction by animateFloatAsState(
        targetValue = (reportData.totalIncome / maxComparison).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "cash_flow_sheet_income_bar"
    )
    val animatedExpenseFraction by animateFloatAsState(
        targetValue = (reportData.totalExpense / maxComparison).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "cash_flow_sheet_expense_bar"
    )

    val totalFlowVolume = reportData.totalIncome + reportData.totalExpense
    val incomeSharePct = if (totalFlowVolume > 0.0) ((reportData.totalIncome / totalFlowVolume) * 100.0).roundToInt() else 0
    val expenseSharePct = if (totalFlowVolume > 0.0) ((reportData.totalExpense / totalFlowVolume) * 100.0).roundToInt() else 0
    val savingsRatePct = if (reportData.totalIncome > 0.0) ((reportData.net / reportData.totalIncome) * 100.0).roundToInt() else 0
    val expenseToIncomePct = if (reportData.totalIncome > 0.0) {
        ((reportData.totalExpense / reportData.totalIncome) * 100.0).roundToInt()
    } else if (reportData.totalExpense > 0.0) {
        100
    } else {
        0
    }

    val activeBaseTransactions = when (activeMode) {
        CashFlowDetailMode.NET_OVERVIEW -> reportData.allFlowTransactions
        CashFlowDetailMode.INCOME -> reportData.incomeTransactions
        CashFlowDetailMode.EXPENSES -> reportData.expenseTransactions
    }
    val matchingTransactions = remember(activeBaseTransactions, selectedCategoryFilter, isBn) {
        val filter = selectedCategoryFilter
        if (filter == null) {
            activeBaseTransactions
        } else {
            val (catName, filterIncome) = filter
            val defaultIncCat = if (isBn) "সাধারণ আয়" else "General Income"
            val defaultExpCat = if (isBn) "সাধারণ ব্যয়" else "General Expense"
            activeBaseTransactions.filter { tx ->
                val isTxIncome = InsightsCalculator.isIncome(tx)
                val resolvedCat = tx.category.ifBlank { if (isTxIncome) defaultIncCat else defaultExpCat }
                isTxIncome == filterIncome && resolvedCat.equals(catName, ignoreCase = true)
            }
        }
    }

    val headerAccentColor = when (activeMode) {
        CashFlowDetailMode.NET_OVERVIEW -> themeAccentTint
        CashFlowDetailMode.INCOME -> incomeColor
        CashFlowDetailMode.EXPENSES -> expenseColor
    }
    val headerIcon = when (activeMode) {
        CashFlowDetailMode.NET_OVERVIEW -> Icons.Default.AccountBalanceWallet
        CashFlowDetailMode.INCOME -> Icons.Default.TrendingUp
        CashFlowDetailMode.EXPENSES -> Icons.Default.TrendingDown
    }
    val sheetTitle = when (activeMode) {
        CashFlowDetailMode.NET_OVERVIEW -> if (isBn) "ক্যাশ ফ্লো রিপোর্ট" else "Cash Flow Report"
        CashFlowDetailMode.INCOME -> if (isBn) "আয় প্রবাহ রিপোর্ট" else "Income Flow Report"
        CashFlowDetailMode.EXPENSES -> if (isBn) "ব্যয় প্রবাহ রিপোর্ট" else "Expense Flow Report"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetContainerColor,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
            )
        },
        modifier = Modifier.testTag("cash_flow_report_modal_sheet")
    ) {
        DisableSheetForceDark()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 760.dp)
        ) {
            // Sticky Header + Flow Mode Switcher
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(headerAccentColor.copy(alpha = if (isDark) 0.18f else 0.12f))
                                .border(
                                    width = 1.dp,
                                    color = headerAccentColor.copy(alpha = 0.32f),
                                    shape = RoundedCornerShape(13.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = headerIcon,
                                contentDescription = null,
                                tint = headerAccentColor,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sheetTitle,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = themeAccentTint,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isBn) dateRange.formattedDisplayBn else dateRange.formattedDisplay,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    SheetHeaderCircleActionButton(
                        icon = Icons.Default.Close,
                        contentDescription = if (isBn) "বন্ধ করুন" else "Close",
                        isDark = isDark,
                        onClick = onDismiss,
                        testTag = "cash_flow_report_close_btn"
                    )
                }

                // Interactive Flow Mode Pills (Net Overview | Income | Expenses)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(glassPanelBg)
                        .border(1.dp, glassPanelBorder, CircleShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val modes = listOf(
                        CashFlowDetailMode.NET_OVERVIEW to (if (isBn) "নিট প্রবাহ" else "Net Overview"),
                        CashFlowDetailMode.INCOME to (if (isBn) "আয়" else "Income"),
                        CashFlowDetailMode.EXPENSES to (if (isBn) "ব্যয়" else "Expenses")
                    )
                    modes.forEach { (mode, label) ->
                        val isSelected = activeMode == mode
                        val pillBrush = when {
                            !isSelected -> null
                            mode == CashFlowDetailMode.INCOME -> semanticIncomeButtonGradient(isDark)
                            mode == CashFlowDetailMode.EXPENSES -> semanticExpenseButtonGradient(isDark)
                            else -> themeGradient
                        }
                        val textColor by animateColorAsState(
                            targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                            animationSpec = tween(160),
                            label = "cash_flow_sheet_tab_text_${mode.name}"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .then(
                                    if (pillBrush != null) {
                                        Modifier.background(pillBrush, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    activeMode = mode
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("cash_flow_report_tab_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = textColor,
                                    fontSize = 12.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .testTag("cash_flow_report_scroll_list"),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Hero Cash Flow Analytics Card (Net Surplus/Deficit, Income vs Expense Bar, Savings & Expense Ratio)
                item(key = "cash_flow_report_summary") {
                    TranslucentCard(
                        cornerRadius = BentoCardDefaults.CompactCornerRadius,
                        isDarkTheme = isDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cash_flow_report_summary_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Net Surplus / Deficit Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (reportData.net >= 0) {
                                            if (isBn) "নিট উদ্বৃত্ত" else "Net Surplus"
                                        } else {
                                            if (isBn) "নিট ঘাটতি" else "Net Deficit"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = CurrencyFormatter.format(
                                            reportData.net,
                                            currencySymbol,
                                            showSign = true,
                                            language = language
                                        ),
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = netColor,
                                            fontSize = 24.sp,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }

                                val savingsBadgeLabel = if (reportData.totalIncome > 0.0) {
                                    val pctTxt = CurrencyFormatter.formatPercent(savingsRatePct, language)
                                    if (reportData.net >= 0) {
                                        if (isBn) "সঞ্চয় $pctTxt" else "$pctTxt saved"
                                    } else {
                                        if (isBn) "ঘাটতি $pctTxt" else "$pctTxt net"
                                    }
                                } else if (reportData.totalExpense > 0.0) {
                                    if (isBn) "আয় রেকর্ড নেই" else "No income"
                                } else {
                                    if (isBn) "লেনদেন নেই" else "No activity"
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = netColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                                    border = BorderStroke(1.dp, netColor.copy(alpha = 0.30f))
                                ) {
                                    Text(
                                        text = savingsBadgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = netColor,
                                            fontSize = 11.5.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            // Income vs Expenses Comparison Bars
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Total Income bar
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(incomeColor)
                                            )
                                            Text(
                                                text = if (isBn) "মোট আয়" else "Total Income",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 12.5.sp
                                                )
                                            )
                                            Text(
                                                text = if (isBn) {
                                                    "(${CurrencyFormatter.convertToBanglaDigits(reportData.incomeCount.toString())}টি)"
                                                } else {
                                                    "(${reportData.incomeCount} tx)"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontSize = 11.sp
                                                )
                                            )
                                        }
                                        Text(
                                            text = CurrencyFormatter.format(reportData.totalIncome, currencySymbol, language = language),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = incomeColor,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(9.dp)
                                            .clip(RoundedCornerShape(4.5.dp))
                                            .background(trackBg)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction = animatedIncomeFraction)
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

                                // Total Expenses bar
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(expenseColor)
                                            )
                                            Text(
                                                text = if (isBn) "মোট ব্যয়" else "Total Expenses",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 12.5.sp
                                                )
                                            )
                                            Text(
                                                text = if (isBn) {
                                                    "(${CurrencyFormatter.convertToBanglaDigits(reportData.expenseCount.toString())}টি)"
                                                } else {
                                                    "(${reportData.expenseCount} tx)"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontSize = 11.sp
                                                )
                                            )
                                        }
                                        Text(
                                            text = CurrencyFormatter.format(reportData.totalExpense, currencySymbol, language = language),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = expenseColor,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(9.dp)
                                            .clip(RoundedCornerShape(4.5.dp))
                                            .background(trackBg)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction = animatedExpenseFraction)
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

                                // Split Flow Share Indicator
                                if (totalFlowVolume > 0.0) {
                                    val incWeight = (reportData.totalIncome / totalFlowVolume).toFloat().coerceIn(0f, 1f)
                                    val expWeight = (1f - incWeight).coerceIn(0f, 1f)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(CircleShape)
                                                .background(trackBg)
                                        ) {
                                            if (incWeight > 0f) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(incWeight)
                                                        .height(5.dp)
                                                        .background(incomeColor)
                                                )
                                            }
                                            if (expWeight > 0f) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(expWeight)
                                                        .height(5.dp)
                                                        .background(expenseColor)
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (isBn) {
                                                    "আয় ${CurrencyFormatter.formatPercent(incomeSharePct, language)}"
                                                } else {
                                                    "${CurrencyFormatter.formatPercent(incomeSharePct, language)} Income share"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = incomeColor,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 10.5.sp,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                            Text(
                                                text = if (isBn) {
                                                    "ব্যয় ${CurrencyFormatter.formatPercent(expenseSharePct, language)}"
                                                } else {
                                                    "${CurrencyFormatter.formatPercent(expenseSharePct, language)} Expense share"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = expenseColor,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 10.5.sp,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            // 3 Metric Tiles: Savings Rate | Expense-to-Income Ratio | Avg per Transaction
                            val avgPerTxAmount = when (activeMode) {
                                CashFlowDetailMode.INCOME -> if (reportData.incomeCount > 0) reportData.totalIncome / reportData.incomeCount else 0.0
                                CashFlowDetailMode.EXPENSES -> if (reportData.expenseCount > 0) reportData.totalExpense / reportData.expenseCount else 0.0
                                CashFlowDetailMode.NET_OVERVIEW -> {
                                    val totalTx = reportData.incomeCount + reportData.expenseCount
                                    if (totalTx > 0) totalFlowVolume / totalTx else 0.0
                                }
                            }
                            val avgTileTitle = when (activeMode) {
                                CashFlowDetailMode.INCOME -> if (isBn) "গড় আয়" else "Avg Income"
                                CashFlowDetailMode.EXPENSES -> if (isBn) "গড় ব্যয়" else "Avg Expense"
                                CashFlowDetailMode.NET_OVERVIEW -> if (isBn) "গড় লেনদেন" else "Avg / Tx"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CashFlowSheetMetricTile(
                                    label = if (isBn) "সঞ্চয়ের হার" else "Savings Rate",
                                    value = if (reportData.totalIncome > 0.0) {
                                        CurrencyFormatter.formatPercent(savingsRatePct, language)
                                    } else {
                                        if (isBn) "প্রযোজ্য নয়" else "N/A"
                                    },
                                    valueColor = if (reportData.totalIncome > 0.0) netColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    tileBg = netColor.copy(alpha = if (isDark) 0.14f else 0.09f),
                                    modifier = Modifier.weight(1f)
                                )
                                CashFlowSheetMetricTile(
                                    label = if (isBn) "আয়ের তুলনায় ব্যয়" else "Exp / Income",
                                    value = if (reportData.totalIncome > 0.0) {
                                        CurrencyFormatter.formatPercent(expenseToIncomePct, language)
                                    } else if (reportData.totalExpense > 0.0) {
                                        CurrencyFormatter.formatPercent(100, language)
                                    } else {
                                        "—"
                                    },
                                    valueColor = expenseColor,
                                    tileBg = expenseColor.copy(alpha = if (isDark) 0.14f else 0.09f),
                                    modifier = Modifier.weight(1f)
                                )
                                val avgTileColor = when (activeMode) {
                                    CashFlowDetailMode.INCOME -> incomeColor
                                    CashFlowDetailMode.EXPENSES -> expenseColor
                                    CashFlowDetailMode.NET_OVERVIEW -> themeAccentTint
                                }
                                CashFlowSheetMetricTile(
                                    label = avgTileTitle,
                                    value = CurrencyFormatter.format(avgPerTxAmount, currencySymbol, language = language),
                                    valueColor = avgTileColor,
                                    tileBg = avgTileColor.copy(alpha = if (isDark) 0.14f else 0.09f),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 2. Category-by-Category Breakdown
                if (activeMode == CashFlowDetailMode.NET_OVERVIEW || activeMode == CashFlowDetailMode.INCOME) {
                    item(key = "cash_flow_report_income_cats_header") {
                        CashFlowSheetSectionHeader(
                            title = if (isBn) "আয়ের খাতভিত্তিক বিবরণ" else "Income Categories",
                            trailing = CurrencyFormatter.format(reportData.totalIncome, currencySymbol, language = language),
                            accentColor = incomeColor,
                            count = reportData.incomeSlices.size,
                            language = language
                        )
                    }
                    if (reportData.incomeSlices.isEmpty()) {
                        item(key = "cash_flow_report_income_cats_empty") {
                            CashFlowSheetEmptyBanner(
                                message = if (isBn) "এই সময়ে কোনো আয়ের খাত নেই" else "No income categories recorded in this period",
                                containerColor = glassPanelBg,
                                borderColor = glassPanelBorder
                            )
                        }
                    } else {
                        items(
                            items = reportData.incomeSlices,
                            key = { "inc_cat_${it.categoryName}" }
                        ) { slice ->
                            val isSelected = selectedCategoryFilter == (slice.categoryName to true)
                            CashFlowSheetCategoryRow(
                                slice = slice,
                                accentColor = incomeColor,
                                currencySymbol = currencySymbol,
                                language = language,
                                isDark = isDark,
                                isSelected = isSelected,
                                containerBg = glassPanelBg,
                                defaultBorder = glassPanelBorder,
                                trackBg = trackBg,
                                onClick = {
                                    selectedCategoryFilter = if (isSelected) null else (slice.categoryName to true)
                                }
                            )
                        }
                    }
                }

                if (activeMode == CashFlowDetailMode.NET_OVERVIEW || activeMode == CashFlowDetailMode.EXPENSES) {
                    item(key = "cash_flow_report_expense_cats_header") {
                        CashFlowSheetSectionHeader(
                            title = if (isBn) "ব্যয়ের খাতভিত্তিক বিবরণ" else "Expense Categories",
                            trailing = CurrencyFormatter.format(reportData.totalExpense, currencySymbol, language = language),
                            accentColor = expenseColor,
                            count = reportData.expenseSlices.size,
                            language = language
                        )
                    }
                    if (reportData.expenseSlices.isEmpty()) {
                        item(key = "cash_flow_report_expense_cats_empty") {
                            CashFlowSheetEmptyBanner(
                                message = if (isBn) "এই সময়ে কোনো ব্যয়ের খাত নেই" else "No expense categories recorded in this period",
                                containerColor = glassPanelBg,
                                borderColor = glassPanelBorder
                            )
                        }
                    } else {
                        items(
                            items = reportData.expenseSlices,
                            key = { "exp_cat_${it.categoryName}" }
                        ) { slice ->
                            val isSelected = selectedCategoryFilter == (slice.categoryName to false)
                            CashFlowSheetCategoryRow(
                                slice = slice,
                                accentColor = expenseColor,
                                currencySymbol = currencySymbol,
                                language = language,
                                isDark = isDark,
                                isSelected = isSelected,
                                containerBg = glassPanelBg,
                                defaultBorder = glassPanelBorder,
                                trackBg = trackBg,
                                onClick = {
                                    selectedCategoryFilter = if (isSelected) null else (slice.categoryName to false)
                                }
                            )
                        }
                    }
                }

                // 3. Matching Transactions Header + Active Category Filter Clear Chip
                item(key = "cash_flow_report_tx_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val txSectionTitle = when (activeMode) {
                            CashFlowDetailMode.NET_OVERVIEW -> if (isBn) "সংশ্লিষ্ট লেনদেনসমূহ" else "Matching Transactions"
                            CashFlowDetailMode.INCOME -> if (isBn) "আয়ের লেনদেনসমূহ" else "Income Transactions"
                            CashFlowDetailMode.EXPENSES -> if (isBn) "ব্যয়ের লেনদেনসমূহ" else "Expense Transactions"
                        }
                        val txCountText = if (isBn) {
                            "${CurrencyFormatter.convertToBanglaDigits(matchingTransactions.size.toString())}টি"
                        } else {
                            "${matchingTransactions.size}"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = txSectionTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = CircleShape,
                                color = headerAccentColor.copy(alpha = if (isDark) 0.18f else 0.12f)
                            ) {
                                Text(
                                    text = txCountText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = headerAccentColor,
                                        fontSize = 11.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        selectedCategoryFilter?.let { (catName, isInc) ->
                            val chipColor = if (isInc) incomeColor else expenseColor
                            val matchedDisplay = categories.firstOrNull {
                                it.name.equals(catName, ignoreCase = true)
                            }?.getDisplayName(language) ?: catName
                            Surface(
                                onClick = { selectedCategoryFilter = null },
                                shape = CircleShape,
                                color = chipColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                                border = BorderStroke(1.dp, chipColor.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("cash_flow_report_clear_filter_chip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = matchedDisplay,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = chipColor,
                                            fontSize = 11.sp,
                                            fontFamily = bilingualFontFamily(matchedDisplay)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = if (isBn) "ফিল্টার সরান" else "Clear filter",
                                        tint = chipColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Matching Transactions List
                if (matchingTransactions.isEmpty()) {
                    item(key = "cash_flow_report_tx_empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(glassPanelBg)
                                .border(1.dp, glassPanelBorder, RoundedCornerShape(16.dp))
                                .padding(vertical = 24.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = if (isBn) {
                                    "এই সময়ের জন্য কোনো মিল থাকা লেনদেন নেই"
                                } else {
                                    "No matching transactions in this period"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    }
                } else {
                    items(
                        items = matchingTransactions,
                        key = { "cf_tx_${it.id}" }
                    ) { tx ->
                        val isTxIncome = InsightsCalculator.isIncome(tx)
                        val txAccent = if (isTxIncome) incomeColor else expenseColor
                        val defaultCat = if (isTxIncome) {
                            if (isBn) "সাধারণ আয়" else "General Income"
                        } else {
                            if (isBn) "সাধারণ ব্যয়" else "General Expense"
                        }
                        val catKey = tx.category.ifBlank { defaultCat }
                        val catEntity = remember(categories, catKey) {
                            categories.firstOrNull { it.name.equals(catKey, ignoreCase = true) }
                        }
                        val catDisplay = catEntity?.getDisplayName(language) ?: catKey
                        val txIcon = catEntity?.iconName?.ifBlank { null }
                            ?: if (isTxIncome) "trending_up" else "category"
                        val txColorHex = catEntity?.colorHex?.ifBlank { null }
                            ?: if (isTxIncome) "#10B981" else "#F43F5E"
                        val accountName = remember(accounts, tx.accountId, language) {
                            accounts.firstOrNull { it.id == tx.accountId }?.name ?: AppStrings.t("cash", language)
                        }
                        val txTitle = tx.title.ifBlank { catDisplay }
                        val formattedDate = DateFormatter.formatFull(tx.timestamp, language)
                        val metaLine = buildString {
                            append(catDisplay)
                            if (enableSubcategories && tx.subcategory.isNotBlank()) {
                                append(" • ")
                                append(tx.subcategory)
                            }
                            append(" • ")
                            append(accountName)
                        }

                        TranslucentCard(
                            cornerRadius = 16.dp,
                            elevation = 1.5.dp,
                            isDarkTheme = isDark,
                            onClick = if (onTransactionClick != null) {
                                { onTransactionClick(tx) }
                            } else {
                                null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cash_flow_report_tx_${tx.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIcon(
                                    iconName = txIcon,
                                    colorHex = txColorHex,
                                    size = 38.dp
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = txTitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 13.5.sp,
                                            fontFamily = bilingualFontFamily(txTitle)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = metaLine,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.5.sp,
                                            fontFamily = bilingualFontFamily(metaLine)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formattedDate,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                            fontSize = 10.5.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                val signedAmount = if (isTxIncome) tx.amount else -tx.amount
                                Text(
                                    text = CurrencyFormatter.format(
                                        signedAmount,
                                        currencySymbol,
                                        showSign = true,
                                        language = language
                                    ),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        color = txAccent,
                                        fontSize = 13.5.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                item(key = "cash_flow_report_bottom_spacer") {
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }
        }
    }
}

@Composable
private fun CashFlowSheetMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    tileBg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tileBg)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.5.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.ExtraBold,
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
private fun CashFlowSheetSectionHeader(
    title: String,
    trailing: String,
    accentColor: Color,
    count: Int,
    language: AppLanguage
) {
    val isBn = language == AppLanguage.BANGLA
    val countLabel = if (isBn) {
        "${CurrencyFormatter.convertToBanglaDigits(count.toString())}টি খাত"
    } else {
        if (count == 1) "1 category" else "$count categories"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "($countLabel)",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                softWrap = false
            )
        }
        Text(
            text = trailing,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Bold,
                color = accentColor,
                fontSize = 12.5.sp,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
private fun CashFlowSheetCategoryRow(
    slice: CashFlowReportCategorySlice,
    accentColor: Color,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    isSelected: Boolean,
    containerBg: Color,
    defaultBorder: Color,
    trackBg: Color,
    onClick: () -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val pctStr = CurrencyFormatter.formatPercent(slice.percentageOfType, language)
    val cntStr = if (isBn) {
        "${CurrencyFormatter.convertToBanglaDigits(slice.count.toString())}টি"
    } else {
        "${slice.count} tx"
    }
    val rowBg = if (isSelected) accentColor.copy(alpha = if (isDark) 0.18f else 0.11f) else containerBg
    val rowBorder = if (isSelected) accentColor.copy(alpha = 0.55f) else defaultBorder

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(rowBg)
            .border(
                width = if (isSelected) 1.4.dp else 1.dp,
                color = rowBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("cash_flow_report_cat_${slice.categoryName}"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIcon(
                iconName = slice.iconName,
                colorHex = slice.colorHex,
                size = 34.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = slice.displayName,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                        fontFamily = bilingualFontFamily(slice.displayName)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$cntStr • $pctStr",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = CurrencyFormatter.format(slice.amount, currencySymbol, language = language),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor,
                    fontSize = 13.5.sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                softWrap = false
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(trackBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((slice.percentageOfType / 100f).coerceIn(0.03f, 1f))
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor)
            )
        }
    }
}

@Composable
private fun CashFlowSheetEmptyBanner(
    message: String,
    containerColor: Color,
    borderColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        )
    }
}

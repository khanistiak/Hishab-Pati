package com.example.ui.screens.plan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.DebtEntity
import com.example.data.model.AppLanguage
import com.example.data.model.DebtType
import com.example.ui.MainViewModel
import com.example.ui.components.AppMotionSpecs
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.OdometerNumberText
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.emptyStateIllustrationDrift
import com.example.ui.components.pill3DActive
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberMotionEnabled
import com.example.ui.components.rememberOneTimeAnimatedProgress
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.components.segmentedTrackBackground
import com.example.ui.components.segmentedTrackBorder
import com.example.ui.components.selectionScaleFeedback
import com.example.ui.navigation.heroElementSharedBounds
import com.example.ui.navigation.rememberNavigationScopeKey
import com.example.ui.theme.CardBackgroundDark
import com.example.ui.theme.CardBackgroundLight
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.util.AppHaptics
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.LocalHapticsEnabled
import kotlinx.coroutines.flow.distinctUntilChanged
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

fun isDebtAdditionTransaction(
    tx: com.example.data.local.entity.TransactionEntity,
    isPayable: Boolean
): Boolean {
    val isExplicitAddition = tx.type == com.example.data.model.TransactionType.BORROW ||
        tx.type == com.example.data.model.TransactionType.LEND ||
        tx.subcategory.equals("Initial Debt", ignoreCase = true) ||
        tx.subcategory.equals("Borrow More", ignoreCase = true) ||
        tx.subcategory.equals("Lend More", ignoreCase = true) ||
        tx.subcategory.equals("Interest", ignoreCase = true) ||
        tx.category.equals("Interest", ignoreCase = true) ||
        tx.category.equals("Debt / Borrow", ignoreCase = true) ||
        tx.category.equals("Debt / Lend", ignoreCase = true)
    if (isExplicitAddition) return true

    val isExplicitPayment = tx.subcategory.equals("Installment", ignoreCase = true) ||
        tx.subcategory.equals("Final Settlement", ignoreCase = true) ||
        tx.category.equals("Debt Repayment", ignoreCase = true) ||
        tx.category.equals("Debt Collection", ignoreCase = true) ||
        (if (isPayable) {
            tx.type == com.example.data.model.TransactionType.EXPENSE
        } else {
            tx.type == com.example.data.model.TransactionType.INCOME
        })
    return !isExplicitPayment
}

/**
 * Calculates the actual unpaid balance of a debt.
 * - Settled debts always return 0.0.
 * - Unsettled partially-paid debts return (totalAmount - paidAmount) or the updated remaining amount.
 * - Unsettled debts with no payments return the full amount.
 */
fun calculateDebtRemaining(debt: DebtEntity): Double {
    if (debt.isSettled) return 0.0
    val fromTotalAndPaid = if (debt.totalAmount > 0.0 && debt.paidAmount > 0.0) {
        (debt.totalAmount - debt.paidAmount).coerceAtLeast(0.0)
    } else {
        debt.amount.coerceAtLeast(0.0)
    }
    val remaining = if (debt.amount in 0.001..fromTotalAndPaid) debt.amount else fromTotalAndPaid
    return if (remaining <= 0.001) 0.0 else remaining
}

data class DebtDueCountdown(
    val daysDelta: Int,
    val labelEn: String,
    val labelBn: String,
    val isOverdue: Boolean,
    val isDueToday: Boolean
)

/**
 * Computes the calendar-day countdown between local today and the debt's resolved due date.
 * Returns null for settled debts or debts without a valid due date.
 */
fun computeDebtDueCountdown(
    debt: DebtEntity,
    nowMillis: Long = System.currentTimeMillis()
): DebtDueCountdown? {
    if (debt.isSettled) return null
    val dueMillis = debt.resolvedDueDateMillis() ?: return null
    val todayCal = java.util.Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    val dueCal = java.util.Calendar.getInstance().apply {
        timeInMillis = dueMillis
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    val diffMs = dueCal.timeInMillis - todayCal.timeInMillis
    val daysDelta = kotlin.math.round(diffMs.toDouble() / 86_400_000.0).toInt()
    val absDays = kotlin.math.abs(daysDelta)
    val absDaysBn = CurrencyFormatter.convertToBanglaDigits(absDays.toString())

    return when {
        daysDelta < 0 -> DebtDueCountdown(
            daysDelta = daysDelta,
            labelEn = "${absDays}d overdue",
            labelBn = "$absDaysBn দিন বাকি (মেয়াদোত্তীর্ণ)",
            isOverdue = true,
            isDueToday = false
        )
        daysDelta == 0 -> DebtDueCountdown(
            daysDelta = 0,
            labelEn = "Due today",
            labelBn = "আজ পরিশোধ",
            isOverdue = false,
            isDueToday = true
        )
        else -> DebtDueCountdown(
            daysDelta = daysDelta,
            labelEn = "Due in ${daysDelta}d",
            labelBn = "$absDaysBn দিন বাকি",
            isOverdue = false,
            isDueToday = false
        )
    }
}

@Composable
fun DebtDueCountdownChip(
    countdown: DebtDueCountdown,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val chipFg = when {
        countdown.isOverdue -> ExpenseRed
        countdown.isDueToday || countdown.daysDelta <= 3 -> if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
        else -> if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    }
    val chipBg = chipFg.copy(alpha = if (isDark) 0.18f else 0.12f)
    val label = if (isBn) {
        if (countdown.isOverdue) {
            val absBn = CurrencyFormatter.convertToBanglaDigits(kotlin.math.abs(countdown.daysDelta).toString())
            "$absBn দিন মেয়াদোত্তীর্ণ"
        } else {
            countdown.labelBn
        }
    } else {
        countdown.labelEn
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = chipBg,
        modifier = modifier
    ) {
        Text(
            text = label,
            color = chipFg,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
        )
    }
}

@Composable
fun ManageDebtsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    BackHandler(enabled = currentSubScreen == com.example.ui.SubScreen.MANAGE_DEBTS, onBack = onBack)

    val debts by viewModel.debts.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val filterType by viewModel.debtFilterType.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val widgetSettings by viewModel.widgetSettings.collectAsState()
    val hideBalance = widgetSettings.hideBalance
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA
    val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)

    val showSettledDebts by viewModel.showSettledDebts.collectAsState()
    var viewMode by remember { mutableStateOf(DebtViewMode.BY_RECORD) }
    var receiptToShare by remember { mutableStateOf<DebtReceiptData?>(null) }

    val borrowedCount = remember(debts, showSettledDebts) {
        debts.count { it.type == DebtType.BORROWED && (showSettledDebts || !it.isSettled) }
    }
    val lentCount = remember(debts, showSettledDebts) {
        debts.count { it.type == DebtType.LENT && (showSettledDebts || !it.isSettled) }
    }
    val filteredDebts = remember(debts, filterType, showSettledDebts) {
        debts.filter { it.type == filterType && (showSettledDebts || !it.isSettled) }
    }
    val groupedPeople = remember(debts, showSettledDebts, isBn) {
        val visible = debts.filter { showSettledDebts || !it.isSettled }
        visible
            .groupBy { it.personName.trim().lowercase(Locale.ROOT).ifEmpty { "_unknown_" } }
            .map { (key, list) ->
                val displayName = list.firstOrNull { it.personName.isNotBlank() }?.personName?.trim()
                    ?: (if (isBn) "অজানা ব্যক্তি" else "Unknown")
                val borrowedRem = list
                    .filter { it.type == DebtType.BORROWED && !it.isSettled }
                    .sumOf { calculateDebtRemaining(it) }
                val lentRem = list
                    .filter { it.type == DebtType.LENT && !it.isSettled }
                    .sumOf { calculateDebtRemaining(it) }
                val activeCount = list.count { !it.isSettled }
                val settledCount = list.count { it.isSettled }
                PersonSplitLedgerSummary(
                    personKey = key,
                    displayName = displayName,
                    debts = list.sortedByDescending { it.createdAt },
                    totalBorrowedRemaining = borrowedRem,
                    totalLentRemaining = lentRem,
                    activeCount = activeCount,
                    settledCount = settledCount,
                    netBalance = lentRem - borrowedRem
                )
            }
            .sortedWith(
                compareByDescending<PersonSplitLedgerSummary> { kotlin.math.abs(it.netBalance) > 0.009 }
                    .thenByDescending { kotlin.math.abs(it.netBalance) }
                    .thenBy { it.displayName.lowercase(Locale.ROOT) }
            )
    }
    val isPayable = filterType == DebtType.BORROWED

    // Totals exclude settled debts regardless of visibility toggle
    val totalBorrowed = remember(debts) {
        debts.filter { it.type == DebtType.BORROWED && !it.isSettled }
            .sumOf { calculateDebtRemaining(it) }
    }
    val totalLent = remember(debts) {
        debts.filter { it.type == DebtType.LENT && !it.isSettled }
            .sumOf { calculateDebtRemaining(it) }
    }
    val netDebtPosition = totalLent - totalBorrowed
    val totalOutstanding = if (isPayable) totalBorrowed else totalLent

    // Keep a single stable LazyListState so swapping Borrowed/Lent tabs never swaps
    // LazyColumn's state instance (which can stall recomposition of LazyColumn items),
    // while still persisting/restoring per-tab scroll position in scrollStateStore.
    val navScopeKey = rememberNavigationScopeKey(
        viewModel = viewModel,
        screenOverride = com.example.ui.SubScreen.MANAGE_DEBTS
    )
    val tabScrollKey = "$navScopeKey|LAZY:${filterType.name}"
    val listState = remember(navScopeKey) {
        val initial = viewModel.scrollStateStore.getLazyPosition(tabScrollKey)
        LazyListState(
            firstVisibleItemIndex = initial.index,
            firstVisibleItemScrollOffset = initial.offset
        )
    }
    LaunchedEffect(listState, tabScrollKey) {
        val saved = viewModel.scrollStateStore.getLazyPosition(tabScrollKey)
        if (listState.firstVisibleItemIndex != saved.index ||
            listState.firstVisibleItemScrollOffset != saved.offset
        ) {
            listState.scrollToItem(saved.index, saved.offset)
        }
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                viewModel.scrollStateStore.saveLazyPosition(tabScrollKey, index, offset)
            }
    }
    DisposableEffect(listState, tabScrollKey) {
        onDispose {
            viewModel.scrollStateStore.saveLazyPosition(
                tabScrollKey,
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset
            )
        }
    }
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 6.dp
    )

    val cardColor = if (isDark) CardBackgroundDark else MaterialTheme.colorScheme.surfaceContainerLowest
    val cardBorderColor = if (isDark) Color(0x22FFFFFF) else MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.openAddDebt(filterType) },
                containerColor = if (isDark) MaterialTheme.colorScheme.primary else Color(0xFF2A303C),
                contentColor = Color.White,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .testTag("add_debt_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = if (isBn) "নতুন ঋণ" else "Add Debt",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "নতুন ঋণ" else "Add Debt",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = Color.White
                    )
                }
            }
        }
    ) { _ ->
        val motionEnabled = rememberMotionEnabled()
        Box(
            modifier = modifier
                .fillMaxSize()
        ) {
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
                    .testTag("manage_debts_lazy_column"),
                contentPadding = scrollLayout.contentPadding
            ) {
                // 1. Debt Overview Hero Bento Card
                item(key = "debt_overview_hero_card") {
                    DebtOverviewHeroCard(
                        netDebtPosition = netDebtPosition,
                        totalLent = totalLent,
                        totalBorrowed = totalBorrowed,
                        currencySymbol = currencySymbol,
                        language = language,
                        isDark = isDark,
                        hideBalance = hideBalance,
                        selectedType = filterType,
                        isFilterActive = viewMode == DebtViewMode.BY_RECORD,
                        onSelectType = { targetType ->
                            if (viewMode != DebtViewMode.BY_RECORD) {
                                viewMode = DebtViewMode.BY_RECORD
                            }
                            if (viewModel.debtFilterType.value != targetType) {
                                viewModel.debtFilterType.value = targetType
                            }
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 2. Crystal Liquid Segmented Tab Pill (Borrowed / Lent) — shown in By Record mode
                if (viewMode == DebtViewMode.BY_RECORD) {
                    item(key = "debt_type_selector") {
                        DebtSegmentedTabPill(
                            selectedType = filterType,
                            borrowedCount = borrowedCount,
                            lentCount = lentCount,
                            language = language,
                            isDark = isDark,
                            onSelect = { targetType ->
                                if (viewModel.debtFilterType.value != targetType) {
                                    viewModel.debtFilterType.value = targetType
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                // 2b. Standalone Static View Mode Pill Buttons (Records vs By Person Split Ledger)
                item(key = "debt_view_mode_toggle") {
                    val isByRecord = viewMode == DebtViewMode.BY_RECORD
                    val isByPerson = viewMode == DebtViewMode.BY_PERSON
                    val peopleCountStr = if (isBn) {
                        CurrencyFormatter.convertToBanglaDigits(groupedPeople.size.toString())
                    } else {
                        groupedPeople.size.toString()
                    }
                    val activeContainerColor = MaterialTheme.colorScheme.primary.copy(
                        alpha = if (isDark) 0.24f else 0.12f
                    )
                    val activeBorderColor = MaterialTheme.colorScheme.primary.copy(
                        alpha = if (isDark) 0.50f else 0.42f
                    )
                    val inactiveContainerColor = cardColor
                    val inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant

                    val recordsInteraction = remember { MutableInteractionSource() }
                    val byPersonInteraction = remember { MutableInteractionSource() }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(
                                    interactionSource = recordsInteraction,
                                    indication = null
                                ) { viewMode = DebtViewMode.BY_RECORD }
                                .testTag("debt_view_mode_records")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(CircleShape)
                                    .background(if (isByRecord) activeContainerColor else inactiveContainerColor)
                                    .border(
                                        width = 1.dp,
                                        color = if (isByRecord) activeBorderColor else inactiveBorderColor,
                                        shape = CircleShape
                                    )
                                    .indication(recordsInteraction, LocalIndication.current)
                                    .padding(horizontal = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.List,
                                        contentDescription = null,
                                        tint = if (isByRecord) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isBn) "রেকর্ড" else "Records",
                                        fontSize = 11.5.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = if (isByRecord) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isByRecord) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(
                                    interactionSource = byPersonInteraction,
                                    indication = null
                                ) { viewMode = DebtViewMode.BY_PERSON }
                                .testTag("debt_view_mode_by_person")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(CircleShape)
                                    .background(if (isByPerson) activeContainerColor else inactiveContainerColor)
                                    .border(
                                        width = 1.dp,
                                        color = if (isByPerson) activeBorderColor else inactiveBorderColor,
                                        shape = CircleShape
                                    )
                                    .indication(byPersonInteraction, LocalIndication.current)
                                    .padding(horizontal = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = null,
                                        tint = if (isByPerson) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isBn) "ব্যক্তি ($peopleCountStr)" else "By Person ($peopleCountStr)",
                                        fontSize = 11.5.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = if (isByPerson) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isByPerson) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Section Header Row & 4. Items (Records OR Grouped Per-Person Split Ledger)
                if (viewMode == DebtViewMode.BY_PERSON) {
                    item(key = "debt_person_summary_bar") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val totalRecords = groupedPeople.sumOf { it.debts.size }
                            val peopleText = if (isBn) {
                                "${CurrencyFormatter.convertToBanglaDigits(groupedPeople.size.toString())} জন • ${CurrencyFormatter.convertToBanglaDigits(totalRecords.toString())} টি রেকর্ড"
                            } else {
                                "${groupedPeople.size} ${if (groupedPeople.size == 1) "person" else "people"} • $totalRecords ${if (totalRecords == 1) "record" else "records"}"
                            }
                            Text(
                                text = peopleText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp
                                )
                            )
                            val netColor = when {
                                netDebtPosition > 0.009 -> IncomeGreen
                                netDebtPosition < -0.009 -> ExpenseRed
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Text(
                                text = if (isBn) {
                                    "নিট: ${CurrencyFormatter.format(netDebtPosition, currencySymbol, language = language)}"
                                } else {
                                    "Net: ${CurrencyFormatter.format(netDebtPosition, currencySymbol, language = language)}"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = netColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }

                    if (groupedPeople.isEmpty()) {
                        item(key = "empty_grouped_people") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = cardColor,
                                border = BorderStroke(1.dp, cardBorderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp, horizontal = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = if (isBn) "কোনো ব্যক্তিভিত্তিক ঋণ নেই" else "No counterparties yet",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = groupedPeople,
                            key = { "person_${it.personKey}" },
                            contentType = { "person_split_card" }
                        ) { summary ->
                            PersonSplitLedgerCard(
                                summary = summary,
                                currencySymbol = currencySymbol,
                                language = language,
                                isDark = isDark,
                                cardColor = cardColor,
                                borderColor = cardBorderColor,
                                onOpenDebt = { viewModel.openDebtDetails(it) },
                                onShareSummary = {
                                    val activeDebts = summary.debts.filter { !it.isSettled }
                                    val hasBorrowedActive = activeDebts.any { it.type == DebtType.BORROWED }
                                    val hasLentActive = activeDebts.any { it.type == DebtType.LENT }
                                    val netAbs = kotlin.math.abs(summary.netBalance)
                                    val netStatus = when {
                                        summary.netBalance > 0.009 -> if (isBn) "আপনার পাওনা" else "Owed to you"
                                        summary.netBalance < -0.009 -> if (isBn) "আপনার দেনা" else "You owe"
                                        else -> if (isBn) "কোনো বকেয়া নেই" else "Balanced"
                                    }
                                    val activeCountFormatted = if (isBn) {
                                        "${CurrencyFormatter.convertToBanglaDigits(summary.activeCount.toString())}টি সক্রিয় হিসাব"
                                    } else {
                                        if (summary.activeCount == 1) "1 active record" else "${summary.activeCount} active records"
                                    }

                                    // Compact Borrowed / Lent Date (earliest active record)
                                    val earliestActiveDebt = activeDebts.minByOrNull { it.createdAt }
                                    val startDateFormatted = earliestActiveDebt?.let { debt ->
                                        val parsed = debt.createdDateStr.takeIf { it.isNotBlank() }?.let {
                                            DebtEntity.parseFlexibleDebtDateMillis(it)
                                        } ?: debt.createdAt.takeIf { it > 0L }
                                        val raw = parsed?.let {
                                            java.text.SimpleDateFormat("MMM dd, yyyy", Locale.US).format(java.util.Date(it))
                                        } ?: debt.createdDateStr.trim()
                                        if (raw.isNotBlank()) com.example.ui.util.DateFormatter.localizeText(raw, language) else ""
                                    }.orEmpty()
                                    val startDateLabel = when {
                                        hasBorrowedActive && !hasLentActive -> if (isBn) "ধার নেওয়ার তারিখ" else "Borrowed Date"
                                        hasLentActive && !hasBorrowedActive -> if (isBn) "ধার দেওয়ার তারিখ" else "Lent Date"
                                        else -> if (isBn) "লেনদেনের তারিখ" else "Borrowed / Lent Date"
                                    }

                                    // Compact Due / Return Date (nearest due date across active records)
                                    val dueDebtWithMillis = activeDebts
                                        .mapNotNull { debt ->
                                            val millis = debt.resolvedDueDateMillis()
                                            val str = debt.resolvedDueDateStr(language)
                                            if (str.isNotBlank()) Triple(debt, millis ?: Long.MAX_VALUE, str) else null
                                        }
                                        .minByOrNull { it.second }
                                    val dueDateFormatted = dueDebtWithMillis?.third.orEmpty()
                                    val dueDateLabel = when {
                                        hasBorrowedActive && !hasLentActive -> if (isBn) "পরিশোধের তারিখ" else "Due Date"
                                        else -> if (isBn) "ফেরতের তারিখ" else "Return Date"
                                    }

                                    val receiptDateItems = buildList {
                                        if (startDateFormatted.isNotBlank()) {
                                            add(DebtReceiptDateItem(label = startDateLabel, value = startDateFormatted))
                                        }
                                        if (dueDateFormatted.isNotBlank()) {
                                            add(DebtReceiptDateItem(label = dueDateLabel, value = dueDateFormatted))
                                        }
                                    }

                                    receiptToShare = DebtReceiptData(
                                        filePrefix = "split_${summary.displayName}",
                                        badgeLabel = if (isBn) "যৌথ হিসাব" else "SPLIT SUMMARY",
                                        title = if (isBn) "ব্যক্তিভিত্তিক যৌথ হিসাবের সারাংশ" else "Counterparty Split Summary",
                                        eyebrowLabel = if (isBn) "ব্যক্তিভিত্তিক হিসাবের সারাংশ" else "Counterparty Split Summary",
                                        subtitle = if (isBn) {
                                            "${summary.displayName}-এর সাথে যৌথ হিসাব"
                                        } else {
                                            "Shared balance with ${summary.displayName}"
                                        },
                                        counterparty = summary.displayName,
                                        amountDisplay = CurrencyFormatter.format(netAbs, currencySymbol, language = language),
                                        amountCaption = if (isBn) "নিট অবশিষ্ট স্থিতি" else "Net Shared Balance",
                                        isPositiveAccent = summary.netBalance >= 0.0,
                                        isNeutralAccent = kotlin.math.abs(summary.netBalance) <= 0.009,
                                        statusLabel = netStatus,
                                        dateItems = receiptDateItems,
                                        lines = buildList {
                                            add(
                                                DebtReceiptLine(
                                                    label = if (isBn) "মোট ধার দেওয়া" else "Total Lent",
                                                    value = CurrencyFormatter.format(summary.totalLentRemaining, currencySymbol, language = language),
                                                    valueColorHex = "#059669"
                                                )
                                            )
                                            add(
                                                DebtReceiptLine(
                                                    label = if (isBn) "মোট ধার নেওয়া" else "Total Borrowed",
                                                    value = CurrencyFormatter.format(summary.totalBorrowedRemaining, currencySymbol, language = language),
                                                    valueColorHex = "#DC2626"
                                                )
                                            )
                                            add(
                                                DebtReceiptLine(
                                                    label = if (isBn) "সক্রিয় হিসাব" else "Active Records",
                                                    value = activeCountFormatted
                                                )
                                            )
                                        }
                                    )
                                },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                } else {
                // 3. Section Header Row
                item(key = "debt_summary_bar") {
                    val renderSummaryContent: @Composable (DebtType) -> Unit = { activeType ->
                        val activeIsPayable = activeType == DebtType.BORROWED
                        val activeList = remember(debts, activeType, showSettledDebts) {
                            debts.filter { it.type == activeType && (showSettledDebts || !it.isSettled) }
                        }
                        val activeTotalOutstanding = remember(activeList) {
                            activeList.filter { !it.isSettled }.sumOf { calculateDebtRemaining(it) }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val countText = if (isBn) {
                                    "${CurrencyFormatter.convertToBanglaDigits(activeList.size.toString())} টি রেকর্ড"
                                } else {
                                    "${activeList.size} ${if (activeList.size == 1) "record" else "records"}"
                                }
                                Text(
                                    text = countText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp
                                    ),
                                    modifier = Modifier.testTag("debt_summary_count")
                                )
                                if (showSettledDebts) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = IncomeGreen.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = AppStrings.t("incl_settled", language),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = IncomeGreen,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            val totalLabel = if (activeIsPayable) {
                                "${AppStrings.t("total_borrowed", language)}: "
                            } else {
                                "${AppStrings.t("total_lent", language)}: "
                            }
                            val summaryColor = if (activeIsPayable) ExpenseRed else IncomeGreen
                            Row(
                                modifier = Modifier.testTag("debt_summary_total"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = totalLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = summaryColor,
                                        fontSize = 12.5.sp
                                    )
                                )
                                OdometerNumberText(
                                    text = CurrencyFormatter.format(activeTotalOutstanding, currencySymbol, language = language),
                                    numericValue = activeTotalOutstanding,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = summaryColor,
                                        fontSize = 12.5.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    motionEnabled = motionEnabled
                                )
                            }
                        }
                    }
                    if (!motionEnabled) {
                        renderSummaryContent(filterType)
                    } else {
                        AnimatedContent(
                            targetState = filterType,
                            transitionSpec = {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(140)) using SizeTransform(clip = false)
                            },
                            label = "debt_summary_tab_crossfade"
                        ) { targetType ->
                            renderSummaryContent(targetType)
                        }
                    }
                }

                // 4. Debt Items or Empty State
                if (filteredDebts.isEmpty()) {
                    item(key = "empty_debts") {
                        val itemAnimMod = if (motionEnabled) {
                            Modifier.animateItem(
                                fadeInSpec = tween(200),
                                placementSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
                                fadeOutSpec = tween(150)
                            )
                        } else {
                            Modifier
                        }
                        val renderEmptyState: @Composable (DebtType) -> Unit = { activeType ->
                            val activeIsPayable = activeType == DebtType.BORROWED
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = cardColor,
                                border = BorderStroke(1.dp, cardBorderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .then(itemAnimMod)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp, horizontal = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = (if (activeIsPayable) ExpenseRed else IncomeGreen).copy(alpha = 0.12f),
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = null,
                                                tint = if (activeIsPayable) ExpenseRed else IncomeGreen,
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .emptyStateIllustrationDrift(amplitudeDp = 5.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = if (activeIsPayable) {
                                            if (isBn) "কোনো ধার নেওয়া ঋণ নেই" else "No borrowed debts"
                                        } else {
                                            if (isBn) "কোনো ধার দেওয়া ঋণ নেই" else "No lent debts"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isBn) {
                                            "নতুন ঋণ যোগ করতে নিচের '+ নতুন ঋণ' বাটনে চাপ দিন"
                                        } else {
                                            "Tap '+ Add Debt' below to track dues and repayments"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        if (!motionEnabled) {
                            renderEmptyState(filterType)
                        } else {
                            AnimatedContent(
                                targetState = filterType,
                                transitionSpec = {
                                    fadeIn(tween(200)) togetherWith fadeOut(tween(140)) using SizeTransform(clip = false)
                                },
                                label = "debt_empty_tab_crossfade"
                            ) { targetType ->
                                renderEmptyState(targetType)
                            }
                        }
                    }
                } else {
                    items(
                        items = filteredDebts,
                        key = { "${filterType.name}_${it.id}" },
                        contentType = { "debt_card" }
                    ) { debt ->
                        val boundAcc = accounts.find { it.id == debt.accountId }
                        val itemAnimMod = if (motionEnabled) {
                            Modifier.animateItem(
                                fadeInSpec = tween(200),
                                placementSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
                                fadeOutSpec = tween(150)
                            )
                        } else {
                            Modifier
                        }
                        val haptic = LocalHapticFeedback.current
                        val hapticsEnabled = LocalHapticsEnabled.current
                        @OptIn(ExperimentalMaterial3Api::class)
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { targetValue ->
                                when (targetValue) {
                                    SwipeToDismissBoxValue.StartToEnd -> {
                                        if (!debt.isSettled) {
                                            if (hapticsEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            viewModel.markDebtAsPaid(debt.id)
                                        }
                                        false
                                    }
                                    SwipeToDismissBoxValue.EndToStart -> {
                                        if (hapticsEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        viewModel.deleteDebt(debt.id)
                                        false
                                    }
                                    SwipeToDismissBoxValue.Settled -> false
                                }
                            },
                            positionalThreshold = { totalDistance -> totalDistance * 0.35f }
                        )
                        @OptIn(ExperimentalMaterial3Api::class)
                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = !debt.isSettled,
                            enableDismissFromEndToStart = true,
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .then(itemAnimMod),
                            backgroundContent = {
                                val direction = dismissState.dismissDirection
                                val isSettleSwipe = direction == SwipeToDismissBoxValue.StartToEnd && !debt.isSettled
                                val isDeleteSwipe = direction == SwipeToDismissBoxValue.EndToStart
                                if (isSettleSwipe || isDeleteSwipe) {
                                    val bgColor = if (isSettleSwipe) {
                                        IncomeGreen.copy(alpha = 0.16f)
                                    } else {
                                        ExpenseRed.copy(alpha = 0.16f)
                                    }
                                    val tintColor = if (isSettleSwipe) IncomeGreen else ExpenseRed
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(BentoCardDefaults.CompactCornerRadius))
                                            .background(bgColor)
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = if (isSettleSwipe) Alignment.CenterStart else Alignment.CenterEnd
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (isSettleSwipe) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = tintColor,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    text = if (isBn) "পরিশোধ" else "Settle",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = tintColor
                                                    )
                                                )
                                            } else {
                                                Text(
                                                    text = if (isBn) "মুছুন" else "Delete",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = tintColor
                                                    )
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = null,
                                                    tint = tintColor,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        ) {
                            CompactDebtCard(
                                debt = debt,
                                boundAccountName = if (debt.bindToWallet) boundAcc?.name else null,
                                currencySymbol = currencySymbol,
                                language = language,
                                cardColor = cardColor,
                                borderColor = cardBorderColor,
                                onClick = { viewModel.openDebtDetails(debt) },
                                onRecordPayment = {
                                    viewModel.openAddDebtTransaction(
                                        debt,
                                        if (debt.type == DebtType.BORROWED) "Record Payment" else "Receive Payment"
                                    )
                                }
                            )
                        }
                    }
                }
                }

                item(key = "bottom_fab_spacer") {
                    Spacer(modifier = Modifier.height(84.dp))
                }
            }

            // Fixed scroll-aware frosted header matching Accounts and Calendar screens
            ScrollAwareFixedHeader(
                layoutState = scrollLayout,
                testTag = "manage_debts_fixed_header"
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
                            color = if (isDark) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            } else {
                                Color.White.copy(alpha = 0.85f)
                            },
                            shadowElevation = if (isDark) 0.dp else 1.dp,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("manage_debts_back_button"),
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

                        Column {
                            Text(
                                text = AppStrings.t("manage_debts", language),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            )
                            Text(
                                text = AppStrings.t("borrowed_and_lent_tracking", language),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
                                    fontSize = 11.5.sp
                                )
                            )
                        }
                    }

                    // Show Settled Debts Pill
                    Surface(
                        shape = CircleShape,
                        color = if (showSettledDebts) {
                            IncomeGreen.copy(alpha = 0.16f)
                        } else if (isDark) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        } else {
                            Color.White.copy(alpha = 0.85f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (showSettledDebts) IncomeGreen.copy(alpha = 0.4f) else cardBorderColor
                        ),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { viewModel.showSettledDebts.value = !showSettledDebts }
                            .testTag("toggle_show_settled_debts")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (showSettledDebts) Icons.Default.CheckCircle else Icons.Default.CheckCircleOutline,
                                contentDescription = if (isBn) "পরিশোধিত ঋণ দেখান" else "Show Settled Debts",
                                tint = if (showSettledDebts) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isBn) "পরিশোধিত" else "Settled",
                                fontSize = 12.sp,
                                fontWeight = if (showSettledDebts) FontWeight.Bold else FontWeight.Medium,
                                color = if (showSettledDebts) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    receiptToShare?.let { data ->
        DebtReceiptShareSheet(
            receiptData = data,
            language = language,
            onDismiss = { receiptToShare = null }
        )
    }
}

@Composable
private fun DebtOverviewHeroCard(
    netDebtPosition: Double,
    totalLent: Double,
    totalBorrowed: Double,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    hideBalance: Boolean,
    selectedType: DebtType,
    isFilterActive: Boolean,
    onSelectType: (DebtType) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BANGLA
    val motionEnabled = rememberMotionEnabled()
    val hapticsEnabled = LocalHapticsEnabled.current
    val view = LocalView.current

    val primaryColor = MaterialTheme.colorScheme.primary
    val expenseColor = semanticExpenseColor(isDark)
    val incomeColor = semanticIncomeColor(isDark)
    val maskedAmount = remember(currencySymbol) { "$currencySymbol••••••" }

    val cardTintBrush = remember(isDark, primaryColor) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    primaryColor.copy(alpha = 0.14f),
                    primaryColor.copy(alpha = 0.05f),
                    Color.Transparent
                )
            } else {
                listOf(
                    primaryColor.copy(alpha = 0.075f),
                    primaryColor.copy(alpha = 0.025f),
                    Color.Transparent
                )
            }
        )
    }

    val netDebtStr = remember(netDebtPosition, currencySymbol, language, hideBalance, maskedAmount) {
        when {
            hideBalance -> maskedAmount
            netDebtPosition < -0.001 -> "-" + CurrencyFormatter.format(-netDebtPosition, currencySymbol, language = language)
            netDebtPosition > 0.001 -> CurrencyFormatter.format(netDebtPosition, currencySymbol, language = language)
            else -> CurrencyFormatter.format(0.0, currencySymbol, language = language)
        }
    }
    val netDebtColor = when {
        netDebtPosition > 0.001 -> incomeColor
        netDebtPosition < -0.001 -> expenseColor
        else -> MaterialTheme.colorScheme.onSurface
    }

    val headerLabel = AppStrings.t("net_debt_position", language)
    val badgeLabel = if (isBn) "ঋণ ও পাওনা" else "Debt & Credit"
    val toPayLabel = if (isBn) "দিতে হবে" else "To pay"
    val toReceiveLabel = if (isBn) "পাবেন" else "To receive"
    val borrowedStr = remember(totalBorrowed, currencySymbol, language, hideBalance, maskedAmount) {
        if (hideBalance) maskedAmount else CurrencyFormatter.format(totalBorrowed, currencySymbol, language = language)
    }
    val lentStr = remember(totalLent, currencySymbol, language, hideBalance, maskedAmount) {
        if (hideBalance) maskedAmount else CurrencyFormatter.format(totalLent, currencySymbol, language = language)
    }

    val outerShape = remember { RoundedCornerShape(26.dp) }
    val outerSurfaceColor = if (isDark) Color(0xFF1A1F2E) else Color.White
    val outerBorderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.05f)
    val softAmbientShadow = if (isDark) Color.Black.copy(alpha = 0.34f) else primaryColor.copy(alpha = 0.10f)

    Surface(
        shape = outerShape,
        color = outerSurfaceColor,
        border = BorderStroke(0.85.dp, outerBorderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 6.dp else 10.dp,
                shape = outerShape,
                ambientColor = softAmbientShadow,
                spotColor = softAmbientShadow
            )
            .testTag("debt_overview_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            // Top Row: NET DEBT POSITION + Debt & Credit pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headerLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(headerLabel, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f),
                        letterSpacing = if (isBn) 0.sp else 0.9.sp,
                        fontSize = 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                val allSettled = totalBorrowed <= 0.009 && totalLent <= 0.009
                val settledPopScale = remember { Animatable(1f) }
                val settledPopAlpha = remember { Animatable(1f) }
                LaunchedEffect(allSettled, motionEnabled) {
                    if (allSettled && motionEnabled) {
                        settledPopScale.snapTo(0.86f)
                        settledPopAlpha.snapTo(0.4f)
                        settledPopAlpha.animateTo(1f, tween(durationMillis = 200, easing = FastOutSlowInEasing))
                        settledPopScale.animateTo(1.05f, tween(durationMillis = 160, easing = FastOutSlowInEasing))
                        settledPopScale.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 420f))
                    } else {
                        settledPopScale.snapTo(1f)
                        settledPopAlpha.snapTo(1f)
                    }
                }
                val activeBadgeColor = if (allSettled) incomeColor else primaryColor
                val activeBadgeText = if (allSettled) {
                    if (isBn) "সব পরিশোধিত" else "All settled"
                } else {
                    badgeLabel
                }

                Surface(
                    shape = CircleShape,
                    color = activeBadgeColor.copy(alpha = if (isDark) 0.18f else 0.09f),
                    border = BorderStroke(
                        width = 0.75.dp,
                        color = activeBadgeColor.copy(alpha = if (isDark) 0.34f else 0.22f)
                    ),
                    modifier = Modifier.graphicsLayer {
                        scaleX = settledPopScale.value
                        scaleY = settledPopScale.value
                        alpha = settledPopAlpha.value
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        if (allSettled) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = incomeColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = activeBadgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(activeBadgeText, OutfitFontFamily),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                color = activeBadgeColor
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Prominent Net Balance Readout
            OdometerNumberText(
                text = netDebtStr,
                numericValue = if (hideBalance) null else netDebtPosition,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 30.sp,
                    lineHeight = 35.sp,
                    letterSpacing = (-0.6).sp,
                    color = netDebtColor,
                    fontFeatureSettings = "tnum"
                ),
                minFontSize = 20.sp,
                motionEnabled = motionEnabled
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Side-by-Side Clean Bento Sub-Cards: Left = To pay (Coral/Red), Right = To receive (Emerald/Green)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DebtPositionSubCard(
                    label = toPayLabel,
                    amountText = borrowedStr,
                    numericValue = if (hideBalance) null else totalBorrowed,
                    accentColor = expenseColor,
                    secondaryWaveColor = if (isDark) Color(0xFFFB923C) else Color(0xFFF97316),
                    tertiaryWaveColor = if (isDark) Color(0xFFFB7185) else Color(0xFFFDA4AF),
                    isPayCard = true,
                    isSelected = isFilterActive && selectedType == DebtType.BORROWED,
                    isDark = isDark,
                    motionEnabled = motionEnabled,
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        onSelectType(DebtType.BORROWED)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("debt_overview_to_pay_card")
                )

                DebtPositionSubCard(
                    label = toReceiveLabel,
                    amountText = lentStr,
                    numericValue = if (hideBalance) null else totalLent,
                    accentColor = incomeColor,
                    secondaryWaveColor = if (isDark) Color(0xFF2DD4BF) else Color(0xFF14B8A6),
                    tertiaryWaveColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF34D399),
                    isPayCard = false,
                    isSelected = isFilterActive && selectedType == DebtType.LENT,
                    isDark = isDark,
                    motionEnabled = motionEnabled,
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        onSelectType(DebtType.LENT)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("debt_overview_to_receive_card")
                )
            }
        }
    }
}

@Composable
private fun DebtPositionSubCard(
    label: String,
    amountText: String,
    numericValue: Double?,
    accentColor: Color,
    secondaryWaveColor: Color,
    tertiaryWaveColor: Color,
    isPayCard: Boolean,
    isSelected: Boolean,
    isDark: Boolean,
    motionEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subCardShape = remember { RoundedCornerShape(22.dp) }
    val surfaceColor = if (isDark) Color(0xFF22283B) else Color.White
    val neutralBorder = if (isDark) {
        Color.White.copy(alpha = if (isSelected) 0.14f else 0.08f)
    } else {
        Color(0xFF0F172A).copy(alpha = if (isSelected) 0.09f else 0.055f)
    }
    val subCardShadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.28f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.07f)
    }
    val ringBorderColor by animateColorAsState(
        targetValue = if (isSelected) {
            accentColor.copy(alpha = if (isDark) 0.72f else 0.62f)
        } else {
            accentColor.copy(alpha = if (isDark) 0.42f else 0.34f)
        },
        animationSpec = tween(durationMillis = 180),
        label = "debt_subcard_ring"
    )

    // One-shot wave phase drift (~760ms) & ring scale settle when balance updates (never infinite)
    val waveDriftPhase = remember { Animatable(0f) }
    val ringPopScale = remember { Animatable(1f) }
    var lastNumericSeen by remember { mutableStateOf(numericValue) }
    LaunchedEffect(numericValue, motionEnabled) {
        if (!motionEnabled) {
            waveDriftPhase.snapTo(0f)
            ringPopScale.snapTo(1f)
            lastNumericSeen = numericValue
            return@LaunchedEffect
        }
        val didChange = lastNumericSeen != null && numericValue != null && kotlin.math.abs(lastNumericSeen!! - numericValue) > 0.009
        lastNumericSeen = numericValue
        if (didChange) {
            waveDriftPhase.snapTo(0f)
            waveDriftPhase.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing)
            )
            ringPopScale.snapTo(1.14f)
            ringPopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f)
            )
        }
    }
    val waveSwing = kotlin.math.sin(waveDriftPhase.value * Math.PI).toFloat()

    Box(
        modifier = modifier
            .selectionScaleFeedback(isSelected = isSelected, selectedScale = 1.015f)
            .shadow(
                elevation = if (isDark) 3.dp else 5.dp,
                shape = subCardShape,
                ambientColor = subCardShadowColor,
                spotColor = subCardShadowColor
            )
            .clip(subCardShape)
            .background(surfaceColor)
            .border(
                width = 0.85.dp,
                color = neutralBorder,
                shape = subCardShape
            )
            .clickable(onClick = onClick)
    ) {
        // Deeper, multi-layered wave curves anchored along the bottom edge (~26-34% height)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val phasePx = waveSwing * h * 0.16f

            // Back soft crest fading delicately into the clean card surface
            val backWave = Path().apply {
                if (isPayCard) {
                    moveTo(0f, h * 0.44f + phasePx * 0.4f)
                    cubicTo(w * 0.24f, h * 0.06f - phasePx * 0.7f, w * 0.56f, h * 0.72f + phasePx * 0.6f, w, h * 0.26f - phasePx * 0.4f)
                } else {
                    moveTo(0f, h * 0.30f - phasePx * 0.4f)
                    cubicTo(w * 0.30f, h * 0.76f + phasePx * 0.6f, w * 0.66f, h * 0.06f - phasePx * 0.7f, w, h * 0.38f + phasePx * 0.4f)
                }
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = backWave,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        tertiaryWaveColor.copy(alpha = if (isDark) 0.14f else 0.18f),
                        secondaryWaveColor.copy(alpha = if (isDark) 0.08f else 0.07f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h
                )
            )

            // Middle sweeping wave
            val midWave = Path().apply {
                if (isPayCard) {
                    moveTo(0f, h * 0.58f - phasePx * 0.35f)
                    cubicTo(w * 0.34f, h * 0.88f + phasePx * 0.5f, w * 0.68f, h * 0.14f - phasePx * 0.5f, w, h * 0.48f + phasePx * 0.35f)
                } else {
                    moveTo(0f, h * 0.50f + phasePx * 0.35f)
                    cubicTo(w * 0.28f, h * 0.16f - phasePx * 0.5f, w * 0.62f, h * 0.88f + phasePx * 0.5f, w, h * 0.54f - phasePx * 0.35f)
                }
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = midWave,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        secondaryWaveColor.copy(alpha = if (isDark) 0.20f else 0.20f),
                        accentColor.copy(alpha = if (isDark) 0.10f else 0.09f)
                    ),
                    startY = h * 0.15f,
                    endY = h
                )
            )

            // Front anchored wave for soft tactile depth
            val frontWave = Path().apply {
                if (isPayCard) {
                    moveTo(0f, h * 0.72f + phasePx * 0.25f)
                    cubicTo(w * 0.26f, h * 0.40f - phasePx * 0.35f, w * 0.64f, h * 0.96f + phasePx * 0.25f, w, h * 0.60f - phasePx * 0.25f)
                } else {
                    moveTo(0f, h * 0.64f - phasePx * 0.25f)
                    cubicTo(w * 0.34f, h * 0.94f + phasePx * 0.25f, w * 0.68f, h * 0.38f - phasePx * 0.35f, w, h * 0.68f + phasePx * 0.25f)
                }
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = frontWave,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isDark) 0.26f else 0.22f),
                        accentColor.copy(alpha = if (isDark) 0.16f else 0.13f)
                    ),
                    startY = h * 0.35f,
                    endY = h
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor.copy(alpha = if (isDark) 0.95f else 0.88f),
                        fontSize = 12.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(6.dp))

                // Subtle circular outline/ring badge in the top-right corner with one-shot balance update settle
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .graphicsLayer {
                            scaleX = ringPopScale.value
                            scaleY = ringPopScale.value
                        }
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = if (isDark) 0.12f else 0.055f))
                        .border(
                            width = 1.25.dp,
                            color = ringBorderColor,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPayCard) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(13.5.dp)
                    )
                }
            }

            OdometerNumberText(
                text = amountText,
                numericValue = numericValue,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor,
                    fontSize = 19.sp,
                    lineHeight = 23.sp,
                    fontFeatureSettings = "tnum"
                ),
                minFontSize = 13.sp,
                motionEnabled = motionEnabled,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DebtSegmentedTabPill(
    selectedType: DebtType,
    borrowedCount: Int,
    lentCount: Int,
    language: AppLanguage,
    isDark: Boolean,
    onSelect: (DebtType) -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BANGLA
    val selectedIndex = if (selectedType == DebtType.BORROWED) 0 else 1

    val trackColor = segmentedTrackBackground(isDark)
    val trackBorderColor = segmentedTrackBorder(isDark)
    val activePillColor by animateColorAsState(
        targetValue = if (selectedIndex == 0) ExpenseRed else IncomeGreen,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "debt_tab_active_pill_color"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .background(trackColor, CircleShape)
            .border(width = 1.dp, color = trackBorderColor, shape = CircleShape)
            .padding(4.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val tabWidth = maxWidth / 2
            val tabWidthPx = with(density) { tabWidth.toPx() }
            val indicatorOffsetPx by animateFloatAsState(
                targetValue = tabWidthPx * selectedIndex,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                label = "debt_tab_pill_offset"
            )

            // Single sliding 3D active pill purely on graphicsLayer (zero relayout during animation)
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = indicatorOffsetPx }
                    .width(tabWidth)
                    .fillMaxHeight()
                    .pill3DActive(
                        baseColor = activePillColor,
                        cornerRadius = 999.dp,
                        isDark = isDark
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                val borrowedCountStr = if (isBn) {
                    CurrencyFormatter.convertToBanglaDigits(borrowedCount.toString())
                } else borrowedCount.toString()
                val lentCountStr = if (isBn) {
                    CurrencyFormatter.convertToBanglaDigits(lentCount.toString())
                } else lentCount.toString()

                val borrowedSelected = selectedIndex == 0
                val lentSelected = selectedIndex == 1
                val unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                val borrowedContentColor by animateColorAsState(
                    targetValue = if (borrowedSelected) Color.White else unselectedTextColor,
                    animationSpec = tween(durationMillis = 180),
                    label = "debt_borrowed_content_color"
                )
                val lentContentColor by animateColorAsState(
                    targetValue = if (lentSelected) Color.White else unselectedTextColor,
                    animationSpec = tween(durationMillis = 180),
                    label = "debt_lent_content_color"
                )

                // Borrowed Tab
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(DebtType.BORROWED) }
                        .testTag("debt_type_borrowed")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = borrowedContentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "ধার নেওয়া ($borrowedCountStr)" else "Borrowed ($borrowedCountStr)",
                            fontWeight = if (borrowedSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = borrowedContentColor,
                            maxLines = 1
                        )
                    }
                }

                // Lent Tab
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(DebtType.LENT) }
                        .testTag("debt_type_lent")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = null,
                            tint = lentContentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "ধার দেওয়া ($lentCountStr)" else "Lent ($lentCountStr)",
                            fontWeight = if (lentSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = lentContentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactDebtCard(
    debt: DebtEntity,
    boundAccountName: String?,
    currencySymbol: String,
    language: AppLanguage = AppLanguage.ENGLISH,
    isBn: Boolean = language == AppLanguage.BANGLA,
    cardColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    borderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
    onClick: () -> Unit,
    onRecordPayment: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isPayable = debt.type == DebtType.BORROWED
    val effectiveLanguage = if (isBn) AppLanguage.BANGLA else language

    val displayDate = if (debt.createdDateStr.isNotBlank()) {
        debt.createdDateStr
    } else {
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.US)
        sdf.format(Date(debt.createdAt))
    }

    val remainingAmount = calculateDebtRemaining(debt)
    val totalOriginal = maxOf(
        debt.totalAmount,
        remainingAmount + debt.paidAmount,
        if (debt.isSettled) debt.amount else 0.0
    ).coerceAtLeast(0.0)
    val clearedAmount = if (debt.isSettled) {
        totalOriginal
    } else {
        (totalOriginal - remainingAmount).coerceAtLeast(debt.paidAmount)
    }
    val progressFraction = if (debt.isSettled) {
        1f
    } else if (totalOriginal > 0.0) {
        (clearedAmount / totalOriginal).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val paidPct = (progressFraction * 100f).roundToInt().coerceIn(0, 100)

    val accentTint = if (debt.isSettled) IncomeGreen else if (isPayable) ExpenseRed else IncomeGreen
    val displayAmount = if (debt.isSettled) totalOriginal else remainingAmount

    TranslucentCard(
        cornerRadius = BentoCardDefaults.CompactCornerRadius,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("debt_item_${debt.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 1. Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 42.dp tinted circular icon container
                Surface(
                    shape = CircleShape,
                    color = accentTint.copy(alpha = 0.13f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (debt.isSettled) {
                                Icons.Default.CheckCircle
                            } else if (isPayable) {
                                Icons.Default.ArrowDownward
                            } else {
                                Icons.Default.ArrowUpward
                            },
                            contentDescription = debt.personName,
                            tint = accentTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = debt.personName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.heroElementSharedBounds(
                            key = "debt_title_${debt.id}"
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when {
                            debt.reason.isNotBlank() -> debt.reason
                            debt.notes.isNotBlank() -> debt.notes
                            isPayable -> if (isBn) "ধার নেওয়া টাকা" else "Borrowed money"
                            else -> if (isBn) "ধার দেওয়া টাকা" else "Lent money"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = CurrencyFormatter.format(displayAmount, currencySymbol, language = effectiveLanguage),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = accentTint
                        )
                    )
                    Text(
                        text = if (isBn) {
                            "মোট ${CurrencyFormatter.format(totalOriginal, currencySymbol, language = effectiveLanguage)}"
                        } else {
                            "of ${CurrencyFormatter.format(totalOriginal, currencySymbol, language = effectiveLanguage)}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            fontSize = 11.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Repayment Progress Bar + Status Pill
            val animatedDebtProgress = rememberOneTimeAnimatedProgress(
                targetProgress = progressFraction,
                key = "debt_card_progress_${debt.id}",
                durationMillis = 520
            )
            LinearProgressIndicator(
                progress = { animatedDebtProgress },
                color = accentTint,
                trackColor = accentTint.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .heroElementSharedBounds(
                        key = "debt_progress_${debt.id}",
                        cornerRadius = 3.dp
                    )
            )

            Spacer(modifier = Modifier.height(7.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pctStr = if (isBn) CurrencyFormatter.convertToBanglaDigits(paidPct.toString()) else paidPct.toString()
                val clearedFormatted = CurrencyFormatter.format(clearedAmount, currencySymbol, language = effectiveLanguage)
                Text(
                    text = if (isBn) {
                        "$pctStr% পরিশোধ • $clearedFormatted পরিশোধিত"
                    } else {
                        "$pctStr% paid • $clearedFormatted cleared"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Spacer(modifier = Modifier.width(8.dp))

                val resolvedDueStr = debt.resolvedDueDateStr(effectiveLanguage)
                when {
                    debt.isSettled -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = IncomeGreen.copy(alpha = 0.14f),
                            modifier = Modifier.heroElementSharedBounds(
                                key = "debt_status_${debt.id}",
                                cornerRadius = 8.dp
                            )
                        ) {
                            Text(
                                text = AppStrings.t("settled", effectiveLanguage),
                                color = IncomeGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                            )
                        }
                    }
                    resolvedDueStr.isNotBlank() -> {
                        val countdown = remember(debt.id, debt.dueDate, debt.tentativeCloseDate, debt.tentativeCloseDateStr, debt.isSettled) {
                            computeDebtDueCountdown(debt)
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                modifier = Modifier.heroElementSharedBounds(
                                    key = "debt_status_${debt.id}",
                                    cornerRadius = 8.dp
                                )
                            ) {
                                Text(
                                    text = if (isBn) "তারিখ: $resolvedDueStr" else "Due: $resolvedDueStr",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                )
                            }
                            if (countdown != null) {
                                DebtDueCountdownChip(
                                    countdown = countdown,
                                    language = effectiveLanguage
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Footer Action Row: Created Date (+ Wallet chip) & + Record Payment Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = displayDate,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            fontSize = 11.sp
                        )
                    )

                    if (!boundAccountName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Wallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = boundAccountName,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (!debt.isSettled && onRecordPayment != null) {
                    Surface(
                        shape = CircleShape,
                        color = accentTint.copy(alpha = 0.13f),
                        onClick = onRecordPayment,
                        modifier = Modifier.testTag("record_payment_${debt.id}")
                    ) {
                        Text(
                            text = AppStrings.t("record_payment_short", effectiveLanguage),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentTint,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

private enum class DebtViewMode {
    BY_RECORD,
    BY_PERSON
}

private data class PersonSplitLedgerSummary(
    val personKey: String,
    val displayName: String,
    val debts: List<DebtEntity>,
    val totalBorrowedRemaining: Double,
    val totalLentRemaining: Double,
    val activeCount: Int,
    val settledCount: Int,
    val netBalance: Double // positive = they owe you (Lent), negative = you owe them (Borrowed)
)

@Composable
private fun PersonSplitLedgerCard(
    summary: PersonSplitLedgerSummary,
    currencySymbol: String,
    language: AppLanguage,
    isDark: Boolean,
    cardColor: Color,
    borderColor: Color,
    onOpenDebt: (DebtEntity) -> Unit,
    onShareSummary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = language == AppLanguage.BANGLA
    var expanded by remember(summary.personKey) { mutableStateOf(false) }

    val netColor = when {
        summary.netBalance > 0.009 -> IncomeGreen
        summary.netBalance < -0.009 -> ExpenseRed
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusText = when {
        summary.netBalance > 0.009 -> if (isBn) "আপনার পাওনা" else "Owed to you"
        summary.netBalance < -0.009 -> if (isBn) "আপনার দেনা" else "You owe"
        else -> if (isBn) "পরিশোধিত" else "Settled"
    }
    val initial = summary.displayName.trim().take(1).uppercase(Locale.US).ifEmpty { "?" }

    val motionEnabled = rememberMotionEnabled()
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (motionEnabled) spring(dampingRatio = AppMotionSpecs.SHEET_SETTLE_DAMPING, stiffness = AppMotionSpecs.SHEET_SETTLE_STIFFNESS) else snap(),
        label = "person_split_chevron_rotation"
    )

    Surface(
        shape = RoundedCornerShape(BentoCardDefaults.CompactCornerRadius),
        color = cardColor,
        border = BorderStroke(1.dp, borderColor),
        onClick = { expanded = !expanded },
        modifier = modifier
            .fillMaxWidth()
            .testTag("person_split_card_${summary.personKey}")
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 11.dp, bottom = 0.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = netColor.copy(alpha = if (isDark) 0.20f else 0.13f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = initial,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = netColor
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val recordSummary = if (isBn) {
                        val total = CurrencyFormatter.convertToBanglaDigits(summary.debts.size.toString())
                        val active = CurrencyFormatter.convertToBanglaDigits(summary.activeCount.toString())
                        "$total টি রেকর্ড • $active সক্রিয়"
                    } else {
                        "${summary.debts.size} ${if (summary.debts.size == 1) "record" else "records"} • ${summary.activeCount} active"
                    }
                    Text(
                        text = recordSummary,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                            fontSize = 11.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = CurrencyFormatter.format(kotlin.math.abs(summary.netBalance), currencySymbol, language = language),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = netColor,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = netColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = statusText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = netColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isBn) {
                            "দেনা: ${CurrencyFormatter.format(summary.totalBorrowedRemaining, currencySymbol, language = language)}"
                        } else {
                            "Borrowed: ${CurrencyFormatter.format(summary.totalBorrowedRemaining, currencySymbol, language = language)}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ExpenseRed,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isBn) {
                            "পাওনা: ${CurrencyFormatter.format(summary.totalLentRemaining, currencySymbol, language = language)}"
                        } else {
                            "Lent: ${CurrencyFormatter.format(summary.totalLentRemaining, currencySymbol, language = language)}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = IncomeGreen,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onShareSummary,
                        modifier = Modifier.testTag("share_person_split_${summary.personKey}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = if (isBn) "রসিদ শেয়ার করুন" else "Share Split Summary",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (motionEnabled) {
                    expandVertically(
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        expandFrom = Alignment.Top
                    ) + fadeIn(animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing))
                } else {
                    fadeIn(snap())
                },
                exit = if (motionEnabled) {
                    shrinkVertically(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing))
                } else {
                    fadeOut(snap())
                }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0),
                        thickness = 0.75.dp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    summary.debts.forEachIndexed { idx, d ->
                        key(d.id) {
                            val isBorrowed = d.type == DebtType.BORROWED
                            val rowAccent = if (d.isSettled) IncomeGreen else if (isBorrowed) ExpenseRed else IncomeGreen
                            val rem = calculateDebtRemaining(d)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenDebt(d) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = d.reason.ifBlank {
                                            if (isBorrowed) {
                                                if (isBn) "ধার নেওয়া" else "Borrowed"
                                            } else {
                                                if (isBn) "ধার দেওয়া" else "Lent"
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isBorrowed) {
                                            if (isBn) "ধার নেওয়া" else "Borrowed"
                                        } else {
                                            if (isBn) "ধার দেওয়া" else "Lent"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = rowAccent,
                                            fontSize = 10.5.sp
                                        )
                                    )
                                }
                                Text(
                                    text = if (d.isSettled) {
                                        AppStrings.t("settled", language)
                                    } else {
                                        CurrencyFormatter.format(rem, currencySymbol, language = language)
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = rowAccent,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                            if (idx < summary.debts.lastIndex) {
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}


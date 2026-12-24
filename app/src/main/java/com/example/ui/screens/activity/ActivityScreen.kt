package com.example.ui.screens.activity

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.ActivityFilterType
import com.example.ui.ActivitySort
import com.example.ui.MainTab
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.components.AppSpacing
import com.example.ui.components.BalancedTwoSlotMetaRow
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CategoryIcon
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberMotionEnabled
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.theme.semanticTransferColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import com.example.data.model.AppLanguage
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.ui.navigation.rememberScreenLazyListState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun LazyItemScope.activityItemAnimModifier(motionEnabled: Boolean): Modifier =
    if (motionEnabled) {
        Modifier.animateItem(
            fadeInSpec = tween(200),
            placementSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
            fadeOutSpec = tween(150)
        )
    } else {
        Modifier
    }

data class ActivityTxRowUi(
    val tx: TransactionEntity,
    val isExpense: Boolean,
    val isIncome: Boolean,
    val accountLabel: String,
    val categorySubcategory: String,
    val formattedAmountText: String,
    val iconName: String,
    val colorHex: String,
    val titleFontFamily: FontFamily?,
    val amountFontFamily: FontFamily?,
    val categoryFontFamily: FontFamily?,
    val accountFontFamily: FontFamily?
)

data class ActivityDateGroup(
    val dateKey: String,
    val dateLabel: String,
    val dayTotalText: String,
    val dateLabelFontFamily: FontFamily?,
    val dayTotalFontFamily: FontFamily?,
    val rows: List<ActivityTxRowUi>
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ActivityScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    listState: LazyListState = viewModel.rememberScreenLazyListState(tabOverride = MainTab.ACTIVITY)
) {
    val transactions by viewModel.transactions.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val categorySortTypes by viewModel.categorySortTypes.collectAsState()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val searchQuery by viewModel.activitySearchQuery.collectAsState()
    val selectedFilter by viewModel.activityFilter.collectAsState()
    val selectedSort by viewModel.activitySort.collectAsState()

    val currencySymbol = settings?.currencySymbol ?: "৳"
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBn = language == AppLanguage.BANGLA

    var selectedTxForDetails by remember { mutableStateOf<TransactionEntity?>(null) }
    var txToDelete by remember { mutableStateOf<TransactionEntity?>(null) }
    var selectedTxIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var showBulkCategorySheet by remember { mutableStateOf(false) }
    var showBulkWalletSheet by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val isSelectionMode = selectedTxIds.isNotEmpty()

    val vmCategoryFilter by viewModel.activitySelectedCategory.collectAsState()
    val vmAccountFilter by viewModel.activitySelectedAccount.collectAsState()
    val vmCustomDateRange by viewModel.activityCustomDateRange.collectAsState()
    val vmDateRangeLabel by viewModel.activityDateRangeLabel.collectAsState()

    var isFilteredReportMode by rememberSaveable { mutableStateOf(false) }
    var selectedTimeRange by rememberSaveable { mutableStateOf("ALL") } // ALL, THIS_WEEK, PREVIOUS_WEEK, THIS_MONTH, LAST_MONTH, THIS_YEAR
    var selectedAccountIdFilter by rememberSaveable { mutableStateOf(viewModel.activitySelectedAccount.value) }
    var selectedCategoryFilter by rememberSaveable { mutableStateOf(viewModel.activitySelectedCategory.value) }
    var customDateRange by remember { mutableStateOf(viewModel.activityCustomDateRange.value) }
    var customDateRangeLabel by rememberSaveable { mutableStateOf(viewModel.activityDateRangeLabel.value) }
    var showSortBottomSheet by remember { mutableStateOf(false) }
    var showFilterBottomSheet by remember { mutableStateOf(false) }
    val filteredReportListState = viewModel.rememberScreenLazyListState(
        subKey = "filtered_report",
        tabOverride = MainTab.ACTIVITY
    )

    val currentTab by viewModel.currentTab.collectAsState()

    LaunchedEffect(vmCategoryFilter) {
        selectedCategoryFilter = vmCategoryFilter
    }

    LaunchedEffect(vmAccountFilter) {
        selectedAccountIdFilter = vmAccountFilter
    }

    LaunchedEffect(vmCustomDateRange, vmDateRangeLabel) {
        customDateRange = vmCustomDateRange
        customDateRangeLabel = vmDateRangeLabel
    }

    LaunchedEffect(currentTab) {
        if (currentTab == MainTab.ACTIVITY) {
            selectedCategoryFilter = viewModel.activitySelectedCategory.value
            selectedAccountIdFilter = viewModel.activitySelectedAccount.value
            customDateRange = viewModel.activityCustomDateRange.value
            customDateRangeLabel = viewModel.activityDateRangeLabel.value
        }
    }

    BackHandler(enabled = isSelectionMode) {
        selectedTxIds = emptySet()
    }

    BackHandler(enabled = isFilteredReportMode) {
        isFilteredReportMode = false
    }

    BackHandler(enabled = selectedTxForDetails != null) {
        selectedTxForDetails = null
    }

    BackHandler(enabled = txToDelete != null) {
        txToDelete = null
    }

    // Time boundary calculation supporting all periods
    val (reportStartTime, reportEndTime) = remember(selectedTimeRange, customDateRange, transactions, extendedSettings.startOfWeek) {
        if (customDateRange != null) {
            customDateRange!!.first to customDateRange!!.second
        } else {
            val nowMs = System.currentTimeMillis()
            val safeStartOfWeek = if (extendedSettings.startOfWeek in java.util.Calendar.SUNDAY..java.util.Calendar.SATURDAY) {
                extendedSettings.startOfWeek
            } else {
                java.util.Calendar.SATURDAY
            }
            when (selectedTimeRange) {
                "THIS_WEEK" -> {
                    val c = java.util.Calendar.getInstance().apply {
                        val daysSinceStart = (get(java.util.Calendar.DAY_OF_WEEK) - safeStartOfWeek + 7) % 7
                        add(java.util.Calendar.DAY_OF_YEAR, -daysSinceStart)
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }
                    val s = c.timeInMillis
                    c.add(java.util.Calendar.DAY_OF_YEAR, 6)
                    c.set(java.util.Calendar.HOUR_OF_DAY, 23)
                    c.set(java.util.Calendar.MINUTE, 59)
                    c.set(java.util.Calendar.SECOND, 59)
                    c.set(java.util.Calendar.MILLISECOND, 999)
                    s to c.timeInMillis
                }
                "PREVIOUS_WEEK" -> {
                    val c = java.util.Calendar.getInstance().apply {
                        val daysSinceStart = (get(java.util.Calendar.DAY_OF_WEEK) - safeStartOfWeek + 7) % 7
                        add(java.util.Calendar.DAY_OF_YEAR, -daysSinceStart - 7)
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }
                    val s = c.timeInMillis
                    c.add(java.util.Calendar.DAY_OF_YEAR, 6)
                    c.set(java.util.Calendar.HOUR_OF_DAY, 23)
                    c.set(java.util.Calendar.MINUTE, 59)
                    c.set(java.util.Calendar.SECOND, 59)
                    c.set(java.util.Calendar.MILLISECOND, 999)
                    s to c.timeInMillis
                }
                "THIS_MONTH" -> {
                    val c = java.util.Calendar.getInstance().apply {
                        set(java.util.Calendar.DAY_OF_MONTH, 1)
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }
                    val s = c.timeInMillis
                    c.set(java.util.Calendar.DAY_OF_MONTH, c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
                    c.set(java.util.Calendar.HOUR_OF_DAY, 23)
                    c.set(java.util.Calendar.MINUTE, 59)
                    c.set(java.util.Calendar.SECOND, 59)
                    c.set(java.util.Calendar.MILLISECOND, 999)
                    s to c.timeInMillis
                }
                "LAST_MONTH" -> {
                    val c = java.util.Calendar.getInstance().apply {
                        add(java.util.Calendar.MONTH, -1)
                        set(java.util.Calendar.DAY_OF_MONTH, 1)
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }
                    val s = c.timeInMillis
                    c.set(java.util.Calendar.DAY_OF_MONTH, c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
                    c.set(java.util.Calendar.HOUR_OF_DAY, 23)
                    c.set(java.util.Calendar.MINUTE, 59)
                    c.set(java.util.Calendar.SECOND, 59)
                    c.set(java.util.Calendar.MILLISECOND, 999)
                    s to c.timeInMillis
                }
                "THIS_YEAR" -> {
                    val c = java.util.Calendar.getInstance().apply {
                        set(java.util.Calendar.DAY_OF_YEAR, 1)
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }
                    val s = c.timeInMillis
                    c.set(java.util.Calendar.MONTH, java.util.Calendar.DECEMBER)
                    c.set(java.util.Calendar.DAY_OF_MONTH, 31)
                    c.set(java.util.Calendar.HOUR_OF_DAY, 23)
                    c.set(java.util.Calendar.MINUTE, 59)
                    c.set(java.util.Calendar.SECOND, 59)
                    c.set(java.util.Calendar.MILLISECOND, 999)
                    s to c.timeInMillis
                }
                "PAST_3_MONTHS" -> {
                    val c = java.util.Calendar.getInstance().apply {
                        add(java.util.Calendar.MONTH, -3)
                        set(java.util.Calendar.DAY_OF_MONTH, 1)
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }
                    c.timeInMillis to nowMs
                }
                "LAST_YEAR" -> {
                    val c = java.util.Calendar.getInstance().apply {
                        add(java.util.Calendar.YEAR, -1)
                        set(java.util.Calendar.DAY_OF_YEAR, 1)
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }
                    val s = c.timeInMillis
                    c.set(java.util.Calendar.MONTH, java.util.Calendar.DECEMBER)
                    c.set(java.util.Calendar.DAY_OF_MONTH, 31)
                    c.set(java.util.Calendar.HOUR_OF_DAY, 23)
                    c.set(java.util.Calendar.MINUTE, 59)
                    c.set(java.util.Calendar.SECOND, 59)
                    c.set(java.util.Calendar.MILLISECOND, 999)
                    s to c.timeInMillis
                }
                else -> {
                    val earliest = transactions.minOfOrNull { it.timestamp } ?: (nowMs - 30L * 24 * 3600 * 1000)
                    earliest to nowMs
                }
            }
        }
    }

    // Filter and Sort logic
    val transactionsForReport = remember(
        transactions,
        searchQuery,
        selectedFilter,
        selectedTimeRange,
        reportStartTime,
        reportEndTime,
        customDateRange,
        selectedAccountIdFilter
    ) {
        transactions.filter { tx ->
            val matchesQuery = searchQuery.isBlank() ||
                    tx.title.contains(searchQuery, ignoreCase = true) ||
                    tx.category.contains(searchQuery, ignoreCase = true) ||
                    tx.subcategory.contains(searchQuery, ignoreCase = true)

            val isStrictExpense = tx.type == TransactionType.EXPENSE &&
                    !tx.category.equals("Transfer", ignoreCase = true)
            val isStrictIncome = tx.type == TransactionType.INCOME &&
                    !tx.category.equals("Transfer", ignoreCase = true)
            val isTransferTx = tx.type == TransactionType.TRANSFER || tx.type == TransactionType.CC_PAYMENT

            val matchesType = when (selectedFilter) {
                ActivityFilterType.ALL -> true
                ActivityFilterType.EXPENSES -> isStrictExpense
                ActivityFilterType.INCOME -> isStrictIncome
                ActivityFilterType.TRANSFERS -> isTransferTx
            }

            val matchesTime = when {
                customDateRange != null -> tx.timestamp in customDateRange!!.first..customDateRange!!.second
                selectedTimeRange == "ALL" -> true
                else -> tx.timestamp in reportStartTime..reportEndTime
            }

            val matchesAccount = selectedAccountIdFilter == null || tx.accountId == selectedAccountIdFilter

            matchesQuery && matchesType && matchesTime && matchesAccount
        }
    }

    val filteredList = remember(
        transactionsForReport,
        selectedCategoryFilter,
        selectedSort
    ) {
        val list = if (selectedCategoryFilter == null) {
            transactionsForReport
        } else {
            transactionsForReport.filter { it.category.equals(selectedCategoryFilter, ignoreCase = true) }
        }
        when (selectedSort) {
            ActivitySort.NEWEST -> list.sortedByDescending { it.timestamp }
            ActivitySort.OLDEST -> list.sortedBy { it.timestamp }
            ActivitySort.HIGHEST_AMOUNT -> list.sortedByDescending { it.amount }
            ActivitySort.LOWEST_AMOUNT -> list.sortedBy { it.amount }
        }
    }

    val accountsById = remember(accounts) { accounts.associateBy { it.id } }

    LaunchedEffect(filteredList) {
        if (selectedTxIds.isNotEmpty()) {
            val validIds = filteredList.map { it.id }.toSet()
            val pruned = selectedTxIds.intersect(validIds)
            if (pruned.size != selectedTxIds.size) {
                selectedTxIds = pruned
            }
        }
    }

    BackHandler(enabled = isFilteredReportMode) {
        isFilteredReportMode = false
    }

    if (isFilteredReportMode) {
        // Compute report-only timeline, category breakdown, totals, and date grouping lazily when report mode is open
        val (startingBalance, endingBalance, timelinePoints) = remember(
            reportStartTime, reportEndTime, accounts, transactions, selectedAccountIdFilter, language
        ) {
            FilteredReportCalculator.calculateBalanceTimeline(
                startTime = reportStartTime,
                endTime = reportEndTime,
                accounts = accounts,
                transactions = transactions,
                selectedAccountId = selectedAccountIdFilter,
                language = language
            )
        }

        val (totalCategoryAmount, categoryShares) = remember(transactionsForReport, categories, language) {
            FilteredReportCalculator.calculateCategoryBreakdown(
                transactions = transactionsForReport,
                categories = categories,
                language = language
            )
        }

        val reportTotalAmount = remember(filteredList, selectedFilter) {
            when (selectedFilter) {
                ActivityFilterType.EXPENSES -> filteredList.filter {
                    it.type == TransactionType.EXPENSE && !it.category.equals("Transfer", ignoreCase = true)
                }.sumOf { it.amount }
                ActivityFilterType.INCOME -> filteredList.filter {
                    it.type == TransactionType.INCOME && !it.category.equals("Transfer", ignoreCase = true)
                }.sumOf { it.amount }
                ActivityFilterType.TRANSFERS -> filteredList.filter {
                    it.type == TransactionType.TRANSFER || it.type == TransactionType.CC_PAYMENT
                }.sumOf { it.amount }
                ActivityFilterType.ALL -> {
                    var sum = 0.0
                    filteredList.forEach { tx ->
                        if (!tx.category.equals("Transfer", ignoreCase = true)) {
                            when (tx.type) {
                                TransactionType.INCOME -> sum += tx.amount
                                TransactionType.EXPENSE -> sum -= tx.amount
                                else -> {}
                            }
                        }
                    }
                    sum
                }
            }
        }

        val groupedByDate = remember(filteredList, language) {
            filteredList.groupBy { DateFormatter.formatDateGroup(it.timestamp, language) }
        }

        FilteredReportContent(
            modifier = modifier.fillMaxSize(),
            listState = filteredReportListState,
            filteredList = filteredList,
            groupedByDate = groupedByDate,
            selectedFilter = selectedFilter,
            selectedSort = selectedSort,
            selectedTimeRange = selectedTimeRange,
            customDateRangeLabel = customDateRangeLabel,
            selectedAccountIdFilter = selectedAccountIdFilter,
            selectedCategoryFilter = selectedCategoryFilter,
            startingBalance = startingBalance,
            endingBalance = endingBalance,
            timelinePoints = timelinePoints,
            totalCategoryAmount = totalCategoryAmount,
            categoryShares = categoryShares,
            currencySymbol = currencySymbol,
            language = language,
            accounts = accounts,
            categories = categories,
            startTime = reportStartTime,
            endTime = reportEndTime,
            reportTotalAmount = reportTotalAmount,
            enableSubcategories = extendedSettings.enableSubcategories,
            startOfWeek = extendedSettings.startOfWeek,
            onBack = { isFilteredReportMode = false },
            onOpenFilter = { showFilterBottomSheet = true },
            onOpenSort = { showSortBottomSheet = true },
            onCycleFilterType = {
                val nextType = when (selectedFilter) {
                    ActivityFilterType.EXPENSES -> ActivityFilterType.INCOME
                    ActivityFilterType.INCOME -> ActivityFilterType.TRANSFERS
                    ActivityFilterType.TRANSFERS -> ActivityFilterType.EXPENSES
                    ActivityFilterType.ALL -> ActivityFilterType.EXPENSES
                }
                viewModel.activityFilter.value = nextType
            },
            onSelectPeriod = { period ->
                selectedTimeRange = period
                customDateRange = null
                customDateRangeLabel = null
                viewModel.activityCustomDateRange.value = null
                viewModel.activityDateRangeLabel.value = null
            },
            onSelectCustomDateRange = { range, label ->
                customDateRange = range
                customDateRangeLabel = label
                selectedTimeRange = "CUSTOM"
                viewModel.activityCustomDateRange.value = range
                viewModel.activityDateRangeLabel.value = label
            },
            onSelectCategory = { cat ->
                selectedCategoryFilter = cat
                viewModel.activitySelectedCategory.value = cat
            },
            onClearCategory = {
                selectedCategoryFilter = null
                viewModel.activitySelectedCategory.value = null
            },
            onClearAccount = {
                selectedAccountIdFilter = null
            },
            onResetAll = {
                viewModel.activityFilter.value = ActivityFilterType.EXPENSES
                selectedTimeRange = "THIS_MONTH"
                customDateRange = null
                customDateRangeLabel = null
                viewModel.activityCustomDateRange.value = null
                viewModel.activityDateRangeLabel.value = null
                selectedCategoryFilter = null
                viewModel.activitySelectedCategory.value = null
                selectedAccountIdFilter = null
            },
            onTxClick = { tx -> selectedTxForDetails = tx },
            searchQuery = searchQuery,
            onExportComplete = { msg ->
                viewModel.userNotificationMessage.value = msg
            }
        )
    } else {
        val enableSubcategories = extendedSettings.enableSubcategories
        val dateGroups = remember(
            filteredList,
            selectedSort,
            language,
            currencySymbol,
            accountsById,
            categories,
            enableSubcategories,
            isBn
        ) {
            val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val dayLabelFormat = SimpleDateFormat("MMMM d, yyyy", Locale.US)

            val grouped = filteredList.groupBy { tx ->
                dayKeyFormat.format(Date(tx.timestamp))
            }

            val sortedGroupEntries = if (selectedSort == ActivitySort.OLDEST) {
                grouped.entries.sortedBy { it.key }
            } else {
                grouped.entries.sortedByDescending { it.key }
            }

            sortedGroupEntries.map { (dateKey, txs) ->
                val firstTimestamp = txs.firstOrNull()?.timestamp ?: System.currentTimeMillis()
                val formattedLabel = DateFormatter.localizeText(dayLabelFormat.format(Date(firstTimestamp)), language)

                var dayExpenses = 0.0
                var dayIncome = 0.0
                val rowModels = txs.map { tx ->
                    if (!tx.category.equals("Transfer", ignoreCase = true)) {
                        when (tx.type) {
                            TransactionType.EXPENSE -> dayExpenses += tx.amount
                            TransactionType.INCOME -> dayIncome += tx.amount
                            else -> {}
                        }
                    }

                    val isExpense = tx.type == TransactionType.EXPENSE || tx.type == TransactionType.LEND
                    val isIncome = tx.type == TransactionType.INCOME || tx.type == TransactionType.BORROW
                    val isTransfer = tx.type == TransactionType.TRANSFER || tx.type == TransactionType.CC_PAYMENT

                    val acc = accountsById[tx.accountId]
                    val toAcc = tx.toAccountId?.let { accountsById[it] }
                    val destinationLabel = toAcc?.name
                        ?: tx.payeeOrPayer.takeIf { isTransfer && it.isNotBlank() }
                    val accountLabel = if (isTransfer && destinationLabel != null) {
                        "${acc?.name ?: "Wallet"} → $destinationLabel"
                    } else {
                        acc?.name ?: "Wallet"
                    }

                    val amountPrefix = when {
                        isIncome -> "+ "
                        isExpense -> "- "
                        else -> ""
                    }
                    val formattedAmountText = amountPrefix + CurrencyFormatter.format(
                        tx.amount,
                        currencySymbol,
                        language = language
                    )
                    val categorySubcategory = when {
                        enableSubcategories && tx.subcategory.isNotBlank() -> "${tx.category} • ${tx.subcategory}"
                        tx.category.isNotBlank() -> tx.category
                        isTransfer -> if (isBn) "স্থানান্তর" else "Transfer"
                        else -> ""
                    }
                    val (rowIconName, rowColorHex) = resolveTransactionCategoryVisuals(tx, categories)

                    ActivityTxRowUi(
                        tx = tx,
                        isExpense = isExpense,
                        isIncome = isIncome,
                        accountLabel = accountLabel,
                        categorySubcategory = categorySubcategory,
                        formattedAmountText = formattedAmountText,
                        iconName = rowIconName,
                        colorHex = rowColorHex,
                        titleFontFamily = bilingualFontFamily(tx.title, fallback = OutfitFontFamily),
                        amountFontFamily = bilingualFontFamily(formattedAmountText, fallback = OutfitFontFamily),
                        categoryFontFamily = bilingualFontFamily(categorySubcategory, fallback = OutfitFontFamily),
                        accountFontFamily = bilingualFontFamily(accountLabel, fallback = OutfitFontFamily)
                    )
                }

                val totalText = when {
                    dayExpenses > 0 && dayIncome == 0.0 -> "Δ -" + CurrencyFormatter.format(dayExpenses, currencySymbol, language = language)
                    dayIncome > 0 && dayExpenses == 0.0 -> "Δ +" + CurrencyFormatter.format(dayIncome, currencySymbol, language = language)
                    dayExpenses > 0 && dayIncome > 0 -> {
                        val net = dayIncome - dayExpenses
                        if (net >= 0) "Δ +" + CurrencyFormatter.format(net, currencySymbol, language = language)
                        else "Δ -" + CurrencyFormatter.format(-net, currencySymbol, language = language)
                    }
                    else -> ""
                }

                ActivityDateGroup(
                    dateKey = dateKey,
                    dateLabel = formattedLabel,
                    dayTotalText = totalText,
                    dateLabelFontFamily = bilingualFontFamily(formattedLabel, fallback = OutfitFontFamily),
                    dayTotalFontFamily = if (totalText.isNotBlank()) bilingualFontFamily(totalText, fallback = OutfitFontFamily) else OutfitFontFamily,
                    rows = rowModels
                )
            }
        }

        val hasActiveFilters = selectedFilter != ActivityFilterType.ALL ||
                selectedAccountIdFilter != null ||
                selectedCategoryFilter != null ||
                selectedTimeRange != "ALL" ||
                customDateRange != null

        val scrollLayout = rememberScrollAwareGlassLayout(
            listState = listState,
            defaultHeaderHeight = 108.dp,
            extraTopGap = 1.dp,
            bottomNavClearance = 80.dp
        )

        val motionEnabled = rememberMotionEnabled()

        Box(modifier = modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .recordFrostedBackdrop(
                        scrollLayout.backdropState,
                        listState,
                        scrollLayout.contentGraphicsLayer
                    )
                    .testTag("activity_lazy_column"),
                contentPadding = scrollLayout.contentPadding
            ) {

            // 3. Active Filters Chips (Smooth height + alpha entrance/exit when filters are toggled)
            item(key = "activity_active_filter_chips", contentType = "filter_chips_bar") {
                AnimatedVisibility(
                    visible = hasActiveFilters,
                    enter = if (motionEnabled) {
                        expandVertically(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(180))
                    } else {
                        EnterTransition.None
                    },
                    exit = if (motionEnabled) {
                        shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
                    } else {
                        ExitTransition.None
                    }
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(
                            start = AppSpacing.screenHorizontal,
                            end = AppSpacing.screenHorizontal,
                            top = 2.dp,
                            bottom = 2.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedFilter != ActivityFilterType.ALL) {
                            item(key = "filter_chip_type", contentType = "filter_chip") {
                                val isDarkChip = MaterialTheme.colorScheme.background.luminance() < 0.5f
                                val (typeLabel, typeTint) = when (selectedFilter) {
                                    ActivityFilterType.EXPENSES -> AppStrings.t("expenses", language) to semanticExpenseColor(isDarkChip)
                                    ActivityFilterType.INCOME -> AppStrings.t("income", language) to semanticIncomeColor(isDarkChip)
                                    ActivityFilterType.TRANSFERS -> AppStrings.t("transfers", language) to semanticTransferColor(isDarkChip)
                                    else -> "" to MaterialTheme.colorScheme.primary
                                }
                                AssistChip(
                                    onClick = { viewModel.activityFilter.value = ActivityFilterType.ALL },
                                    label = { Text("$typeLabel ✕", color = typeTint, fontWeight = FontWeight.SemiBold) },
                                    shape = RoundedCornerShape(20.dp),
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = typeTint.copy(alpha = if (isDarkChip) 0.22f else 0.14f)
                                    ),
                                    modifier = activityItemAnimModifier(motionEnabled)
                                )
                            }
                        }

                        if (selectedAccountIdFilter != null) {
                            val acc = accounts.find { it.id == selectedAccountIdFilter }
                            item(key = "filter_chip_account", contentType = "filter_chip") {
                                AssistChip(
                                    onClick = { selectedAccountIdFilter = null },
                                    label = { Text("${acc?.name ?: "Account"} ✕") },
                                    shape = RoundedCornerShape(20.dp),
                                    colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                    modifier = activityItemAnimModifier(motionEnabled)
                                )
                            }
                        }

                        if (selectedCategoryFilter != null) {
                            item(key = "filter_chip_category", contentType = "filter_chip") {
                                AssistChip(
                                    onClick = {
                                        selectedCategoryFilter = null
                                        viewModel.activitySelectedCategory.value = null
                                    },
                                    label = { Text("$selectedCategoryFilter ✕") },
                                    shape = RoundedCornerShape(20.dp),
                                    colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                    modifier = activityItemAnimModifier(motionEnabled)
                                )
                            }
                        }

                        if (customDateRangeLabel != null || selectedTimeRange != "ALL") {
                            val dateLabel = customDateRangeLabel ?: when (selectedTimeRange) {
                                "THIS_WEEK" -> if (isBn) "এই সপ্তাহ" else "This Week"
                                "PREVIOUS_WEEK" -> if (isBn) "গত সপ্তাহ" else "Previous Week"
                                "THIS_MONTH" -> AppStrings.t("this_month", language)
                                "LAST_MONTH" -> AppStrings.t("last_month", language)
                                "THIS_YEAR" -> AppStrings.t("this_year", language)
                                else -> "Date Filter"
                            }
                            item(key = "filter_chip_date", contentType = "filter_chip") {
                                AssistChip(
                                    onClick = {
                                        selectedTimeRange = "ALL"
                                        customDateRange = null
                                        customDateRangeLabel = null
                                        viewModel.activityCustomDateRange.value = null
                                        viewModel.activityDateRangeLabel.value = null
                                    },
                                    label = { Text("$dateLabel ✕") },
                                    shape = RoundedCornerShape(20.dp),
                                    colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                    modifier = activityItemAnimModifier(motionEnabled)
                                )
                            }
                        }

                        item(key = "filter_chip_report_view", contentType = "filter_chip") {
                            AssistChip(
                                onClick = {
                                    if (selectedFilter == ActivityFilterType.ALL) {
                                        viewModel.activityFilter.value = ActivityFilterType.EXPENSES
                                    }
                                    if (selectedTimeRange == "ALL" && customDateRange == null) {
                                        selectedTimeRange = "THIS_MONTH"
                                    }
                                    isFilteredReportMode = true
                                },
                                label = { Text(if (isBn) "রিপোর্ট দেখুন" else "View Report") },
                                shape = RoundedCornerShape(20.dp),
                                colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                            )
                        }

                        item(key = "filter_chip_reset_all", contentType = "filter_reset") {
                            TextButton(
                                onClick = {
                                    viewModel.activityFilter.value = ActivityFilterType.ALL
                                    selectedTimeRange = "ALL"
                                    customDateRange = null
                                    customDateRangeLabel = null
                                    viewModel.activityCustomDateRange.value = null
                                    viewModel.activityDateRangeLabel.value = null
                                    selectedCategoryFilter = null
                                    viewModel.activitySelectedCategory.value = null
                                    selectedAccountIdFilter = null
                                }
                            ) {
                                Text(
                                    text = if (isBn) "রিসেট করুন" else "Reset All",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // 4. Grouped Transactions by Date
            if (dateGroups.isEmpty()) {
                item(key = "activity_empty", contentType = "empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp)
                            .then(activityItemAnimModifier(motionEnabled)),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                if (isBn) "\"$searchQuery\" এর জন্য কোনো লেনদেন পাওয়া যায়নি" else "No transactions found for \"$searchQuery\""
                            } else {
                                if (isBn) "কোনো লেনদেন পাওয়া যায়নি" else "No transactions found"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        if (searchQuery.isNotBlank() || hasActiveFilters) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.activitySearchQuery.value = ""
                                    viewModel.activityFilter.value = ActivityFilterType.ALL
                                    selectedTimeRange = "ALL"
                                    customDateRange = null
                                    customDateRangeLabel = null
                                    viewModel.activityCustomDateRange.value = null
                                    viewModel.activityDateRangeLabel.value = null
                                    selectedCategoryFilter = null
                                    viewModel.activitySelectedCategory.value = null
                                    selectedAccountIdFilter = null
                                }
                            ) {
                                Text(if (isBn) "ফিল্টার ও সার্চ সাফ করুন" else "Clear Search & Filters")
                            }
                        }
                    }
                }
            } else {
                dateGroups.forEachIndexed { groupIndex, group ->
                    item(key = "date_header_${group.dateKey}", contentType = "date_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = AppSpacing.screenHorizontal,
                                    end = AppSpacing.screenHorizontal,
                                    top = if (groupIndex == 0) AppSpacing.headerToCardGap else AppSpacing.sectionGap,
                                    bottom = AppSpacing.headerToCardGap
                                )
                                .then(activityItemAnimModifier(motionEnabled)),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = group.dateLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = group.dateLabelFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }

                            if (group.dayTotalText.isNotBlank()) {
                                Text(
                                    text = group.dayTotalText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = group.dayTotalFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                )
                            }
                        }
                    }

                    item(key = "date_card_${group.dateKey}", contentType = "date_card") {
                        TranslucentCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AppSpacing.screenHorizontal)
                                .then(activityItemAnimModifier(motionEnabled))
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.rowGap),
                                modifier = Modifier
                                    .padding(
                                        horizontal = AppSpacing.cardPaddingHorizontal,
                                        vertical = AppSpacing.cardPaddingVertical
                                    )
                                    .then(
                                        if (isSelectionMode) {
                                            Modifier.animateContentSize(
                                                animationSpec = if (motionEnabled) {
                                                    tween(180, easing = FastOutSlowInEasing)
                                                } else {
                                                    snap()
                                                }
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                val incomeColor = semanticIncomeColor(isDark)
                                val expenseColor = semanticExpenseColor(isDark)
                                val transferColor = semanticTransferColor(isDark)

                                group.rows.forEachIndexed { index, row ->
                                    val tx = row.tx
                                    val amountColor = when {
                                        row.isIncome -> incomeColor
                                        row.isExpense -> expenseColor
                                        else -> transferColor
                                    }

                                    val isRowSelected = tx.id in selectedTxIds

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isRowSelected) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.10f)
                                                } else {
                                                    Color.Transparent
                                                }
                                            )
                                            .combinedClickable(
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        selectedTxIds = if (isRowSelected) {
                                                            selectedTxIds - tx.id
                                                        } else {
                                                            selectedTxIds + tx.id
                                                        }
                                                    } else {
                                                        selectedTxForDetails = tx
                                                    }
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    selectedTxIds = if (isRowSelected) {
                                                        selectedTxIds - tx.id
                                                    } else {
                                                        selectedTxIds + tx.id
                                                    }
                                                }
                                            )
                                            .padding(
                                                horizontal = if (isRowSelected) 6.dp else 0.dp
                                            )
                                            .testTag("tx_item_${tx.id}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isSelectionMode) {
                                            SelectionCheckBadge(
                                                isSelected = isRowSelected,
                                                modifier = Modifier.padding(end = 10.dp)
                                            )
                                        }

                                        // Category Icon
                                        CategoryIcon(
                                            iconName = row.iconName,
                                            colorHex = row.colorHex,
                                            size = 38.dp
                                        )

                                        Spacer(modifier = Modifier.width(10.dp))

                                        // Right of Icon: Two independent horizontal rows so a long wallet/transfer path
                                        // never squeezes the transaction title away from the right-aligned amount.
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(1.5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = tx.title,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFamily = row.titleFontFamily,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 14.5.sp,
                                                        lineHeight = 18.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )

                                                Spacer(modifier = Modifier.width(10.dp))

                                                Text(
                                                    text = row.formattedAmountText,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFamily = row.amountFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.5.sp,
                                                        lineHeight = 18.sp,
                                                        color = amountColor
                                                    ),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }

                                            BalancedTwoSlotMetaRow(
                                                startText = row.categorySubcategory,
                                                endText = row.accountLabel,
                                                startStyle = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = row.categoryFontFamily,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                                    fontSize = 12.sp,
                                                    lineHeight = 15.sp
                                                ),
                                                endStyle = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = row.accountFontFamily,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                                    fontSize = 12.sp,
                                                    lineHeight = 15.sp
                                                ),
                                                horizontalGap = 8.dp
                                            )
                                        }
                                    }

                                    if (index < group.rows.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                            thickness = 0.8.dp,
                                            modifier = Modifier.padding(vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            // Shared Fixed Scroll-Aware Frosted Header for Activity Tab (switches to Bulk Selection Bar when multi-selecting)
            ScrollAwareFixedHeader(
                layoutState = scrollLayout,
                testTag = "activity_fixed_header"
            ) {
                AnimatedContent(
                    targetState = isSelectionMode,
                    transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                    label = "activity_header_selection_transition"
                ) { selecting ->
                    if (selecting) {
                        BulkSelectionHeaderBar(
                            selectedCount = selectedTxIds.size,
                            totalVisibleCount = filteredList.size,
                            language = language,
                            onClearSelection = { selectedTxIds = emptySet() },
                            onToggleSelectAll = {
                                val allVisibleIds = filteredList.map { it.id }.toSet()
                                selectedTxIds = if (selectedTxIds.size >= allVisibleIds.size && allVisibleIds.isNotEmpty()) {
                                    emptySet()
                                } else {
                                    allVisibleIds
                                }
                            },
                            onBulkCategoryClick = { showBulkCategorySheet = true },
                            onBulkWalletClick = { showBulkWalletSheet = true },
                            onBulkDeleteClick = { showBulkDeleteConfirm = true }
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Title and Filter Button Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = AppSpacing.screenHorizontal
                                    )
                                    .padding(top = 8.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val titleText = if (isBn) "সকল লেনদেন" else "All Transactions"
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = bilingualFontFamily(titleText, fallback = OutfitFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = 22.sp
                                    )
                                )

                                IconButton(
                                    onClick = {
                                        if (selectedFilter == ActivityFilterType.ALL) {
                                            viewModel.activityFilter.value = ActivityFilterType.EXPENSES
                                        }
                                        if (selectedTimeRange == "ALL" && customDateRange == null) {
                                            selectedTimeRange = "THIS_MONTH"
                                        }
                                        isFilteredReportMode = true
                                    },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("activity_top_filter_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FilterAlt,
                                        contentDescription = "Filter",
                                        tint = if (hasActiveFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            // Fixed Search Field and Sort Control
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = AppSpacing.screenHorizontal
                                    )
                                    .padding(top = 2.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { viewModel.activitySearchQuery.value = it },
                                    placeholder = {
                                        Text(
                                            text = if (isBn) "কীওয়ার্ড খুঁজুন..." else "Search Keywords",
                                            fontSize = 13.5.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = { viewModel.activitySearchQuery.value = "" },
                                                modifier = Modifier.testTag("activity_search_clear_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Clear search",
                                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("activity_search_field")
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                // Distinct sort control immediately to the right of search field
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = BentoCardDefaults.containerColor(isDark),
                                    border = BentoCardDefaults.borderStroke(isDark),
                                    shadowElevation = BentoCardDefaults.DefaultElevation,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .testTag("activity_search_sort_button"),
                                    onClick = { showSortBottomSheet = true }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.SwapVert,
                                            contentDescription = "Sort",
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                            modifier = Modifier.size(24.dp)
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

    // Redesigned Transaction Details Bottom Sheet
    selectedTxForDetails?.let { tx ->
        TransactionDetailsBottomSheet(
            transaction = tx,
            accounts = accounts,
            categories = categories,
            budgets = budgets,
            currencySymbol = currencySymbol,
            language = language,
            enableSubcategories = extendedSettings.enableSubcategories,
            onDismiss = { selectedTxForDetails = null },
            onDuplicate = { targetTx ->
                selectedTxForDetails = null
                viewModel.duplicateTransaction(targetTx)
            },
            onEdit = { targetTx ->
                selectedTxForDetails = null
                viewModel.transactionToEdit.value = targetTx
                viewModel.openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
            },
            onDelete = { targetTx ->
                txToDelete = targetTx
                selectedTxForDetails = null
            }
        )
    }

    // Delete Confirmation Dialog
    txToDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { txToDelete = null },
            modifier = Modifier.testTag("tx_delete_confirm_dialog"),
            title = { Text(if (isBn) "লেনদেন মুছবেন?" else "Delete Transaction") },
            text = { Text(if (isBn) "আপনি কি নিশ্চিত যে \"${tx.title}\" স্থায়ীভাবে মুছে ফেলবেন?" else "Are you sure you want to permanently delete \"${tx.title}\"? Account balances will be reverted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTransaction(tx.id)
                        txToDelete = null
                    },
                    modifier = Modifier.testTag("tx_delete_confirm_button")
                ) {
                    Text(if (isBn) "মুছুন" else "Delete", color = ExpenseRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { txToDelete = null },
                    modifier = Modifier.testTag("tx_delete_cancel_button")
                ) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            }
        )
    }

    // Sort Bottom Sheet
    if (showSortBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortBottomSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isBn) "সাজানোর ধরণ" else "Sort Transactions",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                val sortOptions = listOf(
                    ActivitySort.NEWEST to AppStrings.t("sort_newest", language),
                    ActivitySort.OLDEST to AppStrings.t("sort_oldest", language),
                    ActivitySort.HIGHEST_AMOUNT to AppStrings.t("sort_highest", language),
                    ActivitySort.LOWEST_AMOUNT to AppStrings.t("sort_lowest", language)
                )

                sortOptions.forEach { (sortOpt, label) ->
                    val isSelected = selectedSort == sortOpt
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else BentoCardDefaults.containerColor(isDark),
                        border = if (isSelected) null else BentoCardDefaults.borderStroke(isDark),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.activitySort.value = sortOpt
                                showSortBottomSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Sort,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Filter Bottom Sheet
    if (showFilterBottomSheet) {
        ApplyFiltersBottomSheet(
            onDismiss = { showFilterBottomSheet = false },
            currentType = selectedFilter,
            currentTimeRange = selectedTimeRange,
            currentCustomDateRange = customDateRange,
            currentCategory = selectedCategoryFilter,
            currentAccountId = selectedAccountIdFilter,
            accounts = accounts,
            categories = categories,
            currencySymbol = currencySymbol,
            language = language,
            transactions = transactions,
            categorySortTypes = categorySortTypes,
            startOfWeek = extendedSettings.startOfWeek,
            onApply = { type, timeRange, customRange, cat, accId ->
                viewModel.activityFilter.value = type
                selectedTimeRange = timeRange
                customDateRange = customRange
                customDateRangeLabel = if (customRange != null) {
                    val sCal = Calendar.getInstance().apply { timeInMillis = customRange.first }
                    val eCal = Calendar.getInstance().apply { timeInMillis = customRange.second }
                    val sMonth = SimpleDateFormat("MMM", Locale.US).format(Date(customRange.first))
                    val eMonth = SimpleDateFormat("MMM", Locale.US).format(Date(customRange.second))
                    val sDay = sCal.get(Calendar.DAY_OF_MONTH)
                    val eDay = eCal.get(Calendar.DAY_OF_MONTH)
                    if (sCal.get(Calendar.YEAR) == eCal.get(Calendar.YEAR)) {
                        "$sMonth $sDay - $eMonth $eDay"
                    } else {
                        val sYear = sCal.get(Calendar.YEAR)
                        val eYear = eCal.get(Calendar.YEAR)
                        "$sMonth $sDay, $sYear - $eMonth $eDay, $eYear"
                    }
                } else null
                selectedCategoryFilter = cat
                viewModel.activitySelectedCategory.value = cat
                viewModel.activityCustomDateRange.value = customRange
                viewModel.activityDateRangeLabel.value = customDateRangeLabel
                selectedAccountIdFilter = accId
                isFilteredReportMode = true
                showFilterBottomSheet = false
            }
        )
    }

    // Bulk Delete Confirmation Dialog
    if (showBulkDeleteConfirm && selectedTxIds.isNotEmpty()) {
        BulkDeleteConfirmDialog(
            selectedCount = selectedTxIds.size,
            language = language,
            onDismiss = { showBulkDeleteConfirm = false },
            onConfirm = {
                val idsToDelete = selectedTxIds
                showBulkDeleteConfirm = false
                selectedTxIds = emptySet()
                viewModel.bulkDeleteTransactions(idsToDelete)
            }
        )
    }

    // Bulk Change Category Bottom Sheet
    if (showBulkCategorySheet && selectedTxIds.isNotEmpty()) {
        val selectedTxs = remember(selectedTxIds, filteredList) {
            filteredList.filter { it.id in selectedTxIds }
        }
        BulkCategoryPickerSheet(
            selectedTransactions = selectedTxs,
            categories = categories,
            language = language,
            onDismiss = { showBulkCategorySheet = false },
            onSelectCategory = { newCategory ->
                val idsToUpdate = selectedTxIds
                showBulkCategorySheet = false
                selectedTxIds = emptySet()
                viewModel.bulkUpdateTransactionCategory(idsToUpdate, newCategory)
            }
        )
    }

    // Bulk Change Wallet Bottom Sheet
    if (showBulkWalletSheet && selectedTxIds.isNotEmpty()) {
        BulkWalletPickerSheet(
            selectedCount = selectedTxIds.size,
            accounts = accounts,
            currencySymbol = currencySymbol,
            language = language,
            onDismiss = { showBulkWalletSheet = false },
            onSelectWallet = { newAccountId ->
                val idsToUpdate = selectedTxIds
                showBulkWalletSheet = false
                selectedTxIds = emptySet()
                viewModel.bulkUpdateTransactionWallet(idsToUpdate, newAccountId)
            }
        )
    }
}

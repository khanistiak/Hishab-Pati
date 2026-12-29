package com.example.ui

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import java.util.Calendar
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.backup.AutoBackupFrequency
import com.example.data.backup.AutoBackupScheduler
import com.example.data.notification.ReminderScheduler
import com.example.data.backup.BackupDiagnosticError
import com.example.data.backup.BackupErrorCode
import com.example.data.backup.BackupPreview
import com.example.data.backup.BackupRestoreException
import com.example.data.backup.JsonBackupManager
import com.example.data.backup.RestoreMode
import com.example.data.backup.RestoreProgress
import com.example.data.backup.RestoreStage
import com.example.data.backup.RestoreUiState
import com.example.data.backup.SampleDataGenerator
import com.example.data.firebase.CloudBackupInfo
import com.example.data.firebase.FirestoreWalletRepository
import com.example.data.local.AppDatabase
import com.example.data.local.ExtendedSettingsState
import com.example.data.local.InitialData
import com.example.data.local.UserSettingsPreferences
import com.example.data.local.CategorySortType
import com.example.data.local.loadCategorySortType
import com.example.data.local.saveCategorySortType
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.AppSettingsEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.SavingsGoalContribution
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.SubcategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.INTERNAL_NATURE_NONE_TAG
import com.example.data.local.entity.SpendingNature
import com.example.data.local.entity.extractExplicitTransferNeutral
import com.example.data.local.entity.extractInternalDebtId
import com.example.data.local.entity.extractSpendingNature
import com.example.data.local.entity.withUpdatedSpendingNatureTag
import com.example.data.local.entity.savingsKind
import com.example.data.local.entity.savingsNextDueDateMillis
import com.example.data.local.entity.savingsPaidInstallments
import com.example.data.local.entity.savingsTotalInstallments
import com.example.data.local.entity.stripInternalDebtTags
import com.example.data.local.entity.withUpdatedNoteFields
import com.example.data.local.entity.SavingsAccountKind
import com.example.data.model.AccountSortOption
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundTextureOption
import com.example.data.model.DebtType
import com.example.data.model.SavingsInstrument
import com.example.data.model.SavingsInstrumentEntry
import com.example.data.model.SavingsInstrumentType
import com.example.data.model.ThemeColorOption
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionType
import com.example.data.notification.NotificationHelper
import com.example.data.notification.NotificationStore
import com.example.data.repository.WalletRepository
import com.example.ui.screens.plan.RateFetchResult
import com.example.data.update.ChangelogSource
import com.example.data.update.GitHubReleaseInfo
import com.example.data.update.GitHubUpdateManager
import com.example.data.update.InstallApkResult
import com.example.data.update.LocalBundledChangelog
import com.example.data.update.ReleaseNoteEntry
import com.example.data.update.UpdateState
import com.example.data.update.WhatsNewRepository
import com.example.data.update.WhatsNewUiState
import com.example.ui.navigation.NavigationScrollStateStore
import com.example.ui.navigation.SubScreenNavEntry
import com.example.ui.screens.insights.InsightsTabMode
import com.example.ui.screens.notifications.NotificationDestinationType
import com.example.ui.screens.notifications.generateRealNotifications
import com.example.ui.screens.plan.CurrencyRateRepository
import com.example.ui.screens.plan.calculateDebtRemaining
import com.example.ui.screens.plan.isDebtAdditionTransaction
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.voice.ParsedVoiceTransaction
import com.example.voice.VoiceTransactionParser
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class UndoableSnackbarAction(
    val id: Long = System.nanoTime(),
    val message: String,
    val actionLabel: String,
    val onUndo: () -> Unit
)

data class CurrencyConverterUiState(
    val fromCode: String = "BDT",
    val toCode: String = "USD",
    val amountInput: String = "1000",
    val ratesPerUsd: Map<String, Double> = emptyMap(),
    val customOverrides: Map<String, Double> = emptyMap(),
    val lastUpdatedMillis: Long = 0L,
    val isRefreshing: Boolean = false,
    val isOfflineFallback: Boolean = false
)

enum class MainTab {
    HOME,
    ACTIVITY,
    PLAN,
    INSIGHTS
}

enum class SubScreen {
    NONE,
    ACCOUNTS_MANAGEMENT,
    ADD_EDIT_TRANSACTION,
    SETTINGS,
    PROFILE_SETTINGS,
    THEME_SETTINGS,
    LIQUID_GLASS_SETTINGS,
    CARD_DESIGN_SETTINGS,
    CATEGORIES_MANAGEMENT,
    ACCOUNT_DETAIL,
    EDIT_ACCOUNT,
    ADJUST_BALANCE,
    BUDGET_DASHBOARD,
    BUDGET_DETAILS,
    ADD_BUDGET,
    CURRENCY_SELECTION,
    MANAGE_DEBTS,
    DEBT_DETAILS,
    ADD_DEBT,
    GOAL_DETAILS,
    NEW_SAVINGS_GOAL,
    CURRENCY_CONVERTER,
    MONTHLY_RECAP,
    SPENDING_COMPARISON,
    INCOME_TRACKER,
    CALENDAR,
    ADD_DEBT_TRANSACTION,
    NOTIFICATIONS,
    NOTIFICATION_MANAGER,
    USER_PROFILE,
    BACKUP_RESTORE,
    ABOUT,
    WHATS_NEW,
    FILTERED_REPORTS,
    ALL_SAVINGS_GOALS,
    TOTAL_SAVINGS,
    SAVINGS_ITEM_DETAIL,
    ADD_EDIT_SAVINGS,
    UPCOMING_BILLS,
    WIDGET_SETTINGS,
    APP_LOCK,
    EMI_CALCULATOR,
    RULE_503020_PLANNER,
    SPENDING_STREAK,
    FINANCIAL_HEALTH
}

data class FilteredReportArgs(
    val category: String? = null,
    val subcategory: String? = null,
    val dateRange: Pair<Long, Long>? = null,
    val dateRangeLabel: String? = null,
    val filterType: ActivityFilterType = ActivityFilterType.EXPENSES,
    val accountId: String? = null,
    val searchQuery: String = ""
)

data class BudgetDetailsArgs(
    val budgetId: String? = null,
    val categoryName: String,
    val subcategoryName: String = "",
    val year: Int,
    val month: Int,
    val iconName: String = "category",
    val colorHex: String = "#4F46E5"
) {
    val uniqueKey: String
        get() = if (subcategoryName.isNotBlank()) "$categoryName::$subcategoryName" else categoryName
}

enum class InsightsPeriod(val label: String, val bnLabel: String) {
    DAILY("Daily", "দৈনিক"),
    THIS_WEEK("This Week", "এই সপ্তাহ"),
    THIS_MONTH("This Month", "এই মাস"),
    LAST_MONTH("Last Month", "গত মাস"),
    THREE_MONTHS("3 Months", "৩ মাস"),
    SIX_MONTHS("6 Months", "৬ মাস"),
    THIS_YEAR("This Year", "এই বছর"),
    LAST_YEAR("Last Year", "গত বছর"),
    CUSTOM("Custom", "কাস্টম")
}

enum class ActivityFilterType(val label: String) {
    ALL("All"),
    EXPENSES("Expenses"),
    INCOME("Income"),
    TRANSFERS("Transfers")
}

enum class ActivitySort(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    HIGHEST_AMOUNT("Highest Amount"),
    LOWEST_AMOUNT("Lowest Amount")
}

data class NetWorthSummary(
    val netWorth: Double = 0.0,
    val totalAssets: Double = 0.0,
    val totalLiabilities: Double = 0.0
)

enum class HomeCardStyle {
    BALANCE_CARD,
    STACK,
    CAROUSEL;

    fun next(): HomeCardStyle = when (this) {
        BALANCE_CARD -> STACK
        STACK -> CAROUSEL
        CAROUSEL -> BALANCE_CARD
    }
}

enum class BalanceCardStyle {
    STANDARD,
    GRADIENT
}

val DEFAULT_HOME_SECTIONS: List<String> = listOf(
    "budget",
    "bills",
    "recent_activity",
    "savings",
    "financial_health",
    "smart_insights",
    "top_spending",
    "spending_by_day",
    "spending_streak",
    "shortcuts"
)

data class HomeCustomization(
    val cardStyle: HomeCardStyle = HomeCardStyle.STACK,
    val balanceCardStyle: BalanceCardStyle = BalanceCardStyle.STANDARD,
    val showBudgetProgress: Boolean = true,
    val showUpcomingBills: Boolean = true,
    val showRecentActivity: Boolean = true,
    val showSavingsGoals: Boolean = true,
    val showFinancialHealth: Boolean = true,
    val showSmartInsights: Boolean = true,
    val showTopSpending: Boolean = true,
    val showSpendingByDay: Boolean = true,
    val showSpendingStreak: Boolean = true,
    val showQuickShortcuts: Boolean = true,
    val sectionOrder: List<String> = DEFAULT_HOME_SECTIONS
)

enum class ActiveWalletSheet {
    NONE,
    SOURCE,
    DESTINATION
}

data class TransactionDraftState(
    val editingTransactionId: String? = null,
    val selectedType: TransactionType = TransactionType.EXPENSE,
    val expression: String = "",
    val transferFeeExpression: String = "",
    val isCalculatorVisible: Boolean = false,
    val title: String = "",
    val selectedCategoryName: String = "Food & Dining",
    val selectedSubcategoryName: String? = null,
    val selectedAccountId: String = "",
    val selectedToAccountId: String = "",
    val userManuallyChangedWallet: Boolean = false,
    val selectedDateTimestamp: Long = System.currentTimeMillis(),
    val notes: String = "",
    val activeWalletSheet: ActiveWalletSheet = ActiveWalletSheet.NONE,
    val optimisticCategories: List<CategoryEntity> = emptyList(),
    val optimisticSubcategories: List<SubcategoryEntity> = emptyList(),
    val newlyCreatedCategoryName: String? = null,
    val voiceOrReceiptNotice: String? = null,
    val isReceiptNotice: Boolean = false,
    val excludeFromBudgets: Boolean = false,
    val assignedBudgetIds: Set<String> = emptySet(),
    val spendingNature: SpendingNature? = null,
    val userManuallyChangedSpendingNature: Boolean = false,
    val transferNature: SpendingNature? = null,
    val userManuallyChangedTransferNature: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    val repository = WalletRepository(database)

    val backupManager = JsonBackupManager(database, application)
    val firestoreRepository = FirestoreWalletRepository(application)
    val isSyncingCloud = MutableStateFlow(false)

    val accounts: StateFlow<List<AccountEntity>> = repository.accounts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val subcategories: StateFlow<List<SubcategoryEntity>> = repository.subcategories
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repository.budgets
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val debts: StateFlow<List<DebtEntity>> = repository.debts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val savingsGoals: StateFlow<List<SavingsGoalEntity>> = repository.savingsGoals
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val settings: StateFlow<AppSettingsEntity?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _extendedSettings = MutableStateFlow(UserSettingsPreferences.load(application))
    val extendedSettings: StateFlow<ExtendedSettingsState> = _extendedSettings.asStateFlow()

    val widgetSettings: StateFlow<com.example.widget.WidgetSettingsState> =
        com.example.widget.WidgetSettingsStore.stateFlow(application)

    private val _categorySortTypes = MutableStateFlow(
        mapOf(
            com.example.ui.util.CategoryOrderingUtil.TAB_EXPENSE to UserSettingsPreferences.loadCategorySortType(application, com.example.ui.util.CategoryOrderingUtil.TAB_EXPENSE),
            com.example.ui.util.CategoryOrderingUtil.TAB_INCOME to UserSettingsPreferences.loadCategorySortType(application, com.example.ui.util.CategoryOrderingUtil.TAB_INCOME),
            com.example.ui.util.CategoryOrderingUtil.TAB_TRANSFER to UserSettingsPreferences.loadCategorySortType(application, com.example.ui.util.CategoryOrderingUtil.TAB_TRANSFER)
        )
    )
    val categorySortTypes: StateFlow<Map<Int, CategorySortType>> = _categorySortTypes.asStateFlow()

    val notificationStore = NotificationStore(application)
    val unreadNotificationCount: StateFlow<Int> = combine(
        budgets,
        debts,
        accounts,
        transactions,
        NotificationStore.updates
    ) { bList, dList, aList, tList, _ ->
        val s = settings.value
        val ext = _extendedSettings.value
        generateRealNotifications(
            budgets = bList,
            debts = dList,
            accounts = aList,
            transactions = tList,
            currencySymbol = s?.currencySymbol ?: "৳",
            language = s?.language ?: AppLanguage.ENGLISH,
            notificationStore = notificationStore,
            extendedSettings = ext
        ).count { !it.isRead }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val selectedDebt = MutableStateFlow<DebtEntity?>(null)
    val debtFilterType = MutableStateFlow(DebtType.BORROWED)
    val debtToEdit = MutableStateFlow<DebtEntity?>(null)
    val selectedDebtForTransaction = MutableStateFlow<DebtEntity?>(null)
    val debtTransactionType = MutableStateFlow("REPAYMENT")
    val showSettledDebts = MutableStateFlow(false)

    val selectedSavingsGoal = MutableStateFlow<SavingsGoalEntity?>(null)
    val selectedGoalId: StateFlow<String?> = combine(selectedSavingsGoal) { args ->
        (args[0] as? SavingsGoalEntity)?.id
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val savingsGoalToEdit = MutableStateFlow<SavingsGoalEntity?>(null)
    private val _savingsGoalContributions = MutableStateFlow(
        UserSettingsPreferences.loadSavingsGoalContributions(getApplication())
    )
    val savingsGoalContributions: StateFlow<List<SavingsGoalContribution>> =
        _savingsGoalContributions.asStateFlow()

    private val _savingsInstruments = MutableStateFlow(
        UserSettingsPreferences.loadSavingsInstruments(getApplication())
    )
    val savingsInstruments: StateFlow<List<SavingsInstrument>> =
        _savingsInstruments.asStateFlow()

    private val _savingsInstrumentEntries = MutableStateFlow(
        UserSettingsPreferences.loadSavingsInstrumentEntries(getApplication())
    )
    val savingsInstrumentEntries: StateFlow<List<SavingsInstrumentEntry>> =
        _savingsInstrumentEntries.asStateFlow()

    val selectedSavingsInstrument = MutableStateFlow<SavingsInstrument?>(null)
    val savingsInstrumentToEdit = MutableStateFlow<SavingsInstrument?>(null)
    val defaultSavingsInstrumentType = MutableStateFlow(SavingsInstrumentType.DPS)

    private val _recurringRules = MutableStateFlow(
        UserSettingsPreferences.loadRecurringRules(getApplication())
    )
    val recurringRules: StateFlow<List<com.example.ui.screens.plan.RecurringCommitmentRule>> =
        _recurringRules.asStateFlow()

    private val pendingRecurringLogJobs = mutableMapOf<String, kotlinx.coroutines.Job>()
    private val _pendingRecurringLogs = MutableStateFlow<Map<String, com.example.ui.screens.plan.PendingRecurringLogState>>(emptyMap())
    val pendingRecurringLogs: StateFlow<Map<String, com.example.ui.screens.plan.PendingRecurringLogState>> =
        _pendingRecurringLogs.asStateFlow()

    private val _currentTab = MutableStateFlow(MainTab.HOME)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _currentSubScreen = MutableStateFlow(SubScreen.NONE)
    val currentSubScreen: StateFlow<SubScreen> = _currentSubScreen.asStateFlow()

    val activitySearchQuery = MutableStateFlow("")
    val activityFilter = MutableStateFlow(ActivityFilterType.ALL)
    val activitySort = MutableStateFlow(ActivitySort.NEWEST)
    val activitySelectedCategory = MutableStateFlow<String?>(null)
    val activitySelectedAccount = MutableStateFlow<String?>(null)
    val activityCustomDateRange = MutableStateFlow<Pair<Long, Long>?>(null)
    val activityDateRangeLabel = MutableStateFlow<String?>(null)

    val insightsTabMode = MutableStateFlow(InsightsTabMode.EXPENSE)
    val insightsPeriod = MutableStateFlow(InsightsPeriod.THIS_MONTH)
    val insightsPeriodOffset = MutableStateFlow(0)
    val insightsCustomStartDate = MutableStateFlow<Long?>(null)
    val insightsCustomEndDate = MutableStateFlow<Long?>(null)
    val insightsSelectedCategory = MutableStateFlow<String?>(null)
    val filteredReportArgs = MutableStateFlow<FilteredReportArgs?>(null)

    fun openFilteredReports(
        category: String? = null,
        subcategory: String? = null,
        dateRange: Pair<Long, Long>? = null,
        dateRangeLabel: String? = null,
        filterType: ActivityFilterType = ActivityFilterType.EXPENSES,
        accountId: String? = null,
        searchQuery: String = ""
    ) {
        filteredReportArgs.value = FilteredReportArgs(
            category = category,
            subcategory = subcategory,
            dateRange = dateRange,
            dateRangeLabel = dateRangeLabel,
            filterType = filterType,
            accountId = accountId,
            searchQuery = searchQuery
        )
        openSubScreen(SubScreen.FILTERED_REPORTS)
    }

    fun navigateToActivityWithFilter(
        category: String? = null,
        subcategory: String? = null,
        query: String? = null,
        dateRange: Pair<Long, Long>? = null,
        dateRangeLabel: String? = null,
        filterType: ActivityFilterType? = null,
        clearAccountFilter: Boolean = false
    ) {
        activitySelectedCategory.value = category
        activitySearchQuery.value = query ?: subcategory ?: ""
        activityCustomDateRange.value = dateRange
        activityDateRangeLabel.value = dateRangeLabel
        if (filterType != null) {
            activityFilter.value = filterType
        }
        if (clearAccountFilter) {
            activitySelectedAccount.value = null
        }
        openSubScreen(SubScreen.NONE)
        _currentTab.value = MainTab.ACTIVITY
    }

    fun clearActivityFilters() {
        activitySearchQuery.value = ""
        activityFilter.value = ActivityFilterType.ALL
        activitySelectedCategory.value = null
        activitySelectedAccount.value = null
        activityCustomDateRange.value = null
        activityDateRangeLabel.value = null
    }

    val transactionToEdit = MutableStateFlow<TransactionEntity?>(null)
    val newTransactionInitialType = MutableStateFlow(TransactionType.EXPENSE)

    private fun loadHomeCustomization(): HomeCustomization =
        UserSettingsPreferences.loadHomeCustomization(getApplication())

    val homeCustomization = MutableStateFlow(loadHomeCustomization())

    fun updateHomeCustomization(customization: HomeCustomization) {
        val normalized = customization.copy(
            sectionOrder = UserSettingsPreferences.normalizeHomeSectionOrder(customization.sectionOrder)
        )
        homeCustomization.value = normalized
        UserSettingsPreferences.saveHomeCustomization(getApplication(), normalized)
    }

    fun updateExtendedSettings(transform: (ExtendedSettingsState) -> ExtendedSettingsState) {
        val updated = transform(_extendedSettings.value)
        _extendedSettings.value = updated
        runCatching {
            UserSettingsPreferences.save(getApplication(), updated)
        }
        runCatching {
            ReminderScheduler.sync(getApplication(), updated)
        }
    }

    fun setDailyLoggingReminder(
        enabled: Boolean,
        hour: Int = _extendedSettings.value.dailyLoggingReminderHour,
        minute: Int = _extendedSettings.value.dailyLoggingReminderMinute
    ) {
        updateExtendedSettings { it.withDailyLoggingReminder(enabled = enabled, hour = hour, minute = minute) }
    }

    fun setCreditPaymentDueReminder(
        enabled: Boolean,
        remindMeOption: String = _extendedSettings.value.creditPaymentRemindMeOption,
        hour: Int = _extendedSettings.value.billReminderHour,
        minute: Int = _extendedSettings.value.billReminderMinute
    ) {
        updateExtendedSettings {
            it.withCreditPaymentDueReminder(
                enabled = enabled,
                remindMeOption = remindMeOption,
                hour = hour,
                minute = minute
            )
        }
    }

    fun setOverdueAlerts(enabled: Boolean) {
        updateExtendedSettings { it.withOverdueAlerts(enabled = enabled) }
    }

    fun setGoalMilestoneAlerts(enabled: Boolean) {
        updateExtendedSettings { it.withGoalMilestoneAlerts(enabled = enabled) }
    }

    fun setBorrowLendingAlerts(enabled: Boolean) {
        updateExtendedSettings { it.withBorrowLendingAlerts(enabled = enabled) }
    }

    fun setCreditStatementClosingReminder(enabled: Boolean) {
        updateExtendedSettings { it.withCreditStatementClosingReminder(enabled = enabled) }
    }

    fun setPlannedPaymentsSummary(
        enabled: Boolean,
        hour: Int = _extendedSettings.value.plannedPaymentsReminderHour,
        minute: Int = _extendedSettings.value.plannedPaymentsReminderMinute
    ) {
        updateExtendedSettings { it.withPlannedPaymentsSummary(enabled = enabled, hour = hour, minute = minute) }
    }

    fun setEnableSubcategories(enabled: Boolean) {
        updateExtendedSettings { it.copy(enableSubcategories = enabled) }
    }

    fun setAutoOpenAmountKeypad(enabled: Boolean) {
        updateExtendedSettings { it.copy(autoOpenAmountKeypad = enabled) }
    }

    fun setDefaultWalletId(walletId: String?) {
        updateExtendedSettings { it.copy(defaultWalletId = walletId ?: "") }
    }

    fun refreshWidgetSettingsFromStore() {
        com.example.widget.WidgetSettingsStore.load(getApplication())
    }

    fun setWidgetBalanceSource(
        source: com.example.widget.WidgetBalanceSource,
        walletId: String? = null
    ) {
        val visibleAccounts = accounts.value.filter { !it.isHidden }
        com.example.widget.WidgetSettingsStore.update(getApplication()) { current ->
            val resolvedWalletId = when (source) {
                com.example.widget.WidgetBalanceSource.TOTAL_BALANCE -> current.selectedWalletId
                com.example.widget.WidgetBalanceSource.SELECTED_WALLET -> {
                    val requestedId = walletId?.trim().orEmpty()
                    if (requestedId.isNotEmpty() && visibleAccounts.any { it.id == requestedId }) {
                        requestedId
                    } else if (current.selectedWalletId.isNotBlank() &&
                        visibleAccounts.any { it.id == current.selectedWalletId }
                    ) {
                        current.selectedWalletId
                    } else {
                        visibleAccounts.firstOrNull()?.id.orEmpty()
                    }
                }
            }
            current.copy(
                balanceSource = source,
                selectedWalletId = resolvedWalletId
            )
        }
        com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
    }

    fun setWidgetSelectedWallet(walletId: String) {
        val cleanId = walletId.trim()
        com.example.widget.WidgetSettingsStore.update(getApplication()) { current ->
            current.copy(
                balanceSource = com.example.widget.WidgetBalanceSource.SELECTED_WALLET,
                selectedWalletId = cleanId
            )
        }
        com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
    }

    fun setWidgetHideBalance(hide: Boolean) {
        com.example.widget.WidgetSettingsStore.update(getApplication()) { current ->
            current.copy(hideBalance = hide)
        }
        com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
    }

    fun setWidgetExpandedSection(section: com.example.widget.WidgetExpandedSection) {
        com.example.widget.WidgetSettingsStore.update(getApplication()) { current ->
            current.copy(expandedSection = section)
        }
        com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
    }

    fun setStartOfWeek(calendarDay: Int) {
        updateExtendedSettings { it.copy(startOfWeek = calendarDay) }
    }

    fun setBillingCycle(
        useCustom: Boolean,
        startDay: Int,
        durationDays: Int = 0,
        endDay: Int = 0
    ) {
        val clampedDay = if (useCustom) startDay.coerceIn(1, 31) else 1
        val clampedEndDay = if (useCustom) endDay.coerceIn(0, 31) else 0
        val clampedDuration = if (useCustom && clampedEndDay !in 1..31) durationDays.coerceIn(0, 31) else 0
        updateExtendedSettings {
            it.copy(
                useCustomBillingCycle = useCustom,
                billingCycleStartDay = clampedDay,
                billingCycleDurationDays = clampedDuration,
                billingCycleEndDay = clampedEndDay
            )
        }
    }

    fun setUseScreenLock(enabled: Boolean) {
        toggleAppLock(enabled)
    }

    fun setAppLockAutoLockOption(option: com.example.data.local.AppLockAutoLockOption) {
        updateExtendedSettings { it.copy(appLockAutoLockOption = option.storageKey) }
    }

    fun saveAppLockPin(pin: String, enableLock: Boolean = false): Boolean {
        val saved = UserSettingsPreferences.saveAppLockPin(getApplication(), pin)
        if (saved) {
            updateExtendedSettings { current ->
                current.copy(
                    hasAppLockPin = true,
                    useScreenLock = if (enableLock) true else current.useScreenLock
                )
            }
            if (enableLock) {
                toggleAppLock(true)
            }
        }
        return saved
    }

    fun clearAppLockPin(disableLockIfNoDeviceLock: Boolean = false) {
        UserSettingsPreferences.clearAppLockPin(getApplication())
        updateExtendedSettings { current ->
            current.copy(
                hasAppLockPin = false,
                useScreenLock = if (disableLockIfNoDeviceLock) false else current.useScreenLock
            )
        }
        if (disableLockIfNoDeviceLock) {
            toggleAppLock(false)
        }
    }

    fun verifyAppLockPin(pin: String): Boolean {
        return UserSettingsPreferences.verifyAppLockPin(getApplication(), pin)
    }

    fun getSecurityQuestionIds(): List<String> {
        return UserSettingsPreferences.getSecurityQuestionIds(getApplication())
    }

    fun saveSecurityQuestions(questionAnswerPairs: List<Pair<String, String>>): Boolean {
        val saved = UserSettingsPreferences.saveSecurityQuestions(getApplication(), questionAnswerPairs)
        if (saved) {
            updateExtendedSettings { current ->
                current.copy(hasSecurityQuestions = true)
            }
        }
        return saved
    }

    fun verifySecurityAnswers(answersByQuestionId: Map<String, String>): Boolean {
        return UserSettingsPreferences.verifySecurityAnswers(getApplication(), answersByQuestionId)
    }

    fun resetPinWithSecurityQuestions(
        answersByQuestionId: Map<String, String>,
        newPin: String
    ): Boolean {
        if (!UserSettingsPreferences.verifySecurityAnswers(getApplication(), answersByQuestionId)) {
            return false
        }
        return saveAppLockPin(newPin, enableLock = false)
    }

    fun clearSecurityQuestions() {
        UserSettingsPreferences.clearSecurityQuestions(getApplication())
        updateExtendedSettings { current ->
            current.copy(hasSecurityQuestions = false)
        }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        updateExtendedSettings { it.copy(hapticFeedbackEnabled = enabled) }
    }

    fun setTextScale(scale: Float) {
        val clamped = scale.coerceIn(0.85f, 1.20f)
        val rounded = (kotlin.math.round(clamped * 20f) / 20f).coerceIn(0.85f, 1.20f)
        updateExtendedSettings { it.copy(textScale = rounded) }
    }

    fun setCategoryCardDesign(
        type: AccountType,
        design: com.example.data.local.WalletCardDesign
    ) {
        updateExtendedSettings { current ->
            when (type) {
                AccountType.BANK -> current.copy(bankCardDesign = design.storageKey)
                AccountType.CREDIT_CARD -> current.copy(creditCardDesign = design.storageKey)
                AccountType.CASH -> current.copy(cashCardDesign = design.storageKey)
                AccountType.MFS -> current.copy(mfsCardDesign = design.storageKey)
                AccountType.OTHER -> current.copy(bankCardDesign = design.storageKey)
            }
        }
    }

    val isVoiceDialogVisible = MutableStateFlow(false)
    val voiceParsedResult = MutableStateFlow<ParsedVoiceTransaction?>(null)
    val pendingStartReceiptScan = MutableStateFlow(false)

    val backupPreviewState = MutableStateFlow<BackupPreview?>(null)
    val backupJsonStringPending = MutableStateFlow<String?>(null)
    val backupFileNamePending = MutableStateFlow<String?>(null)
    val restoreUiState = MutableStateFlow<RestoreUiState>(RestoreUiState.Idle)
    val dashboardRefreshTrigger = MutableStateFlow(0L)
    val userNotificationMessage = MutableStateFlow<String?>(null)
    val undoableSnackbarAction = MutableStateFlow<UndoableSnackbarAction?>(null)

    val selectedAccountId = MutableStateFlow<String?>(null)
    val accountToEdit = MutableStateFlow<AccountEntity?>(null)
    val accountForAdjustBalance = MutableStateFlow<AccountEntity?>(null)
    val preselectedAccountIdForNewTx = MutableStateFlow<String?>(null)
    val accountSortOption = MutableStateFlow(AccountSortOption.CUSTOM)
    val accountGroupByType = MutableStateFlow(false)

    val isBackingUpCloud = MutableStateFlow(false)
    val isRestoringCloud = MutableStateFlow(false)
    val isCheckingCloudBackup = MutableStateFlow(false)
    val cloudBackupInfo = MutableStateFlow<CloudBackupInfo?>(null)

    private val backupPrefs: SharedPreferences by lazy {
        getApplication<Application>().getSharedPreferences("hishab_pati_backup_prefs", Context.MODE_PRIVATE)
    }

    val isCloudSyncEnabled = MutableStateFlow(true)
    val lastLocalBackupTimestamp = MutableStateFlow(
        UserSettingsPreferences.loadLastLocalBackupTimestamp(application)
    )
    val lastCloudBackupTimestamp = MutableStateFlow(0L)
    val lastCloudBackupSize = MutableStateFlow(0L)
    val lastCloudSyncTimestamp = MutableStateFlow(0L)
    val cloudSyncError = MutableStateFlow<String?>(null)
    val currentUser = MutableStateFlow<FirebaseUser?>(runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull())
    val autoBackupFrequency = MutableStateFlow(AutoBackupFrequency.DAILY)

    fun recordLocalBackupTimestamp(timestamp: Long = System.currentTimeMillis()) {
        val safeTs = timestamp.takeIf { it > 0L } ?: System.currentTimeMillis()
        lastLocalBackupTimestamp.value = safeTs
        runCatching {
            UserSettingsPreferences.saveLastLocalBackupTimestamp(getApplication(), safeTs)
        }
    }

    val updateManager = GitHubUpdateManager()
    val updateState: StateFlow<UpdateState> = updateManager.updateState
    val isUpdateDialogVisible = MutableStateFlow(false)
    val lastUpdateCheckTimestamp = MutableStateFlow(
        UserSettingsPreferences.getLastUpdateCheckTimestamp(application)
    )
    val updatePermissionNotice = MutableStateFlow<String?>(null)
    private var updateDownloadJob: Job? = null
    private var updateAutoCheckJob: Job? = null
    private val whatsNewRepository = WhatsNewRepository()
    private val _whatsNewState = MutableStateFlow(
        WhatsNewRepository.resolveEffectiveInstalledVersion(
            GitHubUpdateManager.getInstalledVersionName(application)
        ).let { installedVer ->
            WhatsNewUiState(
                releases = LocalBundledChangelog.entries(installedVer),
                loadedForVersion = installedVer
            )
        }
    )
    val whatsNewState: StateFlow<WhatsNewUiState> = _whatsNewState.asStateFlow()
    private var whatsNewLoadJob: Job? = null
    private val _launchWhatsNewRelease = MutableStateFlow<ReleaseNoteEntry?>(null)
    val launchWhatsNewRelease: StateFlow<ReleaseNoteEntry?> = _launchWhatsNewRelease.asStateFlow()
    private val hasEvaluatedLaunchWhatsNew = AtomicBoolean(false)

    private val _showHomeOnboardingTutorial = MutableStateFlow(
        !UserSettingsPreferences.hasCompletedHomeOnboarding(application)
    )
    val showHomeOnboardingTutorial: StateFlow<Boolean> = _showHomeOnboardingTutorial.asStateFlow()

    fun completeOrSkipHomeOnboarding() {
        if (_showHomeOnboardingTutorial.value) {
            _showHomeOnboardingTutorial.value = false
        }
        UserSettingsPreferences.setHomeOnboardingCompleted(getApplication(), true)
    }
    @Volatile
    private var sessionDismissedUpdateVersion: String? = null
    private var lastObservedAuthUid: String? = currentUser.value?.uid
    private var autoSyncPushJob: Job? = null
    private val isApplyingCloudSync = AtomicBoolean(false)
    private val hasCompletedInitialCloudCheck = AtomicBoolean(false)
    @Volatile
    private var suppressAutoPushUntilMillis: Long = 0L
    @Volatile
    private var lastResumeSyncCheckMillis: Long = 0L

    private fun resolveAuthenticatedUser(): FirebaseUser? {
        return runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            ?: currentUser.value
    }

    private fun getLastAppliedCloudTimestamp(uid: String): Long {
        if (uid.isBlank()) return 0L
        return backupPrefs.getLong("last_applied_cloud_time_$uid", 0L)
    }

    private fun setLastAppliedCloudTimestamp(uid: String, timestamp: Long) {
        if (uid.isBlank() || timestamp <= 0L) return
        backupPrefs.edit().putLong("last_applied_cloud_time_$uid", timestamp).apply()
    }

    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        val newUid = user?.uid
        val uidChanged = newUid != lastObservedAuthUid
        lastObservedAuthUid = newUid
        currentUser.value = user
        if (user != null) {
            if (uidChanged) {
                clearCachedCloudBackupUiState(preserveAppliedMarkers = true)
                AutoBackupScheduler.schedule(getApplication(), autoBackupFrequency.value)
                checkAndSyncOnAppResume(forceCheck = true)
            }
        } else if (uidChanged) {
            autoSyncPushJob?.cancel()
            clearCachedCloudBackupUiState(preserveAppliedMarkers = true)
        }
    }

    init {
        loadPersistedBackupPrefs()
        runCatching {
            Firebase.auth.addAuthStateListener(authListener)
        }
        viewModelScope.launch {
            repository.initializeIfNeeded()
            runCatching {
                val dbSettings = repository.settings.first()
                val ext = _extendedSettings.value
                if (dbSettings != null &&
                    (dbSettings.appLockEnabled != ext.useScreenLock ||
                        dbSettings.notificationsEnabled != ext.notificationsEnabled)
                ) {
                    repository.saveSettings(
                        dbSettings.copy(
                            appLockEnabled = ext.useScreenLock,
                            notificationsEnabled = ext.notificationsEnabled
                        )
                    )
                }
            }
        }
        if (resolveAuthenticatedUser() != null) {
            currentUser.value = resolveAuthenticatedUser()
            lastObservedAuthUid = currentUser.value?.uid
            AutoBackupScheduler.schedule(getApplication(), autoBackupFrequency.value)
            checkAndSyncOnAppResume(forceCheck = true)
        } else {
            hasCompletedInitialCloudCheck.set(true)
        }
        observeLocalDataChangesForAutoSync()
        checkForUpdatesOnLaunch()
    }

    private fun observeLocalDataChangesForAutoSync() {
        viewModelScope.launch {
            var lastFingerprint: Int? = null
            val coreFlow = combine(
                accounts,
                transactions,
                categories,
                subcategories,
                budgets
            ) { accs, txs, cats, subs, bgts ->
                var h = 17
                h = 31 * h + accs.size
                accs.forEach { h = 31 * h + it.id.hashCode() + it.balance.toBits().hashCode() + it.name.hashCode() + it.sortOrder }
                h = 31 * h + txs.size
                txs.forEach { h = 31 * h + it.id.hashCode() + it.amount.toBits().hashCode() + it.updatedAt.hashCode() + it.category.hashCode() + it.subcategory.hashCode() }
                h = 31 * h + cats.size
                cats.forEach {
                    h = 31 * h + it.id.hashCode() +
                        it.sortOrder * 13 +
                        it.name.hashCode() +
                        it.nameBn.hashCode() +
                        it.iconName.hashCode() * 17 +
                        it.colorHex.hashCode() * 23 +
                        if (it.isActive) 1 else 0
                }
                h = 31 * h + subs.size
                subs.forEach { h = 31 * h + it.id.hashCode() + it.sortOrder * 7 + it.name.hashCode() }
                h = 31 * h + bgts.size
                bgts.forEach { h = 31 * h + it.id.hashCode() + it.monthlyLimit.toBits().hashCode() + it.selectedCategories.hashCode() + it.selectedSubcategories.hashCode() }
                h
            }
            val secondaryFlow = combine(
                debts,
                savingsGoals,
                settings,
                _categorySortTypes,
                _extendedSettings
            ) { dbs, goals, st, sortMap, ext ->
                var h = 19
                h = 31 * h + dbs.size
                dbs.forEach { h = 31 * h + it.id.hashCode() + it.amount.toBits().hashCode() + it.paidAmount.toBits().hashCode() + if (it.isSettled) 1 else 0 }
                h = 31 * h + goals.size
                goals.forEach { h = 31 * h + it.id.hashCode() + it.savedAmount.toBits().hashCode() + it.targetAmount.toBits().hashCode() }
                h = 31 * h + (st?.currencyCode?.hashCode() ?: 0)
                h = 31 * h + (st?.language?.name?.hashCode() ?: 0)
                h = 31 * h + (st?.userName?.hashCode() ?: 0)
                h = 31 * h + sortMap.hashCode()
                h = 31 * h + ext.hashCode()
                h
            }
            combine(coreFlow, secondaryFlow) { a, b -> 31 * a + b }.collect { fingerprint ->
                if (lastFingerprint == null) {
                    lastFingerprint = fingerprint
                    return@collect
                }
                if (fingerprint == lastFingerprint) return@collect
                lastFingerprint = fingerprint

                if (!isCloudSyncEnabled.value) return@collect
                if (resolveAuthenticatedUser() == null) return@collect
                if (!hasCompletedInitialCloudCheck.get()) return@collect
                if (isApplyingCloudSync.get() || isRestoringCloud.value || isBackingUpCloud.value) return@collect
                if (System.currentTimeMillis() < suppressAutoPushUntilMillis) return@collect

                scheduleDebouncedAutoSyncPush()
            }
        }
    }

    private fun scheduleDebouncedAutoSyncPush() {
        autoSyncPushJob?.cancel()
        autoSyncPushJob = viewModelScope.launch {
            delay(3500L)
            if (!isCloudSyncEnabled.value) return@launch
            if (resolveAuthenticatedUser() == null) return@launch
            if (isApplyingCloudSync.get() || isRestoringCloud.value || isBackingUpCloud.value) return@launch
            if (System.currentTimeMillis() < suppressAutoPushUntilMillis) return@launch
            performCloudSyncInternal(
                force = false,
                allowPushLocal = true,
                showToasts = false
            )
        }
    }

    private fun loadPersistedBackupPrefs() {
        isCloudSyncEnabled.value = backupPrefs.getBoolean("cloud_sync_enabled", true)
        val savedFreq = backupPrefs.getString("auto_backup_frequency", null)
        autoBackupFrequency.value = savedFreq?.let {
            runCatching { AutoBackupFrequency.valueOf(it) }.getOrNull()
        } ?: AutoBackupFrequency.DAILY
        lastCloudBackupTimestamp.value = backupPrefs.getLong("last_cloud_backup_time", 0L)
        lastCloudBackupSize.value = backupPrefs.getLong("last_cloud_backup_size", 0L)
        lastCloudSyncTimestamp.value = backupPrefs.getLong("last_cloud_sync_time", 0L)
    }

    private fun persistCloudBackupMetadata(timestamp: Long, sizeBytes: Long, syncTimestamp: Long? = null) {
        lastCloudBackupTimestamp.value = timestamp
        lastCloudBackupSize.value = sizeBytes
        val editor = backupPrefs.edit()
            .putLong("last_cloud_backup_time", timestamp)
            .putLong("last_cloud_backup_size", sizeBytes)
        if (syncTimestamp != null) {
            lastCloudSyncTimestamp.value = syncTimestamp
            editor.putLong("last_cloud_sync_time", syncTimestamp)
        }
        editor.apply()
    }

    private fun clearCachedCloudBackupUiState(preserveAppliedMarkers: Boolean = false) {
        cloudBackupInfo.value = null
        lastCloudBackupTimestamp.value = 0L
        lastCloudBackupSize.value = 0L
        lastCloudSyncTimestamp.value = 0L
        cloudSyncError.value = null
        val editor = backupPrefs.edit()
            .remove("last_cloud_backup_time")
            .remove("last_cloud_backup_size")
            .remove("last_cloud_sync_time")
        if (!preserveAppliedMarkers) {
            val uid = resolveAuthenticatedUser()?.uid
            if (!uid.isNullOrBlank()) {
                editor.remove("last_applied_cloud_time_$uid")
            }
        }
        editor.apply()
    }

    override fun onCleared() {
        super.onCleared()
        autoSyncPushJob?.cancel()
        runCatching {
            Firebase.auth.removeAuthStateListener(authListener)
        }
    }

    fun setAutoBackupFrequency(frequency: AutoBackupFrequency) {
        autoBackupFrequency.value = frequency
        backupPrefs.edit().putString("auto_backup_frequency", frequency.name).apply()
        AutoBackupScheduler.schedule(getApplication(), frequency)
    }

    private suspend fun applyRestoredCategorySortTypes(jsonString: String) {
        try {
            val appContext = getApplication<Application>()
            val extracted = backupManager.extractCategorySortTypes(jsonString)
            val restoredCategories = repository.categories.first()
            val updatedMap = _categorySortTypes.value.toMutableMap()

            for (tabIdx in 0..2) {
                val explicitSort = extracted[tabIdx]
                if (explicitSort != null) {
                    UserSettingsPreferences.saveCategorySortType(appContext, tabIdx, explicitSort)
                    updatedMap[tabIdx] = explicitSort
                    continue
                }

                // Backward-compatible detection for backups without explicit categorySortTypes for this tab:
                // Compare restored sortOrder sequence against DEFAULT ordering (covers both built-in & custom categories).
                val tabCats = com.example.ui.util.CategoryOrderingUtil.filterForTab(
                    categories = restoredCategories,
                    tabIndex = tabIdx
                )
                if (tabCats.size >= 2) {
                    val distinctOrders = tabCats.map { it.sortOrder }.toSet()
                    if (distinctOrders.size > 1) {
                        val restoredIds = tabCats
                            .sortedWith(
                                compareBy<CategoryEntity> { it.sortOrder }
                                    .thenBy { it.name.lowercase(Locale.ENGLISH) }
                            )
                            .map { it.id }
                        val defaultIds = com.example.ui.util.CategoryOrderingUtil.sortCategories(
                            categories = tabCats,
                            tabIndex = tabIdx,
                            sortType = CategorySortType.DEFAULT
                        ).map { it.id }
                        if (restoredIds != defaultIds) {
                            UserSettingsPreferences.saveCategorySortType(appContext, tabIdx, CategorySortType.CUSTOM)
                            updatedMap[tabIdx] = CategorySortType.CUSTOM
                        }
                    }
                }
            }
            _categorySortTypes.value = updatedMap
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Never crash restore flow if sort preference extraction fails
        }
    }

    private suspend fun refreshRestoredPreferences(jsonString: String, replaceAll: Boolean) {
        try {
            val appContext = getApplication<Application>()
            runCatching {
                backupManager.applyUserPreferencesFromBackup(
                    jsonString = jsonString,
                    context = appContext,
                    replaceAll = replaceAll
                )
            }
            val restoredExt = runCatching {
                UserSettingsPreferences.load(appContext)
            }.getOrElse { _extendedSettings.value }
            _extendedSettings.value = restoredExt
            runCatching {
                homeCustomization.value = UserSettingsPreferences.loadHomeCustomization(appContext)
            }
            runCatching {
                _pinnedBudgetKeys.value = UserSettingsPreferences.loadPinnedBudgetKeys(appContext)
            }
            runCatching {
                refreshWidgetSettingsFromStore()
            }
            runCatching {
                val dbSettings = repository.settings.first()
                if (dbSettings != null &&
                    (dbSettings.appLockEnabled != restoredExt.useScreenLock ||
                        dbSettings.notificationsEnabled != restoredExt.notificationsEnabled)
                ) {
                    repository.saveSettings(
                        dbSettings.copy(
                            appLockEnabled = restoredExt.useScreenLock,
                            notificationsEnabled = restoredExt.notificationsEnabled
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Never crash restore flow if extended preference reload fails
        }
    }

    fun onBackupScreenOpened() {
        val user = resolveAuthenticatedUser()
        currentUser.value = user
        if (user == null) {
            cloudBackupInfo.value = null
            cloudSyncError.value = null
            return
        }
        if (isCloudSyncEnabled.value) {
            viewModelScope.launch {
                try {
                    performCloudSyncInternal(
                        force = false,
                        allowPushLocal = false,
                        showToasts = false
                    )
                } finally {
                    hasCompletedInitialCloudCheck.set(true)
                }
            }
        } else {
            refreshCloudBackupMetadata()
        }
    }

    fun refreshCloudBackupMetadata() {
        val user = resolveAuthenticatedUser()
        if (user == null) {
            cloudBackupInfo.value = null
            return
        }
        currentUser.value = user
        if (isCheckingCloudBackup.value) return
        viewModelScope.launch {
            isCheckingCloudBackup.value = true
            try {
                val res = firestoreRepository.fetchLatestCloudBackupMetadata()
                if (res.isSuccess) {
                    cloudSyncError.value = null
                    val info = res.getOrNull()
                    cloudBackupInfo.value = info
                    if (info != null) {
                        val lastApplied = getLastAppliedCloudTimestamp(user.uid)
                        val inferredSyncTs = if (
                            lastCloudSyncTimestamp.value <= 0L &&
                            info.uploadedAtTimestamp > 0L &&
                            info.uploadedAtTimestamp <= lastApplied
                        ) {
                            info.uploadedAtTimestamp
                        } else {
                            null
                        }
                        persistCloudBackupMetadata(
                            timestamp = info.uploadedAtTimestamp,
                            sizeBytes = info.fileSizeBytes,
                            syncTimestamp = inferredSyncTs
                        )
                    } else {
                        lastCloudBackupTimestamp.value = 0L
                        lastCloudBackupSize.value = 0L
                        backupPrefs.edit()
                            .remove("last_cloud_backup_time")
                            .remove("last_cloud_backup_size")
                            .apply()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep last known local metadata if offline
            } finally {
                isCheckingCloudBackup.value = false
            }
        }
    }

    /**
     * Checks for newer cloud updates on app launch, resume, or sign-in when Multi-Device Sync is enabled.
     * Throttled so rapid lifecycle transitions do not spam Firestore.
     */
    fun checkAndSyncOnAppResume(forceCheck: Boolean = false) {
        val user = resolveAuthenticatedUser()
        if (user == null) {
            hasCompletedInitialCloudCheck.set(true)
            return
        }
        currentUser.value = user
        val now = System.currentTimeMillis()
        if (!forceCheck && (now - lastResumeSyncCheckMillis) < 15_000L) {
            return
        }
        lastResumeSyncCheckMillis = now

        if (isCloudSyncEnabled.value) {
            viewModelScope.launch {
                try {
                    performCloudSyncInternal(
                        force = false,
                        allowPushLocal = false,
                        showToasts = false
                    )
                } finally {
                    hasCompletedInitialCloudCheck.set(true)
                }
            }
        } else {
            hasCompletedInitialCloudCheck.set(true)
            refreshCloudBackupMetadata()
        }
    }

    fun onUserSignedIn() {
        val user = resolveAuthenticatedUser()
        val prevUid = lastObservedAuthUid
        currentUser.value = user
        lastObservedAuthUid = user?.uid
        if (user != null) {
            if (prevUid != user.uid) {
                clearCachedCloudBackupUiState(preserveAppliedMarkers = true)
            }
            AutoBackupScheduler.schedule(getApplication(), autoBackupFrequency.value)
            // Always check remote cloud backup first on sign-in so a second phone immediately sees
            // and (if Multi-Device Sync is on) pulls the account's latest backup without overwriting it.
            checkAndSyncOnAppResume(forceCheck = true)
        }
    }

    fun onUserSignedOut() {
        autoSyncPushJob?.cancel()
        lastObservedAuthUid = null
        currentUser.value = null
        clearCachedCloudBackupUiState(preserveAppliedMarkers = true)
        AutoBackupScheduler.cancel(getApplication())
    }

    fun setCloudSyncEnabled(enabled: Boolean) {
        val isBangla = settings.value?.language == AppLanguage.BANGLA
        isCloudSyncEnabled.value = enabled
        backupPrefs.edit().putBoolean("cloud_sync_enabled", enabled).apply()
        if (enabled) {
            userNotificationMessage.value = if (isBangla) {
                "মাল্টি-ডিভাইস সিঙ্ক চালু হয়েছে"
            } else {
                "Multi-device sync enabled"
            }
            if (resolveAuthenticatedUser() != null) {
                syncWithCloud(force = true)
            }
        } else {
            autoSyncPushJob?.cancel()
            userNotificationMessage.value = if (isBangla) {
                "মাল্টি-ডিভাইস সিঙ্ক বন্ধ করা হয়েছে"
            } else {
                "Multi-device sync disabled"
            }
        }
    }

    fun backupToCloud() {
        if (isBackingUpCloud.value || isRestoringCloud.value) return
        val isBangla = settings.value?.language == AppLanguage.BANGLA
        val user = resolveAuthenticatedUser()
        if (user == null) {
            userNotificationMessage.value = if (isBangla) {
                "ক্লাউড ব্যাকআপের জন্য প্রথমে গুগল সাইন-ইন করুন"
            } else {
                "Please sign in with Google to back up"
            }
            return
        }
        currentUser.value = user
        viewModelScope.launch {
            isBackingUpCloud.value = true
            userNotificationMessage.value = if (isBangla) {
                "ক্লাউডে ব্যাকআপ নেওয়া হচ্ছে..."
            } else {
                "Backing up to cloud..."
            }
            try {
                val snapshot = backupManager.createBackupSnapshot(
                    prettyPrint = false,
                    categorySortTypes = _categorySortTypes.value
                )
                val res = firestoreRepository.saveCloudBackup(
                    jsonString = snapshot.json,
                    accountsCount = snapshot.accountsCount,
                    transactionsCount = snapshot.transactionsCount,
                    categoriesCount = snapshot.categoriesCount,
                    debtsCount = snapshot.debtsCount,
                    subcategoriesCount = snapshot.subcategoriesCount,
                    budgetsCount = snapshot.budgetsCount,
                    savingsGoalsCount = snapshot.savingsGoalsCount,
                    backupDate = snapshot.backupDate
                )
                if (res.isSuccess) {
                    val info = res.getOrThrow()
                    cloudBackupInfo.value = info
                    setLastAppliedCloudTimestamp(user.uid, info.uploadedAtTimestamp)
                    persistCloudBackupMetadata(
                        timestamp = info.uploadedAtTimestamp,
                        sizeBytes = info.fileSizeBytes,
                        syncTimestamp = info.uploadedAtTimestamp
                    )
                    userNotificationMessage.value = if (isBangla) {
                        "ক্লাউড ব্যাকআপ সফলভাবে সম্পন্ন হয়েছে"
                    } else {
                        "Cloud backup completed"
                    }
                } else {
                    userNotificationMessage.value = res.exceptionOrNull()?.localizedMessage?.take(120)
                        ?: if (isBangla) "ক্লাউড ব্যাকআপ ব্যর্থ হয়েছে" else "Cloud backup failed"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                userNotificationMessage.value = e.localizedMessage?.take(120)
                    ?: if (isBangla) "ক্লাউড ব্যাকআপ ব্যর্থ হয়েছে" else "Cloud backup failed"
            } finally {
                isBackingUpCloud.value = false
            }
        }
    }

    fun restoreFromCloud() {
        if (isRestoringCloud.value || isBackingUpCloud.value) return
        val isBangla = settings.value?.language == AppLanguage.BANGLA
        val user = resolveAuthenticatedUser()
        if (user == null) {
            userNotificationMessage.value = if (isBangla) {
                "রিস্টোর করতে প্রথমে গুগল সাইন-ইন করুন"
            } else {
                "Please sign in with Google to restore"
            }
            return
        }
        currentUser.value = user
        viewModelScope.launch {
            autoSyncPushJob?.cancel()
            isRestoringCloud.value = true
            isApplyingCloudSync.set(true)
            userNotificationMessage.value = if (isBangla) {
                "ক্লাউড ব্যাকআপ রিস্টোর হচ্ছে..."
            } else {
                "Restoring cloud backup..."
            }
            try {
                val fetched = firestoreRepository.fetchLatestCloudBackup()
                if (fetched.isSuccess) {
                    val (json, info) = fetched.getOrThrow()
                    val restoreRes = backupManager.restoreWithDetailedSummary(
                        jsonString = json,
                        replaceAll = true,
                        categorySortTypes = _categorySortTypes.value
                    )
                    if (restoreRes.isSuccess) {
                        applyRestoredCategorySortTypes(json)
                        refreshRestoredPreferences(json, replaceAll = true)
                        cloudBackupInfo.value = info
                        cloudSyncError.value = null
                        val now = System.currentTimeMillis()
                        setLastAppliedCloudTimestamp(user.uid, info.uploadedAtTimestamp.coerceAtLeast(1L))
                        persistCloudBackupMetadata(
                            timestamp = info.uploadedAtTimestamp,
                            sizeBytes = info.fileSizeBytes,
                            syncTimestamp = now
                        )
                        suppressAutoPushUntilMillis = now + 5000L
                        refreshAllApplicationStates()
                        com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
                        val updatedBangla = (repository.settings.first()?.language ?: settings.value?.language) == AppLanguage.BANGLA
                        userNotificationMessage.value = if (updatedBangla) {
                            "ক্লাউড ব্যাকআপ রিস্টোর সম্পন্ন হয়েছে"
                        } else {
                            "Cloud backup restored"
                        }
                    } else {
                        val ex = restoreRes.exceptionOrNull()
                        val errMsg = (ex as? BackupRestoreException)?.diagnostic?.let {
                            if (isBangla) it.userMessageBn else it.userMessageEn
                        } ?: ex?.localizedMessage?.take(120)
                        userNotificationMessage.value = errMsg
                            ?: if (isBangla) "ক্লাউড ব্যাকআপ রিস্টোর করা যায়নি" else "Could not restore cloud backup"
                    }
                } else {
                    val err = fetched.exceptionOrNull()
                    userNotificationMessage.value = if (err is NoSuchElementException) {
                        if (isBangla) {
                            "এই অ্যাকাউন্টে কোনো ক্লাউড ব্যাকআপ পাওয়া যায়নি"
                        } else {
                            "No cloud backup found for this account"
                        }
                    } else {
                        err?.localizedMessage?.take(120)
                            ?: if (isBangla) "ক্লাউড ব্যাকআপ লোড করা যায়নি" else "Could not load cloud backup"
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                userNotificationMessage.value = e.localizedMessage?.take(120)
                    ?: if (isBangla) "ক্লাউড থেকে রিস্টোর করা যায়নি" else "Could not restore from cloud"
            } finally {
                isRestoringCloud.value = false
                isApplyingCloudSync.set(false)
            }
        }
    }

    fun syncWithCloud(force: Boolean = true) {
        val isBangla = settings.value?.language == AppLanguage.BANGLA
        val user = resolveAuthenticatedUser()
        if (user == null) {
            if (force) {
                userNotificationMessage.value = if (isBangla) {
                    "সিঙ্ক করতে প্রথমে গুগল সাইন-ইন করুন"
                } else {
                    "Please sign in with Google to sync"
                }
            }
            return
        }
        currentUser.value = user
        viewModelScope.launch {
            if (force && !isSyncingCloud.value && !isBackingUpCloud.value && !isRestoringCloud.value) {
                userNotificationMessage.value = if (isBangla) {
                    "ক্লাউডের সাথে সিঙ্ক হচ্ছে..."
                } else {
                    "Syncing with cloud..."
                }
            }
            performCloudSyncInternal(
                force = force,
                allowPushLocal = true,
                showToasts = force
            )
        }
    }

    private suspend fun performCloudSyncInternal(
        force: Boolean,
        allowPushLocal: Boolean,
        showToasts: Boolean
    ) {
        val user = resolveAuthenticatedUser() ?: return
        if (isSyncingCloud.value || isBackingUpCloud.value || isRestoringCloud.value) return
        val isBangla = settings.value?.language == AppLanguage.BANGLA
        isSyncingCloud.value = true
        cloudSyncError.value = null
        try {
            val metaRes = firestoreRepository.fetchLatestCloudBackupMetadata()
            if (metaRes.isFailure) {
                val errText = metaRes.exceptionOrNull()?.localizedMessage?.take(120)
                    ?: if (isBangla) "ক্লাউড সিঙ্ক ব্যর্থ হয়েছে" else "Cloud sync failed"
                cloudSyncError.value = errText
                if (showToasts) {
                    userNotificationMessage.value = errText
                }
                return
            }

            val remoteInfo = metaRes.getOrNull()
            cloudBackupInfo.value = remoteInfo
            if (remoteInfo != null) {
                persistCloudBackupMetadata(
                    timestamp = remoteInfo.uploadedAtTimestamp,
                    sizeBytes = remoteInfo.fileSizeBytes
                )
            }

            val lastApplied = getLastAppliedCloudTimestamp(user.uid)
            val hasNewerRemoteBackup = remoteInfo != null &&
                remoteInfo.uploadedAtTimestamp > 0L &&
                remoteInfo.uploadedAtTimestamp > lastApplied

            if (hasNewerRemoteBackup) {
                isApplyingCloudSync.set(true)
                try {
                    val fetched = firestoreRepository.fetchLatestCloudBackup()
                    if (fetched.isSuccess) {
                        val (json, info) = fetched.getOrThrow()
                        val restoreRes = backupManager.restoreWithDetailedSummary(
                            jsonString = json,
                            replaceAll = true,
                            categorySortTypes = _categorySortTypes.value
                        )
                        if (restoreRes.isSuccess) {
                            applyRestoredCategorySortTypes(json)
                            refreshRestoredPreferences(json, replaceAll = true)
                            cloudBackupInfo.value = info
                            cloudSyncError.value = null
                            val now = System.currentTimeMillis()
                            setLastAppliedCloudTimestamp(user.uid, info.uploadedAtTimestamp)
                            persistCloudBackupMetadata(
                                timestamp = info.uploadedAtTimestamp,
                                sizeBytes = info.fileSizeBytes,
                                syncTimestamp = now
                            )
                            suppressAutoPushUntilMillis = now + 5000L
                            refreshAllApplicationStates()
                            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
                            val updatedBangla = (repository.settings.first()?.language ?: settings.value?.language) == AppLanguage.BANGLA
                            userNotificationMessage.value = if (updatedBangla) {
                                "ক্লাউড থেকে সর্বশেষ ডাটা সিঙ্ক হয়েছে"
                            } else {
                                "Synced latest cloud data"
                            }
                        } else {
                            val errText = if (isBangla) {
                                "ক্লাউড ডাটা সিঙ্ক করা যায়নি"
                            } else {
                                "Could not apply cloud sync update"
                            }
                            cloudSyncError.value = errText
                            if (showToasts) {
                                userNotificationMessage.value = errText
                            }
                        }
                    } else {
                        val errText = fetched.exceptionOrNull()?.localizedMessage?.take(120)
                            ?: if (isBangla) "ক্লাউড সিঙ্ক ব্যর্থ হয়েছে" else "Cloud sync failed"
                        cloudSyncError.value = errText
                        if (showToasts) {
                            userNotificationMessage.value = errText
                        }
                    }
                } finally {
                    isApplyingCloudSync.set(false)
                }
                return
            }

            // Remote is up-to-date or no remote backup exists yet: push local snapshot if allowed
            if (allowPushLocal) {
                val snapshot = backupManager.createBackupSnapshot(
                    prettyPrint = false,
                    categorySortTypes = _categorySortTypes.value
                )
                if (snapshot.hasUserData) {
                    val pushRes = firestoreRepository.saveCloudBackup(
                        jsonString = snapshot.json,
                        accountsCount = snapshot.accountsCount,
                        transactionsCount = snapshot.transactionsCount,
                        categoriesCount = snapshot.categoriesCount,
                        debtsCount = snapshot.debtsCount,
                        subcategoriesCount = snapshot.subcategoriesCount,
                        budgetsCount = snapshot.budgetsCount,
                        savingsGoalsCount = snapshot.savingsGoalsCount,
                        backupDate = snapshot.backupDate
                    )
                    if (pushRes.isSuccess) {
                        val info = pushRes.getOrThrow()
                        cloudBackupInfo.value = info
                        cloudSyncError.value = null
                        setLastAppliedCloudTimestamp(user.uid, info.uploadedAtTimestamp)
                        persistCloudBackupMetadata(
                            timestamp = info.uploadedAtTimestamp,
                            sizeBytes = info.fileSizeBytes,
                            syncTimestamp = info.uploadedAtTimestamp
                        )
                        if (showToasts) {
                            userNotificationMessage.value = if (isBangla) {
                                "ক্লাউডের সাথে সিঙ্ক সম্পন্ন হয়েছে"
                            } else {
                                "Synced with cloud"
                            }
                        }
                    } else {
                        val errText = pushRes.exceptionOrNull()?.localizedMessage?.take(120)
                            ?: if (isBangla) "ক্লাউড সিঙ্ক ব্যর্থ হয়েছে" else "Cloud sync failed"
                        cloudSyncError.value = errText
                        if (showToasts) {
                            userNotificationMessage.value = errText
                        }
                    }
                } else {
                    cloudSyncError.value = null
                    val now = System.currentTimeMillis()
                    lastCloudSyncTimestamp.value = now
                    backupPrefs.edit().putLong("last_cloud_sync_time", now).apply()
                    if (showToasts) {
                        userNotificationMessage.value = if (isBangla) {
                            "সব ডাটা হালনাগাদ আছে"
                        } else {
                            "Already up to date"
                        }
                    }
                }
            } else if (remoteInfo != null) {
                cloudSyncError.value = null
                val now = System.currentTimeMillis()
                lastCloudSyncTimestamp.value = now
                backupPrefs.edit().putLong("last_cloud_sync_time", now).apply()
            } else {
                cloudSyncError.value = null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val errText = e.localizedMessage?.take(120)
                ?: if (isBangla) "ক্লাউড সিঙ্ক ব্যর্থ হয়েছে" else "Cloud sync failed"
            cloudSyncError.value = errText
            if (showToasts) {
                userNotificationMessage.value = errText
            }
        } finally {
            isSyncingCloud.value = false
        }
    }

    val scrollStateStore = NavigationScrollStateStore()
    private val nextNavEntryId = AtomicLong(1L)
    private val _subScreenStack = mutableListOf<SubScreen>()
    private val _subScreenEntryStack = mutableListOf<SubScreenNavEntry>()
    private val _currentSubScreenEntry = MutableStateFlow<SubScreenNavEntry?>(null)
    val currentSubScreenEntry: StateFlow<SubScreenNavEntry?> = _currentSubScreenEntry.asStateFlow()

    val settingsScrollIndex = MutableStateFlow(0)
    val settingsScrollOffset = MutableStateFlow(0)
    private val _settingsSessionId = MutableStateFlow(0)
    val settingsSessionId: StateFlow<Int> = _settingsSessionId.asStateFlow()

    private fun resolveInstanceKeyForSubScreen(screen: SubScreen): String {
        return when (screen) {
            SubScreen.ACCOUNT_DETAIL -> selectedAccountId.value ?: "default"
            SubScreen.EDIT_ACCOUNT -> accountToEdit.value?.id ?: "new"
            SubScreen.ADJUST_BALANCE -> accountForAdjustBalance.value?.id ?: "default"
            SubScreen.ADD_EDIT_TRANSACTION -> transactionToEdit.value?.id ?: "new_${newTransactionInitialType.value.name}"
            SubScreen.ADD_BUDGET -> budgetToEdit.value?.id ?: "new"
            SubScreen.BUDGET_DETAILS -> selectedBudgetDetailsArgs.value?.let { "${it.uniqueKey}_${it.year}_${it.month}" } ?: "default"
            SubScreen.DEBT_DETAILS -> selectedDebt.value?.id ?: "default"
            SubScreen.ADD_DEBT -> debtToEdit.value?.id ?: "new_${debtFilterType.value.name}"
            SubScreen.ADD_DEBT_TRANSACTION -> "${selectedDebtForTransaction.value?.id ?: "default"}_${debtTransactionType.value}"
            SubScreen.GOAL_DETAILS -> selectedSavingsGoal.value?.id ?: "default"
            SubScreen.NEW_SAVINGS_GOAL -> savingsGoalToEdit.value?.id ?: "new"
            SubScreen.FILTERED_REPORTS -> "${filteredReportArgs.value?.category ?: "all"}_${filteredReportArgs.value?.filterType?.name ?: "EXPENSES"}"
            else -> "root"
        }
    }

    private fun createSubScreenEntry(screen: SubScreen): SubScreenNavEntry {
        return SubScreenNavEntry(
            screen = screen,
            instanceKey = resolveInstanceKeyForSubScreen(screen),
            entryId = nextNavEntryId.getAndIncrement()
        )
    }

    fun resolveNavigationScopeKey(
        screenOverride: SubScreen? = null,
        tabOverride: MainTab? = null,
        activeTab: MainTab = _currentTab.value,
        activeEntry: SubScreenNavEntry? = _currentSubScreenEntry.value
    ): String {
        if (screenOverride != null && screenOverride != SubScreen.NONE) {
            if (activeEntry != null && activeEntry.screen == screenOverride) {
                return activeEntry.stateKey
            }
            val stacked = _subScreenEntryStack.lastOrNull { it.screen == screenOverride }
            if (stacked != null) {
                return stacked.stateKey
            }
            return "SUB:0:${screenOverride.name}:${resolveInstanceKeyForSubScreen(screenOverride)}"
        }
        if (tabOverride != null) {
            return "TAB:${tabOverride.name}"
        }
        if (activeEntry != null && _currentSubScreen.value != SubScreen.NONE) {
            return activeEntry.stateKey
        }
        return "TAB:${activeTab.name}"
    }

    fun isSubScreenInStack(screen: SubScreen): Boolean = _subScreenStack.contains(screen)

    @Composable
    fun rememberNavigationScopeKey(
        screenOverride: SubScreen? = null,
        tabOverride: MainTab? = null
    ): String {
        return com.example.ui.navigation.rememberNavigationScopeKey(
            viewModel = this,
            screenOverride = screenOverride,
            tabOverride = tabOverride
        )
    }

    @Composable
    fun rememberScreenLazyListState(
        subKey: String = "main",
        screenOverride: SubScreen? = null,
        tabOverride: MainTab? = null
    ): LazyListState {
        return com.example.ui.navigation.rememberScreenLazyListState(
            viewModel = this,
            subKey = subKey,
            screenOverride = screenOverride,
            tabOverride = tabOverride
        )
    }

    @Composable
    fun rememberScreenScrollState(
        subKey: String = "main",
        screenOverride: SubScreen? = null,
        tabOverride: MainTab? = null
    ): ScrollState {
        return com.example.ui.navigation.rememberScreenScrollState(
            viewModel = this,
            subKey = subKey,
            screenOverride = screenOverride,
            tabOverride = tabOverride
        )
    }

    fun updateSettingsScrollPosition(index: Int, offset: Int) {
        settingsScrollIndex.value = index.coerceAtLeast(0)
        settingsScrollOffset.value = offset.coerceAtLeast(0)
    }

    fun resetSettingsScrollPosition() {
        settingsScrollIndex.value = 0
        settingsScrollOffset.value = 0
        _settingsSessionId.value += 1
        _currentSubScreenEntry.value?.let { entry ->
            if (entry.screen == SubScreen.SETTINGS || entry.screen == SubScreen.PROFILE_SETTINGS) {
                scrollStateStore.clearScopePrefix(entry.stateKey)
            }
        }
        _subScreenEntryStack
            .filter { it.screen == SubScreen.SETTINGS || it.screen == SubScreen.PROFILE_SETTINGS }
            .forEach { scrollStateStore.clearScopePrefix(it.stateKey) }
    }

    fun isSettingsInNavigationHierarchy(): Boolean {
        return _currentSubScreen.value == SubScreen.SETTINGS ||
            _currentSubScreen.value == SubScreen.PROFILE_SETTINGS ||
            _subScreenStack.contains(SubScreen.SETTINGS) ||
            _subScreenStack.contains(SubScreen.PROFILE_SETTINGS)
    }

    private val _transactionDraftState = MutableStateFlow<TransactionDraftState?>(null)
    val transactionDraftState: StateFlow<TransactionDraftState?> = _transactionDraftState.asStateFlow()

    private val _optimisticAccounts = MutableStateFlow<List<AccountEntity>>(emptyList())
    val optimisticAccounts: StateFlow<List<AccountEntity>> = _optimisticAccounts.asStateFlow()

    fun updateTransactionDraft(draft: TransactionDraftState?) {
        _transactionDraftState.value = draft
    }

    fun clearTransactionDraft() {
        _transactionDraftState.value = null
    }

    fun openAddAccountFromTransaction(draft: TransactionDraftState) {
        _transactionDraftState.value = draft
        accountToEdit.value = null
        if (_currentSubScreen.value == SubScreen.NONE) {
            _currentSubScreen.value = SubScreen.ADD_EDIT_TRANSACTION
            _currentSubScreenEntry.value = createSubScreenEntry(SubScreen.ADD_EDIT_TRANSACTION)
        }
        openSubScreen(SubScreen.EDIT_ACCOUNT)
    }

    fun setTab(tab: MainTab) {
        _subScreenStack.clear()
        _subScreenEntryStack.clear()
        _currentSubScreenEntry.value = null
        _currentSubScreen.value = SubScreen.NONE
        scrollStateStore.clearAllSubScreens()
        resetSettingsScrollPosition()
        _currentTab.value = tab
    }

    fun openSubScreen(screen: SubScreen) {
        if (screen == SubScreen.NONE) {
            _subScreenStack.clear()
            _subScreenEntryStack.clear()
            _currentSubScreenEntry.value = null
            _currentSubScreen.value = SubScreen.NONE
            scrollStateStore.clearAllSubScreens()
            return
        }
        val current = _currentSubScreen.value
        val currentEntry = _currentSubScreenEntry.value
        val targetInstanceKey = resolveInstanceKeyForSubScreen(screen)
        val isSameDestination = current == screen && currentEntry?.instanceKey == targetInstanceKey
        val settingsAlreadyInHierarchy = isSettingsInNavigationHierarchy()
        if (screen == SubScreen.SETTINGS && !settingsAlreadyInHierarchy) {
            settingsScrollIndex.value = 0
            settingsScrollOffset.value = 0
        }
        if (current != SubScreen.NONE && !isSameDestination) {
            _subScreenStack.add(current)
            val entryToPush = currentEntry ?: createSubScreenEntry(current)
            _subScreenEntryStack.add(entryToPush)
        }
        if (!isSameDestination || currentEntry == null) {
            _currentSubScreenEntry.value = createSubScreenEntry(screen)
        }
        _currentSubScreen.value = screen
    }

    fun hasActiveSubScreenParent(): Boolean = _subScreenStack.isNotEmpty()

    fun openAccountDetail(accountId: String) {
        selectedAccountId.value = accountId
        openSubScreen(SubScreen.ACCOUNT_DETAIL)
    }

    fun openEditAccount(account: AccountEntity?) {
        accountToEdit.value = account
        savingsInstrumentToEdit.value = null
        openSubScreen(SubScreen.EDIT_ACCOUNT)
    }

    fun openAdjustBalance(account: AccountEntity) {
        accountForAdjustBalance.value = account
        openSubScreen(SubScreen.ADJUST_BALANCE)
    }

    fun openAddAccount() {
        accountToEdit.value = null
        savingsInstrumentToEdit.value = null
        openSubScreen(SubScreen.EDIT_ACCOUNT)
    }

    fun openAddTransactionForAccount(accId: String) {
        clearTransactionDraft()
        transactionToEdit.value = null
        newTransactionInitialType.value = TransactionType.EXPENSE
        preselectedAccountIdForNewTx.value = accId
        openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
    }

    fun openTransferFromAccount(accId: String? = null) {
        clearTransactionDraft()
        transactionToEdit.value = null
        newTransactionInitialType.value = TransactionType.TRANSFER
        preselectedAccountIdForNewTx.value = accId
        openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
    }

    val budgetToEdit = MutableStateFlow<BudgetEntity?>(null)
    val addBudgetDefaultIsOverall = MutableStateFlow(false)
    val addBudgetDefaultCategory = MutableStateFlow<String?>(null)
    val addBudgetDefaultMonthKey = MutableStateFlow<String?>(null)
    val selectedBudgetDetailsArgs = MutableStateFlow<BudgetDetailsArgs?>(null)

    private val _pinnedBudgetKeys = MutableStateFlow(UserSettingsPreferences.loadPinnedBudgetKeys(application))
    val pinnedBudgetKeys: StateFlow<Set<String>> = _pinnedBudgetKeys.asStateFlow()

    fun togglePinnedBudget(key: String) {
        val current = _pinnedBudgetKeys.value
        val updated = if (current.contains(key)) current - key else current + key
        _pinnedBudgetKeys.value = updated
        UserSettingsPreferences.savePinnedBudgetKeys(getApplication(), updated)
    }

    fun openBudgetDashboard() {
        openSubScreen(SubScreen.BUDGET_DASHBOARD)
    }

    fun openBudgetDetails(args: BudgetDetailsArgs) {
        selectedBudgetDetailsArgs.value = args
        openSubScreen(SubScreen.BUDGET_DETAILS)
    }

    fun openEditTransaction(transaction: TransactionEntity) {
        clearTransactionDraft()
        transactionToEdit.value = transaction
        newTransactionInitialType.value = transaction.type
        openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
    }

    fun handleWidgetAction(action: String?, transactionId: String? = null) {
        if (action.isNullOrBlank()) return
        when (action) {
            com.example.widget.FinanceWidgetContracts.ACTION_OPEN_HOME -> {
                isVoiceDialogVisible.value = false
                setTab(MainTab.HOME)
            }
            com.example.widget.FinanceWidgetContracts.ACTION_VOICE -> {
                setTab(MainTab.HOME)
                isVoiceDialogVisible.value = true
            }
            com.example.widget.FinanceWidgetContracts.ACTION_ADD_TRANSACTION,
            com.example.widget.FinanceWidgetContracts.ACTION_EXPENSE -> {
                isVoiceDialogVisible.value = false
                setTab(MainTab.HOME)
                clearTransactionDraft()
                transactionToEdit.value = null
                preselectedAccountIdForNewTx.value = null
                newTransactionInitialType.value = TransactionType.EXPENSE
                openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
            }
            com.example.widget.FinanceWidgetContracts.ACTION_INCOME -> {
                isVoiceDialogVisible.value = false
                setTab(MainTab.HOME)
                clearTransactionDraft()
                transactionToEdit.value = null
                preselectedAccountIdForNewTx.value = null
                newTransactionInitialType.value = TransactionType.INCOME
                openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
            }
            com.example.widget.FinanceWidgetContracts.ACTION_TRANSFER -> {
                isVoiceDialogVisible.value = false
                setTab(MainTab.HOME)
                clearTransactionDraft()
                transactionToEdit.value = null
                preselectedAccountIdForNewTx.value = null
                newTransactionInitialType.value = TransactionType.TRANSFER
                openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
            }
            com.example.widget.FinanceWidgetContracts.ACTION_SEE_ALL -> {
                isVoiceDialogVisible.value = false
                setTab(MainTab.ACTIVITY)
            }
            com.example.widget.FinanceWidgetContracts.ACTION_OPEN_BUDGETS -> {
                isVoiceDialogVisible.value = false
                setTab(MainTab.PLAN)
                openSubScreen(SubScreen.BUDGET_DASHBOARD)
            }
            com.example.widget.FinanceWidgetContracts.ACTION_OPEN_DEBTS -> {
                isVoiceDialogVisible.value = false
                setTab(MainTab.PLAN)
                openSubScreen(SubScreen.MANAGE_DEBTS)
            }
            com.example.widget.FinanceWidgetContracts.ACTION_OPEN_BILLS -> {
                isVoiceDialogVisible.value = false
                setTab(MainTab.PLAN)
                openSubScreen(SubScreen.UPCOMING_BILLS)
            }
            com.example.widget.FinanceWidgetContracts.ACTION_OPEN_SAVINGS_GOALS -> {
                isVoiceDialogVisible.value = false
                setTab(MainTab.PLAN)
                openSubScreen(SubScreen.ALL_SAVINGS_GOALS)
            }
            com.example.widget.FinanceWidgetContracts.ACTION_OPEN_TRANSACTION -> {
                isVoiceDialogVisible.value = false
                setTab(MainTab.ACTIVITY)
                val targetId = transactionId?.trim().orEmpty()
                if (targetId.isEmpty()) return
                val inMemory = transactions.value.firstOrNull { it.id == targetId }
                if (inMemory != null) {
                    openEditTransaction(inMemory)
                } else {
                    viewModelScope.launch {
                        val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                AppDatabase.getDatabase(getApplication())
                                    .transactionDao()
                                    .getTransactionById(targetId)
                            }.getOrNull()
                        }
                        if (loaded != null) {
                            openEditTransaction(loaded)
                        }
                    }
                }
            }
        }
    }

    fun openAddBudget(
        budget: BudgetEntity? = null,
        defaultIsOverall: Boolean = false,
        defaultCategory: String? = null,
        defaultMonthKey: String? = null
    ) {
        budgetToEdit.value = budget
        addBudgetDefaultIsOverall.value = defaultIsOverall
        addBudgetDefaultCategory.value = defaultCategory
        addBudgetDefaultMonthKey.value = defaultMonthKey
        openSubScreen(SubScreen.ADD_BUDGET)
    }

    fun openManageDebts(initialType: DebtType = DebtType.BORROWED) {
        debtFilterType.value = initialType
        openSubScreen(SubScreen.MANAGE_DEBTS)
    }

    fun openDebtDetails(debt: DebtEntity) {
        selectedDebt.value = debt
        openSubScreen(SubScreen.DEBT_DETAILS)
    }

    fun openAddDebt(type: DebtType = DebtType.BORROWED, debtToEditItem: DebtEntity? = null) {
        debtFilterType.value = type
        debtToEdit.value = debtToEditItem
        openSubScreen(SubScreen.ADD_DEBT)
    }

    fun openGoalDetails(goal: SavingsGoalEntity) {
        selectedSavingsGoal.value = goal
        openSubScreen(SubScreen.GOAL_DETAILS)
    }

    fun openGoalDetails(goalId: String) {
        viewModelScope.launch {
            val goal = savingsGoals.value.firstOrNull { it.id == goalId }
            if (goal != null) {
                selectedSavingsGoal.value = goal
                openSubScreen(SubScreen.GOAL_DETAILS)
            }
        }
    }

    fun openNewSavingsGoal() {
        savingsGoalToEdit.value = null
        openSubScreen(SubScreen.NEW_SAVINGS_GOAL)
    }

    fun openAllSavingsGoals() {
        openSubScreen(SubScreen.ALL_SAVINGS_GOALS)
    }

    fun openEditSavingsGoal(goal: SavingsGoalEntity) {
        savingsGoalToEdit.value = goal
        openSubScreen(SubScreen.NEW_SAVINGS_GOAL)
    }

    fun openEditGoal(goal: SavingsGoalEntity) {
        openEditSavingsGoal(goal)
    }

    fun openTotalSavings() {
        openSubScreen(SubScreen.TOTAL_SAVINGS)
    }

    fun openSavingsInstrumentDetail(item: SavingsInstrument) {
        selectedSavingsInstrument.value = item
        openSubScreen(SubScreen.SAVINGS_ITEM_DETAIL)
    }

    fun openAddSavingsInstrument(defaultType: SavingsInstrumentType = SavingsInstrumentType.DPS) {
        savingsInstrumentToEdit.value = null
        defaultSavingsInstrumentType.value = defaultType
        openSubScreen(SubScreen.ADD_EDIT_SAVINGS)
    }

    fun openEditSavingsInstrument(item: SavingsInstrument) {
        savingsInstrumentToEdit.value = item
        defaultSavingsInstrumentType.value = item.instrumentType
        openSubScreen(SubScreen.ADD_EDIT_SAVINGS)
    }

    fun openCurrencyConverter() {
        openSubScreen(SubScreen.CURRENCY_CONVERTER)
        ensureCurrencyRatesFresh()
    }

    fun openMonthlyRecap() {
        openSubScreen(SubScreen.MONTHLY_RECAP)
    }

    fun openSpendingComparison() {
        openSubScreen(SubScreen.SPENDING_COMPARISON)
    }

    fun openIncomeTracker() {
        openSubScreen(SubScreen.INCOME_TRACKER)
    }

    fun openCalendar() {
        openSubScreen(SubScreen.CALENDAR)
    }

    fun openEmiCalculator() {
        openSubScreen(SubScreen.EMI_CALCULATOR)
    }

    fun openRule503020Planner() {
        openSubScreen(SubScreen.RULE_503020_PLANNER)
    }

    fun reassignRuleCategoryNature(
        categoryKey: String,
        year: Int,
        monthZeroBased: Int,
        newNature: SpendingNature?
    ) {
        if (categoryKey.isBlank() || categoryKey == "__savings_transfer__") return
        viewModelScope.launch {
            val cycleStartDay = extendedSettings.value.effectiveBillingCycleStartDay
            val matching = when (categoryKey) {
                "__transfer_needs__" -> transactions.value.filter { tx ->
                    tx.type == TransactionType.TRANSFER &&
                        extractSpendingNature(tx.notes) == SpendingNature.NEEDS &&
                        com.example.data.backup.FinancialIntegrityValidator.isInBillingCycle(
                            timestamp = tx.timestamp,
                            anchorYear = year,
                            anchorMonthZeroBased = monthZeroBased,
                            billingCycleStartDay = cycleStartDay
                        ) &&
                        extractSpendingNature(tx.notes) != newNature
                }
                "__transfer_wants__" -> transactions.value.filter { tx ->
                    tx.type == TransactionType.TRANSFER &&
                        extractSpendingNature(tx.notes) == SpendingNature.WANTS &&
                        com.example.data.backup.FinancialIntegrityValidator.isInBillingCycle(
                            timestamp = tx.timestamp,
                            anchorYear = year,
                            anchorMonthZeroBased = monthZeroBased,
                            billingCycleStartDay = cycleStartDay
                        ) &&
                        extractSpendingNature(tx.notes) != newNature
                }
                else -> transactions.value.filter { tx ->
                    tx.type == TransactionType.EXPENSE &&
                        tx.category.trim().lowercase(Locale.US) == categoryKey &&
                        com.example.data.backup.FinancialIntegrityValidator.isInBillingCycle(
                            timestamp = tx.timestamp,
                            anchorYear = year,
                            anchorMonthZeroBased = monthZeroBased,
                            billingCycleStartDay = cycleStartDay
                        ) &&
                        extractSpendingNature(tx.notes) != newNature
                }
            }
            matching.forEach { tx ->
                val updated = tx.copy(
                    notes = withUpdatedSpendingNatureTag(tx.notes, newNature),
                    updatedAt = System.currentTimeMillis()
                )
                repository.updateTransaction(tx, updated)
            }
        }
    }

    fun openAddDebtTransaction(debt: DebtEntity, type: String = "REPAYMENT") {
        selectedDebtForTransaction.value = debt
        debtTransactionType.value = type
        openSubScreen(SubScreen.ADD_DEBT_TRANSACTION)
    }

    fun saveDebtTransaction(
        debt: DebtEntity,
        type: String,
        amount: Double,
        account: AccountEntity?,
        notes: String = "",
        tags: String = "",
        customTitle: String = "",
        timestamp: Long = System.currentTimeMillis(),
        assignedBudgetIds: Set<String> = emptySet(),
        closeOnComplete: Boolean = true
    ) {
        if (amount <= 0.0) {
            return
        }
        val normalizedType = type.trim().uppercase(Locale.ENGLISH).replace(" ", "_")
        when (normalizedType) {
            "INTEREST", "ADD_INTEREST" -> {
                addDebtInterest(
                    debtId = debt.id,
                    interestAmount = amount,
                    customTitle = customTitle,
                    notes = notes,
                    timestamp = timestamp
                )
            }
            "INCREASE", "BORROW_MORE", "LEND_MORE", "BORROWED_MORE", "LENT_MORE" -> {
                borrowOrLendMore(
                    debtId = debt.id,
                    additionalAmount = amount,
                    account = account,
                    notes = notes,
                    customTitle = customTitle,
                    timestamp = timestamp
                )
            }
            else -> {
                val cleanToken = normalizeSingleAssignedBudgetToken(assignedBudgetIds)
                val sanitizedBudgetIds = if (cleanToken.isNotEmpty()) setOf(cleanToken) else emptySet()
                recordDebtPayment(
                    debtId = debt.id,
                    paymentAmount = amount,
                    note = notes,
                    account = account,
                    customTitle = customTitle,
                    timestamp = timestamp,
                    assignedBudgetIds = sanitizedBudgetIds
                )
            }
        }
        if (closeOnComplete) {
            closeSubScreen(SubScreen.ADD_DEBT_TRANSACTION)
        }
    }

    fun toggleThemeModeQuick() {
        val current = settings.value?.themeMode ?: ThemeMode.AUTO
        val next = when (current) {
            ThemeMode.AUTO -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.AUTO
        }
        setThemeMode(next)
    }

    fun closeSubScreen(expectedScreen: SubScreen? = null) {
        val closing = _currentSubScreen.value
        if (expectedScreen != null && closing != expectedScreen) {
            return
        }
        val closingEntry = _currentSubScreenEntry.value
        if (closingEntry != null) {
            scrollStateStore.clearScopePrefix(closingEntry.stateKey)
        }

        if (_subScreenStack.isNotEmpty()) {
            val prevScreen = _subScreenStack.removeAt(_subScreenStack.lastIndex)
            val prevEntry = if (_subScreenEntryStack.isNotEmpty()) {
                _subScreenEntryStack.removeAt(_subScreenEntryStack.lastIndex)
            } else {
                createSubScreenEntry(prevScreen)
            }
            _currentSubScreenEntry.value = prevEntry
            _currentSubScreen.value = prevScreen
        } else {
            _currentSubScreenEntry.value = null
            _currentSubScreen.value = SubScreen.NONE
        }

        val remainingScreens = buildList {
            addAll(_subScreenStack)
            if (_currentSubScreen.value != SubScreen.NONE) {
                add(_currentSubScreen.value)
            }
        }

        when (closing) {
            SubScreen.ADJUST_BALANCE -> {
                if (!remainingScreens.contains(SubScreen.ADJUST_BALANCE)) {
                    accountForAdjustBalance.value = null
                }
            }
            SubScreen.EDIT_ACCOUNT -> {
                if (!remainingScreens.contains(SubScreen.EDIT_ACCOUNT)) {
                    accountToEdit.value = null
                    savingsInstrumentToEdit.value = null
                }
            }
            SubScreen.ACCOUNT_DETAIL -> {
                if (!remainingScreens.contains(SubScreen.ACCOUNT_DETAIL)) {
                    selectedAccountId.value = null
                }
            }
            SubScreen.ADD_DEBT -> {
                if (!remainingScreens.contains(SubScreen.ADD_DEBT)) {
                    debtToEdit.value = null
                }
            }
            SubScreen.DEBT_DETAILS -> {
                if (!remainingScreens.contains(SubScreen.DEBT_DETAILS)) {
                    selectedDebt.value = null
                }
            }
            SubScreen.ADD_DEBT_TRANSACTION -> {
                if (!remainingScreens.contains(SubScreen.ADD_DEBT_TRANSACTION)) {
                    selectedDebtForTransaction.value = null
                }
            }
            SubScreen.ADD_BUDGET -> {
                if (!remainingScreens.contains(SubScreen.ADD_BUDGET)) {
                    budgetToEdit.value = null
                    addBudgetDefaultIsOverall.value = false
                    addBudgetDefaultCategory.value = null
                    addBudgetDefaultMonthKey.value = null
                }
            }
            SubScreen.BUDGET_DETAILS -> {
                if (!remainingScreens.contains(SubScreen.BUDGET_DETAILS)) {
                    selectedBudgetDetailsArgs.value = null
                }
            }
            SubScreen.GOAL_DETAILS -> {
                if (!remainingScreens.contains(SubScreen.GOAL_DETAILS)) {
                    selectedSavingsGoal.value = null
                }
            }
            SubScreen.NEW_SAVINGS_GOAL -> {
                if (!remainingScreens.contains(SubScreen.NEW_SAVINGS_GOAL)) {
                    savingsGoalToEdit.value = null
                }
            }
            SubScreen.SAVINGS_ITEM_DETAIL -> {
                if (!remainingScreens.contains(SubScreen.SAVINGS_ITEM_DETAIL)) {
                    selectedSavingsInstrument.value = null
                }
            }
            SubScreen.ADD_EDIT_SAVINGS -> {
                if (!remainingScreens.contains(SubScreen.ADD_EDIT_SAVINGS)) {
                    savingsInstrumentToEdit.value = null
                }
            }
            SubScreen.ADD_EDIT_TRANSACTION -> {
                if (!remainingScreens.contains(SubScreen.ADD_EDIT_TRANSACTION)) {
                    transactionToEdit.value = null
                    preselectedAccountIdForNewTx.value = null
                    newTransactionInitialType.value = TransactionType.EXPENSE
                    clearTransactionDraft()
                }
            }
            SubScreen.FILTERED_REPORTS -> {
                if (!remainingScreens.contains(SubScreen.FILTERED_REPORTS)) {
                    filteredReportArgs.value = null
                }
            }
            else -> {}
        }

        if (!isSettingsInNavigationHierarchy()) {
            settingsScrollIndex.value = 0
            settingsScrollOffset.value = 0
        }
    }

    fun handleBackPress(): Boolean {
        if (_currentSubScreen.value != SubScreen.NONE) {
            closeSubScreen()
            return true
        }
        if (_currentTab.value == MainTab.INSIGHTS && insightsSelectedCategory.value != null) {
            insightsSelectedCategory.value = null
            return true
        }
        if (_currentTab.value != MainTab.HOME) {
            setTab(MainTab.HOME)
            return true
        }
        return false
    }

    fun setCurrency(code: String, symbol: String) {
        viewModelScope.launch {
            val current = settings.value ?: AppSettingsEntity()
            repository.saveSettings(current.copy(currencyCode = code, currencySymbol = symbol))
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            val current = settings.value ?: AppSettingsEntity()
            repository.saveSettings(current.copy(language = language))
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            val current = settings.value ?: AppSettingsEntity()
            repository.saveSettings(current.copy(themeMode = mode))
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun setThemeColor(color: ThemeColorOption) {
        viewModelScope.launch {
            val current = settings.value ?: AppSettingsEntity()
            repository.saveSettings(current.copy(themeColor = color))
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun setBackgroundTexture(texture: BackgroundTextureOption) {
        viewModelScope.launch {
            val current = settings.value ?: AppSettingsEntity()
            repository.saveSettings(current.copy(backgroundTexture = texture))
        }
    }

    fun toggleAppLock(enabled: Boolean) {
        updateExtendedSettings { it.copy(useScreenLock = enabled) }
        viewModelScope.launch {
            runCatching {
                val current = repository.settings.first() ?: settings.value ?: AppSettingsEntity()
                if (current.appLockEnabled != enabled) {
                    repository.saveSettings(current.copy(appLockEnabled = enabled))
                }
            }
        }
    }

    fun toggleScreenshotProtection(enabled: Boolean) {
        viewModelScope.launch {
            runCatching {
                val current = repository.settings.first() ?: settings.value ?: AppSettingsEntity()
                repository.saveSettings(current.copy(screenshotProtectionEnabled = enabled))
            }
        }
    }

    fun toggleNotifications(enabled: Boolean) {
        updateExtendedSettings { it.withMasterNotificationsToggled(enabled) }
        viewModelScope.launch {
            runCatching {
                val current = repository.settings.first() ?: settings.value ?: AppSettingsEntity()
                if (current.notificationsEnabled != enabled) {
                    repository.saveSettings(current.copy(notificationsEnabled = enabled))
                }
            }
        }
    }

    val pendingRecordPaymentDebtId = MutableStateFlow<String?>(null)
    val pendingPayBillAccountId = MutableStateFlow<String?>(null)

    fun consumePendingRecordPaymentDebtId() {
        pendingRecordPaymentDebtId.value = null
    }

    fun consumePendingPayBillAccountId() {
        pendingPayBillAccountId.value = null
    }

    fun navigateToNotificationDestination(
        destinationType: NotificationDestinationType,
        targetEntityId: String? = null,
        targetSearchQuery: String? = null,
        targetAmount: Double? = null,
        openRecordPayment: Boolean = false
    ) {
        when (destinationType) {
            NotificationDestinationType.BUDGET -> openBudgetDashboard()
            NotificationDestinationType.DEBT -> {
                val matchedDebt = targetEntityId?.let { id -> debts.value.firstOrNull { it.id == id } }
                if (matchedDebt != null) {
                    if (openRecordPayment && !matchedDebt.isSettled) {
                        pendingRecordPaymentDebtId.value = matchedDebt.id
                    }
                    openDebtDetails(matchedDebt)
                } else {
                    openManageDebts()
                }
            }
            NotificationDestinationType.WALLET, NotificationDestinationType.BILL -> {
                if (!targetEntityId.isNullOrBlank()) {
                    if (openRecordPayment && destinationType == NotificationDestinationType.BILL) {
                        pendingPayBillAccountId.value = targetEntityId
                    }
                    openAccountDetail(targetEntityId)
                } else {
                    openSubScreen(SubScreen.ACCOUNTS_MANAGEMENT)
                }
            }
            NotificationDestinationType.TRANSACTION -> {
                navigateToActivityWithFilter(query = targetSearchQuery)
            }
            NotificationDestinationType.INSIGHTS -> {
                setTab(MainTab.INSIGHTS)
            }
            NotificationDestinationType.GENERAL -> {
                clearTransactionDraft()
                transactionToEdit.value = null
                openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
            }
        }
    }

    private fun extractDebtIdFromNotes(notes: String?): String? {
        return extractInternalDebtId(notes)
    }

    fun saveTransaction(
        id: String? = null,
        type: TransactionType,
        amount: Double,
        title: String,
        category: String,
        subcategory: String? = null,
        accountId: String,
        toAccountId: String? = null,
        timestamp: Long = System.currentTimeMillis(),
        notes: String? = null,
        debtId: String? = null,
        excludeFromBudgets: Boolean = false,
        assignedBudgetIds: Set<String> = emptySet(),
        isRecurring: Boolean? = null,
        spendingNature: SpendingNature? = null,
        explicitInternalTransfer: Boolean = false
    ) {
        viewModelScope.launch {
            val existing = if (id != null) {
                transactions.value.firstOrNull { it.id == id } ?: repository.getTransactionById(id)
            } else {
                null
            }
            val resolvedDebtId = existing?.debtId?.takeIf { it.isNotBlank() }
                ?: debtId?.takeIf { it.isNotBlank() }
                ?: extractDebtIdFromNotes(existing?.notes)
                ?: extractDebtIdFromNotes(notes)

            val isSynthesizedInitialDebtTx = existing == null &&
                !resolvedDebtId.isNullOrBlank() &&
                id?.startsWith("init_") == true

            val resolvedId = when {
                isSynthesizedInitialDebtTx -> "tx_debt_init_${resolvedDebtId}"
                id != null -> id
                else -> "tx_${UUID.randomUUID().toString().take(8)}"
            }

            val resolvedSubcategory = when {
                isSynthesizedInitialDebtTx -> "Initial Debt"
                else -> (subcategory ?: "").trim()
            }

            val parentDebt = resolvedDebtId?.let { dId ->
                repository.getDebtById(dId) ?: debts.value.firstOrNull { it.id == dId }
            }

            val resolvedAssignedBudgetIds = normalizeSingleAssignedBudgetToken(assignedBudgetIds)

            val cleanUserNotes = stripInternalDebtTags(notes)
            val shouldPreserveInternalDebtTag = !resolvedDebtId.isNullOrBlank() && (
                extractDebtIdFromNotes(existing?.notes) != null ||
                    extractDebtIdFromNotes(notes) != null ||
                    existing?.id?.startsWith("tx_repay_") == true ||
                    existing?.id?.startsWith("tx_debt_") == true ||
                    isSynthesizedInitialDebtTx
                )
            val resolvedNatureTag = when (type) {
                TransactionType.EXPENSE -> {
                    (spendingNature ?: extractSpendingNature(notes) ?: extractSpendingNature(existing?.notes))?.tagValue
                }
                TransactionType.TRANSFER -> when {
                    spendingNature != null -> spendingNature.tagValue
                    explicitInternalTransfer -> INTERNAL_NATURE_NONE_TAG
                    else -> {
                        extractSpendingNature(notes)?.tagValue
                            ?: if (extractExplicitTransferNeutral(notes) || extractExplicitTransferNeutral(existing?.notes)) {
                                INTERNAL_NATURE_NONE_TAG
                            } else {
                                extractSpendingNature(existing?.notes)?.tagValue
                            }
                    }
                }
                else -> null
            }
            val persistedNotes = buildString {
                if (cleanUserNotes.isNotBlank()) append(cleanUserNotes)
                if (shouldPreserveInternalDebtTag) {
                    if (isNotEmpty()) append(" ")
                    append("[Debt:$resolvedDebtId]")
                }
                if (!resolvedNatureTag.isNullOrBlank()) {
                    if (isNotEmpty()) append(" ")
                    append("[nature:$resolvedNatureTag]")
                }
            }.trim()

            val tx = TransactionEntity(
                id = resolvedId,
                type = type,
                amount = com.example.data.repository.CardLedgerHelper.normalizeMoney(amount),
                title = title.trim(),
                category = category.trim(),
                subcategory = resolvedSubcategory,
                accountId = accountId,
                toAccountId = toAccountId,
                timestamp = timestamp,
                notes = persistedNotes,
                isRecurring = isRecurring ?: existing?.isRecurring ?: false,
                payeeOrPayer = existing?.payeeOrPayer?.ifBlank { parentDebt?.personName ?: "" }
                    ?: parentDebt?.personName
                    ?: "",
                debtId = resolvedDebtId,
                excludeFromBudgets = excludeFromBudgets,
                assignedBudgetIds = resolvedAssignedBudgetIds
            )

            if (existing != null) {
                repository.updateTransaction(existing, tx)
                if (!resolvedDebtId.isNullOrBlank()) {
                    syncDebtAfterTransactionUpdated(resolvedDebtId, existing, tx)
                }
                if (existing.id.startsWith("tx_sg_")) {
                    syncSavingsGoalAfterTransactionUpdated(existing, tx)
                }
                if (existing.id.startsWith("tx_sinst_")) {
                    syncSavingsInstrumentAfterTransactionUpdated(existing, tx)
                }
            } else if (isSynthesizedInitialDebtTx && resolvedDebtId != null) {
                repository.insertTransaction(tx)
                performRecalculateDebt(resolvedDebtId)
            } else {
                repository.insertTransaction(tx)
                if (!resolvedDebtId.isNullOrBlank()) {
                    performRecalculateDebt(resolvedDebtId)
                }
            }
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
            clearTransactionDraft()
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            val existing = transactions.value.firstOrNull { it.id == id }
                ?: repository.getTransactionById(id)
            val linkedDebtId = existing?.debtId?.takeIf { it.isNotBlank() }
                ?: extractDebtIdFromNotes(existing?.notes)
            val previousDebt = if (!linkedDebtId.isNullOrBlank()) {
                repository.getDebtById(linkedDebtId) ?: debts.value.firstOrNull { it.id == linkedDebtId }
            } else {
                null
            }
            repository.deleteTransaction(id)
            if (!linkedDebtId.isNullOrBlank() && existing != null) {
                syncDebtAfterTransactionDeleted(linkedDebtId, existing)
                val lang = settings.value?.language ?: AppLanguage.ENGLISH
                undoableSnackbarAction.value = UndoableSnackbarAction(
                    message = if (lang == AppLanguage.BANGLA) {
                        "ঋণের লেনদেন মুছে ফেলা হয়েছে"
                    } else {
                        "Deleted debt record"
                    },
                    actionLabel = if (lang == AppLanguage.BANGLA) "পূর্বাবস্থায়" else "Undo",
                    onUndo = {
                        viewModelScope.launch {
                            repository.insertTransaction(existing)
                            if (previousDebt != null) {
                                repository.updateDebt(previousDebt)
                                if (selectedDebt.value?.id == linkedDebtId) {
                                    selectedDebt.value = previousDebt
                                }
                            } else {
                                performRecalculateDebt(linkedDebtId)
                            }
                            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
                        }
                    }
                )
            }
            if (existing?.id?.startsWith("tx_sg_") == true) {
                syncSavingsGoalAfterTransactionDeleted(existing)
            }
            if (existing?.id?.startsWith("tx_sinst_") == true) {
                syncSavingsInstrumentAfterTransactionDeleted(existing)
            }
            if (existing?.id?.startsWith("tx_dpsacc_") == true) {
                syncDpsAccountAfterTransactionDeleted(existing)
            }
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun bulkDeleteTransactions(ids: Set<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val lang = settings.value?.language ?: AppLanguage.ENGLISH
            var deletedCount = 0
            ids.forEach { id ->
                val existing = transactions.value.firstOrNull { it.id == id }
                    ?: repository.getTransactionById(id)
                if (existing != null) {
                    repository.deleteTransaction(id)
                    val linkedDebtId = existing.debtId?.takeIf { it.isNotBlank() }
                        ?: extractDebtIdFromNotes(existing.notes)
                    if (!linkedDebtId.isNullOrBlank()) {
                        syncDebtAfterTransactionDeleted(linkedDebtId, existing)
                    }
                    if (existing.id.startsWith("tx_sg_")) {
                        syncSavingsGoalAfterTransactionDeleted(existing)
                    }
                    if (existing.id.startsWith("tx_sinst_")) {
                        syncSavingsInstrumentAfterTransactionDeleted(existing)
                    }
                    if (existing.id.startsWith("tx_dpsacc_")) {
                        syncDpsAccountAfterTransactionDeleted(existing)
                    }
                    deletedCount++
                }
            }
            if (deletedCount > 0) {
                val countText = AppStrings.toBanglaDigits(deletedCount, lang)
                userNotificationMessage.value = if (lang == AppLanguage.BANGLA) {
                    "${countText}টি লেনদেন মুছে ফেলা হয়েছে"
                } else {
                    "Deleted $deletedCount ${if (deletedCount == 1) "transaction" else "transactions"}"
                }
                com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
            }
        }
    }

    fun bulkUpdateTransactionCategory(
        ids: Set<String>,
        newCategory: String,
        newSubcategory: String = ""
    ) {
        val cleanCategory = newCategory.trim()
        if (ids.isEmpty() || cleanCategory.isBlank()) return
        viewModelScope.launch {
            val lang = settings.value?.language ?: AppLanguage.ENGLISH
            var updatedCount = 0
            val now = System.currentTimeMillis()
            ids.forEach { id ->
                val existing = transactions.value.firstOrNull { it.id == id }
                    ?: repository.getTransactionById(id)
                    ?: return@forEach
                val isTransferTx = existing.type == TransactionType.TRANSFER ||
                    existing.type == TransactionType.CC_PAYMENT
                if (isTransferTx) return@forEach
                val updated = existing.copy(
                    category = cleanCategory,
                    subcategory = newSubcategory.trim(),
                    updatedAt = now
                )
                repository.updateTransaction(existing, updated)
                updatedCount++
            }
            val countText = AppStrings.toBanglaDigits(updatedCount, lang)
            userNotificationMessage.value = if (updatedCount > 0) {
                if (lang == AppLanguage.BANGLA) {
                    "${countText}টি লেনদেনের ক্যাটাগরি আপডেট হয়েছে"
                } else {
                    "Updated category for $updatedCount ${if (updatedCount == 1) "transaction" else "transactions"}"
                }
            } else {
                if (lang == AppLanguage.BANGLA) {
                    "ট্রান্সফার লেনদেনের ক্যাটাগরি পরিবর্তন করা যায় না"
                } else {
                    "Transfer entries keep Transfer category"
                }
            }
            if (updatedCount > 0) {
                com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
            }
        }
    }

    fun bulkUpdateTransactionWallet(
        ids: Set<String>,
        newAccountId: String
    ) {
        if (ids.isEmpty() || newAccountId.isBlank()) return
        viewModelScope.launch {
            val lang = settings.value?.language ?: AppLanguage.ENGLISH
            val targetAccount = accounts.value.firstOrNull { it.id == newAccountId } ?: return@launch
            var updatedCount = 0
            val now = System.currentTimeMillis()
            ids.forEach { id ->
                val existing = transactions.value.firstOrNull { it.id == id }
                    ?: repository.getTransactionById(id)
                    ?: return@forEach
                if (existing.accountId == newAccountId) return@forEach
                if ((existing.type == TransactionType.TRANSFER || existing.type == TransactionType.CC_PAYMENT) &&
                    existing.toAccountId == newAccountId
                ) {
                    return@forEach
                }
                val updated = existing.copy(
                    accountId = newAccountId,
                    updatedAt = now
                )
                repository.updateTransaction(existing, updated)
                if (existing.id.startsWith("tx_sg_")) {
                    syncSavingsGoalWalletUpdated(existing.id, targetAccount)
                }
                if (existing.id.startsWith("tx_sinst_")) {
                    syncSavingsInstrumentWalletUpdated(existing.id, targetAccount)
                }
                updatedCount++
            }
            if (updatedCount > 0) {
                val countText = AppStrings.toBanglaDigits(updatedCount, lang)
                userNotificationMessage.value = if (lang == AppLanguage.BANGLA) {
                    "${countText}টি লেনদেন ${targetAccount.name}-এ স্থানান্তর হয়েছে"
                } else {
                    "Moved $updatedCount ${if (updatedCount == 1) "transaction" else "transactions"} to ${targetAccount.name}"
                }
                com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
            }
        }
    }

    fun saveRecurringRule(rule: com.example.ui.screens.plan.RecurringCommitmentRule) {
        val existingList = _recurringRules.value
        val updated = if (existingList.any { it.id == rule.id }) {
            existingList.map { if (it.id == rule.id) rule else it }
        } else {
            existingList + rule
        }
        _recurringRules.value = updated
        UserSettingsPreferences.saveRecurringRules(getApplication(), updated)
        // Cancel any pending log tied to this edited rule so stale amounts/details are not committed
        cancelPendingRecurringLogsForRule(rule.id)
        val lang = settings.value?.language ?: AppLanguage.ENGLISH
        userNotificationMessage.value = if (lang == AppLanguage.BANGLA) {
            "নিয়মিত বিল সংরক্ষিত: ${rule.title}"
        } else {
            "Saved recurring item: ${rule.title}"
        }
    }

    fun deleteRecurringRule(ruleId: String) {
        cancelPendingRecurringLogsForRule(ruleId)
        val current = _recurringRules.value.filterNot { it.id == ruleId }
        _recurringRules.value = current
        UserSettingsPreferences.saveRecurringRules(getApplication(), current)
        val lang = settings.value?.language ?: AppLanguage.ENGLISH
        userNotificationMessage.value = if (lang == AppLanguage.BANGLA) {
            "নিয়মিত বিল মুছে ফেলা হয়েছে"
        } else {
            "Recurring item removed"
        }
    }

    fun requestLogRecurringCommitment(item: com.example.ui.screens.plan.RecurringRadarItem) {
        if (item.status == com.example.ui.screens.plan.RecurringDueStatus.LOGGED_THIS_MONTH) return
        if (_pendingRecurringLogs.value.containsKey(item.id)) return

        pendingRecurringLogJobs.remove(item.id)?.cancel()
        val durationMillis = 5000L
        val startedAt = System.currentTimeMillis()
        val initialState = com.example.ui.screens.plan.PendingRecurringLogState(
            item = item,
            startedAtMillis = startedAt,
            totalDurationMillis = durationMillis,
            remainingSeconds = 5
        )
        _pendingRecurringLogs.value = _pendingRecurringLogs.value + (item.id to initialState)

        val job = viewModelScope.launch {
            for (remainingSec in 5 downTo 1) {
                val currentEntry = _pendingRecurringLogs.value[item.id] ?: return@launch
                _pendingRecurringLogs.value = _pendingRecurringLogs.value + (
                    item.id to currentEntry.copy(remainingSeconds = remainingSec)
                )
                kotlinx.coroutines.delay(1000L)
            }
            pendingRecurringLogJobs.remove(item.id)
            _pendingRecurringLogs.value = _pendingRecurringLogs.value - item.id
            commitRecurringCommitment(item)
        }
        pendingRecurringLogJobs[item.id] = job
    }

    fun cancelPendingRecurringLog(itemId: String) {
        pendingRecurringLogJobs.remove(itemId)?.cancel()
        if (_pendingRecurringLogs.value.containsKey(itemId)) {
            _pendingRecurringLogs.value = _pendingRecurringLogs.value - itemId
        }
    }

    private fun cancelPendingRecurringLogsForRule(ruleId: String) {
        val matchingIds = _pendingRecurringLogs.value
            .filterValues { it.item.ruleId == ruleId }
            .keys
            .toList()
        matchingIds.forEach { cancelPendingRecurringLog(it) }
    }

    fun logRecurringCommitment(item: com.example.ui.screens.plan.RecurringRadarItem) {
        viewModelScope.launch {
            commitRecurringCommitment(item)
        }
    }

    private suspend fun commitRecurringCommitment(item: com.example.ui.screens.plan.RecurringRadarItem) {
        val lang = settings.value?.language ?: AppLanguage.ENGLISH
        val now = System.currentTimeMillis()
        val noteWithTag = buildString {
            if (item.notes.isNotBlank()) append(item.notes.trim()).append(" ")
            if (!item.ruleId.isNullOrBlank()) append("[rec:${item.ruleId}]")
        }.trim()

        if (item.linkedDpsInstrumentId.isNotBlank()) {
            val existingInstrument = _savingsInstruments.value.firstOrNull { it.id == item.linkedDpsInstrumentId }
            if (existingInstrument != null) {
                val resolvedAccount = item.accountId.takeIf { id ->
                    accounts.value.any { it.id == id }
                }?.let { id -> accounts.value.firstOrNull { it.id == id } }
                val paid = performDpsInstrumentPayment(
                    instrumentId = existingInstrument.id,
                    amount = item.amount,
                    note = item.notes.trim(),
                    account = resolvedAccount,
                    paymentTimestamp = now,
                    recurringRuleId = item.ruleId,
                    customTitleOverride = item.title
                )
                if (paid) {
                    userNotificationMessage.value = if (lang == AppLanguage.BANGLA) {
                        "লগ করা হয়েছে: ${item.title}"
                    } else {
                        "Logged: ${item.title}"
                    }
                }
                return
            }
        }

        if (item.linkedDpsAccountId.isNotBlank()) {
            val dpsAccount = accounts.value.firstOrNull { it.id == item.linkedDpsAccountId }
            if (dpsAccount != null) {
                val sourceAccountId = item.accountId
                    .takeIf { it.isNotBlank() && it != dpsAccount.id && accounts.value.any { a -> a.id == it } }
                val paid = performDpsAccountPayment(
                    dpsAccountId = dpsAccount.id,
                    sourceAccountId = sourceAccountId,
                    amount = item.amount,
                    note = item.notes.trim(),
                    paymentTimestamp = now,
                    recurringRuleId = item.ruleId,
                    customTitleOverride = item.title
                )
                if (paid) {
                    userNotificationMessage.value = if (lang == AppLanguage.BANGLA) {
                        "লগ করা হয়েছে: ${item.title}"
                    } else {
                        "Logged: ${item.title}"
                    }
                }
                return
            }
        }

        val resolvedAccountId = item.accountId.takeIf { id ->
            accounts.value.any { it.id == id }
        } ?: accounts.value.firstOrNull { !it.isHidden }?.id
            ?: accounts.value.firstOrNull()?.id
            ?: return

        val tx = TransactionEntity(
            id = "tx_${UUID.randomUUID().toString().take(8)}",
            type = item.type,
            amount = item.amount,
            title = item.title,
            category = item.category,
            subcategory = item.subcategory,
            accountId = resolvedAccountId,
            timestamp = now,
            notes = noteWithTag,
            isRecurring = true,
            createdAt = now,
            updatedAt = now
        )
        repository.insertTransaction(tx)
        com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
        userNotificationMessage.value = if (lang == AppLanguage.BANGLA) {
            "লগ করা হয়েছে: ${item.title}"
        } else {
            "Logged: ${item.title}"
        }
    }

    fun duplicateTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            val copyTx = tx.copy(
                id = "tx_${UUID.randomUUID().toString().take(8)}",
                timestamp = System.currentTimeMillis()
            )
            repository.insertTransaction(copyTx)
        }
    }

    fun saveAccount(
        id: String? = null,
        name: String,
        type: AccountType,
        institution: String = "",
        balance: Double = 0.0,
        accountNumberLast4: String = "",
        colorHex: String = "#1E88E5",
        iconName: String = "AccountBalanceWallet",
        creditLimit: Double = 0.0,
        billingDate: String = "",
        paymentDueDate: String = "",
        minPayment: Double = 0.0,
        notes: String = "",
        includeInTotal: Boolean = true,
        isHidden: Boolean = false
    ): AccountEntity {
        val accountId = id ?: "acc_${UUID.randomUUID().toString().take(8)}"
        val existing = (accounts.value + _optimisticAccounts.value).firstOrNull { it.id == accountId }
        val nextSortOrder = existing?.sortOrder ?: ((accounts.value.maxOfOrNull { it.sortOrder } ?: -1) + 1)
        val entity = AccountEntity(
            id = accountId,
            name = name,
            type = type,
            institution = institution,
            balance = balance,
            openingBalance = if (existing != null) {
                com.example.data.repository.CardLedgerHelper.normalizeMoney(
                    existing.openingBalance + (balance - existing.balance)
                )
            } else {
                balance
            },
            accountNumberLast4 = accountNumberLast4,
            colorHex = colorHex,
            iconName = iconName,
            isHidden = isHidden,
            sortOrder = nextSortOrder,
            creditLimit = creditLimit,
            billingDate = billingDate,
            paymentDueDate = paymentDueDate,
            minPayment = minPayment,
            notes = notes,
            includeInTotal = includeInTotal,
            updatedAt = System.currentTimeMillis()
        )
        _optimisticAccounts.value = _optimisticAccounts.value.filter { it.id != accountId } + entity
        viewModelScope.launch {
            if (id != null && existing != null) {
                repository.updateAccount(entity)
            } else {
                repository.insertAccount(entity)
            }
        }
        return entity
    }

    fun recordCreditCardPayment(
        fromAccountId: String,
        creditCardId: String,
        amount: Double,
        note: String = "Credit Card Bill Payment"
    ) {
        saveTransaction(
            type = TransactionType.CC_PAYMENT,
            amount = amount,
            title = note,
            category = "Transfer",
            accountId = fromAccountId,
            toAccountId = creditCardId,
            notes = note
        )
    }

    fun deleteAccount(id: String) {
        _optimisticAccounts.value = _optimisticAccounts.value.filter { it.id != id }
        viewModelScope.launch {
            repository.deleteAccount(id)
        }
    }

    fun adjustAccountBalance(id: String, newBalance: Double, recordAsTransaction: Boolean = true) {
        viewModelScope.launch {
            repository.adjustAccountBalance(id, newBalance, recordAsTransaction)
        }
    }

    fun archiveAccount(id: String) {
        viewModelScope.launch {
            repository.setAccountArchived(id, true)
        }
    }

    fun unarchiveAccount(id: String) {
        viewModelScope.launch {
            repository.setAccountArchived(id, false)
        }
    }

    fun reorderAccounts(fromIndex: Int, toIndex: Int) {
        val currentList = accounts.value.toMutableList()
        if (fromIndex !in currentList.indices || toIndex !in currentList.indices) return
        val moved = currentList.removeAt(fromIndex)
        currentList.add(toIndex, moved)
        reorderAccountsList(currentList)
    }

    fun setAccountSortOption(option: AccountSortOption) {
        accountSortOption.value = option
    }

    fun setAccountGroupByType(grouped: Boolean) {
        accountGroupByType.value = grouped
    }

    fun applyOrderAsCustom(orderedList: List<AccountEntity>) {
        accountSortOption.value = AccountSortOption.CUSTOM
        reorderAccountsList(orderedList)
    }

    fun reorderAccountsList(newOrder: List<AccountEntity>) {
        viewModelScope.launch {
            repository.reorderAccounts(newOrder)
        }
    }

    fun processVoiceInput(spokenText: String) {
        voiceParsedResult.value = VoiceTransactionParser.parse(
            spokenText = spokenText,
            accounts = accounts.value,
            categories = categories.value,
            subcategories = subcategories.value
        )
    }

    fun confirmVoiceTransaction(parsed: ParsedVoiceTransaction) {
        val defaultAccId = UserSettingsPreferences.resolveDefaultWallet(
            accounts.value,
            extendedSettings.value.defaultWalletId
        )?.id ?: accounts.value.firstOrNull()?.id ?: "acc_cash"
        val effectiveSubcategory = if (extendedSettings.value.enableSubcategories) {
            parsed.subcategoryName
        } else {
            ""
        }
        saveTransaction(
            type = parsed.type,
            amount = parsed.amount,
            title = parsed.description.ifBlank { parsed.categoryName.ifBlank { "Voice Entry" } },
            category = parsed.categoryName.ifBlank { "Miscellaneous" },
            subcategory = effectiveSubcategory,
            accountId = parsed.matchedAccountId ?: defaultAccId,
            toAccountId = parsed.matchedToAccountId,
            timestamp = parsed.dateMillis ?: System.currentTimeMillis(),
            notes = parsed.rawText
        )
        voiceParsedResult.value = null
        isVoiceDialogVisible.value = false
    }

    fun openAddTransactionWithVoiceDraft(parsed: ParsedVoiceTransaction) {
        val defaultAccId = UserSettingsPreferences.resolveDefaultWallet(
            accounts.value,
            extendedSettings.value.defaultWalletId
        )?.id ?: accounts.value.firstOrNull()?.id ?: "acc_cash"
        val fromId = parsed.matchedAccountId ?: defaultAccId
        val toId = parsed.matchedToAccountId
            ?: accounts.value.firstOrNull { it.id != fromId }?.id
            ?: ""
        val expr = if (parsed.amount > 0.0) {
            if (parsed.amount % 1.0 == 0.0) parsed.amount.toLong().toString()
            else String.format(java.util.Locale.US, "%.2f", parsed.amount)
        } else {
            ""
        }
        val effectiveCategory = parsed.categoryName.ifBlank {
            categories.value.firstOrNull {
                when (parsed.type) {
                    TransactionType.INCOME -> it.isIncome && !it.isTransfer
                    TransactionType.TRANSFER -> it.isTransfer
                    else -> !it.isIncome && !it.isTransfer
                }
            }?.name ?: "Food & Dining"
        }
        val effectiveSub = if (extendedSettings.value.enableSubcategories) {
            parsed.subcategoryName.takeIf { it.isNotBlank() }
        } else {
            null
        }
        clearTransactionDraft()
        transactionToEdit.value = null
        newTransactionInitialType.value = parsed.type
        preselectedAccountIdForNewTx.value = fromId
        updateTransactionDraft(
            TransactionDraftState(
                editingTransactionId = null,
                selectedType = parsed.type,
                expression = expr,
                isCalculatorVisible = false,
                title = parsed.description,
                selectedCategoryName = effectiveCategory,
                selectedSubcategoryName = effectiveSub,
                selectedAccountId = fromId,
                selectedToAccountId = toId,
                userManuallyChangedWallet = parsed.hasConfidentAccount,
                selectedDateTimestamp = parsed.dateMillis ?: System.currentTimeMillis(),
                notes = if (parsed.rawText.isNotBlank()) "Voice: \"${parsed.rawText}\"" else ""
            )
        )
        voiceParsedResult.value = null
        isVoiceDialogVisible.value = false
        openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
    }

    fun addCategory(
        name: String,
        nameBn: String? = null,
        isIncome: Boolean = false,
        isTransfer: Boolean = false,
        isActive: Boolean = true,
        iconName: String = "Category",
        colorHex: String = "#5C6BC0",
        initialSubcategories: List<String> = emptyList()
    ): Pair<CategoryEntity, List<SubcategoryEntity>> {
        val catId = "cat_${UUID.randomUUID().toString().take(8)}"
        val tabIndex = when {
            isTransfer -> com.example.ui.util.CategoryOrderingUtil.TAB_TRANSFER
            isIncome -> com.example.ui.util.CategoryOrderingUtil.TAB_INCOME
            else -> com.example.ui.util.CategoryOrderingUtil.TAB_EXPENSE
        }
        val baseOffset = com.example.ui.util.CategoryOrderingUtil.sortOrderBandOffset(tabIndex)
        val sameTypeMaxSort = categories.value
            .filter { it.isIncome == isIncome && it.isTransfer == isTransfer }
            .maxOfOrNull { it.sortOrder }
        val nextSortOrder = if (sameTypeMaxSort != null) {
            maxOf(baseOffset, sameTypeMaxSort + 1)
        } else {
            baseOffset
        }
        val categoryEntity = CategoryEntity(
            id = catId,
            name = name.trim(),
            nameBn = nameBn ?: "",
            iconName = iconName,
            colorHex = colorHex,
            isIncome = isIncome,
            isTransfer = isTransfer,
            isActive = isActive,
            sortOrder = nextSortOrder
        )
        val effectiveInitialSubcategories = if (extendedSettings.value.enableSubcategories) {
            initialSubcategories
        } else {
            emptyList()
        }
        val subEntities = effectiveInitialSubcategories.mapNotNull { subName ->
            val trimmed = subName.trim()
            if (trimmed.isEmpty()) null
            else SubcategoryEntity(
                id = "sub_${UUID.randomUUID().toString().take(8)}",
                categoryId = catId,
                name = trimmed
            )
        }
        viewModelScope.launch {
            repository.insertCategory(categoryEntity)
            if (subEntities.isNotEmpty()) {
                repository.insertSubcategories(subEntities)
            }
        }
        return categoryEntity to subEntities
    }

    fun updateCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.insertCategory(category)
        }
    }

    fun reorderCategory(category: CategoryEntity, moveUp: Boolean) {
        val tabIndex = com.example.ui.util.CategoryOrderingUtil.tabIndexFor(category)
        val activeSort = _categorySortTypes.value[tabIndex] ?: CategorySortType.DEFAULT
        val sameType = com.example.ui.util.CategoryOrderingUtil.sortCategories(
            categories = categories.value,
            tabIndex = tabIndex,
            sortType = activeSort,
            transactions = transactions.value
        ).toMutableList()
        val idx = sameType.indexOfFirst { it.id == category.id }
        if (idx == -1) return
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in sameType.indices) return
        val item = sameType.removeAt(idx)
        sameType.add(targetIdx, item)
        updateCategoriesOrder(sameType)
    }

    fun updateCategoriesOrder(reorderedList: List<CategoryEntity>) {
        if (reorderedList.isEmpty()) return
        val tabIndex = com.example.ui.util.CategoryOrderingUtil.tabIndexFor(reorderedList.first())
        val baseOffset = com.example.ui.util.CategoryOrderingUtil.sortOrderBandOffset(tabIndex)
        saveCategorySortType(tabIndex, CategorySortType.CUSTOM)
        viewModelScope.launch {
            val updated = reorderedList.mapIndexed { index, cat ->
                cat.copy(sortOrder = baseOffset + index)
            }
            repository.insertCategories(updated)
        }
    }

    fun restoreDefaultCategories() {
        listOf(
            com.example.ui.util.CategoryOrderingUtil.TAB_EXPENSE,
            com.example.ui.util.CategoryOrderingUtil.TAB_INCOME,
            com.example.ui.util.CategoryOrderingUtil.TAB_TRANSFER
        ).forEach { tab ->
            saveCategorySortType(tab, CategorySortType.DEFAULT)
        }
        viewModelScope.launch {
            repository.restoreDefaultCategories()
        }
    }

    fun loadCategorySortType(tabIndex: Int): CategorySortType {
        return _categorySortTypes.value[tabIndex]
            ?: UserSettingsPreferences.loadCategorySortType(getApplication(), tabIndex)
    }

    fun saveCategorySortType(tabIndex: Int, sortType: CategorySortType) {
        UserSettingsPreferences.saveCategorySortType(getApplication(), tabIndex, sortType)
        _categorySortTypes.value = _categorySortTypes.value.toMutableMap().apply {
            this[tabIndex] = sortType
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            repository.deleteCategory(id)
        }
    }

    fun addSubcategory(categoryId: String, name: String, nameBn: String? = null) {
        if (!extendedSettings.value.enableSubcategories) return
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val sub = SubcategoryEntity(
                id = "sub_${UUID.randomUUID().toString().take(8)}",
                categoryId = categoryId,
                name = trimmed,
                nameBn = nameBn ?: ""
            )
            repository.insertSubcategory(sub)
        }
    }

    fun deleteSubcategory(id: String) {
        viewModelScope.launch {
            repository.deleteSubcategory(id)
        }
    }

    fun saveBudget(
        id: String? = null,
        categoryName: String,
        limit: Double,
        monthYear: String = SimpleDateFormat("yyyy-MM", Locale.ENGLISH).format(Date()),
        isOverall: Boolean = false,
        rolloverEnabled: Boolean = false,
        name: String = categoryName,
        subcategoryName: String? = null,
        iconName: String = "Category",
        colorHex: String = "#4F46E5",
        alertPercentage: Int = 80,
        isManual: Boolean = false,
        recurrence: String = "MONTHLY",
        startDateMillis: Long = 0L,
        endDateMillis: Long? = null,
        description: String = "",
        selectedCategories: String = "",
        selectedSubcategories: String = ""
    ) {
        viewModelScope.launch {
            val entity = BudgetEntity(
                id = id ?: "b_${UUID.randomUUID().toString().take(8)}",
                name = name.trim(),
                categoryName = categoryName.trim(),
                subcategoryName = (subcategoryName ?: "").trim(),
                iconName = iconName,
                colorHex = colorHex,
                monthlyLimit = limit,
                monthYear = monthYear,
                isOverall = isOverall,
                rolloverEnabled = rolloverEnabled,
                alertPercentage = alertPercentage,
                isManual = isManual,
                recurrence = recurrence,
                startDateMillis = startDateMillis,
                endDateMillis = endDateMillis,
                description = description.trim(),
                selectedCategories = selectedCategories,
                selectedSubcategories = selectedSubcategories
            )
            repository.insertBudget(entity)
        }
    }

    fun deleteBudget(id: String) {
        viewModelScope.launch {
            repository.deleteBudget(id)
        }
    }

    private fun buildDebtNotesWithTag(rawNotes: String?, debtId: String): String {
        val clean = stripInternalDebtTags(rawNotes)
        return buildString {
            if (clean.isNotBlank()) append(clean).append(" ")
            append("[Debt:$debtId]")
        }.trim()
    }

    private suspend fun findAllTransactionsForDebt(debtId: String): List<TransactionEntity> {
        val fromDao = repository.getTransactionsForDebt(debtId).filter { tx ->
            tx.debtId == debtId ||
                tx.id == "tx_debt_init_$debtId" ||
                tx.id.startsWith("tx_debt_${debtId}_") ||
                tx.id.startsWith("tx_repay_${debtId}_") ||
                extractDebtIdFromNotes(tx.notes) == debtId
        }
        val fromState = transactions.value.filter { tx ->
            tx.debtId == debtId ||
                tx.id == "tx_debt_init_$debtId" ||
                tx.id.startsWith("tx_debt_${debtId}_") ||
                tx.id.startsWith("tx_repay_${debtId}_") ||
                extractDebtIdFromNotes(tx.notes) == debtId
        }
        return (fromDao + fromState).distinctBy { it.id }
    }

    suspend fun performRecalculateDebt(debtId: String): DebtEntity? {
        val debt = repository.getDebtById(debtId) ?: return null
        val txs = findAllTransactionsForDebt(debtId)
        if (txs.isEmpty()) return debt
        val isPayable = debt.type == DebtType.BORROWED
        val initTx = txs.firstOrNull {
            it.subcategory.equals("Initial Debt", ignoreCase = true) ||
                it.id == "tx_debt_init_${debt.id}"
        } ?: return debt
        val additions = txs.filter { isDebtAdditionTransaction(it, isPayable) }.sumOf { it.amount }
        val payments = txs.filter { !isDebtAdditionTransaction(it, isPayable) }.sumOf { it.amount }
        val newPaid = payments.coerceAtMost(additions)
        val newRemaining = (additions - newPaid).coerceAtLeast(0.0)
        val newSettled = additions > 0.0 && newRemaining <= 0.001
        val syncedBind = initTx.accountId.isNotBlank()
        val reconciled = debt.copy(
            totalAmount = additions,
            paidAmount = newPaid,
            amount = newRemaining,
            isSettled = newSettled,
            bindToWallet = if (syncedBind) true else debt.bindToWallet,
            accountId = if (syncedBind) initTx.accountId else debt.accountId
        )
        if (reconciled != debt) {
            repository.updateDebt(reconciled)
            if (selectedDebt.value?.id == debtId) {
                selectedDebt.value = reconciled
            }
        }
        return reconciled
    }

    fun recalculateDebt(debtId: String) {
        viewModelScope.launch {
            performRecalculateDebt(debtId)
        }
    }

    fun recalculateAllDebts() {}

    fun insertDebtWithInitialTransaction(debt: DebtEntity) {
        insertDebt(debt)
    }

    private fun normalizeDebtDueDates(debt: DebtEntity): DebtEntity {
        val resolvedMillis = debt.resolvedDueDateMillis()
        val resolvedStr = debt.resolvedDueDateStr(AppLanguage.ENGLISH)
        return debt.copy(
            tentativeCloseDate = resolvedMillis,
            tentativeCloseDateStr = resolvedStr,
            dueDate = resolvedStr
        )
    }

    fun insertDebt(debt: DebtEntity) {
        viewModelScope.launch {
            val isPayable = debt.type == DebtType.BORROWED
            val normalizedTotal = (if (debt.totalAmount > 0.0) debt.totalAmount else (debt.amount + debt.paidAmount))
                .coerceAtLeast(0.0)
            val normalizedPaid = debt.paidAmount.coerceIn(0.0, normalizedTotal)
            val initialRemaining = (normalizedTotal - normalizedPaid).coerceAtLeast(0.0)
            val effectiveFee = if (isPayable) debt.processingFee.coerceIn(0.0, normalizedTotal) else 0.0
            val effectiveIsPercent = isPayable && debt.isProcessingFeePercent
            val effectiveFeeRate = if (effectiveIsPercent) debt.processingFeeRate.coerceIn(0.0, 100.0) else 0.0
            val netDisbursedAmount = if (isPayable) (normalizedTotal - effectiveFee).coerceAtLeast(0.0) else normalizedTotal
            val hasValidAccount = debt.bindToWallet && debt.accountId.isNotBlank()
            val normalizedDebt = normalizeDebtDueDates(
                debt.copy(
                    totalAmount = normalizedTotal,
                    paidAmount = normalizedPaid,
                    amount = initialRemaining,
                    processingFee = effectiveFee,
                    processingFeeRate = effectiveFeeRate,
                    isProcessingFeePercent = effectiveIsPercent,
                    bindToWallet = hasValidAccount,
                    accountId = if (hasValidAccount) debt.accountId else "",
                    isSettled = normalizedTotal > 0.0 && initialRemaining <= 0.001
                )
            )
            repository.insertDebt(normalizedDebt)
            if (hasValidAccount && netDisbursedAmount > 0.0) {
                val initTx = TransactionEntity(
                    id = "tx_debt_init_${normalizedDebt.id}",
                    type = if (isPayable) TransactionType.BORROW else TransactionType.LEND,
                    amount = netDisbursedAmount,
                    title = if (isPayable) {
                        "Borrowed from ${normalizedDebt.personName}"
                    } else {
                        "Lent to ${normalizedDebt.personName}"
                    },
                    category = if (isPayable) "Debt / Borrow" else "Debt / Lend",
                    subcategory = "Initial Debt",
                    accountId = normalizedDebt.accountId,
                    timestamp = normalizedDebt.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    notes = buildDebtNotesWithTag(normalizedDebt.notes, normalizedDebt.id),
                    payeeOrPayer = normalizedDebt.personName,
                    debtId = normalizedDebt.id
                )
                repository.insertTransaction(initTx)
                com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
            }
        }
    }

    fun updateDebtAndInitialTransaction(debt: DebtEntity) {
        updateDebt(debt)
    }

    fun updateDebt(debt: DebtEntity) {
        viewModelScope.launch {
            val oldDebt = repository.getDebtById(debt.id)
                ?: debts.value.firstOrNull { it.id == debt.id }
            val txs = findAllTransactionsForDebt(debt.id)
            val oldIsPayable = (oldDebt?.type ?: debt.type) == DebtType.BORROWED
            val newIsPayable = debt.type == DebtType.BORROWED
            val existingInitTx = txs.firstOrNull {
                it.id == "tx_debt_init_${debt.id}" || it.subcategory.equals("Initial Debt", ignoreCase = true)
            }
            val otherAdditions = txs
                .filter { it.id != existingInitTx?.id && isDebtAdditionTransaction(it, oldIsPayable) }
                .sumOf { it.amount }
            val totalPayments = txs
                .filter { !isDebtAdditionTransaction(it, oldIsPayable) }
                .sumOf { it.amount }

            val normalizedTotal = (if (debt.totalAmount > 0.0) debt.totalAmount else (debt.amount + debt.paidAmount))
                .coerceAtLeast(0.0)
            val effectiveFee = if (newIsPayable) debt.processingFee.coerceIn(0.0, normalizedTotal) else 0.0
            val effectiveIsPercent = newIsPayable && debt.isProcessingFeePercent
            val effectiveFeeRate = if (effectiveIsPercent) debt.processingFeeRate.coerceIn(0.0, 100.0) else 0.0
            val effectivePaid = if (existingInitTx != null) {
                totalPayments.coerceAtMost(normalizedTotal)
            } else {
                debt.paidAmount.coerceIn(0.0, normalizedTotal)
            }
            val newRemaining = (normalizedTotal - effectivePaid).coerceAtLeast(0.0)
            val hasValidAccount = debt.bindToWallet && debt.accountId.isNotBlank()
            val normalizedDebt = normalizeDebtDueDates(
                debt.copy(
                    totalAmount = normalizedTotal,
                    paidAmount = effectivePaid,
                    amount = newRemaining,
                    processingFee = effectiveFee,
                    processingFeeRate = effectiveFeeRate,
                    isProcessingFeePercent = effectiveIsPercent,
                    bindToWallet = hasValidAccount,
                    accountId = if (hasValidAccount) debt.accountId else "",
                    isSettled = normalizedTotal > 0.0 && newRemaining <= 0.001
                )
            )
            repository.updateDebt(normalizedDebt)
            if (selectedDebt.value?.id == normalizedDebt.id) {
                selectedDebt.value = normalizedDebt
            }

            val newInitAmount = (normalizedDebt.totalAmount - otherAdditions - effectiveFee).coerceAtLeast(0.0)
            val initTimestamp = normalizedDebt.createdAt.takeIf { it > 0L }
                ?: existingInitTx?.timestamp
                ?: System.currentTimeMillis()
            val updatedInitTx = TransactionEntity(
                id = existingInitTx?.id ?: "tx_debt_init_${normalizedDebt.id}",
                type = if (newIsPayable) TransactionType.BORROW else TransactionType.LEND,
                amount = newInitAmount,
                title = if (newIsPayable) {
                    "Borrowed from ${normalizedDebt.personName}"
                } else {
                    "Lent to ${normalizedDebt.personName}"
                },
                category = if (newIsPayable) "Debt / Borrow" else "Debt / Lend",
                subcategory = "Initial Debt",
                accountId = normalizedDebt.accountId,
                timestamp = initTimestamp,
                notes = buildDebtNotesWithTag(normalizedDebt.notes, normalizedDebt.id),
                payeeOrPayer = normalizedDebt.personName,
                debtId = normalizedDebt.id
            )

            when {
                existingInitTx != null && hasValidAccount && newInitAmount > 0.0 -> {
                    repository.updateTransaction(existingInitTx, updatedInitTx)
                }
                existingInitTx != null -> {
                    repository.deleteTransaction(existingInitTx.id)
                }
                hasValidAccount && newInitAmount > 0.0 && oldDebt?.bindToWallet != true -> {
                    repository.insertTransaction(updatedInitTx)
                }
            }
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun deleteDebt(id: String) {
        viewModelScope.launch {
            val existingDebt = repository.getDebtById(id)
                ?: debts.value.firstOrNull { it.id == id }
            val linkedTxs = findAllTransactionsForDebt(id)
            linkedTxs.forEach { tx ->
                repository.deleteTransaction(tx.id)
            }
            repository.deleteDebt(id)
            if (selectedDebt.value?.id == id) {
                selectedDebt.value = null
            }
            if (selectedDebtForTransaction.value?.id == id) {
                selectedDebtForTransaction.value = null
            }
            if (debtToEdit.value?.id == id) {
                debtToEdit.value = null
            }
            if (existingDebt != null) {
                val lang = settings.value?.language ?: AppLanguage.ENGLISH
                undoableSnackbarAction.value = UndoableSnackbarAction(
                    message = if (lang == AppLanguage.BANGLA) {
                        "${existingDebt.personName} মুছে ফেলা হয়েছে"
                    } else {
                        "Deleted ${existingDebt.personName}"
                    },
                    actionLabel = if (lang == AppLanguage.BANGLA) "পূর্বাবস্থায়" else "Undo",
                    onUndo = {
                        viewModelScope.launch {
                            repository.insertDebt(existingDebt)
                            linkedTxs.forEach { tx ->
                                repository.insertTransaction(tx)
                            }
                            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
                        }
                    }
                )
            }
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun markDebtAsPaid(debtId: String) {
        viewModelScope.launch {
            val existing = repository.getDebtById(debtId)
                ?: debts.value.firstOrNull { it.id == debtId }
                ?: return@launch
            val baseTotal = if (existing.totalAmount > 0.0) existing.totalAmount else (existing.amount + existing.paidAmount)
            val remaining = (baseTotal - existing.paidAmount).coerceAtLeast(0.0)
            val updated = existing.copy(
                amount = 0.0,
                totalAmount = baseTotal,
                paidAmount = baseTotal,
                isSettled = true
            )
            repository.updateDebt(updated)
            if (selectedDebt.value?.id == debtId) {
                selectedDebt.value = updated
            }

            var createdSettlementTxId: String? = null
            if (remaining > 0.001 && existing.bindToWallet && existing.accountId.isNotBlank()) {
                val isPayable = existing.type == DebtType.BORROWED
                val settlementTx = TransactionEntity(
                    id = "tx_repay_${existing.id}_${UUID.randomUUID().toString().take(8)}",
                    type = if (isPayable) TransactionType.EXPENSE else TransactionType.INCOME,
                    amount = remaining,
                    title = "Final Settlement",
                    category = if (isPayable) "Debt Repayment" else "Debt Collection",
                    subcategory = "Final Settlement",
                    accountId = existing.accountId,
                    timestamp = System.currentTimeMillis(),
                    notes = "[Debt:${existing.id}]",
                    payeeOrPayer = existing.personName,
                    debtId = existing.id
                )
                repository.insertTransaction(settlementTx)
                createdSettlementTxId = settlementTx.id
            }
            val lang = settings.value?.language ?: AppLanguage.ENGLISH
            undoableSnackbarAction.value = UndoableSnackbarAction(
                message = if (lang == AppLanguage.BANGLA) {
                    "${existing.personName} পরিশোধিত হয়েছে"
                } else {
                    "Marked ${existing.personName} settled"
                },
                actionLabel = if (lang == AppLanguage.BANGLA) "পূর্বাবস্থায়" else "Undo",
                onUndo = {
                    viewModelScope.launch {
                        repository.updateDebt(existing)
                        if (selectedDebt.value?.id == debtId) {
                            selectedDebt.value = existing
                        }
                        createdSettlementTxId?.let { txId ->
                            repository.deleteTransaction(txId)
                        }
                        com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
                    }
                }
            )
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun recordDebtPayment(
        debtId: String,
        paymentAmount: Double,
        note: String = "",
        account: AccountEntity? = null,
        customTitle: String = "",
        timestamp: Long = System.currentTimeMillis(),
        assignedBudgetIds: Set<String> = emptySet()
    ) {
        if (paymentAmount <= 0.0) return
        viewModelScope.launch {
            val existing = repository.getDebtById(debtId)
                ?: debts.value.firstOrNull { it.id == debtId }
                ?: return@launch
            val baseTotal = if (existing.totalAmount > 0.0) existing.totalAmount else (existing.amount + existing.paidAmount)
            val newPaid = (existing.paidAmount + paymentAmount).coerceAtMost(baseTotal)
            val newRemaining = (baseTotal - newPaid).coerceAtLeast(0.0)
            val isSettled = baseTotal > 0.0 && newRemaining <= 0.001
            val updated = existing.copy(
                amount = newRemaining,
                totalAmount = baseTotal,
                paidAmount = newPaid,
                isSettled = isSettled
            )
            repository.updateDebt(updated)
            if (selectedDebt.value?.id == debtId) {
                selectedDebt.value = updated
            }

            val cleanAssignedBudgetIds = normalizeSingleAssignedBudgetToken(assignedBudgetIds)
            val isPayable = existing.type == DebtType.BORROWED
            val tx = TransactionEntity(
                id = "tx_repay_${existing.id}_${UUID.randomUUID().toString().take(8)}",
                type = if (isPayable) TransactionType.EXPENSE else TransactionType.INCOME,
                amount = paymentAmount,
                title = customTitle.trim().ifBlank { if (isPayable) "Debt Repayment" else "Payment Received" },
                category = if (isPayable) "Debt Repayment" else "Debt Collection",
                subcategory = if (isSettled) "Final Settlement" else "Installment",
                accountId = account?.id ?: "",
                timestamp = timestamp,
                notes = buildString {
                    if (note.isNotBlank()) append(note.trim()).append(" ")
                    append("[Debt:${existing.id}]")
                }.trim(),
                payeeOrPayer = existing.personName,
                debtId = existing.id,
                assignedBudgetIds = cleanAssignedBudgetIds
            )
            repository.insertTransaction(tx)
            val lang = settings.value?.language ?: AppLanguage.ENGLISH
            undoableSnackbarAction.value = UndoableSnackbarAction(
                message = if (lang == AppLanguage.BANGLA) {
                    "${existing.personName}-এর পেমেন্ট রেকর্ড হয়েছে"
                } else {
                    "Recorded payment for ${existing.personName}"
                },
                actionLabel = if (lang == AppLanguage.BANGLA) "পূর্বাবস্থায়" else "Undo",
                onUndo = {
                    viewModelScope.launch {
                        repository.updateDebt(existing)
                        if (selectedDebt.value?.id == debtId) {
                            selectedDebt.value = existing
                        }
                        repository.deleteTransaction(tx.id)
                        com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
                    }
                }
            )
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
        }
    }

    private fun normalizeSingleAssignedBudgetToken(assignedBudgetIds: Set<String>): String {
        val tokens = assignedBudgetIds
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        val chosenId = tokens.firstOrNull {
            !it.equals(TransactionEntity.UNASSIGNED_BUDGET_SENTINEL, ignoreCase = true)
        }
        if (chosenId != null) return chosenId
        return if (tokens.any { it.equals(TransactionEntity.UNASSIGNED_BUDGET_SENTINEL, ignoreCase = true) }) {
            TransactionEntity.UNASSIGNED_BUDGET_SENTINEL
        } else {
            ""
        }
    }

    fun addDebtInterest(
        debtId: String,
        interestAmount: Double,
        customTitle: String = "",
        notes: String = "",
        timestamp: Long = System.currentTimeMillis()
    ) {
        if (interestAmount <= 0.0) return
        viewModelScope.launch {
            val existing = repository.getDebtById(debtId)
                ?: debts.value.firstOrNull { it.id == debtId }
                ?: return@launch
            val baseTotal = if (existing.totalAmount > 0.0) existing.totalAmount else (existing.amount + existing.paidAmount)
            val newTotal = baseTotal + interestAmount
            val newRemaining = (newTotal - existing.paidAmount).coerceAtLeast(0.0)
            val updated = existing.copy(
                amount = newRemaining,
                totalAmount = newTotal,
                isSettled = newTotal > 0.0 && newRemaining <= 0.001
            )
            repository.updateDebt(updated)
            if (selectedDebt.value?.id == debtId) {
                selectedDebt.value = updated
            }

            val isPayable = existing.type == DebtType.BORROWED
            val tx = TransactionEntity(
                id = "tx_debt_${existing.id}_${UUID.randomUUID().toString().take(8)}",
                type = if (isPayable) TransactionType.BORROW else TransactionType.LEND,
                amount = interestAmount,
                title = customTitle.trim().ifBlank { "Interest" },
                category = "Interest",
                subcategory = "Interest",
                accountId = "",
                timestamp = timestamp,
                notes = buildString {
                    if (notes.isNotBlank()) append(notes.trim()).append(" ")
                    append("[Debt:${existing.id}]")
                }.trim(),
                payeeOrPayer = existing.personName,
                debtId = existing.id
            )
            repository.insertTransaction(tx)
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
        }
    }

    fun borrowOrLendMore(
        debtId: String,
        additionalAmount: Double,
        account: AccountEntity? = null,
        notes: String = "",
        customTitle: String = "",
        timestamp: Long = System.currentTimeMillis()
    ) {
        if (additionalAmount <= 0.0) return
        viewModelScope.launch {
            val existing = repository.getDebtById(debtId)
                ?: debts.value.firstOrNull { it.id == debtId }
                ?: return@launch
            val baseTotal = if (existing.totalAmount > 0.0) existing.totalAmount else (existing.amount + existing.paidAmount)
            val newTotal = baseTotal + additionalAmount
            val newRemaining = (newTotal - existing.paidAmount).coerceAtLeast(0.0)
            val updated = existing.copy(
                amount = newRemaining,
                totalAmount = newTotal,
                isSettled = newTotal > 0.0 && newRemaining <= 0.001
            )
            repository.updateDebt(updated)
            if (selectedDebt.value?.id == debtId) {
                selectedDebt.value = updated
            }

            val isPayable = existing.type == DebtType.BORROWED
            val defaultLabel = if (isPayable) "Borrowed More" else "Lent More"
            val tx = TransactionEntity(
                id = "tx_debt_${existing.id}_${UUID.randomUUID().toString().take(8)}",
                type = if (isPayable) TransactionType.BORROW else TransactionType.LEND,
                amount = additionalAmount,
                title = customTitle.trim().ifBlank { defaultLabel },
                category = if (isPayable) "Debt / Borrow" else "Debt / Lend",
                subcategory = if (isPayable) "Borrow More" else "Lend More",
                accountId = account?.id ?: "",
                timestamp = timestamp,
                notes = buildString {
                    if (notes.isNotBlank()) append(notes.trim()).append(" ")
                    append("[Debt:${existing.id}]")
                }.trim(),
                payeeOrPayer = existing.personName,
                debtId = existing.id
            )
            repository.insertTransaction(tx)
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
        }
    }

    private suspend fun syncDebtAfterTransactionDeleted(debtId: String, deletedTx: TransactionEntity) {
        val existing = repository.getDebtById(debtId)
            ?: debts.value.firstOrNull { it.id == debtId }
            ?: return
        val isPayable = existing.type == DebtType.BORROWED
        val isAddition = isDebtAdditionTransaction(deletedTx, isPayable)
        val isInitialTx = deletedTx.id == "tx_debt_init_$debtId" ||
            deletedTx.subcategory.equals("Initial Debt", ignoreCase = true)
        val baseTotal = if (existing.totalAmount > 0.0) existing.totalAmount else (existing.amount + existing.paidAmount)
        val updatedBase = if (isAddition) {
            val newTotal = (baseTotal - deletedTx.amount).coerceAtLeast(0.0)
            val newPaid = existing.paidAmount.coerceAtMost(newTotal)
            val newRemaining = (newTotal - newPaid).coerceAtLeast(0.0)
            existing.copy(
                totalAmount = newTotal,
                paidAmount = newPaid,
                amount = newRemaining,
                isSettled = newTotal > 0.0 && newRemaining <= 0.001
            )
        } else {
            val newPaid = (existing.paidAmount - deletedTx.amount).coerceAtLeast(0.0)
            val newRemaining = (baseTotal - newPaid).coerceAtLeast(0.0)
            existing.copy(
                totalAmount = baseTotal,
                paidAmount = newPaid,
                amount = newRemaining,
                isSettled = baseTotal > 0.0 && newRemaining <= 0.001
            )
        }
        val updated = if (isInitialTx) {
            updatedBase.copy(bindToWallet = false, accountId = "")
        } else {
            updatedBase
        }
        repository.updateDebt(updated)
        if (selectedDebt.value?.id == debtId) {
            selectedDebt.value = updated
        }
    }

    private suspend fun syncDebtAfterTransactionUpdated(
        debtId: String,
        oldTx: TransactionEntity,
        newTx: TransactionEntity
    ) {
        val existing = repository.getDebtById(debtId)
            ?: debts.value.firstOrNull { it.id == debtId }
            ?: return
        val isPayable = existing.type == DebtType.BORROWED
        val oldIsAddition = isDebtAdditionTransaction(oldTx, isPayable)
        val newIsAddition = isDebtAdditionTransaction(newTx, isPayable)
        val isInitialTx = newTx.id == "tx_debt_init_$debtId" ||
            newTx.subcategory.equals("Initial Debt", ignoreCase = true)
        val accountChanged = isInitialTx && (
            existing.accountId != newTx.accountId ||
                existing.bindToWallet != newTx.accountId.isNotBlank()
            )
        val delta = newTx.amount - oldTx.amount
        if (delta == 0.0 && oldIsAddition == newIsAddition && !accountChanged) return

        val baseTotal = if (existing.totalAmount > 0.0) existing.totalAmount else (existing.amount + existing.paidAmount)
        val updatedAmounts = when {
            delta == 0.0 && oldIsAddition == newIsAddition -> existing
            oldIsAddition && newIsAddition -> {
                val newTotal = (baseTotal + delta).coerceAtLeast(0.0)
                val newPaid = existing.paidAmount.coerceAtMost(newTotal)
                val newRemaining = (newTotal - newPaid).coerceAtLeast(0.0)
                existing.copy(
                    totalAmount = newTotal,
                    paidAmount = newPaid,
                    amount = newRemaining,
                    isSettled = newTotal > 0.0 && newRemaining <= 0.001
                )
            }
            !oldIsAddition && !newIsAddition -> {
                val newPaid = (existing.paidAmount + delta).coerceIn(0.0, baseTotal)
                val newRemaining = (baseTotal - newPaid).coerceAtLeast(0.0)
                existing.copy(
                    totalAmount = baseTotal,
                    paidAmount = newPaid,
                    amount = newRemaining,
                    isSettled = baseTotal > 0.0 && newRemaining <= 0.001
                )
            }
            oldIsAddition && !newIsAddition -> {
                val newTotal = (baseTotal - oldTx.amount).coerceAtLeast(0.0)
                val newPaid = (existing.paidAmount + newTx.amount).coerceIn(0.0, newTotal)
                val newRemaining = (newTotal - newPaid).coerceAtLeast(0.0)
                existing.copy(
                    totalAmount = newTotal,
                    paidAmount = newPaid,
                    amount = newRemaining,
                    isSettled = newTotal > 0.0 && newRemaining <= 0.001
                )
            }
            else -> {
                val newTotal = (baseTotal + newTx.amount).coerceAtLeast(0.0)
                val newPaid = (existing.paidAmount - oldTx.amount).coerceIn(0.0, newTotal)
                val newRemaining = (newTotal - newPaid).coerceAtLeast(0.0)
                existing.copy(
                    totalAmount = newTotal,
                    paidAmount = newPaid,
                    amount = newRemaining,
                    isSettled = newTotal > 0.0 && newRemaining <= 0.001
                )
            }
        }
        val updated = if (isInitialTx) {
            updatedAmounts.copy(
                bindToWallet = newTx.accountId.isNotBlank(),
                accountId = newTx.accountId
            )
        } else {
            updatedAmounts
        }
        repository.updateDebt(updated)
        if (selectedDebt.value?.id == debtId) {
            selectedDebt.value = updated
        }
    }

    fun insertSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.insertGoal(goal)
        }
    }

    fun updateSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            val normalized = goal.copy(
                savedAmount = goal.savedAmount.coerceAtLeast(0.0),
                targetAmount = goal.targetAmount.coerceAtLeast(0.0),
                isCompleted = goal.targetAmount > 0.0 && goal.savedAmount >= goal.targetAmount
            )
            repository.updateGoal(normalized)
            if (selectedSavingsGoal.value?.id == normalized.id) {
                selectedSavingsGoal.value = normalized
            }
            val lang = settings.value?.language ?: AppLanguage.ENGLISH
            userNotificationMessage.value = AppStrings.t("goal_updated_toast", lang)
        }
    }

    fun deleteSavingsGoal(id: String) {
        viewModelScope.launch {
            repository.deleteGoal(id)
            val remainingContributions = _savingsGoalContributions.value.filterNot { it.goalId == id }
            _savingsGoalContributions.value = remainingContributions
            UserSettingsPreferences.saveSavingsGoalContributions(getApplication(), remainingContributions)
            if (selectedSavingsGoal.value?.id == id) {
                selectedSavingsGoal.value = null
            }
            val lang = settings.value?.language ?: AppLanguage.ENGLISH
            userNotificationMessage.value = AppStrings.t("goal_deleted_toast", lang)
        }
    }

    fun recordSavingsGoalEntry(
        goalId: String,
        amount: Double,
        isWithdrawal: Boolean = false,
        note: String = "",
        account: AccountEntity? = null
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            val existing = savingsGoals.value.firstOrNull { it.id == goalId }
                ?: selectedSavingsGoal.value?.takeIf { it.id == goalId }
                ?: return@launch
            val effectiveAmount = if (isWithdrawal) {
                amount.coerceAtMost(existing.savedAmount)
            } else {
                amount
            }
            if (effectiveAmount <= 0.0) return@launch

            val resolvedAccount = account?.let { acc ->
                accounts.value.firstOrNull { it.id == acc.id } ?: acc
            }
            val now = System.currentTimeMillis()
            val newSaved = if (isWithdrawal) {
                (existing.savedAmount - effectiveAmount).coerceAtLeast(0.0)
            } else {
                existing.savedAmount + effectiveAmount
            }
            val updated = existing.copy(
                savedAmount = newSaved,
                isCompleted = existing.targetAmount > 0.0 && newSaved >= existing.targetAmount
            )
            repository.updateGoal(updated)
            if (selectedSavingsGoal.value?.id == goalId) {
                selectedSavingsGoal.value = updated
            }

            val entry = SavingsGoalContribution(
                id = "sgc_${now}_${UUID.randomUUID().toString().take(6)}",
                goalId = goalId,
                amount = effectiveAmount,
                isWithdrawal = isWithdrawal,
                timestamp = now,
                note = note.trim(),
                walletId = resolvedAccount?.id ?: "",
                walletName = resolvedAccount?.name ?: ""
            )
            val updatedList = listOf(entry) + _savingsGoalContributions.value
            _savingsGoalContributions.value = updatedList
            UserSettingsPreferences.saveSavingsGoalContributions(getApplication(), updatedList)

            val lang = settings.value?.language ?: AppLanguage.ENGLISH
            if (resolvedAccount != null) {
                val actionLabel = AppStrings.t(
                    if (isWithdrawal) "savings_withdrawal" else "savings_deposit",
                    lang
                )
                val txTitle = if (existing.name.isNotBlank()) {
                    "${existing.name} • $actionLabel"
                } else {
                    actionLabel
                }
                val tx = TransactionEntity(
                    id = "tx_sg_${entry.id}",
                    type = if (isWithdrawal) TransactionType.INCOME else TransactionType.EXPENSE,
                    amount = effectiveAmount,
                    title = txTitle,
                    category = "Savings",
                    subcategory = if (isWithdrawal) "Savings Withdrawal" else "Savings Deposit",
                    accountId = resolvedAccount.id,
                    timestamp = now,
                    notes = note.trim(),
                    excludeFromBudgets = true,
                    createdAt = now,
                    updatedAt = now
                )
                // insertTransaction applies the wallet balance delta once without double-counting.
                repository.insertTransaction(tx)
                com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
            }

            userNotificationMessage.value = AppStrings.t(
                if (isWithdrawal) "savings_withdrawn_toast" else "savings_added_toast",
                lang
            )
        }
    }

    private suspend fun syncSavingsGoalAfterTransactionDeleted(deletedTx: TransactionEntity) {
        if (!deletedTx.id.startsWith("tx_sg_")) return
        val entryId = deletedTx.id.removePrefix("tx_sg_")
        val currentEntries = _savingsGoalContributions.value
        val entry = currentEntries.firstOrNull { it.id == entryId } ?: return

        val remainingEntries = currentEntries.filterNot { it.id == entryId }
        _savingsGoalContributions.value = remainingEntries
        UserSettingsPreferences.saveSavingsGoalContributions(getApplication(), remainingEntries)

        val goal = savingsGoals.value.firstOrNull { it.id == entry.goalId }
            ?: selectedSavingsGoal.value?.takeIf { it.id == entry.goalId }
            ?: return

        val deltaToReverse = if (entry.isWithdrawal) entry.amount else -entry.amount
        val newSaved = (goal.savedAmount + deltaToReverse).coerceAtLeast(0.0)
        val updatedGoal = goal.copy(
            savedAmount = newSaved,
            isCompleted = goal.targetAmount > 0.0 && newSaved >= goal.targetAmount
        )
        repository.updateGoal(updatedGoal)
        if (selectedSavingsGoal.value?.id == updatedGoal.id) {
            selectedSavingsGoal.value = updatedGoal
        }
    }

    private suspend fun syncSavingsGoalAfterTransactionUpdated(
        oldTx: TransactionEntity,
        newTx: TransactionEntity
    ) {
        if (!oldTx.id.startsWith("tx_sg_")) return
        val entryId = oldTx.id.removePrefix("tx_sg_")
        val currentEntries = _savingsGoalContributions.value
        val entry = currentEntries.firstOrNull { it.id == entryId } ?: return

        val newIsWithdrawal = newTx.type == TransactionType.INCOME || newTx.type == TransactionType.BORROW
        val oldSignedGoalDelta = if (entry.isWithdrawal) -entry.amount else entry.amount
        val newSignedGoalDelta = if (newIsWithdrawal) -newTx.amount else newTx.amount
        val goalDiff = newSignedGoalDelta - oldSignedGoalDelta

        val walletName = accounts.value.firstOrNull { it.id == newTx.accountId }?.name ?: entry.walletName
        val updatedEntry = entry.copy(
            amount = newTx.amount,
            isWithdrawal = newIsWithdrawal,
            timestamp = newTx.timestamp,
            note = newTx.notes.trim(),
            walletId = newTx.accountId,
            walletName = walletName
        )
        val updatedEntries = currentEntries.map { if (it.id == entryId) updatedEntry else it }
        _savingsGoalContributions.value = updatedEntries
        UserSettingsPreferences.saveSavingsGoalContributions(getApplication(), updatedEntries)

        if (goalDiff != 0.0) {
            val goal = savingsGoals.value.firstOrNull { it.id == entry.goalId }
                ?: selectedSavingsGoal.value?.takeIf { it.id == entry.goalId }
                ?: return
            val newSaved = (goal.savedAmount + goalDiff).coerceAtLeast(0.0)
            val updatedGoal = goal.copy(
                savedAmount = newSaved,
                isCompleted = goal.targetAmount > 0.0 && newSaved >= goal.targetAmount
            )
            repository.updateGoal(updatedGoal)
            if (selectedSavingsGoal.value?.id == updatedGoal.id) {
                selectedSavingsGoal.value = updatedGoal
            }
        }
    }

    private fun syncSavingsGoalWalletUpdated(txId: String, newAccount: AccountEntity) {
        if (!txId.startsWith("tx_sg_")) return
        val entryId = txId.removePrefix("tx_sg_")
        val currentEntries = _savingsGoalContributions.value
        if (currentEntries.none { it.id == entryId }) return
        val updatedEntries = currentEntries.map {
            if (it.id == entryId) it.copy(walletId = newAccount.id, walletName = newAccount.name) else it
        }
        _savingsGoalContributions.value = updatedEntries
        UserSettingsPreferences.saveSavingsGoalContributions(getApplication(), updatedEntries)
    }

    fun addSavingsContribution(goalId: String, amount: Double) {
        recordSavingsGoalEntry(goalId = goalId, amount = amount, isWithdrawal = false)
    }

    fun saveSavingsInstrument(item: SavingsInstrument) {
        val cleanItem = item.copy(
            title = item.title.trim(),
            providerName = item.providerName.trim(),
            accountNumberLast4 = item.accountNumberLast4.trim().take(6),
            notes = item.notes.trim(),
            installmentAmount = item.installmentAmount.coerceAtLeast(0.0),
            depositedAmount = item.depositedAmount.coerceAtLeast(0.0),
            totalAmount = item.totalAmount.coerceAtLeast(0.0),
            tenureMonths = item.tenureMonths.coerceAtLeast(0),
            interestRate = item.interestRate.coerceAtLeast(0.0)
        )
        val current = _savingsInstruments.value
        val updated = if (current.any { it.id == cleanItem.id }) {
            current.map { if (it.id == cleanItem.id) cleanItem else it }
        } else {
            listOf(cleanItem) + current
        }
        _savingsInstruments.value = updated
        UserSettingsPreferences.saveSavingsInstruments(getApplication(), updated)
        if (selectedSavingsInstrument.value?.id == cleanItem.id) {
            selectedSavingsInstrument.value = cleanItem
        }
        val lang = settings.value?.language ?: AppLanguage.ENGLISH
        userNotificationMessage.value = AppStrings.t("savings_item_saved_toast", lang)
    }

    fun deleteSavingsInstrument(id: String) {
        val remaining = _savingsInstruments.value.filterNot { it.id == id }
        _savingsInstruments.value = remaining
        UserSettingsPreferences.saveSavingsInstruments(getApplication(), remaining)

        val remainingEntries = _savingsInstrumentEntries.value.filterNot { it.instrumentId == id }
        _savingsInstrumentEntries.value = remainingEntries
        UserSettingsPreferences.saveSavingsInstrumentEntries(getApplication(), remainingEntries)

        if (selectedSavingsInstrument.value?.id == id) {
            selectedSavingsInstrument.value = null
        }
        val lang = settings.value?.language ?: AppLanguage.ENGLISH
        userNotificationMessage.value = AppStrings.t("savings_item_deleted_toast", lang)
    }

    private val inFlightDpsPayments = mutableSetOf<String>()

    private fun computeNextInstallmentDueDateMillis(
        currentNextDueMillis: Long?,
        linkedRuleDayOfMonth: Int?,
        paymentTimestamp: Long
    ): Long {
        val cal = Calendar.getInstance()
        val targetDay: Int
        if (currentNextDueMillis != null && currentNextDueMillis > 0L) {
            cal.timeInMillis = currentNextDueMillis
            targetDay = linkedRuleDayOfMonth?.coerceIn(1, 31) ?: cal.get(Calendar.DAY_OF_MONTH)
        } else {
            cal.timeInMillis = paymentTimestamp
            targetDay = linkedRuleDayOfMonth?.coerceIn(1, 31) ?: cal.get(Calendar.DAY_OF_MONTH)
        }
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, 1)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        cal.set(Calendar.DAY_OF_MONTH, targetDay.coerceIn(1, maxDay))
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun stepBackInstallmentDueDateMillis(
        currentNextDueMillis: Long?,
        linkedRuleDayOfMonth: Int?
    ): Long? {
        if (currentNextDueMillis == null || currentNextDueMillis <= 0L) return null
        val cal = Calendar.getInstance().apply { timeInMillis = currentNextDueMillis }
        val targetDay = linkedRuleDayOfMonth?.coerceIn(1, 31) ?: cal.get(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, -1)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        cal.set(Calendar.DAY_OF_MONTH, targetDay.coerceIn(1, maxDay))
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun buildDpsInstallmentTitle(
        baseName: String,
        instrumentType: SavingsInstrumentType,
        paidCount: Int,
        totalCount: Int,
        lang: AppLanguage
    ): String {
        val cleanBase = baseName.ifBlank { instrumentType.getDisplayName(lang) }
        if (instrumentType != SavingsInstrumentType.DPS) {
            val actionLabel = AppStrings.t("savings_deposit", lang)
            return "$cleanBase • $actionLabel"
        }
        val numStr = CurrencyFormatter.formatNumber(paidCount.coerceAtLeast(1), lang)
        val label = if (lang == AppLanguage.BANGLA) {
            if (totalCount > 0) {
                val totalStr = CurrencyFormatter.formatNumber(totalCount, lang)
                "ডিপিএস কিস্তি ($numStr/$totalStr)"
            } else {
                "ডিপিএস কিস্তি #$numStr"
            }
        } else {
            if (totalCount > 0) "DPS Installment ($paidCount/$totalCount)"
            else "DPS Installment #$paidCount"
        }
        return "$cleanBase • $label"
    }

    private fun buildRecurringTaggedNote(userNote: String, recurringRuleId: String?): String {
        val clean = userNote.trim()
        val ruleTag = recurringRuleId?.trim()?.takeIf { it.isNotEmpty() }?.let { "[rec:$it]" }
        return when {
            clean.isNotEmpty() && ruleTag != null -> "$clean $ruleTag"
            ruleTag != null -> ruleTag
            else -> clean
        }
    }

    fun recordSavingsInstrumentDeposit(
        instrumentId: String,
        amount: Double,
        note: String = "",
        account: AccountEntity? = null,
        paymentTimestamp: Long = System.currentTimeMillis()
    ) {
        if (amount <= 0.0 || !amount.isFinite()) return
        viewModelScope.launch {
            val lang = settings.value?.language ?: AppLanguage.ENGLISH
            val paid = performDpsInstrumentPayment(
                instrumentId = instrumentId,
                amount = amount,
                note = note,
                account = account,
                paymentTimestamp = paymentTimestamp,
                recurringRuleId = null
            )
            if (paid) {
                userNotificationMessage.value = AppStrings.t("savings_installment_recorded_toast", lang)
            }
        }
    }

    fun payDpsAccountInstallment(
        dpsAccountId: String,
        sourceAccountId: String?,
        amount: Double,
        note: String = "",
        paymentTimestamp: Long = System.currentTimeMillis()
    ) {
        if (amount <= 0.0 || !amount.isFinite()) return
        viewModelScope.launch {
            val lang = settings.value?.language ?: AppLanguage.ENGLISH
            val paid = performDpsAccountPayment(
                dpsAccountId = dpsAccountId,
                sourceAccountId = sourceAccountId,
                amount = amount,
                note = note,
                paymentTimestamp = paymentTimestamp,
                recurringRuleId = null
            )
            if (paid) {
                userNotificationMessage.value = AppStrings.t("savings_installment_recorded_toast", lang)
            }
        }
    }

    private suspend fun performDpsInstrumentPayment(
        instrumentId: String,
        amount: Double,
        note: String,
        account: AccountEntity?,
        paymentTimestamp: Long,
        recurringRuleId: String?,
        customTitleOverride: String? = null
    ): Boolean {
        if (amount <= 0.0 || !amount.isFinite()) return false
        val lockKey = "inst_$instrumentId"
        if (!inFlightDpsPayments.add(lockKey)) return false
        try {
            val existing = _savingsInstruments.value.firstOrNull { it.id == instrumentId }
                ?: selectedSavingsInstrument.value?.takeIf { it.id == instrumentId }
                ?: return false

            val linkedRule = recurringRuleId?.takeIf { it.isNotBlank() }?.let { rId ->
                _recurringRules.value.firstOrNull { it.id == rId }
            } ?: _recurringRules.value.firstOrNull { it.linkedDpsInstrumentId == instrumentId }

            linkedRule?.let { cancelPendingRecurringLogsForRule(it.id) }

            val resolvedAccount = account?.let { acc ->
                repository.getAccountById(acc.id) ?: accounts.value.firstOrNull { it.id == acc.id } ?: acc
            }

            val isDps = existing.instrumentType == SavingsInstrumentType.DPS
            val totalInst = existing.effectiveTotalInstallments()
            val currentPaid = existing.effectivePaidInstallments()
            val newPaid = if (isDps) {
                if (totalInst > 0) (currentPaid + 1).coerceAtMost(totalInst) else (currentPaid + 1)
            } else {
                existing.paidInstallments
            }
            val newNextDue = if (isDps) {
                computeNextInstallmentDueDateMillis(
                    currentNextDueMillis = existing.nextDueDateMillis,
                    linkedRuleDayOfMonth = linkedRule?.dayOfMonth,
                    paymentTimestamp = paymentTimestamp
                )
            } else {
                existing.nextDueDateMillis
            }

            val updatedItem = existing.copy(
                depositedAmount = (existing.depositedAmount + amount).coerceAtLeast(0.0),
                paidInstallments = newPaid,
                nextDueDateMillis = newNextDue
            )
            val updatedList = _savingsInstruments.value.map {
                if (it.id == instrumentId) updatedItem else it
            }
            _savingsInstruments.value = updatedList
            UserSettingsPreferences.saveSavingsInstruments(getApplication(), updatedList)
            if (selectedSavingsInstrument.value?.id == instrumentId) {
                selectedSavingsInstrument.value = updatedItem
            }

            val lang = settings.value?.language ?: AppLanguage.ENGLISH
            val baseName = existing.title.ifBlank { existing.providerName.ifBlank { existing.instrumentType.name } }
            val installmentTitle = customTitleOverride?.trim()?.takeIf { it.isNotEmpty() }
                ?: buildDpsInstallmentTitle(baseName, existing.instrumentType, newPaid, totalInst, lang)
            val entryDisplayNote = note.trim().ifBlank {
                if (isDps) {
                    if (lang == AppLanguage.BANGLA) {
                        val n = CurrencyFormatter.formatNumber(newPaid, lang)
                        "ডিপিএস কিস্তি #$n"
                    } else {
                        "DPS Installment #$newPaid"
                    }
                } else ""
            }

            val entry = SavingsInstrumentEntry(
                id = "sie_${paymentTimestamp}_${UUID.randomUUID().toString().take(6)}",
                instrumentId = instrumentId,
                amount = amount,
                timestamp = paymentTimestamp,
                note = entryDisplayNote,
                walletId = resolvedAccount?.id ?: "",
                walletName = resolvedAccount?.name ?: ""
            )
            val updatedEntries = listOf(entry) + _savingsInstrumentEntries.value
            _savingsInstrumentEntries.value = updatedEntries
            UserSettingsPreferences.saveSavingsInstrumentEntries(getApplication(), updatedEntries)

            if (resolvedAccount != null) {
                val txNotes = buildRecurringTaggedNote(note.trim(), linkedRule?.id)
                val tx = TransactionEntity(
                    id = "tx_sinst_${entry.id}",
                    type = TransactionType.TRANSFER,
                    amount = amount,
                    title = installmentTitle,
                    category = "Savings Transfer",
                    subcategory = if (isDps) "DPS Installment" else "${existing.instrumentType.name} Deposit",
                    accountId = resolvedAccount.id,
                    toAccountId = null,
                    payeeOrPayer = baseName,
                    timestamp = paymentTimestamp,
                    notes = txNotes,
                    isRecurring = linkedRule != null,
                    excludeFromBudgets = true,
                    createdAt = paymentTimestamp,
                    updatedAt = paymentTimestamp
                )
                repository.insertTransaction(tx)
                com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
            }
            return true
        } finally {
            inFlightDpsPayments.remove(lockKey)
        }
    }

    private suspend fun performDpsAccountPayment(
        dpsAccountId: String,
        sourceAccountId: String?,
        amount: Double,
        note: String,
        paymentTimestamp: Long,
        recurringRuleId: String?,
        customTitleOverride: String? = null
    ): Boolean {
        if (amount <= 0.0 || !amount.isFinite()) return false
        val lockKey = "acc_$dpsAccountId"
        if (!inFlightDpsPayments.add(lockKey)) return false
        try {
            val freshDpsAccount = repository.getAccountById(dpsAccountId)
                ?: accounts.value.firstOrNull { it.id == dpsAccountId }
                ?: return false

            val linkedRule = recurringRuleId?.takeIf { it.isNotBlank() }?.let { rId ->
                _recurringRules.value.firstOrNull { it.id == rId }
            } ?: _recurringRules.value.firstOrNull { it.linkedDpsAccountId == freshDpsAccount.id }

            linkedRule?.let { cancelPendingRecurringLogsForRule(it.id) }

            val sourceAccount = sourceAccountId
                ?.takeIf { it.isNotBlank() && it != freshDpsAccount.id }
                ?.let { id -> repository.getAccountById(id) ?: accounts.value.firstOrNull { it.id == id } }

            val totalInst = freshDpsAccount.savingsTotalInstallments()
            val currentPaid = freshDpsAccount.savingsPaidInstallments()
            val newPaid = if (totalInst > 0) (currentPaid + 1).coerceAtMost(totalInst) else (currentPaid + 1)
            val newNextDue = computeNextInstallmentDueDateMillis(
                currentNextDueMillis = freshDpsAccount.savingsNextDueDateMillis(),
                linkedRuleDayOfMonth = linkedRule?.dayOfMonth,
                paymentTimestamp = paymentTimestamp
            )

            // Update installment progress metadata BEFORE inserting the transfer transaction
            // so WalletRepository.insertTransaction atomically applies the balance changes without double-counting.
            val updatedDpsMetaAccount = freshDpsAccount.withUpdatedNoteFields(
                mapOf(
                    "PaidInstallments" to newPaid.toString(),
                    "NextDueDateMillis" to newNextDue.toString()
                )
            )
            repository.updateAccount(updatedDpsMetaAccount)

            val lang = settings.value?.language ?: AppLanguage.ENGLISH
            val baseName = freshDpsAccount.name.ifBlank { freshDpsAccount.institution.ifBlank { "DPS" } }
            val installmentTitle = customTitleOverride?.trim()?.takeIf { it.isNotEmpty() }
                ?: buildDpsInstallmentTitle(baseName, SavingsInstrumentType.DPS, newPaid, totalInst, lang)
            val txNotes = buildRecurringTaggedNote(note.trim(), linkedRule?.id)
            val txId = "tx_dpsacc_${freshDpsAccount.id}_${paymentTimestamp}_${UUID.randomUUID().toString().take(6)}"

            val tx = if (sourceAccount != null) {
                TransactionEntity(
                    id = txId,
                    type = TransactionType.TRANSFER,
                    amount = amount,
                    title = installmentTitle,
                    category = "Savings Transfer",
                    subcategory = "DPS Installment",
                    accountId = sourceAccount.id,
                    toAccountId = freshDpsAccount.id,
                    payeeOrPayer = baseName,
                    timestamp = paymentTimestamp,
                    notes = txNotes,
                    isRecurring = linkedRule != null,
                    excludeFromBudgets = true,
                    createdAt = paymentTimestamp,
                    updatedAt = paymentTimestamp
                )
            } else {
                TransactionEntity(
                    id = txId,
                    type = TransactionType.INCOME,
                    amount = amount,
                    title = installmentTitle,
                    category = "Savings Transfer",
                    subcategory = "DPS Installment",
                    accountId = freshDpsAccount.id,
                    toAccountId = null,
                    payeeOrPayer = baseName,
                    timestamp = paymentTimestamp,
                    notes = txNotes,
                    isRecurring = linkedRule != null,
                    excludeFromBudgets = true,
                    createdAt = paymentTimestamp,
                    updatedAt = paymentTimestamp
                )
            }

            repository.insertTransaction(tx)
            com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
            return true
        } finally {
            inFlightDpsPayments.remove(lockKey)
        }
    }

    private suspend fun syncDpsAccountAfterTransactionDeleted(deletedTx: TransactionEntity) {
        if (!deletedTx.id.startsWith("tx_dpsacc_")) return
        val targetDpsAccountId = when {
            !deletedTx.toAccountId.isNullOrBlank() -> deletedTx.toAccountId
            else -> deletedTx.accountId
        }
        val freshDps = repository.getAccountById(targetDpsAccountId) ?: return
        if (freshDps.savingsKind() != SavingsAccountKind.DPS) return

        val linkedRule = _recurringRules.value.firstOrNull { it.linkedDpsAccountId == freshDps.id }
        val currentPaid = freshDps.savingsPaidInstallments()
        val revertedPaid = (currentPaid - 1).coerceAtLeast(0)
        val revertedNextDue = stepBackInstallmentDueDateMillis(
            currentNextDueMillis = freshDps.savingsNextDueDateMillis(),
            linkedRuleDayOfMonth = linkedRule?.dayOfMonth
        )
        val updates = mutableMapOf("PaidInstallments" to revertedPaid.toString())
        if (revertedNextDue != null) {
            updates["NextDueDateMillis"] = revertedNextDue.toString()
        }
        repository.updateAccount(freshDps.withUpdatedNoteFields(updates))
    }

    private fun syncSavingsInstrumentAfterTransactionDeleted(deletedTx: TransactionEntity) {
        if (!deletedTx.id.startsWith("tx_sinst_")) return
        val entryId = deletedTx.id.removePrefix("tx_sinst_")
        val currentEntries = _savingsInstrumentEntries.value
        val entry = currentEntries.firstOrNull { it.id == entryId } ?: return

        val remainingEntries = currentEntries.filterNot { it.id == entryId }
        _savingsInstrumentEntries.value = remainingEntries
        UserSettingsPreferences.saveSavingsInstrumentEntries(getApplication(), remainingEntries)

        val item = _savingsInstruments.value.firstOrNull { it.id == entry.instrumentId } ?: return
        val isDps = item.instrumentType == SavingsInstrumentType.DPS
        val linkedRule = if (isDps) {
            _recurringRules.value.firstOrNull { it.linkedDpsInstrumentId == item.id }
        } else null
        val revertedPaid = if (isDps) {
            (item.effectivePaidInstallments() - 1).coerceAtLeast(0)
        } else {
            item.paidInstallments
        }
        val revertedNextDue = if (isDps) {
            stepBackInstallmentDueDateMillis(item.nextDueDateMillis, linkedRule?.dayOfMonth)
        } else {
            item.nextDueDateMillis
        }
        val updatedItem = item.copy(
            depositedAmount = (item.depositedAmount - entry.amount).coerceAtLeast(0.0),
            paidInstallments = revertedPaid,
            nextDueDateMillis = revertedNextDue
        )
        val updatedList = _savingsInstruments.value.map {
            if (it.id == item.id) updatedItem else it
        }
        _savingsInstruments.value = updatedList
        UserSettingsPreferences.saveSavingsInstruments(getApplication(), updatedList)
        if (selectedSavingsInstrument.value?.id == item.id) {
            selectedSavingsInstrument.value = updatedItem
        }
    }

    private fun syncSavingsInstrumentAfterTransactionUpdated(
        oldTx: TransactionEntity,
        newTx: TransactionEntity
    ) {
        if (!oldTx.id.startsWith("tx_sinst_")) return
        val entryId = oldTx.id.removePrefix("tx_sinst_")
        val currentEntries = _savingsInstrumentEntries.value
        val entry = currentEntries.firstOrNull { it.id == entryId } ?: return
        val diff = newTx.amount - entry.amount
        val walletName = accounts.value.firstOrNull { it.id == newTx.accountId }?.name ?: entry.walletName
        val updatedEntry = entry.copy(
            amount = newTx.amount,
            timestamp = newTx.timestamp,
            note = newTx.notes.trim(),
            walletId = newTx.accountId,
            walletName = walletName
        )
        val updatedEntries = currentEntries.map { if (it.id == entryId) updatedEntry else it }
        _savingsInstrumentEntries.value = updatedEntries
        UserSettingsPreferences.saveSavingsInstrumentEntries(getApplication(), updatedEntries)

        if (diff != 0.0) {
            val item = _savingsInstruments.value.firstOrNull { it.id == entry.instrumentId } ?: return
            val updatedItem = item.copy(
                depositedAmount = (item.depositedAmount + diff).coerceAtLeast(0.0)
            )
            val updatedList = _savingsInstruments.value.map {
                if (it.id == item.id) updatedItem else it
            }
            _savingsInstruments.value = updatedList
            UserSettingsPreferences.saveSavingsInstruments(getApplication(), updatedList)
            if (selectedSavingsInstrument.value?.id == item.id) {
                selectedSavingsInstrument.value = updatedItem
            }
        }
    }

    private fun syncSavingsInstrumentWalletUpdated(txId: String, newAccount: AccountEntity) {
        if (!txId.startsWith("tx_sinst_")) return
        val entryId = txId.removePrefix("tx_sinst_")
        val currentEntries = _savingsInstrumentEntries.value
        if (currentEntries.none { it.id == entryId }) return
        val updatedEntries = currentEntries.map {
            if (it.id == entryId) it.copy(walletId = newAccount.id, walletName = newAccount.name) else it
        }
        _savingsInstrumentEntries.value = updatedEntries
        UserSettingsPreferences.saveSavingsInstrumentEntries(getApplication(), updatedEntries)
    }

    fun prepareBackupPreview(jsonString: String, fileName: String = "backup.json", fileSizeBytes: Long = 0L) {
        viewModelScope.launch {
            val preview = backupManager.previewBackup(jsonString, fileName, fileSizeBytes)
            backupPreviewState.value = preview
            backupJsonStringPending.value = jsonString
            backupFileNamePending.value = fileName
            restoreUiState.value = if (preview.isValid) {
                RestoreUiState.Step1Preview(preview = preview, selectedMode = RestoreMode.REPLACE_ALL)
            } else {
                val diag = preview.diagnosticError ?: BackupDiagnosticError(
                    errorCode = BackupErrorCode.ERR_INVALID_JSON,
                    failedStage = RestoreStage.VALIDATING_STRUCTURE,
                    technicalDetails = preview.errorMessage ?: "Invalid backup file."
                )
                RestoreUiState.Step4Error(
                    error = diag,
                    fileName = fileName
                )
            }
        }
    }

    fun selectRestoreMode(mode: RestoreMode) {
        val current = restoreUiState.value
        if (current is RestoreUiState.Step1Preview) {
            restoreUiState.value = current.copy(selectedMode = mode)
        }
    }

    fun proceedToRestoreConfirmation() {
        val current = restoreUiState.value
        if (current is RestoreUiState.Step1Preview) {
            restoreUiState.value = RestoreUiState.Step2Confirm(
                preview = current.preview,
                mode = current.selectedMode
            )
        }
    }

    fun backToRestorePreview() {
        val current = restoreUiState.value
        if (current is RestoreUiState.Step2Confirm) {
            restoreUiState.value = RestoreUiState.Step1Preview(
                preview = current.preview,
                selectedMode = current.mode
            )
        }
    }

    fun executeRestore(replaceAll: Boolean) {
        executeRestoreWithMode(if (replaceAll) RestoreMode.REPLACE_ALL else RestoreMode.MERGE)
    }

    fun executeRestoreWithMode(mode: RestoreMode) {
        val json = backupJsonStringPending.value ?: return
        val fileName = backupFileNamePending.value ?: "backup.json"
        viewModelScope.launch {
            restoreUiState.value = RestoreUiState.Step3Restoring(
                progress = RestoreProgress(
                    stage = RestoreStage.READING_FILE,
                    percentage = 5,
                    isIndeterminate = false,
                    statusDetail = "Starting restore..."
                ),
                mode = mode
            )
            val res = backupManager.restoreWithDetailedSummary(
                jsonString = json,
                replaceAll = mode == RestoreMode.REPLACE_ALL,
                categorySortTypes = _categorySortTypes.value
            ) { progress ->
                restoreUiState.value = RestoreUiState.Step3Restoring(
                    progress = progress,
                    mode = mode
                )
            }
            if (res.isSuccess) {
                applyRestoredCategorySortTypes(json)
                refreshRestoredPreferences(json, replaceAll = mode == RestoreMode.REPLACE_ALL)
                refreshAllApplicationStates()
                com.example.widget.FinanceWidgetUpdater.refreshAll(getApplication())
                restoreUiState.value = RestoreUiState.Step4Success(res.getOrThrow())
            } else {
                val ex = res.exceptionOrNull()
                val diag = (ex as? BackupRestoreException)?.diagnostic ?: BackupDiagnosticError(
                    errorCode = BackupErrorCode.ERR_UNEXPECTED,
                    failedStage = RestoreStage.SAVING_TO_DATABASE,
                    technicalDetails = ex?.localizedMessage ?: "Restore failed."
                )
                restoreUiState.value = RestoreUiState.Step4Error(
                    error = diag,
                    fileName = fileName
                )
            }
        }
    }

    fun reportBackupReadError(fileName: String, details: String) {
        val diag = BackupDiagnosticError(
            errorCode = BackupErrorCode.ERR_STORAGE_READ,
            failedStage = RestoreStage.READING_FILE,
            technicalDetails = details
        )
        restoreUiState.value = RestoreUiState.Step4Error(
            error = diag,
            fileName = fileName
        )
    }

    fun completeRestoreAndGoToDashboard() {
        cancelRestore()
        setTab(MainTab.HOME)
    }

    fun cancelRestore() {
        restoreUiState.value = RestoreUiState.Idle
        backupPreviewState.value = null
        backupJsonStringPending.value = null
        backupFileNamePending.value = null
    }

    fun refreshAllApplicationStates() {
        _optimisticAccounts.value = emptyList()
        dashboardRefreshTrigger.value = System.currentTimeMillis()
    }

    fun resetToSampleData() {
        viewModelScope.launch {
            repository.resetToSampleData()
            refreshAllApplicationStates()
        }
    }

    fun eraseAllData(preserveCloud: Boolean = true) {
        viewModelScope.launch {
            autoSyncPushJob?.cancel()
            suppressAutoPushUntilMillis = System.currentTimeMillis() + 6000L
            repository.eraseAllData()
            _savingsGoalContributions.value = emptyList()
            UserSettingsPreferences.saveSavingsGoalContributions(getApplication(), emptyList())
            _savingsInstruments.value = emptyList()
            UserSettingsPreferences.saveSavingsInstruments(getApplication(), emptyList())
            _savingsInstrumentEntries.value = emptyList()
            UserSettingsPreferences.saveSavingsInstrumentEntries(getApplication(), emptyList())
            if (!preserveCloud) {
                firestoreRepository.deleteCloudAllData()
                clearCachedCloudBackupUiState(preserveAppliedMarkers = false)
            }
            refreshAllApplicationStates()
        }
    }

    fun getSampleJsonTemplate(): String {
        return SampleDataGenerator.generateSampleJsonTemplate()
    }

    fun openBackupRestoreScreen() {
        openSubScreen(SubScreen.BACKUP_RESTORE)
        if (currentUser.value != null) {
            refreshCloudBackupMetadata()
        }
    }

    fun clearNotificationMessage() {
        userNotificationMessage.value = null
    }

    fun clearUndoableSnackbarAction() {
        undoableSnackbarAction.value = null
    }

    fun calculateNetWorth(
        accountsList: List<AccountEntity> = accounts.value,
        debtsList: List<DebtEntity> = debts.value,
        savingsList: List<SavingsInstrument> = savingsInstruments.value
    ): NetWorthSummary {
        val activeAccounts = accountsList.filter { !it.isHidden && it.includeInTotal }
        val savingsAssets = savingsList.filter { it.includeInTotal && it.depositedAmount > 0.0 }
            .sumOf { it.depositedAmount }
        val assets = activeAccounts.filter { it.type != AccountType.CREDIT_CARD && it.balance > 0.0 }
            .sumOf { it.balance } +
            activeAccounts.filter { it.type == AccountType.CREDIT_CARD }
                .sumOf { com.example.data.repository.CardLedgerHelper.computeCreditCardSurplus(it.balance) } +
            savingsAssets +
            debtsList.filter { it.type == DebtType.LENT && !it.isSettled && it.includeInBalance }
                .sumOf { calculateDebtRemaining(it) }

        val liabilities = activeAccounts.filter { it.type == AccountType.CREDIT_CARD || it.balance < 0.0 }
            .sumOf { com.example.data.repository.CardLedgerHelper.computeCreditCardOutstanding(it.balance) } +
            debtsList.filter { it.type == DebtType.BORROWED && !it.isSettled && it.includeInBalance }
                .sumOf { calculateDebtRemaining(it) }

        return NetWorthSummary(
            netWorth = assets - liabilities,
            totalAssets = assets,
            totalLiabilities = liabilities
        )
    }

    fun getCategorySpending(
        monthYearPrefix: String = SimpleDateFormat("yyyy-MM", Locale.ENGLISH).format(Date())
    ): Map<String, Double> {
        val fmt = SimpleDateFormat("yyyy-MM", Locale.ENGLISH)
        return transactions.value
            .filter { it.type == TransactionType.EXPENSE && fmt.format(Date(it.timestamp)) == monthYearPrefix }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
    }

    fun checkForUpdatesOnLaunch(forceRemoteCheck: Boolean = true) {
        val appContext = getApplication<Application>()
        val isBangla = settings.value?.language == AppLanguage.BANGLA

        if (updateAutoCheckJob?.isActive == true) return
        if (updateState.value is UpdateState.Downloading ||
            updateState.value is UpdateState.ReadyToInstall ||
            updateState.value is UpdateState.Checking
        ) {
            return
        }

        updateAutoCheckJob = viewModelScope.launch {
            try {
                val installedVersion = GitHubUpdateManager.getInstalledVersionName(appContext)
                val installedCode = GitHubUpdateManager.getInstalledVersionCode(appContext)

                // 1. Check if we already have a cached update that is newer than current app version
                val cached = UserSettingsPreferences.getCachedAvailableUpdate(appContext)
                if (cached != null) {
                    val isCachedNewer = GitHubUpdateManager.isNewerVersion(
                        remoteTag = cached.versionName.ifBlank { cached.tagName },
                        currentVersion = installedVersion,
                        currentVersionCode = installedCode
                    )
                    if (isCachedNewer) {
                        val isSkipped = UserSettingsPreferences.isVersionSkipped(appContext, cached.versionName)
                        val isSessionDismissed = sessionDismissedUpdateVersion != null &&
                            GitHubUpdateManager.normalizeVersionTag(sessionDismissedUpdateVersion!!) ==
                            GitHubUpdateManager.normalizeVersionTag(cached.versionName)
                        if (!isSkipped) {
                            updateManager.setAvailable(cached)
                            if (!isSessionDismissed) {
                                updatePermissionNotice.value = null
                                isUpdateDialogVisible.value = true
                                UserSettingsPreferences.setLastUpdatePopupTimestamp(
                                    context = appContext,
                                    timestampMillis = System.currentTimeMillis(),
                                    version = cached.versionName
                                )
                            }
                        }
                    } else {
                        // User already updated! Clean up stale cached release and update notification
                        UserSettingsPreferences.clearCachedAvailableUpdate(appContext)
                        UserSettingsPreferences.setLastNotifiedUpdateVersion(appContext, null)
                        val skipped = UserSettingsPreferences.getSkippedUpdateVersion(appContext)
                        if (skipped != null &&
                            !GitHubUpdateManager.isNewerVersion(
                                remoteTag = skipped,
                                currentVersion = installedVersion,
                                currentVersionCode = installedCode
                            )
                        ) {
                            UserSettingsPreferences.setSkippedUpdateVersion(appContext, null)
                        }
                        NotificationHelper.cancelUpdateNotification(appContext)
                    }
                }

                // 2. Always query GitHub Releases on launch (or when throttle permits on resume) so newly published releases appear immediately
                if (!forceRemoteCheck && !UserSettingsPreferences.shouldRunAutoUpdateCheck(appContext)) {
                    return@launch
                }

                // Run background fetch silently (emitCheckingState = false) so an already-open cached Available dialog doesn't flash to a spinner
                val result = updateManager.checkForUpdate(appContext, emitCheckingState = false)
                if (result is UpdateState.UpToDate || result is UpdateState.Available) {
                    val now = System.currentTimeMillis()
                    UserSettingsPreferences.setLastUpdateCheckTimestamp(appContext, now)
                    lastUpdateCheckTimestamp.value = now
                }

                if (result is UpdateState.Available) {
                    val releaseInfo = result.releaseInfo
                    UserSettingsPreferences.setCachedAvailableUpdate(appContext, releaseInfo.toJsonString())

                    val isSkipped = UserSettingsPreferences.isVersionSkipped(appContext, releaseInfo.versionName)
                    val isSessionDismissed = sessionDismissedUpdateVersion != null &&
                        GitHubUpdateManager.normalizeVersionTag(sessionDismissedUpdateVersion!!) ==
                        GitHubUpdateManager.normalizeVersionTag(releaseInfo.versionName)

                    if (!isSkipped) {
                        // Clear stale skipped version if a newer version was published
                        val oldSkipped = UserSettingsPreferences.getSkippedUpdateVersion(appContext)
                        if (oldSkipped != null &&
                            GitHubUpdateManager.isNewerVersion(releaseInfo.versionName, oldSkipped)
                        ) {
                            UserSettingsPreferences.setSkippedUpdateVersion(appContext, null)
                        }

                        // Post system notification once per new version
                        val lastNotified = UserSettingsPreferences.getLastNotifiedUpdateVersion(appContext)
                        if (lastNotified != releaseInfo.versionName) {
                            NotificationHelper.postUpdateAvailableNotification(
                                context = appContext,
                                releaseInfo = releaseInfo,
                                isBn = isBangla
                            )
                            UserSettingsPreferences.setLastNotifiedUpdateVersion(appContext, releaseInfo.versionName)
                        }

                        // Show in-app update popup automatically on launch unless user already tapped "Later" for this version in this session
                        if (!isSessionDismissed) {
                            updatePermissionNotice.value = null
                            isUpdateDialogVisible.value = true
                            UserSettingsPreferences.setLastUpdatePopupTimestamp(
                                context = appContext,
                                timestampMillis = System.currentTimeMillis(),
                                version = releaseInfo.versionName
                            )
                        }
                    } else {
                        isUpdateDialogVisible.value = false
                        updateManager.resetToIdle()
                    }
                } else if (result is UpdateState.UpToDate) {
                    UserSettingsPreferences.clearCachedAvailableUpdate(appContext)
                    UserSettingsPreferences.setLastNotifiedUpdateVersion(appContext, null)
                    NotificationHelper.cancelUpdateNotification(appContext)
                    isUpdateDialogVisible.value = false
                } else if (result is UpdateState.Error) {
                    // On silent auto-check failure, preserve cached Available state or reset to Idle so no unexpected error dialog pops up
                    val validCached = UserSettingsPreferences.getCachedAvailableUpdate(appContext)
                    if (validCached != null &&
                        GitHubUpdateManager.isNewerVersion(
                            remoteTag = validCached.versionName.ifBlank { validCached.tagName },
                            currentVersion = installedVersion,
                            currentVersionCode = installedCode
                        ) &&
                        !UserSettingsPreferences.isVersionSkipped(appContext, validCached.versionName)
                    ) {
                        updateManager.setAvailable(validCached)
                    } else if (!isUpdateDialogVisible.value) {
                        updateManager.resetToIdle()
                    }
                }
            } catch (_: Exception) {
                // Safeguard against network or parsing glitches on launch
            }
        }
    }

    fun checkForUpdatesManually() {
        val appContext = getApplication<Application>()
        if (updateState.value is UpdateState.Checking || updateState.value is UpdateState.Downloading) {
            isUpdateDialogVisible.value = true
            return
        }
        updateAutoCheckJob?.cancel()
        updateAutoCheckJob = null
        val isBangla = settings.value?.language == AppLanguage.BANGLA
        updatePermissionNotice.value = null

        viewModelScope.launch {
            try {
                val result = updateManager.checkForUpdate(appContext, emitCheckingState = true)
                if (result is UpdateState.UpToDate || result is UpdateState.Available) {
                    val now = System.currentTimeMillis()
                    UserSettingsPreferences.setLastUpdateCheckTimestamp(appContext, now)
                    lastUpdateCheckTimestamp.value = now
                }
                when (result) {
                    is UpdateState.Available -> {
                        val releaseInfo = result.releaseInfo
                        sessionDismissedUpdateVersion = null
                        UserSettingsPreferences.setCachedAvailableUpdate(appContext, releaseInfo.toJsonString())
                        val lastNotified = UserSettingsPreferences.getLastNotifiedUpdateVersion(appContext)
                        if (lastNotified != releaseInfo.versionName) {
                            NotificationHelper.postUpdateAvailableNotification(
                                context = appContext,
                                releaseInfo = releaseInfo,
                                isBn = isBangla
                            )
                            UserSettingsPreferences.setLastNotifiedUpdateVersion(appContext, releaseInfo.versionName)
                        }
                        UserSettingsPreferences.setLastUpdatePopupTimestamp(
                            context = appContext,
                            timestampMillis = System.currentTimeMillis(),
                            version = releaseInfo.versionName
                        )
                        isUpdateDialogVisible.value = true
                    }
                    is UpdateState.UpToDate -> {
                        UserSettingsPreferences.clearCachedAvailableUpdate(appContext)
                        UserSettingsPreferences.setLastNotifiedUpdateVersion(appContext, null)
                        NotificationHelper.cancelUpdateNotification(appContext)
                        isUpdateDialogVisible.value = false
                        val installedVer = GitHubUpdateManager.getInstalledVersionName(appContext)
                        userNotificationMessage.value = if (isBangla) {
                            "আপটুডেট • v$installedVer"
                        } else {
                            "Up to date • v$installedVer"
                        }
                    }
                    is UpdateState.Error -> {
                        if (isUpdateDialogVisible.value) {
                            // Keep UpdateDialog open so its built-in ErrorContent + Retry UI is shown
                            isUpdateDialogVisible.value = true
                        } else {
                            updateManager.resetToIdle()
                            val detail = result.message.takeIf { it.isNotBlank() }
                            userNotificationMessage.value = if (isBangla) {
                                if (detail != null) "আপডেট যাচাই করা যায়নি: $detail" else "আপডেট যাচাই করা যায়নি"
                            } else {
                                detail ?: "Couldn't check for updates"
                            }
                        }
                    }
                    else -> Unit
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (isUpdateDialogVisible.value) {
                    isUpdateDialogVisible.value = true
                } else {
                    updateManager.resetToIdle()
                    val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                    userNotificationMessage.value = if (isBangla) {
                        if (detail != null) "আপডেট যাচাই করা যায়নি: $detail" else "আপডেট যাচাই করা যায়নি"
                    } else {
                        detail ?: "Couldn't check for updates"
                    }
                }
            }
        }
    }

    fun showUpdateDialog() {
        val appContext = getApplication<Application>()
        val current = updateState.value
        if (current !is UpdateState.Available && current !is UpdateState.Downloading && current !is UpdateState.ReadyToInstall) {
            val cached = UserSettingsPreferences.getCachedAvailableUpdate(appContext)
            val installedVer = GitHubUpdateManager.getInstalledVersionName(appContext)
            val installedCode = GitHubUpdateManager.getInstalledVersionCode(appContext)
            if (cached != null &&
                GitHubUpdateManager.isNewerVersion(
                    remoteTag = cached.tagName.ifBlank { cached.versionName },
                    currentVersion = installedVer,
                    currentVersionCode = installedCode
                )
            ) {
                updateManager.setAvailable(cached)
            } else {
                isUpdateDialogVisible.value = true
                checkForUpdatesManually()
                return
            }
        }
        isUpdateDialogVisible.value = true
    }

    fun handleUpdatePushNotification(versionTag: String? = null) {
        val appContext = getApplication<Application>()
        val current = updateState.value
        if (current is UpdateState.Downloading || current is UpdateState.ReadyToInstall) {
            isUpdateDialogVisible.value = true
            return
        }

        sessionDismissedUpdateVersion = null
        val cleanTag = versionTag?.trim().orEmpty()
        if (cleanTag.isNotBlank()) {
            val skipped = UserSettingsPreferences.getSkippedUpdateVersion(appContext)
            val normalizedTag = GitHubUpdateManager.normalizeVersionTag(cleanTag)
            if (skipped == cleanTag || skipped == normalizedTag) {
                UserSettingsPreferences.setSkippedUpdateVersion(appContext, null)
            }
        }

        val installedVer = GitHubUpdateManager.getInstalledVersionName(appContext)
        val installedCode = GitHubUpdateManager.getInstalledVersionCode(appContext)

        if (current is UpdateState.Available &&
            current.releaseInfo.apkDownloadUrl.isNotBlank() &&
            GitHubUpdateManager.isNewerVersion(
                remoteTag = current.releaseInfo.tagName.ifBlank { current.releaseInfo.versionName },
                currentVersion = installedVer,
                currentVersionCode = installedCode
            ) &&
            (cleanTag.isBlank() || !GitHubUpdateManager.isNewerVersion(cleanTag, current.releaseInfo.tagName))
        ) {
            isUpdateDialogVisible.value = true
            return
        }

        val cached = UserSettingsPreferences.getCachedAvailableUpdate(appContext)
        if (cached != null &&
            cached.apkDownloadUrl.isNotBlank() &&
            GitHubUpdateManager.isNewerVersion(
                remoteTag = cached.tagName.ifBlank { cached.versionName },
                currentVersion = installedVer,
                currentVersionCode = installedCode
            ) &&
            (cleanTag.isBlank() || !GitHubUpdateManager.isNewerVersion(cleanTag, cached.tagName))
        ) {
            updateManager.setAvailable(cached)
            isUpdateDialogVisible.value = true
            return
        }

        if (cleanTag.isNotBlank()) {
            UserSettingsPreferences.clearCachedAvailableUpdate(appContext)
        }
        isUpdateDialogVisible.value = true
        checkForUpdatesManually()
    }

    fun startUpdateDownload(releaseInfo: GitHubReleaseInfo) {
        val appContext = getApplication<Application>()
        updatePermissionNotice.value = null
        updateDownloadJob?.cancel()
        isUpdateDialogVisible.value = true
        updateDownloadJob = viewModelScope.launch {
            updateManager.downloadApk(appContext, releaseInfo)
        }
    }

    fun cancelUpdateDownload(fallbackRelease: GitHubReleaseInfo? = null) {
        updateManager.cancelDownload(fallbackRelease)
        updateDownloadJob?.cancel()
        updateDownloadJob = null
    }

    fun installUpdate(apkFile: File, activityContext: Context? = null) {
        val targetContext = activityContext ?: getApplication<Application>()
        val isBangla = settings.value?.language == AppLanguage.BANGLA
        when (updateManager.installApk(targetContext, apkFile)) {
            InstallApkResult.NEEDS_UNKNOWN_SOURCES_PERMISSION -> {
                updatePermissionNotice.value = if (isBangla) {
                    "ইনস্টল করতে সেটিংস থেকে \"অজানা অ্যাপ ইনস্টল\" অনুমতি দিন এবং ফিরে এসে আবার \"এখনই ইনস্টল\" ট্যাপ করুন।"
                } else {
                    "Please allow \"Install unknown apps\" for Hishab Pati in Settings, then return and tap \"Install Now\"."
                }
            }
            InstallApkResult.LAUNCHED -> {
                updatePermissionNotice.value = null
            }
            else -> Unit
        }
    }

    fun clearUpdatePermissionNoticeIfGranted(context: Context) {
        if (updatePermissionNotice.value != null &&
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
            context.packageManager.canRequestPackageInstalls()
        ) {
            updatePermissionNotice.value = null
        }
    }

    fun skipUpdateVersion(version: String) {
        val appContext = getApplication<Application>()
        sessionDismissedUpdateVersion = version
        UserSettingsPreferences.setSkippedUpdateVersion(appContext, version)
        UserSettingsPreferences.setLastUpdatePopupTimestamp(
            context = appContext,
            timestampMillis = System.currentTimeMillis(),
            version = version
        )
        NotificationHelper.cancelUpdateNotification(appContext)
        updatePermissionNotice.value = null
        isUpdateDialogVisible.value = false
        updateManager.resetToIdle()
    }

    fun dismissUpdateDialog() {
        val appContext = getApplication<Application>()
        val activeVersion = when (val st = updateState.value) {
            is UpdateState.Available -> st.releaseInfo.versionName
            is UpdateState.Downloading -> st.releaseInfo?.versionName
            is UpdateState.ReadyToInstall -> st.releaseInfo?.versionName
            else -> null
        }
        if (!activeVersion.isNullOrBlank()) {
            sessionDismissedUpdateVersion = activeVersion
        }
        UserSettingsPreferences.setLastUpdatePopupTimestamp(
            context = appContext,
            timestampMillis = System.currentTimeMillis(),
            version = activeVersion
        )
        updatePermissionNotice.value = null
        isUpdateDialogVisible.value = false
        if (updateState.value is UpdateState.Error) {
            updateManager.resetToIdle()
        }
    }

    fun loadWhatsNewReleases(forceRefresh: Boolean = false) {
        val current = _whatsNewState.value
        val installedVersion = WhatsNewRepository.resolveEffectiveInstalledVersion(
            GitHubUpdateManager.getInstalledVersionName(getApplication())
        )
        val hasInstalledInState = current.releases.any {
            GitHubUpdateManager.normalizeVersionTag(it.version)
                .equals(installedVersion, ignoreCase = true)
        }
        val isCacheStale = !current.loadedForVersion.equals(installedVersion, ignoreCase = true) ||
            !hasInstalledInState
        if (current.isLoading && !forceRefresh) return
        if (!forceRefresh && !isCacheStale && current.hasLoadedRemote && current.source == ChangelogSource.GITHUB) {
            return
        }

        whatsNewLoadJob?.cancel()
        whatsNewLoadJob = viewModelScope.launch {
            _whatsNewState.update { state ->
                val baseReleases = if (forceRefresh || isCacheStale) {
                    LocalBundledChangelog.entries(installedVersion)
                } else {
                    state.releases
                }
                state.copy(
                    releases = baseReleases,
                    isLoading = true,
                    hasLoadedRemote = if (forceRefresh || isCacheStale) false else state.hasLoadedRemote,
                    loadedForVersion = installedVersion
                )
            }
            try {
                val (releases, source) = whatsNewRepository.loadHybridReleases(installedVersion)
                _whatsNewState.value = WhatsNewUiState(
                    releases = releases,
                    source = source,
                    isLoading = false,
                    hasLoadedRemote = true,
                    loadedForVersion = installedVersion
                )
            } catch (ce: CancellationException) {
                _whatsNewState.update { it.copy(isLoading = false) }
                throw ce
            } catch (_: Throwable) {
                _whatsNewState.update { state ->
                    val safeReleases = WhatsNewRepository.mergeWithLocalFallback(
                        remoteReleases = state.releases,
                        installedVersion = installedVersion
                    )
                    state.copy(
                        releases = safeReleases,
                        source = ChangelogSource.LOCAL_FALLBACK,
                        isLoading = false,
                        hasLoadedRemote = true,
                        loadedForVersion = installedVersion
                    )
                }
            }
        }
    }

    /**
     * Checks SharedPreferences on app launch to detect if the installed BuildConfig.VERSION_CODE
     * / BuildConfig.VERSION_NAME has not yet been seen.
     * - Immediately populates the bundled local entry for the current version so the popup appears
     *   reliably once Home is ready without network delay or racing the onboarding overlay.
     * - Refreshes GitHub release cache asynchronously in the background and upgrades the visible
     *   entry if a richer remote release note for this exact version is returned while open.
     */
    fun checkWhatsNewOnLaunch() {
        if (!hasEvaluatedLaunchWhatsNew.compareAndSet(false, true)) return
        val appContext = getApplication<Application>()
        val currentVersion = BuildConfig.VERSION_NAME
        val currentVersionCode = BuildConfig.VERSION_CODE
        val shouldShowPopup = UserSettingsPreferences.evaluateLaunchWhatsNewStatus(
            context = appContext,
            currentVersion = currentVersion,
            currentVersionCode = currentVersionCode
        )
        if (!shouldShowPopup) return

        // Show local bundled notes for this version immediately (no network stall or onboarding race)
        val localEntry = LocalBundledChangelog.findByVersion(currentVersion)
            ?.copy(isLatest = true, isCurrentInstalled = true, source = ChangelogSource.LOCAL_FALLBACK)
        val showedLocalImmediately = localEntry != null && localEntry.highlightsEn.isNotEmpty()
        if (showedLocalImmediately) {
            _launchWhatsNewRelease.value = localEntry
        }

        viewModelScope.launch {
            try {
                val (currentEntry, fullCache) = whatsNewRepository.loadCurrentVersionRelease(currentVersion)
                if (fullCache != null) {
                    val effectiveVersion = WhatsNewRepository.resolveEffectiveInstalledVersion(currentVersion)
                    val mergedReleases = WhatsNewRepository.mergeWithLocalFallback(
                        remoteReleases = fullCache.first,
                        installedVersion = effectiveVersion
                    )
                    _whatsNewState.value = WhatsNewUiState(
                        releases = mergedReleases,
                        source = fullCache.second,
                        isLoading = false,
                        hasLoadedRemote = true,
                        loadedForVersion = effectiveVersion
                    )
                }
                if (currentEntry != null && currentEntry.highlightsEn.isNotEmpty()) {
                    // Only show/update if we didn't already dismiss the locally shown dialog
                    if (!showedLocalImmediately || _launchWhatsNewRelease.value != null) {
                        _launchWhatsNewRelease.value = currentEntry
                    }
                } else if (!showedLocalImmediately) {
                    // Neither local nor remote has highlights for this version
                    UserSettingsPreferences.setLastSeenWhatsNewVersion(
                        appContext,
                        currentVersion,
                        currentVersionCode
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                if (!showedLocalImmediately) {
                    val fallbackEntry = LocalBundledChangelog.findByVersion(currentVersion)
                        ?.copy(isLatest = true, isCurrentInstalled = true)
                    if (fallbackEntry != null && fallbackEntry.highlightsEn.isNotEmpty()) {
                        _launchWhatsNewRelease.value = fallbackEntry
                    } else {
                        UserSettingsPreferences.setLastSeenWhatsNewVersion(
                            appContext,
                            currentVersion,
                            currentVersionCode
                        )
                    }
                }
            }
        }
    }

    fun dismissLaunchWhatsNewDialog() {
        val appContext = getApplication<Application>()
        UserSettingsPreferences.setLastSeenWhatsNewVersion(
            appContext,
            BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_CODE
        )
        _launchWhatsNewRelease.value = null
    }

    // -------------------------------------------------------------------------
    // Currency Converter (Live open.er-api.com + Offline Cache + Custom Rates)
    // -------------------------------------------------------------------------
    private val currencyRateRepository by lazy {
        CurrencyRateRepository(getApplication())
    }

    private val _currencyConverterState by lazy {
        MutableStateFlow(
            CurrencyConverterUiState(
                fromCode = "BDT",
                toCode = "USD",
                amountInput = "1000",
                ratesPerUsd = currencyRateRepository.loadCachedRatesPerUsd(),
                customOverrides = currencyRateRepository.loadCustomOverrides(),
                lastUpdatedMillis = currencyRateRepository.getLastUpdatedMillis(),
                isRefreshing = false,
                isOfflineFallback = false
            )
        )
    }

    val currencyConverterState: StateFlow<CurrencyConverterUiState>
        get() = _currencyConverterState.asStateFlow()

    private var currencyRefreshJob: Job? = null

    fun ensureCurrencyRatesFresh() {
        if (currencyRateRepository.shouldAutoRefresh() && !_currencyConverterState.value.isRefreshing) {
            refreshCurrencyRates(showToast = false)
        }
    }

    fun refreshCurrencyRates(showToast: Boolean = true) {
        if (currencyRefreshJob?.isActive == true) return
        currencyRefreshJob = viewModelScope.launch {
            _currencyConverterState.update { it.copy(isRefreshing = true) }
            val result = try {
                currencyRateRepository.fetchLiveRates()
            } catch (e: Exception) {
                RateFetchResult(false, currencyRateRepository.loadCachedRatesPerUsd(), currencyRateRepository.getLastUpdatedMillis())
            }
            _currencyConverterState.update { current ->
                current.copy(
                    ratesPerUsd = result.ratesPerUsd,
                    lastUpdatedMillis = result.lastUpdatedMillis,
                    isRefreshing = false,
                    isOfflineFallback = !result.isLiveSuccess
                )
            }
            if (showToast) {
                val lang = settings.value?.language ?: AppLanguage.ENGLISH
                val formatter = SimpleDateFormat("h:mm a, MMM d", Locale.US)
                val timeStr = try { formatter.format(Date(result.lastUpdatedMillis)) } catch (_: Exception) { "" }
                userNotificationMessage.value = if (result.isLiveSuccess) {
                    if (lang == AppLanguage.BANGLA) "বিনিময় হার সফলভাবে আপডেট করা হয়েছে ($timeStr)" else "Exchange rates updated successfully (Updated $timeStr)"
                } else {
                    if (lang == AppLanguage.BANGLA) "অফলাইন বা ক্যাশড হার ব্যবহার করা হচ্ছে ($timeStr)" else "Using offline or cached rates (Updated $timeStr)"
                }
            }
        }
    }

    fun setCurrencyAmount(rawInput: String) {
        val english = CurrencyFormatter.convertToEnglishDigits(rawInput)
        val filtered = buildString {
            var seenDot = false
            for (ch in english) {
                when {
                    ch in '0'..'9' -> append(ch)
                    ch == '.' && !seenDot -> {
                        seenDot = true
                        append(ch)
                    }
                }
            }
        }.take(14)
        _currencyConverterState.update { it.copy(amountInput = filtered) }
    }

    fun setFromCurrency(code: String) {
        _currencyConverterState.update { current ->
            if (code == current.toCode) {
                current.copy(fromCode = code, toCode = current.fromCode)
            } else {
                current.copy(fromCode = code)
            }
        }
    }

    fun setToCurrency(code: String) {
        _currencyConverterState.update { current ->
            if (code == current.fromCode) {
                current.copy(toCode = code, fromCode = current.toCode)
            } else {
                current.copy(toCode = code)
            }
        }
    }

    fun swapCurrencies() {
        _currencyConverterState.update { current ->
            current.copy(fromCode = current.toCode, toCode = current.fromCode)
        }
    }

    fun saveCustomExchangeRate(fromCode: String, toCode: String, rate: Double) {
        if (fromCode == toCode || rate <= 0.0) return
        val updated = currencyRateRepository.saveCustomOverride(fromCode, toCode, rate)
        _currencyConverterState.update { it.copy(customOverrides = updated) }
        val lang = settings.value?.language ?: AppLanguage.ENGLISH
        userNotificationMessage.value = AppStrings.t("custom_rate_saved", lang)
    }

    fun resetCustomExchangeRate(fromCode: String, toCode: String) {
        val updated = currencyRateRepository.clearCustomOverride(fromCode, toCode)
        _currencyConverterState.update { it.copy(customOverrides = updated) }
        val lang = settings.value?.language ?: AppLanguage.ENGLISH
        userNotificationMessage.value = AppStrings.t("reverted_to_live_rate", lang)
    }
}

package com.example.ui.screens.home

import androidx.compose.ui.zIndex
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.screens.accounts.CardNetworkLogo
import com.example.ui.screens.accounts.EmvChip
import com.example.ui.screens.accounts.MfsProviderLogo
import com.example.ui.screens.accounts.cardDesignOverride
import com.example.ui.screens.accounts.computeReconciledCreditCardBalances
import com.example.ui.screens.accounts.toCardVisualModel

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contactless
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.DragHandle
import com.example.ui.util.DragDropListState
import com.example.ui.util.rememberDragDropListState
import com.example.ui.util.reorderableDragHandle
import com.example.ui.util.SixDotDragHandle
import com.example.ui.util.dragDropItem
import com.example.ui.util.dragHandle
import com.example.ui.navigation.walletCardSharedBounds
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.foundation.border
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import com.example.ui.components.CompactSwitch
import com.example.ui.components.FlatEditorialIconBadge
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.data.backup.FinancialIntegrityValidator
import com.example.data.local.UserSettingsPreferences
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.DebtEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.DebtType
import com.example.data.model.TransactionType
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.example.ui.BalanceCardStyle
import com.example.ui.HomeCardStyle
import com.example.ui.HomeCustomization
import com.example.ui.MainTab
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.lazy.LazyListState
import com.example.ui.components.AnimatedAmountText
import com.example.ui.components.AppSpacing
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.CategoryIcon
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.HomeSpotlightTarget
import com.example.ui.components.LocalFrostedBackdropState
import com.example.ui.components.LocalHomeSpotlightRegistry
import com.example.ui.components.OdometerNumberText
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.SectionHeader
import com.example.ui.components.TranslucentCard
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.emptyStateIllustrationDrift
import com.example.ui.components.homeSpotlightTarget
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberMotionEnabled
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.components.rememberOneTimeAnimatedProgress
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.components.sheetSpringSettle
import com.example.ui.navigation.heroElementSharedBounds
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeColorOption
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.ui.theme.resolveThemeAwareAvatarColor
import com.example.ui.theme.semanticExpenseColor
import com.example.ui.theme.semanticIncomeColor
import com.example.ui.theme.semanticTransferColor
import com.example.ui.util.AppStrings
import com.example.ui.util.CurrencyFormatter
import com.example.ui.util.DateFormatter
import com.example.ui.navigation.rememberScreenLazyListState
import java.util.Calendar

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    listState: LazyListState = viewModel.rememberScreenLazyListState(tabOverride = MainTab.HOME)
) {
    val context = LocalContext.current
    val accounts by viewModel.accounts.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val debts by viewModel.debts.collectAsState()
    val savingsGoals by viewModel.savingsGoals.collectAsState()
    val savingsInstruments by viewModel.savingsInstruments.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val homeCustomization by viewModel.homeCustomization.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val currentTab by viewModel.currentTab.collectAsState()
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    val isHomeActive = currentTab == MainTab.HOME && currentSubScreen == SubScreen.NONE

    val widgetSettings by viewModel.widgetSettings.collectAsState()
    val isBalanceVisible = !widgetSettings.hideBalance
    val toggleBalanceVisibility: () -> Unit = {
        viewModel.setWidgetHideBalance(isBalanceVisible)
    }
    var isSpentTodayMode by remember { mutableStateOf(true) }

    val netWorth = remember(accounts, debts, savingsInstruments) {
        viewModel.calculateNetWorth(accounts, debts, savingsInstruments)
    }
    val creditCardBalances = remember(accounts, transactions) {
        computeReconciledCreditCardBalances(
            accounts = accounts,
            transactions = transactions
        )
    }
    val lang = settings?.language ?: com.example.data.model.AppLanguage.ENGLISH
    val isBangla = lang == com.example.data.model.AppLanguage.BANGLA
    val currencySymbol = settings?.currencySymbol ?: "৳"
    val activeThemeMode = settings?.themeMode ?: com.example.data.model.ThemeMode.AUTO
    val isDarkTheme = LocalIsDarkTheme.current ?: when (activeThemeMode) {
        com.example.data.model.ThemeMode.AUTO -> isSystemInDarkTheme()
        com.example.data.model.ThemeMode.LIGHT -> false
        com.example.data.model.ThemeMode.DARK -> true
    }

    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsState()
    val hasUnreadNotifications = unreadNotificationCount > 0

    val (refYear, refMonth) = remember(transactions, budgets, isHomeActive) {
        FinancialIntegrityValidator.resolveActiveYearMonth()
    }
    val (spentThisMonth, earnedThisMonth) = remember(transactions, refYear, refMonth) {
        var spent = 0.0
        var earned = 0.0
        transactions.forEach { tx ->
            if (FinancialIntegrityValidator.isInYearMonth(tx.timestamp, refYear, refMonth)) {
                if (FinancialIntegrityValidator.isEligibleExpense(tx)) {
                    spent += tx.amount
                } else if (FinancialIntegrityValidator.isEligibleIncome(tx)) {
                    earned += tx.amount
                }
            }
        }
        spent to earned
    }
    val spentToday = remember(transactions, isHomeActive) {
        val todayCal = FinancialIntegrityValidator.resolveActiveCalendar()
        val todayYear = todayCal.get(java.util.Calendar.YEAR)
        val todayMonth = todayCal.get(java.util.Calendar.MONTH)
        val todayDay = todayCal.get(java.util.Calendar.DAY_OF_MONTH)
        val txCal = java.util.Calendar.getInstance(todayCal.timeZone)
        var todayTotal = 0.0
        transactions.forEach { tx ->
            if (FinancialIntegrityValidator.isEligibleExpense(tx)) {
                txCal.timeInMillis = tx.timestamp
                if (txCal.get(java.util.Calendar.YEAR) == todayYear &&
                    txCal.get(java.util.Calendar.MONTH) == todayMonth &&
                    txCal.get(java.util.Calendar.DAY_OF_MONTH) == todayDay
                ) {
                    todayTotal += tx.amount
                }
            }
        }
        todayTotal
    }
    val recentTransactions = remember(transactions) {
        transactions.sortedByDescending { it.timestamp }.take(5)
    }
    val sortedSavingsGoals = remember(savingsGoals) {
        savingsGoals.sortedBy { it.isCompleted }
    }
    val visibleAccountCount = remember(accounts, savingsInstruments) {
        accounts.count { !it.isHidden } + savingsInstruments.size
    }
    val cycleHomeCardStyle: () -> Unit = {
        viewModel.updateHomeCustomization(
            homeCustomization.copy(cardStyle = homeCustomization.cardStyle.next())
        )
    }

    // Real camera capture launcher for receipts
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            viewModel.userNotificationMessage.value = if (isBangla) "রসিদের ছবি তোলা হয়েছে" else "Receipt photo captured"
            viewModel.newTransactionInitialType.value = TransactionType.EXPENSE
            viewModel.transactionToEdit.value = null
            viewModel.openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            takePictureLauncher.launch(null)
        } else {
            viewModel.userNotificationMessage.value = if (isBangla) "ক্যামেরা পারমিশন আবশ্যক" else "Camera permission is required"
        }
    }

    val progressPlayedMap = remember { HashMap<String, Boolean>() }
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 68.dp,
        extraTopGap = 6.dp,
        bottomNavClearance = 136.dp,
        isActive = isHomeActive
    )

    val currentUser by viewModel.currentUser.collectAsState()
    val user = currentUser
    val currentDisplayName = if (user != null) {
        val dName = user.displayName
        if (!dName.isNullOrBlank()) dName else (settings?.userName ?: "Google User")
    } else {
        val sName = settings?.userName
        if (!sName.isNullOrBlank()) sName else "Guest User"
    }
    val photoUrl = com.example.ui.components.resolveEffectiveProfilePhotoUrl(
        googlePhotoUrl = user?.photoUrl?.toString(),
        localPhotoUri = settings?.profilePhotoUri,
        avatarType = settings?.profileAvatarType,
        targetSizePx = 512
    )
    val symbol = if (settings?.profileAvatarType == "SYMBOL") settings?.profileAvatarSymbol else null
    val avatarColor = resolveThemeAwareAvatarColor(
        colorHex = settings?.profileAvatarColorHex,
        themePrimary = MaterialTheme.colorScheme.primary
    )

    val spotlightRegistry = LocalHomeSpotlightRegistry.current
    val spotlightDensity = LocalDensity.current
    LaunchedEffect(spotlightRegistry, homeCustomization, spotlightDensity) {
        val registry = spotlightRegistry ?: return@LaunchedEffect
        val scrollHeadroomPx = with(spotlightDensity) { 80.dp.roundToPx() }
        val topSafeMarginPx = with(spotlightDensity) { 24.dp.roundToPx() }
        val bottomSafeMarginPx = with(spotlightDensity) { 120.dp.roundToPx() }

        val activeSections = UserSettingsPreferences
            .normalizeHomeSectionOrder(homeCustomization.sectionOrder)
            .filter { key ->
                when (key) {
                    "budget" -> homeCustomization.showBudgetProgress
                    "bills" -> homeCustomization.showUpcomingBills
                    "recent_activity" -> homeCustomization.showRecentActivity
                    "savings" -> homeCustomization.showSavingsGoals
                    "financial_health" -> homeCustomization.showFinancialHealth
                    "smart_insights" -> homeCustomization.showSmartInsights
                    "top_spending" -> homeCustomization.showTopSpending
                    "spending_by_day" -> homeCustomization.showSpendingByDay
                    "spending_streak" -> homeCustomization.showSpendingStreak
                    "shortcuts" -> homeCustomization.showQuickShortcuts
                    else -> false
                }
            }

        snapshotFlow { registry.activeTarget }
            .distinctUntilChanged()
            .collectLatest { activeSpotlightTarget ->
                val targetSectionKey = when (activeSpotlightTarget) {
                    HomeSpotlightTarget.TOTAL_BALANCE,
                    HomeSpotlightTarget.ACCOUNTS -> "accounts"
                    HomeSpotlightTarget.BUDGET -> "budget"
                    HomeSpotlightTarget.UPCOMING_BILLS -> "bills"
                    HomeSpotlightTarget.VOICE_ENTRY,
                    HomeSpotlightTarget.SCAN_RECEIPT -> "shortcuts"
                    // Bottom navigation tabs stay pinned — never scroll Home list back to top
                    HomeSpotlightTarget.ACTIVITY_TAB,
                    HomeSpotlightTarget.PLAN_TAB,
                    HomeSpotlightTarget.INSIGHTS_TAB,
                    null -> null
                }

                if (targetSectionKey == "accounts") {
                    if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 16) {
                        registry.isScrollingToTarget = true
                        try {
                            runCatching {
                                listState.animateScrollToItem(index = 0, scrollOffset = 0)
                            }
                        } finally {
                            registry.isScrollingToTarget = false
                        }
                    }
                } else if (targetSectionKey != null) {
                    val sectionIdx = activeSections.indexOf(targetSectionKey)
                    if (sectionIdx >= 0) {
                        val targetLazyIndex = 1 + sectionIdx
                        val itemKey = when (targetSectionKey) {
                            "budget" -> "home_monthly_budget"
                            "bills" -> "home_upcoming_bills"
                            "shortcuts" -> "home_quick_shortcuts"
                            else -> ""
                        }
                        val layoutInfo = listState.layoutInfo
                        val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey }
                        val viewportStart = layoutInfo.viewportStartOffset
                        val viewportEnd = layoutInfo.viewportEndOffset
                        val isComfortablyVisible = visibleItem != null &&
                            visibleItem.offset >= (viewportStart + topSafeMarginPx) &&
                            (visibleItem.offset + visibleItem.size) <= (viewportEnd - bottomSafeMarginPx)
                        if (!isComfortablyVisible) {
                            registry.isScrollingToTarget = true
                            try {
                                runCatching {
                                    listState.animateScrollToItem(
                                        index = targetLazyIndex,
                                        scrollOffset = -scrollHeadroomPx
                                    )
                                }
                            } finally {
                                registry.isScrollingToTarget = false
                            }
                        }
                    }
                }
            }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val availableViewportHeight = maxHeight
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer,
                    isActive = isHomeActive
                )
                .testTag("home_lazy_column"),
            contentPadding = scrollLayout.contentPadding
        ) {
            // 1 & 2. Unified Top Compact Frosted Glass KPI Strip + Fluid Card View Mode Switcher
            item(key = "home_accounts_section", contentType = "accounts_hero") {
                val layoutSpring = remember {
                    spring<androidx.compose.ui.unit.IntSize>(
                        dampingRatio = 0.88f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                }
                val cardViewMode = homeCustomization.cardStyle

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(animationSpec = layoutSpring)
                ) {
                    AnimatedVisibility(
                        visible = cardViewMode != HomeCardStyle.BALANCE_CARD,
                        enter = fadeIn(animationSpec = tween(durationMillis = 260, delayMillis = 40)) +
                            expandVertically(
                                animationSpec = spring(
                                    dampingRatio = 0.88f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ),
                        exit = fadeOut(animationSpec = tween(durationMillis = 180)) +
                            shrinkVertically(
                                animationSpec = spring(
                                    dampingRatio = 0.88f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .homeSpotlightTarget(HomeSpotlightTarget.TOTAL_BALANCE)
                        ) {
                            HomeSummaryCardsSection(
                                totalBalance = netWorth.totalAssets,
                                spentToday = spentToday,
                                spentThisMonth = spentThisMonth,
                                isSpentTodayMode = isSpentTodayMode,
                                isBalanceVisible = isBalanceVisible,
                                currencySymbol = currencySymbol,
                                isBangla = isBangla,
                                isDarkTheme = isDarkTheme,
                                onToggleVisibility = toggleBalanceVisibility,
                                onToggleSpentMode = { isSpentTodayMode = !isSpentTodayMode }
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = cardViewMode,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(durationMillis = 260, delayMillis = 40)) +
                                scaleIn(
                                    initialScale = 0.96f,
                                    animationSpec = spring(
                                        dampingRatio = 0.86f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )) togetherWith
                                (fadeOut(animationSpec = tween(durationMillis = 180)) +
                                    scaleOut(
                                        targetScale = 0.97f,
                                        animationSpec = tween(durationMillis = 180)
                                    )) using SizeTransform(
                                clip = false,
                                sizeAnimationSpec = { _, _ -> layoutSpring }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (cardViewMode == HomeCardStyle.BALANCE_CARD) {
                                    Modifier
                                        .homeSpotlightTarget(HomeSpotlightTarget.TOTAL_BALANCE)
                                        .homeSpotlightTarget(HomeSpotlightTarget.ACCOUNTS)
                                } else {
                                    Modifier.homeSpotlightTarget(HomeSpotlightTarget.ACCOUNTS)
                                }
                            ),
                        label = "home_card_view_mode_transition"
                    ) { activeMode ->
                        when (activeMode) {
                            HomeCardStyle.STACK -> {
                                StackedAccountCards(
                                    accounts = accounts,
                                    defaultWalletId = extendedSettings.defaultWalletId,
                                    isBalanceVisible = isBalanceVisible,
                                    currencySymbol = currencySymbol,
                                    isBangla = isBangla,
                                    isHomeActive = isHomeActive,
                                    currentCardStyle = activeMode,
                                    showHeader = true,
                                    availableViewportHeight = availableViewportHeight,
                                    creditCardBalances = creditCardBalances,
                                    isDarkTheme = isDarkTheme,
                                    onSwitchViewMode = cycleHomeCardStyle,
                                    onAccountClick = { acc -> viewModel.openAccountDetail(acc.id) },
                                    onAllAccountsClick = { viewModel.openSubScreen(SubScreen.ACCOUNTS_MANAGEMENT) }
                                )
                            }
                            HomeCardStyle.CAROUSEL -> {
                                AccountCardsCarousel(
                                    accounts = accounts,
                                    isBalanceVisible = isBalanceVisible,
                                    currencySymbol = currencySymbol,
                                    language = lang,
                                    isBangla = isBangla,
                                    currentCardStyle = activeMode,
                                    showHeader = true,
                                    creditCardBalances = creditCardBalances,
                                    isDarkTheme = isDarkTheme,
                                    onSwitchViewMode = cycleHomeCardStyle,
                                    onAccountClick = { acc -> viewModel.openAccountDetail(acc.id) },
                                    onAllAccountsClick = { viewModel.openSubScreen(SubScreen.ACCOUNTS_MANAGEMENT) }
                                )
                            }
                            HomeCardStyle.BALANCE_CARD -> {
                                BalanceCardHero(
                                    totalBalance = netWorth.totalAssets,
                                    earnedThisMonth = earnedThisMonth,
                                    spentThisMonth = spentThisMonth,
                                    accountCount = visibleAccountCount,
                                    isBalanceVisible = isBalanceVisible,
                                    currencySymbol = currencySymbol,
                                    isBangla = isBangla,
                                    currentStyle = activeMode,
                                    onCardClick = { viewModel.openSubScreen(SubScreen.ACCOUNTS_MANAGEMENT) },
                                    onToggleVisibility = toggleBalanceVisibility,
                                    onSwitchViewMode = cycleHomeCardStyle
                                )
                            }
                        }
                    }
                }
            }

        // 4. Dynamic Sections in User-Customized Order
        val orderedSections = UserSettingsPreferences.normalizeHomeSectionOrder(homeCustomization.sectionOrder)
        for (sectionKey in orderedSections) {
            when (sectionKey) {
                "budget" -> {
                    if (homeCustomization.showBudgetProgress) {
                        item(key = "home_monthly_budget", contentType = "section_budget") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .homeSpotlightTarget(HomeSpotlightTarget.BUDGET)
                            ) {
                                MonthlyBudgetSection(
                                    budgets = budgets,
                                    transactions = transactions,
                                    categories = categories,
                                    currencySymbol = currencySymbol,
                                    billingCycleStartDay = extendedSettings.effectiveBillingCycleStartDay,
                                    billingCycleDurationDays = extendedSettings.effectiveBillingCycleDurationDays,
                                    billingCycleEndDay = extendedSettings.effectiveBillingCycleEndDay,
                                    isBalanceVisible = isBalanceVisible,
                                    isDarkTheme = isDarkTheme,
                                    progressPlayedMap = progressPlayedMap,
                                    onDetailsClick = { viewModel.openBudgetDashboard() }
                                )
                            }
                        }
                    }
                }
                "bills" -> {
                    if (homeCustomization.showUpcomingBills) {
                        item(key = "home_upcoming_bills", contentType = "section_bills") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .homeSpotlightTarget(HomeSpotlightTarget.UPCOMING_BILLS)
                            ) {
                                UpcomingBillsSection(
                                    debts = debts,
                                    accounts = accounts,
                                    creditCardBalances = creditCardBalances,
                                    currencySymbol = currencySymbol,
                                    isBalanceVisible = isBalanceVisible,
                                    isBangla = isBangla,
                                    isDarkTheme = isDarkTheme,
                                    onManageDebtsClick = { viewModel.openSubScreen(SubScreen.UPCOMING_BILLS) },
                                    onAccountClick = { accId -> viewModel.openAccountDetail(accId) },
                                    onAddDebtClick = { viewModel.openSubScreen(SubScreen.ADD_DEBT) }
                                )
                            }
                        }
                    }
                }
                "recent_activity" -> {
                    if (homeCustomization.showRecentActivity) {
                        item(key = "home_recent_activity", contentType = "section_recent_activity") {
                            RecentActivitySection(
                                transactions = recentTransactions,
                                categories = categories,
                                currencySymbol = currencySymbol,
                                isBalanceVisible = isBalanceVisible,
                                isBangla = isBangla,
                                isDarkTheme = isDarkTheme,
                                enableSubcategories = extendedSettings.enableSubcategories,
                                onSeeAllClick = { viewModel.setTab(MainTab.ACTIVITY) },
                                onTransactionClick = { tx ->
                                    viewModel.transactionToEdit.value = tx
                                    viewModel.openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
                                }
                            )
                        }
                    }
                }
                "savings" -> {
                    if (homeCustomization.showSavingsGoals) {
                        item(key = "home_savings_goals", contentType = "section_savings") {
                            HomeSavingsGoalsSection(
                                goals = sortedSavingsGoals,
                                currencySymbol = currencySymbol,
                                isBalanceVisible = isBalanceVisible,
                                isBangla = isBangla,
                                isDarkTheme = isDarkTheme,
                                progressPlayedMap = progressPlayedMap,
                                onSeeAllClick = { viewModel.openAllSavingsGoals() },
                                onAddGoalClick = { viewModel.openNewSavingsGoal() },
                                onGoalClick = { goal -> viewModel.openGoalDetails(goal) }
                            )
                        }
                    }
                }
                "financial_health" -> {
                    if (homeCustomization.showFinancialHealth) {
                        item(key = "home_financial_health", contentType = "section_health") {
                            FinancialHealthCard(
                                transactions = transactions,
                                budgets = budgets,
                                accounts = accounts,
                                debts = debts,
                                savingsGoals = savingsGoals,
                                isBangla = isBangla,
                                isDarkTheme = isDarkTheme,
                                onDetailsClick = { viewModel.openSubScreen(SubScreen.FINANCIAL_HEALTH) }
                            )
                        }
                    }
                }
                "smart_insights" -> {
                    if (homeCustomization.showSmartInsights) {
                        item(key = "home_smart_insight", contentType = "section_insight") {
                            SmartInsightBanner(
                                transactions = transactions,
                                budgets = budgets,
                                currencySymbol = currencySymbol,
                                isBalanceVisible = isBalanceVisible,
                                isBangla = isBangla,
                                isDarkTheme = isDarkTheme
                            )
                        }
                    }
                }
                "top_spending" -> {
                    if (homeCustomization.showTopSpending) {
                        item(key = "home_top_spending", contentType = "section_top_spending") {
                            TopSpendingSection(
                                transactions = transactions,
                                categories = categories,
                                currencySymbol = currencySymbol,
                                isBalanceVisible = isBalanceVisible,
                                isBangla = isBangla,
                                isDarkTheme = isDarkTheme,
                                onInsightsClick = { viewModel.setTab(MainTab.INSIGHTS) },
                                onCategoryClick = { categoryName ->
                                    viewModel.openFilteredReports(
                                        category = categoryName,
                                        filterType = com.example.ui.ActivityFilterType.EXPENSES
                                    )
                                }
                            )
                        }
                    }
                }
                "spending_by_day" -> {
                    if (homeCustomization.showSpendingByDay) {
                        item(key = "home_spending_by_day", contentType = "section_spending_by_day") {
                            SpendingByDaySection(
                                transactions = transactions,
                                currencySymbol = currencySymbol,
                                isBalanceVisible = isBalanceVisible,
                                startOfWeek = extendedSettings.startOfWeek,
                                isBangla = isBangla,
                                isDarkTheme = isDarkTheme,
                                onInsightsClick = { viewModel.setTab(MainTab.INSIGHTS) },
                                onDayReportClick = { dateRangePair, dateRangeLabel ->
                                    viewModel.openFilteredReports(
                                        category = null,
                                        dateRange = dateRangePair,
                                        dateRangeLabel = dateRangeLabel,
                                        filterType = com.example.ui.ActivityFilterType.EXPENSES
                                    )
                                }
                            )
                        }
                    }
                }
                "spending_streak" -> {
                    if (homeCustomization.showSpendingStreak) {
                        item(key = "home_spending_streak", contentType = "section_spending_streak") {
                            SpendingStreakSection(
                                transactions = transactions,
                                budgets = budgets,
                                currencySymbol = currencySymbol,
                                isBalanceVisible = isBalanceVisible,
                                isBangla = isBangla,
                                isDarkTheme = isDarkTheme,
                                onDetailsClick = { viewModel.openSubScreen(SubScreen.SPENDING_STREAK) }
                            )
                        }
                    }
                }
                "shortcuts" -> {
                    if (homeCustomization.showQuickShortcuts) {
                        item(key = "home_quick_shortcuts", contentType = "section_shortcuts") {
                            QuickShortcutsRow(
                                isBangla = isBangla,
                                isDarkTheme = isDarkTheme,
                                onTransferClick = {
                                    viewModel.newTransactionInitialType.value = TransactionType.TRANSFER
                                    viewModel.transactionToEdit.value = null
                                    viewModel.openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
                                },
                                onScanReceiptClick = {
                                    viewModel.newTransactionInitialType.value = TransactionType.EXPENSE
                                    viewModel.transactionToEdit.value = null
                                    viewModel.pendingStartReceiptScan.value = true
                                    viewModel.openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
                                },
                                onExpenseClick = {
                                    viewModel.newTransactionInitialType.value = TransactionType.EXPENSE
                                    viewModel.transactionToEdit.value = null
                                    viewModel.openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
                                },
                                onVoiceEntryClick = {
                                    viewModel.isVoiceDialogVisible.value = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }

        // Shared Fixed Liquid-Crystal Top Header (Profile, Greeting, Theme Toggle, Search, Notification)
        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "home_fixed_header"
        ) {
            HomeHeader(
                userName = currentDisplayName,
                themeMode = activeThemeMode,
                isDarkTheme = isDarkTheme,
                photoUrl = photoUrl,
                symbolName = symbol,
                backgroundColor = avatarColor,
                isBangla = isBangla,
                hasUnreadNotifications = hasUnreadNotifications,
                onAvatarClick = { viewModel.openSubScreen(SubScreen.SETTINGS) },
                onThemeToggle = { viewModel.toggleThemeModeQuick() },
                onSearchClick = { viewModel.setTab(MainTab.ACTIVITY) },
                onNotificationClick = { viewModel.openSubScreen(SubScreen.NOTIFICATIONS) }
            )
        }
    }
}

@Composable
private fun HomeHeader(
    userName: String,
    themeMode: com.example.data.model.ThemeMode = com.example.data.model.ThemeMode.AUTO,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    photoUrl: String? = null,
    symbolName: String? = null,
    backgroundColor: Color = MaterialTheme.colorScheme.primary,
    isBangla: Boolean = false,
    hasUnreadNotifications: Boolean = false,
    onAvatarClick: () -> Unit,
    onThemeToggle: () -> Unit,
    onSearchClick: () -> Unit,
    onNotificationClick: () -> Unit
) {
    val cal = Calendar.getInstance()
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val greeting = if (isBangla) {
        when {
            hour < 12 -> "শুভ সকাল,"
            hour < 17 -> "শুভ অপরাহ্ন,"
            else -> "শুভ সন্ধ্যা,"
        }
    } else {
        when {
            hour < 12 -> "Good Morning,"
            hour < 17 -> "Good Afternoon,"
            else -> "Good Evening,"
        }
    }

    val initials = userName.split(" ")
        .mapNotNull { it.firstOrNull()?.toString() }
        .take(2)
        .joinToString("")
        .ifEmpty { "U" }
        .uppercase()

    val headerActionBg = remember(isDarkTheme) {
        if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f)
    }
    val headerActionBorder = remember(isDarkTheme) {
        if (isDarkTheme) BorderStroke(1.dp, Color(0x33FFFFFF)) else BorderStroke(1.dp, Color(0x24FFFFFF))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarBadge(
            initials = initials,
            photoUrl = photoUrl,
            symbolName = symbolName,
            backgroundColor = backgroundColor,
            onClick = onAvatarClick
        )

        Spacer(modifier = Modifier.width(10.dp))

        val trimmedName = userName.trim()
        val nameFontSize = when {
            trimmedName.length > 26 -> 13.5.sp
            trimmedName.length > 18 -> 14.5.sp
            trimmedName.length > 13 -> 15.5.sp
            else -> 17.sp
        }
        val nameLineHeight = when {
            trimmedName.length > 26 -> 16.5.sp
            trimmedName.length > 18 -> 17.5.sp
            trimmedName.length > 13 -> 19.sp
            else -> 21.sp
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = bilingualFontFamily(greeting, OutfitFontFamily),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    lineHeight = 15.sp
                ),
                maxLines = 2
            )
            Text(
                text = userName,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = bilingualFontFamily(userName, OutfitFontFamily),
                    fontWeight = FontWeight.Bold,
                    fontSize = nameFontSize,
                    lineHeight = nameLineHeight,
                    color = MaterialTheme.colorScheme.onBackground
                ),
                softWrap = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        val isRoyalIndigo = LocalThemeColorOption.current.isRoyalIndigoSignature()
        val activeModeAccent = when (themeMode) {
            com.example.data.model.ThemeMode.LIGHT -> Color(0xFFF59E0B)
            com.example.data.model.ThemeMode.DARK -> if (isRoyalIndigo) Color(0xFF818CF8) else MaterialTheme.colorScheme.primary
            com.example.data.model.ThemeMode.AUTO -> MaterialTheme.colorScheme.primary
        }

        key(isDarkTheme, LocalThemeColorOption.current) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Direct 1-Tap 3-Mode Theme Cycle (Auto -> Light -> Dark -> Auto), synced with Settings -> Theme
                val activeModeLabel = when (themeMode) {
                    com.example.data.model.ThemeMode.AUTO -> if (isBangla) "অটো" else "Auto"
                    com.example.data.model.ThemeMode.LIGHT -> if (isBangla) "লাইট" else "Light"
                    com.example.data.model.ThemeMode.DARK -> if (isBangla) "ডার্ক" else "Dark"
                }
                Box(modifier = Modifier.size(40.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = headerActionBg,
                        border = BorderStroke(
                            width = 1.15.dp,
                            color = activeModeAccent.copy(alpha = if (isDarkTheme) 0.44f else 0.34f)
                        ),
                        shadowElevation = BentoCardDefaults.DefaultElevation,
                        onClick = onThemeToggle,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("home_theme_mode_button")
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = themeMode,
                                transitionSpec = {
                                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.78f, animationSpec = tween(180)))
                                        .togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.78f, animationSpec = tween(140)))
                                },
                                label = "home_theme_icon"
                            ) { mode ->
                                Icon(
                                    imageVector = when (mode) {
                                        com.example.data.model.ThemeMode.LIGHT -> Icons.Default.LightMode
                                        com.example.data.model.ThemeMode.DARK -> Icons.Default.DarkMode
                                        com.example.data.model.ThemeMode.AUTO -> Icons.Default.AutoAwesome
                                    },
                                    contentDescription = if (isBangla) "থিম: $activeModeLabel" else "Theme: $activeModeLabel",
                                    tint = when (mode) {
                                        com.example.data.model.ThemeMode.LIGHT -> Color(0xFFF59E0B)
                                        com.example.data.model.ThemeMode.DARK -> if (isRoyalIndigo) Color(0xFF818CF8) else MaterialTheme.colorScheme.primary
                                        com.example.data.model.ThemeMode.AUTO -> MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Crisp micro "A" badge when Auto mode is active so all 3 states are distinct at a glance
                    if (themeMode == com.example.data.model.ThemeMode.AUTO) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(activeModeAccent)
                                .border(1.2.dp, headerActionBg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "A",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 8.sp,
                                    lineHeight = 8.sp,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }

                // Search Button
                Surface(
                    shape = CircleShape,
                    color = headerActionBg,
                    border = headerActionBorder,
                    shadowElevation = BentoCardDefaults.DefaultElevation,
                    onClick = onSearchClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Notifications Button
                Surface(
                    shape = CircleShape,
                    color = headerActionBg,
                    border = headerActionBorder,
                    shadowElevation = BentoCardDefaults.DefaultElevation,
                    onClick = onNotificationClick,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("home_notification_btn")
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        // Red badge indicator for active alerts
                        if (hasUnreadNotifications) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 7.dp, end = 7.dp)
                                    .size(8.dp)
                                    .background(ExpenseRed, CircleShape)
                                    .testTag("home_notification_badge")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSummaryCardsSection(
    totalBalance: Double,
    spentToday: Double,
    spentThisMonth: Double,
    isSpentTodayMode: Boolean,
    isBalanceVisible: Boolean,
    currencySymbol: String,
    isBangla: Boolean = false,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    onToggleVisibility: () -> Unit = {},
    onToggleSpentMode: () -> Unit = {}
) {
    val language = if (isBangla) {
        com.example.data.model.AppLanguage.BANGLA
    } else {
        com.example.data.model.AppLanguage.ENGLISH
    }

    val activeSpentAmount = if (isSpentTodayMode) spentToday else spentThisMonth
    val activeSpentLabel = if (isSpentTodayMode) {
        AppStrings.t("spent_today_caps", language)
    } else {
        AppStrings.t("spent_this_month_caps", language)
    }

    val balanceAccent = semanticIncomeColor(isDarkTheme)
    val balanceSecondaryWave = if (isDarkTheme) Color(0xFF2DD4BF) else Color(0xFF14B8A6)
    val balanceTertiaryWave = if (isDarkTheme) Color(0xFF6EE7B7) else Color(0xFF34D399)

    val expenseAccent = semanticExpenseColor(isDarkTheme)
    val expenseSecondaryWave = if (isDarkTheme) Color(0xFFFB923C) else Color(0xFFF97316)
    val expenseTertiaryWave = if (isDarkTheme) Color(0xFFFB7185) else Color(0xFFFDA4AF)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                top = 4.dp,
                bottom = AppSpacing.headerToCardGap
            )
            .testTag("home_unified_kpi_card"),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.rowGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FrostedKpiGlassPill(
            label = AppStrings.t("total_balance_caps", language),
            amount = if (isBalanceVisible) CurrencyFormatter.format(totalBalance, currencySymbol, language = language) else "••••••••",
            numericAmount = if (isBalanceVisible) totalBalance else null,
            accentColor = balanceAccent,
            secondaryWaveColor = balanceSecondaryWave,
            tertiaryWaveColor = balanceTertiaryWave,
            isLeadingWave = false,
            badgeIcon = Icons.Rounded.AccountBalanceWallet,
            isDarkTheme = isDarkTheme,
            isBangla = isBangla,
            showInlineEyeIcon = true,
            isBalanceVisible = isBalanceVisible,
            onEyeClick = onToggleVisibility,
            onClick = onToggleVisibility,
            modifier = Modifier
                .weight(1f)
                .testTag("home_total_balance_card")
        )

        FrostedKpiGlassPill(
            label = activeSpentLabel,
            amount = if (isBalanceVisible) CurrencyFormatter.format(activeSpentAmount, currencySymbol, language = language) else "••••••••",
            numericAmount = if (isBalanceVisible) activeSpentAmount else null,
            accentColor = expenseAccent,
            secondaryWaveColor = expenseSecondaryWave,
            tertiaryWaveColor = expenseTertiaryWave,
            isLeadingWave = true,
            badgeIcon = Icons.Rounded.TrendingDown,
            isDarkTheme = isDarkTheme,
            isBangla = isBangla,
            onClick = onToggleSpentMode,
            modifier = Modifier
                .weight(1f)
                .testTag("home_spent_this_month_card")
        )
    }
}

private class HarmonicWaveRenderCache(
    private val isDarkTheme: Boolean,
    private val isLeadingWave: Boolean,
    private val accentColor: Color,
    private val secondaryWaveColor: Color,
    private val tertiaryWaveColor: Color
) {
    val fillPaths = Array(3) { Path() }
    val crestPaths = Array(3) { Path() }
    val brushes = arrayOfNulls<Brush>(3)
    private var cachedHeightPx = -1f

    private val rimTint: Color = if (isDarkTheme) {
        lerp(tertiaryWaveColor, Color.White, 0.35f)
    } else {
        lerp(Color.White, tertiaryWaveColor, 0.25f)
    }

    val rimColors: Array<Color?> = arrayOf(
        null,
        rimTint.copy(alpha = if (isDarkTheme) 0.22f else if (isLeadingWave) 0.48f else 0.46f),
        rimTint.copy(alpha = if (isDarkTheme) 0.28f else if (isLeadingWave) 0.60f else 0.58f)
    )

    fun ensureBrushes(h: Float) {
        if (cachedHeightPx == h) return
        cachedHeightPx = h
        if (isLeadingWave) {
            brushes[0] = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    tertiaryWaveColor.copy(alpha = if (isDarkTheme) 0.14f else 0.15f),
                    secondaryWaveColor.copy(alpha = 0.09f)
                ),
                startY = h * 0.54f,
                endY = h
            )
            brushes[1] = Brush.verticalGradient(
                colors = listOf(
                    secondaryWaveColor.copy(alpha = if (isDarkTheme) 0.20f else 0.19f),
                    accentColor.copy(alpha = 0.10f)
                ),
                startY = h * 0.64f,
                endY = h
            )
            brushes[2] = Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (isDarkTheme) 0.28f else 0.26f),
                    accentColor.copy(alpha = if (isDarkTheme) 0.16f else 0.14f)
                ),
                startY = h * 0.75f,
                endY = h
            )
        } else {
            brushes[0] = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    tertiaryWaveColor.copy(alpha = if (isDarkTheme) 0.15f else 0.16f),
                    secondaryWaveColor.copy(alpha = 0.09f)
                ),
                startY = h * 0.54f,
                endY = h
            )
            brushes[1] = Brush.verticalGradient(
                colors = listOf(
                    secondaryWaveColor.copy(alpha = if (isDarkTheme) 0.20f else 0.19f),
                    accentColor.copy(alpha = 0.10f)
                ),
                startY = h * 0.64f,
                endY = h
            )
            brushes[2] = Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (isDarkTheme) 0.29f else 0.27f),
                    accentColor.copy(alpha = if (isDarkTheme) 0.16f else 0.15f)
                ),
                startY = h * 0.75f,
                endY = h
            )
        }
    }
}

@Composable
private fun FrostedKpiGlassPill(
    label: String,
    amount: String,
    numericAmount: Double?,
    accentColor: Color,
    secondaryWaveColor: Color,
    tertiaryWaveColor: Color,
    isLeadingWave: Boolean,
    badgeIcon: ImageVector,
    isDarkTheme: Boolean,
    isBangla: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showInlineEyeIcon: Boolean = false,
    isBalanceVisible: Boolean = true,
    onEyeClick: (() -> Unit)? = null
) {
    val pillShape = RoundedCornerShape(20.dp)
    val motionEnabled = rememberMotionEnabled()

    val isRoyalIndigoTheme = LocalThemeColorOption.current.isRoyalIndigoSignature()
    val neutralBorderColor = remember(isDarkTheme) {
        if (isDarkTheme) {
            Color.White.copy(alpha = 0.08f)
        } else {
            Color(0xFF0F172A).copy(alpha = 0.055f)
        }
    }

    val surfaceColor = remember(isDarkTheme) {
        if (isDarkTheme) Color(0xFF22283B) else Color.White
    }

    val ringBorderColor = remember(isDarkTheme, accentColor) {
        accentColor.copy(alpha = if (isDarkTheme) 0.44f else 0.34f)
    }
    val ringFillColor = remember(isDarkTheme, accentColor) {
        accentColor.copy(alpha = if (isDarkTheme) 0.13f else 0.06f)
    }
    val badgeIconTint = remember(isDarkTheme, accentColor) {
        if (isDarkTheme) lerp(accentColor, Color.White, 0.20f) else accentColor
    }

    val labelColor = remember(isDarkTheme) {
        if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
    }

    val amountColor = remember(isDarkTheme) {
        if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    }

    // One-shot wave phase drift & ring settle when numeric value updates
    val waveDriftPhase = remember { Animatable(0f) }
    val ringPopScale = remember { Animatable(1f) }
    var lastNumericSeen by remember { mutableStateOf(numericAmount) }
    LaunchedEffect(numericAmount, motionEnabled) {
        if (!motionEnabled) {
            waveDriftPhase.snapTo(0f)
            ringPopScale.snapTo(1f)
            lastNumericSeen = numericAmount
            return@LaunchedEffect
        }
        val didChange = lastNumericSeen != null && numericAmount != null &&
            kotlin.math.abs(lastNumericSeen!! - numericAmount) > 0.009
        lastNumericSeen = numericAmount
        if (didChange) {
            waveDriftPhase.snapTo(0f)
            waveDriftPhase.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing)
            )
            ringPopScale.snapTo(1.12f)
            ringPopScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f)
            )
        }
    }
    // Per-card live harmonic wave phases (only skipped in Preview or explicit system reduced-motion)
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotionEnabled()
    val isInInspectionMode = LocalInspectionMode.current
    val shouldAnimateLiveWave = !isInInspectionMode && !reducedMotion
    val twoPi = (2.0 * Math.PI).toFloat()

    // Distinct timing profiles: Total Balance = calmer ocean swell; Spent Today = livelier ripple
    val cycleMs0 = if (isLeadingWave) 15800 else 11000
    val cycleMs1 = if (isLeadingWave) 13000 else 9100
    val cycleMs2 = if (isLeadingWave) 11200 else 8300

    val phase0State: androidx.compose.runtime.State<Float>?
    val phase1State: androidx.compose.runtime.State<Float>?
    val phase2State: androidx.compose.runtime.State<Float>?
    if (shouldAnimateLiveWave) {
        val infiniteTransition = rememberInfiniteTransition(
            label = if (isLeadingWave) "bento_ocean_swell_waves" else "bento_ripple_waves"
        )
        phase0State = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = twoPi,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = cycleMs0, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase_0"
        )
        phase1State = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = twoPi,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = cycleMs1, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase_1"
        )
        phase2State = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = twoPi,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = cycleMs2, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase_2"
        )
    } else {
        phase0State = null
        phase1State = null
        phase2State = null
    }

    // Pre-allocated zero-churn draw resources (reused every frame via Path.rewind())
    val waveCache = remember(isDarkTheme, isLeadingWave, accentColor, secondaryWaveColor, tertiaryWaveColor) {
        HarmonicWaveRenderCache(
            isDarkTheme = isDarkTheme,
            isLeadingWave = isLeadingWave,
            accentColor = accentColor,
            secondaryWaveColor = secondaryWaveColor,
            tertiaryWaveColor = tertiaryWaveColor
        )
    }
    val rimStroke = remember(density) {
        Stroke(
            width = with(density) { 0.95.dp.toPx() },
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    }

    key(isDarkTheme, LocalThemeColorOption.current) {
        Box(
            modifier = modifier
                .bentoCardDepth(
                    shape = pillShape,
                    isDarkTheme = isDarkTheme,
                    elevation = if (isDarkTheme) 3.dp else 4.2.dp,
                    accentColor = accentColor,
                    isRoyalIndigo = isRoyalIndigoTheme
                )
                .clip(pillShape)
                .background(surfaceColor, pillShape)
                .border(width = 0.85.dp, color = neutralBorderColor, shape = pillShape)
                .clickable(onClick = onClick)
        ) {
            // 3-layer seamless harmonic live waves (~34%–44% of card height, isolated on their own RenderNode)
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { clip = false }
            ) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                waveCache.ensureBrushes(h)

                val p0 = phase0State?.value ?: 0f
                val p1 = phase1State?.value ?: 0f
                val p2 = phase2State?.value ?: 0f
                val waveSwing = kotlin.math.sin((waveDriftPhase.value * Math.PI).toFloat())
                val pulsePx = waveSwing * h * 0.032f
                val segments = 20
                val dx = w / segments
                val handleDx = dx / 3f
                val tanScale = 1f / (3f * segments)

                fun drawHarmonicWave(
                    layerIndex: Int,
                    baseYFraction: Float,
                    primaryAmpFraction: Float,
                    primaryFreq: Float,
                    primaryPhaseOffset: Float,
                    secondaryAmpFraction: Float,
                    secondaryFreq: Float,
                    secondaryPhaseOffset: Float,
                    breathOffset: Float
                ) {
                    val fillBrush = waveCache.brushes[layerIndex] ?: return
                    val rimColor = waveCache.rimColors[layerIndex]
                    val fillPath = waveCache.fillPaths[layerIndex]
                    val crestPath = waveCache.crestPaths[layerIndex]
                    fillPath.rewind()
                    if (rimColor != null) crestPath.rewind()

                    val baseY = h * (baseYFraction + breathOffset)
                    val amp1 = h * primaryAmpFraction + pulsePx * 0.35f
                    val amp2 = h * secondaryAmpFraction + pulsePx * 0.14f
                    val k1 = twoPi * primaryFreq
                    val k2 = twoPi * secondaryFreq

                    var prevX = 0f
                    var prevY = baseY +
                        kotlin.math.sin(primaryPhaseOffset) * amp1 +
                        kotlin.math.sin(secondaryPhaseOffset) * amp2
                    var prevM = (
                        kotlin.math.cos(primaryPhaseOffset) * amp1 * k1 +
                            kotlin.math.cos(secondaryPhaseOffset) * amp2 * k2
                        ) * tanScale

                    fillPath.moveTo(prevX, prevY)
                    if (rimColor != null) crestPath.moveTo(prevX, prevY)

                    // Analytical Hermite cubic spline: exact slope continuity, zero flat clamping kinks
                    for (i in 1..segments) {
                        val t = i.toFloat() / segments
                        val x = i * dx
                        val a1 = t * k1 + primaryPhaseOffset
                        val a2 = t * k2 + secondaryPhaseOffset
                        val y = baseY +
                            kotlin.math.sin(a1) * amp1 +
                            kotlin.math.sin(a2) * amp2
                        val m = (
                            kotlin.math.cos(a1) * amp1 * k1 +
                                kotlin.math.cos(a2) * amp2 * k2
                            ) * tanScale

                        val c1x = prevX + handleDx
                        val c1y = prevY + prevM
                        val c2x = x - handleDx
                        val c2y = y - m

                        fillPath.cubicTo(c1x, c1y, c2x, c2y, x, y)
                        if (rimColor != null) crestPath.cubicTo(c1x, c1y, c2x, c2y, x, y)

                        prevX = x
                        prevY = y
                        prevM = m
                    }
                    fillPath.lineTo(w, h)
                    fillPath.lineTo(0f, h)
                    fillPath.close()

                    drawPath(path = fillPath, brush = fillBrush)
                    if (rimColor != null) {
                        drawPath(path = crestPath, color = rimColor, style = rimStroke)
                    }
                }

                if (isLeadingWave) {
                    // TOTAL BALANCE (Emerald/Green): Calm, slow rolling ocean swell
                    // Strictly integer phase multipliers (+/-1) guarantee exact 2*PI seamless looping
                    val b0 = if (phase0State != null) kotlin.math.sin(p0) * 0.012f else 0f
                    val b1 = if (phase1State != null) kotlin.math.cos(p1) * 0.011f else 0f
                    val b2 = if (phase2State != null) kotlin.math.sin(p2 + 1.0f) * 0.009f else 0f

                    // Layer 1: Far feathered emerald-mint veil (~34–44% from bottom, clear of balance text)
                    drawHarmonicWave(
                        layerIndex = 0,
                        baseYFraction = 0.63f,
                        primaryAmpFraction = 0.052f,
                        primaryFreq = 0.86f,
                        primaryPhaseOffset = -p0 + 0.30f,
                        secondaryAmpFraction = 0.014f,
                        secondaryFreq = 1.72f,
                        secondaryPhaseOffset = p1 + 1.35f,
                        breathOffset = b0
                    )

                    // Layer 2: Mid emerald swell
                    drawHarmonicWave(
                        layerIndex = 1,
                        baseYFraction = 0.72f,
                        primaryAmpFraction = 0.048f,
                        primaryFreq = 1.06f,
                        primaryPhaseOffset = p1 + 2.05f,
                        secondaryAmpFraction = 0.013f,
                        secondaryFreq = 2.12f,
                        secondaryPhaseOffset = -p0 + 0.75f,
                        breathOffset = b1
                    )

                    // Layer 3: Front glassy emerald foreground wave
                    drawHarmonicWave(
                        layerIndex = 2,
                        baseYFraction = 0.82f,
                        primaryAmpFraction = 0.038f,
                        primaryFreq = 0.94f,
                        primaryPhaseOffset = -p2 + 3.30f,
                        secondaryAmpFraction = 0.010f,
                        secondaryFreq = 1.88f,
                        secondaryPhaseOffset = p0 + 2.15f,
                        breathOffset = b2
                    )
                } else {
                    // SPENT TODAY (Coral/Red): Tighter, livelier ripple with distinct phase/seed offset
                    // Strictly integer phase multipliers (+/-1) guarantee exact 2*PI seamless looping
                    val b0 = if (phase0State != null) kotlin.math.cos(p0 + 0.9f) * 0.013f else 0f
                    val b1 = if (phase1State != null) kotlin.math.sin(p1 + 2.1f) * 0.012f else 0f
                    val b2 = if (phase2State != null) kotlin.math.cos(p2 + 0.4f) * 0.010f else 0f

                    // Layer 1: Far feathered coral veil (~34–44% from bottom, clear of spent text)
                    drawHarmonicWave(
                        layerIndex = 0,
                        baseYFraction = 0.63f,
                        primaryAmpFraction = 0.050f,
                        primaryFreq = 1.34f,
                        primaryPhaseOffset = p0 + 1.50f,
                        secondaryAmpFraction = 0.013f,
                        secondaryFreq = 2.60f,
                        secondaryPhaseOffset = -p1 + 3.05f,
                        breathOffset = b0
                    )

                    // Layer 2: Cross-moving livelier coral swell
                    drawHarmonicWave(
                        layerIndex = 1,
                        baseYFraction = 0.72f,
                        primaryAmpFraction = 0.046f,
                        primaryFreq = 1.56f,
                        primaryPhaseOffset = -p1 + 2.85f,
                        secondaryAmpFraction = 0.012f,
                        secondaryFreq = 3.05f,
                        secondaryPhaseOffset = p2 + 0.55f,
                        breathOffset = b1
                    )

                    // Layer 3: Front glassy coral gleam
                    drawHarmonicWave(
                        layerIndex = 2,
                        baseYFraction = 0.82f,
                        primaryAmpFraction = 0.037f,
                        primaryFreq = 1.42f,
                        primaryPhaseOffset = p2 + 0.80f,
                        secondaryAmpFraction = 0.010f,
                        secondaryFreq = 2.80f,
                        secondaryPhaseOffset = -p0 + 3.90f,
                        breathOffset = b2
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = bilingualFontFamily(label, OutfitFontFamily),
                                fontSize = 9.8.sp,
                                lineHeight = 13.sp,
                                letterSpacing = if (isBangla) 0.sp else 0.35.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = labelColor
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (showInlineEyeIcon) {
                            Box(
                                modifier = Modifier
                                    .then(
                                        if (onEyeClick != null) {
                                            Modifier.clickable(onClick = onEyeClick)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = 2.dp, vertical = 1.dp)
                                    .testTag("home_total_balance_eye_icon"),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = isBalanceVisible,
                                    transitionSpec = {
                                        if (!motionEnabled) {
                                            fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                                        } else {
                                            (fadeIn(tween(150)) + scaleIn(initialScale = 0.82f, animationSpec = tween(150))) togetherWith
                                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.82f, animationSpec = tween(120)))
                                        }
                                    },
                                    label = "kpi_balance_eye_transition"
                                ) { visible ->
                                    Icon(
                                        imageVector = if (visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = if (visible) "Hide balance" else "Show balance",
                                        tint = labelColor.copy(alpha = 0.88f),
                                        modifier = Modifier.size(13.5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Top-right circular outline/ring badge matching Manage Debts sub-cards
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer {
                                scaleX = ringPopScale.value
                                scaleY = ringPopScale.value
                            }
                            .clip(CircleShape)
                            .background(ringFillColor)
                            .border(
                                width = 1.2.dp,
                                color = ringBorderColor,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeIconTint,
                            modifier = Modifier.size(13.5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                OdometerNumberText(
                    text = amount,
                    numericValue = numericAmount,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 21.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp,
                        color = amountColor,
                        fontFeatureSettings = "tnum"
                    ),
                    minFontSize = 13.5.sp,
                    fontSizeStep = 0.5.sp,
                    motionEnabled = motionEnabled,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SharedWalletCardsHeaderRow(
    accountCount: Int,
    currentCardStyle: HomeCardStyle,
    isBangla: Boolean,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    onAllAccountsClick: () -> Unit,
    onSwitchViewMode: () -> Unit
) {
    val pillLabel = if (isBangla) {
        "${CurrencyFormatter.convertToBanglaDigits(accountCount.toString())}টি অ্যাকাউন্ট"
    } else {
        if (accountCount == 1) "1 account" else "$accountCount accounts"
    }
    val pillBgColor = remember(isDarkTheme) {
        if (isDarkTheme) Color(0xFF1E293B).copy(alpha = 0.58f)
        else Color.White.copy(alpha = 0.72f)
    }
    val pillBorderColor = remember(isDarkTheme) {
        if (isDarkTheme) Color.White.copy(alpha = 0.14f)
        else Color.White.copy(alpha = 0.85f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        key(isDarkTheme) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        color = pillBgColor,
                        shape = CircleShape
                    )
                    .border(
                        width = 1.dp,
                        color = pillBorderColor,
                        shape = CircleShape
                    )
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = pillLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.80f),
                        fontSize = 12.sp
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onAllAccountsClick() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag(
                        if (currentCardStyle == HomeCardStyle.STACK) {
                            "stack_all_accounts_button"
                        } else {
                            "carousel_all_accounts_button"
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (isBangla) "সকল অ্যাকাউন্ট" else "All accounts",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    )
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(11.dp)
                )
            }

            HomeCardViewSwitcherButton(
                currentStyle = currentCardStyle,
                isBangla = isBangla,
                onClick = onSwitchViewMode,
                isDarkTheme = isDarkTheme
            )
        }
    }
}

@Composable
private fun AccountCardsCarousel(
    accounts: List<AccountEntity>,
    isBalanceVisible: Boolean,
    currencySymbol: String,
    language: com.example.data.model.AppLanguage,
    isBangla: Boolean,
    currentCardStyle: HomeCardStyle,
    showHeader: Boolean = true,
    creditCardBalances: Map<String, Double> = emptyMap(),
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    onSwitchViewMode: () -> Unit,
    onAccountClick: (AccountEntity) -> Unit,
    onAllAccountsClick: () -> Unit
) {
    val visibleAccounts = remember(accounts) { accounts.filter { !it.isHidden } }
    val carouselListState = rememberLazyListState()
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = carouselListState)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (showHeader) 6.dp else 0.dp, bottom = 0.dp)
            .testTag("home_wallet_card_carousel")
    ) {
        if (showHeader) {
            SharedWalletCardsHeaderRow(
                accountCount = visibleAccounts.size,
                currentCardStyle = currentCardStyle,
                isBangla = isBangla,
                isDarkTheme = isDarkTheme,
                onAllAccountsClick = onAllAccountsClick,
                onSwitchViewMode = onSwitchViewMode
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (visibleAccounts.isNotEmpty()) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cardWidth = (maxWidth - 32.dp).coerceAtLeast(260.dp)
                val cardHeight = com.example.ui.screens.accounts.resolveLargePaymentCardHeight(cardWidth)
                val cardCornerRadius = 22.dp
                val cardShape = remember(cardCornerRadius) { RoundedCornerShape(cardCornerRadius) }
                LazyRow(
                    state = carouselListState,
                    flingBehavior = snapFlingBehavior,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(visibleAccounts, key = { it.id }, contentType = { "wallet_card" }) { acc ->
                        val cardHue = remember(acc) { resolveAccountCardColor(acc) }
                        val balanceOverride = if (acc.type == AccountType.CREDIT_CARD) {
                            creditCardBalances[acc.id]
                        } else {
                            null
                        }
                        val cardModel = remember(acc, balanceOverride) {
                            val base = acc.toCardVisualModel()
                            if (balanceOverride != null) base.copy(balance = balanceOverride) else base
                        }
                        val resolvedDesign = remember(acc) { acc.cardDesignOverride() }
                        com.example.ui.screens.accounts.HishabPatiAccountCard(
                            model = cardModel,
                            currencySymbol = currencySymbol,
                            isBalanceVisible = isBalanceVisible,
                            language = language,
                            cornerRadius = cardCornerRadius,
                            shadowElevation = 0.dp,
                            cardDesignOverride = resolvedDesign,
                            onClick = { onAccountClick(acc) },
                            modifier = Modifier
                                .width(cardWidth)
                                .height(cardHeight)
                                .bentoCardDepth(
                                    shape = cardShape,
                                    isDarkTheme = isDarkTheme,
                                    elevation = 4.8.dp,
                                    accentColor = cardHue,
                                    isRoyalIndigo = false
                                )
                                .walletCardSharedBounds(
                                    accountId = acc.id,
                                    cornerRadius = cardCornerRadius
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutsRow(
    isBangla: Boolean = false,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    onTransferClick: () -> Unit,
    onScanReceiptClick: () -> Unit,
    onExpenseClick: () -> Unit,
    onVoiceEntryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AppSpacing.sectionGap)
            .testTag("home_section_shortcuts")
    ) {
        SectionHeader(
            title = if (isBangla) "শর্টকাটস" else "Shortcuts"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.screenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.rowGap),
            verticalAlignment = Alignment.Top
        ) {
            QuickActionButton(
                icon = Icons.AutoMirrored.Filled.CompareArrows,
                label = if (isBangla) "স্থানান্তর" else "Transfer",
                isDarkTheme = isDarkTheme,
                onClick = onTransferClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_shortcut_transfer")
            )
            QuickActionButton(
                icon = Icons.Default.CameraAlt,
                label = if (isBangla) "রসিদ স্ক্যান" else "Scan receipt",
                isDarkTheme = isDarkTheme,
                onClick = onScanReceiptClick,
                modifier = Modifier
                    .weight(1f)
                    .homeSpotlightTarget(HomeSpotlightTarget.SCAN_RECEIPT)
                    .testTag("home_shortcut_scan_receipt")
            )
            QuickActionButton(
                icon = Icons.Default.ReceiptLong,
                label = if (isBangla) "ব্যয়" else "Expense",
                isDarkTheme = isDarkTheme,
                onClick = onExpenseClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_shortcut_expense")
            )
            QuickActionButton(
                icon = Icons.Default.Mic,
                label = if (isBangla) "ভয়েস এন্ট্রি" else "Voice Entry",
                isDarkTheme = isDarkTheme,
                onClick = onVoiceEntryClick,
                modifier = Modifier
                    .weight(1f)
                    .homeSpotlightTarget(HomeSpotlightTarget.VOICE_ENTRY)
                    .testTag("home_shortcut_voice_entry")
            )
        }
    }
}

private data class HomeSectionMeta(
    val id: String,
    val icon: ImageVector,
    val iconColor: Color,
    val title: String,
    val subtitle: String,
    val isChecked: (HomeCustomization) -> Boolean,
    val updateChecked: (HomeCustomization, Boolean) -> HomeCustomization
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomizeHomeBottomSheet(
    current: HomeCustomization,
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onUpdate: (HomeCustomization) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val activeCount = listOf(
        current.showBudgetProgress,
        current.showUpcomingBills,
        current.showRecentActivity,
        current.showSavingsGoals,
        current.showFinancialHealth,
        current.showSmartInsights,
        current.showTopSpending,
        current.showSpendingByDay,
        current.showSpendingStreak,
        current.showQuickShortcuts
    ).count { it }

    val sectionMetaList = remember(isBangla) {
        listOf(
            HomeSectionMeta("budget", Icons.Outlined.PieChart, Color(0xFF4F46E5), if (isBangla) "মাসিক বাজেট" else "Monthly budget", if (isBangla) "ক্যাটাগরি অনুযায়ী অবশিষ্ট বাজেট" else "What's left this month, by category", { it.showBudgetProgress }, { c, v -> c.copy(showBudgetProgress = v) }),
            HomeSectionMeta("bills", Icons.AutoMirrored.Outlined.ReceiptLong, Color(0xFFF59E0B), if (isBangla) "আসন্ন বিলসমূহ" else "Upcoming bills", if (isBangla) "পরবর্তী পরিশোধযোগ্য বিল" else "The next three payments due", { it.showUpcomingBills }, { c, v -> c.copy(showUpcomingBills = v) }),
            HomeSectionMeta("recent_activity", Icons.AutoMirrored.Outlined.CompareArrows, Color(0xFF0EA5E9), if (isBangla) "সাম্প্রতিক কার্যকলাপ" else "Recent activity", if (isBangla) "আপনার সাম্প্রতিক লেনদেন" else "Your latest transactions", { it.showRecentActivity }, { c, v -> c.copy(showRecentActivity = v) }),
            HomeSectionMeta("savings", Icons.Outlined.Flag, Color(0xFF10B981), if (isBangla) "সঞ্চয় লক্ষ্য" else "Savings goals", if (isBangla) "প্রতিটি লক্ষ্যের অগ্রগতি" else "Progress toward each goal", { it.showSavingsGoals }, { c, v -> c.copy(showSavingsGoals = v) }),
            HomeSectionMeta("financial_health", Icons.Outlined.FavoriteBorder, Color(0xFFEC4899), if (isBangla) "আর্থিক স্বাস্থ্য" else "Financial health", if (isBangla) "আপনার স্কোর এবং সঞ্চয়ের হার" else "Your score and savings rate", { it.showFinancialHealth }, { c, v -> c.copy(showFinancialHealth = v) }),
            HomeSectionMeta("smart_insights", Icons.Outlined.Psychology, Color(0xFF8B5CF6), if (isBangla) "স্মার্ট অন্তর্দৃষ্টি" else "Smart insight", if (isBangla) "এই মাসের গুরুত্বপূর্ণ তথ্য" else "One thing worth knowing this month", { it.showSmartInsights }, { c, v -> c.copy(showSmartInsights = v) }),
            HomeSectionMeta("top_spending", Icons.Outlined.Category, Color(0xFF0D9488), if (isBangla) "শীর্ষ ব্যয়" else "Top spending", if (isBangla) "আপনার অর্থ কোথায় ব্যয় হয়েছে" else "Where your money went", { it.showTopSpending }, { c, v -> c.copy(showTopSpending = v) }),
            HomeSectionMeta("spending_by_day", Icons.Outlined.BarChart, Color(0xFF6366F1), if (isBangla) "দিনভিত্তিক ব্যয়" else "Spending by day", if (isBangla) "কোন দিনগুলোতে বেশি ব্যয় হয়" else "Which weekdays cost the most", { it.showSpendingByDay }, { c, v -> c.copy(showSpendingByDay = v) }),
            HomeSectionMeta("spending_streak", Icons.Outlined.LocalFireDepartment, Color(0xFFEA580C), if (isBangla) "ব্যয় নিয়ন্ত্রণ স্ট্রিক" else "Spending streak", if (isBangla) "দৈনিক গড়ের নিচে থাকা দিনসমূহ" else "Days under your daily average", { it.showSpendingStreak }, { c, v -> c.copy(showSpendingStreak = v) }),
            HomeSectionMeta("shortcuts", Icons.Outlined.Bolt, Color(0xFFD97706), if (isBangla) "শর্টকাটস" else "Shortcuts", if (isBangla) "পিন করা প্রয়োজনীয় টুলস" else "Your pinned tools", { it.showQuickShortcuts }, { c, v -> c.copy(showQuickShortcuts = v) })
        )
    }
    val metaMap = remember(sectionMetaList) { sectionMetaList.associateBy { it.id } }

    var localSectionOrder by remember {
        mutableStateOf(
            UserSettingsPreferences.normalizeHomeSectionOrder(current.sectionOrder)
                .filter { metaMap.containsKey(it) }
                .toMutableList()
        )
    }

    val bottomSheetListState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = com.example.ui.util.LocalHapticsEnabled.current

    val dragDropState = rememberDragDropListState(
        lazyListState = bottomSheetListState,
        indexOffset = 1,
        onMove = { fromIndex, toIndex ->
            if (fromIndex in localSectionOrder.indices && toIndex in localSectionOrder.indices && fromIndex != toIndex) {
                val list = localSectionOrder.toMutableList()
                val item = list.removeAt(fromIndex)
                list.add(toIndex, item)
                localSectionOrder = list
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
        },
        onDragEnd = {
            onUpdate(current.copy(sectionOrder = localSectionOrder))
        },
        onDragCancel = {
            localSectionOrder = UserSettingsPreferences.normalizeHomeSectionOrder(current.sectionOrder)
                .filter { metaMap.containsKey(it) }
                .toMutableList()
        },
        keyProvider = { idx ->
            if (idx in localSectionOrder.indices) "sec_reorder_${localSectionOrder[idx]}" else idx
        },
        liveReorder = true
    )

    LaunchedEffect(current.sectionOrder) {
        if (!dragDropState.isDragging) {
            val normalized = UserSettingsPreferences.normalizeHomeSectionOrder(current.sectionOrder)
                .filter { metaMap.containsKey(it) }
            if (normalized != localSectionOrder) {
                localSectionOrder = normalized.toMutableList()
            }
        }
    }

    val isSheetDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        scrimColor = Color.Black.copy(alpha = if (isSheetDark) 0.56f else 0.36f),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 8.dp)
                        .size(width = 44.dp, height = 4.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                ) {}
            }
        }
    ) {
        LazyColumn(
            state = bottomSheetListState,
            modifier = Modifier
                .fillMaxWidth()
                .sheetSpringSettle(triggerKey = "customize_home_sheet")
                .padding(horizontal = 22.dp)
                .padding(bottom = 36.dp)
        ) {
            // Title + Reset Button Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBangla) "হোম কাস্টমাইজ করুন" else "Customise home",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        ),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = if (isBangla) "রিসেট" else "Reset",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primary, Color.White, 0.30f) else MaterialTheme.colorScheme.primary,
                            fontSize = 15.sp
                        ),
                        modifier = Modifier
                            .clickable {
                                localSectionOrder = com.example.ui.DEFAULT_HOME_SECTIONS.toMutableList()
                                onUpdate(
                                    HomeCustomization(
                                        cardStyle = HomeCardStyle.STACK,
                                        balanceCardStyle = BalanceCardStyle.STANDARD,
                                        showBudgetProgress = true,
                                        showUpcomingBills = true,
                                        showRecentActivity = true,
                                        showSavingsGoals = false,
                                        showFinancialHealth = false,
                                        showSmartInsights = false,
                                        showTopSpending = false,
                                        showSpendingByDay = false,
                                        showSpendingStreak = false,
                                        showQuickShortcuts = false,
                                        sectionOrder = com.example.ui.DEFAULT_HOME_SECTIONS
                                    )
                                )
                            }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                val subtitleText = if (isBangla) {
                    "${CurrencyFormatter.convertToBanglaDigits(activeCount.toString())}টি সেকশন সক্রিয় (মোট ১০টির মধ্যে)"
                } else {
                    "$activeCount of 10 sections on"
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        fontSize = 13.sp
                    )
                )

                Spacer(modifier = Modifier.height(22.dp))

                // TOP OF HOME Category Header
                Text(
                    text = if (isBangla) "হোমের শীর্ষে" else "TOP OF HOME",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        letterSpacing = 1.2.sp,
                        fontSize = 11.sp
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))

                // TOP OF HOME Options (Card carousel vs Card stack)
                val sheetLanguage = if (isBangla) {
                    com.example.data.model.AppLanguage.BANGLA
                } else {
                    com.example.data.model.AppLanguage.ENGLISH
                }
                val isDarkSheet = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                val previewCanvasColor = if (isDarkSheet) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                } else {
                    Color(0xFFF8FAFC)
                }

                val primaryAccent = MaterialTheme.colorScheme.primary
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Option 1: Balance card (total balance hero with monthly income/expense pills)
                    val isBalanceSelected = current.cardStyle == HomeCardStyle.BALANCE_CARD
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = BentoCardDefaults.containerColor(isDarkSheet),
                        border = BorderStroke(
                            width = if (isBalanceSelected) 2.dp else 1.dp,
                            color = if (isBalanceSelected) primaryAccent else BentoCardDefaults.borderColor(isDarkSheet)
                        ),
                        shadowElevation = BentoCardDefaults.DefaultElevation,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onUpdate(current.copy(cardStyle = HomeCardStyle.BALANCE_CARD))
                            }
                            .testTag("customize_home_card_balance")
                    ) {
                        Column(modifier = Modifier.padding(9.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(previewCanvasColor),
                                contentAlignment = Alignment.Center
                            ) {
                                // Mini Balance Card Hero thumbnail
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 7.dp)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    primaryAccent,
                                                    if (LocalThemeColorOption.current.isRoyalIndigoSignature()) {
                                                        Color(0xFF312E81)
                                                    } else {
                                                        androidx.compose.ui.graphics.lerp(primaryAccent, Color.Black, 0.38f)
                                                    }
                                                )
                                            )
                                        )
                                        .padding(7.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .width(24.dp)
                                                .height(2.5.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.72f))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(44.dp)
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color.White.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(start = 3.dp)
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF6EE7B7))
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color.White.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(start = 3.dp)
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFFDA4AF))
                                            )
                                        }
                                    }
                                }

                                if (isBalanceSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(5.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(primaryAccent),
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

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = AppStrings.t("home_style_balance_card", sheetLanguage),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = AppStrings.t("home_style_balance_card_subtitle", sheetLanguage),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.5.sp
                                ),
                                minLines = 2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Option 2: Card stack (layered vertical wallet stack)
                    val isStackSelected = current.cardStyle == HomeCardStyle.STACK
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = BentoCardDefaults.containerColor(isDarkSheet),
                        border = BorderStroke(
                            width = if (isStackSelected) 2.dp else 1.dp,
                            color = if (isStackSelected) primaryAccent else BentoCardDefaults.borderColor(isDarkSheet)
                        ),
                        shadowElevation = BentoCardDefaults.DefaultElevation,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onUpdate(current.copy(cardStyle = HomeCardStyle.STACK))
                            }
                            .testTag("customize_home_card_stack")
                    ) {
                        Column(modifier = Modifier.padding(9.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(previewCanvasColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier.size(width = 72.dp, height = 46.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 32.dp)
                                            .offset(y = (-10).dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(Color(0xFF0D9488))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(width = 68.dp, height = 34.dp)
                                            .offset(y = (-5).dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(Color(0xFF4F46E5))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(width = 72.dp, height = 36.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFFDB2777), Color(0xFFE11D48))
                                                )
                                            )
                                            .padding(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .size(width = 9.dp, height = 6.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(Color(0xFFF59E0B))
                                        )
                                    }
                                }

                                if (isStackSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(5.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(primaryAccent),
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

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = AppStrings.t("home_style_card_stack", sheetLanguage),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = AppStrings.t("home_style_card_stack_subtitle", sheetLanguage),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.5.sp
                                ),
                                minLines = 2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Option 3: Card carousel (horizontal scrolling account cards)
                    val isCarouselSelected = current.cardStyle == HomeCardStyle.CAROUSEL
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = BentoCardDefaults.containerColor(isDarkSheet),
                        border = BorderStroke(
                            width = if (isCarouselSelected) 2.dp else 1.dp,
                            color = if (isCarouselSelected) primaryAccent else BentoCardDefaults.borderColor(isDarkSheet)
                        ),
                        shadowElevation = BentoCardDefaults.DefaultElevation,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onUpdate(current.copy(cardStyle = HomeCardStyle.CAROUSEL))
                            }
                            .testTag("customize_home_card_carousel")
                    ) {
                        Column(modifier = Modifier.padding(9.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(previewCanvasColor)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(start = 8.dp)
                                        .offset(y = (-3).dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 56.dp, height = 38.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFF5A45FF), Color(0xFF4F46E5))
                                                )
                                            )
                                            .padding(6.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .width(30.dp)
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(18.dp)
                                                    .height(3.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.72f))
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .size(width = 8.dp, height = 5.dp)
                                                .clip(RoundedCornerShape(1.5.dp))
                                                .background(Color(0xFFF59E0B))
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(width = 30.dp, height = 34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFF0D9488), Color(0xFF4F46E5))
                                                )
                                            )
                                            .padding(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(14.dp)
                                                .height(3.5.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.85f))
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(8.dp)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(primaryAccent)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(3.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF94A3B8).copy(alpha = 0.55f))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(3.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF94A3B8).copy(alpha = 0.35f))
                                    )
                                }

                                if (isCarouselSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(5.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(primaryAccent),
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

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = AppStrings.t("home_style_card_carousel", sheetLanguage),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = AppStrings.t("home_style_card_carousel_subtitle", sheetLanguage),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.5.sp
                                ),
                                minLines = 2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // SECTIONS Category Header with instruction
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isBangla) "সেকশনসমূহ" else "SECTIONS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            letterSpacing = 1.2.sp,
                            fontSize = 11.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (isBangla) "সেকশন সরাতে হ্যান্ডেলটি (⠿) চেপে ধরে রাখুন" else "Press and hold the handle to move sections",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.50f),
                            fontSize = 12.sp
                        )
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Dynamic Reorderable Sections with live visual feedback, placeholder gap, and smooth animation
            items(
                items = localSectionOrder,
                key = { secId -> "sec_reorder_$secId" },
                contentType = { "customize_section" }
            ) { secId ->
                val meta = metaMap[secId]
                if (meta != null) {
                    val isBeingDragged = dragDropState.isDragging && dragDropState.draggedItemId == "sec_reorder_$secId"
                    val index = localSectionOrder.indexOf(secId)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (!isBeingDragged) {
                                    Modifier.animateItem()
                                } else {
                                    Modifier
                                }
                            )
                            .zIndex(if (isBeingDragged) 10f else 1f)
                    ) {
                        // Display insertion drop target placeholder in the layout behind the floating dragged item
                        val dragPrimary = MaterialTheme.colorScheme.primary
                        if (isBeingDragged) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = dragPrimary.copy(alpha = if (isDark) 0.22f else 0.10f),
                                border = BorderStroke(
                                    width = 1.5.dp,
                                    color = dragPrimary.copy(alpha = if (isDark) 0.65f else 0.50f)
                                ),
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(vertical = 4.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Text(
                                        text = if (isBangla) "এখানে ড্রপ করুন" else "Drop section here",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = if (isDark) androidx.compose.ui.graphics.lerp(dragPrimary, Color.White, 0.32f) else dragPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                    )
                                }
                            }
                        }

                        // Visibly lift selected row using elevation, subtle shadow, and highlighted border
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shadowElevation = if (isBeingDragged) 8.dp else 0.dp,
                            border = if (isBeingDragged) BorderStroke(1.5.dp, dragPrimary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    if (isBeingDragged) {
                                        translationY = dragDropState.translationY
                                        scaleX = 1.01f
                                        scaleY = 1.01f
                                    }
                                }
                                .padding(vertical = if (isBeingDragged) 2.dp else 0.dp)
                        ) {
                            CustomizeSectionItem(
                                secId = secId,
                                icon = meta.icon,
                                iconColor = meta.iconColor,
                                title = meta.title,
                                subtitle = meta.subtitle,
                                checked = meta.isChecked(current),
                                isBeingDragged = isBeingDragged,
                                index = index,
                                listSize = localSectionOrder.size,
                                dragDropState = dragDropState,
                                haptic = haptic,
                                onCheckedChange = { isChecked ->
                                    val updated = meta.updateChecked(current, isChecked)
                                    onUpdate(updated)
                                }
                            )
                        }
                    }

                    if (!isBeingDragged && index < localSectionOrder.size - 1) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 56.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomizeSectionItem(
    secId: String,
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    isBeingDragged: Boolean,
    index: Int,
    listSize: Int,
    dragDropState: DragDropListState,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onCheckedChange: (Boolean) -> Unit
) {
    val hapticsEnabled = com.example.ui.util.LocalHapticsEnabled.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isBeingDragged) { onCheckedChange(!checked) }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FlatEditorialIconBadge(
                icon = icon,
                tint = iconColor,
                size = 36.dp,
                iconSize = 18.dp
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        fontSize = 12.sp
                    )
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompactSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )

            // Standard Six-Dot Drag Handle (⠿) - Long press starts dragging with haptic feedback
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isBeingDragged) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent,
                modifier = Modifier
                    .size(width = 44.dp, height = 48.dp)
                    .reorderableDragHandle(
                        key = "sec_reorder_$secId",
                        index = index,
                        listSize = listSize,
                        state = dragDropState,
                        onLongPressFeedback = {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        }
                    )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SixDotDragHandle(
                        tint = if (isBeingDragged) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColor = LocalThemeColorOption.current
    val isRoyalIndigo = themeColor.isRoyalIndigoSignature()
    val colorScheme = MaterialTheme.colorScheme
    val primaryColor = colorScheme.primary
    val secondaryColor = colorScheme.secondary
    val surfaceColor = colorScheme.surface
    val onSurfaceColor = colorScheme.onSurface

    val tileShape = RoundedCornerShape(20.dp)
    val baseContainerColor = remember(isDarkTheme, primaryColor, surfaceColor, isRoyalIndigo, themeColor) {
        if (isRoyalIndigo) {
            BentoCardDefaults.containerColor(isDarkTheme, primaryColor, isRoyalIndigo = true)
        } else if (isDarkTheme) {
            lerp(surfaceColor, primaryColor, 0.14f).copy(alpha = 0.90f)
        } else {
            lerp(Color.White, primaryColor, 0.065f).copy(alpha = 0.92f)
        }
    }

    val glassSheenBrush = remember(isDarkTheme, primaryColor, secondaryColor, isRoyalIndigo, themeColor) {
        if (isDarkTheme) {
            Brush.verticalGradient(
                colors = listOf(
                    lerp(Color.White, primaryColor, 0.35f).copy(alpha = 0.12f),
                    primaryColor.copy(alpha = 0.06f),
                    secondaryColor.copy(alpha = 0.04f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.72f),
                    primaryColor.copy(alpha = if (isRoyalIndigo) 0.04f else 0.06f),
                    secondaryColor.copy(alpha = if (isRoyalIndigo) 0.03f else 0.05f)
                )
            )
        }
    }

    val tileBorder = remember(isDarkTheme, primaryColor, secondaryColor, isRoyalIndigo, themeColor) {
        if (isRoyalIndigo) {
            BentoCardDefaults.borderStroke(isDarkTheme, primaryColor, isRoyalIndigo = true)
        } else {
            BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = if (isDarkTheme) {
                        listOf(
                            lerp(Color.White, primaryColor, 0.32f).copy(alpha = 0.28f),
                            primaryColor.copy(alpha = 0.18f),
                            secondaryColor.copy(alpha = 0.12f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.94f),
                            primaryColor.copy(alpha = 0.22f),
                            secondaryColor.copy(alpha = 0.16f)
                        )
                    }
                )
            )
        }
    }

    val iconTint = remember(isDarkTheme, primaryColor, onSurfaceColor, isRoyalIndigo, themeColor) {
        if (isDarkTheme) {
            lerp(onSurfaceColor, primaryColor, 0.28f)
        } else if (isRoyalIndigo) {
            lerp(onSurfaceColor, primaryColor, 0.22f)
        } else {
            lerp(onSurfaceColor, primaryColor, 0.36f)
        }
    }

    val baseLabelStyle = MaterialTheme.typography.bodySmall

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        key(isDarkTheme, themeColor) {
            Surface(
                onClick = onClick,
                shape = tileShape,
                color = baseContainerColor,
                border = tileBorder,
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .size(58.dp)
                    .bentoCardDepth(
                        shape = tileShape,
                        isDarkTheme = isDarkTheme,
                        elevation = 3.8.dp,
                        accentColor = primaryColor,
                        isRoyalIndigo = isRoyalIndigo
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(glassSheenBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = label,
            style = baseLabelStyle.copy(
                fontFamily = bilingualFontFamily(label, baseLabelStyle.fontFamily),
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                color = onSurfaceColor.copy(alpha = if (isDarkTheme) 0.92f else 0.88f)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthlyBudgetSection(
    budgets: List<BudgetEntity>,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity> = emptyList(),
    currencySymbol: String,
    billingCycleStartDay: Int = 1,
    billingCycleDurationDays: Int = 0,
    billingCycleEndDay: Int = 0,
    isBalanceVisible: Boolean = true,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    progressPlayedMap: MutableMap<String, Boolean>? = null,
    onDetailsClick: () -> Unit
) {
    val isDark = isDarkTheme
    val (refYear, refMonth) = remember(transactions, budgets, billingCycleStartDay) {
        FinancialIntegrityValidator.resolveActiveBillingCycleAnchor(billingCycleStartDay)
    }
    val activeCyclePeriod = remember(refYear, refMonth, billingCycleStartDay, billingCycleDurationDays, billingCycleEndDay) {
        FinancialIntegrityValidator.getBillingCyclePeriod(
            anchorYear = refYear,
            anchorMonthZeroBased = refMonth,
            billingCycleStartDay = billingCycleStartDay,
            cycleDurationDays = billingCycleDurationDays,
            cycleEndDay = billingCycleEndDay
        )
    }
    val monthKey = remember(refYear, refMonth) {
        FinancialIntegrityValidator.formatYearMonthKey(refYear, refMonth)
    }
    val monthName = remember(refYear, refMonth) {
        val cal = FinancialIntegrityValidator.resolveActiveCalendar().apply {
            set(Calendar.YEAR, refYear)
            set(Calendar.MONTH, refMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        java.text.SimpleDateFormat("MMMM", java.util.Locale.ENGLISH).format(cal.time)
    }

    val monthBudgets = remember(budgets, monthKey) {
        FinancialIntegrityValidator.resolveBudgetsForMonth(budgets, monthKey)
    }

    val monthExpenseTransactions = remember(
        transactions,
        refYear,
        refMonth,
        billingCycleStartDay,
        billingCycleDurationDays,
        billingCycleEndDay
    ) {
        transactions.filter { tx ->
            FinancialIntegrityValidator.isEligibleExpense(tx) &&
                FinancialIntegrityValidator.isInBillingCycle(
                    timestamp = tx.timestamp,
                    anchorYear = refYear,
                    anchorMonthZeroBased = refMonth,
                    billingCycleStartDay = billingCycleStartDay,
                    cycleDurationDays = billingCycleDurationDays,
                    cycleEndDay = billingCycleEndDay
                )
        }
    }

    val explicitOverallBudget = monthBudgets.firstOrNull {
        it.isOverall || it.categoryName.equals("Overall", ignoreCase = true)
    }
    val hasActiveOverallBudget = explicitOverallBudget != null && explicitOverallBudget.monthlyLimit > 0.0
    val definedBudget = explicitOverallBudget?.monthlyLimit?.takeIf { it > 0.0 }
        ?: FinancialIntegrityValidator.computeTotalMonthlyBudget(budgets, monthKey).takeIf { it > 0.0 }
    val hasBudget = definedBudget != null && definedBudget > 0.0
    val overallBudget = definedBudget ?: 0.0
    val totalExpense = if (hasActiveOverallBudget) {
        monthExpenseTransactions.sumOf { it.amount }
    } else {
        val catBudgets = monthBudgets.filter {
            !it.isOverall && !it.categoryName.equals("Overall", ignoreCase = true) && it.monthlyLimit > 0.0
        }
        if (catBudgets.isNotEmpty()) {
            val matchedIds = HashSet<String>()
            var sum = 0.0
            catBudgets.forEach { b ->
                val window = FinancialIntegrityValidator.resolveBudgetDateWindow(
                    budget = b,
                    fallbackAnchorYear = refYear,
                    fallbackAnchorMonthZeroBased = refMonth,
                    fallbackBillingCycleStartDay = billingCycleStartDay,
                    useFallbackCycleWhenNoCustomEnd = true,
                    fallbackBillingCycleDurationDays = billingCycleDurationDays,
                    fallbackBillingCycleEndDay = billingCycleEndDay
                )
                monthExpenseTransactions.forEach { tx ->
                    if (FinancialIntegrityValidator.isInBudgetDateWindow(tx.timestamp, window) &&
                        FinancialIntegrityValidator.isMatchingBudgetTransaction(tx, b) &&
                        matchedIds.add(tx.id)
                    ) {
                        sum += tx.amount
                    }
                }
            }
            sum
        } else {
            monthExpenseTransactions.sumOf { it.amount }
        }
    }

    val percentage = if (overallBudget > 0.0 && overallBudget.isFinite() && totalExpense.isFinite()) {
        ((totalExpense / overallBudget) * 100.0).roundToInt().coerceIn(0, 999)
    } else {
        0
    }
    val remaining = overallBudget - totalExpense

    val (daysRemainingInclusive, isFinalDayOfMonth) = remember(activeCyclePeriod) {
        val remDays = FinancialIntegrityValidator.daysRemainingInBillingCycle(activeCyclePeriod).coerceAtLeast(1)
        remDays to (remDays == 1)
    }
    val safeToSpendDaily = if (hasBudget && remaining > 0.0) {
        (remaining / daysRemainingInclusive).coerceAtLeast(0.0)
    } else {
        0.0
    }

    val currentLang = CurrencyFormatter.currentLanguage
    val isBn = currentLang == com.example.data.model.AppLanguage.BANGLA
    val localizedMonth = if (isBn) DateFormatter.localizeText(monthName, com.example.data.model.AppLanguage.BANGLA) else monthName
    val budgetHeaderTitle = remember(activeCyclePeriod, isBn, localizedMonth, monthName) {
        if (activeCyclePeriod.isCustom) {
            val range = FinancialIntegrityValidator.formatBillingCycleRange(
                period = activeCyclePeriod,
                isBangla = isBn,
                includeYear = false
            )
            if (isBn) "বাজেট · $range" else "Budget · $range"
        } else {
            if (isBn) "$localizedMonth মাসের বাজেট" else "$monthName budget"
        }
    }

    val incomeAccent = semanticIncomeColor(isDark)
    val tealAccent = if (isDark) Color(0xFF2DD4BF) else Color(0xFF14B8A6)
    val expenseAccent = semanticExpenseColor(isDark)
    val amberAccent = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val primaryLinkColor = if (isDark) lerp(MaterialTheme.colorScheme.primary, Color.White, 0.30f) else MaterialTheme.colorScheme.primary
    val isOverBudget = hasBudget && (remaining < -0.009 || percentage > 100)
    val isTightBudget = hasBudget && !isOverBudget && percentage >= 85
    val statusAccentColor = when {
        isOverBudget -> expenseAccent
        isTightBudget -> if (isDark) amberAccent else Color(0xFFB45309)
        else -> incomeAccent
    }

    TranslucentCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .padding(top = AppSpacing.sectionGap)
            .testTag("home_section_budget"),
        isDarkTheme = isDarkTheme,
        onClick = onDetailsClick
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = AppSpacing.cardPaddingHorizontal,
                vertical = AppSpacing.cardPaddingVertical
            )
        ) {
            // Compact Header Row: calendar icon + December budget | Dashboard ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = budgetHeaderTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = bilingualFontFamily(budgetHeaderTitle, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                val actionLabel = if (!hasBudget) {
                    if (isBn) "বাজেট সেট করুন" else "Set Limit"
                } else {
                    if (isBn) "ড্যাশবোর্ড →" else "Dashboard →"
                }
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = bilingualFontFamily(actionLabel, OutfitFontFamily),
                        color = primaryLinkColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!hasBudget) {
                Text(
                    text = if (isBn) "কোন মাসিক বাজেট নির্ধারিত নেই" else "No monthly budget set",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isBn) "একটি সামগ্রিক বা ক্যাটাগরিভিত্তিক মাসিক খরচের সীমা নির্ধারণ করতে ট্যাপ করুন।" else "Tap to set an overall or category monthly spending limit.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                        fontSize = 12.sp
                    )
                )
                Spacer(modifier = Modifier.height(AppSpacing.progressGap))
                SafeToSpendInlinePill(
                    hasBudget = false,
                    remainingBudget = 0.0,
                    dailyAllowance = 0.0,
                    budgetUsagePercent = 0,
                    isFinalDay = isFinalDayOfMonth,
                    currencySymbol = currencySymbol,
                    isBalanceVisible = isBalanceVisible,
                    language = currentLang,
                    isDarkTheme = isDark
                )
            } else {
                // Hero Row: ৳19,200 / ৳53,000 | 36% spent
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    val spentStr = if (isBalanceVisible) CurrencyFormatter.format(totalExpense, currencySymbol) else "••••••"
                    val budgetStr = if (isBalanceVisible) CurrencyFormatter.format(overallBudget, currencySymbol) else "••••••"
                    val mutedBudgetColor = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.50f)
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontFamily = bilingualFontFamily(spentStr, OutfitFontFamily),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFeatureSettings = "tnum"
                                )
                            ) {
                                append(spentStr)
                            }
                            withStyle(
                                SpanStyle(
                                    fontFamily = bilingualFontFamily(budgetStr, OutfitFontFamily),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    color = mutedBudgetColor,
                                    fontFeatureSettings = "tnum"
                                )
                            ) {
                                append(" / ")
                                append(budgetStr)
                            }
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val pctDigits = if (isBn) CurrencyFormatter.convertToBanglaDigits("$percentage%") else "$percentage%"
                    val pctSpentText = if (isBn) "$pctDigits খরচ" else "$pctDigits spent"
                    Text(
                        text = pctSpentText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = bilingualFontFamily(pctSpentText, OutfitFontFamily),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = statusAccentColor,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Match Savings goals LinearProgressIndicator geometry (capsule fill + gap + trailing stop dot)
                val overallTargetProgress = if (overallBudget > 0) (totalExpense / overallBudget).toFloat().coerceIn(0f, 1f) else 0f
                val animatedOverallProgress = rememberOneTimeAnimatedProgress(
                    targetProgress = overallTargetProgress,
                    key = "home_overall_budget_$monthKey",
                    playedRegistry = progressPlayedMap,
                    durationMillis = 550
                )
                val trackColor = remember(isDark) {
                    if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF0F172A).copy(alpha = 0.065f)
                }
                val neutralDotColor = remember(isDark) {
                    if (isDark) Color.White.copy(alpha = 0.24f) else Color(0xFF0F172A).copy(alpha = 0.18f)
                }
                val overallBarColor = when {
                    isOverBudget -> expenseAccent
                    isTightBudget -> if (isDark) amberAccent else Color(0xFFD97706)
                    overallTargetProgress <= 0f -> neutralDotColor
                    else -> incomeAccent
                }
                val overallTrackColor = when {
                    isOverBudget -> expenseAccent.copy(alpha = if (isDark) 0.18f else 0.15f)
                    isTightBudget -> amberAccent.copy(alpha = if (isDark) 0.18f else 0.15f)
                    overallTargetProgress <= 0f -> trackColor
                    else -> incomeAccent.copy(alpha = if (isDark) 0.18f else 0.15f)
                }
                LinearProgressIndicator(
                    progress = { animatedOverallProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = overallBarColor,
                    trackColor = overallTrackColor
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Boxless Right-Aligned Safe Spend Row
                val daysStr = if (isBn) {
                    CurrencyFormatter.convertToBanglaDigits(daysRemainingInclusive.toString())
                } else {
                    daysRemainingInclusive.toString()
                }
                val statusText = if (remaining >= 0) {
                    val remStr = if (isBalanceVisible) CurrencyFormatter.format(remaining, currencySymbol) else "••••••"
                    if (isBn) {
                        if (isFinalDayOfMonth) "$remStr অবশিষ্ট · মাসের শেষ দিন" else "$remStr অবশিষ্ট · $daysStr দিন বাকি"
                    } else {
                        if (isFinalDayOfMonth) "$remStr left · Final day of month" else "$remStr left · $daysStr days left"
                    }
                } else {
                    val overStr = if (isBalanceVisible) CurrencyFormatter.format(kotlin.math.abs(remaining), currencySymbol) else "••••••"
                    if (isBn) {
                        "বাজেটের চেয়ে $overStr বেশি খরচ হয়েছে"
                    } else {
                        "Over budget by $overStr"
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    var stackMetadata by remember(statusText, currentLang, isBalanceVisible, maxWidth) {
                        mutableStateOf(false)
                    }
                    val statusColor = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
                    val metaFontSize = if (maxWidth < 310.dp) 10.5.sp else 11.2.sp

                    if (stackMetadata) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(statusText, OutfitFontFamily),
                                    color = statusColor,
                                    fontSize = metaFontSize,
                                    lineHeight = 14.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            SafeToSpendInlinePill(
                                hasBudget = true,
                                remainingBudget = remaining,
                                dailyAllowance = safeToSpendDaily,
                                budgetUsagePercent = percentage,
                                isFinalDay = isFinalDayOfMonth,
                                currencySymbol = currencySymbol,
                                isBalanceVisible = isBalanceVisible,
                                language = currentLang,
                                isDarkTheme = isDark,
                                fontSize = metaFontSize
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = bilingualFontFamily(statusText, OutfitFontFamily),
                                    color = statusColor,
                                    fontSize = metaFontSize,
                                    lineHeight = 14.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                onTextLayout = { result ->
                                    if (result.didOverflowWidth) {
                                        stackMetadata = true
                                    }
                                },
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            SafeToSpendInlinePill(
                                hasBudget = true,
                                remainingBudget = remaining,
                                dailyAllowance = safeToSpendDaily,
                                budgetUsagePercent = percentage,
                                isFinalDay = isFinalDayOfMonth,
                                currencySymbol = currencySymbol,
                                isBalanceVisible = isBalanceVisible,
                                language = currentLang,
                                isDarkTheme = isDark,
                                fontSize = metaFontSize,
                                onOverflow = { stackMetadata = true }
                            )
                        }
                    }
                }

                val categoryBudgetsWithSpent = monthBudgets
                    .filter { !it.isOverall && !it.categoryName.equals("Overall", ignoreCase = true) && it.monthlyLimit > 0.0 }
                    .map { catBgt ->
                        val catWindow = FinancialIntegrityValidator.resolveBudgetDateWindow(
                            budget = catBgt,
                            fallbackAnchorYear = refYear,
                            fallbackAnchorMonthZeroBased = refMonth,
                            fallbackBillingCycleStartDay = billingCycleStartDay,
                            useFallbackCycleWhenNoCustomEnd = true,
                            fallbackBillingCycleDurationDays = billingCycleDurationDays,
                            fallbackBillingCycleEndDay = billingCycleEndDay
                        )
                        val catSpent = monthExpenseTransactions
                            .filter {
                                FinancialIntegrityValidator.isInBudgetDateWindow(it.timestamp, catWindow) &&
                                    FinancialIntegrityValidator.isMatchingBudgetTransaction(it, catBgt)
                            }
                            .sumOf { it.amount }
                        val ratio = if (catBgt.monthlyLimit > 0.0) catSpent / catBgt.monthlyLimit else 0.0
                        Triple(catBgt, catSpent, ratio)
                    }
                    .sortedWith(compareByDescending<Triple<BudgetEntity, Double, Double>> { it.third }.thenByDescending { it.second })
                    .take(3)

                if (categoryBudgetsWithSpent.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.6.dp)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.10f else 0.065f))
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    categoryBudgetsWithSpent.forEach { (catBgt, catSpent, _) ->
                        val catProgress = if (catBgt.monthlyLimit > 0) (catSpent / catBgt.monthlyLimit).toFloat().coerceIn(0f, 1f) else 0f
                        val animatedCatProgress = rememberOneTimeAnimatedProgress(
                            targetProgress = catProgress,
                            key = "home_cat_budget_${monthKey}_${catBgt.id}",
                            playedRegistry = progressPlayedMap,
                            durationMillis = 550
                        )
                        val catIsOver = catSpent > catBgt.monthlyLimit
                        val catPct = if (catBgt.monthlyLimit > 0.0 && catBgt.monthlyLimit.isFinite() && catSpent.isFinite()) {
                            (catSpent / catBgt.monthlyLimit * 100.0).roundToInt().coerceIn(0, 999)
                        } else {
                            0
                        }
                        val catIsTight = !catIsOver && catPct >= 85
                        val (iconName, colorHex) = remember(catBgt.categoryName, categories) {
                            resolveHomeCategoryVisual(
                                categoryName = catBgt.categoryName,
                                categories = categories,
                                fallbackColorHex = "#10B981"
                            )
                        }
                        val catBarColor = when {
                            catIsOver -> expenseAccent
                            catIsTight -> if (isDark) amberAccent else Color(0xFFD97706)
                            catPct == 0 -> neutralDotColor
                            else -> incomeAccent
                        }
                        val catTrackColor = when {
                            catIsOver -> expenseAccent.copy(alpha = if (isDark) 0.18f else 0.15f)
                            catIsTight -> amberAccent.copy(alpha = if (isDark) 0.18f else 0.15f)
                            catPct == 0 -> trackColor
                            else -> incomeAccent.copy(alpha = if (isDark) 0.18f else 0.15f)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.width(128.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryIcon(
                                    iconName = iconName,
                                    colorHex = colorHex,
                                    size = 22.dp
                                )
                                Text(
                                    text = catBgt.categoryName,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = bilingualFontFamily(catBgt.categoryName, OutfitFontFamily),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            LinearProgressIndicator(
                                progress = { animatedCatProgress },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = catBarColor,
                                trackColor = catTrackColor
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            val catPctStr = if (isBn) CurrencyFormatter.convertToBanglaDigits("$catPct%") else "$catPct%"
                            Text(
                                text = catPctStr,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = bilingualFontFamily(catPctStr, OutfitFontFamily),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when {
                                        catIsOver -> expenseAccent
                                        catIsTight -> if (isDark) amberAccent else Color(0xFFB45309)
                                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                                    },
                                    fontFeatureSettings = "tnum"
                                ),
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.widthIn(min = 38.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SafeToSpendInlinePill(
    hasBudget: Boolean,
    remainingBudget: Double,
    dailyAllowance: Double,
    budgetUsagePercent: Int,
    isFinalDay: Boolean,
    currencySymbol: String,
    isBalanceVisible: Boolean,
    language: com.example.data.model.AppLanguage,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit = 11.2.sp,
    onOverflow: (() -> Unit)? = null
) {
    val isBn = language == com.example.data.model.AppLanguage.BANGLA
    val isOverBudget = hasBudget && remainingBudget < -0.009
    val isZeroRemaining = hasBudget && remainingBudget in -0.009..0.009
    val isTightBudget = hasBudget && !isOverBudget && (isZeroRemaining || budgetUsagePercent >= 85)

    val labelColor = if (isDarkTheme) {
        Color(0xFF94A3B8)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.60f)
    }

    val valueColor = when {
        !hasBudget -> labelColor
        isOverBudget -> semanticExpenseColor(isDarkTheme)
        isTightBudget -> if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309)
        else -> semanticIncomeColor(isDarkTheme)
    }

    val labelPrefix = if (isBn) "নিরাপদ:" else "Safe:"
    val valueText = when {
        !hasBudget -> AppStrings.t("safe_to_spend_no_budget_short", language)
        !isBalanceVisible -> "••••"
        else -> {
            val formatted = if (isOverBudget || isZeroRemaining) {
                CurrencyFormatter.format(0.0, currencySymbol, language = language)
            } else {
                CurrencyFormatter.format(kotlin.math.round(dailyAllowance), currencySymbol, language = language)
            }
            if (isFinalDay) {
                formatted
            } else {
                val unit = if (isBn) "/দিন" else "/day"
                "$formatted$unit"
            }
        }
    }

    // Boxless plain text summary aligned cleanly on the right
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontFamily = bilingualFontFamily(labelPrefix, OutfitFontFamily),
                    color = labelColor,
                    fontWeight = FontWeight.Medium
                )
            ) {
                append(labelPrefix)
                append(" ")
            }
            withStyle(
                SpanStyle(
                    fontFamily = bilingualFontFamily(valueText, OutfitFontFamily),
                    color = valueColor,
                    fontWeight = FontWeight.SemiBold
                )
            ) {
                append(valueText)
            }
        },
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = fontSize,
            lineHeight = 14.sp,
            fontFeatureSettings = "tnum"
        ),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if (result.didOverflowWidth) {
                onOverflow?.invoke()
            }
        },
        modifier = modifier.testTag("home_safe_to_spend_indicator")
    )
}

private fun resolveHomeCategoryVisual(
    categoryName: String,
    categories: List<CategoryEntity>,
    fallbackColorHex: String
): Pair<String, String> {
    val matched = categories.firstOrNull { it.name.equals(categoryName, ignoreCase = true) }
    if (matched != null) {
        return matched.iconName to matched.colorHex
    }
    val lower = categoryName.lowercase()
    val icon = when {
        lower.contains("rent") || lower.contains("housing") || lower.contains("util") -> "home"
        lower.contains("grocer") || lower.contains("essential") -> "shopping_cart"
        lower.contains("food") || lower.contains("dining") || lower.contains("eat") -> "restaurant"
        lower.contains("transport") || lower.contains("fuel") -> "directions_car"
        lower.contains("health") || lower.contains("medical") -> "medical_services"
        lower.contains("shop") -> "shopping_bag"
        lower.contains("educat") -> "school"
        lower.contains("entertain") -> "movie"
        lower.contains("salary") || lower.contains("income") -> "payments"
        else -> "category"
    }
    return icon to fallbackColorHex
}

@Composable
private fun TopSpendingSection(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity> = emptyList(),
    currencySymbol: String,
    isBalanceVisible: Boolean = true,
    isBangla: Boolean = false,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    onInsightsClick: () -> Unit,
    onCategoryClick: (String) -> Unit = {}
) {
    val (refYear, refMonth) = remember(transactions) {
        FinancialIntegrityValidator.resolveActiveYearMonth()
    }
    val categoryTotals = remember(transactions, refYear, refMonth) {
        transactions
            .filter { tx ->
                FinancialIntegrityValidator.isEligibleExpense(tx) &&
                    FinancialIntegrityValidator.isInYearMonth(tx.timestamp, refYear, refMonth)
            }
            .groupBy { it.category }
            .mapValues { it.value.sumOf { tx -> tx.amount } }
            .toList()
            .sortedByDescending { it.second }
            .take(5)
    }

    val maxAmount = categoryTotals.firstOrNull()?.second?.coerceAtLeast(1.0) ?: 1.0
    val expenseColor = semanticExpenseColor(isDarkTheme)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AppSpacing.sectionGap)
            .testTag("home_section_top_spending")
    ) {
        SectionHeader(
            title = if (isBangla) "শীর্ষ ব্যয়" else "Top spending",
            actionText = if (isBangla) "ইনসাইটস" else "Insights",
            onActionClick = onInsightsClick
        )

        TranslucentCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.screenHorizontal),
            isDarkTheme = isDarkTheme,
            onClick = if (categoryTotals.isEmpty()) onInsightsClick else null
        ) {
            if (categoryTotals.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = AppSpacing.cardPaddingHorizontal,
                            vertical = AppSpacing.cardPaddingVertical
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = expenseColor.copy(alpha = 0.12f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Category,
                                contentDescription = null,
                                tint = expenseColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (isBangla) "এই মাসে কোনো ব্যয় রেকর্ড হয়নি" else "No spending recorded this month",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (isBangla) "শীর্ষ ব্যয়ের ক্যাটাগরি দেখতে একটি ব্যয় যোগ করুন।" else "Log an expense to see where your money went.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                fontSize = 12.sp
                            )
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.padding(
                        horizontal = AppSpacing.cardPaddingHorizontal,
                        vertical = AppSpacing.cardPaddingVertical
                    ),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                ) {
                    categoryTotals.forEachIndexed { index, (cat, amt) ->
                        val fallbackColor = when (index) {
                            0 -> "#4F46E5"
                            1 -> "#10B981"
                            2 -> "#6366F1"
                            3 -> "#F59E0B"
                            else -> "#EC4899"
                        }
                        val (iconName, colorHex) = resolveHomeCategoryVisual(cat, categories, fallbackColor)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onCategoryClick(cat) }
                                .testTag("home_top_spending_row_$cat"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIcon(
                                iconName = iconName,
                                colorHex = colorHex,
                                size = 38.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isBalanceVisible) CurrencyFormatter.format(amt, currencySymbol) else "••••••",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(AppSpacing.progressGap))
                                LinearProgressIndicator(
                                    progress = { (amt / maxAmount).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = expenseColor,
                                    trackColor = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class SpendingDaySlot(
    val index: Int,
    val dayLabel: String,
    val startMillis: Long,
    val endMillis: Long,
    val amount: Double,
    val summaryDateLabel: String,
    val reportPillDateLabel: String
)

@Composable
private fun SpendingByDaySection(
    transactions: List<TransactionEntity>,
    currencySymbol: String,
    isBalanceVisible: Boolean = true,
    startOfWeek: Int = Calendar.SATURDAY,
    isBangla: Boolean = false,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    onInsightsClick: () -> Unit,
    onDayReportClick: (dateRange: Pair<Long, Long>, dateRangeLabel: String) -> Unit = { _, _ -> }
) {
    val language = if (isBangla) {
        com.example.data.model.AppLanguage.BANGLA
    } else {
        com.example.data.model.AppLanguage.ENGLISH
    }
    val orderedWeekDays = remember(startOfWeek) {
        UserSettingsPreferences.orderedWeekDays(startOfWeek)
    }
    val dayLabels = remember(orderedWeekDays, isBangla) {
        orderedWeekDays.map { if (isBangla) it.shortBn else it.singleEn }
    }

    val (weekHeaderLabel, daySlots) = remember(transactions, orderedWeekDays, dayLabels, language, startOfWeek) {
        val safeStartOfWeek = if (startOfWeek in Calendar.SUNDAY..Calendar.SATURDAY) startOfWeek else Calendar.SATURDAY
        val expenseTxs = transactions.filter { FinancialIntegrityValidator.isEligibleExpense(it) }
        val activeCal = FinancialIntegrityValidator.resolveActiveCalendar()
        val nowMillis = activeCal.timeInMillis

        fun computeWeekStartMillis(anchorMs: Long): Long {
            val c = Calendar.getInstance(activeCal.timeZone).apply {
                timeInMillis = anchorMs
                val daysSinceStart = (get(Calendar.DAY_OF_WEEK) - safeStartOfWeek + 7) % 7
                add(Calendar.DAY_OF_YEAR, -daysSinceStart)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return c.timeInMillis
        }

        val currentWeekStart = computeWeekStartMillis(nowMillis)
        val currentWeekEnd = Calendar.getInstance(activeCal.timeZone).apply {
            timeInMillis = currentWeekStart
            add(Calendar.DAY_OF_YEAR, 6)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        val hasCurrentWeekExpense = expenseTxs.any { it.timestamp in currentWeekStart..currentWeekEnd }
        val latestExpenseTs = expenseTxs.maxOfOrNull { it.timestamp }
        val activeWeekStart = if (hasCurrentWeekExpense || latestExpenseTs == null) {
            currentWeekStart
        } else {
            computeWeekStartMillis(latestExpenseTs)
        }

        val weekRangeFmt = java.text.SimpleDateFormat("MMM dd", java.util.Locale.US)
        val summaryFmt = java.text.SimpleDateFormat("EEE, dd MMM", java.util.Locale.US)
        val reportPillFmt = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US)

        val slots = List(7) { idx ->
            val dayStartCal = Calendar.getInstance(activeCal.timeZone).apply {
                timeInMillis = activeWeekStart
                add(Calendar.DAY_OF_YEAR, idx)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val sMs = dayStartCal.timeInMillis
            val dayEndCal = Calendar.getInstance(activeCal.timeZone).apply {
                timeInMillis = sMs
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }
            val eMs = dayEndCal.timeInMillis
            val sum = expenseTxs
                .asSequence()
                .filter { it.timestamp in sMs..eMs }
                .sumOf { it.amount }

            val dateObj = java.util.Date(sMs)
            SpendingDaySlot(
                index = idx,
                dayLabel = dayLabels.getOrElse(idx) { "" },
                startMillis = sMs,
                endMillis = eMs,
                amount = sum,
                summaryDateLabel = DateFormatter.localizeText(summaryFmt.format(dateObj), language),
                reportPillDateLabel = DateFormatter.localizeText(reportPillFmt.format(dateObj), language)
            )
        }

        val firstStart = slots.first().startMillis
        val lastStart = slots.last().startMillis
        val rawWeekHeader = "${weekRangeFmt.format(java.util.Date(firstStart))} – ${weekRangeFmt.format(java.util.Date(lastStart))}"
        val localizedWeekHeader = DateFormatter.localizeText(rawWeekHeader, language)

        localizedWeekHeader to slots
    }

    val hasData = daySlots.any { it.amount > 0.0 }
    val maxVal = daySlots.maxOfOrNull { it.amount }?.coerceAtLeast(1.0) ?: 1.0
    val defaultPeakIndex = remember(daySlots) {
        val maxIdx = daySlots.indices.maxByOrNull { daySlots[it].amount } ?: 0
        if (daySlots.getOrNull(maxIdx)?.amount ?: 0.0 > 0.0) maxIdx else daySlots.lastIndex
    }
    var selectedDayIndex by remember(weekHeaderLabel, defaultPeakIndex) {
        mutableIntStateOf(defaultPeakIndex)
    }
    val selectedSlot = daySlots.getOrNull(selectedDayIndex) ?: daySlots.first()
    val primaryColor = semanticExpenseColor(isDarkTheme)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AppSpacing.sectionGap)
            .testTag("home_section_spending_by_day")
    ) {
        SectionHeader(
            title = if (isBangla) "দিনভিত্তিক ব্যয়" else "Spending by day",
            actionText = if (isBangla) "ইনসাইটস" else "Insights",
            onActionClick = onInsightsClick
        )

        TranslucentCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.screenHorizontal),
            isDarkTheme = isDarkTheme,
            onClick = if (!hasData) onInsightsClick else null
        ) {
            if (!hasData) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = AppSpacing.cardPaddingHorizontal,
                            vertical = AppSpacing.cardPaddingVertical
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primaryColor.copy(alpha = 0.12f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (isBangla) "কোনো দৈনিক ব্যয়ের তথ্য নেই" else "No daily spending data yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (isBangla) "কোন দিনগুলোতে বেশি ব্যয় হয় তা দেখতে ব্যয় যোগ করুন।" else "Record expenses to see which weekdays cost the most.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                fontSize = 12.sp
                            )
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = AppSpacing.cardPaddingHorizontal,
                            vertical = AppSpacing.cardPaddingVertical
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Subtle Week Range Label at the top of the card (e.g., "Dec 01 – Dec 07")
                    Text(
                        text = weekHeaderLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp
                        ),
                        modifier = Modifier.testTag("spending_by_day_week_label")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // 7 Interactive Day Columns with exact daily expense amounts above each bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        daySlots.forEachIndexed { idx, slot ->
                            val isSelected = idx == selectedDayIndex
                            val isPeak = slot.amount > 0.0 && slot.amount >= maxVal
                            val targetBarHeight = if (slot.amount > 0.0) {
                                ((slot.amount / maxVal).toFloat() * 86f).dp.coerceAtLeast(10.dp)
                            } else {
                                6.dp
                            }
                            val animatedBarHeight by animateDpAsState(
                                targetValue = targetBarHeight,
                                animationSpec = spring(
                                    dampingRatio = 0.82f,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "spending_day_bar_height_$idx"
                            )
                            val barScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.07f else 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.75f,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "spending_day_bar_scale_$idx"
                            )
                            val barColor by animateColorAsState(
                                targetValue = when {
                                    isSelected -> primaryColor
                                    isPeak -> primaryColor.copy(alpha = 0.85f)
                                    slot.amount > 0.0 -> primaryColor.copy(alpha = if (isDarkTheme) 0.42f else 0.35f)
                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                                },
                                animationSpec = tween(durationMillis = 200),
                                label = "spending_day_bar_color_$idx"
                            )

                            val amountLabel = remember(slot.amount, currencySymbol, isBalanceVisible, language) {
                                if (!isBalanceVisible) {
                                    "•••"
                                } else {
                                    val wholeAmt = slot.amount.roundToInt().toDouble()
                                    if (wholeAmt >= 100000.0) {
                                        CurrencyFormatter.formatCompact(wholeAmt, currencySymbol, language)
                                    } else {
                                        CurrencyFormatter.format(wholeAmt, currencySymbol, language = language)
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedDayIndex = idx
                                    }
                                    .padding(vertical = 4.dp, horizontal = 1.dp)
                                    .testTag("spending_by_day_bar_$idx"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = amountLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = when {
                                            isSelected -> primaryColor
                                            slot.amount > 0.0 -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
                                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        },
                                        fontSize = when {
                                            amountLabel.length >= 7 -> 8.8.sp
                                            amountLabel.length >= 6 -> 9.4.sp
                                            else -> 10.sp
                                        },
                                        fontWeight = if (isSelected || isPeak) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        letterSpacing = (-0.25).sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip
                                )

                                Spacer(modifier = Modifier.height(5.dp))

                                val barShape = remember { RoundedCornerShape(7.dp) }
                                Box(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = barScale
                                            scaleY = barScale
                                        }
                                        .width(if (isSelected) 24.dp else 22.dp)
                                        .height(animatedBarHeight)
                                        .then(
                                            if (isSelected) {
                                                Modifier.shadow(
                                                    elevation = 4.dp,
                                                    shape = barShape,
                                                    ambientColor = primaryColor.copy(alpha = 0.35f),
                                                    spotColor = primaryColor.copy(alpha = 0.45f)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clip(barShape)
                                        .background(barColor)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 1.2.dp,
                                                    color = if (isDarkTheme) {
                                                        Color.White.copy(alpha = 0.55f)
                                                    } else {
                                                        primaryColor.copy(alpha = 0.95f)
                                                    },
                                                    shape = barShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                )

                                Spacer(modifier = Modifier.height(7.dp))

                                Text(
                                    text = slot.dayLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = if (isSelected) {
                                            primaryColor
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected || isPeak) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Centered selected-day summary line below the bars (e.g., "Fri, 04 Dec · ৳1,500 (Tap for report)")
                    val selectedAmountFormatted = if (isBalanceVisible) {
                        CurrencyFormatter.format(selectedSlot.amount, currencySymbol, language = language)
                    } else {
                        "••••••"
                    }
                    val tapHintText = if (isBangla) "(রিপোর্ট দেখতে ট্যাপ করুন)" else "(Tap for report)"
                    Surface(
                        onClick = {
                            onDayReportClick(
                                selectedSlot.startMillis to selectedSlot.endMillis,
                                selectedSlot.reportPillDateLabel
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = primaryColor.copy(alpha = if (isDarkTheme) 0.14f else 0.08f),
                        modifier = Modifier.testTag("spending_by_day_selected_summary")
                    ) {
                        Text(
                            text = "${selectedSlot.summaryDateLabel} · $selectedAmountFormatted $tapHintText",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = if (isDarkTheme) {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f)
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentActivitySection(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity> = emptyList(),
    currencySymbol: String,
    isBalanceVisible: Boolean = true,
    isBangla: Boolean = false,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    enableSubcategories: Boolean = true,
    onSeeAllClick: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit
) {
    val isDark = isDarkTheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AppSpacing.sectionGap)
            .testTag("home_section_recent_activity")
    ) {
        SectionHeader(
            title = if (isBangla) "সাম্প্রতিক কার্যকলাপ" else "Recent activity",
            actionText = if (isBangla) "সব দেখুন" else "See all",
            onActionClick = onSeeAllClick
        )

        TranslucentCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.screenHorizontal),
            isDarkTheme = isDarkTheme
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
            ) {
                if (transactions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 0.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isBangla) "এখনো কোনো সাম্প্রতিক লেনদেন নেই" else "No recent transactions yet",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                            )
                        )
                    }
                } else {
                    transactions.forEachIndexed { index, tx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onTransactionClick(tx) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isTransfer = FinancialIntegrityValidator.isInternalTransfer(tx)
                            val isPositive = tx.type == TransactionType.INCOME || tx.type == TransactionType.BORROW
                            val fallbackColor = when {
                                isTransfer -> "#4F46E5"
                                isPositive -> "#10B981"
                                else -> "#EF4444"
                            }
                            val (iconName, resolvedColor) = if (isTransfer) {
                                "swap_horiz" to fallbackColor
                            } else {
                                resolveHomeCategoryVisual(tx.category, categories, fallbackColor)
                            }
                            CategoryIcon(
                                iconName = iconName,
                                colorHex = resolvedColor,
                                size = 40.dp
                            )
                            Spacer(modifier = Modifier.width(AppSpacing.rowGap))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.5.dp)
                            ) {
                                Text(
                                    text = tx.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val language = if (isBangla) {
                                    com.example.data.model.AppLanguage.BANGLA
                                } else {
                                    com.example.data.model.AppLanguage.ENGLISH
                                }
                                val dateLabel = DateFormatter.formatDayMonth(tx.timestamp, language)
                                val categorySubtitle = if (enableSubcategories && tx.subcategory.isNotBlank()) {
                                    "${tx.category} · ${tx.subcategory}"
                                } else {
                                    tx.category
                                }
                                val fullSubtitle = if (categorySubtitle.isNotBlank()) {
                                    "$dateLabel · $categorySubtitle"
                                } else {
                                    dateLabel
                                }
                                Text(
                                    text = fullSubtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        fontSize = 12.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            val prefix = when {
                                isTransfer -> "⇄ "
                                isPositive -> "+"
                                else -> "-"
                            }
                            val amountColor = when {
                                isTransfer -> semanticTransferColor(isDark)
                                isPositive -> semanticIncomeColor(isDark)
                                else -> semanticExpenseColor(isDark)
                            }
                            Text(
                                text = if (isBalanceVisible) {
                                    prefix + CurrencyFormatter.format(tx.amount, currencySymbol)
                                } else {
                                    "••••••"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = amountColor
                                )
                            )
                        }

                        if (index < transactions.lastIndex) {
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

@Composable
private fun FinancialHealthCard(
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    accounts: List<AccountEntity> = emptyList(),
    debts: List<DebtEntity> = emptyList(),
    savingsGoals: List<SavingsGoalEntity> = emptyList(),
    isBangla: Boolean = false,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    onDetailsClick: () -> Unit
) {
    val isDark = isDarkTheme
    val language = if (isBangla) AppLanguage.BANGLA else AppLanguage.ENGLISH

    val dateRange = remember(transactions, budgets) {
        com.example.ui.screens.insights.resolveActiveHealthDateRange()
    }
    val health = remember(transactions, budgets, accounts, debts, savingsGoals, dateRange, language) {
        com.example.ui.screens.insights.InsightsCalculator.calculateFinancialHealth(
            transactions = transactions,
            budgets = budgets,
            dateRange = dateRange,
            language = language,
            accounts = accounts,
            debts = debts,
            savingsGoals = savingsGoals,
            allTransactions = transactions
        )
    }

    val hasActivity = health.hasActivity
    val score = health.score
    val scoreColor = when {
        !hasActivity -> MaterialTheme.colorScheme.outlineVariant
        score >= 85 -> IncomeGreen
        score >= 70 -> MaterialTheme.colorScheme.primary
        score >= 50 -> Color(0xFFF59E0B)
        else -> ExpenseRed
    }
    val gradeText = if (hasActivity) {
        "${if (isBangla) health.ratingBn else health.rating} · ${health.letterGrade}"
    } else {
        if (isBangla) health.ratingBn else health.rating
    }
    val summaryText = if (isBangla) health.explanationBn else health.explanation

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AppSpacing.sectionGap)
            .testTag("home_section_financial_health")
    ) {
        SectionHeader(
            title = if (isBangla) "আর্থিক স্বাস্থ্য" else "Financial health",
            actionText = if (isBangla) "বিস্তারিত" else "Details",
            onActionClick = onDetailsClick
        )

        TranslucentCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.screenHorizontal),
            isDarkTheme = isDarkTheme,
            onClick = onDetailsClick
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tapping Score ring opens Financial Health
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .clickable { onDetailsClick() }
                        .testTag("home_fh_score_ring_button")
                ) {
                    CircularProgressIndicator(
                        progress = { if (hasActivity) (score / 100f).coerceIn(0f, 1f) else 0f },
                        modifier = Modifier.fillMaxSize(),
                        color = scoreColor,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        strokeWidth = 5.5.dp
                    )
                    Text(
                        text = if (hasActivity) {
                            if (isBangla) CurrencyFormatter.convertToBanglaDigits("$score") else "$score"
                        } else "--",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                Spacer(modifier = Modifier.width(AppSpacing.rowGap))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onDetailsClick() }
                        .testTag("home_fh_grade_report_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = gradeText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (!hasActivity) MaterialTheme.colorScheme.onSurface else scoreColor
                            )
                        )
                        if (health.isCappedByCompleteness) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFF59E0B).copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = if (isBangla) {
                                        "সীমা ${CurrencyFormatter.convertToBanglaDigits(health.scoreCap.toString())}"
                                    } else {
                                        "Cap ${health.scoreCap}"
                                    },
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            fontSize = 12.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartInsightBanner(
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    currencySymbol: String,
    isBalanceVisible: Boolean = true,
    isBangla: Boolean = false,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
) {
    val language = if (isBangla) AppLanguage.BANGLA else AppLanguage.ENGLISH
    var showSpendingReportSheet by remember { mutableStateOf(false) }

    val insightText = remember(transactions, budgets, currencySymbol, isBalanceVisible, isBangla) {
        if (transactions.isEmpty()) {
            if (isBangla) "মাসিক ব্যয়ের ব্যক্তিগত পরামর্শ পেতে লেনদেন যোগ করুন।"
            else "Add transactions to unlock personalized monthly spending insights."
        } else {
            val (refYear, refMonth) = FinancialIntegrityValidator.resolveActiveYearMonth()
            val prevCal = FinancialIntegrityValidator.resolveActiveCalendar().apply {
                set(Calendar.YEAR, refYear)
                set(Calendar.MONTH, refMonth)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -1)
            }
            val prevYear = prevCal.get(Calendar.YEAR)
            val prevMonth = prevCal.get(Calendar.MONTH)

            val thisMonthExpenses = transactions.filter {
                FinancialIntegrityValidator.isEligibleExpense(it) &&
                    FinancialIntegrityValidator.isInYearMonth(it.timestamp, refYear, refMonth)
            }
            val thisExpenseTotal = thisMonthExpenses.sumOf { it.amount }
            val lastExpenseTotal = transactions.filter {
                FinancialIntegrityValidator.isEligibleExpense(it) &&
                    FinancialIntegrityValidator.isInYearMonth(it.timestamp, prevYear, prevMonth)
            }.sumOf { it.amount }

            val topCategory = thisMonthExpenses
                .groupBy { it.category }
                .mapValues { it.value.sumOf { tx -> tx.amount } }
                .maxByOrNull { it.value }

            when {
                lastExpenseTotal > 0.0 && thisExpenseTotal > 0.0 -> {
                    val deltaPct = (((thisExpenseTotal - lastExpenseTotal) / lastExpenseTotal) * 100).toInt()
                    if (deltaPct <= 0) {
                        val absPct = kotlin.math.abs(deltaPct)
                        if (isBangla) "দারুণ অগ্রগতি! গত মাসের তুলনায় ব্যয় $absPct% কম হয়েছে।"
                        else "Great job! You're spending $absPct% less than last month."
                    } else {
                        if (isBangla) "গত মাসের তুলনায় এই মাসে ব্যয় $deltaPct% বেশি হয়েছে।"
                        else "Spending is up $deltaPct% compared to last month so far."
                    }
                }
                topCategory != null && thisExpenseTotal > 0.0 -> {
                    val sharePct = ((topCategory.value / thisExpenseTotal) * 100).toInt().coerceIn(1, 100)
                    val formattedAmt = if (isBalanceVisible) CurrencyFormatter.format(topCategory.value, currencySymbol) else "••••••"
                    if (isBangla) {
                        "এই মাসে সর্বোচ্চ ব্যয় ${topCategory.key} ($formattedAmt, মোট ব্যয়ের $sharePct%)।"
                    } else {
                        "${topCategory.key} leads this month's spending at $formattedAmt ($sharePct% of expenses)."
                    }
                }
                else -> {
                    if (isBangla) "এই মাসে ব্যয় বিশ্লেষণের জন্য আরও লেনদেন যোগ করুন।"
                    else "Log an expense this month to highlight your top spending pattern."
                }
            }
        }
    }

    TranslucentCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .padding(top = AppSpacing.sectionGap)
            .testTag("home_section_smart_insights"),
        isDarkTheme = isDarkTheme,
        onClick = { showSpendingReportSheet = true }
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = AppSpacing.cardPaddingHorizontal,
                vertical = AppSpacing.cardPaddingVertical
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = if (isBangla) "স্মার্ট অন্তর্দৃষ্টি" else "SMART INSIGHT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontSize = 10.sp
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = insightText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }
    }

    if (showSpendingReportSheet) {
        com.example.ui.screens.insights.SpendingIntelligenceReportSheet(
            transactions = transactions,
            budgets = budgets,
            currencySymbol = currencySymbol,
            language = language,
            isBalanceVisible = isBalanceVisible,
            onDismiss = { showSpendingReportSheet = false }
        )
    }
}

private data class HomeUpcomingBillItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val isCreditCard: Boolean,
    val accountId: String? = null,
    val accentColor: Color? = null
)

@Composable
private fun UpcomingBillsSection(
    debts: List<DebtEntity>,
    accounts: List<AccountEntity> = emptyList(),
    creditCardBalances: Map<String, Double> = emptyMap(),
    currencySymbol: String,
    isBalanceVisible: Boolean = true,
    isBangla: Boolean,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    onManageDebtsClick: () -> Unit,
    onAccountClick: (String) -> Unit = {},
    onAddDebtClick: () -> Unit
) {
    val isDark = isDarkTheme
    val language = if (isBangla) com.example.data.model.AppLanguage.BANGLA else com.example.data.model.AppLanguage.ENGLISH
    val upcomingBills = remember(debts, accounts, creditCardBalances, isBangla) {
        val creditCardBills = accounts
            .filter {
                !it.isHidden &&
                    it.type == AccountType.CREDIT_CARD &&
                    (it.paymentDueDate.isNotBlank() || it.balance < 0.0 || it.minPayment > 0.0 || (creditCardBalances[it.id] ?: 0.0) > 0.0)
            }
            .mapNotNull { cc ->
                val rawOutstanding = creditCardBalances[cc.id]
                    ?: com.example.data.repository.CardLedgerHelper.computeCreditCardOutstanding(cc.balance)
                val outstanding = if (rawOutstanding.isFinite()) rawOutstanding else 0.0
                if (outstanding <= 0.0) return@mapNotNull null
                val dueLabel = if (cc.paymentDueDate.isNotBlank()) {
                    if (isBangla) "বিল তারিখ: ${cc.paymentDueDate}" else "Card bill · Due ${cc.paymentDueDate}"
                } else {
                    if (isBangla) "ক্রেডিট কার্ড বিল" else "Credit card payment due"
                }
                HomeUpcomingBillItem(
                    id = "cc_${cc.id}",
                    title = cc.name,
                    subtitle = dueLabel,
                    amount = outstanding,
                    isCreditCard = true,
                    accountId = cc.id,
                    accentColor = resolveAccountCardColor(cc)
                )
            }

        val debtBills = debts
            .filter { it.type == DebtType.BORROWED && !it.isSettled && it.amount.isFinite() && it.amount > 0.0 }
            .map { debt ->
                val dueStr = debt.resolvedDueDateStr(language)
                val subtitle = if (dueStr.isNotBlank()) {
                    if (isBangla) "পরিশোধের তারিখ: $dueStr" else "Due: $dueStr"
                } else {
                    if (isBangla) "পরিশোধযোগ্য ঋণ" else "Payable loan due"
                }
                HomeUpcomingBillItem(
                    id = "debt_${debt.id}",
                    title = debt.personName,
                    subtitle = subtitle,
                    amount = debt.amount,
                    isCreditCard = false
                )
            }

        (creditCardBills + debtBills).filter { it.amount > 0.0 }.take(3)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AppSpacing.sectionGap)
            .testTag("home_section_bills")
    ) {
        SectionHeader(
            title = if (isBangla) "আসন্ন বিলসমূহ" else "Upcoming bills",
            actionText = if (isBangla) "সকল দেখুন" else "See all",
            onActionClick = onManageDebtsClick
        )
        if (upcomingBills.isEmpty()) {
            TranslucentCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.screenHorizontal),
                cornerRadius = BentoCardDefaults.CornerRadius,
                isDarkTheme = isDarkTheme
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = AppSpacing.cardPaddingHorizontal,
                            vertical = AppSpacing.cardPaddingVertical
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (isBangla) "কোনো আসন্ন বিল বকেয়া নেই" else "No upcoming bills due",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (isBangla) "সব বিল পরিশোধিত আছে" else "You're all caught up for now",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            )
                        }
                    }
                    Text(
                        text = if (isBangla) "+ যোগ করুন" else "+ Add",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (isDark) androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primary, Color.White, 0.30f) else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier
                            .clickable { onAddDebtClick() }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    )
                }
            }
        } else {
            TranslucentCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.screenHorizontal),
                cornerRadius = BentoCardDefaults.CornerRadius,
                isDarkTheme = isDarkTheme
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = AppSpacing.cardPaddingHorizontal,
                            vertical = AppSpacing.cardPaddingVertical
                        ),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                ) {
                    upcomingBills.forEach { bill ->
                        val itemIconColor = if (bill.isCreditCard) {
                            val raw = bill.accentColor ?: Color(0xFFD97706)
                            when {
                                isDark && raw.luminance() < 0.12f -> lerp(raw, Color.White, 0.40f)
                                !isDark && raw.luminance() > 0.65f -> lerp(raw, Color(0xFF334155), 0.50f)
                                else -> raw
                            }
                        } else {
                            semanticExpenseColor(isDark)
                        }
                        val amountColor = if (bill.amount > 0.0) {
                            semanticExpenseColor(isDark)
                        } else {
                            if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (bill.isCreditCard && bill.accountId != null) {
                                        onAccountClick(bill.accountId)
                                    } else {
                                        onManageDebtsClick()
                                    }
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = itemIconColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (bill.isCreditCard) Icons.Default.CreditCard else Icons.Default.ReceiptLong,
                                            contentDescription = null,
                                            tint = itemIconColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = bill.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = bill.subtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                            fontSize = 11.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            val amountText = if (isBalanceVisible) {
                                CurrencyFormatter.format(bill.amount, currencySymbol, language = language)
                            } else {
                                "••••••"
                            }
                            Text(
                                text = amountText,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = bilingualFontFamily(amountText, OutfitFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = amountColor,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSavingsGoalsSection(
    goals: List<SavingsGoalEntity>,
    currencySymbol: String,
    isBalanceVisible: Boolean = true,
    isBangla: Boolean,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    progressPlayedMap: MutableMap<String, Boolean>? = null,
    onSeeAllClick: () -> Unit,
    onAddGoalClick: () -> Unit,
    onGoalClick: (SavingsGoalEntity) -> Unit = { onSeeAllClick() }
) {
    val isDark = isDarkTheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = AppSpacing.sectionGap)
            .testTag("home_section_savings")
    ) {
        SectionHeader(
            title = if (isBangla) "সঞ্চয় লক্ষ্য" else "Savings goals",
            actionText = if (isBangla) "সকল দেখুন" else "See all",
            onActionClick = onSeeAllClick
        )
        if (goals.isEmpty()) {
            TranslucentCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.screenHorizontal),
                cornerRadius = BentoCardDefaults.CornerRadius,
                isDarkTheme = isDarkTheme
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = AppSpacing.cardPaddingHorizontal,
                            vertical = AppSpacing.cardPaddingVertical
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = IncomeGreen.copy(alpha = 0.12f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = null,
                                    tint = IncomeGreen,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .emptyStateIllustrationDrift(amplitudeDp = 4.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (isBangla) "কোনো সক্রিয় সঞ্চয় লক্ষ্য নেই" else "No active savings goals",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (isBangla) "নতুন সঞ্চয় লক্ষ্য নির্ধারণ করুন" else "Create a goal to stay on track",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            )
                        }
                    }
                    Text(
                        text = if (isBangla) "+ লক্ষ্য" else "+ New goal",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (isDark) androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primary, Color.White, 0.30f) else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier
                            .clickable { onAddGoalClick() }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = AppSpacing.screenHorizontal),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
            ) {
                goals.take(2).forEach { goal ->
                    TranslucentCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = BentoCardDefaults.CompactCornerRadius,
                        isDarkTheme = isDarkTheme,
                        onClick = { onGoalClick(goal) }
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
                                    text = goal.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val progressPercent = if (goal.targetAmount > 0) ((goal.savedAmount / goal.targetAmount) * 100).toInt() else 0
                                Text(
                                    text = if (isBangla) CurrencyFormatter.convertToBanglaDigits("$progressPercent%") else "$progressPercent%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.heroElementSharedBounds(
                                        key = "goal_pct_${goal.id}",
                                        cornerRadius = 8.dp
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(AppSpacing.progressGap))
                            val progress = if (goal.targetAmount > 0) (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
                            val animatedGoalProgress = rememberOneTimeAnimatedProgress(
                                targetProgress = progress,
                                key = "home_goal_${goal.id}",
                                playedRegistry = progressPlayedMap,
                                durationMillis = 550
                            )
                            LinearProgressIndicator(
                                progress = { animatedGoalProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .heroElementSharedBounds(
                                        key = "goal_progress_${goal.id}",
                                        cornerRadius = 4.dp
                                    ),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            )
                            Spacer(modifier = Modifier.height(AppSpacing.progressGap))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val savedFormatted = if (isBalanceVisible) CurrencyFormatter.format(goal.savedAmount, currencySymbol) else "••••••"
                                val targetFormatted = if (isBalanceVisible) CurrencyFormatter.format(goal.targetAmount, currencySymbol) else "••••••"
                                Text(
                                    text = if (isBangla) "$savedFormatted সঞ্চিত" else "$savedFormatted saved",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                )
                                Text(
                                    text = if (isBangla) "লক্ষ্য: $targetFormatted" else "Target: $targetFormatted",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpendingStreakSection(
    transactions: List<TransactionEntity> = emptyList(),
    budgets: List<BudgetEntity> = emptyList(),
    currencySymbol: String,
    isBalanceVisible: Boolean = true,
    isBangla: Boolean,
    isDarkTheme: Boolean = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f),
    onDetailsClick: () -> Unit
) {
    val isDark = isDarkTheme
    val language = if (isBangla) com.example.data.model.AppLanguage.BANGLA else com.example.data.model.AppLanguage.ENGLISH
    val summary = remember(transactions, budgets) {
        computeSpendingStreakSummary(transactions, budgets)
    }

    val streakDays = summary.currentStreak
    val badgeLabel = formatStreakDurationLabel(streakDays, isBangla)
    val streakTitle = if (isBangla) "ব্যয় নিয়ন্ত্রণ স্ট্রিক" else "Spending streak"
    val subtitleText = when {
        !summary.hasExpenses -> if (isBangla) "দৈনিক গড় ব্যয়ের নিচে থাকার দিন দেখতে ব্যয় যোগ করুন" else "Log expenses to track days under your daily average"
        streakDays > 0 -> if (isBangla) "টানা $badgeLabel দৈনিক ব্যয়ের গড়ের নিচে" else "$badgeLabel under your daily average"
        else -> if (isBangla) "আজকের ব্যয় দৈনিক গড়ের উপরে ছিল" else "Today's spending went above your daily average"
    }
    val dailyAvgText = if (summary.hasExpenses) {
        val avgAmount = if (isBalanceVisible) {
            CurrencyFormatter.format(summary.dailyAverage, currencySymbol, language = language)
        } else {
            "••••••"
        }
        if (isBangla) "দৈনিক গড়: $avgAmount" else "Daily avg: $avgAmount"
    } else {
        null
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryTint = if (isDark) lerp(primaryColor, Color.White, 0.28f) else primaryColor

    TranslucentCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.screenHorizontal)
            .padding(top = AppSpacing.sectionGap)
            .testTag("home_section_spending_streak"),
        cornerRadius = BentoCardDefaults.CornerRadius,
        isDarkTheme = isDarkTheme,
        onClick = onDetailsClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = AppSpacing.cardPaddingHorizontal,
                    vertical = AppSpacing.cardPaddingVertical
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.rowGap)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDark) Color(0xFFFB923C).copy(alpha = 0.18f) else Color(0xFFFFEDD5),
                border = BorderStroke(
                    0.75.dp,
                    if (isDark) Color(0xFFFB923C).copy(alpha = 0.28f) else Color(0xFFFED7AA)
                ),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "🔥",
                        fontSize = 20.sp,
                        modifier = Modifier.emptyStateIllustrationDrift(
                            enabled = !summary.hasExpenses,
                            amplitudeDp = 4.dp
                        )
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = streakTitle,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = bilingualFontFamily(streakTitle, OutfitFontFamily),
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = bilingualFontFamily(subtitleText, OutfitFontFamily),
                        color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f),
                        fontSize = 12.sp
                    )
                )
                if (dailyAvgText != null) {
                    Text(
                        text = dailyAvgText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = bilingualFontFamily(dailyAvgText, OutfitFontFamily),
                            color = if (isDark) Color(0xFF94A3B8).copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = primaryColor.copy(alpha = if (isDark) 0.20f else 0.10f),
                modifier = Modifier.padding(start = 0.dp)
            ) {
                Text(
                    text = badgeLabel,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = bilingualFontFamily(badgeLabel, OutfitFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = primaryTint,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

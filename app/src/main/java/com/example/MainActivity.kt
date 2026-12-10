package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.example.ui.navigation.LocalNavAnimatedVisibilityScope
import com.example.ui.navigation.LocalSharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.data.model.TransactionType
import com.example.ui.util.CurrencyFormatter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.material3.ripple
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.FrostedBackdropState
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.LocalFrostedBackdropState
import com.example.ui.components.crystalOuterShadow
import com.example.ui.components.rememberReducedMotionEnabled
import com.example.ui.theme.CrystalAquaDeep
import com.example.ui.theme.CrystalSkyCyan
import com.example.ui.theme.CrystalSkyCyanBright
import com.example.ui.theme.CrystalSkyCyanDeep
import com.example.ui.theme.CrystalSkyCyanLightText
import com.example.ui.theme.isRoyalIndigoSignature
import com.example.data.model.BackgroundTextureOption
import com.example.data.model.ThemeColorOption
import com.example.data.model.ThemeMode
import com.example.ui.MainTab
import com.example.ui.MainViewModel
import com.example.ui.SubScreen
import com.example.ui.navigation.rememberScreenLazyListState
import com.example.ui.components.CrystalLiquidSnackbarHost
import com.example.ui.components.HomeOnboardingSpotlightOverlay
import com.example.ui.components.HomeSpotlightRegistry
import com.example.ui.components.HomeSpotlightTarget
import com.example.ui.components.LocalHomeSpotlightRegistry
import com.example.ui.components.VoiceTransactionDialog
import com.example.ui.components.WhatsNewLaunchDialog
import com.example.ui.components.homeSpotlightTarget
import com.example.ui.screens.accounts.AccountDetailScreen
import com.example.ui.screens.accounts.AccountsScreen
import com.example.ui.screens.accounts.EditAccountScreen
import com.example.ui.screens.activity.ActivityScreen
import com.example.ui.screens.activity.FilteredReportsScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.insights.InsightsScreen
import com.example.ui.screens.plan.PlanScreen
import androidx.activity.compose.BackHandler
import com.example.data.model.AppLanguage
import com.example.ui.util.AppStrings
import com.example.ui.screens.plan.AddDebtScreen
import com.example.ui.screens.plan.AllSavingsGoalsScreen
import com.example.ui.screens.plan.DebtDetailsScreen
import com.example.ui.screens.plan.GoalDetailsScreen
import com.example.ui.screens.plan.ManageDebtsScreen
import com.example.ui.screens.plan.UpcomingBillsScreen
import com.example.ui.screens.plan.NewSavingsGoalScreen
import com.example.ui.screens.plan.CalendarScreen
import com.example.ui.screens.plan.CurrencyConverterScreen
import com.example.ui.screens.plan.IncomeTrackerScreen
import com.example.ui.screens.plan.MonthlyRecapScreen
import com.example.ui.screens.plan.SpendingComparisonScreen
import com.example.ui.screens.plan.AddDebtTransactionScreen
import com.example.ui.screens.plan.AddEditSavingsInstrumentScreen
import com.example.ui.screens.plan.SavingsDetailScreen
import com.example.ui.screens.plan.TotalSavingsScreen
import com.example.ui.screens.settings.AboutScreen
import com.example.ui.screens.settings.CategoriesScreen
import com.example.ui.screens.settings.CurrencySelectionScreen
import com.example.ui.screens.settings.ProfileSettingsScreen
import com.example.ui.screens.settings.ProfileScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.ThemeScreen
import com.example.ui.screens.settings.NotificationManagerScreen
import com.example.ui.screens.settings.WhatsNewScreen
import com.example.ui.screens.settings.WidgetSettingsScreen
import com.example.ui.screens.notifications.NotificationsScreen
import com.example.ui.screens.transaction.AddTransactionScreen
import com.example.ui.screens.backup.BackupRestoreScreen
import com.example.ui.screens.splash.SplashScreen
import com.example.ui.components.BackupRestoreModal
import com.example.ui.components.UpdateDialog
import com.example.ui.theme.LocalPrimaryCtaGradient
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MyWalletBackground
import com.example.ui.theme.MyWalletTheme
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.bilingualFontFamily
import com.example.ui.util.AppHaptics
import com.example.ui.util.LocalHapticsEnabled

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Lock
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.data.notification.NotificationHelper
import com.example.data.notification.NotificationStore
import com.example.ui.screens.notifications.NotificationDestinationType
import com.example.ui.screens.notifications.generateRealNotifications
import androidx.credentials.CredentialManager
import com.example.ui.auth.AuthManager
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    private var pendingNotificationIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
        }
        configureAppCheck(this, intent)
        NotificationHelper.createNotificationChannel(this)
        NotificationHelper.subscribeToAppUpdatesTopic()
        pendingNotificationIntent = intent
        enableEdgeToEdge()
        setContent {
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            var hasSkippedAuth by remember { mutableStateOf(false) }
            var showSplash by rememberSaveable { mutableStateOf(true) }
            val mainViewModel: MainViewModel = viewModel()

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    val newUser = auth.currentUser
                    val wasUnauthenticated = currentUser == null
                    currentUser = newUser
                    if (newUser != null) {
                        hasSkippedAuth = false
                        if (wasUnauthenticated) {
                            mainViewModel.onUserSignedIn()
                        }
                    }
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose {
                    Firebase.auth.removeAuthStateListener(listener)
                }
            }

            LaunchedEffect(Unit) {
                AuthManager.attemptAutoSignIn(
                    context = this@MainActivity,
                    credentialManager = CredentialManager.create(this@MainActivity),
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                        mainViewModel.onUserSignedIn()
                    },
                    onUnauthenticated = { },
                    scope = this
                )
            }

            LaunchedEffect(pendingNotificationIntent) {
                pendingNotificationIntent?.let { incomingIntent ->
                    handleNotificationIntent(incomingIntent, mainViewModel)
                    pendingNotificationIntent = null
                }
            }

            val settings by mainViewModel.settings.collectAsState()
            val themeMode = settings?.themeMode ?: ThemeMode.AUTO
            val themeColor = settings?.themeColor ?: ThemeColorOption.ROYAL_INDIGO
            val backgroundTexture = settings?.backgroundTexture ?: BackgroundTextureOption.AURORA
            val language = settings?.language ?: AppLanguage.ENGLISH
            val isDark = when (themeMode) {
                ThemeMode.AUTO -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                onDispose {}
            }

            val user = currentUser
            MyWalletTheme(
                themeMode = themeMode,
                themeColor = themeColor,
                language = language
            ) {
                AnimatedContent(
                    targetState = showSplash,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(durationMillis = 220)) togetherWith
                            fadeOut(animationSpec = tween(durationMillis = 220))
                    },
                    label = "app_splash_transition"
                ) { isSplashVisible ->
                    if (isSplashVisible) {
                        SplashScreen(
                            themeColor = themeColor,
                            isDark = isDark,
                            language = language,
                            onSplashFinished = { showSplash = false }
                        )
                    } else if (user == null && !hasSkippedAuth) {
                        AuthScreen(
                            onAuthSuccess = {
                                currentUser = Firebase.auth.currentUser
                                mainViewModel.onUserSignedIn()
                            },
                            onSkip = {
                                hasSkippedAuth = true
                            },
                            viewModel = mainViewModel
                        )
                    } else {
                        MyWalletBackground(
                            texture = backgroundTexture,
                            themeColor = themeColor,
                            isDark = isDark
                        ) {
                            MyWalletApp(viewModel = mainViewModel)
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingNotificationIntent = intent
    }

    private fun handleNotificationIntent(intent: Intent, viewModel: MainViewModel) {
        val widgetAction = intent.getStringExtra(com.example.widget.FinanceWidgetContracts.EXTRA_WIDGET_ACTION)
        if (!widgetAction.isNullOrBlank()) {
            val txId = intent.getStringExtra(com.example.widget.FinanceWidgetContracts.EXTRA_WIDGET_TRANSACTION_ID)
            intent.removeExtra(com.example.widget.FinanceWidgetContracts.EXTRA_WIDGET_ACTION)
            intent.removeExtra(com.example.widget.FinanceWidgetContracts.EXTRA_WIDGET_TRANSACTION_ID)
            viewModel.handleWidgetAction(widgetAction, txId)
            return
        }

        if (intent.getBooleanExtra(NotificationHelper.EXTRA_IS_UPDATE_NOTIFICATION, false)) {
            NotificationHelper.cancelUpdateNotification(this)
            viewModel.showUpdateDialog()
            intent.removeExtra(NotificationHelper.EXTRA_IS_UPDATE_NOTIFICATION)
            return
        }

        val pushType = intent.getStringExtra("type")
        val versionTag = intent.getStringExtra("version_tag")
        if (pushType.equals(NotificationHelper.FCM_TYPE_APP_UPDATE, ignoreCase = true) ||
            !versionTag.isNullOrBlank()
        ) {
            NotificationHelper.cancelUpdateNotification(this)
            viewModel.handleUpdatePushNotification(versionTag)
            intent.removeExtra("type")
            intent.removeExtra("version_tag")
            intent.removeExtra("title")
            intent.removeExtra("body")
            return
        }

        val notifId = intent.getStringExtra(NotificationHelper.EXTRA_NOTIFICATION_ID) ?: return
        val destTypeStr = intent.getStringExtra(NotificationHelper.EXTRA_DESTINATION_TYPE) ?: return
        val entityId = intent.getStringExtra(NotificationHelper.EXTRA_TARGET_ENTITY_ID)
        val searchQuery = intent.getStringExtra(NotificationHelper.EXTRA_TARGET_SEARCH_QUERY)
        val amount = intent.getDoubleExtra(NotificationHelper.EXTRA_TARGET_AMOUNT, 0.0)

        // Mark as read & dismiss from persistent store so it vanishes from in-app list immediately
        viewModel.notificationStore.markAsRead(notifId)
        viewModel.notificationStore.dismissNotification(notifId)
        NotificationHelper.cancelNotification(this, notifId)

        val destType = try {
            NotificationDestinationType.valueOf(destTypeStr)
        } catch (_: Exception) {
            NotificationDestinationType.GENERAL
        }

        viewModel.navigateToNotificationDestination(destType, entityId, searchQuery, amount)
        intent.removeExtra(NotificationHelper.EXTRA_NOTIFICATION_ID)
    }
}

@Composable
fun MyWalletApp(viewModel: MainViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    val isVoiceDialogVisible by viewModel.isVoiceDialogVisible.collectAsState()
    val notificationMessage by viewModel.userNotificationMessage.collectAsState()
    val insightsSelectedCategory by viewModel.insightsSelectedCategory.collectAsState()

    val context = androidx.compose.ui.platform.LocalContext.current
    val budgets by viewModel.budgets.collectAsState()
    val debts by viewModel.debts.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val savingsGoals by viewModel.savingsGoals.collectAsState()
    val storeUpdates by NotificationStore.updates.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val widgetSettings by viewModel.widgetSettings.collectAsState()

    // Android 13+ (API 33+) Notification runtime permission launcher
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            runCatching {
                val notifs = generateRealNotifications(
                    budgets = budgets,
                    debts = debts,
                    accounts = accounts,
                    transactions = transactions,
                    currencySymbol = settings?.currencySymbol ?: "৳",
                    language = settings?.language ?: AppLanguage.ENGLISH,
                    notificationStore = viewModel.notificationStore,
                    extendedSettings = extendedSettings
                )
                NotificationHelper.syncSystemNotifications(
                    context = context,
                    notifications = notifs,
                    isBn = settings?.language == AppLanguage.BANGLA,
                    enabled = extendedSettings.notificationsEnabled && (settings?.notificationsEnabled ?: true)
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.checkForUpdatesOnLaunch(forceRemoteCheck = false)
        viewModel.checkWhatsNewOnLaunch()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                try {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } catch (_: Exception) {
                }
            }
        }
    }

    // Sync Android system notifications whenever relevant financial data or settings change
    LaunchedEffect(budgets, debts, accounts, transactions, settings?.notificationsEnabled, settings?.language, storeUpdates, extendedSettings) {
        runCatching {
            val notifs = generateRealNotifications(
                budgets = budgets,
                debts = debts,
                accounts = accounts,
                transactions = transactions,
                currencySymbol = settings?.currencySymbol ?: "৳",
                language = settings?.language ?: AppLanguage.ENGLISH,
                notificationStore = viewModel.notificationStore,
                extendedSettings = extendedSettings
            )
            NotificationHelper.syncSystemNotifications(
                context = context,
                notifications = notifs,
                isBn = settings?.language == AppLanguage.BANGLA,
                enabled = extendedSettings.notificationsEnabled && (settings?.notificationsEnabled ?: true)
            )
        }
    }

    // Keep resizable home-screen finance widgets in sync whenever balances, transactions, or preferences change
    LaunchedEffect(
        accounts,
        transactions,
        debts,
        budgets,
        savingsGoals,
        widgetSettings,
        settings?.currencySymbol,
        settings?.language,
        settings?.themeColor,
        settings?.themeMode
    ) {
        runCatching {
            com.example.widget.FinanceWidgetUpdater.refreshAll(context)
        }
    }

    // Screen Lock enforcement via Android KeyguardManager
    val keyguardManager = remember(context) {
        runCatching { context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager }.getOrNull()
    }
    var isDeviceSecure by remember(keyguardManager) {
        mutableStateOf(runCatching { keyguardManager?.isDeviceSecure == true }.getOrDefault(false))
    }
    var isUnlockedForSession by rememberSaveable { mutableStateOf(!extendedSettings.useScreenLock) }
    var lastStoppedAtMillis by rememberSaveable { mutableStateOf(0L) }
    var hasAutoPromptedLock by rememberSaveable { mutableStateOf(false) }

    val screenLockLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            isUnlockedForSession = true
        }
    }

    val promptDeviceUnlock = {
        @Suppress("DEPRECATION")
        val confirmIntent = runCatching {
            keyguardManager?.createConfirmDeviceCredentialIntent(
                "Hishab Pati Locked",
                "Unlock with your device screen lock to continue"
            )
        }.getOrNull()
        if (confirmIntent != null) {
            try {
                screenLockLauncher.launch(confirmIntent)
            } catch (_: Exception) {
                isUnlockedForSession = true
            }
        } else {
            isUnlockedForSession = true
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, extendedSettings.useScreenLock, keyguardManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lastStoppedAtMillis = System.currentTimeMillis()
                }
                Lifecycle.Event.ON_START -> {
                    val secureNow = runCatching { keyguardManager?.isDeviceSecure == true }.getOrDefault(false)
                    isDeviceSecure = secureNow
                    val now = System.currentTimeMillis()
                    if (extendedSettings.useScreenLock &&
                        secureNow &&
                        lastStoppedAtMillis > 0L &&
                        (now - lastStoppedAtMillis) > 3000L
                    ) {
                        isUnlockedForSession = false
                        hasAutoPromptedLock = false
                    } else if (!secureNow) {
                        isUnlockedForSession = true
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    val secureNow = runCatching { keyguardManager?.isDeviceSecure == true }.getOrDefault(false)
                    isDeviceSecure = secureNow
                    if (!secureNow) {
                        isUnlockedForSession = true
                    }
                    viewModel.clearUpdatePermissionNoticeIfGranted(context)
                    viewModel.refreshWidgetSettingsFromStore()
                    viewModel.checkAndSyncOnAppResume()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // When the user toggles Use Screen Lock on during an active session, keep the current session unlocked
    LaunchedEffect(extendedSettings.useScreenLock) {
        isDeviceSecure = runCatching { keyguardManager?.isDeviceSecure == true }.getOrDefault(false)
        if (!extendedSettings.useScreenLock || !isDeviceSecure) {
            isUnlockedForSession = true
            hasAutoPromptedLock = false
        }
    }

    val canHandleBack = currentSubScreen != SubScreen.NONE ||
            currentTab != MainTab.HOME ||
            (currentTab == MainTab.INSIGHTS && insightsSelectedCategory != null)

    BackHandler(enabled = canHandleBack) {
        viewModel.handleBackPress()
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(notificationMessage) {
        notificationMessage?.let { msg ->
            viewModel.clearNotificationMessage()
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    // SaveableStateHolder + currentSubScreenEntry so switching between Home, Activity, Plan, Insights,
    // and nested SubScreens preserves each screen instance's exact scroll position and state atomically.
    val currentSubScreenEntry by viewModel.currentSubScreenEntry.collectAsState()
    val isLocked = extendedSettings.useScreenLock && isDeviceSecure && !isUnlockedForSession
    val showBottomBar = currentSubScreenEntry == null && !isLocked
    CurrencyFormatter.currentLanguage = settings?.language ?: AppLanguage.ENGLISH

    val existingBackdropState = LocalFrostedBackdropState.current
    val fallbackContentLayer = rememberGraphicsLayer()
    val fallbackBgLayer = rememberGraphicsLayer()
    val frostedBackdropState = existingBackdropState ?: remember(fallbackContentLayer, fallbackBgLayer) {
        FrostedBackdropState(
            graphicsLayer = fallbackContentLayer,
            backgroundGraphicsLayer = fallbackBgLayer
        )
    }

    val navSaveableStateHolder = rememberSaveableStateHolder()
    val homeSpotlightRegistry = remember { HomeSpotlightRegistry() }

    CompositionLocalProvider(
        LocalFrostedBackdropState provides frostedBackdropState,
        LocalHapticsEnabled provides extendedSettings.hapticFeedbackEnabled,
        LocalHomeSpotlightRegistry provides homeSpotlightRegistry
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { CrystalLiquidSnackbarHost(snackbarHostState) },
            bottomBar = {
                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = fadeIn(animationSpec = tween(durationMillis = 220, delayMillis = 180)),
                    exit = fadeOut(animationSpec = tween(durationMillis = 180))
                ) {
                    if (!isLocked) {
                        MyWalletBottomNavigationBar(
                            currentTab = currentTab,
                            language = settings?.language ?: AppLanguage.ENGLISH,
                            onTabSelected = { viewModel.setTab(it) },
                            onAddClick = {
                                viewModel.clearTransactionDraft()
                                viewModel.transactionToEdit.value = null
                                viewModel.newTransactionInitialType.value = TransactionType.EXPENSE
                                viewModel.openSubScreen(SubScreen.ADD_EDIT_TRANSACTION)
                            }
                        )
                    }
                }
            }
        ) { _ ->
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                val reducedMotion = rememberReducedMotionEnabled()
                val rootHostKey = remember(currentSubScreenEntry) {
                    currentSubScreenEntry?.stateKey ?: "MAIN_TABS"
                }
                @OptIn(ExperimentalSharedTransitionApi::class)
                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = rootHostKey,
                        transitionSpec = {
                            val isAccountDetailTransition =
                                targetState.contains(SubScreen.ACCOUNT_DETAIL.name) ||
                                    initialState.contains(SubScreen.ACCOUNT_DETAIL.name)
                            if (reducedMotion) {
                                ContentTransform(
                                    targetContentEnter = fadeIn(tween(1)),
                                    initialContentExit = fadeOut(tween(1)),
                                    targetContentZIndex = 1f,
                                    sizeTransform = null
                                )
                            } else if (isAccountDetailTransition) {
                                (fadeIn(tween(durationMillis = 220)) togetherWith
                                    fadeOut(tween(durationMillis = 180))) using SizeTransform(clip = false)
                            } else {
                                ContentTransform(
                                    targetContentEnter = fadeIn(
                                        animationSpec = tween(durationMillis = 200)
                                    ),
                                    initialContentExit = fadeOut(
                                        animationSpec = tween(durationMillis = 200)
                                    ),
                                    targetContentZIndex = 1f,
                                    sizeTransform = null
                                )
                            }
                        },
                        label = "root_shared_transition_host",
                        modifier = Modifier.fillMaxSize()
                    ) { hostKey ->
                        CompositionLocalProvider(
                            LocalSharedTransitionScope provides this@SharedTransitionLayout,
                            LocalNavAnimatedVisibilityScope provides this@AnimatedContent
                        ) {
                            if (hostKey == "MAIN_TABS") {
                                val tabScopeKey = "TAB:${currentTab.name}"
                                Box(modifier = Modifier.fillMaxSize()) {
                                    navSaveableStateHolder.SaveableStateProvider(tabScopeKey) {
                                        when (currentTab) {
                                            MainTab.HOME -> HomeScreen(
                                                viewModel = viewModel
                                            )
                                            MainTab.ACTIVITY -> ActivityScreen(
                                                viewModel = viewModel
                                            )
                                            MainTab.PLAN -> PlanScreen(
                                                viewModel = viewModel
                                            )
                                            MainTab.INSIGHTS -> InsightsScreen(
                                                viewModel = viewModel
                                            )
                                        }
                                    }
                                }
                            } else {
                                val resolvedSubScreen = remember(hostKey) {
                                    SubScreen.entries.firstOrNull { entry ->
                                        entry != SubScreen.NONE && hostKey.contains(":${entry.name}:")
                                    } ?: SubScreen.NONE
                                }
                                navSaveableStateHolder.SaveableStateProvider(hostKey) {
                                    when (resolvedSubScreen) {
                                        SubScreen.NONE -> Unit
                SubScreen.ACCOUNTS_MANAGEMENT -> {
                    AccountsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.ADD_EDIT_TRANSACTION -> {
                    AddTransactionScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.ADD_EDIT_TRANSACTION) }
                    )
                }
                SubScreen.SETTINGS -> {
                    SettingsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.PROFILE_SETTINGS -> {
                    ProfileScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.CURRENCY_SELECTION -> {
                    CurrencySelectionScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.THEME_SETTINGS -> {
                    ThemeScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.CATEGORIES_MANAGEMENT -> {
                    CategoriesScreen(
                        viewModel = viewModel
                    )
                }
                SubScreen.ACCOUNT_DETAIL -> {
                    AccountDetailScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() },
                        onEditAccount = { acc -> viewModel.openEditAccount(acc) }
                    )
                }
                SubScreen.EDIT_ACCOUNT -> {
                    val accountToEdit by viewModel.accountToEdit.collectAsState()
                    EditAccountScreen(
                        viewModel = viewModel,
                        account = accountToEdit,
                        onBack = { viewModel.closeSubScreen() },
                        onNavigateToAdjustBalance = { acc -> viewModel.openAdjustBalance(acc) }
                    )
                }
                SubScreen.ADJUST_BALANCE -> {
                    val accountForAdjust by viewModel.accountForAdjustBalance.collectAsState()
                    com.example.ui.screens.accounts.AdjustBalanceScreen(
                        viewModel = viewModel,
                        account = accountForAdjust,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.BUDGET_DASHBOARD -> {
                    com.example.ui.screens.plan.BudgetDashboardScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.BUDGET_DASHBOARD) }
                    )
                }
                SubScreen.BUDGET_DETAILS -> {
                    com.example.ui.screens.plan.BudgetDetailsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.BUDGET_DETAILS) }
                    )
                }
                SubScreen.ADD_BUDGET -> {
                    val budgetToEdit by viewModel.budgetToEdit.collectAsState()
                    val defaultIsOverall by viewModel.addBudgetDefaultIsOverall.collectAsState()
                    val defaultCategory by viewModel.addBudgetDefaultCategory.collectAsState()
                    val defaultMonthKey by viewModel.addBudgetDefaultMonthKey.collectAsState()
                    com.example.ui.screens.plan.AddEditBudgetScreen(
                        viewModel = viewModel,
                        initialBudget = budgetToEdit,
                        defaultIsOverall = defaultIsOverall,
                        defaultCategory = defaultCategory,
                        defaultMonthKey = defaultMonthKey,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.UPCOMING_BILLS -> {
                    UpcomingBillsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.UPCOMING_BILLS) }
                    )
                }
                SubScreen.MANAGE_DEBTS -> {
                    ManageDebtsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.MANAGE_DEBTS) }
                    )
                }
                SubScreen.DEBT_DETAILS -> {
                    DebtDetailsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.DEBT_DETAILS) }
                    )
                }
                SubScreen.ADD_DEBT -> {
                    AddDebtScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.ADD_DEBT) }
                    )
                }
                SubScreen.GOAL_DETAILS -> {
                    GoalDetailsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.GOAL_DETAILS) }
                    )
                }
                SubScreen.NEW_SAVINGS_GOAL -> {
                    NewSavingsGoalScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.NEW_SAVINGS_GOAL) }
                    )
                }
                SubScreen.ALL_SAVINGS_GOALS -> {
                    AllSavingsGoalsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.ALL_SAVINGS_GOALS) }
                    )
                }
                SubScreen.TOTAL_SAVINGS -> {
                    TotalSavingsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.TOTAL_SAVINGS) }
                    )
                }
                SubScreen.SAVINGS_ITEM_DETAIL -> {
                    SavingsDetailScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.SAVINGS_ITEM_DETAIL) }
                    )
                }
                SubScreen.ADD_EDIT_SAVINGS -> {
                    AddEditSavingsInstrumentScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.ADD_EDIT_SAVINGS) }
                    )
                }
                SubScreen.CURRENCY_CONVERTER -> {
                    CurrencyConverterScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.MONTHLY_RECAP -> {
                    MonthlyRecapScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.SPENDING_COMPARISON -> {
                    SpendingComparisonScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.INCOME_TRACKER -> {
                    IncomeTrackerScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.CALENDAR -> {
                    CalendarScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.ADD_DEBT_TRANSACTION -> {
                    AddDebtTransactionScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.ADD_DEBT_TRANSACTION) }
                    )
                }
                SubScreen.NOTIFICATIONS -> {
                    NotificationsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.USER_PROFILE -> {
                    ProfileScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.BACKUP_RESTORE -> {
                    BackupRestoreScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.ABOUT -> {
                    AboutScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.WHATS_NEW -> {
                    WhatsNewScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.NOTIFICATION_MANAGER -> {
                    NotificationManagerScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.WIDGET_SETTINGS -> {
                    WidgetSettingsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.FILTERED_REPORTS -> {
                    FilteredReportsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.FILTERED_REPORTS) }
                    )
                }
                            }
                        }
                    }
                }
            }
        }

            if (isLocked) {
                val isDark = LocalIsDarkTheme.current ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
                LaunchedEffect(hasAutoPromptedLock) {
                    if (!hasAutoPromptedLock) {
                        hasAutoPromptedLock = true
                        promptDeviceUnlock()
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("screen_lock_overlay"),
                    color = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF4F6F9)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (isDark) {
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.background,
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                            MaterialTheme.colorScheme.background
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFFF4F6F9),
                                            Color(0xFFEAF0F8),
                                            Color(0xFFF4F6F9)
                                        )
                                    )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp)
                                .widthIn(max = 420.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Refined Frosted Ring Lock Badge with Theme Primary (Royal Indigo signature when Royal Indigo is active)
                            val lockAccent = if (com.example.ui.theme.LocalThemeColorOption.current.isRoyalIndigoSignature()) {
                                Color(0xFF3B38F5)
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .background(lockAccent.copy(alpha = 0.15f))
                                    .border(
                                        width = 1.5.dp,
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                lockAccent.copy(alpha = 0.4f),
                                                lockAccent.copy(alpha = 0.1f)
                                            )
                                        ),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = lockAccent,
                                    modifier = Modifier.size(72.dp),
                                    shadowElevation = 6.dp
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Locked",
                                            tint = Color.White,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(28.dp))

                            Text(
                                text = "Hishab Pati is Locked",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                ),
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Unlock with your device screen lock to securely access your wallets, budgets, and transactions.",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )

                            Spacer(modifier = Modifier.height(36.dp))

                            val unlockCtaGradient = LocalPrimaryCtaGradient.current
                            Button(
                                onClick = { promptDeviceUnlock() },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(0.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(unlockCtaGradient)
                                    .testTag("screen_lock_unlock_button")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LockOpen,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Unlock App",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Secured with Biometric & Device Credential",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        fontSize = 12.sp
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

    // Voice Transaction Entry Dialog
    if (isVoiceDialogVisible && !isLocked) {
        VoiceTransactionDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.isVoiceDialogVisible.value = false }
        )
    }

    // Multi-step Backup & Restore Modal (Preview -> Confirmation -> Restoring -> Result)
    val restoreUiState by viewModel.restoreUiState.collectAsState()
    BackupRestoreModal(
        state = restoreUiState,
        isBangla = settings?.language == AppLanguage.BANGLA,
        currencySymbol = settings?.currencySymbol ?: "৳",
        onSelectMode = { mode -> viewModel.selectRestoreMode(mode) },
        onProceedToConfirm = { viewModel.proceedToRestoreConfirmation() },
        onBackToPreview = { viewModel.backToRestorePreview() },
        onExecuteRestore = { mode -> viewModel.executeRestoreWithMode(mode) },
        onExportFreshBackup = {},
        onPickAnotherFile = { viewModel.cancelRestore() },
        onGoToDashboard = { viewModel.completeRestoreAndGoToDashboard() },
        onDismiss = { viewModel.cancelRestore() }
    )

    // In-App GitHub Release Update Modal
    val updateState by viewModel.updateState.collectAsState()
    val isUpdateDialogVisible by viewModel.isUpdateDialogVisible.collectAsState()
    val updatePermissionNotice by viewModel.updatePermissionNotice.collectAsState()
    UpdateDialog(
        visible = isUpdateDialogVisible,
        state = updateState,
        isBangla = settings?.language == AppLanguage.BANGLA,
        permissionNotice = updatePermissionNotice,
        onUpdateNow = { releaseInfo -> viewModel.startUpdateDownload(releaseInfo) },
        onInstallNow = { apkFile -> viewModel.installUpdate(apkFile, context) },
        onCancelDownload = { fallbackRelease -> viewModel.cancelUpdateDownload(fallbackRelease) },
        onSkipVersion = { version -> viewModel.skipUpdateVersion(version) },
        onRetryCheck = { viewModel.checkForUpdatesManually() },
        onDismiss = { viewModel.dismissUpdateDialog() }
    )

    // One-Time Liquid Glass "What's New" Launch Popup (Current Version Only, after install/upgrade)
    val launchWhatsNewRelease by viewModel.launchWhatsNewRelease.collectAsState()
    val shouldShowLaunchWhatsNew = launchWhatsNewRelease != null &&
        currentTab == MainTab.HOME &&
        currentSubScreenEntry == null &&
        !isLocked &&
        !isUpdateDialogVisible &&
        restoreUiState is com.example.data.backup.RestoreUiState.Idle
    if (shouldShowLaunchWhatsNew) {
        WhatsNewLaunchDialog(
            entry = launchWhatsNewRelease,
            language = settings?.language ?: AppLanguage.ENGLISH,
            onDismiss = { viewModel.dismissLaunchWhatsNewDialog() }
        )
    }

    // Minimal, skippable first-time onboarding spotlight strictly on the Home screen
    val showHomeOnboarding by viewModel.showHomeOnboardingTutorial.collectAsState()
    val shouldShowHomeOnboardingOverlay = showHomeOnboarding &&
        currentTab == MainTab.HOME &&
        currentSubScreenEntry == null &&
        !isLocked &&
        !isVoiceDialogVisible &&
        !isUpdateDialogVisible &&
        launchWhatsNewRelease == null &&
        restoreUiState is com.example.data.backup.RestoreUiState.Idle

    if (shouldShowHomeOnboardingOverlay) {
        HomeOnboardingSpotlightOverlay(
            registry = homeSpotlightRegistry,
            language = settings?.language ?: AppLanguage.ENGLISH,
            onDismissOrComplete = { viewModel.completeOrSkipHomeOnboarding() }
        )
    }
}

private data class NavItem(
    val tab: MainTab,
    val title: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
internal fun MyWalletBottomNavigationBar(
    currentTab: MainTab,
    language: AppLanguage = AppLanguage.ENGLISH,
    onTabSelected: (MainTab) -> Unit,
    onAddClick: () -> Unit
) {
    val items = remember(language) {
        listOf(
            NavItem(MainTab.HOME, AppStrings.t("nav_home", language), Icons.Default.Home, "tab_home"),
            NavItem(MainTab.ACTIVITY, AppStrings.t("nav_activity", language), Icons.AutoMirrored.Filled.ReceiptLong, "tab_activity"),
            NavItem(MainTab.PLAN, AppStrings.t("nav_plan", language), Icons.Default.AccountBalanceWallet, "tab_plan"),
            NavItem(MainTab.INSIGHTS, AppStrings.t("nav_insights", language), Icons.Default.PieChart, "tab_insights")
        )
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val isDark = LocalIsDarkTheme.current ?: (surfaceColor.luminance() < 0.5f)
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val reducedMotion = rememberReducedMotionEnabled()
    val supportsRenderEffectBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val themeColorOption = com.example.ui.theme.LocalThemeColorOption.current
    val isRoyalIndigoTheme = themeColorOption == ThemeColorOption.ROYAL_INDIGO ||
        themeColorOption == ThemeColorOption.INDIGO_NIGHT

    // Translucent scroll-beneath Liquid Glass capsule styling (low blur & crisp see-through translucency)
    val capsuleTintColor = remember(isDark, surfaceContainerHigh, primary, isRoyalIndigoTheme) {
        if (isDark) {
            val darkBase = if (isRoyalIndigoTheme) {
                surfaceContainerHigh
            } else {
                lerp(surfaceContainerHigh, primary, 0.06f)
            }
            darkBase.copy(alpha = 0.16f)
        } else {
            val lightBase = if (isRoyalIndigoTheme) {
                Color.White
            } else {
                lerp(Color.White, primary, 0.035f)
            }
            lightBase.copy(alpha = 0.18f)
        }
    }
    val capsuleOverlayBrush = remember(isDark, primary, surfaceContainerHigh, supportsRenderEffectBlur, isRoyalIndigoTheme) {
        if (isDark) {
            val darkTop = if (isRoyalIndigoTheme) Color(0xFF1E293B) else lerp(surfaceContainerHigh, primary, 0.09f)
            val darkMid = if (isRoyalIndigoTheme) Color(0xFF0F172A) else lerp(surfaceContainerHigh, primary, 0.05f)
            if (supportsRenderEffectBlur) {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to lerp(darkTop, Color.White, 0.10f).copy(alpha = 0.14f),
                        0.38f to darkMid.copy(alpha = 0.07f),
                        0.82f to darkMid.copy(alpha = 0.10f),
                        1.0f to darkTop.copy(alpha = 0.16f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to darkTop.copy(alpha = 0.68f),
                        0.5f to darkMid.copy(alpha = 0.58f),
                        1.0f to darkTop.copy(alpha = 0.66f)
                    )
                )
            }
        } else {
            val lightTop = if (isRoyalIndigoTheme) Color.White else lerp(Color.White, primary, 0.04f)
            val lightMid = if (isRoyalIndigoTheme) Color(0xFFF8FAFC) else lerp(Color(0xFFF8FAFC), primary, 0.05f)
            val lightBottom = if (isRoyalIndigoTheme) Color(0xFFF1F5F9) else lerp(Color(0xFFF1F5F9), primary, 0.06f)
            if (supportsRenderEffectBlur) {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to lightTop.copy(alpha = 0.13f),
                        0.36f to lightMid.copy(alpha = 0.05f),
                        0.78f to lightBottom.copy(alpha = 0.08f),
                        1.0f to lightTop.copy(alpha = 0.13f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to lightTop.copy(alpha = 0.66f),
                        0.5f to lightMid.copy(alpha = 0.56f),
                        1.0f to lightBottom.copy(alpha = 0.64f)
                    )
                )
            }
        }
    }
    val capsuleSheenTopBrush = remember(isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = if (isDark) 0.28f else 0.68f),
                0.08f to Color.White.copy(alpha = if (isDark) 0.08f else 0.20f),
                0.20f to Color.Transparent,
                0.88f to Color.Transparent,
                1.0f to Color.White.copy(alpha = if (isDark) 0.12f else 0.28f)
            )
        )
    }
    val capsuleBorder = remember(isDark, primary) {
        val midRimColor = if (isDark) {
            primary.copy(alpha = 0.28f)
        } else {
            lerp(primary, Color(0xFF64748B), 0.35f).copy(alpha = 0.24f)
        }
        BorderStroke(
            width = 1.35.dp,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = if (isDark) 0.68f else 0.98f),
                    0.24f to Color.White.copy(alpha = if (isDark) 0.24f else 0.56f),
                    0.52f to midRimColor,
                    0.78f to Color.White.copy(alpha = if (isDark) 0.18f else 0.42f),
                    1.0f to Color.White.copy(alpha = if (isDark) 0.44f else 0.88f)
                )
            )
        )
    }
    val capsuleInnerRimBorder = remember(isDark) {
        BorderStroke(
            width = 0.8.dp,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = if (isDark) 0.28f else 0.62f),
                    0.38f to Color.Transparent,
                    1.0f to Color.White.copy(alpha = if (isDark) 0.12f else 0.26f)
                )
            )
        )
    }
    val capsuleOuterShadowColor = remember(isDark) {
        Color.Black.copy(alpha = if (isDark) 0.28f else 0.09f)
    }

    // Reflective Liquid Glass lens styling & fluid spring spec for the active tab's sliding pill indicator
    val activeTabAccent = remember(isDark, primary) {
        if (isDark) lerp(primary, Color.White, 0.28f) else primary
    }
    val pillFillBrush = remember(isDark, primary) {
        if (isDark) {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to lerp(primary, Color.White, 0.28f).copy(alpha = 0.28f),
                    0.50f to primary.copy(alpha = 0.16f),
                    1.0f to primary.copy(alpha = 0.24f)
                )
            )
        } else {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to lerp(Color.White, primary, 0.18f).copy(alpha = 0.54f),
                    0.50f to primary.copy(alpha = 0.11f),
                    1.0f to primary.copy(alpha = 0.18f)
                )
            )
        }
    }
    val pillSheenBrush = remember(isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = if (isDark) 0.20f else 0.52f),
                0.36f to Color.Transparent,
                1.0f to Color.White.copy(alpha = if (isDark) 0.06f else 0.16f)
            )
        )
    }
    val pillBorder = remember(isDark, primary) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = if (isDark) 0.44f else 0.92f),
                    0.50f to primary.copy(alpha = if (isDark) 0.34f else 0.24f),
                    1.0f to Color.White.copy(alpha = if (isDark) 0.24f else 0.64f)
                )
            )
        )
    }
    val animatedTabIndex = remember { Animatable(currentTab.ordinal.toFloat()) }
    var slideStartIndex by remember { mutableFloatStateOf(currentTab.ordinal.toFloat()) }
    var slideTargetIndex by remember { mutableFloatStateOf(currentTab.ordinal.toFloat()) }
    LaunchedEffect(currentTab, reducedMotion) {
        val target = currentTab.ordinal.toFloat()
        slideStartIndex = animatedTabIndex.value
        slideTargetIndex = target
        if (reducedMotion) {
            animatedTabIndex.snapTo(target)
        } else {
            animatedTabIndex.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = 340f
                )
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .navigationBarsPadding()
            .testTag("bottom_nav_container"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Floating scroll-beneath Liquid Glass capsule with continuous GPU-accelerated sliding lens pill
        FrostedGlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(60.dp)
                .crystalOuterShadow(
                    shape = CircleShape,
                    color = capsuleOuterShadowColor,
                    blurSpread = 12.dp,
                    offsetY = 4.dp
                )
                .testTag("bottom_nav_capsule"),
            shape = CircleShape,
            baseBackgroundColor = capsuleTintColor,
            overlayBrush = capsuleOverlayBrush,
            restingTintBrush = capsuleOverlayBrush,
            blurRadius = 4.5.dp,
            glassProgressOverride = 1f,
            border = capsuleBorder
        ) {
            val isRtl = androidx.compose.ui.platform.LocalLayoutDirection.current ==
                androidx.compose.ui.unit.LayoutDirection.Rtl
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(brush = capsuleSheenTopBrush)
                        if (size.width > 0f && size.height > 0f) {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.White.copy(alpha = if (isDark) 0.15f else 0.34f),
                                        0.18f to Color.White.copy(alpha = if (isDark) 0.05f else 0.12f),
                                        0.38f to Color.Transparent,
                                        0.58f to Color.White.copy(alpha = if (isDark) 0.10f else 0.22f),
                                        0.72f to Color.White.copy(alpha = if (isDark) 0.03f else 0.08f),
                                        1.0f to Color.Transparent
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width * 0.82f, size.height)
                                )
                            )
                            val rimInset = 1.dp.toPx()
                            val rimCorner = ((size.height - rimInset * 2f) / 2f).coerceAtLeast(0f)
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.White.copy(alpha = if (isDark) 0.54f else 0.86f),
                                        0.24f to Color.White.copy(alpha = if (isDark) 0.16f else 0.30f),
                                        0.50f to Color.Transparent,
                                        0.76f to Color.White.copy(alpha = if (isDark) 0.12f else 0.24f),
                                        1.0f to Color.White.copy(alpha = if (isDark) 0.36f else 0.66f)
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                ),
                                topLeft = Offset(rimInset, rimInset),
                                size = Size(
                                    (size.width - rimInset * 2f).coerceAtLeast(0f),
                                    (size.height - rimInset * 2f).coerceAtLeast(0f)
                                ),
                                cornerRadius = CornerRadius(rimCorner, rimCorner),
                                style = Stroke(width = 1.35.dp.toPx())
                            )
                        }
                    }
                    .padding(1.35.dp)
                    .border(capsuleInnerRimBorder, CircleShape)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                // Single continuous sliding liquid-glass lens pill behind all 4 tabs (zero-recomposition GPU motion)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(1f / items.size.toFloat())
                        .fillMaxHeight()
                        .graphicsLayer {
                            val currentIdx = animatedTabIndex.value
                            translationX = (if (isRtl) -1f else 1f) * size.width * currentIdx
                            if (!reducedMotion) {
                                val span = abs(slideTargetIndex - slideStartIndex)
                                if (span > 0.05f) {
                                    val progress = (abs(currentIdx - slideStartIndex) / span).coerceIn(0f, 1f)
                                    val stretch = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
                                    scaleX = 1f + 0.065f * stretch
                                    scaleY = 1f - 0.035f * stretch
                                } else {
                                    scaleX = 1f
                                    scaleY = 1f
                                }
                            }
                        }
                        .clip(CircleShape)
                        .background(pillFillBrush)
                        .background(pillSheenBrush)
                        .border(pillBorder, CircleShape)
                        .testTag("bottom_nav_selected_indicator")
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        val selected = currentTab == item.tab
                        val targetTint = if (selected) {
                            activeTabAccent
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.84f else 0.80f)
                        }
                        val contentTint by animateColorAsState(
                            targetValue = targetTint,
                            animationSpec = if (reducedMotion) snap() else tween(
                                durationMillis = 240,
                                easing = FastOutSlowInEasing
                            ),
                            label = "aura_tab_tint_${item.tab.name}"
                        )

                        val tabInteractionSource = remember { MutableInteractionSource() }
                        val isTabPressed by tabInteractionSource.collectIsPressedAsState()
                        val selectionScale by animateFloatAsState(
                            targetValue = if (selected) 1.05f else 0.97f,
                            animationSpec = if (reducedMotion) snap() else spring(
                                dampingRatio = 0.82f,
                                stiffness = 360f
                            ),
                            label = "aura_tab_selection_scale_${item.tab.name}"
                        )
                        val pressScale by animateFloatAsState(
                            targetValue = if (isTabPressed && !reducedMotion) 0.94f else 1f,
                            animationSpec = if (reducedMotion) snap() else spring(
                                dampingRatio = 0.72f,
                                stiffness = 500f
                            ),
                            label = "aura_tab_press_scale_${item.tab.name}"
                        )

                        val tabSpotlightModifier = when (item.tab) {
                            MainTab.ACTIVITY -> Modifier.homeSpotlightTarget(HomeSpotlightTarget.ACTIVITY_TAB)
                            MainTab.PLAN -> Modifier.homeSpotlightTarget(HomeSpotlightTarget.PLAN_TAB)
                            MainTab.INSIGHTS -> Modifier.homeSpotlightTarget(HomeSpotlightTarget.INSIGHTS_TAB)
                            else -> Modifier
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .then(tabSpotlightModifier)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = tabInteractionSource,
                                    indication = null,
                                    onClick = {
                                        if (item.tab != currentTab) {
                                            AppHaptics.performTap(view, hapticsEnabled)
                                            onTabSelected(item.tab)
                                        }
                                    }
                                )
                                .padding(vertical = 3.dp)
                                .testTag(item.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.graphicsLayer {
                                    val combinedScale = selectionScale * pressScale
                                    scaleX = combinedScale
                                    scaleY = combinedScale
                                }
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = contentTint,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = item.title,
                                    fontFamily = bilingualFontFamily(item.title, OutfitFontFamily),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    color = contentTint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Circular 56.dp "+" quick-add FAB with matching scroll-beneath translucent Liquid Glass treatment
        val fabInteractionSource = remember { MutableInteractionSource() }
        val isFabPressed by fabInteractionSource.collectIsPressedAsState()
        val fabScale by animateFloatAsState(
            targetValue = if (isFabPressed && !reducedMotion) 0.92f else 1f,
            animationSpec = spring(
                dampingRatio = 0.65f,
                stiffness = 500f
            ),
            label = "quick_add_fab_press_scale"
        )
        val fabColorSpec = remember(reducedMotion) {
            if (reducedMotion) snap<Color>() else tween<Color>(durationMillis = 260)
        }
        val animatedFabPrimary by animateColorAsState(
            targetValue = primary,
            animationSpec = fabColorSpec,
            label = "quick_add_fab_primary"
        )
        val animatedFabSecondary by animateColorAsState(
            targetValue = secondary,
            animationSpec = fabColorSpec,
            label = "quick_add_fab_secondary"
        )
        val fabTopColor = lerp(lerp(animatedFabPrimary, animatedFabSecondary, 0.25f), Color.White, 0.12f)
        val fabCoreColor = animatedFabPrimary
        val fabDeepColor = lerp(animatedFabPrimary, Color.Black, 0.34f)
        val fabHighlightTint = lerp(animatedFabSecondary, Color.White, 0.42f)
        val fabIconTint by animateColorAsState(
            targetValue = if (fabCoreColor.luminance() > 0.58f) Color(0xFF0F172A) else Color.White,
            animationSpec = fabColorSpec,
            label = "quick_add_fab_icon_tint"
        )
        val fabGlassOverlayBrush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to fabTopColor.copy(alpha = if (supportsRenderEffectBlur) (if (isDark) 0.64f else 0.60f) else 0.88f),
                0.48f to fabCoreColor.copy(alpha = if (supportsRenderEffectBlur) (if (isDark) 0.52f else 0.48f) else 0.82f),
                1.0f to fabDeepColor.copy(alpha = if (supportsRenderEffectBlur) (if (isDark) 0.68f else 0.64f) else 0.90f)
            )
        )
        val fabGlassSheenBrush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = if (isDark) 0.28f else 0.36f),
                0.26f to fabHighlightTint.copy(alpha = 0.13f),
                0.56f to Color.Transparent,
                1.0f to Color.White.copy(alpha = if (isDark) 0.14f else 0.20f)
            )
        )
        val fabRimBorder = BorderStroke(
            width = 1.35.dp,
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = if (isDark) 0.78f else 0.98f),
                    0.32f to fabHighlightTint.copy(alpha = 0.58f),
                    0.68f to fabCoreColor.copy(alpha = 0.34f),
                    1.0f to Color.White.copy(alpha = if (isDark) 0.46f else 0.76f)
                )
            )
        )
        val fabInnerRingBorder = remember(isDark) {
            BorderStroke(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = if (isDark) 0.38f else 0.52f),
                        0.42f to Color.Transparent,
                        1.0f to Color.White.copy(alpha = if (isDark) 0.16f else 0.26f)
                    )
                )
            )
        }
        val fabOuterShadowColor = fabDeepColor.copy(alpha = if (isDark) 0.40f else 0.28f)

        FrostedGlassSurface(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    scaleX = fabScale
                    scaleY = fabScale
                }
                .crystalOuterShadow(
                    shape = CircleShape,
                    color = fabOuterShadowColor,
                    blurSpread = 12.dp,
                    offsetY = 4.dp
                )
                .clickable(
                    interactionSource = fabInteractionSource,
                    indication = ripple(bounded = true, color = fabIconTint),
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        onAddClick()
                    }
                )
                .testTag("floating_add_transaction_button"),
            shape = CircleShape,
            baseBackgroundColor = fabCoreColor.copy(alpha = if (isDark) 0.38f else 0.34f),
            overlayBrush = fabGlassOverlayBrush,
            restingTintBrush = fabGlassOverlayBrush,
            blurRadius = 5.5.dp,
            glassProgressOverride = 1f,
            border = fabRimBorder
        ) {
            // Layered curved-lens catchlight + diagonal sheen + crisp circular edge reflection
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        if (size.minDimension > 0f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (isDark) 0.28f else 0.36f),
                                        fabHighlightTint.copy(alpha = 0.18f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.28f, size.height * 0.20f),
                                    radius = size.minDimension * 0.64f
                                )
                            )
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.White.copy(alpha = if (isDark) 0.18f else 0.24f),
                                        0.28f to Color.Transparent,
                                        0.52f to Color.White.copy(alpha = if (isDark) 0.12f else 0.18f),
                                        0.68f to Color.Transparent,
                                        1.0f to Color.White.copy(alpha = if (isDark) 0.10f else 0.15f)
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                )
                            )
                            val rimStrokePx = 1.3.dp.toPx()
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.White.copy(alpha = if (isDark) 0.64f else 0.84f),
                                        0.28f to fabHighlightTint.copy(alpha = 0.24f),
                                        0.52f to Color.Transparent,
                                        0.76f to Color.White.copy(alpha = if (isDark) 0.14f else 0.24f),
                                        1.0f to Color.White.copy(alpha = if (isDark) 0.40f else 0.58f)
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                ),
                                radius = ((size.minDimension / 2f) - rimStrokePx).coerceAtLeast(0f),
                                style = Stroke(width = rimStrokePx)
                            )
                        }
                    }
                    .background(fabGlassSheenBrush)
                    .padding(1.35.dp)
                    .border(fabInnerRingBorder, CircleShape)
            )
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add Transaction",
                tint = fabIconTint,
                modifier = Modifier.size(27.dp)
            )
        }
    }
}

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
import com.example.ui.components.AppMotionSpecs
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.material3.ripple
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.compose.runtime.rememberCoroutineScope
import com.example.data.local.LiquidGlassConfig
import com.example.data.local.LiquidGlassController
import com.example.data.local.LiquidGlassPreferences
import com.example.data.local.LocalLiquidGlassConfig
import com.example.data.local.LocalLiquidGlassController
import com.example.ui.components.FrostedBackdropState
import com.example.ui.components.FrostedGlassSurface
import com.example.ui.components.LiquidGlassBottomNavPill
import com.example.ui.components.LiquidGlassNavItem
import com.example.ui.components.LocalFrostedBackdropState
import com.example.ui.components.crystalOuterShadow
import com.example.ui.components.pillColoredSoftShadow
import com.example.ui.components.rememberReducedMotionEnabled
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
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
import com.example.ui.screens.home.SpendingStreakScreen
import com.example.ui.screens.insights.FinancialHealthScreen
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
import com.example.ui.screens.plan.EmiCalculatorScreen
import com.example.ui.screens.plan.Rule503020PlannerScreen
import com.example.data.local.AppLockAutoLockOption
import com.example.ui.screens.settings.AboutScreen
import com.example.ui.screens.settings.AppLockOverlay
import com.example.ui.screens.settings.AppLockSettingsScreen
import com.example.ui.screens.settings.CategoriesScreen
import com.example.ui.screens.settings.CurrencySelectionScreen
import com.example.ui.screens.settings.LiquidGlassSettingsScreen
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
import android.view.WindowManager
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
import com.example.data.notification.ReminderScheduler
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
            val extendedSettings by mainViewModel.extendedSettings.collectAsState()
            val themeMode = settings?.themeMode ?: ThemeMode.AUTO
            val themeColor = settings?.themeColor ?: ThemeColorOption.ROYAL_INDIGO
            val backgroundTexture = settings?.backgroundTexture ?: BackgroundTextureOption.AURORA
            val language = settings?.language ?: AppLanguage.ENGLISH
            val categoryCardDesigns = remember(
                extendedSettings.bankCardDesign,
                extendedSettings.creditCardDesign,
                extendedSettings.cashCardDesign,
                extendedSettings.mfsCardDesign
            ) {
                extendedSettings.categoryCardDesigns()
            }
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
                language = language,
                textScale = extendedSettings.textScale,
                categoryCardDesigns = categoryCardDesigns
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

        val openRecordPayment = intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_RECORD_PAYMENT, false) ||
            intent.action == NotificationHelper.ACTION_RECORD_PAYMENT

        viewModel.navigateToNotificationDestination(
            destinationType = destType,
            targetEntityId = entityId,
            targetSearchQuery = searchQuery,
            targetAmount = amount,
            openRecordPayment = openRecordPayment
        )
        intent.removeExtra(NotificationHelper.EXTRA_NOTIFICATION_ID)
        intent.removeExtra(NotificationHelper.EXTRA_OPEN_RECORD_PAYMENT)
    }
}

@Composable
fun MyWalletApp(viewModel: MainViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val currentSubScreen by viewModel.currentSubScreen.collectAsState()
    val isVoiceDialogVisible by viewModel.isVoiceDialogVisible.collectAsState()
    val notificationMessage by viewModel.userNotificationMessage.collectAsState()
    val undoableSnackbarAction by viewModel.undoableSnackbarAction.collectAsState()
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
                ReminderScheduler.sync(context, extendedSettings)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.checkForUpdatesOnLaunch(forceRemoteCheck = false)
        viewModel.checkWhatsNewOnLaunch()
        runCatching { ReminderScheduler.sync(context, extendedSettings) }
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

    // Wire screenshot protection preference to WindowManager FLAG_SECURE
    val screenshotProtectionEnabled = settings?.screenshotProtectionEnabled == true
    LaunchedEffect(screenshotProtectionEnabled, context) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        if (screenshotProtectionEnabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // App Lock enforcement via 4-digit PIN and/or Android KeyguardManager
    val keyguardManager = remember(context) {
        runCatching { context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager }.getOrNull()
    }
    var isDeviceSecure by remember(keyguardManager) {
        mutableStateOf(runCatching { keyguardManager?.isDeviceSecure == true }.getOrDefault(false))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var isActivityResumed by remember(lifecycleOwner) {
        mutableStateOf(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        )
    }
    var isUnlockedForSession by rememberSaveable { mutableStateOf(!extendedSettings.useScreenLock) }
    var lastStoppedAtMillis by rememberSaveable { mutableStateOf(0L) }
    var hasAutoPromptedLock by rememberSaveable { mutableStateOf(false) }
    var isAwaitingDeviceUnlockResult by rememberSaveable { mutableStateOf(false) }

    val screenLockLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isAwaitingDeviceUnlockResult = false
        if (result.resultCode == Activity.RESULT_OK) {
            isUnlockedForSession = true
            lastStoppedAtMillis = 0L
            hasAutoPromptedLock = false
        }
    }

    val promptDeviceUnlock = {
        if (!isAwaitingDeviceUnlockResult) {
            val isBn = settings?.language == AppLanguage.BANGLA
            @Suppress("DEPRECATION")
            val confirmIntent = runCatching {
                keyguardManager?.createConfirmDeviceCredentialIntent(
                    if (isBn) "হিসাব পাতি লক করা আছে" else "Hishab Pati Locked",
                    if (isBn) "চালিয়ে যেতে আপনার ডিভাইস স্ক্রিন লক ব্যবহার করুন" else "Unlock with your device screen lock to continue"
                )
            }.getOrNull()
            if (confirmIntent != null) {
                try {
                    lastStoppedAtMillis = 0L
                    isAwaitingDeviceUnlockResult = true
                    screenLockLauncher.launch(confirmIntent)
                } catch (_: Exception) {
                    isAwaitingDeviceUnlockResult = false
                    if (!extendedSettings.hasAppLockPin) {
                        isUnlockedForSession = true
                    }
                }
            } else if (!extendedSettings.hasAppLockPin) {
                isUnlockedForSession = true
            }
        }
    }

    DisposableEffect(
        lifecycleOwner,
        extendedSettings.useScreenLock,
        extendedSettings.hasAppLockPin,
        extendedSettings.appLockAutoLockOption,
        keyguardManager
    ) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    isActivityResumed = false
                }
                Lifecycle.Event.ON_STOP -> {
                    isActivityResumed = false
                    val isChangingConfig = (context as? Activity)?.isChangingConfigurations == true
                    if (!isAwaitingDeviceUnlockResult && !isChangingConfig) {
                        lastStoppedAtMillis = System.currentTimeMillis()
                        val autoLock = AppLockAutoLockOption.fromKey(extendedSettings.appLockAutoLockOption)
                        val hasLockMethodNow = extendedSettings.hasAppLockPin ||
                            runCatching { keyguardManager?.isDeviceSecure == true }.getOrDefault(false)
                        if (extendedSettings.useScreenLock &&
                            hasLockMethodNow &&
                            autoLock == AppLockAutoLockOption.INSTANT &&
                            !viewModel.widgetSettings.value.hideBalance
                        ) {
                            viewModel.setWidgetHideBalance(true)
                        }
                    }
                }
                Lifecycle.Event.ON_START -> {
                    val secureNow = runCatching { keyguardManager?.isDeviceSecure == true }.getOrDefault(false)
                    isDeviceSecure = secureNow
                    val hasLockMethodNow = extendedSettings.hasAppLockPin || secureNow
                    val autoLock = AppLockAutoLockOption.fromKey(extendedSettings.appLockAutoLockOption)
                    val now = System.currentTimeMillis()
                    if (!isAwaitingDeviceUnlockResult) {
                        val stoppedAt = lastStoppedAtMillis
                        lastStoppedAtMillis = 0L
                        val shouldLockFromTimeout = extendedSettings.useScreenLock &&
                            hasLockMethodNow &&
                            autoLock.timeoutMillis >= 0L &&
                            stoppedAt > 0L &&
                            (now - stoppedAt) >= autoLock.timeoutMillis
                        val returnedToLockedApp = extendedSettings.useScreenLock &&
                            hasLockMethodNow &&
                            !isUnlockedForSession &&
                            stoppedAt > 0L
                        if (shouldLockFromTimeout || returnedToLockedApp) {
                            isUnlockedForSession = false
                            hasAutoPromptedLock = false
                            if (!viewModel.widgetSettings.value.hideBalance) {
                                viewModel.setWidgetHideBalance(true)
                            }
                        } else if (!hasLockMethodNow) {
                            isUnlockedForSession = true
                        }
                    } else if (!hasLockMethodNow) {
                        isUnlockedForSession = true
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    isActivityResumed = true
                    val secureNow = runCatching { keyguardManager?.isDeviceSecure == true }.getOrDefault(false)
                    isDeviceSecure = secureNow
                    if (!extendedSettings.hasAppLockPin && !secureNow) {
                        isUnlockedForSession = true
                    }
                    viewModel.clearUpdatePermissionNoticeIfGranted(context)
                    viewModel.refreshWidgetSettingsFromStore()
                    viewModel.checkAndSyncOnAppResume()
                    runCatching { ReminderScheduler.sync(context, viewModel.extendedSettings.value) }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // When the user toggles App Lock during an active session, keep the current session unlocked
    LaunchedEffect(extendedSettings.useScreenLock, extendedSettings.hasAppLockPin) {
        isDeviceSecure = runCatching { keyguardManager?.isDeviceSecure == true }.getOrDefault(false)
        if (!extendedSettings.useScreenLock || (!extendedSettings.hasAppLockPin && !isDeviceSecure)) {
            isUnlockedForSession = true
            hasAutoPromptedLock = false
        }
    }

    val isLocked = extendedSettings.useScreenLock &&
            (extendedSettings.hasAppLockPin || isDeviceSecure) &&
            !isUnlockedForSession

    val canHandleBack = !isLocked && (
            currentSubScreen != SubScreen.NONE ||
            currentTab != MainTab.HOME ||
            (currentTab == MainTab.INSIGHTS && insightsSelectedCategory != null)
            )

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

    LaunchedEffect(undoableSnackbarAction) {
        undoableSnackbarAction?.let { event ->
            viewModel.clearUndoableSnackbarAction()
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                duration = SnackbarDuration.Indefinite
            )
            if (result == SnackbarResult.ActionPerformed) {
                event.onUndo()
            }
        }
    }

    // SaveableStateHolder + currentSubScreenEntry so switching between Home, Activity, Plan, Insights,
    // and nested SubScreens preserves each screen instance's exact scroll position and state atomically.
    val currentSubScreenEntry by viewModel.currentSubScreenEntry.collectAsState()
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
    val liquidGlassPrefs = remember(context) { LiquidGlassPreferences(context.applicationContext) }
    val persistedGlassConfig by liquidGlassPrefs.configFlow.collectAsState(initial = LiquidGlassConfig())
    var optimisticGlassConfig by remember { mutableStateOf<LiquidGlassConfig?>(null) }
    var pendingGlassRevision by remember { mutableLongStateOf(0L) }
    var savedGlassRevision by remember { mutableLongStateOf(0L) }
    val activeGlassConfig = optimisticGlassConfig ?: persistedGlassConfig
    val latestActiveGlassConfig by rememberUpdatedState(activeGlassConfig)
    val pendingSaveChannel = remember { Channel<Pair<Long, LiquidGlassConfig?>>(Channel.CONFLATED) }

    LaunchedEffect(liquidGlassPrefs) {
        for ((revision, configToSave) in pendingSaveChannel) {
            if (configToSave == null) {
                liquidGlassPrefs.resetToDefault()
            } else {
                liquidGlassPrefs.save(configToSave)
            }
            savedGlassRevision = revision
        }
    }

    LaunchedEffect(persistedGlassConfig, optimisticGlassConfig, savedGlassRevision, pendingGlassRevision) {
        if (optimisticGlassConfig != null &&
            savedGlassRevision >= pendingGlassRevision &&
            persistedGlassConfig == optimisticGlassConfig
        ) {
            optimisticGlassConfig = null
        }
    }

    val liquidGlassController = remember(liquidGlassPrefs, pendingSaveChannel) {
        LiquidGlassController(
            onUpdate = { next ->
                val safe = next.clamped()
                optimisticGlassConfig = safe
                pendingGlassRevision += 1L
                pendingSaveChannel.trySend(pendingGlassRevision to safe)
            },
            onReset = {
                val defaults = LiquidGlassConfig()
                optimisticGlassConfig = defaults
                pendingGlassRevision += 1L
                pendingSaveChannel.trySend(pendingGlassRevision to null)
            },
            onTransform = { transform ->
                val base = optimisticGlassConfig ?: latestActiveGlassConfig
                val safe = transform(base).clamped()
                optimisticGlassConfig = safe
                pendingGlassRevision += 1L
                pendingSaveChannel.trySend(pendingGlassRevision to safe)
            }
        )
    }

    CompositionLocalProvider(
        LocalFrostedBackdropState provides frostedBackdropState,
        LocalHapticsEnabled provides extendedSettings.hapticFeedbackEnabled,
        LocalHomeSpotlightRegistry provides homeSpotlightRegistry,
        LocalLiquidGlassConfig provides activeGlassConfig,
        LocalLiquidGlassController provides liquidGlassController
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
                var navHistory by remember { mutableStateOf<List<String>>(emptyList()) }
                LaunchedEffect(rootHostKey) {
                    navHistory = when {
                        rootHostKey == "MAIN_TABS" -> emptyList()
                        navHistory.contains(rootHostKey) -> navHistory.subList(0, navHistory.indexOf(rootHostKey) + 1).toList()
                        else -> navHistory + rootHostKey
                    }
                }
                @OptIn(ExperimentalSharedTransitionApi::class)
                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = rootHostKey,
                        transitionSpec = {
                            val isHeroSharedTransition =
                                (targetState.contains(SubScreen.ACCOUNT_DETAIL.name) && initialState == "MAIN_TABS") ||
                                    (initialState.contains(SubScreen.ACCOUNT_DETAIL.name) && targetState == "MAIN_TABS") ||
                                    targetState.contains(SubScreen.GOAL_DETAILS.name) ||
                                    initialState.contains(SubScreen.GOAL_DETAILS.name) ||
                                    targetState.contains(SubScreen.DEBT_DETAILS.name) ||
                                    initialState.contains(SubScreen.DEBT_DETAILS.name)
                            if (reducedMotion) {
                                ContentTransform(
                                    targetContentEnter = fadeIn(tween(1)),
                                    initialContentExit = fadeOut(tween(1)),
                                    targetContentZIndex = 1f,
                                    sizeTransform = null
                                )
                            } else if (isHeroSharedTransition) {
                                (fadeIn(
                                    animationSpec = tween(
                                        durationMillis = AppMotionSpecs.HERO_SHARED_MS,
                                        easing = FastOutSlowInEasing
                                    )
                                ) togetherWith fadeOut(
                                    animationSpec = tween(
                                        durationMillis = AppMotionSpecs.HERO_SHARED_MS - 20,
                                        easing = FastOutSlowInEasing
                                    )
                                )) using SizeTransform(clip = false)
                            } else {
                                val isBack = targetState == "MAIN_TABS" ||
                                    (initialState != "MAIN_TABS" && navHistory.contains(targetState))
                                val durationMs = if (isBack) AppMotionSpecs.NAV_BACK_MS else AppMotionSpecs.NAV_FORWARD_MS
                                val enterOffsetFraction = if (isBack) -0.05f else 0.06f
                                val exitOffsetFraction = if (isBack) 0.06f else -0.04f
                                ContentTransform(
                                    targetContentEnter = fadeIn(
                                        animationSpec = tween(
                                            durationMillis = durationMs,
                                            easing = FastOutSlowInEasing
                                        )
                                    ) + slideInHorizontally(
                                        animationSpec = tween(
                                            durationMillis = durationMs,
                                            easing = FastOutSlowInEasing
                                        )
                                    ) { fullWidth -> (fullWidth * enterOffsetFraction).toInt() },
                                    initialContentExit = fadeOut(
                                        animationSpec = tween(
                                            durationMillis = AppMotionSpecs.NAV_EXIT_FADE_MS,
                                            easing = FastOutSlowInEasing
                                        )
                                    ) + slideOutHorizontally(
                                        animationSpec = tween(
                                            durationMillis = durationMs,
                                            easing = FastOutSlowInEasing
                                        )
                                    ) { fullWidth -> (fullWidth * exitOffsetFraction).toInt() },
                                    targetContentZIndex = if (isBack) 0f else 1f,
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
                SubScreen.LIQUID_GLASS_SETTINGS -> {
                    LiquidGlassSettingsScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.CARD_DESIGN_SETTINGS -> {
                    com.example.ui.screens.settings.CardDesignSettingsScreen(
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
                    val detailAccountId = remember(hostKey) {
                        hostKey.substringAfter(":${SubScreen.ACCOUNT_DETAIL.name}:", "")
                            .takeIf { it.isNotBlank() && it != "default" }
                    }
                    val enableSharedCardTransition = remember(hostKey) {
                        !viewModel.hasActiveSubScreenParent()
                    }
                    AccountDetailScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() },
                        onEditAccount = { acc -> viewModel.openEditAccount(acc) },
                        initialAccountId = detailAccountId,
                        enableSharedCardTransition = enableSharedCardTransition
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
                SubScreen.EMI_CALCULATOR -> {
                    EmiCalculatorScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen() }
                    )
                }
                SubScreen.RULE_503020_PLANNER -> {
                    Rule503020PlannerScreen(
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
                SubScreen.APP_LOCK -> {
                    AppLockSettingsScreen(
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
                SubScreen.SPENDING_STREAK -> {
                    SpendingStreakScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.SPENDING_STREAK) }
                    )
                }
                SubScreen.FINANCIAL_HEALTH -> {
                    FinancialHealthScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.closeSubScreen(SubScreen.FINANCIAL_HEALTH) }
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
                BackHandler(enabled = true) {
                    (context as? Activity)?.moveTaskToBack(true)
                }
                LaunchedEffect(
                    isLocked,
                    isActivityResumed,
                    isDeviceSecure,
                    hasAutoPromptedLock,
                    isAwaitingDeviceUnlockResult
                ) {
                    if (isLocked &&
                        isActivityResumed &&
                        isDeviceSecure &&
                        !hasAutoPromptedLock &&
                        !isAwaitingDeviceUnlockResult
                    ) {
                        hasAutoPromptedLock = true
                        promptDeviceUnlock()
                    }
                }
                val lockQuestionIds = remember(extendedSettings.hasSecurityQuestions) {
                    viewModel.getSecurityQuestionIds()
                }
                AppLockOverlay(
                    hasPin = extendedSettings.hasAppLockPin,
                    isDeviceSecure = isDeviceSecure,
                    hasSecurityQuestions = extendedSettings.hasSecurityQuestions,
                    securityQuestionIds = lockQuestionIds,
                    language = settings?.language ?: AppLanguage.ENGLISH,
                    hapticsEnabled = extendedSettings.hapticFeedbackEnabled,
                    isDark = isDark,
                    onVerifyPin = { enteredPin -> viewModel.verifyAppLockPin(enteredPin) },
                    onVerifySecurityAnswers = { answers -> viewModel.verifySecurityAnswers(answers) },
                    onResetPinWithSecurityQuestions = { answers, newPin ->
                        val resetOk = viewModel.resetPinWithSecurityQuestions(answers, newPin)
                        if (resetOk) {
                            val isBn = settings?.language == AppLanguage.BANGLA
                            viewModel.userNotificationMessage.value = if (isBn) {
                                "নতুন পিন সেট করা হয়েছে"
                            } else {
                                "New PIN saved"
                            }
                        }
                        resetOk
                    },
                    onUnlockSuccess = {
                        isUnlockedForSession = true
                        lastStoppedAtMillis = 0L
                        hasAutoPromptedLock = false
                    },
                    onPromptDeviceUnlock = promptDeviceUnlock
                )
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
    val navItems = remember(language) {
        listOf(
            LiquidGlassNavItem(
                id = MainTab.HOME.name,
                title = AppStrings.t("nav_home", language),
                icon = Icons.Default.Home,
                testTag = "tab_home"
            ),
            LiquidGlassNavItem(
                id = MainTab.ACTIVITY.name,
                title = AppStrings.t("nav_activity", language),
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                testTag = "tab_activity",
                spotlightTarget = HomeSpotlightTarget.ACTIVITY_TAB
            ),
            LiquidGlassNavItem(
                id = MainTab.PLAN.name,
                title = AppStrings.t("nav_plan", language),
                icon = Icons.Default.AccountBalanceWallet,
                testTag = "tab_plan",
                spotlightTarget = HomeSpotlightTarget.PLAN_TAB
            ),
            LiquidGlassNavItem(
                id = MainTab.INSIGHTS.name,
                title = AppStrings.t("nav_insights", language),
                icon = Icons.Default.PieChart,
                testTag = "tab_insights",
                spotlightTarget = HomeSpotlightTarget.INSIGHTS_TAB
            )
        )
    }

    LiquidGlassBottomNavPill(
        items = navItems,
        selectedIndex = currentTab.ordinal,
        onItemSelected = { idx ->
            val targetTab = MainTab.entries.getOrNull(idx) ?: return@LiquidGlassBottomNavPill
            onTabSelected(targetTab)
        },
        onAddClick = onAddClick,
        addContentDescription = "Add Transaction",
        addTestTag = "floating_add_transaction_button",
        showBottomEdgeScrim = true,
        applySystemInsetsAndPadding = true
    )
}

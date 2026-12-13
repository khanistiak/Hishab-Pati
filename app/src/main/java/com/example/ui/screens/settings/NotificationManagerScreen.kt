package com.example.ui.screens.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import com.example.ui.components.CompactSwitch
import com.example.ui.components.CompactSwitchAnimationDefaults
import com.example.ui.components.bentoCardDepth
import com.example.ui.components.rememberReducedMotionEnabled
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.CreditPaymentRemindMeOption
import com.example.data.local.UserSettingsPreferences
import com.example.data.model.AppLanguage
import com.example.ui.MainViewModel
import com.example.ui.components.BentoCardDefaults
import com.example.ui.components.ScrollAwareFixedHeader
import com.example.ui.components.recordFrostedBackdrop
import com.example.ui.components.rememberScrollAwareGlassLayout
import com.example.ui.screens.transaction.CategorySelectionSheetStyle
import com.example.ui.screens.transaction.SheetHeaderCircleActionButton
import com.example.ui.util.AppHaptics
import kotlinx.coroutines.launch
import java.util.Locale

private enum class TimePickerTarget {
    NONE,
    BILL_PAYMENTS,
    DAILY_LOGGING
}

/**
 * Checks whether Android system notification permission is currently granted.
 * - On Android 13+ (API 33 / TIRAMISU), checks both `POST_NOTIFICATIONS` runtime permission
 *   and `NotificationManagerCompat.areNotificationsEnabled()`.
 * - On Android 12L and below (API < 33), checks `NotificationManagerCompat.areNotificationsEnabled()`.
 */
fun hasSystemNotificationPermission(
    context: Context,
    sdkInt: Int = Build.VERSION.SDK_INT
): Boolean {
    val runtimeGranted = if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
        try {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } catch (_: Exception) {
            true
        }
    } else {
        true
    }
    val channelEnabled = try {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    } catch (_: Exception) {
        true
    }
    return runtimeGranted && channelEnabled
}

/**
 * Returns true if the current Android version supports and requires the runtime
 * `POST_NOTIFICATIONS` permission prompt.
 */
fun shouldRequestRuntimeNotificationPermission(
    context: Context,
    sdkInt: Int = Build.VERSION.SDK_INT
): Boolean {
    if (sdkInt < Build.VERSION_CODES.TIRAMISU) {
        return false
    }
    return try {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED
    } catch (_: Exception) {
        false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationManagerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    permissionStateOverride: Boolean? = null,
    onRequestPermissionOverride: (() -> Unit)? = null
) {
    BackHandler {
        onBack()
    }

    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsState()
    val extendedSettings by viewModel.extendedSettings.collectAsState()
    val language = settings?.language ?: AppLanguage.ENGLISH
    val isBangla = language == AppLanguage.BANGLA
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val hapticsEnabled = extendedSettings.hapticFeedbackEnabled
    val appNotificationsEnabled = extendedSettings.notificationsEnabled

    var systemPermissionGranted by remember {
        mutableStateOf(permissionStateOverride ?: hasSystemNotificationPermission(context))
    }

    LaunchedEffect(permissionStateOverride) {
        systemPermissionGranted = permissionStateOverride ?: hasSystemNotificationPermission(context)
    }

    DisposableEffect(lifecycleOwner, context, permissionStateOverride) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME || event == Lifecycle.Event.ON_START) {
                if (permissionStateOverride == null) {
                    systemPermissionGranted = hasSystemNotificationPermission(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val nowPermitted = granted && hasSystemNotificationPermission(context)
        systemPermissionGranted = nowPermitted
        if (nowPermitted) {
            viewModel.toggleNotifications(true)
            viewModel.userNotificationMessage.value = if (isBangla) {
                "নোটিফিকেশন অনুমতি প্রদান করা হয়েছে"
            } else {
                "Notifications enabled"
            }
        } else {
            openAppNotificationSettings(context)
        }
    }

    val requestOrOpenPermissionFlow: () -> Unit = {
        if (onRequestPermissionOverride != null) {
            onRequestPermissionOverride()
        } else if (shouldRequestRuntimeNotificationPermission(context)) {
            val launched = runCatching {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }.isSuccess
            if (!launched) {
                openAppNotificationSettings(context)
            }
        } else if (!hasSystemNotificationPermission(context)) {
            openAppNotificationSettings(context)
        } else {
            systemPermissionGranted = true
            viewModel.toggleNotifications(true)
        }
    }

    val areNotificationsActive = systemPermissionGranted && appNotificationsEnabled

    var activeTimePickerTarget by remember { mutableStateOf(TimePickerTarget.NONE) }
    var showRemindMeSheet by remember { mutableStateOf(false) }

    val listState = viewModel.rememberScreenLazyListState(
        screenOverride = com.example.ui.SubScreen.NOTIFICATION_MANAGER
    )
    val scrollLayout = rememberScrollAwareGlassLayout(
        listState = listState,
        defaultHeaderHeight = 58.dp,
        extraTopGap = 4.dp,
        bottomNavClearance = 24.dp
    )

    val billReminderTimeFormatted = remember(
        extendedSettings.billReminderHour,
        extendedSettings.billReminderMinute
    ) {
        UserSettingsPreferences.formatReminderTime(
            hour24 = extendedSettings.billReminderHour,
            minute = extendedSettings.billReminderMinute
        )
    }

    val dailyReminderTimeFormatted = remember(
        extendedSettings.dailyLoggingReminderHour,
        extendedSettings.dailyLoggingReminderMinute
    ) {
        UserSettingsPreferences.formatReminderTime(
            hour24 = extendedSettings.dailyLoggingReminderHour,
            minute = extendedSettings.dailyLoggingReminderMinute
        )
    }

    val remindMeDisplayLabel = remember(extendedSettings.creditPaymentRemindMeOption, isBangla) {
        val opt = CreditPaymentRemindMeOption.fromKey(extendedSettings.creditPaymentRemindMeOption)
        if (isBangla) opt.banglaLabel else opt.englishLabel
    }

    val activeCategoryCount = remember(
        areNotificationsActive,
        extendedSettings.creditPaymentDueReminderEnabled,
        extendedSettings.overdueAlertsEnabled,
        extendedSettings.goalMilestoneAlertsEnabled,
        extendedSettings.borrowLendingAlertsEnabled,
        extendedSettings.dailyLoggingReminderEnabled
    ) {
        if (!areNotificationsActive) {
            0
        } else {
            listOf(
                extendedSettings.creditPaymentDueReminderEnabled,
                extendedSettings.overdueAlertsEnabled,
                extendedSettings.goalMilestoneAlertsEnabled,
                extendedSettings.borrowLendingAlertsEnabled,
                extendedSettings.dailyLoggingReminderEnabled
            ).count { it }
        }
    }

    val primaryIndigo = MaterialTheme.colorScheme.primary
    val overdueRose = Color(0xFFE11D48)
    val goalEmerald = Color(0xFF10B981)
    val borrowViolet = Color(0xFF7C3AED)
    val optionalSlate = Color(0xFF64748B)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("notification_manager_screen")
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .recordFrostedBackdrop(
                    scrollLayout.backdropState,
                    listState,
                    scrollLayout.contentGraphicsLayer
                )
                .testTag("notification_manager_lazy_column"),
            contentPadding = scrollLayout.contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Master Notifications Bento Card
            item(key = "master_notification_control") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    MasterNotificationBentoCard(
                        isBangla = isBangla,
                        isDark = isDark,
                        systemPermissionGranted = systemPermissionGranted,
                        areNotificationsActive = areNotificationsActive,
                        activeCategoryCount = activeCategoryCount,
                        onMasterToggleChanged = { wantEnabled ->
                            AppHaptics.performToggle(view, hapticsEnabled)
                            if (!systemPermissionGranted) {
                                requestOrOpenPermissionFlow()
                            } else {
                                viewModel.toggleNotifications(wantEnabled)
                            }
                        },
                        onGrantPermissionClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            requestOrOpenPermissionFlow()
                        }
                    )
                }
            }

            // 2. BILLS & OVERDUE Group
            item(key = "section_bills_overdue") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BentoSectionLabel(
                        text = if (isBangla) "বিল ও বকেয়া" else "BILLS & OVERDUE"
                    )

                    UnifiedNotificationBentoCard(
                        isDark = isDark,
                        areNotificationsActive = areNotificationsActive,
                        modifier = Modifier.testTag("bento_bills_overdue_card")
                    ) {
                        val billsEnabled = areNotificationsActive &&
                            extendedSettings.creditPaymentDueReminderEnabled

                        // Bills & Payments toggle row
                        NotificationCategoryRow(
                            icon = Icons.Default.CreditCard,
                            iconTint = primaryIndigo,
                            title = if (isBangla) "বিল ও কিস্তি পেমেন্ট" else "Bills & Installments",
                            subtitle = if (isBangla) {
                                "আসন্ন বিল, কিস্তি ও ক্রেডিট কার্ড পরিশোধের অনুস্মারক"
                            } else {
                                "Upcoming bill, installment & credit card due-date reminders"
                            },
                            checked = billsEnabled,
                            enabled = areNotificationsActive,
                            isDark = isDark,
                            testTag = "toggle_credit_payment_due_reminder",
                            onCheckedChange = { checked ->
                                AppHaptics.performToggle(view, hapticsEnabled)
                                viewModel.setCreditPaymentDueReminder(enabled = checked)
                            }
                        )

                        // Inline Lead Time & Reminder Time Bento Pills
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InlineSchedulePill(
                                icon = Icons.Default.Event,
                                label = if (isBangla) "কখন" else "Remind me",
                                value = remindMeDisplayLabel,
                                enabled = billsEnabled,
                                isDark = isDark,
                                accentColor = primaryIndigo,
                                testTag = "row_credit_remind_me",
                                onClick = {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    showRemindMeSheet = true
                                },
                                modifier = Modifier.weight(1.15f)
                            )

                            InlineSchedulePill(
                                icon = Icons.Default.Schedule,
                                label = if (isBangla) "সময়" else "At time",
                                value = billReminderTimeFormatted,
                                enabled = billsEnabled,
                                isDark = isDark,
                                accentColor = primaryIndigo,
                                testTag = "row_bill_reminder_time",
                                onClick = {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    activeTimePickerTarget = TimePickerTarget.BILL_PAYMENTS
                                },
                                modifier = Modifier.weight(0.85f)
                            )
                        }

                        BentoHairlineDivider(isDark = isDark)

                        // Overdue Alerts toggle row
                        NotificationCategoryRow(
                            icon = Icons.Default.WarningAmber,
                            iconTint = overdueRose,
                            title = if (isBangla) "বকেয়া সতর্কতা" else "Overdue Alerts",
                            subtitle = if (isBangla) {
                                "বিল, কিস্তি, কার্ড বা ধারের তারিখ পার হলে সতর্কতা"
                            } else {
                                "Alert when a bill, installment, card, or borrowed due date is overdue"
                            },
                            checked = areNotificationsActive && extendedSettings.overdueAlertsEnabled,
                            enabled = areNotificationsActive,
                            isDark = isDark,
                            testTag = "toggle_overdue_alerts",
                            onCheckedChange = { checked ->
                                AppHaptics.performToggle(view, hapticsEnabled)
                                viewModel.setOverdueAlerts(checked)
                            }
                        )
                    }
                }
            }

            // 3. GOALS & BORROW Group
            item(key = "section_goals_borrow") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BentoSectionLabel(
                        text = if (isBangla) "লক্ষ্য ও লেনদেন" else "GOALS & BORROW"
                    )

                    UnifiedNotificationBentoCard(
                        isDark = isDark,
                        areNotificationsActive = areNotificationsActive,
                        modifier = Modifier.testTag("bento_goals_borrow_card")
                    ) {
                        // Goals toggle row
                        NotificationCategoryRow(
                            icon = Icons.Default.Savings,
                            iconTint = goalEmerald,
                            title = if (isBangla) "সঞ্চয় লক্ষ্য" else "Goals",
                            subtitle = if (isBangla) {
                                "আপনার সঞ্চয় লক্ষ্যের শান্ত মাইলফলক আপডেট"
                            } else {
                                "Calm milestone nudges for your savings goals"
                            },
                            checked = areNotificationsActive && extendedSettings.goalMilestoneAlertsEnabled,
                            enabled = areNotificationsActive,
                            isDark = isDark,
                            testTag = "toggle_goal_milestone_alerts",
                            onCheckedChange = { checked ->
                                AppHaptics.performToggle(view, hapticsEnabled)
                                viewModel.setGoalMilestoneAlerts(checked)
                            }
                        )

                        BentoHairlineDivider(isDark = isDark)

                        // Borrow & Lending toggle row
                        NotificationCategoryRow(
                            icon = Icons.Default.Payments,
                            iconTint = borrowViolet,
                            title = if (isBangla) "ধার, কিস্তি ও পাওনা" else "Borrow, Installments & Lending",
                            subtitle = if (isBangla) {
                                "ধার পরিশোধ, কিস্তি ও পাওনা ফেরতের তারিখের অনুস্মারক"
                            } else {
                                "Due-date reminders for borrowed loans, installments, and lent returns"
                            },
                            checked = areNotificationsActive && extendedSettings.borrowLendingAlertsEnabled,
                            enabled = areNotificationsActive,
                            isDark = isDark,
                            testTag = "toggle_borrow_lending_alerts",
                            onCheckedChange = { checked ->
                                AppHaptics.performToggle(view, hapticsEnabled)
                                viewModel.setBorrowLendingAlerts(checked)
                            }
                        )
                    }
                }
            }

            // 4. OPTIONAL — Minimal Daily Expense Reminder (OFF by default)
            item(key = "section_optional_daily") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BentoSectionLabel(
                        text = if (isBangla) "ঐচ্ছিক" else "OPTIONAL"
                    )

                    UnifiedNotificationBentoCard(
                        isDark = isDark,
                        areNotificationsActive = areNotificationsActive,
                        modifier = Modifier.testTag("bento_optional_daily_card")
                    ) {
                        val dailyEnabled = areNotificationsActive &&
                            extendedSettings.dailyLoggingReminderEnabled

                        NotificationCategoryRow(
                            icon = Icons.AutoMirrored.Filled.EventNote,
                            iconTint = if (dailyEnabled) primaryIndigo else optionalSlate,
                            title = if (isBangla) "দৈনিক ব্যয়ের অনুস্মারক" else "Daily Expense Reminder",
                            subtitle = if (isBangla) {
                                "আজ কোনো খরচ লগ না করলে একবার শান্ত অনুস্মারক"
                            } else {
                                "Gentle daily check-in only if nothing is logged today"
                            },
                            checked = dailyEnabled,
                            enabled = areNotificationsActive,
                            isDark = isDark,
                            testTag = "toggle_daily_logging_reminder",
                            onCheckedChange = { checked ->
                                AppHaptics.performToggle(view, hapticsEnabled)
                                viewModel.setDailyLoggingReminder(enabled = checked)
                            }
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                        ) {
                            InlineSchedulePill(
                                icon = Icons.Default.Schedule,
                                label = if (isBangla) "অনুস্মারকের সময়" else "Reminder time",
                                value = dailyReminderTimeFormatted,
                                enabled = dailyEnabled,
                                isDark = isDark,
                                accentColor = primaryIndigo,
                                testTag = "row_daily_reminder_time",
                                onClick = {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    activeTimePickerTarget = TimePickerTarget.DAILY_LOGGING
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 5. Calm, non-intrusive philosophy note
            item(key = "calm_notification_footer") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBangla) {
                            "অতিরিক্ত নোটিফিকেশন ছাড়াই কেবল দরকারি সতর্কতা পাঠানো হয়"
                        } else {
                            "Designed to stay calm — only essential reminders are sent"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Fixed Frosted-Glass Top Header matching Home, Activity, Plan, and Settings
        ScrollAwareFixedHeader(
            layoutState = scrollLayout,
            testTag = "notification_manager_fixed_header"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF262B3D) else Color.White,
                    border = BentoCardDefaults.borderStroke(isDark),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("notification_manager_back_button"),
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        onBack()
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isBangla) "পেছনে" else "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = if (isBangla) "নোটিফিকেশন ম্যানেজার" else "Notification Manager",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 21.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    // Select Time Modal Dialog
    if (activeTimePickerTarget != TimePickerTarget.NONE) {
        val initialHour24 = when (activeTimePickerTarget) {
            TimePickerTarget.BILL_PAYMENTS -> extendedSettings.billReminderHour
            TimePickerTarget.DAILY_LOGGING -> extendedSettings.dailyLoggingReminderHour
            TimePickerTarget.NONE -> 9
        }
        val initialMinute = when (activeTimePickerTarget) {
            TimePickerTarget.BILL_PAYMENTS -> extendedSettings.billReminderMinute
            TimePickerTarget.DAILY_LOGGING -> extendedSettings.dailyLoggingReminderMinute
            TimePickerTarget.NONE -> 0
        }

        SelectTimeWheelDialog(
            initialHour24 = initialHour24,
            initialMinute = initialMinute,
            isBangla = isBangla,
            isDark = isDark,
            hapticsEnabled = hapticsEnabled,
            onDismiss = { activeTimePickerTarget = TimePickerTarget.NONE },
            onSave = { selectedHour24, selectedMinute ->
                when (activeTimePickerTarget) {
                    TimePickerTarget.BILL_PAYMENTS -> {
                        viewModel.setCreditPaymentDueReminder(
                            enabled = extendedSettings.creditPaymentDueReminderEnabled,
                            remindMeOption = extendedSettings.creditPaymentRemindMeOption,
                            hour = selectedHour24,
                            minute = selectedMinute
                        )
                    }
                    TimePickerTarget.DAILY_LOGGING -> {
                        viewModel.setDailyLoggingReminder(
                            enabled = extendedSettings.dailyLoggingReminderEnabled,
                            hour = selectedHour24,
                            minute = selectedMinute
                        )
                    }
                    TimePickerTarget.NONE -> Unit
                }
                activeTimePickerTarget = TimePickerTarget.NONE
            }
        )
    }

    // Remind Me Bottom Sheet
    if (showRemindMeSheet) {
        RemindMeBottomSheet(
            selectedOptionKey = extendedSettings.creditPaymentRemindMeOption,
            isBangla = isBangla,
            isDark = isDark,
            hapticsEnabled = hapticsEnabled,
            onSelectOption = { option ->
                viewModel.setCreditPaymentDueReminder(
                    enabled = extendedSettings.creditPaymentDueReminderEnabled,
                    remindMeOption = option.storageKey
                )
                showRemindMeSheet = false
            },
            onDismiss = { showRemindMeSheet = false }
        )
    }
}

private fun openAppNotificationSettings(context: Context) {
    try {
        val intent = Intent().apply {
            action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        } catch (_: Exception) {
        }
    }
}

@Composable
private fun BentoSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.58f),
            letterSpacing = 0.9.sp,
            fontSize = 11.sp
        ),
        modifier = modifier.padding(start = 6.dp, top = 2.dp)
    )
}

@Composable
private fun MasterNotificationBentoCard(
    isBangla: Boolean,
    isDark: Boolean,
    systemPermissionGranted: Boolean,
    areNotificationsActive: Boolean,
    activeCategoryCount: Int,
    onMasterToggleChanged: (Boolean) -> Unit,
    onGrantPermissionClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val warningColor = Color(0xFFF59E0B)

    val cardBorder = when {
        !systemPermissionGranted -> BorderStroke(1.25.dp, warningColor.copy(alpha = if (isDark) 0.50f else 0.42f))
        areNotificationsActive -> BorderStroke(1.25.dp, primaryColor.copy(alpha = if (isDark) 0.40f else 0.24f))
        else -> BentoCardDefaults.borderStroke(isDark)
    }

    val badgeColor = when {
        !systemPermissionGranted -> warningColor
        areNotificationsActive -> primaryColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusSubtitle = when {
        !systemPermissionGranted -> if (isBangla) {
            "সিস্টেম অনুমতি বন্ধ — সতর্কতা চালু করতে অনুমতি দিন"
        } else {
            "System notifications blocked — tap below to allow"
        }
        areNotificationsActive -> if (isBangla) {
            "${activeCategoryCount}টি প্রয়োজনীয় সতর্কতা চালু আছে"
        } else {
            "$activeCategoryCount focused reminder ${if (activeCategoryCount == 1) "category" else "categories"} active"
        }
        else -> if (isBangla) {
            "সকল নোটিফিকেশন সাময়িকভাবে বন্ধ আছে"
        } else {
            "All reminders and alerts are currently paused"
        }
    }

    val cardShape = RoundedCornerShape(BentoCardDefaults.CompactCornerRadius)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .bentoCardDepth(shape = cardShape, isDarkTheme = isDark)
            .testTag("master_notification_card"),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = BentoCardDefaults.containerColor(isDark)
        ),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val masterInteractionSource = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .toggleable(
                        value = areNotificationsActive,
                        enabled = true,
                        role = Role.Switch,
                        interactionSource = masterInteractionSource,
                        indication = ripple(),
                        onValueChange = onMasterToggleChanged
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("toggle_master_notifications"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                !systemPermissionGranted -> Icons.Default.WarningAmber
                                areNotificationsActive -> Icons.Default.NotificationsActive
                                else -> Icons.Default.NotificationsOff
                            },
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isBangla) "সকল নোটিফিকেশন" else "All Notifications",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = badgeColor.copy(alpha = if (isDark) 0.20f else 0.11f)
                        ) {
                            Text(
                                text = when {
                                    !systemPermissionGranted -> if (isBangla) "অবরুদ্ধ" else "Blocked"
                                    areNotificationsActive -> if (isBangla) "চালু" else "On"
                                    else -> if (isBangla) "বন্ধ" else "Off"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp,
                                    color = badgeColor
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = if (!systemPermissionGranted) {
                                warningColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                CompactSwitch(
                    checked = areNotificationsActive,
                    onCheckedChange = null,
                    interactionSource = masterInteractionSource,
                    checkedTrackColor = primaryColor
                )
            }

            if (!systemPermissionGranted) {
                BentoHairlineDivider(isDark = isDark)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(warningColor.copy(alpha = if (isDark) 0.08f else 0.06f))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("notifications_disabled_card")
                ) {
                    Text(
                        text = if (isBangla) {
                            "অ্যান্ড্রয়েড সিস্টেম নোটিফিকেশন বন্ধ আছে"
                        } else {
                            "Notifications are disabled in system settings"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("notifications_blocked_title")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = onGrantPermissionClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_grant_notification_permission")
                    ) {
                        Text(
                            text = if (isBangla) "নোটিফিকেশন অনুমতি দিন" else "Allow Notifications",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedNotificationBentoCard(
    isDark: Boolean,
    areNotificationsActive: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val animatedAlpha by animateFloatAsState(
        targetValue = if (areNotificationsActive) 1f else 0.56f,
        animationSpec = CompactSwitchAnimationDefaults.alphaSpec(reducedMotion),
        label = "notification_group_alpha"
    )
    val cardShape = RoundedCornerShape(BentoCardDefaults.CompactCornerRadius)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .bentoCardDepth(
                shape = cardShape,
                isDarkTheme = isDark,
                elevation = if (areNotificationsActive) BentoCardDefaults.DefaultElevation else 1.5.dp
            )
            .alpha(animatedAlpha),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = BentoCardDefaults.containerColor(isDark)
        ),
        border = BentoCardDefaults.borderStroke(isDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun NotificationCategoryRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    isDark: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val reducedMotion = rememberReducedMotionEnabled()
    val effectiveTint by animateColorAsState(
        targetValue = if (checked && enabled) {
            iconTint
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
        },
        animationSpec = CompactSwitchAnimationDefaults.colorSpec(reducedMotion),
        label = "notification_row_tint"
    )
    val rowInteractionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = rowInteractionSource,
                indication = ripple(),
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = effectiveTint.copy(alpha = if (isDark) 0.18f else 0.11f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = effectiveTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.8.sp,
                    lineHeight = 15.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        CompactSwitch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            interactionSource = rowInteractionSource,
            checkedTrackColor = primaryColor
        )
    }
}

@Composable
private fun InlineSchedulePill(
    icon: ImageVector,
    label: String,
    value: String,
    enabled: Boolean,
    isDark: Boolean,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        enabled && isDark -> accentColor.copy(alpha = 0.14f)
        enabled -> accentColor.copy(alpha = 0.07f)
        isDark -> Color(0xFF1E2434)
        else -> Color(0xFFF4F6F9)
    }
    val borderColor = when {
        enabled -> accentColor.copy(alpha = if (isDark) 0.32f else 0.22f)
        isDark -> Color(0x22FFFFFF)
        else -> Color(0xFFE2E8F0)
    }

    Surface(
        shape = RoundedCornerShape(13.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(13.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.55f)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BentoHairlineDivider(isDark: Boolean) {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 14.dp),
        thickness = 1.dp,
        color = if (isDark) Color(0x18FFFFFF) else Color(0x0F0F172A)
    )
}

/**
 * Custom wheel/column time picker dialog styled to match Hishab Pati's dialogs.
 */
@Composable
fun SelectTimeWheelDialog(
    initialHour24: Int,
    initialMinute: Int,
    isBangla: Boolean,
    isDark: Boolean,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (hour24: Int, minute: Int) -> Unit
) {
    val view = LocalView.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val (initHour12, initMin, initIsPm) = remember(initialHour24, initialMinute) {
        UserSettingsPreferences.to12HourComponents(initialHour24, initialMinute)
    }

    var selectedHour12 by remember(initHour12) { mutableIntStateOf(initHour12) }
    var selectedMinute by remember(initMin) { mutableIntStateOf(initMin) }
    var isPm by remember(initIsPm) { mutableStateOf(initIsPm) }

    val dialogBg = if (isDark) Color(0xFF1A1E2E) else MaterialTheme.colorScheme.surface
    val pillHighlightColor = primaryColor.copy(alpha = if (isDark) 0.22f else 0.12f)
    val cancelBtnColor = if (isDark) Color(0xFF262E42) else Color(0xFFF1F5F9)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 380.dp)
                .testTag("select_time_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = dialogBg,
            tonalElevation = 6.dp,
            shadowElevation = 16.dp,
            border = BorderStroke(
                width = 1.25.dp,
                color = if (isDark) {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                }
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primaryColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBangla) "সময় নির্বাচন করুন" else "Select Time",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = if (isBangla) {
                                "অনুস্মারকের সময় নির্ধারণ করুন"
                            } else {
                                "Choose your preferred reminder time"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 3-Column Wheel Picker (Hour 1..12, :, Minute 00..59, AM/PM)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    val hours = remember { (1..12).toList() }
                    WheelColumnPicker(
                        items = hours.map { it.toString() },
                        selectedIndex = (selectedHour12 - 1).coerceIn(0, 11),
                        onSelectedIndexChanged = { idx ->
                            val newHour = hours[idx]
                            if (selectedHour12 != newHour) {
                                selectedHour12 = newHour
                                AppHaptics.performTick(view, hapticsEnabled)
                            }
                        },
                        pillHighlightColor = pillHighlightColor,
                        accentColor = primaryColor,
                        modifier = Modifier
                            .width(82.dp)
                            .testTag("time_picker_hour_wheel")
                    )

                    Text(
                        text = ":",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )

                    val minutes = remember { (0..59).map { String.format(Locale.US, "%02d", it) } }
                    WheelColumnPicker(
                        items = minutes,
                        selectedIndex = selectedMinute.coerceIn(0, 59),
                        onSelectedIndexChanged = { idx ->
                            if (selectedMinute != idx) {
                                selectedMinute = idx
                                AppHaptics.performTick(view, hapticsEnabled)
                            }
                        },
                        pillHighlightColor = pillHighlightColor,
                        accentColor = primaryColor,
                        modifier = Modifier
                            .width(82.dp)
                            .testTag("time_picker_minute_wheel")
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    val periods = remember { listOf("AM", "PM") }
                    WheelColumnPicker(
                        items = periods,
                        selectedIndex = if (isPm) 1 else 0,
                        onSelectedIndexChanged = { idx ->
                            val newIsPm = idx == 1
                            if (isPm != newIsPm) {
                                isPm = newIsPm
                                AppHaptics.performTick(view, hapticsEnabled)
                            }
                        },
                        pillHighlightColor = pillHighlightColor,
                        accentColor = primaryColor,
                        modifier = Modifier
                            .width(82.dp)
                            .testTag("time_picker_ampm_wheel")
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cancelBtnColor,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("time_picker_cancel_button")
                    ) {
                        Text(
                            text = if (isBangla) "বাতিল" else "Cancel",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            val hour24 = UserSettingsPreferences.to24Hour(selectedHour12, isPm)
                            onSave(hour24, selectedMinute)
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("time_picker_save_button")
                    ) {
                        Text(
                            text = if (isBangla) "সংরক্ষণ" else "Save",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WheelColumnPicker(
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChanged: (Int) -> Unit,
    pillHighlightColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val rowHeight = 44.dp
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    )
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val coroutineScope = rememberCoroutineScope()
    var hasUserScrolled by remember { mutableStateOf(false) }

    val centeredIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            if (layoutInfo.visibleItemsInfo.isEmpty()) {
                selectedIndex
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                layoutInfo.visibleItemsInfo.minByOrNull { item ->
                    kotlin.math.abs((item.offset + item.size / 2) - viewportCenter)
                }?.index?.coerceIn(0, items.lastIndex) ?: selectedIndex
            }
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            hasUserScrolled = true
        } else if (hasUserScrolled && centeredIndex in items.indices) {
            onSelectedIndexChanged(centeredIndex)
            hasUserScrolled = false
        }
    }

    Box(
        modifier = modifier.height(rowHeight * 5),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(rowHeight)
                .border(1.dp, accentColor.copy(alpha = 0.32f), RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = pillHighlightColor
        ) {}

        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(vertical = rowHeight * 2),
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(items.size) { index ->
                val isSelected = index == selectedIndex
                val distance = kotlin.math.abs(index - selectedIndex)
                val alpha = when (distance) {
                    0 -> 1f
                    1 -> 0.65f
                    else -> 0.40f
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .clickable {
                            hasUserScrolled = false
                            onSelectedIndexChanged(index)
                            coroutineScope.launch {
                                listState.scrollToItem(index)
                            }
                        }
                        .testTag("wheel_option_${items[index]}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = items[index],
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = if (isSelected) 18.sp else 16.sp,
                            color = if (isSelected) {
                                accentColor
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
                            }
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Bottom sheet for selecting Bill & Credit Card Payment lead time
 * ("On the due date", "1 day before", "3 days before", "1 week before").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindMeBottomSheet(
    selectedOptionKey: String,
    isBangla: Boolean,
    isDark: Boolean,
    hapticsEnabled: Boolean,
    onSelectOption: (CreditPaymentRemindMeOption) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val textPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val cardBgUnselected = if (isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
    val accentColor = MaterialTheme.colorScheme.primary
    val cardBgSelected = if (isDark) accentColor.copy(alpha = 0.16f) else accentColor.copy(alpha = 0.08f)
    val borderUnselected = if (isDark) Color(0xFF334155) else Color(0xFFE2E8F0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF475569) else Color(0xFFCBD5E1))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .testTag("remind_me_bottom_sheet")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBangla) "আমাকে মনে করিয়ে দিন" else "Remind Me",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = textPrimary
                        )
                    )
                    Text(
                        text = if (isBangla) {
                            "বিল ও ক্রেডিট কার্ড পরিশোধের আগে কখন অনুস্মারক পেতে চান তা বেছে নিন"
                        } else {
                            "Choose how early to receive upcoming bill & card reminders"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                    )
                }

                SheetHeaderCircleActionButton(
                    onClick = {
                        AppHaptics.performTap(view, hapticsEnabled)
                        onDismiss()
                    },
                    icon = CategorySelectionSheetStyle.HighContrastCloseIcon,
                    contentDescription = if (isBangla) "বন্ধ করুন" else "Close",
                    isDark = isDark,
                    testTag = "btn_close_remind_me_sheet"
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CreditPaymentRemindMeOption.entries.forEach { option ->
                    val isSelected = option.storageKey.equals(selectedOptionKey, ignoreCase = true)
                    Surface(
                        onClick = {
                            AppHaptics.performTap(view, hapticsEnabled)
                            onSelectOption(option)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) cardBgSelected else cardBgUnselected,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accentColor else borderUnselected
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("remind_me_option_${option.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isBangla) option.banglaLabel else option.englishLabel,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = if (isSelected) accentColor else textPrimary
                                )
                            )

                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    AppHaptics.performTap(view, hapticsEnabled)
                                    onSelectOption(option)
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = accentColor,
                                    unselectedColor = textSecondary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

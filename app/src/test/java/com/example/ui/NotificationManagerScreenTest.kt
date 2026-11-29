package com.example.ui

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ExtendedSettingsState
import com.example.data.local.UserSettingsPreferences
import com.example.data.model.ThemeMode
import com.example.ui.screens.settings.NotificationManagerScreen
import com.example.ui.screens.settings.hasSystemNotificationPermission
import com.example.ui.screens.settings.shouldRequestRuntimeNotificationPermission
import com.example.ui.theme.MyWalletBackground
import com.example.ui.theme.MyWalletTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationManagerScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var application: Application

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        UserSettingsPreferences.save(application, ExtendedSettingsState())
        Shadows.shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val notificationManager =
            application.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        Shadows.shadowOf(notificationManager).setNotificationsEnabled(true)
    }

    private fun scrollToTag(tag: String) {
        composeTestRule.onNodeWithTag("notification_manager_lazy_column")
            .performScrollToNode(hasTestTag(tag))
    }

    @Test
    fun masterToggle_disablesAllIndividualRemindersWhenTurnedOff_andRestoresSavedChoicesWhenTurnedBackOn() {
        val viewModel = MainViewModel(application)

        composeTestRule.setContent {
            MyWalletTheme(themeMode = ThemeMode.LIGHT) {
                MyWalletBackground(isDark = false) {
                    NotificationManagerScreen(
                        viewModel = viewModel,
                        onBack = {},
                        permissionStateOverride = true
                    )
                }
            }
        }

        // Initially: Master, Bills & Payments, Overdue, Goals, and Borrow are ON; Optional Daily Reminder is OFF
        scrollToTag("toggle_master_notifications")
        composeTestRule.onNodeWithTag("toggle_master_notifications")
            .assertIsDisplayed()
            .assertIsOn()

        scrollToTag("toggle_credit_payment_due_reminder")
        composeTestRule.onNodeWithTag("toggle_credit_payment_due_reminder")
            .assertIsOn()
            .assertIsEnabled()

        scrollToTag("toggle_overdue_alerts")
        composeTestRule.onNodeWithTag("toggle_overdue_alerts")
            .assertIsOn()
            .assertIsEnabled()

        scrollToTag("toggle_goal_milestone_alerts")
        composeTestRule.onNodeWithTag("toggle_goal_milestone_alerts")
            .assertIsOn()
            .assertIsEnabled()

        scrollToTag("toggle_borrow_lending_alerts")
        composeTestRule.onNodeWithTag("toggle_borrow_lending_alerts")
            .assertIsOn()
            .assertIsEnabled()

        scrollToTag("toggle_daily_logging_reminder")
        composeTestRule.onNodeWithTag("toggle_daily_logging_reminder")
            .assertIsOff()
            .assertIsEnabled()

        // Customize individual preferences: turn OFF Bills & Payments and Borrow, turn ON Daily Reminder
        composeTestRule.onNodeWithTag("toggle_daily_logging_reminder").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("toggle_daily_logging_reminder").assertIsOn()

        scrollToTag("toggle_borrow_lending_alerts")
        composeTestRule.onNodeWithTag("toggle_borrow_lending_alerts").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("toggle_borrow_lending_alerts").assertIsOff()

        scrollToTag("toggle_credit_payment_due_reminder")
        composeTestRule.onNodeWithTag("toggle_credit_payment_due_reminder").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("toggle_credit_payment_due_reminder").assertIsOff()

        // Turn OFF master toggle
        scrollToTag("toggle_master_notifications")
        composeTestRule.onNodeWithTag("toggle_master_notifications").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("toggle_master_notifications").assertIsOff()

        scrollToTag("toggle_credit_payment_due_reminder")
        composeTestRule.onNodeWithTag("toggle_credit_payment_due_reminder")
            .assertIsOff()
            .assertIsNotEnabled()
        scrollToTag("row_credit_remind_me")
        composeTestRule.onNodeWithTag("row_credit_remind_me").assertIsNotEnabled()
        scrollToTag("row_bill_reminder_time")
        composeTestRule.onNodeWithTag("row_bill_reminder_time").assertIsNotEnabled()

        scrollToTag("toggle_overdue_alerts")
        composeTestRule.onNodeWithTag("toggle_overdue_alerts")
            .assertIsOff()
            .assertIsNotEnabled()

        scrollToTag("toggle_goal_milestone_alerts")
        composeTestRule.onNodeWithTag("toggle_goal_milestone_alerts")
            .assertIsOff()
            .assertIsNotEnabled()

        scrollToTag("toggle_borrow_lending_alerts")
        composeTestRule.onNodeWithTag("toggle_borrow_lending_alerts")
            .assertIsOff()
            .assertIsNotEnabled()

        scrollToTag("toggle_daily_logging_reminder")
        composeTestRule.onNodeWithTag("toggle_daily_logging_reminder")
            .assertIsOff()
            .assertIsNotEnabled()
        scrollToTag("row_daily_reminder_time")
        composeTestRule.onNodeWithTag("row_daily_reminder_time").assertIsNotEnabled()

        // Turn master toggle back ON -> restores exact saved selections
        scrollToTag("toggle_master_notifications")
        composeTestRule.onNodeWithTag("toggle_master_notifications").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("toggle_master_notifications").assertIsOn()

        scrollToTag("toggle_credit_payment_due_reminder")
        composeTestRule.onNodeWithTag("toggle_credit_payment_due_reminder")
            .assertIsOff()
            .assertIsEnabled()

        scrollToTag("toggle_overdue_alerts")
        composeTestRule.onNodeWithTag("toggle_overdue_alerts")
            .assertIsOn()
            .assertIsEnabled()

        scrollToTag("toggle_goal_milestone_alerts")
        composeTestRule.onNodeWithTag("toggle_goal_milestone_alerts")
            .assertIsOn()
            .assertIsEnabled()

        scrollToTag("toggle_borrow_lending_alerts")
        composeTestRule.onNodeWithTag("toggle_borrow_lending_alerts")
            .assertIsOff()
            .assertIsEnabled()

        scrollToTag("toggle_daily_logging_reminder")
        composeTestRule.onNodeWithTag("toggle_daily_logging_reminder")
            .assertIsOn()
            .assertIsEnabled()
    }

    @Test
    fun individualSelectors_timePickerAndRemindMeBottomSheet_updateAndPersistPreferences() {
        val viewModel = MainViewModel(application)

        composeTestRule.setContent {
            MyWalletTheme(themeMode = ThemeMode.LIGHT) {
                MyWalletBackground(isDark = false) {
                    NotificationManagerScreen(
                        viewModel = viewModel,
                        onBack = {},
                        permissionStateOverride = true
                    )
                }
            }
        }

        // 1. Test Bills & Payments "Remind Me" lead time selector (including 3 days before)
        scrollToTag("row_credit_remind_me")
        composeTestRule.onNodeWithText("1 day before").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_credit_remind_me")
            .assertHasClickAction()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("remind_me_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("remind_me_option_three_days_before").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("3 days before").assertIsDisplayed()
        assertEquals("3 days before", viewModel.extendedSettings.value.creditPaymentRemindMeOption)

        // 2. Test Bills & Payments reminder time selector
        scrollToTag("row_bill_reminder_time")
        composeTestRule.onNodeWithText("9:00 AM").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_bill_reminder_time")
            .assertHasClickAction()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("select_time_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wheel_option_10").performClick()
        composeTestRule.onNodeWithTag("time_picker_save_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("10:00 AM").assertIsDisplayed()
        assertEquals(10, viewModel.extendedSettings.value.billReminderHour)
        assertEquals(0, viewModel.extendedSettings.value.billReminderMinute)

        // 3. Opt in to Daily Logging Reminder and update its time
        scrollToTag("toggle_daily_logging_reminder")
        composeTestRule.onNodeWithTag("toggle_daily_logging_reminder").performClick()
        composeTestRule.waitForIdle()

        scrollToTag("row_daily_reminder_time")
        composeTestRule.onNodeWithText("8:00 PM").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_daily_reminder_time")
            .assertHasClickAction()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("select_time_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wheel_option_9").performClick()
        composeTestRule.onNodeWithTag("time_picker_save_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("9:00 PM").assertIsDisplayed()
        assertEquals(21, viewModel.extendedSettings.value.dailyLoggingReminderHour)
        assertEquals(0, viewModel.extendedSettings.value.dailyLoggingReminderMinute)

        // 4. Verify persistence across leaving the page and restarting the app
        val reloadedFromDisk = UserSettingsPreferences.load(application)
        assertEquals("3 days before", reloadedFromDisk.creditPaymentRemindMeOption)
        assertEquals(10, reloadedFromDisk.billReminderHour)
        assertEquals(21, reloadedFromDisk.dailyLoggingReminderHour)
        assertTrue(reloadedFromDisk.dailyLoggingReminderEnabled)

        val restartedViewModel = MainViewModel(application)
        assertEquals("3 days before", restartedViewModel.extendedSettings.value.creditPaymentRemindMeOption)
        assertEquals(10, restartedViewModel.extendedSettings.value.billReminderHour)
        assertEquals(21, restartedViewModel.extendedSettings.value.dailyLoggingReminderHour)
    }

    @Test
    fun permissionDeniedAndRevokedStates_showBlockedExplanation_disableControls_andHandleGrantAction() {
        val viewModel = MainViewModel(application)
        var permissionGranted by mutableStateOf(false)
        var permissionRequestCount = 0

        composeTestRule.setContent {
            MyWalletTheme(themeMode = ThemeMode.DARK) {
                MyWalletBackground(isDark = true) {
                    NotificationManagerScreen(
                        viewModel = viewModel,
                        onBack = {},
                        permissionStateOverride = permissionGranted,
                        onRequestPermissionOverride = {
                            permissionRequestCount++
                            permissionGranted = true
                        }
                    )
                }
            }
        }

        scrollToTag("toggle_master_notifications")
        composeTestRule.onNodeWithTag("toggle_master_notifications").assertIsOff()
        composeTestRule.onNodeWithTag("notifications_disabled_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("notifications_blocked_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_grant_notification_permission").assertIsDisplayed()

        scrollToTag("toggle_credit_payment_due_reminder")
        composeTestRule.onNodeWithTag("toggle_credit_payment_due_reminder")
            .assertIsOff()
            .assertIsNotEnabled()

        scrollToTag("master_notification_card")
        composeTestRule.onNodeWithTag("btn_grant_notification_permission").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, permissionRequestCount)
        composeTestRule.onNodeWithTag("notifications_disabled_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("toggle_master_notifications").assertIsOn()

        scrollToTag("toggle_credit_payment_due_reminder")
        composeTestRule.onNodeWithTag("toggle_credit_payment_due_reminder")
            .assertIsOn()
            .assertIsEnabled()

        permissionGranted = false
        composeTestRule.waitForIdle()

        scrollToTag("master_notification_card")
        composeTestRule.onNodeWithTag("toggle_master_notifications").assertIsOff()
        composeTestRule.onNodeWithTag("notifications_disabled_card").assertIsDisplayed()

        scrollToTag("toggle_credit_payment_due_reminder")
        composeTestRule.onNodeWithTag("toggle_credit_payment_due_reminder")
            .assertIsOff()
            .assertIsNotEnabled()
    }

    @Test
    fun androidSystemPermissionChecks_handleRuntimePermissionOnApi33Plus_andChannelStateOnOlderVersions() {
        val notificationManager =
            application.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        Shadows.shadowOf(application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Shadows.shadowOf(notificationManager).setNotificationsEnabled(true)

        assertFalse(hasSystemNotificationPermission(application, sdkInt = Build.VERSION_CODES.TIRAMISU))
        assertTrue(shouldRequestRuntimeNotificationPermission(application, sdkInt = Build.VERSION_CODES.TIRAMISU))

        assertTrue(hasSystemNotificationPermission(application, sdkInt = Build.VERSION_CODES.S_V2))
        assertFalse(shouldRequestRuntimeNotificationPermission(application, sdkInt = Build.VERSION_CODES.S_V2))

        Shadows.shadowOf(notificationManager).setNotificationsEnabled(false)
        assertFalse(hasSystemNotificationPermission(application, sdkInt = Build.VERSION_CODES.S_V2))

        Shadows.shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Shadows.shadowOf(notificationManager).setNotificationsEnabled(true)
        assertTrue(hasSystemNotificationPermission(application, sdkInt = Build.VERSION_CODES.TIRAMISU))
        assertFalse(shouldRequestRuntimeNotificationPermission(application, sdkInt = Build.VERSION_CODES.TIRAMISU))
    }

    @Test
    fun persistence_preservesMasterToggleOffAndRestoresPriorChoicesAfterAppRestart() {
        val viewModel1 = MainViewModel(application)
        viewModel1.setDailyLoggingReminder(enabled = true, hour = 22, minute = 15)
        viewModel1.setCreditPaymentDueReminder(enabled = true, remindMeOption = "3 days before", hour = 8, minute = 30)
        viewModel1.setOverdueAlerts(enabled = true)
        viewModel1.setGoalMilestoneAlerts(enabled = false)
        viewModel1.setBorrowLendingAlerts(enabled = true)

        viewModel1.toggleNotifications(false)
        assertFalse(viewModel1.extendedSettings.value.notificationsEnabled)
        assertFalse(viewModel1.extendedSettings.value.dailyLoggingReminderEnabled)
        assertFalse(viewModel1.extendedSettings.value.creditPaymentDueReminderEnabled)
        assertFalse(viewModel1.extendedSettings.value.overdueAlertsEnabled)
        assertFalse(viewModel1.extendedSettings.value.goalMilestoneAlertsEnabled)
        assertFalse(viewModel1.extendedSettings.value.borrowLendingAlertsEnabled)

        val viewModelAfterRestart = MainViewModel(application)
        assertFalse(viewModelAfterRestart.extendedSettings.value.notificationsEnabled)
        assertFalse(viewModelAfterRestart.extendedSettings.value.creditPaymentDueReminderEnabled)
        assertFalse(viewModelAfterRestart.extendedSettings.value.overdueAlertsEnabled)
        assertFalse(viewModelAfterRestart.extendedSettings.value.goalMilestoneAlertsEnabled)
        assertFalse(viewModelAfterRestart.extendedSettings.value.borrowLendingAlertsEnabled)

        viewModelAfterRestart.toggleNotifications(true)
        val restored = viewModelAfterRestart.extendedSettings.value
        assertTrue(restored.notificationsEnabled)
        assertTrue(restored.dailyLoggingReminderEnabled)
        assertEquals(22, restored.dailyLoggingReminderHour)
        assertEquals(15, restored.dailyLoggingReminderMinute)
        assertTrue(restored.creditPaymentDueReminderEnabled)
        assertEquals("3 days before", restored.creditPaymentRemindMeOption)
        assertEquals(8, restored.billReminderHour)
        assertEquals(30, restored.billReminderMinute)
        assertTrue(restored.overdueAlertsEnabled)
        assertFalse(restored.goalMilestoneAlertsEnabled)
        assertTrue(restored.borrowLendingAlertsEnabled)
    }
}

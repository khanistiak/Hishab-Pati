package com.example.data.notification

import android.content.Context
import android.util.Log
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.ui.graphics.Color
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.local.UserSettingsPreferences
import com.example.data.model.AppLanguage
import com.example.ui.screens.notifications.AppNotification
import com.example.ui.screens.notifications.NotificationCategory
import com.example.ui.screens.notifications.NotificationDestinationType
import com.example.ui.screens.notifications.generateRealNotifications
import com.example.ui.util.CurrencyFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.coroutines.cancellation.CancellationException

/**
 * WorkManager worker that evaluates persisted user financial records and posts
 * bill, recurring commitment, debt, and daily logging notifications cleanly.
 */
class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val ctx = applicationContext
            if (!NotificationHelper.hasNotificationPermission(ctx)) {
                Log.d(TAG, "Skipping reminder worker: notifications disabled or permission not granted.")
                return@withContext Result.success()
            }

            val extendedSettings = UserSettingsPreferences.load(ctx)
            if (!extendedSettings.notificationsEnabled) {
                return@withContext Result.success()
            }

            val db = AppDatabase.getDatabase(ctx)
            val appSettings = db.settingsDao().getSettings()
            if (appSettings != null && !appSettings.notificationsEnabled) {
                return@withContext Result.success()
            }

            val language = appSettings?.language ?: AppLanguage.ENGLISH
            val isBn = language == AppLanguage.BANGLA
            val currencySymbol = appSettings?.currencySymbol ?: "৳"
            val reminderType = inputData.getString(ReminderScheduler.EXTRA_REMINDER_TYPE)
                ?: ReminderScheduler.TYPE_BILL_DEBT

            NotificationHelper.createNotificationChannel(ctx)

            val notificationStore = NotificationStore(ctx)
            when (reminderType) {
                ReminderScheduler.TYPE_DAILY_LOGGING -> {
                    handleDailyLoggingReminder(
                        context = ctx,
                        db = db,
                        isBn = isBn,
                        notificationStore = notificationStore
                    )
                }
                else -> {
                    handleBillDebtAndRecurringReminders(
                        context = ctx,
                        db = db,
                        extendedSettings = extendedSettings,
                        language = language,
                        isBn = isBn,
                        currencySymbol = currencySymbol,
                        notificationStore = notificationStore
                    )
                }
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Reminder worker encountered exception", e)
            Result.success()
        }
    }

    private suspend fun handleDailyLoggingReminder(
        context: Context,
        db: AppDatabase,
        isBn: Boolean,
        notificationStore: NotificationStore
    ) {
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayKey = "${startOfDay.get(Calendar.YEAR)}_${startOfDay.get(Calendar.DAY_OF_YEAR)}"
        val notifId = "daily_log_reminder_$todayKey"
        if (notificationStore.getDismissedIds().contains(notifId)) return

        val transactions = db.transactionDao().getAllTransactions().first()
        val hasLoggedToday = transactions.any { it.timestamp >= startOfDay.timeInMillis }
        if (hasLoggedToday) return

        val notif = AppNotification(
            id = notifId,
            title = "Log today's expenses",
            titleBn = "আজকের খরচ লিখে রাখুন",
            message = "You haven't recorded any transactions today. Tap to add one quickly.",
            messageBn = "আজ কোনো লেনদেন যুক্ত করা হয়নি। দ্রুত যোগ করতে ট্যাপ করুন।",
            timeAgo = "Today",
            timeAgoBn = "আজ",
            group = "TODAY",
            groupBn = "আজ",
            icon = Icons.Default.EditNote,
            iconColor = Color(0xFF1E3A8A),
            iconBgColor = Color(0xFFE0E7FF),
            category = NotificationCategory.INSIGHTS,
            isRead = false,
            destinationType = NotificationDestinationType.GENERAL
        )
        NotificationHelper.postSystemNotification(context, notif, isBn)
    }

    private suspend fun handleBillDebtAndRecurringReminders(
        context: Context,
        db: AppDatabase,
        extendedSettings: com.example.data.local.ExtendedSettingsState,
        language: AppLanguage,
        isBn: Boolean,
        currencySymbol: String,
        notificationStore: NotificationStore
    ) {
        val budgets = db.budgetDao().getAllBudgets().first()
        val debts = db.debtDao().getAllDebts().first()
        val accounts = db.accountDao().getAllAccounts().first()
        val transactions = db.transactionDao().getAllTransactions().first()

        val generated = generateRealNotifications(
            budgets = budgets,
            debts = debts,
            accounts = accounts,
            transactions = transactions,
            currencySymbol = currencySymbol,
            language = language,
            notificationStore = notificationStore,
            extendedSettings = extendedSettings
        )

        generated
            .filter {
                !it.isRead && (
                    it.destinationType == NotificationDestinationType.BILL ||
                        it.destinationType == NotificationDestinationType.DEBT
                    )
            }
            .forEach { notif ->
                NotificationHelper.postSystemNotification(context, notif, isBn)
            }

        // Also check saved recurring commitments due today, within 2 days, or overdue this month
        if (extendedSettings.creditPaymentDueReminderEnabled ||
            extendedSettings.overdueAlertsEnabled ||
            extendedSettings.plannedPaymentsSummaryEnabled
        ) {
            val rules = UserSettingsPreferences.loadRecurringRules(context)
            if (rules.isNotEmpty()) {
                val cal = Calendar.getInstance()
                val currentYear = cal.get(Calendar.YEAR)
                val currentMonth = cal.get(Calendar.MONTH)
                val currentDay = cal.get(Calendar.DAY_OF_MONTH)
                val maxDayInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val monthStart = Calendar.getInstance().apply {
                    set(Calendar.YEAR, currentYear)
                    set(Calendar.MONTH, currentMonth)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                val dismissedIds = notificationStore.getDismissedIds()
                val thisMonthTxs = transactions.filter { it.timestamp >= monthStart }

                rules.forEach { rule ->
                    val targetDay = rule.dayOfMonth.coerceIn(1, maxDayInMonth)
                    val daysDelta = targetDay - currentDay
                    val isRelevantWindow = daysDelta <= 2
                    if (!isRelevantWindow) return@forEach

                    val alreadyLogged = thisMonthTxs.any { tx ->
                        tx.title.equals(rule.title, ignoreCase = true) ||
                            (rule.category.isNotBlank() &&
                                tx.category.equals(rule.category, ignoreCase = true) &&
                                kotlin.math.abs(tx.amount - rule.amount) < 0.01)
                    }
                    if (alreadyLogged) return@forEach

                    val notifId = "recurring_${rule.id}_${currentYear}_${currentMonth}"
                    if (dismissedIds.contains(notifId)) return@forEach

                    val amountEn = CurrencyFormatter.format(rule.amount, currencySymbol)
                    val amountBn = CurrencyFormatter.format(rule.amount, currencySymbol, language = AppLanguage.BANGLA)
                    val title = when {
                        daysDelta < 0 -> "Overdue recurring: ${rule.title}"
                        daysDelta == 0 -> "Due today: ${rule.title}"
                        else -> "Upcoming recurring: ${rule.title}"
                    }
                    val titleBn = when {
                        daysDelta < 0 -> "মেয়াদোত্তীর্ণ নিয়মিত খরচ: ${rule.title}"
                        daysDelta == 0 -> "আজ পরিশোধযোগ্য: ${rule.title}"
                        else -> "আসন্ন নিয়মিত খরচ: ${rule.title}"
                    }
                    val message = when {
                        daysDelta < 0 -> "$amountEn was due ${-daysDelta}d ago."
                        daysDelta == 0 -> "$amountEn is scheduled for today."
                        else -> "$amountEn is due in ${daysDelta}d."
                    }
                    val messageBn = when {
                        daysDelta < 0 -> "$amountBn ${CurrencyFormatter.convertToBanglaDigits((-daysDelta).toString())} দিন আগে পরিশোধযোগ্য ছিল।"
                        daysDelta == 0 -> "$amountBn আজকের জন্য নির্ধারিত।"
                        else -> "$amountBn ${CurrencyFormatter.convertToBanglaDigits(daysDelta.toString())} দিন পর পরিশোধযোগ্য।"
                    }

                    val notif = AppNotification(
                        id = notifId,
                        title = title,
                        titleBn = titleBn,
                        message = message,
                        messageBn = messageBn,
                        timeAgo = if (daysDelta == 0) "Today" else "${kotlin.math.abs(daysDelta)}d",
                        timeAgoBn = if (daysDelta == 0) "আজ" else "${CurrencyFormatter.convertToBanglaDigits(kotlin.math.abs(daysDelta).toString())} দিন",
                        group = "TODAY",
                        groupBn = "আজ",
                        icon = Icons.Default.EventRepeat,
                        iconColor = if (daysDelta < 0) Color(0xFFEF4444) else Color(0xFF0D9488),
                        iconBgColor = if (daysDelta < 0) Color(0xFFFEE2E2) else Color(0xFFCCFBF1),
                        category = NotificationCategory.BILLS,
                        isRead = false,
                        destinationType = NotificationDestinationType.TRANSACTION,
                        targetSearchQuery = rule.title,
                        targetAmount = rule.amount
                    )
                    NotificationHelper.postSystemNotification(context, notif, isBn)
                }
            }
        }
    }

    companion object {
        private const val TAG = "ReminderWorker"
    }
}

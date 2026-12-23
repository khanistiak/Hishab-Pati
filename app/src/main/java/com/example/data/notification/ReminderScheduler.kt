package com.example.data.notification

import android.content.Context
import android.util.Log
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.ExtendedSettingsState
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Schedules lightweight background WorkManager reminders for bills, recurring commitments,
 * debts, and daily expense logging using the user's persisted notification settings.
 * Mirrors AutoBackupScheduler's defensive WorkManager initialization pattern.
 */
object ReminderScheduler {
    const val BILL_DEBT_WORK_NAME = "hishab_pati_bill_debt_reminders"
    const val DAILY_LOGGING_WORK_NAME = "hishab_pati_daily_logging_reminder"

    const val EXTRA_REMINDER_TYPE = "EXTRA_REMINDER_TYPE"
    const val TYPE_BILL_DEBT = "BILL_DEBT"
    const val TYPE_DAILY_LOGGING = "DAILY_LOGGING"

    private const val TAG = "ReminderScheduler"

    private fun getWorkManagerSafely(context: Context): WorkManager? {
        return try {
            WorkManager.getInstance(context.applicationContext)
        } catch (_: IllegalStateException) {
            try {
                val config = Configuration.Builder().build()
                WorkManager.initialize(context.applicationContext, config)
                WorkManager.getInstance(context.applicationContext)
            } catch (ex: Exception) {
                Log.w(TAG, "WorkManager could not be initialized in this environment: ${ex.message}")
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to obtain WorkManager instance: ${e.message}")
            null
        }
    }

    /**
     * Computes initial delay until the next occurrence of [hour]:[minute] in local time.
     * If that time has already passed today (or is less than 1 minute away), schedules for tomorrow.
     */
    internal fun computeInitialDelayMillis(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= nowMillis + 60_000L) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return (target.timeInMillis - nowMillis).coerceAtLeast(60_000L)
    }

    /**
     * Syncs all reminder periodic jobs against the persisted [ExtendedSettingsState].
     * Cancels jobs that are disabled and updates enabled jobs in place without duplicates.
     */
    fun sync(context: Context, settings: ExtendedSettingsState) {
        val workManager = getWorkManagerSafely(context) ?: return

        val billDebtEnabled = settings.notificationsEnabled && (
            settings.creditPaymentDueReminderEnabled ||
                settings.borrowLendingAlertsEnabled ||
                settings.overdueAlertsEnabled ||
                settings.plannedPaymentsSummaryEnabled
            )

        if (billDebtEnabled) {
            val initialDelayMs = computeInitialDelayMillis(
                hour = settings.billReminderHour,
                minute = settings.billReminderMinute
            )
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(1L, TimeUnit.DAYS)
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(EXTRA_REMINDER_TYPE to TYPE_BILL_DEBT))
                .build()
            Log.d(
                TAG,
                "Scheduling daily bill/debt/recurring reminder at ${settings.billReminderHour}:${settings.billReminderMinute} (delay=${initialDelayMs}ms)"
            )
            workManager.enqueueUniquePeriodicWork(
                BILL_DEBT_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            workManager.cancelUniqueWork(BILL_DEBT_WORK_NAME)
        }

        val dailyLogEnabled = settings.notificationsEnabled && settings.dailyLoggingReminderEnabled
        if (dailyLogEnabled) {
            val initialDelayMs = computeInitialDelayMillis(
                hour = settings.dailyLoggingReminderHour,
                minute = settings.dailyLoggingReminderMinute
            )
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(1L, TimeUnit.DAYS)
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(EXTRA_REMINDER_TYPE to TYPE_DAILY_LOGGING))
                .build()
            Log.d(
                TAG,
                "Scheduling daily logging reminder at ${settings.dailyLoggingReminderHour}:${settings.dailyLoggingReminderMinute} (delay=${initialDelayMs}ms)"
            )
            workManager.enqueueUniquePeriodicWork(
                DAILY_LOGGING_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            workManager.cancelUniqueWork(DAILY_LOGGING_WORK_NAME)
        }
    }

    /**
     * Cancels all scheduled reminder jobs.
     */
    fun cancelAll(context: Context) {
        val workManager = getWorkManagerSafely(context) ?: return
        workManager.cancelUniqueWork(BILL_DEBT_WORK_NAME)
        workManager.cancelUniqueWork(DAILY_LOGGING_WORK_NAME)
    }
}

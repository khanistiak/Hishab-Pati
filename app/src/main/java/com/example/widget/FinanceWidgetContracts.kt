package com.example.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.MainActivity

/**
 * Shared deep-link action constants and safe PendingIntent builders for the
 * resizable home-screen finance widget.
 */
object FinanceWidgetContracts {
    const val EXTRA_WIDGET_ACTION = "com.example.widget.EXTRA_WIDGET_ACTION"
    const val EXTRA_WIDGET_TRANSACTION_ID = "com.example.widget.EXTRA_WIDGET_TRANSACTION_ID"

    const val ACTION_OPEN_HOME = "com.example.widget.ACTION_OPEN_HOME"
    const val ACTION_ADD_TRANSACTION = "com.example.widget.ACTION_ADD_TRANSACTION"
    const val ACTION_VOICE = "com.example.widget.ACTION_VOICE"
    const val ACTION_EXPENSE = "com.example.widget.ACTION_EXPENSE"
    const val ACTION_INCOME = "com.example.widget.ACTION_INCOME"
    const val ACTION_TRANSFER = "com.example.widget.ACTION_TRANSFER"
    const val ACTION_SEE_ALL = "com.example.widget.ACTION_SEE_ALL"
    const val ACTION_OPEN_TRANSACTION = "com.example.widget.ACTION_OPEN_TRANSACTION"
    const val ACTION_TOGGLE_HIDE_BALANCE = "com.example.widget.ACTION_TOGGLE_HIDE_BALANCE"
    const val ACTION_TOGGLE_CASHFLOW_PERIOD = "com.example.widget.ACTION_TOGGLE_CASHFLOW_PERIOD"
    const val ACTION_OPEN_BUDGETS = "com.example.widget.ACTION_OPEN_BUDGETS"
    const val ACTION_OPEN_DEBTS = "com.example.widget.ACTION_OPEN_DEBTS"
    const val ACTION_OPEN_BILLS = "com.example.widget.ACTION_OPEN_BILLS"
    const val ACTION_OPEN_SAVINGS_GOALS = "com.example.widget.ACTION_OPEN_SAVINGS_GOALS"

    const val SLOT_ROOT = 1
    const val SLOT_HERO = 2
    const val SLOT_VOICE = 3
    const val SLOT_EXPENSE = 4
    const val SLOT_INCOME = 5
    const val SLOT_TRANSFER = 6
    const val SLOT_SEE_ALL = 7
    const val SLOT_ADD = 8
    const val SLOT_COMPACT_ROOT = 9
    const val SLOT_COMPACT_ADD = 10
    const val SLOT_EYE_TOGGLE = 11
    const val SLOT_COMPACT_EYE_TOGGLE = 12
    const val SLOT_CASHFLOW_PERIOD_TOGGLE = 13
    const val SLOT_COMPACT_CASHFLOW_PERIOD_TOGGLE = 14
    const val SLOT_COMPACT_VOICE = 15
    const val SLOT_TX_BASE = 20
    const val SLOT_SECTION_ROW_BASE = 40

    private const val REQUEST_CODE_STRIDE = 100

    /**
     * Generates a deterministic, collision-free requestCode per (appWidgetId, targetSlot)
     * and attaches a unique Intent action so Android's PendingIntent cache never merges
     * different widget button intents together.
     */
    fun createLaunchPendingIntent(
        context: Context,
        appWidgetId: Int,
        slot: Int,
        widgetAction: String,
        transactionId: String? = null
    ): PendingIntent? {
        return runCatching {
            val appCtx = context.applicationContext ?: context
            val safeWidgetId = if (appWidgetId > 0) appWidgetId else 1
            val requestCode = (safeWidgetId and 0x000FFFFF) * REQUEST_CODE_STRIDE + slot

            val intent = Intent(appCtx, MainActivity::class.java).apply {
                action = if (!transactionId.isNullOrBlank()) {
                    "${widgetAction}_${safeWidgetId}_$slot"
                } else {
                    "${widgetAction}_$safeWidgetId"
                }
                putExtra(EXTRA_WIDGET_ACTION, widgetAction)
                if (!transactionId.isNullOrBlank()) {
                    putExtra(EXTRA_WIDGET_TRANSACTION_ID, transactionId)
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

            PendingIntent.getActivity(
                appCtx,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }.getOrNull()
    }

    /**
     * Creates a collision-free broadcast PendingIntent targeting the widget AppWidgetProvider
     * directly with an explicit component and distinct requestCode.
     */
    fun createBroadcastPendingIntent(
        context: Context,
        providerClass: Class<*>,
        appWidgetId: Int,
        slot: Int,
        widgetAction: String
    ): PendingIntent? {
        return runCatching {
            val appCtx = context.applicationContext ?: context
            val safeWidgetId = if (appWidgetId > 0) appWidgetId else 1
            val requestCode = (safeWidgetId and 0x000FFFFF) * REQUEST_CODE_STRIDE + slot

            val intent = Intent(appCtx, providerClass).apply {
                action = widgetAction
                putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, safeWidgetId)
            }

            PendingIntent.getBroadcast(
                appCtx,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }.getOrNull()
    }
}

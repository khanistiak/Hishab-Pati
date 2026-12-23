package com.example.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.update.ChangelogExtractor
import com.example.data.update.GitHubReleaseInfo
import com.example.ui.screens.notifications.AppNotification

object NotificationHelper {

    const val CHANNEL_ID = "hishab_pati_notifications"
    private const val CHANNEL_NAME = "Hishab Pati Alerts & Reminders"
    private const val CHANNEL_DESC = "Bill reminders, budget alerts, and transaction notifications"

    const val UPDATE_CHANNEL_ID = "hishab_pati_updates"
    private const val UPDATE_CHANNEL_NAME = "App Updates"
    private const val UPDATE_CHANNEL_DESC = "Notifications about new releases and updates for Hishab Pati"

    const val FCM_UPDATE_CHANNEL_ID = "app_updates_channel"
    const val APP_UPDATES_TOPIC = "app_updates"
    const val FCM_TYPE_APP_UPDATE = "app_update"

    const val ACTION_NOTIFICATION_CLICK = "com.example.ACTION_NOTIFICATION_CLICK"
    const val ACTION_NOTIFICATION_DISMISSED = "com.example.ACTION_NOTIFICATION_DISMISSED"
    const val ACTION_RECORD_PAYMENT = "com.example.ACTION_RECORD_PAYMENT"

    const val EXTRA_NOTIFICATION_ID = "EXTRA_NOTIFICATION_ID"
    const val EXTRA_DESTINATION_TYPE = "EXTRA_DESTINATION_TYPE"
    const val EXTRA_TARGET_ENTITY_ID = "EXTRA_TARGET_ENTITY_ID"
    const val EXTRA_TARGET_SEARCH_QUERY = "EXTRA_TARGET_SEARCH_QUERY"
    const val EXTRA_TARGET_AMOUNT = "EXTRA_TARGET_AMOUNT"
    const val EXTRA_OPEN_RECORD_PAYMENT = "EXTRA_OPEN_RECORD_PAYMENT"
    const val EXTRA_IS_UPDATE_NOTIFICATION = "EXTRA_IS_UPDATE_NOTIFICATION"
    const val UPDATE_NOTIFICATION_ID = 2027001

    fun hasNotificationPermission(context: Context): Boolean {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val mainChannel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = CHANNEL_DESC
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(mainChannel)

            val updateChannel = NotificationChannel(UPDATE_CHANNEL_ID, UPDATE_CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH).apply {
                description = UPDATE_CHANNEL_DESC
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(updateChannel)

            val fcmUpdateChannel = NotificationChannel(FCM_UPDATE_CHANNEL_ID, UPDATE_CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH).apply {
                description = UPDATE_CHANNEL_DESC
                enableVibration(true)
                setShowBadge(true)
            }
            notificationManager.createNotificationChannel(fcmUpdateChannel)
        }
    }

    fun postSystemNotification(
        context: Context,
        notif: AppNotification,
        isBn: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        val manager = NotificationManagerCompat.from(context)

        // Tap Intent -> Open app and navigate to the target screen
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_NOTIFICATION_CLICK
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTIFICATION_ID, notif.id)
            putExtra(EXTRA_DESTINATION_TYPE, notif.destinationType.name)
            putExtra(EXTRA_TARGET_ENTITY_ID, notif.targetEntityId)
            putExtra(EXTRA_TARGET_SEARCH_QUERY, notif.targetSearchQuery)
            putExtra(EXTRA_TARGET_AMOUNT, notif.targetAmount ?: 0.0)
        }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notif.id.hashCode(),
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Dismiss Intent -> BroadcastReceiver to update NotificationStore
        val dismissIntent = Intent(context, NotificationDismissReceiver::class.java).apply {
            action = ACTION_NOTIFICATION_DISMISSED
            putExtra(EXTRA_NOTIFICATION_ID, notif.id)
        }

        val deletePendingIntent = PendingIntent.getBroadcast(
            context,
            notif.id.hashCode() + 100000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isBn) notif.titleBn else notif.title
        val message = if (isBn) notif.messageBn else notif.message

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(deletePendingIntent)
            .setAutoCancel(true)

        // Safe one-tap action for debt & bill reminders: opens the confirmation flow (no silent mutation)
        val supportsRecordPayment = (
            notif.destinationType == com.example.ui.screens.notifications.NotificationDestinationType.DEBT ||
                notif.destinationType == com.example.ui.screens.notifications.NotificationDestinationType.BILL
            ) && !notif.targetEntityId.isNullOrBlank()
        if (supportsRecordPayment) {
            val payIntent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_RECORD_PAYMENT
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_NOTIFICATION_ID, notif.id)
                putExtra(EXTRA_DESTINATION_TYPE, notif.destinationType.name)
                putExtra(EXTRA_TARGET_ENTITY_ID, notif.targetEntityId)
                putExtra(EXTRA_TARGET_SEARCH_QUERY, notif.targetSearchQuery)
                putExtra(EXTRA_TARGET_AMOUNT, notif.targetAmount ?: 0.0)
                putExtra(EXTRA_OPEN_RECORD_PAYMENT, true)
            }
            val payPendingIntent = PendingIntent.getActivity(
                context,
                notif.id.hashCode() + 200000,
                payIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val actionLabel = if (isBn) "পেমেন্ট রেকর্ড করুন" else "Record Payment"
            builder.addAction(
                R.drawable.ic_launcher_foreground,
                actionLabel,
                payPendingIntent
            )
        }

        try {
            manager.notify(notif.id.hashCode(), builder.build())
        } catch (_: SecurityException) {
            // Permission not granted
        }
    }

    fun cancelNotification(context: Context, notifId: String) {
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(notifId.hashCode())
    }

    fun cancelAllNotifications(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        manager.cancelAll()
    }

    fun syncSystemNotifications(
        context: Context,
        notifications: List<AppNotification>,
        isBn: Boolean,
        enabled: Boolean
    ) {
        if (!enabled) {
            cancelAllNotifications(context)
            return
        }

        // Only post notifications that are active and not read
        val activeNotifs = notifications.filter { !it.isRead }
        activeNotifs.forEach { notif ->
            postSystemNotification(context, notif, isBn)
        }
    }

    fun postUpdateAvailableNotification(
        context: Context,
        releaseInfo: GitHubReleaseInfo,
        isBn: Boolean
    ) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }

        createNotificationChannel(context)

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_NOTIFICATION_CLICK
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_IS_UPDATE_NOTIFICATION, true)
        }

        val contentPendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cleanVersion = releaseInfo.versionName.trim().trimStart { it == 'v' || it == 'V' }
        val title = if (isBn) {
            "নতুন আপডেট উপলব্ধ • v$cleanVersion"
        } else {
            "New Update Available • v$cleanVersion"
        }

        val cleanNotes = ChangelogExtractor.extractChanges(releaseInfo.releaseNotes)
            .take(3)
            .joinToString("\n")

        val message = if (cleanNotes.isNotBlank()) {
            cleanNotes
        } else if (isBn) {
            "হিসাব পাতি-এর নতুন সংস্করণ ডাউনলোড করতে ট্যাপ করুন।"
        } else {
            "Tap to download and install the latest version."
        }

        val builder = NotificationCompat.Builder(context, UPDATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(if (cleanNotes.isNotBlank()) cleanNotes.replace("\n", " • ") else message)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(message)
                    .setSummaryText(if (isBn) "অ্যাপ আপডেট" else "App Update")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)

        try {
            manager.notify(UPDATE_NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // Notifications disallowed
        } catch (_: Exception) {
            // Guard against any system notification error
        }
    }

    fun cancelUpdateNotification(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(UPDATE_NOTIFICATION_ID)
    }

    fun subscribeToAppUpdatesTopic() {
        try {
            val messagingClass = Class.forName("com.google.firebase.messaging.FirebaseMessaging")
            val getInstanceMethod = messagingClass.getMethod("getInstance")
            val messagingInstance = getInstanceMethod.invoke(null)
            val subscribeMethod = messagingClass.getMethod("subscribeToTopic", String::class.java)
            subscribeMethod.invoke(messagingInstance, APP_UPDATES_TOPIC)
        } catch (_: Exception) {
            // Guard against missing classes, play services, or offline errors
        } catch (_: LinkageError) {
            // Guard against missing Play Services / Firebase Messaging classes in test environments
        }
    }

    fun handlePushUpdatePayload(
        context: Context,
        title: String?,
        body: String?,
        versionTag: String?,
        isBn: Boolean
    ) {
        try {
            createNotificationChannel(context)
            val rawTag = versionTag?.trim().orEmpty()
            val versionName = com.example.data.update.GitHubUpdateManager.normalizeVersionTag(rawTag)
                .ifBlank { rawTag.trimStart { it == 'v' || it == 'V' }.trim() }
            if (versionName.isBlank()) return
            val releaseInfo = GitHubReleaseInfo(
                tagName = rawTag.ifBlank { "v$versionName" },
                versionName = versionName,
                releaseName = title?.takeIf { it.isNotBlank() } ?: "Hishab Pati v$versionName",
                releaseNotes = body?.takeIf { it.isNotBlank() }
                    ?: (if (isBn) "নতুন আপডেট উপলব্ধ।" else "New update available."),
                publishedAt = "",
                apkDownloadUrl = "",
                apkAssetName = "app-release.apk",
                apkSizeBytes = 0L
            )
            postUpdateAvailableNotification(context, releaseInfo, isBn)
        } catch (_: Exception) {
            // Guard against any notification display errors
        }
    }
}

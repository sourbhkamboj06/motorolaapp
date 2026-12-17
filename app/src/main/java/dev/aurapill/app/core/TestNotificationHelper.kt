package dev.aurapill.app.core

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import dev.aurapill.app.R

object TestNotificationHelper {

    const val TEST_CHANNEL_ID = "aurapill_test_channel"
    const val TEST_NOTIFICATION_ID = 9001

    fun postTestNotification(context: Context): Boolean {
        if (!PermissionChecker.hasPostNotificationsPermission(context)) {
            return false
        }

        val nm = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            TEST_CHANNEL_ID,
            context.getString(R.string.test_notification_channel),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)

        val notification = Notification.Builder(context, TEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.test_notification_title))
            .setContentText(context.getString(R.string.test_notification_body))
            .setAutoCancel(true)
            .setTimeoutAfter(6_000L)
            .build()

        nm.notify(TEST_NOTIFICATION_ID, notification)
        return true
    }
}

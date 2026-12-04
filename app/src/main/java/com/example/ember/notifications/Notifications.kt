package com.example.ember.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.ember.MainActivity
import com.example.ember.R

/** Everything about showing a user-facing notification, in one place. */
object Notifications {

    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_NUDGES = "nudges"

    /** True if the user allows our notifications (Android 13+ permission, or not switched off in Settings). */
    fun canPost(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    /**
     * Shows a notification. Tapping it opens the app on [openRoute] (a navigation route), or on
     * the last screen if null. Silently does nothing if notifications aren't allowed.
     */
    fun show(context: Context, id: Int, channel: String, title: String, text: String, openRoute: String? = null) {
        if (!canPost(context)) return
        createChannels(context)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent(context, openRoute, id))
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            // Permission was revoked between the check and the call — nothing to show.
        }
    }

    /** A PendingIntent that brings MainActivity to the front and asks it to open [route]. */
    fun openAppIntent(context: Context, route: String?, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (route != null) putExtra(MainActivity.EXTRA_OPEN_ROUTE, route)
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_REMINDERS, "Reminders", NotificationManager.IMPORTANCE_DEFAULT)
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_NUDGES, "Journaling nudges", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Daily gratitude prompt and weekly review"
            }
        )
    }
}

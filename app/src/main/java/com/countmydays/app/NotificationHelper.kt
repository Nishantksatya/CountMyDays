package com.countmydays.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/** Creates the notification channel and posts the daily reminder. */
object NotificationHelper {

    const val CHANNEL_ID = "daily_quote_reminder"
    const val DAILY_NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    /** True when the app is allowed to post notifications (Android 13+ runtime permission). */
    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    fun showDailyReminder(context: Context) {
        if (!canPost(context)) return
        ensureChannel(context)

        val prefs = Prefs(context)
        val days = Countdown.daysLeft(prefs.targetEpochDay)
        val target = Countdown.formatDate(Countdown.targetDate(prefs.targetEpochDay))
        val quote = QuoteStore.quoteForToday(context).quote

        val title = when {
            days > 0L -> context.getString(R.string.notif_title_countdown, days, target)
            days == 0L -> context.getString(R.string.notif_title_today)
            else -> context.getString(R.string.notif_title_past, -days)
        }
        val message = "${quote.text} - ${quote.author}"

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(DAILY_NOTIFICATION_ID, notification)
    }
}

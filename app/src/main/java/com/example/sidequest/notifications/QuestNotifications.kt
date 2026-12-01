package com.example.sidequest.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.sidequest.R
import androidx.core.net.toUri

/** Reminders and cancellation updates have separate user-controlled Android channels. */
object QuestNotifications {
    const val CHANNEL_ID = "quest_reminders"
    const val UPDATES_CHANNEL_ID = "quest_updates"
    const val OPEN_SCHEDULE = "open_schedule"

    fun showReminder(context: Context, uid: String, event: com.example.sidequest.events.Event): Boolean {
        createChannel(context)
        if (!canNotify(context)) return false
        val tag = android.net.Uri.encode(uid) + "/" + android.net.Uri.encode(event.id)
        val intent = com.example.sidequest.navigation.eventDetailsIntent(context, event).apply {
            data = "sidequest://event/$tag".toUri()
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tap = PendingIntent.getActivity(context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val body = context.getString(R.string.notification_reminder_body, event.time, event.location)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_quest)
            .setContentTitle(event.title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(tag, 0, notification)
            true
        } catch (_: SecurityException) { false }
    }

    fun showCancellation(context: Context, uid: String, event: com.example.sidequest.events.Event): Boolean {
        createChannel(context)
        if (!canNotify(context, UPDATES_CHANNEL_ID)) return false
        val intent = com.example.sidequest.navigation.eventDetailsIntent(context, event).apply {
            data =
                ("sidequest://cancelled/" + android.net.Uri.encode(uid) + "/" + android.net.Uri.encode(
                    event.id
                )).toUri()
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tap = PendingIntent.getActivity(context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val body = event.cancellationReason?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.cancellation_notification_body)
        val notification = NotificationCompat.Builder(context, UPDATES_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_quest)
            .setContentTitle(context.getString(R.string.cancellation_notification_title, event.title))
            .setContentText(body).setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(tap).setAutoCancel(true).setCategory(NotificationCompat.CATEGORY_EVENT)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build()
        return try {
            NotificationManagerCompat.from(context).notify("cancelled/" + android.net.Uri.encode(uid) + "/" +
                android.net.Uri.encode(event.id), 0, notification)
            true
        } catch (_: SecurityException) { false }
    }

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID,
                context.getString(R.string.notification_channel_name), NotificationManager.IMPORTANCE_DEFAULT)
            channel.description = context.getString(R.string.notification_channel_description)
            // Recreating the same channel is safe and preserves the user's settings.
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
            manager.createNotificationChannel(NotificationChannel(UPDATES_CHANNEL_ID,
                context.getString(R.string.cancellation_channel_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = context.getString(R.string.cancellation_channel_description)
            })
        }
    }

    fun canNotify(context: Context, channelId: String = CHANNEL_ID): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < 26 || context.getSystemService(NotificationManager::class.java)
            .getNotificationChannel(channelId)?.importance != NotificationManager.IMPORTANCE_NONE
    }

}

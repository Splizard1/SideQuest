package com.example.sidequest.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.sidequest.events.Event
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import org.json.JSONObject
import androidx.core.content.edit

object QuestReminderScheduler {
    private fun preferences(context: Context) = context.getSharedPreferences("quest_reminders", Context.MODE_PRIVATE)
    private fun key(uid: String, id: String) = Uri.encode(uid) + "/" + Uri.encode(id)
    private val gson = Gson()

    private fun pending(context: Context, uid: String, id: String): PendingIntent =
        PendingIntent.getBroadcast(context, 0, Intent(context, QuestReminderReceiver::class.java).apply {
            action = "com.example.sidequest.QUEST_REMINDER"
            data = Uri.parse("sidequest://reminder/" + key(uid, id))
            putExtra("uid", uid)
            putExtra("event_id", id)
        }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun record(context: Context, uid: String, id: String): JSONObject? = try {
        preferences(context).getString(key(uid, id), null)?.let { JSONObject(it) }
    } catch (_: RuntimeException) { null }

    fun schedule(context: Context, uid: String, event: Event) {
        val start = ReminderTiming.startMillis(event.startDateTime)
        if (start == null) { cancel(context, uid, event.id); return }
        val old = record(context, uid, event.id)
        // Metadata refreshes must not repost a reminder which has already been delivered.
        val delivered = old?.optLong("start") == start && old.optBoolean("delivered")
        val payload = JSONObject().put("uid", uid).put("id", event.id)
            .put("start", start).put("delivered", delivered).put("event", gson.toJson(event))
        preferences(context).edit { putString(key(uid, event.id), payload.toString()) }
        if (!delivered) arm(context, uid, event.id, start)
    }

    private fun arm(context: Context, uid: String, id: String, start: Long) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        val operation = pending(context, uid, id)
        val trigger = if (ReminderPreferences.enabled(context, uid)) ReminderTiming.triggerMillis(
            start, System.currentTimeMillis(), ReminderPreferences.minutes(context, uid) * 60_000L) else null
        if (trigger == null) alarm.cancel(operation)
        else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
    }

    fun cancel(context: Context, uid: String, id: String) {
        val operation = pending(context, uid, id)
        context.getSystemService(AlarmManager::class.java).cancel(operation)
        operation.cancel()
        preferences(context).edit { remove(key(uid, id)) }
        androidx.core.app.NotificationManagerCompat.from(context).cancel(key(uid, id), 0)
    }

    fun restore(context: Context) {
        val current = FirebaseAuth.getInstance().currentUser?.uid
        records(context).forEach { record ->
            val uid = record.getString("uid")
            val id = record.getString("id")
            if (uid != current) cancel(context, uid, id)
            else {
                if (!ReminderPreferences.enabled(context, uid)) {
                    context.getSystemService(AlarmManager::class.java).cancel(pending(context, uid, id))
                    androidx.core.app.NotificationManagerCompat.from(context).cancel(key(uid, id), 0)
                } else if (!record.optBoolean("delivered")) arm(context, uid, id, record.getLong("start"))
            }
        }
    }

    fun reconcile(context: Context, uid: String, events: List<Event>, removeMissing: Boolean) {
        if (removeMissing) {
            val ids = events.map { it.id }.toSet()
            records(context).filter { it.optString("uid") == uid && it.optString("id") !in ids }
                .forEach { cancel(context, uid, it.getString("id")) }
        }
        events.forEach { schedule(context, uid, it) }
    }

    private fun records(context: Context): List<JSONObject> = preferences(context).all.values.mapNotNull {
        try { JSONObject(it as String) } catch (_: RuntimeException) { null }
    }

    fun deliver(context: Context, uid: String, id: String) {
        if (FirebaseAuth.getInstance().currentUser?.uid != uid) { cancel(context, uid, id); return }
        if (!ReminderPreferences.enabled(context, uid)) return
        val payload = record(context, uid, id) ?: return
        val start = payload.getLong("start")
        if (payload.optBoolean("delivered") || start <= System.currentTimeMillis()) return
        // Never deliver early
        if (System.currentTimeMillis() < start - ReminderPreferences.minutes(context, uid) * 60_000L) {
            arm(context, uid, id, start)
            return
        }
        val event = try { gson.fromJson(payload.getString("event"), Event::class.java) }
            catch (_: RuntimeException) { return }
        if (QuestNotifications.showReminder(context, uid, event)) {
            payload.put("delivered", true)
            preferences(context).edit().putString(key(uid, id), payload.toString()).commit()
        }
    }
}

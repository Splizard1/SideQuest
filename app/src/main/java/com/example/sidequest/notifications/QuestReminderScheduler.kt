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
import androidx.core.net.toUri

object QuestReminderScheduler {
    private fun preferences(context: Context) = context.getSharedPreferences("quest_reminders", Context.MODE_PRIVATE)
    private fun key(uid: String, id: String) = Uri.encode(uid) + "/" + Uri.encode(id)
    private val gson = Gson()

    private fun pending(context: Context, uid: String, id: String): PendingIntent =
        PendingIntent.getBroadcast(context, 0, Intent(context, QuestReminderReceiver::class.java).apply {
            action = "com.example.sidequest.QUEST_REMINDER"
            data = ("sidequest://reminder/" + key(uid, id)).toUri()
            putExtra("uid", uid)
            putExtra("event_id", id)
        }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun record(context: Context, uid: String, id: String): JSONObject? = try {
        preferences(context).getString(key(uid, id), null)?.let { JSONObject(it) }
    } catch (_: RuntimeException) { null }

    fun schedule(context: Context, uid: String, event: Event) {
        if (com.example.sidequest.community.CommunityCancellation.isCancelled(event.status)) {
            cancel(context, uid, event.id); return
        }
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
        val minutes = EventReminderPreferences.minutes(context, uid, id)
        val trigger = minutes?.let { ReminderTiming.triggerMillis(start, System.currentTimeMillis(), it * 60_000L) }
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
                if (EventReminderPreferences.minutes(context, uid, id) == null) {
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

    fun deliver(context: Context, uid: String, id: String, finished: () -> Unit = {}) {
        if (FirebaseAuth.getInstance().currentUser?.uid != uid) { cancel(context, uid, id); finished(); return }
        val minutes = EventReminderPreferences.minutes(context, uid, id) ?: run { finished(); return }
        val payload = record(context, uid, id) ?: run { finished(); return }
        val start = payload.getLong("start")
        if (payload.optBoolean("delivered") || start <= System.currentTimeMillis()) { finished(); return }
        if (System.currentTimeMillis() < start - minutes * 60_000L) {
            arm(context, uid, id, start); finished(); return
        }
        val event = try { gson.fromJson(payload.getString("event"), Event::class.java) }
            catch (_: RuntimeException) { finished(); return }
        fun post(current: Event) {
            if (FirebaseAuth.getInstance().currentUser?.uid != uid) return
            val latest = record(context, uid, id) ?: return
            val currentMinutes = EventReminderPreferences.minutes(context, uid, id) ?: return
            if (latest.optBoolean("delivered") || start <= System.currentTimeMillis()) return
            // A preference can change while a community event is being checked online.
            if (System.currentTimeMillis() < start - currentMinutes * 60_000L) {
                arm(context, uid, id, start)
                return
            }
            if (QuestNotifications.showReminder(context, uid, current)) {
                payload.put("delivered", true)
                preferences(context).edit(commit = true) {
                    putString(
                        key(uid, id),
                        payload.toString()
                    )
                }
            }
        }
        if (event.source != "community") { post(event); finished(); return }
        val communityId = event.communityQuestId?.takeIf { it.isNotBlank() && "/" !in it }
        if (communityId == null) { cancel(context, uid, id); finished(); return }
        // A closed app may have missed cancellation. Don't rely on old snapshots.
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        var completed = false
        fun retryLater() {
            if (FirebaseAuth.getInstance().currentUser?.uid != uid || record(context, uid, id) == null ||
                EventReminderPreferences.minutes(context, uid, id) == null) return
            val trigger = minOf(System.currentTimeMillis() + 5 * 60_000, start - 5_000)
            if (trigger > System.currentTimeMillis()) context.getSystemService(AlarmManager::class.java)
                .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending(context, uid, id))
        }
        val timeout = Runnable {
            if (!completed) { completed = true; retryLater(); finished() }
        }
        handler.postDelayed(timeout, 8_000)
        com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("communityQuests")
            .document(communityId).get(com.google.firebase.firestore.Source.SERVER).addOnCompleteListener { task ->
                if (completed) return@addOnCompleteListener
                completed = true
                handler.removeCallbacks(timeout)
                try {
                    if (FirebaseAuth.getInstance().currentUser?.uid != uid || record(context, uid, id) == null)
                        return@addOnCompleteListener
                    if (!task.isSuccessful) {
                        if ((task.exception as? com.google.firebase.firestore.FirebaseFirestoreException)?.code ==
                            com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) cancel(context, uid, id)
                        else retryLater()
                    } else {
                        val data = task.result.data
                        val status = data?.get("status") as? String
                        if (com.example.sidequest.community.CommunityCancellation.isCancelled(status)) {
                            CancellationAlerts.record(context, uid, event.copy(status = "cancelled",
                                cancellationReason = data?.get("cancellationReason") as? String))
                            cancel(context, uid, id)
                        } else {
                            val current = data?.let { com.example.sidequest.community.CommunityEventMapper.fromMap(communityId, it) }
                            if (current == null) cancel(context, uid, id)
                            else if (current.startDateTime != event.startDateTime) schedule(context, uid, current)
                            else post(current)
                        }
                    }
                } finally { finished() }
            }
    }
}

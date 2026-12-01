package com.example.sidequest.notifications

import android.content.Context
import android.net.Uri
import com.example.sidequest.events.Event
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import org.json.JSONObject
import androidx.core.content.edit

/** One cancellation notice per scheduled event/account, surviving restarts. */
object CancellationAlerts {
    private val gson = Gson()
    private fun store(context: Context) = context.getSharedPreferences("quest_cancellation_alerts", Context.MODE_PRIVATE)
    private fun key(uid: String, id: String) = Uri.encode(uid) + "/" + Uri.encode(id)
    private fun records(context: Context) = store(context).all.values.mapNotNull {
        try { JSONObject(it as String) } catch (_: RuntimeException) { null }
    }
    fun record(context: Context, uid: String, event: Event) {
        if (FirebaseAuth.getInstance().currentUser?.uid != uid) return
        val existing = records(context).firstOrNull { it.optString("uid") == uid && it.optString("id") == event.id }
        if (existing?.optBoolean("sent") == true) return
        val data = JSONObject().put("uid", uid).put("id", event.id).put("event", gson.toJson(event)).put("sent", false)
        store(context).edit { putString(key(uid, event.id), data.toString()) }
        flush(context)
    }
    fun flush(context: Context) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        records(context).filter { it.optString("uid") == uid && !it.optBoolean("sent") }.forEach { data ->
            val event = try { gson.fromJson(data.getString("event"), Event::class.java) }
                catch (_: RuntimeException) { return@forEach }
            if (QuestNotifications.showCancellation(context, uid, event)) {
                data.put("sent", true)
                store(context).edit { putString(key(uid, event.id), data.toString()) }
            }
        }
    }
    fun retainScheduled(context: Context, uid: String, ids: Set<String>) {
        records(context).filter { it.optString("uid") == uid && it.optString("id") !in ids }.forEach { data ->
            val id = data.getString("id")
            androidx.core.app.NotificationManagerCompat.from(context).cancel("cancelled/" + key(uid, id), 0)
            if (!data.optBoolean("sent")) store(context).edit { remove(key(uid, id)) }
        }
    }
    fun clearOtherAccounts(context: Context) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        records(context).filter { it.optString("uid") != uid }.forEach { data ->
            androidx.core.app.NotificationManagerCompat.from(context).cancel(
                "cancelled/" + key(data.getString("uid"), data.getString("id")), 0)
        }
    }
}

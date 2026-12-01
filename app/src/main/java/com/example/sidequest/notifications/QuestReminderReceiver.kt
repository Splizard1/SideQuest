package com.example.sidequest.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** starts even when the Activity is no longer running. */
class QuestReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in listOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_MY_PACKAGE_REPLACED)) {
            QuestReminderScheduler.restore(context)
        } else {
            val uid = intent.getStringExtra("uid") ?: return
            val id = intent.getStringExtra("event_id") ?: return
            val result = goAsync()
            QuestReminderScheduler.deliver(context, uid, id) { result.finish() }
        }
    }
}

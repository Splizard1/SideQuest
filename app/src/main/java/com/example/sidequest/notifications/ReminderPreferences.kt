package com.example.sidequest.notifications

import android.content.Context
import androidx.core.content.edit

/** Reminder choices are set to each account on this device. */
object ReminderPreferences {
    val leadMinutes = listOf(15, 30, 60, 120, 1440)
    private fun store(context: Context, uid: String) =
        context.getSharedPreferences("reminder_settings_$uid", Context.MODE_PRIVATE)
    fun enabled(context: Context, uid: String) = store(context, uid).getBoolean("enabled", true)
    fun minutes(context: Context, uid: String) = store(context, uid).getInt("minutes", 60)
        .takeIf { it in leadMinutes } ?: 60
    fun setEnabled(context: Context, uid: String, enabled: Boolean) {
        store(context, uid).edit { putBoolean("enabled", enabled) }
        QuestReminderScheduler.restore(context)
    }
    fun setMinutes(context: Context, uid: String, minutes: Int) {
        require(minutes in leadMinutes)
        store(context, uid).edit { putInt("minutes", minutes) }
        QuestReminderScheduler.restore(context)
    }
}

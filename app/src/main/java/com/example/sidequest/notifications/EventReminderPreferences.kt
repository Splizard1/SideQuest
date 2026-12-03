package com.example.sidequest.notifications

import android.content.Context
import android.net.Uri
import com.example.sidequest.R
import com.example.sidequest.events.Event

/** Per-event overrides persist on this device and are isolated by Firebase account. */
object EventReminderPreferences {
    private fun store(context: Context, uid: String) =
        context.getSharedPreferences("event_reminder_settings_$uid", Context.MODE_PRIVATE)

    fun choice(context: Context, uid: String, eventId: String): Int =
        store(context, uid).getInt(Uri.encode(eventId), EventReminderPolicy.DEFAULT)
            .takeIf { it in EventReminderPolicy.choices } ?: EventReminderPolicy.DEFAULT

    fun minutes(context: Context, uid: String, eventId: String): Int? =
        EventReminderPolicy.effectiveMinutes(ReminderPreferences.enabled(context, uid),
            ReminderPreferences.minutes(context, uid), choice(context, uid, eventId))

    fun setChoice(context: Context, uid: String, eventId: String, choice: Int) {
        require(choice in EventReminderPolicy.choices)
        store(context, uid).edit().putInt(Uri.encode(eventId), choice).apply()
        QuestReminderScheduler.restore(context)
    }

    fun labels(context: Context, uid: String): Array<String> {
        val leadLabels = context.resources.getStringArray(R.array.reminder_lead_options)
            .map { context.getString(R.string.event_reminder_before, it) }.toTypedArray()
        val defaultLabel = leadLabels[ReminderPreferences.leadMinutes.indexOf(ReminderPreferences.minutes(context, uid))]
        return arrayOf(context.getString(R.string.event_reminder_default, defaultLabel)) +
            leadLabels + context.getString(R.string.event_reminder_none)
    }

    fun summary(context: Context, uid: String, eventId: String): String {
        if (!ReminderPreferences.enabled(context, uid)) return context.getString(R.string.event_reminder_global_off)
        val index = EventReminderPolicy.choices.indexOf(choice(context, uid, eventId))
        return context.getString(R.string.event_reminder_summary, labels(context, uid)[index])
    }

    fun summary(context: Context, uid: String, event: Event): String =
        if (com.example.sidequest.community.CommunityCancellation.isCancelled(event.status) ||
            (ReminderTiming.startMillis(event.startDateTime) ?: 0L) <= System.currentTimeMillis())
            context.getString(R.string.event_reminder_unavailable)
        else summary(context, uid, event.id)
}

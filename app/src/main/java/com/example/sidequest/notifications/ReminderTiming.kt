package com.example.sidequest.notifications

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale

object ReminderTiming {
    const val HOUR = 60 * 60 * 1000L
    fun startMillis(timestamp: String?): Long? {
        if (timestamp == null) return null
        if (!timestamp.matches(Regex("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(Z|[+-]\\d{2}:\\d{2})"))) return null
        val position = ParsePosition(0)
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).apply {
            isLenient = false
        }.parse(timestamp, position)?.time?.takeIf { position.index == timestamp.length }
    }
    // Events added within the reminder window get a reminder in a bit, rather than an alarm in the past.
    fun triggerMillis(start: Long, now: Long, leadMillis: Long = HOUR): Long? =
        if (start <= now + 5_000) null else maxOf(start - leadMillis, now + 5_000)
}

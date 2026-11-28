package com.example.sidequest.schedule

import com.example.sidequest.events.Event
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale

/** Unknown dates stay visible at the end. Never sort by the formatted display date. */
fun groupSchedule(events: List<Event>): Map<String?, List<Event>> {
    fun day(event: Event): String? {
        val value = event.localDate ?: return null
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.UK).apply { isLenient = false }
        val position = ParsePosition(0)
        return value.takeIf {
            it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) &&
                parser.parse(it, position) != null && position.index == it.length
        }
    }
    return events.sortedWith(compareBy<Event> { day(it) ?: "9999-99-99" }
        .thenBy { it.localTime ?: "99:99:99" }
        .thenBy { it.title.lowercase(Locale.UK) }
        .thenBy { it.id }).groupBy { day(it) }
}

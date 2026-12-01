package com.example.sidequest.community

import com.example.sidequest.attendance.AttendancePolicy
import com.example.sidequest.events.Event
import com.example.sidequest.events.EventDateRange
import com.example.sidequest.location.EventSearchSettings
import com.example.sidequest.notifications.ReminderTiming
import java.util.Locale

/** All approved community results are filtered together, independently of Ticketmaster pages. */
object CommunityEventSearch {
    fun matches(event: Event, settings: EventSearchSettings, category: String, keyword: String,
        dates: EventDateRange?, now: Long): Boolean {
        val start = ReminderTiming.startMillis(event.startDateTime) ?: return false
        if (!event.hasCoordinates || start < maxOf(now, dates?.startMillis() ?: 0)) return false
        if (dates != null && start > dates.endMillis()) return false
        val categoryMatches = when (category) {
            "" -> true
            "Arts & Theatre" -> event.category in listOf("Arts & Theatre", "Comedy")
            "Other" -> event.category in listOf("Other", "Miscellaneous", "Food & Drink", "Outdoors", "Community")
            else -> event.category == category
        }
        if (!categoryMatches) return false
        val text = listOf(event.title, event.description, event.location, event.venueAddress.orEmpty(),
            event.category).joinToString(" ").lowercase(Locale.ROOT)
        if (keyword.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            .any { !text.contains(it.lowercase(Locale.ROOT)) }) return false
        val distance = AttendancePolicy.distanceMetres(settings.latitude, settings.longitude,
            event.latitude!!, event.longitude!!)
        return distance <= settings.radiusMiles * 1609.344
    }
}

package com.example.sidequest.events

import com.example.sidequest.R

data class Event(
    val id: String,
    val title: String,
    val date: String,
    val location: String,
    val category: String,
    val imageResId: Int = R.drawable.ic_quest_landscape,
    val time: String = "Time to be confirmed",
    val entryCost: String = "Entry cost to be confirmed",
    val imageUrl: String? = null,
    val description: String = "No further description is available.",
    val latitude: Double? = null,
    val longitude: Double? = null,
    // Preserve API values for sorting and future reminders, seperate from display text.
    val startDateTime: String? = null,
    val timeZone: String? = null,
    val localDate: String? = null,
    val localTime: String? = null,
    val ticketUrl: String? = null,
    val genres: String? = null,
    val performers: String? = null,
    val status: String? = null,
    val importantInfo: String? = null,
    val venueAddress: String? = null,
    val venueInfo: String? = null,
    val source: String = "ticketmaster",
    val communityQuestId: String? = null,
    val cancellationReason: String? = null
) {
    val hasCoordinates: Boolean get() =
        latitude != null && longitude != null &&
            latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0
}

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
    val longitude: Double? = null
) {
    val hasCoordinates: Boolean get() =
        latitude != null && longitude != null &&
            latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0
}

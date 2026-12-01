package com.example.sidequest.saved

import com.example.sidequest.events.Event


object SavedQuestMapper {
    fun fromMap(documentId: String, data: Map<String, Any?>): Event? {
        fun text(key: String) = (data[key] as? String)?.takeIf { it.isNotBlank() }
        fun coordinate(key: String) = when (val value = data[key]) {
            is Number -> value.toDouble()
            is String -> value.toDoubleOrNull()
            else -> null
        }?.takeIf { it.isFinite() }

        val title = text("title") ?: return null
        val id = text("eventId") ?: documentId
        if (id != documentId || id.isBlank() || "/" in id) return null
        return Event(
            id = id,
            source = text("source") ?: if (id.startsWith("community_")) "community" else "ticketmaster",
            cancellationReason = text("cancellationReason"),
            communityQuestId = text("communityQuestId") ?: id.takeIf { it.startsWith("community_") }
                ?.removePrefix("community_"),
            title = title,
            date = text("date") ?: "Date to be confirmed",
            location = text("location") ?: "Venue to be confirmed",
            category = text("category") ?: "Other",
            time = text("time") ?: "Time to be confirmed",
            entryCost = text("entryCost") ?: "Price unavailable",
            imageUrl = text("imageUrl")?.takeIf { it.startsWith("https://") },
            description = text("description") ?: "No further description is available.",
            latitude = coordinate("latitude")?.takeIf { it in -90.0..90.0 },
            longitude = coordinate("longitude")?.takeIf { it in -180.0..180.0 },
            startDateTime = text("startDateTime"),
            timeZone = text("timeZone"),
            localDate = text("localDate"),
            localTime = text("localTime"),
            ticketUrl = com.example.sidequest.events.EventLinks.bookingUrl(text("ticketUrl")),
            genres = text("genres"),
            performers = text("performers"),
            status = text("status"),
            importantInfo = text("importantInfo"),
            venueAddress = text("venueAddress"),
            venueInfo = text("venueInfo")
        )
    }
}

package com.example.sidequest.community

import com.example.sidequest.events.EventLinks
import com.google.firebase.Timestamp

/** Shared by the creator list and moderator list so both show the same stored details. */
object SubmissionMapper {
    fun fromMap(id: String, data: Map<String, Any?>): SubmissionItem? {
        val title = (data["title"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val start = data["startAt"] as? Timestamp ?: return null
        fun coordinate(key: String, range: ClosedFloatingPointRange<Double>) =
            (data[key] as? Number)?.toDouble()?.takeIf { it.isFinite() && it in range }
        return SubmissionItem(id, title, data["description"] as? String ?: "",
            data["category"] as? String ?: "Other", start.toDate().time,
            (data["endAt"] as? Timestamp)?.toDate()?.time,
            data["venueName"] as? String ?: "", data["venueAddress"] as? String ?: "",
            (data["pricePence"] as? Number)?.toLong() ?: 0, data["status"] as? String ?: "pending",
            (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0,
            data["creatorId"] as? String ?: "", data["creatorName"] as? String ?: "",
            EventLinks.bookingUrl(data["bookingUrl"] as? String),
            coordinate("latitude", -90.0..90.0), coordinate("longitude", -180.0..180.0),
            (data["rejectionReason"] as? String)?.takeIf { it.isNotBlank() },
            (data["cancellationReason"] as? String)?.takeIf { it.isNotBlank() })
    }
}

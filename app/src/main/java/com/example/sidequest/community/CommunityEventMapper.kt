package com.example.sidequest.community

import com.example.sidequest.events.Event
import com.example.sidequest.events.EventLinks
import com.google.firebase.Timestamp
import java.math.BigDecimal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Approved submissions become normal Event objects, with a source-specific ID internally. */
object CommunityEventMapper {
    const val ID_PREFIX = "community_"
    fun fromMap(id: String, data: Map<String, Any?>): Event? {
        if (id.isBlank() || "/" in id || data["status"] != "approved") return null
        val title = (data["title"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val start = (data["startAt"] as? Timestamp)?.toDate() ?: return null
        val latitude = (data["latitude"] as? Number)?.toDouble()
            ?.takeIf { it.isFinite() && it in -90.0..90.0 } ?: return null
        val longitude = (data["longitude"] as? Number)?.toDouble()
            ?.takeIf { it.isFinite() && it in -180.0..180.0 } ?: return null
        val suppliedPrice = data["pricePence"] as? Number ?: return null
        val price = suppliedPrice.toLong().takeIf {
            it in 0..1_000_000 && suppliedPrice.toDouble().isFinite() && suppliedPrice.toDouble() == it.toDouble()
        } ?: return null
        val end = (data["endAt"] as? Timestamp)?.toDate()?.takeIf { it.after(start) }
        fun format(pattern: String, date: Date, utc: Boolean = false) = SimpleDateFormat(pattern, Locale.UK).apply {
            timeZone = TimeZone.getTimeZone(if (utc) "UTC" else "Europe/London")
        }.format(date)
        val venue = (data["venueName"] as? String).orEmpty()
        return Event(id = ID_PREFIX + id, title = title,
            date = format("EEE, d MMM yyyy", start), location = venue,
            category = (data["category"] as? String)?.takeIf { it.isNotBlank() } ?: "Other",
            time = format("h:mm a", start) + (end?.let {
                " \u2013 " + format(if (format("yyyy-MM-dd", it) == format("yyyy-MM-dd", start))
                    "h:mm a" else "EEE, d MMM h:mm a", it)
            } ?: ""),
            entryCost = if (price == 0L) "Free entry" else NumberFormat.getCurrencyInstance(Locale.UK)
                .format(BigDecimal.valueOf(price, 2)),
            description = (data["description"] as? String).orEmpty(),
            latitude = latitude, longitude = longitude,
            startDateTime = format("yyyy-MM-dd'T'HH:mm:ss'Z'", start, utc = true),
            timeZone = "Europe/London", localDate = format("yyyy-MM-dd", start),
            localTime = format("HH:mm:ss", start), ticketUrl = EventLinks.bookingUrl(data["bookingUrl"] as? String),
            venueAddress = data["venueAddress"] as? String,
            source = "community", communityQuestId = id)
    }
}

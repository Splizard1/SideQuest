package com.example.sidequest.events

import com.example.sidequest.location.EventSearchSettings

import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Builds a request address only. */
object TicketmasterRequest {
    fun eventsUrl(
        apiKey: String,
        settings: EventSearchSettings,
        segmentName: String? = null,
        page: Int = 0,
        keyword: String = "",
        classificationName: String? = null,
        dateRange: EventDateRange? = null
    ): String {
        require(apiKey.isNotBlank()) { "A Ticketmaster API key is required" }
        require(page >= 0) { "Page must not be negative" }

        // Ticketmaster expects UTC dates. Start now so the search is for upcoming events.
        val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")

        val parameters = linkedMapOf(
            "apikey" to apiKey,
            "geoPoint" to geoHash(settings.latitude, settings.longitude),
            "radius" to settings.radiusMiles.toString(),
            "unit" to "miles",
            "countryCode" to "GB",
            "startDateTime" to dateFormat.format(Date(maxOf(System.currentTimeMillis(), dateRange?.startMillis() ?: 0L))),
            "sort" to "date,asc",
            "size" to "20",
            "page" to page.toString()
        )

        dateRange?.let { parameters["endDateTime"] = dateFormat.format(Date(it.endMillis())) }
        if (!segmentName.isNullOrBlank()) parameters["segmentName"] = segmentName
        // This can match a specific genre, such as Comedy, as well as broader classifications.
        if (!classificationName.isNullOrBlank()) parameters["classificationName"] = classificationName
        // Ticketmaster performs this search across its catalogue, not just our loaded page.
        if (keyword.isNotBlank()) parameters["keyword"] = keyword.trim()

        // Encode spaces and punctuation so filter values cannot break the request.
        val query = parameters.entries.joinToString("&") { (name, value) ->
            name + "=" + URLEncoder.encode(value, "UTF-8")
        }
        // Do not log this URL: it contains the API key.
        return "https://app.ticketmaster.com/discovery/v2/events.json?" + query
    }

    /**
     * A geohash expresses a location as a short string by repeatedly dividing the globe.
     * Ticketmaster recommends geoPoint instead of its deprecated latlong parameter.
     */
    private fun geoHash(latitude: Double, longitude: Double): String {
        val alphabet = "0123456789bcdefghjkmnpqrstuvwxyz"
        val lower = doubleArrayOf(-180.0, -90.0)
        val upper = doubleArrayOf(180.0, 90.0)
        val coordinates = doubleArrayOf(longitude, latitude)
        val hash = StringBuilder()
        var value = 0
        for (bit in 0 until 45) {
            val axis = bit % 2 // Alternate longitude and latitude.
            val midpoint = (lower[axis] + upper[axis]) / 2
            value = value shl 1
            if (coordinates[axis] >= midpoint) {
                value = value or 1
                lower[axis] = midpoint
            } else {
                upper[axis] = midpoint
            }
            // Each five binary decisions become one character.
            if (bit % 5 == 4) {
                hash.append(alphabet[value])
                value = 0
            }
        }
        return hash.toString()
    }
}

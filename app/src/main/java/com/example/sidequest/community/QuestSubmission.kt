package com.example.sidequest.community

import com.example.sidequest.events.EventLinks
import java.math.BigDecimal

/** Private submission data. Publishing and moderator decisions are a separate stage. */
data class QuestSubmission(
    val title: String, val description: String, val category: String,
    val startMillis: Long?, val endMillis: Long?, val venue: String, val address: String,
    val latitude: Double?, val longitude: Double?, val free: Boolean,
    val price: String, val bookingUrl: String, val confirmedPublicDetails: Boolean
) {
    enum class Problem { TITLE, DESCRIPTION, CATEGORY, START, END, VENUE, ADDRESS, LOCATION, PRICE, URL, CONSENT }
    fun problem(now: Long): Problem? = when {
        title.trim().length !in 5..120 -> Problem.TITLE
        description.trim().length !in 30..3000 -> Problem.DESCRIPTION
        category !in CATEGORIES -> Problem.CATEGORY
        startMillis == null || startMillis <= now -> Problem.START
        endMillis != null && endMillis <= startMillis -> Problem.END
        venue.trim().length !in 2..120 -> Problem.VENUE
        address.trim().length !in 5..250 -> Problem.ADDRESS
        latitude == null || longitude == null || !latitude.isFinite() || !longitude.isFinite() ||
            latitude !in -90.0..90.0 || longitude !in -180.0..180.0 -> Problem.LOCATION
        pricePence() == null || (!free && pricePence() == 0L) -> Problem.PRICE
        bookingUrl.trim().length > 500 ||
            (bookingUrl.isNotBlank() && EventLinks.bookingUrl(bookingUrl) == null) -> Problem.URL
        !confirmedPublicDetails -> Problem.CONSENT
        else -> null
    }
    fun pricePence(): Long? {
        if (free) return 0
        if (!price.trim().matches(Regex("[0-9]{1,5}(\\.[0-9]{1,2})?"))) return null
        return try { BigDecimal(price.trim()).movePointRight(2).longValueExact().takeIf { it in 0..1_000_000 } }
            catch (_: ArithmeticException) { null }
    }
    companion object {
        val CATEGORIES = listOf("Music", "Comedy", "Sports", "Arts & Theatre", "Film",
            "Food & Drink", "Outdoors", "Community", "Other")
    }
}

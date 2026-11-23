package com.example.sidequest.events

import com.example.sidequest.location.EventSearchSettings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.net.URLDecoder

class TicketmasterRequestTest {
    private fun utc(value: String): Long = java.text.SimpleDateFormat(
        "yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
        timeZone = java.util.TimeZone.getTimeZone("UTC")
    }.parse(value)!!.time

    @Test
    fun selectedSummerDatesIncludeWholeUkDaysAndSurvivePagination() {
        val range = EventDateRange(utc("2030-07-01T00:00:00Z"), utc("2030-07-02T00:00:00Z"))
        for (page in listOf(0, 1)) {
            val query = parameters(TicketmasterRequest.eventsUrl(
                "test-key", EventSearchSettings(), segmentName = "Music", page = page,
                keyword = "live", dateRange = range))
            assertEquals("2030-06-30T23:00:00Z", query["startDateTime"])
            assertEquals("2030-07-02T22:59:59Z", query["endDateTime"])
            assertEquals("Music", query["segmentName"])
            assertEquals("live", query["keyword"])
            assertEquals(page.toString(), query["page"])
        }
    }

    @Test
    fun singleDayAtClockChangeUsesActualUkDayLength() {
        val day = utc("2030-03-31T00:00:00Z")
        val range = EventDateRange(day, day)
        assertEquals(utc("2030-03-31T00:00:00Z"), range.startMillis())
        assertEquals(utc("2030-03-31T22:59:59Z"), range.endMillis())
    }

    @Test
    fun clearingDatesRemovesUpperLimit() {
        val query = parameters(TicketmasterRequest.eventsUrl("test-key", EventSearchSettings()))
        assertFalse(query.containsKey("endDateTime"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun reversedDatesAreRejected() {
        EventDateRange(2L, 1L)
    }

    private fun parameters(url: String) = URI(url).rawQuery.split("&").associate {
        val parts = it.split("=", limit = 2)
        parts[0] to URLDecoder.decode(parts[1], "UTF-8")
    }

    @Test
    fun searchUsesRadiusAndUpcomingDateWithoutRestrictingToCityBoundary() {
        val query = parameters(TicketmasterRequest.eventsUrl("test-key", EventSearchSettings()))
        assertEquals("25", query["radius"])
        assertEquals("miles", query["unit"])
        assertEquals("GB", query["countryCode"])
        assertTrue(query.getValue("startDateTime").endsWith("Z"))
        assertFalse(query.containsKey("city"))
        assertFalse(query.containsKey("segmentName"))
        assertFalse(query.containsKey("latlong"))
    }

    @Test
    fun knownCoordinateProducesExpectedGeohash() {
        // Standard geohash example: latitude 42.6, longitude -5.6 begins with ezs42.
        val settings = EventSearchSettings(latitude = 42.6, longitude = -5.6)
        val query = parameters(TicketmasterRequest.eventsUrl("test-key", settings))
        assertTrue(query.getValue("geoPoint").startsWith("ezs42"))
    }

    @Test
    fun categoryAndKeyAreEncodedAsSeparateParameters() {
        val query = parameters(TicketmasterRequest.eventsUrl(
            "test&key", EventSearchSettings(radiusMiles = 50), "Arts & Theatre", page = 1))
        assertEquals("test&key", query["apikey"])
        assertEquals("Arts & Theatre", query["segmentName"])
        assertEquals("50", query["radius"])
        assertEquals("1", query["page"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidLocationIsRejected() {
        EventSearchSettings(latitude = Double.NaN)
    }

    @Test
    fun keywordIsTrimmedEncodedAndKeptWhenRequestingAnotherPage() {
        val query = parameters(TicketmasterRequest.eventsUrl(
            "test-key", EventSearchSettings(), page = 1, keyword = "  rock & roll  "))
        assertEquals("rock & roll", query["keyword"])
        assertEquals("1", query["page"])
        assertEquals("25", query["radius"])
    }

    @Test
    fun clearingKeywordOmitsSearchRestriction() {
        val query = parameters(TicketmasterRequest.eventsUrl(
            "test-key", EventSearchSettings(), keyword = "   "))
        assertFalse(query.containsKey("keyword"))
    }

    @Test
    fun categoryAndKeywordAreAppliedTogetherOnEveryPage() {
        for (page in listOf(0, 1, 2)) {
            val query = parameters(TicketmasterRequest.eventsUrl(
                "test-key", EventSearchSettings(radiusMiles = 40),
                segmentName = "Music", page = page, keyword = "live"))
            assertEquals("Music", query["segmentName"])
            assertEquals("live", query["keyword"])
            assertEquals("40", query["radius"])
            assertEquals(page.toString(), query["page"])
        }
    }

    @Test
    fun allCategoriesOmitsSegmentButKeepsKeywordAndLocation() {
        val query = parameters(TicketmasterRequest.eventsUrl(
            "test-key", EventSearchSettings(), segmentName = "", keyword = "comedy"))
        assertFalse(query.containsKey("segmentName"))
        assertEquals("comedy", query["keyword"])
        assertTrue(query.containsKey("geoPoint"))
    }

    @Test
    fun comedyChipUsesGenreClassificationOnEveryPage() {
        val filter = TicketmasterCategories.filters.getValue("Comedy")
        for (page in listOf(0, 1)) {
            val query = parameters(TicketmasterRequest.eventsUrl(
                "test-key", EventSearchSettings(), segmentName = filter.segmentName,
                classificationName = filter.classificationName, page = page, keyword = "live"))
            assertEquals("Comedy", query["classificationName"])
            assertFalse(query.containsKey("segmentName"))
            assertEquals("live", query["keyword"])
            assertEquals(page.toString(), query["page"])
        }
    }

    @Test
    fun friendlyOtherLabelMapsToMiscellaneousAndAllHasNoRestrictions() {
        assertEquals("Miscellaneous", TicketmasterCategories.filters.getValue("Other").segmentName)
        assertEquals(CategoryFilter(), TicketmasterCategories.filters.getValue(""))
    }
}

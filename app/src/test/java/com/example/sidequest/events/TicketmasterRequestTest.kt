package com.example.sidequest.events

import com.example.sidequest.location.EventSearchSettings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.net.URLDecoder

class TicketmasterRequestTest {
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
}

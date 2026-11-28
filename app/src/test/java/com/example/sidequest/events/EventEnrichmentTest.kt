package com.example.sidequest.events

import com.example.sidequest.saved.SavedQuestMapper
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test

class EventEnrichmentTest {
    private fun event(fields: String) = TicketmasterEventParser.parse(JsonParser().parse(
        """{"_embedded":{"events":[{"id":"one","name":"Concert",$fields}]}}""").asJsonObject).single()

    @Test fun readsBookingClassificationsPerformersAndVenueInformation() {
        val result = event("""
            "url":"https://www.ticketmaster.co.uk/event/one",
            "classifications":[{"genre":{"name":"Rock"},"subGenre":{"name":"Alternative Rock"}}],
            "dates":{"status":{"code":"postponed"}},
            "info":"About the concert", "pleaseNote":"Bring ID",
            "_embedded":{"attractions":[{"name":"Artist One"},{"name":"Artist Two"}],
            "venues":[{"address":{"line1":"1 High Street"},"city":{"name":"Swansea"},
            "postalCode":"SA1 1AA","parkingDetail":"Use nearby car park",
            "generalInfo":{"childRule":"Under 16s need an adult"}}]}
        """)
        assertEquals("https://www.ticketmaster.co.uk/event/one", result.ticketUrl)
        assertEquals("Rock · Alternative Rock", result.genres)
        assertEquals("Artist One, Artist Two", result.performers)
        assertEquals("postponed", result.status)
        assertEquals("Bring ID", result.importantInfo)
        assertEquals("1 High Street, Swansea, SA1 1AA", result.venueAddress)
        assertTrue(result.venueInfo!!.contains("Under 16s"))
        assertTrue(result.venueInfo!!.contains("car park"))
    }

    @Test fun skipsIncompletePriceRangeAndCombinesStandardPricesWithoutMixingCurrency() {
        val result = event(""""priceRanges":[
            {"currency":"GBP"},
            {"type":"standard","currency":"GBP","min":25,"max":40},
            {"type":"standard","currency":"GBP","min":15,"max":60},
            {"type":"standard","currency":"USD","min":1,"max":500},
            {"type":"vip","currency":"GBP","min":200,"max":300}]
        """)
        assertTrue(result.entryCost.contains("15.00"))
        assertTrue(result.entryCost.contains("60.00"))
        assertFalse(result.entryCost.contains("500"))
        assertFalse(result.entryCost.contains("300"))
    }

    @Test fun suppressesUndefinedGenreAndRejectsNonWebBookingLinks() {
        val result = event(""""url":"javascript:alert(1)",
            "classifications":[{"genre":{"name":"Undefined"}}]""")
        assertNull(result.genres)
        assertNull(result.ticketUrl)
        assertNull(EventLinks.bookingUrl("https://user:password@example.com"))
        assertNull(EventLinks.bookingUrl("not a URL"))
        assertNull(EventLinks.bookingUrl("http://example.com"))
    }

    @Test fun savedSnapshotRetainsNewFieldsAndOlderDocumentsRemainReadable() {
        val saved = SavedQuestMapper.fromMap("one", mapOf("title" to "Concert",
            "ticketUrl" to "https://www.ticketmaster.co.uk/event/one", "genres" to "Rock",
            "importantInfo" to "Bring ID", "performers" to "Artist One"))!!
        assertEquals("Rock", saved.genres)
        assertEquals("Bring ID", saved.importantInfo)
        assertNotNull(saved.ticketUrl)
        val old = SavedQuestMapper.fromMap("old", mapOf("title" to "Old event"))!!
        assertNull(old.ticketUrl)
        assertNull(old.genres)
    }
}

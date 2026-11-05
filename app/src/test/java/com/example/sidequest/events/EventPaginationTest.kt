package com.example.sidequest.events

import com.example.sidequest.location.EventSearchSettings

import org.junit.Assert.*
import org.junit.Test

class EventPaginationTest {
    private fun event(id: String) = Event(id, "Event $id", "Date", "Venue", "Music")

    @Test
    fun appendingAPageDoesNotDuplicateAnEventOrReorderExistingCards() {
        val result = mergeEventPages(listOf(event("one"), event("two")),
            listOf(event("two"), event("three")))
        assertEquals(listOf("one", "two", "three"), result.map { it.id })
    }

    @Test
    fun loadMoreStopsAtLastPageAndDiscoveryDeepPagingLimit() {
        assertFalse(TicketmasterPreview().hasMore)
        assertTrue(TicketmasterPreview(page = 0, totalPages = 2).hasMore)
        assertFalse(TicketmasterPreview(page = 1, totalPages = 2).hasMore)
        assertFalse(TicketmasterPreview(page = 49, totalPages = 100).hasMore)
    }

    @Test
    fun changingRadiusPreservesChosenCoordinates() {
        val original = EventSearchSettings()
        val updated = original.copy(radiusMiles = 50)
        assertEquals(original.latitude, updated.latitude, 0.0)
        assertEquals(original.longitude, updated.longitude, 0.0)
        assertEquals(50, updated.radiusMiles)
    }
}

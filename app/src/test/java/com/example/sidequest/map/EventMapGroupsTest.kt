package com.example.sidequest.map

import com.example.sidequest.events.Event
import org.junit.Assert.*
import org.junit.Test

class EventMapGroupsTest {
    private fun event(id: String, latitude: Double? = 51.6, longitude: Double? = -3.9) =
        Event(id, "Event $id", "Date", "Venue", "Music",
            latitude = latitude, longitude = longitude)

    @Test
    fun sameVenueOffersAllEventsWithoutDuplicatePinsOrEvents() {
        val first = event("one")
        val second = event("two")
        val groups = groupEventsForMap(listOf(first, second, first))
        assertEquals(1, groups.size)
        assertEquals(listOf("one", "two"), groups.single().map { it.id })
    }

    @Test
    fun differentVenuesGetDifferentGroupsAndUnknownCoordinatesAreExcluded() {
        val groups = groupEventsForMap(listOf(
            event("one"), event("two", longitude = -4.0),
            event("missing", latitude = null), event("invalid", latitude = 100.0)))
        assertEquals(2, groups.size)
        assertEquals(listOf("one", "two"), groups.flatten().map { it.id })
    }
}

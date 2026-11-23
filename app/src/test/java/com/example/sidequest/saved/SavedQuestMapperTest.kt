package com.example.sidequest.saved

import org.junit.Assert.*
import org.junit.Test

class SavedQuestMapperTest {
    @Test
    fun restoresSavedEventWithoutCallingTicketmaster() {
        val event = SavedQuestMapper.fromMap("event-1", mapOf(
            "eventId" to "event-1", "title" to "Concert", "date" to "Saturday",
            "time" to "7:30 PM", "location" to "Swansea Arena", "category" to "Music",
            "entryCost" to "£20.00", "imageUrl" to "https://example.com/photo.jpg",
            "description" to "Live music", "latitude" to 51.6, "longitude" to -3.9
        ))!!
        assertEquals("event-1", event.id)
        assertEquals("Concert", event.title)
        assertEquals("Swansea Arena", event.location)
        assertEquals("7:30 PM", event.time)
        assertEquals("£20.00", event.entryCost)
        assertEquals("https://example.com/photo.jpg", event.imageUrl)
        assertEquals("Live music", event.description)
        assertTrue(event.hasCoordinates)
    }

    @Test
    fun handlesMissingOptionalFieldsAndDoesNotInventCoordinates() {
        val event = SavedQuestMapper.fromMap("event-1", mapOf("title" to "Concert"))!!
        assertEquals("event-1", event.id)
        assertEquals("Price unavailable", event.entryCost)
        assertNull(event.imageUrl)
        assertFalse(event.hasCoordinates)
    }

    @Test
    fun rejectsMalformedRecordsAndMismatchedIds() {
        assertNull(SavedQuestMapper.fromMap("event-1", mapOf("title" to 123)))
        assertNull(SavedQuestMapper.fromMap("event-1", mapOf("title" to " ")))
        assertNull(SavedQuestMapper.fromMap("event-1",
            mapOf("title" to "Concert", "eventId" to "another-event")))
    }

    @Test
    fun invalidCoordinatesAndNonHttpsImagesDoNotBreakTheList() {
        val event = SavedQuestMapper.fromMap("event-1", mapOf(
            "title" to "Concert", "latitude" to "NaN", "longitude" to 200,
            "imageUrl" to "file:///not-an-event-image"
        ))!!
        assertNull(event.latitude)
        assertNull(event.longitude)
        assertNull(event.imageUrl)
    }
}

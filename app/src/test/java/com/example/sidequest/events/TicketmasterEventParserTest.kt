package com.example.sidequest.events

import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test

class TicketmasterEventParserTest {
    @Test
    fun preservesOriginalTimestampAndTimezoneForScheduling() {
        val event = parse("""{"_embedded":{"events":[{
            "id":"scheduled", "name":"Summer concert",
            "dates":{"timezone":"Europe/London","start":{
                "dateTime":"2030-07-01T18:30:00Z",
                "localDate":"2030-07-01","localTime":"19:30:00"}}
        }]}}""").single()
        assertEquals("2030-07-01T18:30:00Z", event.startDateTime)
        assertEquals("Europe/London", event.timeZone)
        assertEquals("2030-07-01", event.localDate)
        assertEquals("19:30:00", event.localTime)
    }

    @Test
    fun oldSavedEventsRemainReadableWithoutSchedulingFields() {
        val event = com.example.sidequest.saved.SavedQuestMapper.fromMap(
            "old", mapOf("title" to "Previously saved event"))!!
        assertNull(event.startDateTime)
        assertNull(event.timeZone)
        assertNull(event.localDate)
        assertNull(event.localTime)
    }

    private fun parse(body: String) =
        TicketmasterEventParser.parse(JsonParser().parse(body).asJsonObject)

    @Test
    fun absentEmbeddedIsAnEmptySearch() {
        assertTrue(parse("""{"page":{"totalElements":0}}""").isEmpty())
    }

    @Test
    fun missingOptionalFieldsUseHonestFallbacks() {
        val event = parse("""{"_embedded":{"events":[{"id":"real-id","name":"Real Event"}]}}""").single()
        assertEquals("real-id", event.id)
        assertEquals("Price unavailable", event.entryCost)
        assertEquals("Date to be confirmed", event.date)
        assertEquals("Time to be confirmed", event.time)
        assertEquals("Venue to be confirmed", event.location)
        assertNull(event.imageUrl)
    }

    @Test
    fun mapsPhotoVenueDateCategoryAndPriceRange() {
        val event = parse("""
            {"_embedded":{"events":[{
                "id":"ticketmaster-id", "name":"Concert",
                "dates":{"start":{"localDate":"2026-12-12","localTime":"19:30:00"}},
                "classifications":[{"segment":{"name":"Music"}}],
                "_embedded":{"venues":[{"name":"Arena","city":{"name":"Swansea"}}]},
                "images":[{"ratio":"16_9","width":1024,"url":"http://example.com/photo.jpg"}],
                "priceRanges":[{"min":20,"max":40,"currency":"GBP"}],
                "info":"Event information", "pleaseNote":"Doors at seven"
            }]}}
        """.trimIndent()).single()
        assertEquals("Music", event.category)
        assertEquals("Arena, Swansea", event.location)
        assertEquals("Sat, 12 Dec 2026", event.date)
        assertEquals("7:30 pm", event.time.lowercase())
        assertEquals("https://example.com/photo.jpg", event.imageUrl)
        assertTrue(event.entryCost.contains("20.00"))
        assertTrue(event.entryCost.contains("40.00"))
        assertEquals("Event information", event.description)
        assertEquals("Doors at seven", event.importantInfo)
    }

    @Test
    fun unknownTimeIsNotShownAsMidnightAndInvalidRecordsAreSkipped() {
        val events = parse("""
            {"_embedded":{"events":[
                {"id":"one","name":"TBA Event","dates":{"start":{"timeTBA":true,"localTime":"00:00:00","dateTime":"2030-07-01T00:00:00Z"}}},
                {"name":"Missing ID"}
            ]}}
        """.trimIndent())
        assertEquals(1, events.size)
        assertEquals("Time to be confirmed", events.single().time)
        assertNull(events.single().localTime)
        assertNull(events.single().startDateTime)
    }

    @Test
    fun readsVenueCoordinatesFromTicketmasterStringValues() {
        val event = parse("""
            {"_embedded":{"events":[{"id":"one","name":"Concert",
              "_embedded":{"venues":[{"location":{"latitude":"51.6214","longitude":"-3.9436"}}]}
            }]}}
        """.trimIndent()).single()
        assertEquals(51.6214, event.latitude!!, 0.000001)
        assertEquals(-3.9436, event.longitude!!, 0.000001)
        assertTrue(event.hasCoordinates)
    }

    @Test
    fun missingCoordinatesAreNotConvertedToZero() {
        val event = parse("""{"_embedded":{"events":[{"id":"one","name":"Concert"}]}}""").single()
        assertNull(event.latitude)
        assertNull(event.longitude)
        assertFalse(event.hasCoordinates)
    }

    @Test
    fun invalidCoordinatesDoNotDiscardTheEvent() {
        for ((latitude, longitude) in listOf("not-a-number" to "-3.9",
                "91" to "-3.9", "51.6" to "181", "NaN" to "Infinity")) {
            val event = parse("""
                {"_embedded":{"events":[{"id":"one","name":"Concert",
                  "_embedded":{"venues":[{"location":{"latitude":"$latitude","longitude":"$longitude"}}]}
                }]}}
            """.trimIndent()).single()
            assertEquals("Concert", event.title)
            assertFalse(event.hasCoordinates)
        }
    }
}

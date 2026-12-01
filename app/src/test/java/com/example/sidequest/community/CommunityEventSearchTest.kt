package com.example.sidequest.community

import com.example.sidequest.events.Event
import com.example.sidequest.events.EventDateRange
import com.example.sidequest.location.EventSearchSettings
import com.example.sidequest.notifications.ReminderTiming
import org.junit.Assert.*
import org.junit.Test

class CommunityEventSearchTest {
    private val now = ReminderTiming.startMillis("2030-07-01T00:00:00Z")!!
    private val event = Event("community_one", "Summer concert", "Date", "Local Hall", "Music",
        description = "Live jazz and food", latitude = 51.6214, longitude = -3.9436,
        startDateTime = "2030-07-01T18:00:00Z", source = "community", communityQuestId = "one")
    private fun matches(value: Event = event, category: String = "", query: String = "",
        dates: EventDateRange? = null) = CommunityEventSearch.matches(value,
            EventSearchSettings(), category, query, dates, now)

    @Test fun appliesChosenAreaAndSkipsPastEvents() {
        assertTrue(matches())
        assertFalse(matches(event.copy(latitude = 51.5074, longitude = -0.1278)))
        assertFalse(matches(event.copy(startDateTime = "2030-06-30T18:00:00Z")))
        assertFalse(matches(event.copy(latitude = null)))
    }
    @Test fun searchesWordsAcrossTitleDescriptionAndVenueWithoutCaseSensitivity() {
        assertTrue(matches(query = "SUMMER jazz Hall"))
        assertFalse(matches(query = "summer football"))
        assertTrue(matches(query = "   "))
    }
    @Test fun mapsComedyToArtsAndCommunitySpecificCategoriesToOther() {
        assertTrue(matches(category = "Music"))
        assertFalse(matches(category = "Sports"))
        assertTrue(matches(event.copy(category = "Comedy"), category = "Comedy"))
        assertTrue(matches(event.copy(category = "Comedy"), category = "Arts & Theatre"))
        for (category in listOf("Outdoors", "Food & Drink", "Community", "Other")) {
            assertTrue(matches(event.copy(category = category), category = "Other"))
        }
    }
    @Test fun includesTheLastUkDayAndClearingDatesRemovesUpperLimit() {
        val selectedDay = ReminderTiming.startMillis("2030-07-01T00:00:00Z")!!
        val range = EventDateRange(selectedDay, selectedDay)
        assertTrue(matches(dates = range))
        assertTrue(matches(event.copy(startDateTime = "2030-07-01T22:59:59Z"), dates = range))
        assertFalse(matches(event.copy(startDateTime = "2030-07-01T23:00:00Z"), dates = range))
        assertTrue(matches(event.copy(startDateTime = "2030-07-03T18:00:00Z")))
    }
}

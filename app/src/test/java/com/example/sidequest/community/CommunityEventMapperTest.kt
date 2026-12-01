package com.example.sidequest.community

import com.example.sidequest.events.Event
import com.example.sidequest.events.mergeEventPages
import com.example.sidequest.saved.SavedQuestMapper
import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test

class CommunityEventMapperTest {
    private val data = mapOf<String, Any?>(
        "title" to "Community concert", "status" to "approved", "category" to "Music",
        "startAt" to Timestamp(1_909_159_200, 0), "pricePence" to 1234L,
        "latitude" to 51.62, "longitude" to -3.94, "venueName" to "Local Hall",
        "venueAddress" to "1 High Street, Swansea", "description" to "Live music in the hall.",
        "bookingUrl" to "https://example.com/tickets", "xpEligible" to false)

    @Test fun convertsApprovedQuestToNormalEventAndPreservesOriginalTiming() {
        val event = CommunityEventMapper.fromMap("quest-id", data)!!
        assertEquals("community_quest-id", event.id)
        assertEquals("community", event.source)
        assertEquals("quest-id", event.communityQuestId)
        assertEquals("2030-07-01T18:00:00Z", event.startDateTime)
        assertEquals("19:00:00", event.localTime)
        assertEquals("7:00 pm", event.time.lowercase())
        assertEquals("Music", event.category)
        assertTrue(event.entryCost.contains("12.34"))
        assertEquals("https://example.com/tickets", event.ticketUrl)
        assertTrue(event.hasCoordinates)
        // Older approved quests with xpEligible=false still map under the new global policy.
    }

    @Test fun neverPublishesPendingDeclinedOrMalformedQuests() {
        for (status in listOf("pending", "rejected", "cancelled")) {
            assertNull(CommunityEventMapper.fromMap("quest", data + ("status" to status)))
        }
        assertNull(CommunityEventMapper.fromMap("quest", data + ("latitude" to Double.NaN)))
        assertNull(CommunityEventMapper.fromMap("quest", data + ("longitude" to 181.0)))
        assertNull(CommunityEventMapper.fromMap("quest", data + ("startAt" to null)))
        assertNull(CommunityEventMapper.fromMap("quest", data + ("pricePence" to -1L)))
        assertNull(CommunityEventMapper.fromMap("quest", data + ("pricePence" to Double.NaN)))
        assertNull(CommunityEventMapper.fromMap("quest", data + ("pricePence" to 12.34)))
    }

    @Test fun freeEntryAndOptionalEndTimeAreHandled() {
        val event = CommunityEventMapper.fromMap("quest", data + mapOf(
            "pricePence" to 0L, "bookingUrl" to null, "endAt" to Timestamp(1_909_166_400, 0)))!!
        assertEquals("Free entry", event.entryCost)
        assertNull(event.ticketUrl)
        assertTrue(event.time.contains("9:00"))
    }

    @Test fun distinctIdsKeepBothSourcesAndAvoidDuplicateCommunityRowsAcrossPages() {
        val community = CommunityEventMapper.fromMap("same-id", data)!!
        val api = Event("same-id", "API event", "Date", "Venue", "Music")
        val mixed = mergeEventPages(listOf(api), listOf(community, community))
        assertEquals(2, mixed.size)
        assertEquals(2, mergeEventPages(mixed, listOf(community)).size)
    }

    @Test fun savedSnapshotsKeepSourceForLaterScheduleAndAttendanceActions() {
        val saved = SavedQuestMapper.fromMap("community_quest", mapOf("eventId" to "community_quest",
            "title" to "Local event", "source" to "community", "communityQuestId" to "quest"))!!
        assertEquals("community", saved.source)
        assertEquals("quest", saved.communityQuestId)
        val api = SavedQuestMapper.fromMap("api-id", mapOf("title" to "API event"))!!
        assertEquals("ticketmaster", api.source)
        assertNull(api.communityQuestId)
    }
}

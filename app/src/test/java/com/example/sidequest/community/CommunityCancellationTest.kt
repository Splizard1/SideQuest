package com.example.sidequest.community

import com.example.sidequest.events.Event
import com.example.sidequest.saved.SavedQuestMapper
import org.junit.Assert.*
import org.junit.Test

class CommunityCancellationTest {
    @Test fun onlyPendingAndApprovedQuestsCanBeCancelled() {
        assertTrue(CommunityCancellation.canCancel("pending"))
        assertTrue(CommunityCancellation.canCancel("approved"))
        listOf("rejected", "cancelled", "", "unknown").forEach {
            assertFalse(CommunityCancellation.canCancel(it))
        }
    }

    @Test fun reasonUsesTrimmedLengthAndEnforcesBothBoundaries() {
        assertFalse(CommunityCancellation.validReason("  ab  "))
        assertTrue(CommunityCancellation.validReason("  abc  "))
        assertTrue(CommunityCancellation.validReason("x".repeat(500)))
        assertFalse(CommunityCancellation.validReason("x".repeat(501)))
    }

    @Test fun canonicalCancellationOverridesOldSnapshotWithoutLosingEventIdentity() {
        val snapshot = Event("community_id", "Concert", "Tomorrow", "Hall", "Music",
            source = "community", communityQuestId = "id")
        val resolved = CommunityCancellation.applyTo(snapshot, "cancelled", "Venue closed")
        assertEquals("cancelled", resolved.status)
        assertEquals("Venue closed", resolved.cancellationReason)
        assertEquals(snapshot.id, resolved.id)
        assertEquals(snapshot.communityQuestId, resolved.communityQuestId)
        assertEquals(snapshot.title, resolved.title)
        assertNull(snapshot.status)
        assertSame(snapshot, CommunityCancellation.applyTo(snapshot, null, null))
        assertSame(snapshot, CommunityCancellation.applyTo(snapshot, "approved", null))
        assertTrue(CommunityCancellation.isCancelled("canceled"))
    }

    @Test fun cancellationReasonSurvivesSavedSnapshotMapping() {
        val event = SavedQuestMapper.fromMap("community_id", mapOf("title" to "Concert",
            "status" to "cancelled", "cancellationReason" to "Venue closed",
            "source" to "community", "communityQuestId" to "id"))!!
        assertEquals("Venue closed", event.cancellationReason)
        assertTrue(CommunityCancellation.isCancelled(event.status))
    }
}

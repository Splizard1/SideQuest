package com.example.sidequest.community

import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test

class SubmissionMapperTest {
    @Test fun retainsDecisionAndCreatorDetailsForBothScreens() {
        val item = SubmissionMapper.fromMap("quest", mapOf(
            "title" to "Community walk", "startAt" to Timestamp(1_900_000_000, 0),
            "creatorId" to "creator", "creatorName" to "Walker", "status" to "rejected",
            "rejectionReason" to "Please clarify the route", "latitude" to 51.62, "longitude" to -3.94,
            "bookingUrl" to "https://example.com/tickets"))!!
        assertEquals("rejected", item.status)
        assertEquals("Please clarify the route", item.rejectionReason)
        assertEquals("creator", item.creatorId)
        assertEquals("Walker", item.creatorName)
        assertEquals("https://example.com/tickets", item.bookingUrl)
        assertEquals(51.62, item.latitude!!, 0.00001)
    }
    @Test fun rejectsUnsafeLinksAndCoordinatesWithoutInventingReviewReasons() {
        val item = SubmissionMapper.fromMap("quest", mapOf("title" to "Community walk",
            "startAt" to Timestamp(1_900_000_000, 0), "latitude" to Double.NaN,
            "longitude" to 181.0, "bookingUrl" to "javascript:alert(1)"))!!
        assertNull(item.latitude)
        assertNull(item.longitude)
        assertNull(item.bookingUrl)
        assertNull(item.rejectionReason)
        assertEquals("pending", item.status)
    }
    @Test fun malformedSubmissionIsNotShownAsAReviewableQuest() {
        assertNull(SubmissionMapper.fromMap("quest", emptyMap()))
        assertNull(SubmissionMapper.fromMap("quest", mapOf("title" to "Community walk")))
    }
}

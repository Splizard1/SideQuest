package com.example.sidequest.attendance

import com.example.sidequest.events.Event
import com.example.sidequest.notifications.ReminderTiming
import org.junit.Assert.*
import org.junit.Test

class AttendancePolicyTest {
    private val event = Event("id", "Concert", "1 July", "Venue", "Music",
        latitude = 51.62, longitude = -3.94, startDateTime = "2030-07-01T18:00:00Z")
    private val start = ReminderTiming.startMillis(event.startDateTime)!!

    @Test fun timeWindowIncludesBothEdgesAndRejectsOutside() {
        val opens = start - 30 * 60_000L
        val closes = start + 3 * ReminderTiming.HOUR
        assertNull(AttendancePolicy.eligibility(event, opens))
        assertNull(AttendancePolicy.eligibility(event, closes))
        assertEquals(AttendancePolicy.Failure.TOO_EARLY, AttendancePolicy.eligibility(event, opens - 1))
        assertEquals(AttendancePolicy.Failure.TOO_LATE, AttendancePolicy.eligibility(event, closes + 1))
    }

    @Test fun unavailableEventsCannotBeCheckedIn() {
        assertEquals(AttendancePolicy.Failure.NO_DETAILS,
            AttendancePolicy.eligibility(event.copy(startDateTime = null), start))
        assertEquals(AttendancePolicy.Failure.NO_DETAILS,
            AttendancePolicy.eligibility(event.copy(latitude = null), start))
        for (status in listOf("canceled", "cancelled", "postponed")) {
            assertEquals(AttendancePolicy.Failure.CANCELLED,
                AttendancePolicy.eligibility(event.copy(status = status), start))
        }
    }

    @Test fun boundaryAccountsForAccuracyRatherThanTreatingFixAsExact() {
        assertNull(AttendancePolicy.locationFailure(250.0, 50.0, 1_000))
        assertEquals(AttendancePolicy.Failure.TOO_FAR,
            AttendancePolicy.locationFailure(251.0, 50.0, 1_000))
        assertEquals(AttendancePolicy.Failure.INACCURATE,
            AttendancePolicy.locationFailure(10.0, 101.0, 1_000))
        assertEquals(AttendancePolicy.Failure.INACCURATE,
            AttendancePolicy.locationFailure(10.0, Double.NaN, 1_000))
        assertEquals(AttendancePolicy.Failure.TOO_FAR,
            AttendancePolicy.locationFailure(Double.NaN, 20.0, 1_000))
    }

    @Test fun oldAndFutureFixesAreRejected() {
        assertNull(AttendancePolicy.locationFailure(100.0, 20.0, 60_000))
        assertEquals(AttendancePolicy.Failure.STALE,
            AttendancePolicy.locationFailure(100.0, 20.0, 60_001))
        assertEquals(AttendancePolicy.Failure.STALE,
            AttendancePolicy.locationFailure(100.0, 20.0, -1))
    }

    @Test fun calculatesDistanceFromCoordinatesAndRejectsInvalidCoordinates() {
        assertEquals(0.0, AttendancePolicy.distanceMetres(51.62, -3.94, 51.62, -3.94), 0.001)
        assertEquals(111.2, AttendancePolicy.distanceMetres(51.62, -3.94, 51.621, -3.94), 0.5)
        assertTrue(AttendancePolicy.distanceMetres(91.0, 0.0, 51.62, -3.94).isNaN())
    }
}

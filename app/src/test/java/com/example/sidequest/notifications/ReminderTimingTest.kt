package com.example.sidequest.notifications

import org.junit.Assert.*
import org.junit.Test

class ReminderTimingTest {
    @Test fun selectedLeadTimeChangesTrigger() {
        val start = 200_000_000L
        val now = 1_000_000L
        for (minutes in listOf(15, 30, 60, 120, 1440)) {
            assertEquals(start - minutes * 60_000L,
                ReminderTiming.triggerMillis(start, now, minutes * 60_000L))
        }
    }
    @Test fun movingReminderWindowEarlierDoesNotProducePastAlarm() {
        assertEquals(1_005_000L, ReminderTiming.triggerMillis(
            2_000_000L, 1_000_000L, 24 * ReminderTiming.HOUR))
    }
    @Test fun parsesUtcAndSummerOffsetAsTheSameInstant() {
        assertEquals(1909159200000L, ReminderTiming.startMillis("2030-07-01T18:00:00Z"))
        assertEquals(ReminderTiming.startMillis("2030-07-01T18:00:00Z"),
            ReminderTiming.startMillis("2030-07-01T19:00:00+01:00"))
    }
    @Test fun rejectsUnknownAndInvalidTimes() {
        for (value in listOf(null, "", "Time to be confirmed", "2030-02-30T18:00:00Z")) {
            assertNull(ReminderTiming.startMillis(value))
        }
    }
    @Test fun targetsOneHourBeforeStart() {
        assertEquals(6_400_000L, ReminderTiming.triggerMillis(10_000_000L, 1_000_000L))
    }
    @Test fun lateAddedEventGetsShortDelayButPastEventsAreSkipped() {
        assertEquals(1_005_000L, ReminderTiming.triggerMillis(2_000_000L, 1_000_000L))
        assertNull(ReminderTiming.triggerMillis(999_000L, 1_000_000L))
        assertNull(ReminderTiming.triggerMillis(1_004_000L, 1_000_000L))
    }
}

package com.example.sidequest.notifications

import org.junit.Assert.*
import org.junit.Test

class EventReminderPolicyTest {
    @Test fun defaultEventsFollowProfileWhileOverridesKeepTheirOwnTiming() {
        assertEquals(60, EventReminderPolicy.effectiveMinutes(true, 60, EventReminderPolicy.DEFAULT))
        assertEquals(30, EventReminderPolicy.effectiveMinutes(true, 30, EventReminderPolicy.DEFAULT))
        assertEquals(15, EventReminderPolicy.effectiveMinutes(true, 60, 15))
        assertEquals(15, EventReminderPolicy.effectiveMinutes(true, 30, 15))
        assertEquals(1440, EventReminderPolicy.effectiveMinutes(true, 30, 1440))
    }

    @Test fun noReminderAndGlobalSwitchSuppressEveryLeadTime() {
        assertNull(EventReminderPolicy.effectiveMinutes(true, 60, EventReminderPolicy.OFF))
        EventReminderPolicy.choices.forEach { choice ->
            assertNull(EventReminderPolicy.effectiveMinutes(false, 60, choice))
        }
    }

    @Test fun unknownStoredChoiceFallsBackToProfile() {
        assertEquals(30, EventReminderPolicy.effectiveMinutes(true, 30, 999))
        assertEquals(30, EventReminderPolicy.effectiveMinutes(true, 30, -10))
    }

    @Test fun eachEventLeadProducesItsOwnAlarmTimeAndPastEventsStaySuppressed() {
        val now = 1_900_000_000_000L
        val start = now + 3 * ReminderTiming.HOUR
        val shortLead = EventReminderPolicy.effectiveMinutes(true, 60, 15)!!
        val longLead = EventReminderPolicy.effectiveMinutes(true, 60, 120)!!
        assertEquals(start - 15 * 60_000, ReminderTiming.triggerMillis(start, now, shortLead * 60_000L))
        assertEquals(start - 120 * 60_000, ReminderTiming.triggerMillis(start, now, longLead * 60_000L))
        assertEquals(now + 5_000, ReminderTiming.triggerMillis(now + 10 * 60_000, now, shortLead * 60_000L))
        assertNull(ReminderTiming.triggerMillis(now - 1, now, longLead * 60_000L))
    }
}

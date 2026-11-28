package com.example.sidequest.schedule

import com.example.sidequest.events.Event
import org.junit.Assert.assertEquals
import org.junit.Test

class ScheduleGroupsTest {
    private fun event(id: String, day: String?, time: String? = null) = Event(
        id = id, title = id, date = "Display date is not used for sorting",
        location = "Venue", category = "Music", localDate = day, localTime = time)

    @Test
    fun groupsByDayAndOrdersTimesWithUnknownDatesLast() {
        val groups = groupSchedule(listOf(
            event("unknown", null), event("late", "2030-07-02", "20:00:00"),
            event("first", "2030-07-01", "19:00:00"),
            event("time-tba", "2030-07-02"), event("early", "2030-07-02", "10:00:00")))
        assertEquals(listOf("2030-07-01", "2030-07-02", null), groups.keys.toList())
        assertEquals(listOf("early", "late", "time-tba"), groups["2030-07-02"]!!.map { it.id })
    }

    @Test
    fun invalidAndLegacyDatesRemainVisibleUnderUnknownDay() {
        val groups = groupSchedule(listOf(event("invalid", "2030-02-30"),
            event("legacy", null), event("malformed", "1 July")))
        assertEquals(listOf<String?>(null), groups.keys.toList())
        assertEquals(3, groups[null]!!.size)
    }

    @Test
    fun emptyScheduleHasNoHeadings() {
        assertEquals(emptyMap<String?, List<Event>>(), groupSchedule(emptyList()))
    }
}

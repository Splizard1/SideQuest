package com.example.sidequest.events

import java.util.Calendar
import java.util.TimeZone


data class EventDateRange(val firstDay: Long, val lastDay: Long) {
    init { require(firstDay <= lastDay) }

    // Searches currently cover UK. Convert each selected day to UK midnight so BST
    // does not exclude events near the beginning or end of a selected day.
    fun startMillis(): Long = ukMidnight(firstDay).timeInMillis
    fun endMillis(): Long = ukMidnight(lastDay).apply {
        add(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.SECOND, -1)
    }.timeInMillis

    private fun ukMidnight(day: Long): Calendar {
        val selected = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = day }
        return Calendar.getInstance(TimeZone.getTimeZone("Europe/London")).apply {
            clear()
            set(selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH))
        }
    }
}

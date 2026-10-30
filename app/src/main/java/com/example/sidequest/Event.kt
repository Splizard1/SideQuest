package com.example.sidequest

data class Event(
    val id: Int,
    val title: String,
    val date: String,
    val location: String,
    val category: String,
    val imageResId: Int,
    val time: String = "Time to be confirmed",
    val entryCost: String = "Entry cost to be confirmed",
    val startsAt: Long = 0L,
    val endsAt: Long = 0L
)

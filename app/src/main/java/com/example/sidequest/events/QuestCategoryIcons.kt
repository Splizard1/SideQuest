package com.example.sidequest.events

import com.example.sidequest.R

/** Small category symbols below photographs, never covering event images. */
object QuestCategoryIcons {
    fun drawable(category: String): Int = when (category) {
        "Music" -> R.drawable.ic_music
        "Comedy" -> R.drawable.ic_comedy
        "Arts & Theatre" -> R.drawable.ic_arts
        "Sports" -> R.drawable.ic_sports
        else -> R.drawable.ic_compass
    }
}

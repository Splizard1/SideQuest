package com.example.sidequest.location

import android.content.Context
import androidx.core.content.edit

/** Explore and Map share the same chosen search area, including after an app restart. */
object EventSearchPreferences {
    fun read(context: Context): EventSearchSettings {
        val prefs = context.getSharedPreferences("event_search", Context.MODE_PRIVATE)
        return try {
            EventSearchSettings(
                prefs.getString("name", "Swansea") ?: "Swansea",
                prefs.getString("latitude", "51.6214")!!.toDouble(),
                prefs.getString("longitude", "-3.9436")!!.toDouble(),
                prefs.getInt("radius", 25)
            )
        } catch (_: IllegalArgumentException) { EventSearchSettings() }
    }

    fun write(context: Context, settings: EventSearchSettings) {
        context.getSharedPreferences("event_search", Context.MODE_PRIVATE).edit {
            putString("name", settings.locationName)
                .putString("latitude", settings.latitude.toString())
                .putString("longitude", settings.longitude.toString())
                .putInt("radius", settings.radiusMiles)
        }
    }
}

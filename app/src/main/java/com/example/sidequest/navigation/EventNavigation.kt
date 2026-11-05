package com.example.sidequest.navigation

import com.example.sidequest.details.EventDetailsActivity
import com.example.sidequest.events.Event

import android.content.Context
import android.content.Intent

/** Keep Explore and Map passing the same real event fields to Quest Details. */
fun eventDetailsIntent(context: Context, event: Event) =
    Intent(context, EventDetailsActivity::class.java).apply {
        putExtra("event_id", event.id)
        putExtra("event_title", event.title)
        putExtra("event_date", event.date)
        putExtra("event_location", event.location)
        putExtra("event_category", event.category)
        putExtra("event_image_url", event.imageUrl)
        putExtra("event_time", event.time)
        putExtra("event_cost", event.entryCost)
        putExtra("event_description", event.description)
    }

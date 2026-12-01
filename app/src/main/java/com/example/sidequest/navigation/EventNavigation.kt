package com.example.sidequest.navigation

import com.example.sidequest.details.EventDetailsActivity
import com.example.sidequest.events.Event

import android.content.Context
import android.content.Intent

fun eventDetailsIntent(context: Context, event: Event) =
    Intent(context, EventDetailsActivity::class.java).apply {
        putExtra("event_id", event.id)
        putExtra("event_source", event.source)
        putExtra("community_quest_id", event.communityQuestId)
        putExtra("event_cancellation_reason", event.cancellationReason)
        putExtra("event_title", event.title)
        putExtra("event_date", event.date)
        putExtra("event_location", event.location)
        putExtra("event_category", event.category)
        putExtra("event_image_url", event.imageUrl)
        putExtra("event_time", event.time)
        putExtra("event_cost", event.entryCost)
        putExtra("event_description", event.description)
        putExtra("event_ticketUrl", event.ticketUrl)
        putExtra("event_genres", event.genres)
        putExtra("event_performers", event.performers)
        putExtra("event_status", event.status)
        putExtra("event_importantInfo", event.importantInfo)
        putExtra("event_venueAddress", event.venueAddress)
        putExtra("event_venueInfo", event.venueInfo)
        putExtra("event_start_datetime", event.startDateTime)
        putExtra("event_timezone", event.timeZone)
        putExtra("event_local_date", event.localDate)
        putExtra("event_local_time", event.localTime)
        event.latitude?.let { putExtra("event_latitude", it) }
        event.longitude?.let { putExtra("event_longitude", it) }
    }

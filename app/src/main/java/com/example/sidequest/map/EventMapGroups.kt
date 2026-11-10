package com.example.sidequest.map

import com.example.sidequest.events.Event

/** One pin per coordinate pair, so events sharing a venue do not hide one another. */
internal fun groupEventsForMap(events: List<Event>): List<List<Event>> =
    events.filter { it.hasCoordinates }
        .distinctBy { it.id }
        .groupBy { it.latitude to it.longitude }
        .values.toList()

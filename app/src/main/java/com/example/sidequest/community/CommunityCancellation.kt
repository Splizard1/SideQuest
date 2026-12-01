package com.example.sidequest.community

import com.example.sidequest.events.Event

object CommunityCancellation {
    fun canCancel(status: String) = status == "pending" || status == "approved"
    fun validReason(reason: String) = reason.trim().length in 3..500
    fun isCancelled(status: String?) = status == "cancelled" || status == "canceled"
    fun applyTo(event: Event, status: String?, reason: String?): Event =
        if (isCancelled(status)) event.copy(status = "cancelled", cancellationReason = reason)
        else event
}

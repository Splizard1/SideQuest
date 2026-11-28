package com.example.sidequest.events

import java.net.URI

object EventLinks {
    /** Only web URLs can be opened by the booking action, including for stored snapshots. */
    fun bookingUrl(value: String?): String? = try {
        val uri = value?.trim()?.let { URI(it) }
        uri?.takeIf { it.scheme.equals("https", true) && !it.host.isNullOrBlank() && it.userInfo == null }
            ?.toASCIIString()
    } catch (_: Exception) { null }
}

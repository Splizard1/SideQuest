package com.example.sidequest.attendance

import com.example.sidequest.events.Event
import com.example.sidequest.notifications.ReminderTiming
import kotlin.math.*

/** Attentance rules. To be refined*/
object AttendancePolicy {
    const val RADIUS_METRES = 300.0
    const val MAX_ACCURACY_METRES = 100.0
    const val MAX_AGE_MILLIS = 60_000L
    enum class Failure { NO_DETAILS, CANCELLED, TOO_EARLY, TOO_LATE, INACCURATE, STALE, TOO_FAR }

    fun eligibility(event: Event, now: Long): Failure? {
        val start = ReminderTiming.startMillis(event.startDateTime)
        if (!event.hasCoordinates || start == null) return Failure.NO_DETAILS
        if (event.status in listOf("canceled", "cancelled", "postponed")) return Failure.CANCELLED
        return when {
            now < start - 30 * 60_000L -> Failure.TOO_EARLY
            now > start + 3 * ReminderTiming.HOUR -> Failure.TOO_LATE
            else -> null
        }
    }

    fun locationFailure(distance: Double, accuracy: Double, ageMillis: Long): Failure? = when {
        !accuracy.isFinite() || accuracy < 0 || accuracy > MAX_ACCURACY_METRES -> Failure.INACCURATE
        ageMillis < 0 || ageMillis > MAX_AGE_MILLIS -> Failure.STALE
        !distance.isFinite() || distance < 0 || distance + accuracy > RADIUS_METRES -> Failure.TOO_FAR
        else -> null
    }

    fun distanceMetres(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        if (!lat1.isFinite() || !lon1.isFinite() || !lat2.isFinite() || !lon2.isFinite() ||
            lat1 !in -90.0..90.0 || lat2 !in -90.0..90.0 ||
            lon1 !in -180.0..180.0 || lon2 !in -180.0..180.0) return Double.NaN
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) *
            cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 6_371_000 * 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }
}

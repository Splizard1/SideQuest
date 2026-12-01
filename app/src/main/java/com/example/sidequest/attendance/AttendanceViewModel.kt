package com.example.sidequest.attendance

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.location.Location
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.sidequest.R
import com.example.sidequest.events.Event
import com.example.sidequest.saved.SavedQuestMapper
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source

data class AttendanceState(val busy: Boolean = false, val checkedIn: Boolean? = null,
    val message: Int = R.string.attendance_help,
    val reward: com.example.sidequest.progress.CheckInReward? = null)

/** A one-shot location check followed by an online, Firestore transaction. */
class AttendanceViewModel(application: Application) : AndroidViewModel(application) {
    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseFirestore.getInstance()
    private val mutableState = MutableLiveData(AttendanceState())
    val state: LiveData<AttendanceState> = mutableState
    private var event: Event? = null
    private var uid: String? = null
    private var scheduled: Boolean? = null
    private var generation = 0
    private val handler = Handler(Looper.getMainLooper())
    private var token: CancellationTokenSource? = null

    fun bind(selected: Event) {
        if (event?.id == selected.id && uid == auth.currentUser?.uid) {
            event = selected
            updateAvailability()
            return
        }
        event = selected
        uid = auth.currentUser?.uid
        refresh()
    }
    fun setScheduled(value: Boolean?) {
        val changed = scheduled != value
        scheduled = value
        if (changed) updateAvailability()
    }
    private fun updateAvailability() {
        val previous = state.value ?: return
        if (previous.busy || previous.checkedIn != false) return
        val selected = event ?: return
        val text = when (scheduled) {
            null -> R.string.attendance_schedule_loading
            false -> R.string.attendance_schedule_first
            true -> AttendancePolicy.eligibility(selected, System.currentTimeMillis())?.let { message(it) }
                ?: R.string.attendance_ready
        }
        mutableState.value = previous.copy(message = text)
    }
    fun consumeReward() {
        mutableState.value = mutableState.value?.copy(reward = null)
    }
    private fun current(version: Int, user: String) = generation == version && auth.currentUser?.uid == user
    private fun reference(user: String, id: String) = database.collection("users").document(user)
        .collection("attendance").document(id)

    fun refresh() {
        val selected = event ?: return
        val user = uid ?: return fail(R.string.attendance_sign_in)
        if (selected.id.isBlank() || "/" in selected.id) return fail(R.string.attendance_no_details)
        val version = ++generation
        mutableState.value = AttendanceState(busy = true, message = R.string.attendance_checking)
        reference(user, selected.id).get(Source.SERVER).addOnCompleteListener { task ->
            if (!current(version, user)) return@addOnCompleteListener
            mutableState.value = if (task.isSuccessful) AttendanceState(checkedIn = task.result.exists(),
                message = if (task.result.exists()) R.string.attendance_recorded else R.string.attendance_help)
            else AttendanceState(message = error(task.exception))
            if (task.isSuccessful) updateAvailability()
        }
    }

    fun permissionDenied() { fail(R.string.attendance_permission) }
    fun validateAttempt(): Boolean {
        if (state.value?.busy == true || state.value?.checkedIn == true) return false
        val selected = event ?: return false
        if (uid == null || auth.currentUser?.uid != uid) { fail(R.string.attendance_sign_in); return false }
        if (state.value?.checkedIn == null) { refresh(); return false }
        if (scheduled != true) {
            fail(if (scheduled == null) R.string.attendance_schedule_loading else R.string.attendance_schedule_first)
            return false
        }
        val failure = AttendancePolicy.eligibility(selected, System.currentTimeMillis())
        if (failure != null) { fail(message(failure)); return false }
        return true
    }

    fun checkIn() {
        if (!validateAttempt()) return
        val selected = event ?: return
        val user = uid ?: return
        if (ContextCompat.checkSelfPermission(getApplication(), Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) return permissionDenied()
        val cancellation = CancellationTokenSource()
        token = cancellation
        val version = ++generation
        mutableState.value = AttendanceState(busy = true, checkedIn = false, message = R.string.attendance_locating)
        val timeout = Runnable {
            if (current(version, user) && token === cancellation) {
                token = null
                cancellation.cancel()
                fail(R.string.attendance_location_unavailable)
            }
        }
        handler.postDelayed(timeout, 25_000)
        try {
            val request = CurrentLocationRequest.Builder().setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setMaxUpdateAgeMillis(0).setDurationMillis(20_000).build()
            LocationServices.getFusedLocationProviderClient(getApplication<Application>())
                .getCurrentLocation(request, cancellation.token).addOnCompleteListener { task ->
                    handler.removeCallbacks(timeout)
                    if (!current(version, user) || token !== cancellation) return@addOnCompleteListener
                    token = null
                    val fix = if (task.isSuccessful) task.result else null
                    if (fix == null) fail(R.string.attendance_location_unavailable)
                    else record(user, selected.id, fix, version)
                }
        } catch (_: SecurityException) {
            handler.removeCallbacks(timeout)
            token = null
            cancellation.cancel()
            permissionDenied()
        }
    }

    private class CheckFailure(val resource: Int) : RuntimeException()
    private fun record(user: String, id: String, fix: Location, version: Int) {
        mutableState.value = AttendanceState(busy = true, checkedIn = false, message = R.string.attendance_recording)
        database.runTransaction { transaction ->
            val attendance = reference(user, id)
            val previous = transaction.get(attendance)
            // A retry or a second device cannot create another record for the same event.
            if (previous.exists()) return@runTransaction false
            if (auth.currentUser?.uid != user) throw CheckFailure(R.string.attendance_sign_in)
            val planned = transaction.get(database.collection("users").document(user)
                .collection("scheduledQuests").document(id))
            val scheduledEvent = planned.data?.let { SavedQuestMapper.fromMap(id, it) }
                ?: throw CheckFailure(R.string.attendance_schedule_first)
            // For a community quest, use its current approved record rather than trusting
            // an old saved snapshot.
            val actual = if (scheduledEvent.source == "community") {
                val communityId = scheduledEvent.communityQuestId
                    ?.takeIf { it.isNotBlank() && "/" !in it }
                    ?: throw CheckFailure(R.string.attendance_no_details)
                val community = transaction.get(database.collection("communityQuests").document(communityId))
                community.data?.let { com.example.sidequest.community.CommunityEventMapper.fromMap(communityId, it) }
                    ?: throw CheckFailure(R.string.community_not_approved)
            } else scheduledEvent
            AttendancePolicy.eligibility(actual, System.currentTimeMillis())?.let { throw CheckFailure(message(it)) }
            val distance = AttendancePolicy.distanceMetres(fix.latitude, fix.longitude,
                actual.latitude!!, actual.longitude!!)
            val age = (SystemClock.elapsedRealtimeNanos() - fix.elapsedRealtimeNanos) / 1_000_000
            val accuracy = if (fix.hasAccuracy()) fix.accuracy.toDouble() else Double.NaN
            AttendancePolicy.locationFailure(distance, accuracy, age)?.let { throw CheckFailure(message(it)) }
            // Store distance/accuracy evidence, not the person's precise coordinates.
            transaction.set(attendance, mapOf(
                "eventId" to id, "title" to actual.title, "category" to actual.category,
                "startDateTime" to actual.startDateTime, "checkedInAt" to FieldValue.serverTimestamp(),
                "distanceMetres" to distance, "accuracyMetres" to accuracy,
                "method" to "device_location_and_time"))
            true
        }.addOnCompleteListener { task ->
            if (!current(version, user)) return@addOnCompleteListener
            if (task.isSuccessful) {
                mutableState.value = AttendanceState(checkedIn = true, message = R.string.attendance_recorded)
                // Only a newly created record gets a celebration. Existing records never replay it.
                if (task.result == true) loadReward(user, id, version)
            } else fail(error(task.exception))
        }
    }

    private fun loadReward(user: String, id: String, version: Int) {
        var finished = false
        fun publish(reward: com.example.sidequest.progress.CheckInReward) {
            if (finished || !current(version, user)) return
            finished = true
            mutableState.value = mutableState.value?.copy(reward = reward)
        }
        // The attendance is already committed.
        val timeout = Runnable { publish(com.example.sidequest.progress.CheckInReward()) }
        handler.postDelayed(timeout, 8_000)
        database.collection("users").document(user).collection("attendance").get(Source.SERVER)
            .addOnCompleteListener { task ->
                handler.removeCallbacks(timeout)
                val valid = if (task.isSuccessful) task.result.documents.filter { doc ->
                    doc.id == doc.get("eventId") && !(doc.get("title") as? String).isNullOrBlank() &&
                        doc.get("checkedInAt") is com.google.firebase.Timestamp &&
                        doc.get("method") == "device_location_and_time"
                }.sortedWith(compareBy<com.google.firebase.firestore.DocumentSnapshot> {
                    it.getTimestamp("checkedInAt")
                }.thenBy { it.id }) else emptyList()
                // Ignore later check-ins made concurrently on another device.
                val index = valid.indexOfFirst { it.id == id }
                val records = valid.take(if (index >= 0) index + 1 else 0).map { doc ->
                    com.example.sidequest.progress.AttendedEvent(doc.id, (doc.get("category") as? String).orEmpty())
                }
                publish(com.example.sidequest.progress.CheckInReward.calculate(id, records, created = true)
                    ?: com.example.sidequest.progress.CheckInReward())
            }
    }

    private fun fail(resource: Int) {
        mutableState.value = AttendanceState(checkedIn = state.value?.checkedIn, message = resource)
    }
    private fun message(failure: AttendancePolicy.Failure): Int = when (failure) {
        AttendancePolicy.Failure.NO_DETAILS -> R.string.attendance_no_details
        AttendancePolicy.Failure.CANCELLED -> R.string.attendance_cancelled
        AttendancePolicy.Failure.TOO_EARLY -> R.string.attendance_too_early
        AttendancePolicy.Failure.TOO_LATE -> R.string.attendance_too_late
        AttendancePolicy.Failure.INACCURATE -> R.string.attendance_inaccurate
        AttendancePolicy.Failure.STALE -> R.string.attendance_stale
        AttendancePolicy.Failure.TOO_FAR -> R.string.attendance_too_far
    }
    private fun error(error: Exception?): Int {
        var cause: Throwable? = error
        while (cause != null) {
            if (cause is CheckFailure) return cause.resource
            cause = cause.cause
        }
        return when ((error as? FirebaseFirestoreException)?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> R.string.attendance_rules_error
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> R.string.attendance_sign_in
            else -> R.string.attendance_network_error
        }
    }
    override fun onCleared() {
        generation++
        token?.cancel()
        handler.removeCallbacksAndMessages(null)
        super.onCleared()
    }
}

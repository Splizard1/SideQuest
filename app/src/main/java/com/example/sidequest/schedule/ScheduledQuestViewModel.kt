package com.example.sidequest.schedule

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.sidequest.R
import com.example.sidequest.events.Event
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source

data class ScheduledQuestState(
    val busy: Boolean = false,
    // null if schedule membership cannot be confirmed
    val scheduled: Boolean? = null,
    val message: Int? = null,
    val failed: Boolean = false
)


class ScheduledQuestViewModel(application: Application) : AndroidViewModel(application) {
    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseFirestore.getInstance()
    private val mutableState = MutableLiveData(ScheduledQuestState())
    val state: LiveData<ScheduledQuestState> = mutableState
    private var event: Event? = null
    private var userId: String? = null
    private var generation = 0

    fun bind(selected: Event, retry: Boolean = false) {
        val uid = auth.currentUser?.uid
        if (!retry && event?.id == selected.id && userId == uid) {
            event = selected // Refresh status without restarting the saved-state check.
            return
        }
        event = selected
        userId = uid
        val version = ++generation
        if (uid == null || selected.id.isBlank() || "/" in selected.id) {
            mutableState.value = ScheduledQuestState(message = R.string.scheduled_quest_sign_in, failed = true)
            return
        }
        mutableState.value = ScheduledQuestState(busy = true)
        // Check the server before showing Add/Remove
        document(uid, selected.id).get(Source.SERVER).addOnCompleteListener { task ->
            if (!isCurrent(version, uid)) return@addOnCompleteListener
            mutableState.value = if (task.isSuccessful) ScheduledQuestState(scheduled = task.result.exists())
                else ScheduledQuestState(message = errorMessage(task.exception), failed = true)
        }
    }

    fun toggle() {
        val selected = event ?: return
        if (state.value?.busy == true) return
        val uid = auth.currentUser?.uid
        if (uid == null || uid != userId) {
            bind(selected, retry = true)
            return
        }
        val wasScheduled = state.value?.scheduled
        if (wasScheduled == null) {
            bind(selected, retry = true)
            return
        }
        if (!wasScheduled && com.example.sidequest.community.CommunityCancellation.isCancelled(selected.status)) {
            mutableState.value = ScheduledQuestState(scheduled = false,
                message = R.string.community_cancelled_no_schedule, failed = true)
            return
        }
        val version = ++generation
        mutableState.value = ScheduledQuestState(busy = true, scheduled = wasScheduled)
        val reference = document(uid, selected.id)
        val operation = if (wasScheduled) reference.delete() else {
            // Keep a snapshot for the schedule screen, in case the API event disappears.
            val data = mapOf(
                "eventId" to selected.id,
                "source" to selected.source,
                "communityQuestId" to selected.communityQuestId,
                "cancellationReason" to selected.cancellationReason,
                "title" to selected.title,
                "date" to selected.date,
                "time" to selected.time,
                "location" to selected.location,
                "category" to selected.category,
                "entryCost" to selected.entryCost,
                "imageUrl" to selected.imageUrl,
                "description" to selected.description,
                "ticketUrl" to selected.ticketUrl,
                "genres" to selected.genres,
                "performers" to selected.performers,
                "status" to selected.status,
                "importantInfo" to selected.importantInfo,
                "venueAddress" to selected.venueAddress,
                "venueInfo" to selected.venueInfo,
                "latitude" to selected.latitude,
                "longitude" to selected.longitude,
                "startDateTime" to selected.startDateTime,
                "timeZone" to selected.timeZone,
                "localDate" to selected.localDate,
                "localTime" to selected.localTime,
                "scheduledAt" to FieldValue.serverTimestamp()
            )
            reference.set(data)
        }
        operation.addOnCompleteListener { task ->
            // Update the local alarm after server confirmation, even if Details was closed.
            if (task.isSuccessful && auth.currentUser?.uid == uid) {
                if (wasScheduled) com.example.sidequest.notifications.QuestReminderScheduler.cancel(
                    getApplication(), uid, selected.id)
                else com.example.sidequest.notifications.QuestReminderScheduler.schedule(
                    getApplication(), uid, selected)
            }
            if (!isCurrent(version, uid)) return@addOnCompleteListener
            mutableState.value = if (task.isSuccessful) {
                ScheduledQuestState(scheduled = !wasScheduled)
            } else {
                // Preserve the last confirmed state so a failed operation can be attepted again.
                ScheduledQuestState(scheduled = wasScheduled, message = errorMessage(task.exception), failed = true)
            }
        }
    }

    private fun document(uid: String, eventId: String) = database
        .collection("users").document(uid).collection("scheduledQuests").document(eventId)

    private fun isCurrent(version: Int, uid: String) =
        version == generation && auth.currentUser?.uid == uid

    private fun errorMessage(error: Exception?): Int =
        when ((error as? FirebaseFirestoreException)?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> R.string.scheduled_quest_permission_error
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> R.string.scheduled_quest_sign_in
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> R.string.scheduled_quest_connection_error
            else -> R.string.scheduled_quest_error
        }

    override fun onCleared() {
        generation++
        super.onCleared()
    }
}

package com.example.sidequest.community

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.sidequest.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.Date

data class SubmissionState(val busy: Boolean = false, val error: Int? = null,
    val problem: QuestSubmission.Problem? = null, val submitted: Boolean = false,
    val existingSubmission: Boolean = false)

class CreateQuestViewModel(private val saved: SavedStateHandle) : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseFirestore.getInstance()
    private val mutableState = MutableLiveData(SubmissionState())
    val state: LiveData<SubmissionState> = mutableState
    var startMillis: Long?
        get() = saved["start"]
        set(value) { saved["start"] = value }
    var endMillis: Long?
        get() = saved["end"]
        set(value) { saved["end"] = value }
    var latitude: Double?
        get() = saved["latitude"]
        set(value) { saved["latitude"] = value }
    var longitude: Double?
        get() = saved["longitude"]
        set(value) { saved["longitude"] = value }
    private var cleared = false

    fun submit(draft: QuestSubmission) {
        if (state.value?.busy == true || state.value?.submitted == true) return
        val account = auth.currentUser ?: run {
            mutableState.value = SubmissionState(error = R.string.community_sign_in); return
        }
        draft.problem(System.currentTimeMillis())?.let {
            mutableState.value = SubmissionState(problem = it); return
        }
        // Reuse the same ID across rotation/retries so repeated taps cannot create duplicates.
        val id = saved.get<String>("submission_id") ?: database.collection("communityQuests").document().id
            .also { saved["submission_id"] = it }
        mutableState.value = SubmissionState(busy = true)
        val data = mapOf(
            "creatorId" to account.uid, "creatorName" to account.displayName.orEmpty().take(80),
            "title" to draft.title.trim(), "description" to draft.description.trim(),
            "category" to draft.category, "startAt" to Timestamp(Date(draft.startMillis!!)),
            "endAt" to draft.endMillis?.let { Timestamp(Date(it)) }, "timeZone" to "Europe/London",
            "venueName" to draft.venue.trim(), "venueAddress" to draft.address.trim(),
            "latitude" to draft.latitude, "longitude" to draft.longitude,
            "pricePence" to draft.pricePence(), "currency" to "GBP",
            "bookingUrl" to draft.bookingUrl.trim().takeIf { it.isNotEmpty() }
                ?.replaceFirst(Regex("^https:", RegexOption.IGNORE_CASE), "https:"),
            "confirmedPublicDetails" to true, "source" to "community", "xpEligible" to true,
            "status" to "pending", "createdAt" to FieldValue.serverTimestamp())
        val reference = database.collection("communityQuests").document(id)
        database.runTransaction { transaction ->
            if (auth.currentUser?.uid != account.uid) throw IllegalStateException("Account changed")
            val existing = transaction.get(reference)
            // A previous attempt may have reached the server even if its acknowledgement was lost.
            if (existing.exists()) {
                if (existing.getString("creatorId") != account.uid) throw IllegalStateException("Wrong account")
                false
            } else {
                transaction.set(reference, data)
                true
            }
        }.addOnCompleteListener { task ->
            if (cleared || auth.currentUser?.uid != account.uid) return@addOnCompleteListener
            mutableState.value = if (task.isSuccessful) SubmissionState(submitted = true,
                existingSubmission = task.result != true)
            else SubmissionState(error = if ((task.exception as? FirebaseFirestoreException)?.code ==
                FirebaseFirestoreException.Code.PERMISSION_DENIED) R.string.community_rules_error
                else R.string.community_submit_error)
        }
    }
    override fun onCleared() { cleared = true; super.onCleared() }
}

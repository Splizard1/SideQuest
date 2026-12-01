package com.example.sidequest.community

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.sidequest.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges

data class ModerationState(val loading: Boolean = true, val items: List<SubmissionItem> = emptyList(),
    val busy: Boolean = false, val cached: Boolean = true, val error: Int? = null, val notice: Int? = null)

class ModerationViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseFirestore.getInstance()
    private val mutableState = MutableLiveData(ModerationState())
    val state: LiveData<ModerationState> = mutableState
    private var listener: ListenerRegistration? = null
    private var generation = 0
    private var operation = 0

    fun start() {
        val uid = auth.currentUser?.uid
        if (!ModeratorPolicy.isModerator(uid)) {
            stop(); mutableState.value = ModerationState(loading = false, error = R.string.moderation_forbidden)
            return
        }
        if (listener != null) return
        val version = ++generation
        mutableState.value = mutableState.value!!.copy(loading = true, error = null)
        listener = database.collection("communityQuests").whereEqualTo("status", "pending")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (generation != version || auth.currentUser?.uid != uid) return@addSnapshotListener
                if (error != null || snapshot == null) {
                    mutableState.value = mutableState.value!!.copy(loading = false, error = message(error))
                    return@addSnapshotListener
                }
                if (snapshot.metadata.hasPendingWrites()) return@addSnapshotListener
                val items = snapshot.documents.mapNotNull { doc ->
                    doc.data?.let { SubmissionMapper.fromMap(doc.id, it) }
                }.sortedWith(compareBy<SubmissionItem> { it.createdMillis }.thenBy { it.id })
                mutableState.value = mutableState.value!!.copy(loading = false, items = items,
                    cached = snapshot.metadata.isFromCache, error = null)
            }
    }
    private class DecisionFailure(val text: Int) : RuntimeException()
    fun decide(id: String, approve: Boolean, reason: String = "") {
        val current = state.value ?: return
        if (current.busy) return
        val uid = auth.currentUser?.uid
        if (!ModeratorPolicy.isModerator(uid)) {
            mutableState.value = current.copy(error = R.string.moderation_forbidden); return
        }
        if (current.cached) {
            mutableState.value = current.copy(error = R.string.moderation_offline); return
        }
        val version = ++operation
        mutableState.value = current.copy(busy = true, error = null, notice = null)
        val reference = database.collection("communityQuests").document(id)
        database.runTransaction { transaction ->
            if (!ModeratorPolicy.isModerator(auth.currentUser?.uid) || auth.currentUser?.uid != uid)
                throw DecisionFailure(R.string.moderation_forbidden)
            val doc = transaction.get(reference)
            val item = doc.data?.let { SubmissionMapper.fromMap(doc.id, it) }
                ?: throw DecisionFailure(R.string.moderation_missing)
            ModerationDecision.problem(item.status, item.startMillis, approve, reason, System.currentTimeMillis())?.let {
                throw DecisionFailure(when (it) {
                    ModerationDecision.Problem.ALREADY_REVIEWED -> R.string.moderation_already_reviewed
                    ModerationDecision.Problem.START_PASSED -> R.string.moderation_start_passed
                    ModerationDecision.Problem.REASON -> R.string.moderation_reason_error
                })
            }
            val changes = mutableMapOf<String, Any?>(
                "status" to if (approve) "approved" else "rejected",
                "rejectionReason" to if (approve) "" else reason.trim(),
                "reviewedAt" to FieldValue.serverTimestamp(), "reviewedBy" to uid)
            if (approve) changes["xpEligible"] = true
            transaction.update(reference, changes)
        }.addOnCompleteListener { task ->
            if (version != operation || auth.currentUser?.uid != uid) return@addOnCompleteListener
            mutableState.value = mutableState.value!!.copy(busy = false,
                error = if (task.isSuccessful) null else message(task.exception),
                notice = if (!task.isSuccessful) null else if (approve) R.string.moderation_approved_notice
                    else R.string.moderation_declined_notice)
        }
    }
    fun consumeNotice() { mutableState.value = mutableState.value?.copy(notice = null) }
    private fun message(error: Exception?): Int {
        var cause: Throwable? = error
        while (cause != null) { if (cause is DecisionFailure) return cause.text; cause = cause.cause }
        return if ((error as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
            R.string.moderation_rules_error else R.string.moderation_network_error
    }
    fun retry() { stop(); start() }
    fun stop() { generation++; listener?.remove(); listener = null }
    override fun onCleared() { operation++; stop(); super.onCleared() }
}

package com.example.sidequest.community

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.sidequest.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges

data class SubmissionItem(val id: String, val title: String, val description: String,
    val category: String, val startMillis: Long, val endMillis: Long?, val venue: String,
    val address: String, val pricePence: Long, val status: String, val createdMillis: Long,
    val creatorId: String = "", val creatorName: String = "", val bookingUrl: String? = null,
    val latitude: Double? = null, val longitude: Double? = null, val rejectionReason: String? = null,
    val cancellationReason: String? = null)
data class MySubmissionsState(val loading: Boolean = true, val items: List<SubmissionItem> = emptyList(),
    val message: Int? = null, val cached: Boolean = false, val retry: Boolean = false,
    val cancelling: Boolean = false, val notice: Int? = null)

class MySubmissionsViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseFirestore.getInstance()
    private val mutableState = MutableLiveData(MySubmissionsState())
    val state: LiveData<MySubmissionsState> = mutableState
    private var listener: ListenerRegistration? = null
    private var uid: String? = null
    private var generation = 0
    fun start() {
        val account = auth.currentUser?.uid
        if (account != uid) { stop(); uid = account; mutableState.value = MySubmissionsState() }
        if (account == null || listener != null) return
        val version = ++generation
        mutableState.value = mutableState.value!!.copy(loading = true, message = null, retry = false)

        listener = database.collection("communityQuests").whereEqualTo("creatorId", account)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (generation != version || auth.currentUser?.uid != account) return@addSnapshotListener
                if (error != null || snapshot == null) {
                    mutableState.value = mutableState.value!!.copy(loading = false, retry = true,
                        message = if (error?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
                            R.string.community_rules_error else R.string.community_load_error)
                    return@addSnapshotListener
                }
                if (snapshot.metadata.hasPendingWrites()) return@addSnapshotListener
                val items = snapshot.documents.mapNotNull { doc ->
                    doc.data?.let { SubmissionMapper.fromMap(doc.id, it) }
                }.sortedWith(compareByDescending<SubmissionItem> { it.createdMillis }.thenBy { it.id })
                val cached = snapshot.metadata.isFromCache
                mutableState.value = mutableState.value!!.copy(loading = false, items = items, cached = cached, retry = cached,
                    message = when {
                        cached -> R.string.community_cached
                        items.size < snapshot.size() -> R.string.community_incomplete
                        else -> null
                    })
            }
    }
    fun cancelQuest(id: String, reason: String) {
        val account = auth.currentUser?.uid ?: return
        if (state.value?.cancelling == true) return
        if (!CommunityCancellation.validReason(reason)) {
            mutableState.value = mutableState.value!!.copy(message = R.string.community_cancel_reason_error); return
        }
        mutableState.value = mutableState.value!!.copy(cancelling = true, message = null, notice = null)
        val reference = database.collection("communityQuests").document(id)
        database.runTransaction { transaction ->
            val doc = transaction.get(reference)
            if (auth.currentUser?.uid != account || doc.get("creatorId") != account ||
                !CommunityCancellation.canCancel((doc.get("status") as? String).orEmpty())) {
                throw IllegalStateException("Quest cannot be cancelled")
            }
            transaction.update(reference, mapOf("status" to "cancelled", "cancelledBy" to account,
                "cancelledAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                "cancellationReason" to reason.trim()))
        }.addOnCompleteListener { task ->
            if (auth.currentUser?.uid != account) return@addOnCompleteListener
            mutableState.value = mutableState.value!!.copy(cancelling = false,
                notice = if (task.isSuccessful) R.string.community_cancel_success else null,
                message = if (task.isSuccessful) null else R.string.community_cancel_failed,
                retry = !task.isSuccessful)
        }
    }
    fun consumeNotice() { mutableState.value = mutableState.value?.copy(notice = null) }
    fun retry() { stop(); start() }
    fun stop() { generation++; listener?.remove(); listener = null }
    override fun onCleared() { stop(); super.onCleared() }
}

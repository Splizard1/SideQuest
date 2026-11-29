package com.example.sidequest.progress

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.sidequest.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges

data class ProgressState(val loading: Boolean = true, val progress: AdventurerProgress? = null,
    val message: Int? = null, val retry: Boolean = false,
    val achievements: List<AchievementProgress>? = null)

/**  Only while Profile is visible. XP changes when confirmed attendance changes. */
class AdventurerProgressViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseFirestore.getInstance()
    private var listener: ListenerRegistration? = null
    private var uid: String? = null
    private var generation = 0
    private val mutableState = MutableLiveData(ProgressState())
    val state: LiveData<ProgressState> = mutableState

    fun start() {
        val account = auth.currentUser?.uid
        if (account != uid) {
            stop()
            uid = account
            mutableState.value = ProgressState()
        }
        if (account == null) {
            mutableState.value = ProgressState(loading = false, message = R.string.attendance_sign_in)
            return
        }
        if (listener != null) return
        val version = ++generation
        mutableState.value = mutableState.value!!.copy(loading = true, message = null, retry = false)
        listener = database.collection("users").document(account).collection("attendance")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (version != generation || auth.currentUser?.uid != account) return@addSnapshotListener
                if (error != null || snapshot == null) {
                    mutableState.value = mutableState.value!!.copy(loading = false, retry = true,
                        message = if (error?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
                            R.string.progress_rules_error else R.string.progress_load_error)
                    return@addSnapshotListener
                }
                // A transaction that has not been acknowledged will not award provisional XP.
                if (snapshot.metadata.hasPendingWrites()) return@addSnapshotListener
                val valid = snapshot.documents.filter { doc ->
                    doc.id == (doc.get("eventId") as? String) && !(doc.get("title") as? String).isNullOrBlank() &&
                        doc.get("checkedInAt") is com.google.firebase.Timestamp &&
                        (doc.get("method") as? String) == "device_location_and_time"
                }
                val cached = snapshot.metadata.isFromCache
                // An empty cache won't establish that the account has zero attendance.
                val progress = if (cached && snapshot.isEmpty) mutableState.value?.progress
                    else AdventurerProgress.fromEventIds(valid.map { it.id })
                val achievements = if (cached && snapshot.isEmpty) mutableState.value?.achievements
                    else Achievements.calculate(valid.map { doc ->
                        AttendedEvent(doc.id, (doc.get("category") as? String).orEmpty())
                    })
                mutableState.value = ProgressState(loading = false, progress = progress, achievements = achievements,
                    message = when {
                        cached && progress == null -> R.string.progress_no_cache
                        cached -> R.string.progress_cached
                        valid.size < snapshot.size() -> R.string.progress_incomplete
                        else -> null
                    }, retry = cached)
            }
    }

    fun retry() { stop(); start() }
    fun stop() { generation++; listener?.remove(); listener = null }
    override fun onCleared() { stop(); super.onCleared() }
}

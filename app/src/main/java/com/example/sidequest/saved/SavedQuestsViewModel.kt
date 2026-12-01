package com.example.sidequest.saved

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.sidequest.R
import com.example.sidequest.events.Event
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query

data class SavedQuestsState(
    val loading: Boolean = true,
    val events: List<Event> = emptyList(),
    val error: Int? = null,
    val fromCache: Boolean = false,
    val skippedDocuments: Int = 0
)


class SavedQuestsViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseFirestore.getInstance()
    private var listener: ListenerRegistration? = null
    private var userId: String? = null
    private var generation = 0
    var showingSchedule = false
        private set

    fun selectSchedule(schedule: Boolean) {
        if (showingSchedule == schedule) return
        stop()
        showingSchedule = schedule
        mutableState.value = SavedQuestsState()
        start()
    }
    private val mutableState = MutableLiveData(SavedQuestsState())
    val state: LiveData<SavedQuestsState> = mutableState
    private var snapshots: List<Event> = emptyList()
    private val community = com.example.sidequest.community.CommunityQuestWatcher {
        mutableState.value = mutableState.value?.copy(events = snapshots.map { communityEvent(it) })
    }
    private fun communityEvent(event: Event): Event = community.resolve(event)

    fun start() {
        val uid = auth.currentUser?.uid
        if (uid != userId) {
            stop()
            userId = uid
            // Do not show a previous account's list while the new account loads.
            snapshots = emptyList()
            mutableState.value = SavedQuestsState()
        }
        if (uid == null) {
            mutableState.value = SavedQuestsState(loading = false, error = R.string.saved_quest_sign_in)
            return
        }
        if (listener != null) return
        val version = ++generation
        mutableState.value = mutableState.value!!.copy(loading = true, error = null)
        // switching tabs clears the previous list.
        val collection = if (showingSchedule) "scheduledQuests" else "savedQuests"
        val query = database.collection("users").document(uid).collection(collection)
        listener = (if (showingSchedule) query else query.orderBy("savedAt", Query.Direction.DESCENDING))
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (version != generation || auth.currentUser?.uid != uid) return@addSnapshotListener
                if (error != null || snapshot == null) {
                    val message = when (error?.code) {
                        FirebaseFirestoreException.Code.PERMISSION_DENIED -> if (showingSchedule)
                            R.string.scheduled_quest_permission_error else R.string.saved_quest_permission_error
                        FirebaseFirestoreException.Code.UNAUTHENTICATED -> R.string.saved_quest_sign_in
                        else -> if (showingSchedule) R.string.schedule_load_error else R.string.saved_quests_load_error
                    }
                    mutableState.value = mutableState.value!!.copy(loading = false, error = message)
                } else {
                    val events = snapshot.documents.mapNotNull { document ->
                        document.data?.let { SavedQuestMapper.fromMap(document.id, it) }
                    }
                    snapshots = events
                    community.sync(events)
                    mutableState.value = SavedQuestsState(
                        loading = false, events = events.map { community.resolve(it) },
                        fromCache = snapshot.metadata.isFromCache,
                        skippedDocuments = snapshot.size() - events.size
                    )
                }
            }
    }

    fun retry() {
        stop()
        start()
    }

    fun stop() {
        generation++
        listener?.remove()
        listener = null
        community.stop()
    }

    override fun onCleared() {
        stop()
        super.onCleared()
    }
}

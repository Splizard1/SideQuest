package com.example.sidequest.community

import com.example.sidequest.events.Event
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges

data class CommunityQuestState(val status: String?, val reason: String?, val verified: Boolean)

/** Observe community records without writing to another person's saved documents. */
class CommunityQuestWatcher(private val changed: () -> Unit) {
    private val registrations = mutableMapOf<String, ListenerRegistration>()
    private val versions = mutableMapOf<String, Int>()
    private val states = mutableMapOf<String, CommunityQuestState>()
    private var nextVersion = 0
    private var user: String? = null
    fun sync(events: List<Event>) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != user) { stop(); states.clear(); user = uid }
        if (uid == null) return
        val ids = events.filter { it.source == "community" }.mapNotNull { it.communityQuestId }
            .filter { it.isNotBlank() && "/" !in it }.toSet()
        registrations.keys.toList().filter { it !in ids }.forEach {
            registrations.remove(it)?.remove(); versions.remove(it); states.remove(it)
        }
        ids.filter { it !in registrations }.forEach { id ->
            val version = ++nextVersion
            versions[id] = version
            registrations[id] = FirebaseFirestore.getInstance().collection("communityQuests").document(id)
                .addSnapshotListener(MetadataChanges.INCLUDE) { doc, error ->
                    if (versions[id] != version || FirebaseAuth.getInstance().currentUser?.uid != uid)
                        return@addSnapshotListener
                    if (error != null || doc == null) {
                        states[id] = states[id]?.copy(verified = false) ?: CommunityQuestState(null, null, false)
                    } else {
                        states[id] = CommunityQuestState(doc.get("status") as? String,
                            doc.get("cancellationReason") as? String, !doc.metadata.isFromCache)
                    }
                    changed()
                }
        }
    }
    fun resolve(event: Event): Event {
        val state = states[event.communityQuestId] ?: return event
        return CommunityCancellation.applyTo(event, state.status, state.reason)
    }
    fun state(event: Event) = states[event.communityQuestId]
    fun stop() {
        registrations.values.forEach { it.remove() }
        registrations.clear(); versions.clear()
        // Retain known cancellations during tab changes
    }
}

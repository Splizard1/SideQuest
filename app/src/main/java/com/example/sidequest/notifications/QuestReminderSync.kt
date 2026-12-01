package com.example.sidequest.notifications

import android.content.Context
import com.example.sidequest.saved.SavedQuestMapper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges

/** One application-level subscription keeps alarms in sync with the active account. */
class QuestReminderSync(private val context: Context) {
    private var subscription: ListenerRegistration? = null
    private var uid: String? = null
    private var version = 0
    private var scheduled = emptyList<com.example.sidequest.events.Event>()
    private var removeMissing = false
    private val community = com.example.sidequest.community.CommunityQuestWatcher { updateReminders() }
    private fun updateReminders() {
        val account = uid ?: return
        if (FirebaseAuth.getInstance().currentUser?.uid != account) return
        if (removeMissing) CancellationAlerts.retainScheduled(context, account, scheduled.map { it.id }.toSet())
        val events = scheduled.map { community.resolve(it) }
        events.forEach { event ->
            val live = community.state(event)
            if (event.source != "community" && removeMissing &&
                com.example.sidequest.community.CommunityCancellation.isCancelled(event.status))
                CancellationAlerts.record(context, account, event)
            if (event.source == "community" && live?.verified == true && live.status != "approved") {
                if (com.example.sidequest.community.CommunityCancellation.isCancelled(live.status))
                    CancellationAlerts.record(context, account, event)
                QuestReminderScheduler.cancel(context, account, event.id)
            }
        }
        QuestReminderScheduler.reconcile(context, account, events.filter { event ->
            val live = community.state(event)
            event.source != "community" || live?.verified != true || live.status == "approved"
        }, removeMissing)
    }
    fun start() {
        FirebaseAuth.getInstance().addAuthStateListener { auth ->
            val account = auth.currentUser?.uid
            if (account == uid && subscription != null) return@addAuthStateListener
            subscription?.remove()
            community.stop()
            scheduled = emptyList()
            removeMissing = false
            subscription = null
            uid = account
            val generation = ++version
            // Signing out also cancels that account's pending and displayed reminders.
            QuestReminderScheduler.restore(context)
            CancellationAlerts.clearOtherAccounts(context)
            if (account != null) {
                subscription = FirebaseFirestore.getInstance().collection("users").document(account)
                    .collection("scheduledQuests").addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                        if (generation != version || error != null || snapshot == null) return@addSnapshotListener
                        // An incomplete cache must not cancel restored alarms.
                        val events = snapshot.documents.mapNotNull { doc ->
                            if (doc.metadata.hasPendingWrites()) null
                            else doc.data?.let { SavedQuestMapper.fromMap(doc.id, it) }
                        }
                        scheduled = events
                        removeMissing = !snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()
                        community.sync(events)
                        updateReminders()
                    }
            }
        }
    }
}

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
    fun start() {
        FirebaseAuth.getInstance().addAuthStateListener { auth ->
            val account = auth.currentUser?.uid
            if (account == uid && subscription != null) return@addAuthStateListener
            subscription?.remove()
            subscription = null
            uid = account
            val generation = ++version
            // Signing out also cancels that account's pending and displayed reminders.
            QuestReminderScheduler.restore(context)
            if (account != null) {
                subscription = FirebaseFirestore.getInstance().collection("users").document(account)
                    .collection("scheduledQuests").addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                        if (generation != version || error != null || snapshot == null) return@addSnapshotListener
                        // An incomplete cache must not cancel restored alarms.
                        val events = snapshot.documents.mapNotNull { doc ->
                            if (doc.metadata.hasPendingWrites()) null
                            else doc.data?.let { SavedQuestMapper.fromMap(doc.id, it) }
                        }
                        QuestReminderScheduler.reconcile(context, account, events,
                            removeMissing = !snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites())
                    }
            }
        }
    }
}

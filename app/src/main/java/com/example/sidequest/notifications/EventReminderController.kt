package com.example.sidequest.notifications

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.sidequest.R
import com.example.sidequest.community.CommunityCancellation
import com.example.sidequest.events.Event
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth

/** Schedule cards open this directly. */
class EventReminderController(
    private val activity: AppCompatActivity,
    private val currentEvent: (String) -> Event?,
    private val onChanged: (String) -> Unit
) : DefaultLifecycleObserver {
    private var dialog: androidx.appcompat.app.AlertDialog? = null
    private val permission = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        QuestReminderScheduler.restore(activity)
    }

    init { activity.lifecycle.addObserver(this) }

    fun show(event: Event) {
        if (dialog?.isShowing == true) return
        val account = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val selected = currentEvent(event.id) ?: return
        if (!available(selected)) return
        val choices = EventReminderPolicy.choices
        dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(activity.getString(R.string.event_reminder_for, selected.title))
            .setSingleChoiceItems(EventReminderPreferences.labels(activity, account),
                choices.indexOf(EventReminderPreferences.choice(activity, account, event.id))) { window, index ->
                val latest = currentEvent(event.id)
                if (FirebaseAuth.getInstance().currentUser?.uid == account && latest != null && available(latest)) {
                    EventReminderPreferences.setChoice(activity, account, event.id, choices[index])
                    onChanged(event.id)
                    if (EventReminderPreferences.minutes(activity, account, event.id) != null &&
                        Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(activity,
                            Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                window.dismiss()
            }.setNegativeButton(android.R.string.cancel, null).create().also { it.show() }
    }

    private fun available(event: Event) = !CommunityCancellation.isCancelled(event.status) &&
        (ReminderTiming.startMillis(event.startDateTime) ?: 0L) > System.currentTimeMillis()

    override fun onStop(owner: LifecycleOwner) { dialog?.dismiss(); dialog = null }
}

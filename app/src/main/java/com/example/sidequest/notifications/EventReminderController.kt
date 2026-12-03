package com.example.sidequest.notifications

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.sidequest.R
import com.example.sidequest.community.CommunityCancellation
import com.example.sidequest.events.Event
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth

/** Configure a scheduled event */
class EventReminderController(private val activity: AppCompatActivity, private var event: Event) :
    DefaultLifecycleObserver {
    private val uid = FirebaseAuth.getInstance().currentUser?.uid
    private var scheduled = false
    private val permission = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        QuestReminderScheduler.restore(activity)
        render()
    }

    init {
        activity.lifecycle.addObserver(this)
        activity.findViewById<MaterialButton>(R.id.eventReminderButton).setOnClickListener {
            val account = uid ?: return@setOnClickListener
            if (FirebaseAuth.getInstance().currentUser?.uid != account || !scheduled) return@setOnClickListener
            val choices = EventReminderPolicy.choices
            MaterialAlertDialogBuilder(activity).setTitle(R.string.event_reminder_title)
                .setSingleChoiceItems(EventReminderPreferences.labels(activity, account),
                    choices.indexOf(EventReminderPreferences.choice(activity, account, event.id))) { dialog, index ->
                    if (FirebaseAuth.getInstance().currentUser?.uid == account && scheduled &&
                        !CommunityCancellation.isCancelled(event.status)) {
                        EventReminderPreferences.setChoice(activity, account, event.id, choices[index])
                        render()
                        if (EventReminderPreferences.minutes(activity, account, event.id) != null &&
                            Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(activity,
                                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    dialog.dismiss()
                }.setNegativeButton(android.R.string.cancel, null).show()
        }
        render()
    }

    fun setScheduled(value: Boolean) { scheduled = value; render() }
    fun bind(value: Event) { event = value; render() }

    private fun render() {
        val account = uid
        val visible = scheduled && account != null && FirebaseAuth.getInstance().currentUser?.uid == account
        activity.findViewById<View>(R.id.eventReminderSection).visibility = if (visible) View.VISIBLE else View.GONE
        if (!visible) return
        val available = !CommunityCancellation.isCancelled(event.status) &&
            (ReminderTiming.startMillis(event.startDateTime) ?: 0L) > System.currentTimeMillis()
        activity.findViewById<MaterialButton>(R.id.eventReminderButton).apply {
            isEnabled = available
            text = if (available) EventReminderPreferences.summary(activity, account, event.id)
                else activity.getString(R.string.event_reminder_unavailable)
        }
        activity.findViewById<TextView>(R.id.eventReminderHelp).setText(when {
            !available -> R.string.event_reminder_unavailable_help
            !ReminderPreferences.enabled(activity, account) -> R.string.event_reminder_global_help
            EventReminderPreferences.minutes(activity, account, event.id) != null &&
                !QuestNotifications.canNotify(activity) -> R.string.event_reminder_permission_help
            else -> R.string.event_reminder_help
        })
    }

    override fun onResume(owner: LifecycleOwner) { render() }
}

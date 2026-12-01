package com.example.sidequest.notifications

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.View
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.sidequest.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.firebase.auth.FirebaseAuth

/** App preferences control timing while Android owns sound, vibration and channel behaviour. */
class ReminderSettingsController(private val activity: AppCompatActivity) : DefaultLifecycleObserver {
    private val uid = FirebaseAuth.getInstance().currentUser!!.uid
    private val toggle = activity.findViewById<MaterialSwitch>(R.id.remindersEnabledSwitch)
    private val lead = activity.findViewById<MaterialButton>(R.id.reminderLeadButton)
    private val allow = activity.findViewById<MaterialButton>(R.id.allowNotificationsButton)
    private var updating = false
    private val permission = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        refresh()
        QuestReminderScheduler.restore(activity)
        CancellationAlerts.flush(activity)
    }
    init {
        activity.lifecycle.addObserver(this)
        toggle.setOnCheckedChangeListener { _, checked ->
            if (!updating && isCurrent()) {
                ReminderPreferences.setEnabled(activity, uid, checked)
                refresh()
                if (checked && needsPermission()) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        lead.setOnClickListener {
            val labels = activity.resources.getStringArray(R.array.reminder_lead_options)
            MaterialAlertDialogBuilder(activity).setTitle(R.string.reminder_lead_title)
                .setSingleChoiceItems(labels, ReminderPreferences.leadMinutes.indexOf(
                    ReminderPreferences.minutes(activity, uid))) { dialog, index ->
                    if (isCurrent()) ReminderPreferences.setMinutes(activity, uid,
                        ReminderPreferences.leadMinutes[index])
                    dialog.dismiss()
                    refresh()
                }.setNegativeButton(android.R.string.cancel, null).show()
        }
        allow.setOnClickListener { permission.launch(Manifest.permission.POST_NOTIFICATIONS) }
        activity.findViewById<View>(R.id.notificationSettingsButton).setOnClickListener {
            QuestNotifications.createChannel(activity)
            val intent = if (Build.VERSION.SDK_INT >= 26) {
                if (NotificationManagerCompat.from(activity).areNotificationsEnabled()) {
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
                        .putExtra(Settings.EXTRA_CHANNEL_ID, QuestNotifications.CHANNEL_ID)
                } else Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
            } else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${activity.packageName}"))
            activity.startActivity(intent)
        }
        activity.findViewById<View>(R.id.cancellationSettingsButton).setOnClickListener {
            val intent = if (Build.VERSION.SDK_INT >= 26) Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, QuestNotifications.UPDATES_CHANNEL_ID)
            else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${activity.packageName}"))
            activity.startActivity(intent)
        }
        refresh()
    }
    private fun isCurrent() = FirebaseAuth.getInstance().currentUser?.uid == uid
    private fun needsPermission() = Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
        activity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    private fun refresh() {
        if (!isCurrent()) return
        val enabled = ReminderPreferences.enabled(activity, uid)
        updating = true
        toggle.isChecked = enabled
        updating = false
        lead.isEnabled = enabled
        val label = activity.resources.getStringArray(R.array.reminder_lead_options)[
            ReminderPreferences.leadMinutes.indexOf(ReminderPreferences.minutes(activity, uid))]
        lead.text = activity.getString(R.string.reminder_lead_label, label)
        allow.visibility = if (needsPermission()) View.VISIBLE else View.GONE
        activity.findViewById<TextView>(R.id.reminderStatus).setText(when {
            !enabled -> R.string.reminder_status_off
            !QuestNotifications.canNotify(activity) -> R.string.reminder_status_blocked
            else -> R.string.reminder_status_on
        })
    }
    override fun onResume(owner: LifecycleOwner) {
        refresh()
        QuestReminderScheduler.restore(activity)
        CancellationAlerts.flush(activity)
    }
}

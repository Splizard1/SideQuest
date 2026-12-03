package com.example.sidequest.accessibility

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.sidequest.R
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.snackbar.Snackbar

/** Profile controls use Android's own accessibility screen for system-wide options. */
class AccessibilitySettingsController(activity: AppCompatActivity) {
    init {
        activity.findViewById<MaterialSwitch>(R.id.reduceAnimationsSwitch).apply {
            isChecked = AccessibilityPreferences.reducedMotion(activity)
            setOnCheckedChangeListener { _, checked ->
                AccessibilityPreferences.setReducedMotion(activity, checked)
                activity.recreate()
            }
        }
        activity.findViewById<MaterialSwitch>(R.id.standardHeadingsSwitch).apply {
            isChecked = AccessibilityPreferences.standardHeadings(activity)
            setOnCheckedChangeListener { _, checked ->
                AccessibilityPreferences.setStandardHeadings(activity, checked)
                activity.recreate()
            }
        }
        activity.findViewById<View>(R.id.accessibilitySettingsButton).setOnClickListener { view ->
            try {
                activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            } catch (_: ActivityNotFoundException) {
                Snackbar.make(view, R.string.accessibility_settings_unavailable, Snackbar.LENGTH_LONG).show()
            }
        }
        activity.findViewById<View>(R.id.textDisplaySettingsButton).setOnClickListener { view ->
            // Try each lcoation
            val actions = listOf("android.settings.TEXT_READING_SETTINGS",
                Settings.ACTION_DISPLAY_SETTINGS, Settings.ACTION_SETTINGS)
            var opened = false
            for (action in actions) {
                try {
                    activity.startActivity(Intent(action))
                    opened = true
                    break
                } catch (_: ActivityNotFoundException) {
                    // Continue to the next supported settings screen.
                }
            }
            if (!opened) Snackbar.make(view, R.string.text_display_settings_unavailable, Snackbar.LENGTH_LONG).show()
        }
    }
}

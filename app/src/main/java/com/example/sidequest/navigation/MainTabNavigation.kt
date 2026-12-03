package com.example.sidequest.navigation

import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import com.example.sidequest.R

/** keep existing tabs list/map state rather than clearing them. */
fun openMainTab(activity: Activity, destination: Class<out Activity>, configure: Intent.() -> Unit = {}) {
    if (activity.javaClass == destination || activity.isFinishing) return
    val intent = Intent(activity, destination).apply {
        flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP
        configure()
    }
    val animations = com.example.sidequest.accessibility.AccessibilityPreferences.animationsEnabled(activity)
    val options = if (animations)
        ActivityOptions.makeCustomAnimation(activity, R.anim.tab_fade_in, R.anim.tab_fade_out)
        else ActivityOptions.makeCustomAnimation(activity, 0, 0)
    activity.startActivity(intent, options.toBundle())
}

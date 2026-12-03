package com.example.sidequest.accessibility

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.core.content.edit

/** Accessibility choices belong to the device, including when a different account signs in. */
object AccessibilityPreferences {
    private fun store(context: Context) = context.getSharedPreferences("accessibility", Context.MODE_PRIVATE)
    fun reducedMotion(context: Context) = store(context).getBoolean("reduced_motion", false)
    fun standardHeadings(context: Context) = store(context).getBoolean("standard_headings", false)
    fun setReducedMotion(context: Context, enabled: Boolean) {
        store(context).edit { putBoolean("reduced_motion", enabled) }
    }
    fun setStandardHeadings(context: Context, enabled: Boolean) {
        store(context).edit { putBoolean("standard_headings", enabled) }
    }

    fun animationsEnabled(context: Context): Boolean {
        return !reducedMotion(context) && if (Build.VERSION.SDK_INT >= 26) ValueAnimator.areAnimatorsEnabled()
        else Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
}

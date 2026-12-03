package com.example.sidequest.accessibility

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.sidequest.R


abstract class SideQuestActivity : AppCompatActivity() {
    private var standardHeadings = false
    private var reducedMotion = false

    override fun onCreate(savedInstanceState: Bundle?) {
        standardHeadings = AccessibilityPreferences.standardHeadings(this)
        reducedMotion = AccessibilityPreferences.reducedMotion(this)
        if (standardHeadings) theme.applyStyle(R.style.ThemeOverlay_SideQuest_StandardHeadings, true)
        if (reducedMotion) theme.applyStyle(R.style.ThemeOverlay_SideQuest_ReducedMotion, true)
        super.onCreate(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        // Returning to an existing tab must also pick up a preference changed in Profile.
        if (standardHeadings != AccessibilityPreferences.standardHeadings(this) ||
            reducedMotion != AccessibilityPreferences.reducedMotion(this)) recreate()
    }
}

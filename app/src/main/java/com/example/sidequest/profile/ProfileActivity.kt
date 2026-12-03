package com.example.sidequest.profile

import com.example.sidequest.navigation.openMainTab
import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import com.example.sidequest.accessibility.SideQuestActivity
import androidx.lifecycle.ViewModelProvider
import com.example.sidequest.R
import com.example.sidequest.auth.LoginActivity
import com.example.sidequest.explore.MainActivity
import com.example.sidequest.map.QuestMapActivity
import com.example.sidequest.saved.SavedQuestsActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth

class ProfileActivity : SideQuestActivity() {
    private lateinit var progressModel: com.example.sidequest.progress.AdventurerProgressViewModel
    private lateinit var model: ProfileViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)
        model = ViewModelProvider(this)[ProfileViewModel::class.java]
        val account = model.user
        if (account == null) { openLogin(); return }
        progressModel = ViewModelProvider(this)[
            com.example.sidequest.progress.AdventurerProgressViewModel::class.java]
        val achievements = AchievementProfileSection(this)
        progressModel.state.observe(this) { state ->
            achievements.render(state.achievements)
            val progress = state.progress
            findViewById<android.view.View>(R.id.profileProgressLoading).visibility =
                if (state.loading && progress == null) android.view.View.VISIBLE else android.view.View.GONE
            findViewById<android.view.View>(R.id.profileProgressValues).visibility =
                if (progress == null) android.view.View.GONE else android.view.View.VISIBLE
            if (progress != null) {
                findViewById<TextView>(R.id.profileLevel).text = getString(R.string.progress_level, progress.level)
                findViewById<TextView>(R.id.profileTotalXp).text = getString(R.string.progress_total_xp,
                    progress.totalXp, progress.attendedEvents)
                findViewById<TextView>(R.id.profileNextLevel).text = if (progress.isMaxLevel)
                    getString(R.string.progress_max_level)
                    else getString(R.string.progress_next_level, progress.xpToNextLevel, progress.level + 1)
                findViewById<com.google.android.material.progressindicator.LinearProgressIndicator>(
                    R.id.profileXpBar).apply {
                    max = if (progress.isMaxLevel) 1 else progress.levelRequirement
                    setProgressCompat(if (progress.isMaxLevel) 1 else progress.levelXp, false)
                    contentDescription = if (progress.isMaxLevel) getString(R.string.progress_max_level)
                        else getString(R.string.progress_bar_description, progress.levelXp, progress.levelRequirement)
                }
            }
            findViewById<TextView>(R.id.profileProgressMessage).apply {
                visibility = if (state.message == null) android.view.View.GONE else android.view.View.VISIBLE
                state.message?.let { setText(it) }
            }
            findViewById<android.view.View>(R.id.profileProgressRetry).visibility =
                if (state.retry && !state.loading) android.view.View.VISIBLE else android.view.View.GONE
        }
        findViewById<android.view.View>(R.id.profileProgressRetry).setOnClickListener { progressModel.retry() }
        findViewById<MaterialButton>(R.id.progressExplanationButton).setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.progress_explanation_title)
                .setMessage(R.string.progress_explanation)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }
        val name = findViewById<TextInputEditText>(R.id.profileNameInput)
        if (savedInstanceState == null) name.setText(account.displayName.orEmpty())
        findViewById<TextView>(R.id.profileEmail).text = account.email
        findViewById<MaterialButton>(R.id.reviewQuestsButton).setOnClickListener {
            if (com.example.sidequest.community.ModeratorPolicy.isModerator(
                    FirebaseAuth.getInstance().currentUser?.uid)) {
                startActivity(Intent(this, com.example.sidequest.community.ModerationActivity::class.java))
            }
        }
        val save = findViewById<MaterialButton>(R.id.profileSaveButton)
        val reset = findViewById<MaterialButton>(R.id.profileResetButton)
        val logout = findViewById<MaterialButton>(R.id.profileSignOutButton)
        com.example.sidequest.notifications.ReminderSettingsController(this)
        com.example.sidequest.accessibility.AccessibilitySettingsController(this)
        save.setOnClickListener { model.save(name.text.toString()) }
        reset.setOnClickListener {
            MaterialAlertDialogBuilder(this).setTitle(R.string.profile_reset)
                .setMessage(getString(R.string.profile_reset_confirm, account.email))
                .setPositiveButton(R.string.profile_send_email) { _, _ -> model.resetPassword() }
                .setNegativeButton(android.R.string.cancel, null).show()
        }
        logout.setOnClickListener { FirebaseAuth.getInstance().signOut(); openLogin() }
        model.state.observe(this) { state ->
            save.isEnabled = !state.busy
            reset.isEnabled = !state.busy
            logout.isEnabled = !state.busy
            name.isEnabled = !state.busy
            save.setText(if (state.busy) R.string.profile_working else R.string.profile_save)
            state.message?.let {
                Snackbar.make(save, it, Snackbar.LENGTH_LONG).show()
                model.consumeMessage()
            }
        }
        findViewById<BottomNavigationView>(R.id.bottomNavigation).apply {
            selectedItemId = R.id.nav_profile
            setOnItemSelectedListener { item ->
                val destination = when (item.itemId) {
                    R.id.nav_explore -> MainActivity::class.java
                    R.id.nav_map -> QuestMapActivity::class.java
                    R.id.nav_saved -> SavedQuestsActivity::class.java
                    else -> null
                }
                if (destination != null) {
                    openMainTab(this@ProfileActivity, destination)
                }
                true
            }
        }
    }

    override fun onStart() {
        super.onStart()
        findViewById<android.view.View>(R.id.reviewQuestsButton).visibility =
            if (com.example.sidequest.community.ModeratorPolicy.isModerator(
                FirebaseAuth.getInstance().currentUser?.uid)) android.view.View.VISIBLE else android.view.View.GONE
        if (FirebaseAuth.getInstance().currentUser == null) openLogin()
        else {
            findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId = R.id.nav_profile
            if (::progressModel.isInitialized) progressModel.start()
        }
    }
    override fun onStop() {
        if (::progressModel.isInitialized) progressModel.stop()
        super.onStop()
    }
    private fun openLogin() {
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}

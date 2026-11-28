package com.example.sidequest.profile

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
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

class ProfileActivity : AppCompatActivity() {
    private lateinit var model: ProfileViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)
        model = ViewModelProvider(this)[ProfileViewModel::class.java]
        val account = model.user
        if (account == null) { openLogin(); return }
        val name = findViewById<TextInputEditText>(R.id.profileNameInput)
        if (savedInstanceState == null) name.setText(account.displayName.orEmpty())
        findViewById<TextView>(R.id.profileEmail).text = account.email
        val save = findViewById<MaterialButton>(R.id.profileSaveButton)
        val reset = findViewById<MaterialButton>(R.id.profileResetButton)
        val logout = findViewById<MaterialButton>(R.id.profileSignOutButton)
        com.example.sidequest.notifications.ReminderSettingsController(this)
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
                    startActivity(Intent(this@ProfileActivity, destination).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    finish()
                }
                true
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (FirebaseAuth.getInstance().currentUser == null) openLogin()
        else findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId = R.id.nav_profile
    }
    private fun openLogin() {
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}

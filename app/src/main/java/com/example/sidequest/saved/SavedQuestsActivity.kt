package com.example.sidequest.saved

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.sidequest.R
import com.example.sidequest.auth.LoginActivity
import com.example.sidequest.explore.MainActivity
import com.example.sidequest.explore.QuestAdapter
import com.example.sidequest.map.QuestMapActivity
import com.example.sidequest.navigation.eventDetailsIntent
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth

class SavedQuestsActivity : AppCompatActivity() {
    private lateinit var model: SavedQuestsViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_saved_quests)
        model = ViewModelProvider(this)[SavedQuestsViewModel::class.java]
        val list = findViewById<RecyclerView>(R.id.savedQuestsList)
        val adapter = QuestAdapter(emptyList()) { startActivity(eventDetailsIntent(this, it)) }
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter
        findViewById<View>(R.id.retrySavedQuests).setOnClickListener { model.retry() }
        findViewById<View>(R.id.discoverQuestsButton).setOnClickListener { openExplore() }

        model.state.observe(this) { state ->
            adapter.submitList(state.events)
            findViewById<View>(R.id.savedQuestsProgress).visibility =
                if (state.loading) View.VISIBLE else View.GONE
            val empty = !state.loading && state.error == null && state.events.isEmpty()
            findViewById<View>(R.id.savedQuestsEmpty).visibility = if (empty) View.VISIBLE else View.GONE
            findViewById<TextView>(R.id.savedQuestsEmptyText).setText(
                if (state.fromCache) R.string.saved_quests_no_cache
                else if (state.skippedDocuments > 0) R.string.saved_quests_invalid
                else R.string.saved_quests_empty)
            val message = state.error ?: when {
                state.fromCache -> R.string.saved_quests_cached
                state.skippedDocuments > 0 -> R.string.saved_quests_skipped
                else -> null
            }
            findViewById<TextView>(R.id.savedQuestsMessage).apply {
                visibility = if (message == null) View.GONE else View.VISIBLE
                message?.let { setText(it) }
            }
            findViewById<View>(R.id.retrySavedQuests).visibility =
                if (!state.loading && (state.error != null || state.fromCache)) View.VISIBLE else View.GONE
        }
        val navigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        navigation.selectedItemId = R.id.nav_saved
        navigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_saved -> true
                R.id.nav_explore -> { openExplore(); true }
                R.id.nav_map -> {
                    // Reuse an existing Map Activity instead of creating a second copy.
                    startActivity(Intent(this, QuestMapActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    finish()
                    true
                }
                R.id.nav_profile -> {
                    Snackbar.make(navigation, R.string.profile_coming_soon, Snackbar.LENGTH_SHORT).show()
                    false
                }
                else -> false
            }
        }
    }

    private fun openExplore() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        })
        finish()
    }

    override fun onStart() {
        super.onStart()
        findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId = R.id.nav_saved
        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        } else model.start()
    }

    override fun onStop() {
        model.stop()
        super.onStop()
    }
}

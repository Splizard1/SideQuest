package com.example.sidequest.saved

import com.example.sidequest.navigation.openMainTab
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.example.sidequest.accessibility.SideQuestActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.ConcatAdapter
import com.google.android.material.tabs.TabLayout
import com.example.sidequest.events.Event
import com.example.sidequest.schedule.groupSchedule
import com.example.sidequest.schedule.ScheduleDayAdapter
import com.example.sidequest.R
import com.example.sidequest.auth.LoginActivity
import com.example.sidequest.explore.MainActivity
import com.example.sidequest.explore.QuestAdapter
import com.example.sidequest.map.QuestMapActivity
import com.example.sidequest.navigation.eventDetailsIntent
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth

class SavedQuestsActivity : SideQuestActivity() {
    private lateinit var model: SavedQuestsViewModel
    private val scheduleAdapters = mutableListOf<QuestAdapter>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_saved_quests)
        findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.journalToolbar)
            .setOnMenuItemClickListener { item ->
                if (item.itemId == R.id.action_my_submissions) {
                    startActivity(Intent(this, com.example.sidequest.community.MySubmissionsActivity::class.java))
                    true
                } else false
            }
        model = ViewModelProvider(this)[SavedQuestsViewModel::class.java]
        model.selectSchedule(savedInstanceState?.getBoolean("journal_schedule") ?: intent.getBooleanExtra(
            com.example.sidequest.notifications.QuestNotifications.OPEN_SCHEDULE, model.showingSchedule))
        val tabs = findViewById<TabLayout>(R.id.journalTabs)
        tabs.getTabAt(if (model.showingSchedule) 1 else 0)?.select()
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) { model.selectSchedule(tab.position == 1) }
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
        var displayedEvents: List<Event>? = null
        var displayedSchedule: Boolean? = null
        val list = findViewById<RecyclerView>(R.id.savedQuestsList)
        val adapter = QuestAdapter(emptyList()) { startActivity(eventDetailsIntent(this, it)) }
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter
        val reminderControls = com.example.sidequest.notifications.EventReminderController(
            this,
            currentEvent = { id ->
                if (model.showingSchedule) model.state.value?.events?.firstOrNull { it.id == id } else null
            },
            onChanged = { id -> scheduleAdapters.forEach { it.refreshReminders(id) } })
        findViewById<View>(R.id.retrySavedQuests).setOnClickListener { model.retry() }
        findViewById<View>(R.id.discoverQuestsButton).setOnClickListener { openExplore() }

        model.state.observe(this) { state ->
            val schedule = model.showingSchedule
            findViewById<TextView>(R.id.journalEmptyHeading).setText(
                if (schedule) R.string.journal_empty_schedule_title else R.string.journal_empty_saved_title)
            // Rebuild day sections only when the collection or events change
            if (displayedSchedule != schedule || displayedEvents != state.events) {
                scheduleAdapters.clear()
                if (schedule) {
                    val sections = ConcatAdapter()
                    groupSchedule(state.events).forEach { (day, events) ->
                        sections.addAdapter(ScheduleDayAdapter(day, getString(R.string.schedule_unknown_day)))
                        val dayAdapter = QuestAdapter(events, reminderSummary = { event ->
                            FirebaseAuth.getInstance().currentUser?.uid?.let { uid ->
                                com.example.sidequest.notifications.EventReminderPreferences.summary(this, uid, event)
                            }
                        }, onReminderClick = { reminderControls.show(it) }) {
                            startActivity(eventDetailsIntent(this, it))
                        }
                        scheduleAdapters.add(dayAdapter)
                        sections.addAdapter(dayAdapter)
                    }
                    list.adapter = sections
                } else {
                    list.adapter = adapter
                    adapter.submitList(state.events)
                }
                if (displayedSchedule != schedule) list.scrollToPosition(0)
                displayedSchedule = schedule
                displayedEvents = state.events
            }
            findViewById<View>(R.id.savedQuestsProgress).visibility =
                if (state.loading && state.events.isEmpty()) View.VISIBLE else View.GONE
            val empty = !state.loading && state.error == null && state.events.isEmpty()
            findViewById<View>(R.id.savedQuestsEmpty).visibility = if (empty) View.VISIBLE else View.GONE
            findViewById<TextView>(R.id.savedQuestsEmptyText).setText(
                if (schedule && state.fromCache) R.string.schedule_no_cache
                else if (schedule && state.skippedDocuments > 0) R.string.schedule_invalid
                else if (schedule) R.string.schedule_empty
                else if (state.fromCache) R.string.saved_quests_no_cache
                else if (state.skippedDocuments > 0) R.string.saved_quests_invalid
                else R.string.saved_quests_empty)
            val message = state.error ?: when {
                schedule && state.fromCache -> R.string.schedule_cached
                schedule && state.skippedDocuments > 0 -> R.string.schedule_skipped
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
                    openMainTab(this, QuestMapActivity::class.java)
                    true
                }
                R.id.nav_profile -> {
                    openMainTab(this, com.example.sidequest.profile.ProfileActivity::class.java)
                    true
                }
                else -> false
            }
        }
    }

    private fun openExplore() {
        openMainTab(this, MainActivity::class.java)
    }

    override fun onStart() {
        super.onStart()
        // Refresh on return so a name changed in Profile appears immediately.
        val displayName = FirebaseAuth.getInstance().currentUser?.displayName?.trim()
        findViewById<TextView>(R.id.journalHeading).text =
            if (displayName.isNullOrEmpty()) getString(R.string.saved_quests_heading)
            else getString(R.string.personal_journal_heading, displayName)
        findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId = R.id.nav_saved
        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        } else {
            model.start()
            // Local reminder preferences may change without a Firestore document changing.
            if (model.showingSchedule) scheduleAdapters.forEach { it.refreshReminders() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // The notification can reuse a Journal that is already open on Saved.
        if (intent.getBooleanExtra(com.example.sidequest.notifications.QuestNotifications.OPEN_SCHEDULE, false)) {
            findViewById<TabLayout>(R.id.journalTabs).getTabAt(1)?.select()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("journal_schedule", model.showingSchedule)
        super.onSaveInstanceState(outState)
    }

    override fun onStop() {
        model.stop()
        super.onStop()
    }
}

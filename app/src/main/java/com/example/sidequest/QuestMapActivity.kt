package com.example.sidequest

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import java.util.GregorianCalendar

class QuestMapActivity : AppCompatActivity() {
    // Illustrative events, not geographic map data.
    private val events = listOf(
        Event(1, "Waterfall Adventure", "Saturday, 24 October", "Bannau Brycheiniog",
            "Outdoors", R.drawable.waterfall, "9:00 AM – 1:00 PM", "Free entry",
            GregorianCalendar(2026, 9, 24, 9, 0).timeInMillis,
            GregorianCalendar(2026, 9, 24, 13, 0).timeInMillis),
        Event(2, "Swansea Food Festival", "Sunday, 25 October", "Swansea City Centre",
            "Food", R.drawable.food_festival, "10:00 AM – 5:00 PM",
            "Free entry · Food purchased separately",
            GregorianCalendar(2026, 9, 25, 10, 0).timeInMillis,
            GregorianCalendar(2026, 9, 25, 17, 0).timeInMillis),
        Event(3, "Live Music Night", "Friday, 30 October", "Swansea Marina",
            "Music", R.drawable.music_night, "7:00 PM – 11:00 PM", "£10 per person",
            GregorianCalendar(2026, 9, 30, 19, 0).timeInMillis,
            GregorianCalendar(2026, 9, 30, 23, 0).timeInMillis)
    )
    private var selectedIndex = 0
    private var categoryFilter = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quest_map)
        selectedIndex = savedInstanceState?.getInt("selected_marker") ?: 0
        categoryFilter = savedInstanceState?.getInt("map_category") ?: 0
        val markerIds = listOf(R.id.mapQuestMarker, R.id.mapFoodMarker, R.id.mapMusicMarker)
        val markers = markerIds.map { findViewById<MaterialButton>(it) }

        fun updatePreview() {
            val event = events[selectedIndex]
            findViewById<TextView>(R.id.mapEventCategory).text =
                getString(R.string.map_selected_category, event.category)
            findViewById<TextView>(R.id.mapEventTitle).text = event.title
            findViewById<TextView>(R.id.mapEventLocation).text = event.location
            findViewById<TextView>(R.id.mapEventDate).text =
                getString(R.string.map_event_datetime, event.date, event.time)
            markers.forEachIndexed { index, marker ->
                // Keep labels visible so colour is never the only category cue.
                marker.alpha = if (index == selectedIndex) 1f else 0.75f
                marker.contentDescription = getString(
                    if (index == selectedIndex) R.string.map_marker_selected else R.string.map_marker,
                    events[index].category, events[index].title)
            }
        }

        fun applyFilter() {
            markers.forEachIndexed { index, marker ->
                marker.visibility = if (categoryFilter == 0 || categoryFilter == index + 1)
                    View.VISIBLE else View.GONE
            }
            if (categoryFilter != 0) selectedIndex = categoryFilter - 1
            updatePreview()
        }

        markers.forEachIndexed { index, marker ->
            marker.setOnClickListener {
                selectedIndex = index
                updatePreview()
            }
        }
        applyFilter()

        findViewById<FloatingActionButton>(R.id.mapFilterButton).setOnClickListener {
            val options = arrayOf(getString(R.string.filter_all_markers),
                getString(R.string.filter_outdoors), getString(R.string.filter_food),
                getString(R.string.filter_music))
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.map_filter_title)
                .setSingleChoiceItems(options, categoryFilter) { dialog, which ->
                    categoryFilter = which
                    applyFilter()
                    dialog.dismiss()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }

        findViewById<FloatingActionButton>(R.id.currentLocationButton).setOnClickListener {
            Snackbar.make(it, R.string.demo_location_message, Snackbar.LENGTH_LONG).show()
        }

        findViewById<MaterialButton>(R.id.mapViewQuestButton).setOnClickListener {
            val event = events[selectedIndex]
            startActivity(Intent(this, EventDetailsActivity::class.java).apply {
                putExtra("event_id", event.id)
                putExtra("event_title", event.title)
                putExtra("event_date", event.date)
                putExtra("event_location", event.location)
                putExtra("event_category", event.category)
                putExtra("event_image", event.imageResId)
                putExtra("event_time", event.time)
                putExtra("event_cost", event.entryCost)
                putExtra("event_start", event.startsAt)
                putExtra("event_end", event.endsAt)
            })
        }

        val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNavigation.selectedItemId = R.id.nav_map
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_explore -> { finish(); true }
                R.id.nav_map -> true
                R.id.nav_saved -> {
                    Snackbar.make(bottomNavigation, R.string.quest_log_coming_soon, Snackbar.LENGTH_SHORT).show()
                    false
                }
                R.id.nav_profile -> {
                    Snackbar.make(bottomNavigation, R.string.profile_coming_soon, Snackbar.LENGTH_SHORT).show()
                    false
                }
                else -> false
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("selected_marker", selectedIndex)
        outState.putInt("map_category", categoryFilter)
        super.onSaveInstanceState(outState)
    }
}


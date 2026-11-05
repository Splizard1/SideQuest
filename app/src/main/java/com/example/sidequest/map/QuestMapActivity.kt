package com.example.sidequest.map

import com.example.sidequest.R
import com.example.sidequest.events.Event
import com.example.sidequest.events.TicketmasterPreviewViewModel
import com.example.sidequest.location.SearchLocationController
import com.example.sidequest.navigation.eventDetailsIntent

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

class QuestMapActivity : AppCompatActivity() {
    private lateinit var eventModel: TicketmasterPreviewViewModel
    private var events: List<Event> = emptyList()
    private var visibleEvents: List<Event> = emptyList()
    private var categories: List<String> = listOf("")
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
            val event = visibleEvents.getOrNull(selectedIndex)
            findViewById<View>(R.id.selectedEventCard).visibility =
                if (event == null) View.GONE else View.VISIBLE
            findViewById<TextView>(R.id.mapEventTitle).text = event?.title.orEmpty()
            findViewById<TextView>(R.id.mapEventCategory).text =
                event?.let { getString(R.string.map_selected_category, it.category) }.orEmpty()
            findViewById<TextView>(R.id.mapEventLocation).text = event?.location.orEmpty()
            findViewById<TextView>(R.id.mapEventDate).text =
                event?.let { getString(R.string.map_event_datetime, it.date, it.time) }.orEmpty()
            markers.forEachIndexed { index, marker ->
                val markerEvent = visibleEvents.getOrNull(index)
                marker.visibility = if (markerEvent == null) View.GONE else View.VISIBLE
                marker.text = markerEvent?.category.orEmpty()
                marker.alpha = if (index == selectedIndex) 1f else 0.75f
                marker.contentDescription = markerEvent?.let {
                    getString(if (index == selectedIndex) R.string.map_marker_selected
                        else R.string.map_marker, it.category, it.title)
                }
            }
        }
        fun applyFilter() {
            val category = categories.getOrElse(categoryFilter) { "" }
            // Only three schematic marker slots exist in the current placeholder design.
            visibleEvents = events.filter { category.isEmpty() || it.category == category }.take(3)
            selectedIndex = selectedIndex.coerceIn(0, (visibleEvents.size - 1).coerceAtLeast(0))
            updatePreview()
        }
        markers.forEachIndexed { index, marker ->
            marker.setOnClickListener {
                selectedIndex = index
                updatePreview()
            }
        }
        findViewById<FloatingActionButton>(R.id.mapFilterButton).setOnClickListener {
            val options = categories.map {
                it.ifEmpty { getString(R.string.filter_all_markers) }
            }.toTypedArray()
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.map_filter_title)
                .setSingleChoiceItems(options, categoryFilter.coerceIn(options.indices)) { dialog, which ->
                    categoryFilter = which
                    selectedIndex = 0
                    applyFilter()
                    dialog.dismiss()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
        val model = androidx.lifecycle.ViewModelProvider(this)[TicketmasterPreviewViewModel::class.java]
        eventModel = model
        val locationControls = SearchLocationController(this, model)
        model.preview.observe(this) { result ->
            events = result.events
            categories = listOf("") + events.map { it.category }.distinct().sorted()
            categoryFilter = categoryFilter.coerceIn(categories.indices)
            applyFilter()
            if (result.error != null) {
                Snackbar.make(findViewById(R.id.mapToolbar), result.error, Snackbar.LENGTH_LONG)
                    .setAction(R.string.ticketmaster_retry) { model.retry() }.show()
            }
        }
        updatePreview()
        model.load()

        findViewById<FloatingActionButton>(R.id.currentLocationButton).setOnClickListener {
            locationControls.requestCurrentLocation()
        }

        findViewById<MaterialButton>(R.id.mapViewQuestButton).setOnClickListener {
            visibleEvents.getOrNull(selectedIndex)?.let {
                startActivity(eventDetailsIntent(this, it))
            }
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

    override fun onStart() {
        super.onStart()
        if (::eventModel.isInitialized) eventModel.refreshSettings()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("selected_marker", selectedIndex)
        outState.putInt("map_category", categoryFilter)
        super.onSaveInstanceState(outState)
    }
}


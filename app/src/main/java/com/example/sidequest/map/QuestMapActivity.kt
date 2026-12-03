package com.example.sidequest.map

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import com.example.sidequest.accessibility.SideQuestActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.sidequest.R
import com.example.sidequest.events.Event
import com.example.sidequest.events.TicketmasterPreview
import com.example.sidequest.events.TicketmasterPreviewViewModel
import com.example.sidequest.location.EventSearchSettings
import com.example.sidequest.location.SearchLocationController
import com.example.sidequest.navigation.eventDetailsIntent
import com.example.sidequest.saved.SavedQuestsActivity
import com.example.sidequest.navigation.openMainTab
import android.content.Intent
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.Circle
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.gms.maps.model.Dash
import com.google.android.gms.maps.model.Gap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import kotlin.math.ln
import androidx.core.view.isVisible

class QuestMapActivity : SideQuestActivity() {
    private lateinit var eventModel: TicketmasterPreviewViewModel
    private var map: GoogleMap? = null
    private var radiusCircle: Circle? = null
    private var displayedArea: EventSearchSettings? = null
    private var events: List<Event> = emptyList()
    private var selectedEventId: String? = null
    private val markers = mutableListOf<Marker>()
    private val markerEvents = mutableMapOf<String, List<Event>>()
    private val markerIcons by lazy { QuestMarkerIcons(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quest_map)
        eventModel = ViewModelProvider(this)[TicketmasterPreviewViewModel::class.java]
        selectedEventId = savedInstanceState?.getString("selected_event")
        supportFragmentManager.setFragmentResultListener(VenueEventsBottomSheet.RESULT, this) { _, result ->
            events.firstOrNull { it.id == result.getString(VenueEventsBottomSheet.EVENT_ID) }
                ?.let { selectEvent(it) }
        }
        val locationControls = SearchLocationController(this, eventModel)
        val dateControls = com.example.sidequest.explore.EventDateFilterController(this, eventModel)
        val filterControls = com.example.sidequest.explore.QuestFilterSheetController(
            this, eventModel, locationControls, dateControls, R.string.map_filter_done)
        val previewCard = findViewById<View>(R.id.selectedEventCard)

        // Keep the selected pin above the floating card.
        previewCard.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateMapPadding() }
        findViewById<MaterialButton>(R.id.mapViewQuestButton).setOnClickListener {
            events.firstOrNull { it.id == selectedEventId }?.let {
                startActivity(eventDetailsIntent(this, it))
            }
        }

        val fragment = supportFragmentManager.findFragmentById(R.id.googleMapContainer)
            as SupportMapFragment
        fragment.getMapAsync { googleMap ->
            map = googleMap
            // A flat atlas presentation suits the journal theme better than modern 3D buildings.
            googleMap.isBuildingsEnabled = false
            googleMap.setIndoorEnabled(false)

            val style = MapStyleOptions.loadRawResourceStyle(this, R.raw.quest_map_style)
            if (!googleMap.setMapStyle(style)) {
                Log.w("QuestMap", "Custom map styling was rejected - using the default map.")
            }
            googleMap.uiSettings.isMapToolbarEnabled = false
            googleMap.uiSettings.isMyLocationButtonEnabled = false
            googleMap.setOnMarkerClickListener { marker ->
                val choices = markerEvents[marker.id].orEmpty()
                if (choices.size == 1) selectEvent(choices.single())
                else if (choices.isNotEmpty()) {
                    // Image cards make the available choices clear and keep long lists scrollable.
                    if (supportFragmentManager.findFragmentByTag(VenueEventsBottomSheet.TAG) == null) {
                        VenueEventsBottomSheet.newInstance(choices)
                            .show(supportFragmentManager, VenueEventsBottomSheet.TAG)
                    }
                }
                true // Use our own card instead of Google's default information window.
            }
            googleMap.setOnMapClickListener { hidePreview() }
            updateSearchArea(recentre = savedInstanceState == null)
            renderMarkers()
        }

        findViewById<FloatingActionButton>(R.id.mapFilterButton).setOnClickListener {
            filterControls.show()
        }
        findViewById<FloatingActionButton>(R.id.currentLocationButton).setOnClickListener {
            locationControls.requestCurrentLocation { updateSearchArea(recentre = true) }
        }
        findViewById<MaterialButton>(R.id.mapLoadMoreButton).setOnClickListener {
            eventModel.loadMore()
        }

        eventModel.preview.observe(this) { result ->
            if (displayedArea != eventModel.settings) updateSearchArea(recentre = true)
            if (events != result.events) {
                events = result.events
                renderMarkers()
            }
            updateStatus(result)
        }

        val filterSource = savedInstanceState ?: intent.extras
        val dates = if (filterSource?.containsKey("date_first") == true)
            com.example.sidequest.events.EventDateRange(filterSource.getLong("date_first"),
                filterSource.getLong("date_last")) else eventModel.dateRange
        eventModel.updateFilters(
            filterSource?.getString("search_keyword") ?: eventModel.keyword,
            filterSource?.getString("category_name") ?: eventModel.selectedCategory, dates)
        eventModel.load()

        val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNavigation.selectedItemId = R.id.nav_map
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_explore -> { openMainTab(this, com.example.sidequest.explore.MainActivity::class.java); true }
                R.id.nav_map -> true
                R.id.nav_saved -> {
                    openMainTab(this, SavedQuestsActivity::class.java)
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

    private fun renderMarkers() {
        val googleMap = map ?: return
        // Remove pins only: map.clear() would also remove our search-radius circle.
        markers.forEach { it.remove() }
        markers.clear()
        markerEvents.clear()
        groupEventsForMap(events).forEach { group ->
            val event = group.first()
            val marker = googleMap.addMarker(MarkerOptions()
                .position(LatLng(event.latitude!!, event.longitude!!))
                .title(if (group.size == 1) event.title
                    else getString(R.string.map_shared_venue, group.size))
                .snippet(event.location)
                // The shield tip, rather than its centre, sits at the venue coordinate.
                .anchor(0.5f, 53f / 56f)
                .icon(markerIcons.icon(event.category, group.size,
                    group.any { it.id == selectedEventId })))
            if (marker != null) {
                markers.add(marker)
                markerEvents[marker.id] = group
            }
        }
        val selected = events.firstOrNull { it.id == selectedEventId && it.hasCoordinates }
        if (selected != null) selectEvent(selected, moveCamera = false) else hidePreview()
    }

    private fun selectEvent(event: Event, moveCamera: Boolean = true) {
        selectedEventId = event.id
        updateMarkerAppearance()
        findViewById<TextView>(R.id.mapEventCategory).text =
            getString(R.string.map_selected_category, event.category)
        findViewById<TextView>(R.id.mapEventTitle).text = event.title
        findViewById<TextView>(R.id.mapEventLocation).text = event.location
        findViewById<TextView>(R.id.mapEventDate).text =
            getString(R.string.map_event_datetime, event.date, event.time)
        findViewById<TextView>(R.id.mapEventCost).text = event.entryCost
        val card = findViewById<View>(R.id.selectedEventCard)
        card.visibility = View.VISIBLE
        card.post {
            if (isDestroyed) return@post
            updateMapPadding()
            if (moveCamera && event.hasCoordinates) {
                val update = CameraUpdateFactory.newLatLng(LatLng(event.latitude!!, event.longitude!!))
                if (com.example.sidequest.accessibility.AccessibilityPreferences.animationsEnabled(this))
                    map?.animateCamera(update)
                else map?.moveCamera(update)
            }
        }
    }

    private fun hidePreview() {
        selectedEventId = null
        updateMarkerAppearance()
        findViewById<View>(R.id.selectedEventCard).visibility = View.GONE
        updateMapPadding()
    }

    private fun updateMapPadding() {
        val card = findViewById<View>(R.id.selectedEventCard)
        val margin = (24 * resources.displayMetrics.density).toInt()
        map?.setPadding(0, 0, 0, if (card.isVisible) card.height + margin else 0)
    }

    private fun updateMarkerAppearance() {
        // Reuse cached images, save calls.
        markers.forEach { marker ->
            val group = markerEvents[marker.id].orEmpty()
            val event = group.firstOrNull() ?: return@forEach
            val selected = group.any { it.id == selectedEventId }
            marker.setIcon(markerIcons.icon(event.category, group.size, selected))
            marker.zIndex = if (selected) 2f else 1f
        }
    }

    private fun updateStatus(result: TicketmasterPreview) {
        val settings = eventModel.settings
        val missing = events.count { !it.hasCoordinates }
        val status = when {
            result.loading -> getString(R.string.ticketmaster_loading)
            result.error != null -> getString(result.error)
            events.isEmpty() -> getString(R.string.ticketmaster_empty,
                settings.radiusMiles, settings.locationName)
            events.all { !it.hasCoordinates } -> getString(R.string.map_no_coordinates)
            else -> getString(R.string.map_events_status, settings.locationName,
                settings.radiusMiles, events.size, result.totalEvents) +
                if (missing > 0) "\n" + getString(R.string.map_events_unmapped, missing) else ""
        }
        findViewById<TextView>(R.id.mapStatus).text = status +
            (result.notice?.takeIf { result.error == null && !result.loading }?.let { "\n" + getString(it) } ?: "")
        findViewById<MaterialButton>(R.id.mapLoadMoreButton).apply {
            visibility = if (result.hasMore || result.error != null || result.notice != null) View.VISIBLE else View.GONE
            isEnabled = !result.loading && !result.loadingMore
            setText(when {
                result.error != null || result.notice != null -> R.string.ticketmaster_retry
                result.loadingMore -> R.string.loading_more_events
                else -> R.string.load_more_events
            })
            setOnClickListener {
                if (result.error != null || result.notice != null) eventModel.retry()
                // A community cache/error notice should not prevent paging through API events.
                if (result.hasMore && result.ticketmasterError == null) eventModel.loadMore()
            }
        }
    }

    private fun updateSearchArea(recentre: Boolean) {
        val googleMap = map ?: return
        val settings = eventModel.settings
        val centre = LatLng(settings.latitude, settings.longitude)
        displayedArea = settings
        radiusCircle?.remove()
        radiusCircle = googleMap.addCircle(CircleOptions()
            .center(centre)
            .radius(settings.radiusMiles * 1609.344)
            .strokeColor(ContextCompat.getColor(this, R.color.antique_gold))
            .strokeWidth(2 * resources.displayMetrics.density)
            .strokePattern(listOf(Dash(8 * resources.displayMetrics.density),
                Gap(5 * resources.displayMetrics.density)))
            .fillColor(0x06C59A48))
        if (recentre) {
            val zoom = (12.0 - ln(settings.radiusMiles / 5.0) / ln(2.0)).toFloat()
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(centre, zoom))
        }
        eventModel.preview.value?.let { updateStatus(it) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("apply_explore_filters", false)) {
            val dates = if (intent.hasExtra("date_first")) com.example.sidequest.events.EventDateRange(
                intent.getLongExtra("date_first", 0), intent.getLongExtra("date_last", 0)) else null
            // Apply all filters together, including a cleared date range, with one API request.
            eventModel.updateFilters(intent.getStringExtra("search_keyword").orEmpty(),
                intent.getStringExtra("category_name").orEmpty(), dates)
        }
    }

    override fun onStart() {
        super.onStart()
        findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId = R.id.nav_map
        if (::eventModel.isInitialized) eventModel.refreshSettings()
    }

    override fun onStop() {
        if (::eventModel.isInitialized) eventModel.stopCommunityFeed()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("selected_event", selectedEventId)
        outState.putString("search_keyword", eventModel.keyword)
        outState.putString("category_name", eventModel.selectedCategory)
        eventModel.dateRange?.let {
            outState.putLong("date_first", it.firstDay)
            outState.putLong("date_last", it.lastDay)
        }
        super.onSaveInstanceState(outState)
    }
}


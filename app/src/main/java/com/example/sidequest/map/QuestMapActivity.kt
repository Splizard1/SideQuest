package com.example.sidequest.map

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.sidequest.R
import com.example.sidequest.events.TicketmasterPreviewViewModel
import com.example.sidequest.location.EventSearchSettings
import com.example.sidequest.location.SearchLocationController
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.Circle
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.gms.maps.model.LatLng
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import androidx.core.content.ContextCompat
import kotlin.math.ln

/** First real-map step: display the chosen area; event markers are added separately. */
class QuestMapActivity : AppCompatActivity() {
    private lateinit var eventModel: TicketmasterPreviewViewModel
    private var map: GoogleMap? = null
    private var radiusCircle: Circle? = null
    private var displayedArea: EventSearchSettings? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quest_map)
        eventModel = ViewModelProvider(this)[TicketmasterPreviewViewModel::class.java]
        val locationControls = SearchLocationController(this, eventModel)

        // getMapAsync waits until the SDK supplies a usable map. Do not access it before this.
        val fragment = supportFragmentManager.findFragmentById(R.id.googleMapContainer)
            as SupportMapFragment
        fragment.getMapAsync { googleMap ->
            map = googleMap
            googleMap.uiSettings.isMapToolbarEnabled = false
            googleMap.uiSettings.isMyLocationButtonEnabled = false
            // Keep the SDK's compass and gestures. Our own button requests approximate location.
            updateSearchArea(recentre = savedInstanceState == null)
        }

        findViewById<FloatingActionButton>(R.id.mapFilterButton).setOnClickListener {
            locationControls.showDialog()
        }
        findViewById<FloatingActionButton>(R.id.currentLocationButton).setOnClickListener {
            locationControls.requestCurrentLocation {
                updateSearchArea(recentre = true)
            }
        }

        // A location/radius change is shared with Explore and recentres the map.
        // No initial event fetch is needed until we connect event markers in the next step.
        eventModel.preview.observe(this) {
            if (displayedArea != eventModel.settings) updateSearchArea(recentre = true)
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

    private fun updateSearchArea(recentre: Boolean) {
        val googleMap = map ?: return
        val settings = eventModel.settings
        val centre = LatLng(settings.latitude, settings.longitude)
        displayedArea = settings
        findViewById<TextView>(R.id.mapStatus).text =
            getString(R.string.map_search_area, settings.locationName, settings.radiusMiles)

        // This circle is the actual search radius, rather than an illustrative map marker.
        radiusCircle?.remove()
        radiusCircle = googleMap.addCircle(CircleOptions()
            .center(centre)
            .radius(settings.radiusMiles * 1609.344)
            .strokeColor(ContextCompat.getColor(this, R.color.forest_green))
            .strokeWidth(3f)
            .fillColor(0x18244B3C))

        if (recentre) {
            // A larger radius needs a wider camera view. Users can pan and zoom freely afterwards.
            val zoom = (12.0 - ln(settings.radiusMiles / 5.0) / ln(2.0)).toFloat()
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(centre, zoom))
        }
    }

    override fun onStart() {
        super.onStart()
        if (::eventModel.isInitialized) eventModel.refreshSettings()
    }
}


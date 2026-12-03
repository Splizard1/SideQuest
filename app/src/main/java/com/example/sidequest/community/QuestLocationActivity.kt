package com.example.sidequest.community

import android.content.Intent
import android.location.Geocoder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.sidequest.accessibility.SideQuestActivity
import com.example.sidequest.R
import com.example.sidequest.location.EventSearchPreferences
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.Circle
import com.google.android.gms.maps.model.CircleOptions
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import java.util.Locale
import java.util.concurrent.Executors

/** Select a venue or event-search centre without requiring device-location permission. */
class QuestLocationActivity : SideQuestActivity() {
    private var map: GoogleMap? = null
    private var marker: Marker? = null
    private var selected: LatLng? = null
    private var searchCircle: Circle? = null
    private var searchArea = false
    private var radiusMiles = 25
    private val worker = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private var destroyed = false
    private var generation = 0
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quest_location)
        searchArea = intent.getBooleanExtra("search_area", false)
        radiusMiles = intent.getIntExtra("radius", 25).coerceIn(1, 100)
        findViewById<MaterialToolbar>(R.id.communityToolbar).setNavigationOnClickListener { finish() }
        val input = findViewById<TextInputEditText>(R.id.venueSearchInput)
        if (savedInstanceState == null) input.setText(intent.getStringExtra("address"))
        val source = savedInstanceState ?: intent.extras
        if (source?.containsKey("latitude") == true && source.containsKey("longitude")) {
            selected = LatLng(source.getDouble("latitude"), source.getDouble("longitude"))
        }
        val confirm = findViewById<MaterialButton>(R.id.confirmVenueButton)
        if (searchArea) {
            findViewById<MaterialToolbar>(R.id.communityToolbar).setTitle(R.string.location_map_title)
            // This mode chooses a search locoation, address suggestions remain in the location dialog.
            findViewById<View>(R.id.venueSearchInputLayout).visibility = View.GONE
            findViewById<View>(R.id.searchVenueButton).visibility = View.GONE
            findViewById<TextView>(R.id.locationPickerHelp).setText(R.string.location_map_help)
            confirm.setText(R.string.location_map_confirm)
        }
        confirm.isEnabled = selected != null
        confirm.setOnClickListener {
            selected?.let { point ->
                setResult(RESULT_OK, Intent().putExtra("latitude", point.latitude)
                    .putExtra("longitude", point.longitude).putExtra("radius", radiusMiles))
                finish()
            }
        }
        (supportFragmentManager.findFragmentById(R.id.venueMap) as SupportMapFragment).getMapAsync { ready ->
            map = ready
            ready.setMapStyle(com.google.android.gms.maps.model.MapStyleOptions.loadRawResourceStyle(
                this, R.raw.quest_map_style))
            ready.uiSettings.isMapToolbarEnabled = false
            val settings = EventSearchPreferences.read(this)
            val centre = selected ?: LatLng(settings.latitude, settings.longitude)
            val zoom = if (searchArea)
                (12.0 - kotlin.math.ln(radiusMiles / 5.0) / kotlin.math.ln(2.0)).toFloat()
                else if (selected == null) 11f else 16f
            ready.moveCamera(CameraUpdateFactory.newLatLngZoom(centre, zoom))
            selected?.let { place(it) }
            ready.setOnMapClickListener { place(it) }
            ready.setOnMarkerDragListener(object : GoogleMap.OnMarkerDragListener {
                override fun onMarkerDragStart(marker: Marker) = Unit
                override fun onMarkerDrag(marker: Marker) { searchCircle?.center = marker.position }
                override fun onMarkerDragEnd(marker: Marker) { place(marker.position) }
            })
            findViewById<View>(R.id.searchVenueButton).isEnabled = true
        }
        findViewById<MaterialButton>(R.id.searchVenueButton).setOnClickListener {
            val query = input.text?.toString()?.trim().orEmpty()
            if (query.length < 3) {
                input.error = getString(R.string.community_location_search_hint)
                return@setOnClickListener
            }
            val version = ++generation
            it.isEnabled = false
            worker.execute {
                @Suppress("DEPRECATION")
                val address = try { Geocoder(applicationContext, Locale.UK)
                    .getFromLocationName(query, 1)?.firstOrNull() } catch (_: Exception) { null }
                handler.post {
                    if (destroyed || version != generation) return@post
                    findViewById<View>(R.id.searchVenueButton).isEnabled = true
                    if (address == null || !address.hasLatitude() || !address.hasLongitude()) {
                        Snackbar.make(input, R.string.community_location_not_found, Snackbar.LENGTH_LONG).show()
                    } else {
                        val point = LatLng(address.latitude, address.longitude)
                        place(point)
                        val update = CameraUpdateFactory.newLatLngZoom(point, 16f)
                        if (com.example.sidequest.accessibility.AccessibilityPreferences.animationsEnabled(this))
                            map?.animateCamera(update)
                        else map?.moveCamera(update)
                    }
                }
            }
        }
    }
    private fun place(point: LatLng) {
        // A manual pin must not be overwritten by an older address lookup finishing later.
        generation++
        findViewById<View>(R.id.searchVenueButton).isEnabled = true
        selected = point
        marker?.remove()
        marker = map?.addMarker(MarkerOptions().position(point).draggable(searchArea)
            .title(getString(if (searchArea) R.string.location_map_pin else R.string.community_venue_pin)))
        if (searchArea) {
            searchCircle?.remove()
            searchCircle = map?.addCircle(CircleOptions().center(point).radius(radiusMiles * 1609.344)
                .strokeColor(ContextCompat.getColor(this, R.color.antique_gold))
                .strokeWidth(2 * resources.displayMetrics.density).fillColor(0x16C59A48))
        }
        findViewById<View>(R.id.confirmVenueButton).isEnabled = true
    }
    override fun onSaveInstanceState(outState: Bundle) {
        selected?.let { outState.putDouble("latitude", it.latitude); outState.putDouble("longitude", it.longitude) }
        super.onSaveInstanceState(outState)
    }
    override fun onDestroy() {
        destroyed = true; generation++
        handler.removeCallbacksAndMessages(null); worker.shutdownNow()
        super.onDestroy()
    }
}

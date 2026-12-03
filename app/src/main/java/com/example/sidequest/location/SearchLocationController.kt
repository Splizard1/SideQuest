package com.example.sidequest.location

import com.example.sidequest.R
import com.example.sidequest.events.TicketmasterPreviewViewModel

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.slider.Slider
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.Future
import androidx.appcompat.widget.AppCompatRadioButton

/**
 * Reusable location controls for Explore and Map.
 */
class SearchLocationController(
    private val activity: AppCompatActivity,
    private val model: TicketmasterPreviewViewModel
) : DefaultLifecycleObserver {
    private val handler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var destroyed = false
    private var token: CancellationTokenSource? = null
    private var pendingLocation: (() -> Unit)? = null
    private var dialog: androidx.appcompat.app.AlertDialog? = null
    private val mapPicker = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (destroyed || result.resultCode != android.app.Activity.RESULT_OK) return@registerForActivityResult
        val data = result.data ?: return@registerForActivityResult
        val latitude = data.getDoubleExtra("latitude", Double.NaN)
        val longitude = data.getDoubleExtra("longitude", Double.NaN)
        val radius = data.getIntExtra("radius", model.settings.radiusMiles)
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0 || radius !in 1..100)
            return@registerForActivityResult
        model.updateSettings(EventSearchSettings(
            activity.getString(R.string.location_map_point_name, latitude, longitude),
            latitude, longitude, radius))
    }
    private val permission = activity.registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingLocation
        pendingLocation = null
        if (granted) pending?.invoke() else message(R.string.location_denied)
    }

    init { activity.lifecycle.addObserver(this) }

    fun showDialog() {
        if (dialog?.isShowing == true) return
        val content = activity.layoutInflater.inflate(R.layout.dialog_event_location, null)
        val input = content.findViewById<TextInputEditText>(R.id.searchLocationInput)
        val inputLayout = content.findViewById<TextInputLayout>(R.id.searchLocationInputLayout)
        val slider = content.findViewById<Slider>(R.id.searchRadiusSlider)
        val radiusLabel = content.findViewById<TextView>(R.id.searchRadiusLabel)
        val feedback = content.findViewById<TextView>(R.id.locationFeedback)
        val current = content.findViewById<MaterialButton>(R.id.useDeviceLocationButton)
        val progress = content.findViewById<View>(R.id.locationSearchProgress)
        val matches = content.findViewById<RadioGroup>(R.id.locationMatches)
        val selection = content.findViewById<TextView>(R.id.locationSelection)
        val original = model.settings
        var selected: EventSearchSettings? = original
        var version = 0
        var lookup: Future<*>? = null
        var debounce: Runnable? = null
        var timeout: Runnable? = null
        input.setText(original.locationName)
        selection.text = activity.getString(R.string.location_selected, original.locationName)
        slider.value = original.radiusMiles.toFloat()
        fun updateLabel() {
            radiusLabel.text = activity.getString(R.string.search_radius_value, slider.value.toInt())
        }
        updateLabel()
        slider.addOnChangeListener { _, _, _ -> updateLabel() }

        val window = MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.change_search_location)
            .setView(content)
            .setPositiveButton(R.string.search_events_action, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        dialog = window
        // Cancelling the dialog must not apply a device fix that arrives afterwards.
        window.setOnDismissListener {
            version++
            debounce?.let(handler::removeCallbacks)
            timeout?.let(handler::removeCallbacks)
            lookup?.cancel(true)
            pendingLocation = null
            token?.cancel()
            token = null
        }
        window.setOnShowListener {
            val search = window.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
            fun clearLookup() {
                version++
                debounce?.let(handler::removeCallbacks)
                timeout?.let(handler::removeCallbacks)
                lookup?.cancel(true)
                progress.visibility = View.GONE
            }
            fun findMatches() {
                clearLookup()
                pendingLocation = null
                token?.cancel()
                token = null
                current.isEnabled = true
                inputLayout.error = null
                val query = input.text?.toString()?.trim().orEmpty()
                if (query.length < 3) {
                    feedback.setText(R.string.location_type_more)
                    return
                }
                selected = null
                search.isEnabled = false
                matches.removeAllViews()
                selection.setText(R.string.location_no_selection)
                if (!Geocoder.isPresent()) {
                    feedback.setText(R.string.location_geocoder_unavailable)
                    return
                }
                val requestVersion = version
                progress.visibility = View.VISIBLE
                feedback.setText(R.string.location_searching)

                timeout = Runnable {
                    if (!destroyed && window.isShowing && version == requestVersion) {
                        clearLookup()
                        feedback.setText(R.string.location_lookup_failed)
                    }
                }.also { handler.postDelayed(it, 12_000) }
                lookup = worker.submit {
                    @Suppress("DEPRECATION")
                    val addresses = try {
                        Geocoder(activity.applicationContext, Locale.UK)
                            .getFromLocationName("$query, United Kingdom", 5).orEmpty()
                    } catch (_: Exception) { null }
                    val candidates = addresses?.mapNotNull { address ->
                        LocationSuggestion.fromAddress(address)
                    }?.distinctBy { Triple(it.label, it.latitude, it.longitude) }.orEmpty()
                    handler.post {
                        if (!destroyed && window.isShowing && version == requestVersion) {
                            timeout?.let(handler::removeCallbacks)
                            progress.visibility = View.GONE
                            feedback.setText(when {
                                addresses == null -> R.string.location_lookup_failed
                                candidates.isEmpty() -> R.string.location_not_found
                                else -> R.string.location_choose_match
                            })
                            candidates.forEach { place ->
                                val option = AppCompatRadioButton(activity).apply {
                                    id = View.generateViewId()
                                    text = place.label
                                    minHeight = (48 * resources.displayMetrics.density).toInt()
                                    setPadding(paddingLeft, 8, paddingRight, 8)
                                    setTextColor(ContextCompat.getColor(activity, R.color.dark_ink))
                                }
                                matches.addView(option, RadioGroup.LayoutParams(
                                    RadioGroup.LayoutParams.MATCH_PARENT, RadioGroup.LayoutParams.WRAP_CONTENT))
                                option.setOnCheckedChangeListener { _, checked ->
                                    if (checked) {
                                        selected = EventSearchSettings(place.label, place.latitude,
                                            place.longitude, slider.value.toInt())
                                        selection.text = activity.getString(R.string.location_selected, place.label)
                                        search.isEnabled = true
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // repeat typing rather than issuing a network lookup for each keystroke.
            input.doAfterTextChanged {
                clearLookup()
                // Editing the query also abandons any outstanding device-location request.
                pendingLocation = null
                token?.cancel()
                token = null
                current.isEnabled = true
                selected = null
                search.isEnabled = false
                matches.removeAllViews()
                selection.setText(R.string.location_no_selection)
                val query = it?.toString()?.trim().orEmpty()
                feedback.setText(R.string.location_type_more)
                if (query.length >= 3) {
                    feedback.setText(R.string.location_suggestions_pending)
                    debounce = Runnable { findMatches() }.also { handler.postDelayed(it, 650) }
                }
            }
            current.setOnClickListener {
                clearLookup()
                matches.removeAllViews()
                current.isEnabled = false
                requestCurrentLocation(slider.value.toInt()) { window.dismiss() }
            }
            content.findViewById<MaterialButton>(R.id.chooseSearchPointButton).setOnClickListener {
                val centre = selected ?: original
                val radius = slider.value.toInt()
                window.dismiss()
                mapPicker.launch(Intent(activity,
                    com.example.sidequest.community.QuestLocationActivity::class.java).apply {
                    putExtra("search_area", true)
                    putExtra("latitude", centre.latitude)
                    putExtra("longitude", centre.longitude)
                    putExtra("radius", radius)
                })
            }
            search.setOnClickListener {
                selected?.let { place ->
                    model.updateSettings(place.copy(radiusMiles = slider.value.toInt()))
                    window.dismiss()
                }
            }
        }
        window.show()
    }

    fun requestCurrentLocation(radius: Int = model.settings.radiusMiles, onSuccess: () -> Unit = {}) {
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            pendingLocation = { requestCurrentLocation(radius, onSuccess) }
            permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            return
        }
        token?.cancel()
        val cancellation = CancellationTokenSource()
        token = cancellation
        message(R.string.location_searching)
        val timeout = Runnable {
            if (token === cancellation && !destroyed) {
                token = null
                cancellation.cancel()
                message(R.string.location_unavailable)
            }
        }
        handler.postDelayed(timeout, 20_000)
        try {
            // Unlike lastLocation, this can obtain a fresh fix if there is no suitable cached one.
            LocationServices.getFusedLocationProviderClient(activity)
                .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token)
                .addOnCompleteListener { task ->
                    handler.removeCallbacks(timeout)
                    if (destroyed || token !== cancellation) return@addOnCompleteListener
                    token = null
                    val location = if (task.isSuccessful) task.result else null
                    if (location == null) message(R.string.location_unavailable)
                    else {
                        model.updateSettings(EventSearchSettings(
                            activity.getString(R.string.location_current),
                            location.latitude, location.longitude, radius))
                        onSuccess()
                    }
                }
        } catch (_: SecurityException) {
            handler.removeCallbacks(timeout)
            token = null
            message(R.string.location_denied)
        }
    }

    private fun message(resource: Int) {
        if (destroyed) return
        val openDialog = dialog
        if (openDialog?.isShowing == true) {
            openDialog.findViewById<TextView>(R.id.locationFeedback)?.setText(resource)
            openDialog.findViewById<View>(R.id.locationSearchProgress)?.visibility =
                if (resource == R.string.location_searching) View.VISIBLE else View.GONE
            openDialog.findViewById<View>(R.id.useDeviceLocationButton)?.isEnabled =
                resource != R.string.location_searching
        } else {
            Snackbar.make(activity.findViewById(android.R.id.content),
                resource, Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        destroyed = true
        pendingLocation = null
        token?.cancel()
        dialog?.dismiss()
        handler.removeCallbacksAndMessages(null)
        worker.shutdownNow()
    }
}

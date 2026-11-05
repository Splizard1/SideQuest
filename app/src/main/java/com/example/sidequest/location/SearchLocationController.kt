package com.example.sidequest.location

import com.example.sidequest.R
import com.example.sidequest.events.TicketmasterPreviewViewModel

import android.Manifest
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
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
        val original = model.settings
        input.setText(original.locationName)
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
            pendingLocation = null
            token?.cancel()
            token = null
        }
        window.setOnShowListener {
            val search = window.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
            fun busy(value: Boolean) {
                search.isEnabled = !value
                current.isEnabled = !value
                input.isEnabled = !value
                slider.isEnabled = !value
            }
            current.setOnClickListener {
                requestCurrentLocation(slider.value.toInt()) { window.dismiss() }
            }
            search.setOnClickListener {
                inputLayout.error = null
                val query = input.text?.toString()?.trim().orEmpty()
                val radius = slider.value.toInt()
                if (query.isBlank()) {
                    inputLayout.error = activity.getString(R.string.location_not_found)
                    return@setOnClickListener
                }
                // Changing just the radius needs no geocoding request.
                if (query == original.locationName) {
                    model.updateSettings(original.copy(radiusMiles = radius))
                    window.dismiss()
                    return@setOnClickListener
                }
                if (!Geocoder.isPresent()) {
                    feedback.setText(R.string.location_geocoder_unavailable)
                    return@setOnClickListener
                }
                busy(true)
                feedback.setText(R.string.location_searching)
                // Geocoding may use the network. Keep the synchronous compatibility API off the UI thread.
                worker.execute {
                    @Suppress("DEPRECATION")
                    val address = try {
                        Geocoder(activity.applicationContext, Locale.UK)
                            .getFromLocationName("$query, United Kingdom", 5)
                            ?.firstOrNull { it.countryCode == "GB" && it.hasLatitude() && it.hasLongitude() }
                    } catch (_: Exception) { null }
                    handler.post {
                        if (!destroyed && window.isShowing) {
                            busy(false)
                            if (address == null) feedback.setText(R.string.location_not_found)
                            else {
                                model.updateSettings(EventSearchSettings(
                                    query, address.latitude, address.longitude, radius))
                                window.dismiss()
                            }
                        }
                    }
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

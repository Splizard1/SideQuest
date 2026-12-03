package com.example.sidequest.location

import android.location.Address

/** Keep the geocoder's resolved address visible rather than reusing unverified input. */
data class LocationSuggestion(val label: String, val latitude: Double, val longitude: Double) {
    companion object {
        fun fromAddress(address: Address): LocationSuggestion? {
            if (!address.hasLatitude() || !address.hasLongitude()) return null
            val label = address.getAddressLine(0)?.takeIf { it.isNotBlank() }
                ?: listOfNotNull(address.featureName, address.locality, address.subAdminArea,
                    address.adminArea, address.postalCode, address.countryName)
                    .filter { it.isNotBlank() }.distinct().joinToString(", ")
            return fromResult(label, address.countryCode, address.latitude, address.longitude)
        }

        internal fun fromResult(label: String, country: String?, latitude: Double,
            longitude: Double): LocationSuggestion? {
            if (country != "GB" || label.isBlank() || !latitude.isFinite() || !longitude.isFinite() ||
                latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null
            return LocationSuggestion(label.trim(), latitude, longitude)
        }
    }
}

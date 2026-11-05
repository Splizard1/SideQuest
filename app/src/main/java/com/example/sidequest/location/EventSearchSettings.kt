package com.example.sidequest.location

/**
 * The area we want Ticketmaster to search.
 */
data class EventSearchSettings(
    val locationName: String = "Swansea",
    val latitude: Double = 51.6214,
    val longitude: Double = -3.9436,
    val radiusMiles: Int = 25
) {
    init {
        require(latitude.isFinite() && latitude in -90.0..90.0) { "Invalid latitude" }
        require(longitude.isFinite() && longitude in -180.0..180.0) { "Invalid longitude" }
        require(radiusMiles in 1..100) { "Choose a radius between 1 and 100 miles" }
    }
}

package com.example.sidequest.location

import org.junit.Assert.*
import org.junit.Test

class LocationSuggestionTest {
    @Test fun keepsResolvedAddressAndCoordinatesTogether() {
        val place = LocationSuggestion.fromResult("  Swansea, UK  ", "GB", 51.62, -3.94)!!
        assertEquals("Swansea, UK", place.label)
        assertEquals(51.62, place.latitude, 0.0)
        assertEquals(-3.94, place.longitude, 0.0)
    }

    @Test fun rejectsForeignUnlabelledOrInvalidResults() {
        assertNull(LocationSuggestion.fromResult("Paris", "FR", 48.85, 2.35))
        assertNull(LocationSuggestion.fromResult("Unknown", null, 51.62, -3.94))
        assertNull(LocationSuggestion.fromResult(" ", "GB", 51.62, -3.94))
        assertNull(LocationSuggestion.fromResult("Invalid", "GB", Double.NaN, -3.94))
        assertNull(LocationSuggestion.fromResult("Invalid", "GB", 91.0, -3.94))
        assertNull(LocationSuggestion.fromResult("Invalid", "GB", 51.62, 181.0))
    }
}

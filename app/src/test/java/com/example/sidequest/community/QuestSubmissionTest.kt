package com.example.sidequest.community

import org.junit.Assert.*
import org.junit.Test

class QuestSubmissionTest {
    private val now = 1_900_000_000_000L
    private val valid = QuestSubmission(
        "Community board game night", "Join our community for a relaxed evening of board games.",
        "Community", now + 3_600_000, null, "Community Hall", "1 High Street, Swansea SA1 1AA",
        51.62, -3.94, true, "", "", true)

    @Test fun acceptsFreeQuestWithOptionalFieldsOmitted() {
        assertNull(valid.problem(now))
        assertEquals(0L, valid.pricePence())
    }

    @Test fun storesPriceInExactPenceWithoutFloatingPointRounding() {
        for ((input, expected) in listOf("12.34" to 1234L, "0.10" to 10L,
                "10000" to 1_000_000L, " 4.5 " to 450L)) {
            val paid = valid.copy(free = false, price = input)
            assertNull(paid.problem(now))
            assertEquals(expected, paid.pricePence())
        }
    }

    @Test fun rejectsInvalidPaidPricesAndDoesNotGuessZeroMeansFree() {
        for (input in listOf("", "0", "-1", "NaN", "1e3", "2.999", "10000.01", "£5")) {
            assertEquals(QuestSubmission.Problem.PRICE, valid.copy(free = false, price = input).problem(now))
        }
    }

    @Test fun rejectsMissingOrPastStartAndInvalidEnd() {
        assertEquals(QuestSubmission.Problem.START, valid.copy(startMillis = null).problem(now))
        assertEquals(QuestSubmission.Problem.START, valid.copy(startMillis = now).problem(now))
        assertEquals(QuestSubmission.Problem.END, valid.copy(endMillis = valid.startMillis).problem(now))
        assertNull(valid.copy(endMillis = valid.startMillis!! + 1).problem(now))
    }

    @Test fun requiresVenuePinAndValidCoordinates() {
        for ((latitude, longitude) in listOf(null to -3.94, 51.62 to null,
                Double.NaN to -3.94, 91.0 to -3.94, 51.62 to 181.0)) {
            assertEquals(QuestSubmission.Problem.LOCATION,
                valid.copy(latitude = latitude, longitude = longitude).problem(now))
        }
    }

    @Test fun validatesTitleDescriptionAndCategory() {
        assertEquals(QuestSubmission.Problem.TITLE, valid.copy(title = "    ").problem(now))
        assertEquals(QuestSubmission.Problem.TITLE, valid.copy(title = "a".repeat(121)).problem(now))
        assertEquals(QuestSubmission.Problem.DESCRIPTION, valid.copy(description = "Too short").problem(now))
        assertEquals(QuestSubmission.Problem.DESCRIPTION,
            valid.copy(description = "a".repeat(3001)).problem(now))
        assertEquals(QuestSubmission.Problem.CATEGORY, valid.copy(category = "Choose a category").problem(now))
        QuestSubmission.CATEGORIES.forEach { assertNull(valid.copy(category = it).problem(now)) }
    }

    @Test fun validatesVenueAndPublicDetailsConfirmation() {
        assertEquals(QuestSubmission.Problem.VENUE, valid.copy(venue = " ").problem(now))
        assertEquals(QuestSubmission.Problem.ADDRESS, valid.copy(address = " ").problem(now))
        assertEquals(QuestSubmission.Problem.CONSENT, valid.copy(confirmedPublicDetails = false).problem(now))
    }

    @Test fun acceptsOnlyValidHttpsBookingLinks() {
        assertNull(valid.copy(bookingUrl = "https://example.com/tickets?event=1").problem(now))
        for (url in listOf("http://example.com", "javascript:alert(1)", "example.com", "https://user:secret@example.com")) {
            assertEquals(QuestSubmission.Problem.URL, valid.copy(bookingUrl = url).problem(now))
        }
    }
}

package com.example.sidequest.events

/** A chip label need not be a top-level Ticketmaster segment. */
data class CategoryFilter(
    val segmentName: String? = null,
    val classificationName: String? = null
)

object TicketmasterCategories {
    // Curated choices, rather than every genre in Ticketmaster's catalogue.
    // Comedy is a genre, so it uses classificationName rather than segmentName.
    val filters: Map<String, CategoryFilter> = linkedMapOf(
        "" to CategoryFilter(),
        "Music" to CategoryFilter(segmentName = "Music"),
        "Comedy" to CategoryFilter(classificationName = "Comedy"),
        "Sports" to CategoryFilter(segmentName = "Sports"),
        "Arts & Theatre" to CategoryFilter(segmentName = "Arts & Theatre"),
        "Film" to CategoryFilter(segmentName = "Film"),
        "Other" to CategoryFilter(segmentName = "Miscellaneous")
    )
}

package com.example.sidequest.events

import com.google.gson.JsonObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Currency
import java.util.Locale

/** Converts Ticketmaster's nested JSON into simple fields XML cards need. */
object TicketmasterEventParser {
    fun parse(json: JsonObject): List<Event> =
        json.getAsJsonObject("_embedded")?.getAsJsonArray("events")?.mapNotNull { element ->
            val item = element.asJsonObject
            val id = item.text("id") ?: return@mapNotNull null
            val title = item.text("name") ?: return@mapNotNull null
            val start = item.getAsJsonObject("dates")?.getAsJsonObject("start")
            val venue = item.getAsJsonObject("_embedded")?.getAsJsonArray("venues")
                ?.firstOrNull()?.asJsonObject
            val classification = item.getAsJsonArray("classifications")
                ?.firstOrNull()?.asJsonObject?.getAsJsonObject("segment")
            // Coordinates belong to the venue. Invalid or missing values must not become (0, 0).
            val coordinates = venue?.getAsJsonObject("location")
            val latitude = coordinates?.text("latitude")?.toDoubleOrNull()
                ?.takeIf { it.isFinite() && it in -90.0..90.0 }
            val longitude = coordinates?.text("longitude")?.toDoubleOrNull()
                ?.takeIf { it.isFinite() && it in -180.0..180.0 }

            // Choose a reasonably sized landscape photo, use a drawable if none is available.
            val images = item.getAsJsonArray("images")?.map { it.asJsonObject }.orEmpty()
            val photo = images.filter { it.text("ratio") == "16_9" }
                .minByOrNull { kotlin.math.abs((it.get("width")?.asInt ?: 0) - 1024) }
                ?: images.firstOrNull()
            val imageUrl = photo?.text("url")?.let {
                if (it.startsWith("http://")) it.replaceFirst("http://", "https://") else it
            }?.takeIf { it.startsWith("https://") }

            Event(
                id = id,
                title = title,
                date = format(start?.text("localDate"), "yyyy-MM-dd", "EEE, d MMM yyyy")
                    ?: "Date to be confirmed",
                time = if (start?.get("timeTBA")?.asBoolean == true ||
                    start?.get("noSpecificTime")?.asBoolean == true) "Time to be confirmed"
                    else format(start?.text("localTime"), "HH:mm:ss", "h:mm a")
                        ?: "Time to be confirmed",
                location = listOfNotNull(venue?.text("name"),
                    venue?.getAsJsonObject("city")?.text("name")).distinct()
                    .joinToString(", ").ifBlank { "Venue to be confirmed" },
                category = classification?.text("name") ?: "Other",
                imageUrl = imageUrl,
                entryCost = price(item),
                description = listOfNotNull(item.text("info"), item.text("pleaseNote"))
                    .joinToString("\n\n").ifBlank { "No further description is available." },
                latitude = latitude,
                longitude = longitude,
                startDateTime = if (start?.get("timeTBA")?.asBoolean == true ||
                    start?.get("noSpecificTime")?.asBoolean == true ||
                    start?.get("dateTBA")?.asBoolean == true ||
                    start?.get("dateTBD")?.asBoolean == true) null else start?.text("dateTime"),
                timeZone = item.getAsJsonObject("dates")?.text("timezone") ?: venue?.text("timezone"),
                localDate = start?.text("localDate"),
                localTime = if (start?.get("timeTBA")?.asBoolean == true ||
                    start?.get("noSpecificTime")?.asBoolean == true) null else start?.text("localTime")
            )
        }.orEmpty()

    private fun JsonObject.text(name: String): String? =
        get(name)?.takeUnless { it.isJsonNull }?.asString?.takeIf { it.isNotBlank() }

    private fun format(value: String?, input: String, output: String): String? {
        if (value == null) return null
        return try {
            val parser = SimpleDateFormat(input, Locale.UK).apply { isLenient = false }
            parser.parse(value)?.let { SimpleDateFormat(output, Locale.UK).format(it) }
        } catch (_: java.text.ParseException) { null }
    }

    private fun price(item: JsonObject): String {
        val range = item.getAsJsonArray("priceRanges")?.firstOrNull()?.asJsonObject
            ?: return "Price unavailable"
        val minimum = range.get("min")?.takeUnless { it.isJsonNull }?.asDouble
            ?: return "Price unavailable"
        val maximum = range.get("max")?.takeUnless { it.isJsonNull }?.asDouble ?: minimum
        val currency = range.text("currency") ?: return "Price unavailable"
        return try {
            val formatter = NumberFormat.getCurrencyInstance(Locale.UK).apply {
                this.currency = Currency.getInstance(currency)
            }
            if (minimum == 0.0 && maximum == 0.0) "Free entry"
            else if (maximum > minimum) "${formatter.format(minimum)} – ${formatter.format(maximum)}"
            else formatter.format(minimum)
        } catch (_: IllegalArgumentException) { "Price unavailable" }
    }
}

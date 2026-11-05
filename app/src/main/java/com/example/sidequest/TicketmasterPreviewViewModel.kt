package com.example.sidequest

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.google.gson.JsonObject
import com.koushikdutta.async.future.Future
import com.koushikdutta.ion.Ion
import com.koushikdutta.ion.Response

data class TicketmasterPreview(
    val loading: Boolean = false,
    val totalEvents: Int = 0,
    val sampleTitles: List<String> = emptyList(),
    val error: Int? = null
)

/** First integration step: fetch a page and show a small preview, before replacing the cards. */
class TicketmasterPreviewViewModel(application: Application) : AndroidViewModel(application) {
    val settings = EventSearchSettings()
    // Application context avoids retaining a particular Activity during rotation.
    private var request: Future<Response<JsonObject>>? = null
    private var cleared = false
    private val mutablePreview = MutableLiveData<TicketmasterPreview>()
    val preview: LiveData<TicketmasterPreview> = mutablePreview
    private var requested = false

    fun load(retry: Boolean = false) {
        // Keep the result on rotation and avoid duplicate requests from repeated taps.
        if (mutablePreview.value?.loading == true || (requested && !retry)) return
        requested = true
        if (BuildConfig.TICKETMASTER_API_KEY.isBlank()) {
            mutablePreview.value = TicketmasterPreview(error = R.string.ticketmaster_missing_key)
            return
        }
        mutablePreview.value = TicketmasterPreview(loading = true)

        val address = TicketmasterRequest.eventsUrl(BuildConfig.TICKETMASTER_API_KEY, settings)

        // Ion handles the background networking and converts the JSON to a Gson JsonObject.
        // withResponse() also gives us the HTTP status, e.g. 200, 401 or 429.
        request = Ion.with(getApplication<Application>())
            .load(address)
            .setTimeout(15_000)
            .followRedirect(false)
            .setHeader("Accept", "application/json")
            .asJsonObject()
            .withResponse()
        request?.setCallback { error, response ->
                // A cancelled request must not update a model that has been discarded.
                if (cleared) return@setCallback
                val status = response?.headers?.code()
                val result = when {
                    status == 401 || status == 403 ->
                        TicketmasterPreview(error = R.string.ticketmaster_key_rejected)
                    status == 429 ->
                        TicketmasterPreview(error = R.string.ticketmaster_rate_limit)
                    status != null && status != 200 ->
                        TicketmasterPreview(error = R.string.ticketmaster_server_error)
                    error != null -> TicketmasterPreview(error =
                        if (error is java.io.IOException) R.string.ticketmaster_network_error
                        else R.string.ticketmaster_invalid_response)
                    response?.result == null ->
                        TicketmasterPreview(error = R.string.ticketmaster_invalid_response)
                    else -> parsePreview(response.result)
                }
                mutablePreview.postValue(result)
            }
    }

    private fun parsePreview(json: JsonObject): TicketmasterPreview {
        return try {
            // No results may mean _embedded is absent, rather than an empty events array.
            val events = json.getAsJsonObject("_embedded")?.getAsJsonArray("events")
            val titles = events?.take(3)?.mapNotNull {
                it.asJsonObject.get("name")?.asString?.takeIf(String::isNotBlank)
            }.orEmpty()
            TicketmasterPreview(
                totalEvents = json.getAsJsonObject("page")?.get("totalElements")?.asInt ?: 0,
                sampleTitles = titles
            )
        } catch (_: RuntimeException) {
            TicketmasterPreview(error = R.string.ticketmaster_invalid_response)
        }
    }

    override fun onCleared() {
        // Keep requests through rotation, but cancel when this model is actually finished.
        cleared = true
        request?.cancel()
        super.onCleared()
    }
}

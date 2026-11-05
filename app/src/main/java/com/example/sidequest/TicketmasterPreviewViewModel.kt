package com.example.sidequest

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import org.json.JSONObject
import java.net.URL
import java.util.concurrent.Executors
import javax.net.ssl.HttpsURLConnection

data class TicketmasterPreview(
    val loading: Boolean = false,
    val totalEvents: Int = 0,
    val sampleTitles: List<String> = emptyList(),
    val error: Int? = null
)

/** First integration step: fetch a page and show a small preview, before replacing the cards. */
class TicketmasterPreviewViewModel : ViewModel() {
    val settings = EventSearchSettings()
    private val executor = Executors.newSingleThreadExecutor()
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

        // Network calls and JSON parsing must run off the main UI thread.
        executor.execute {
            var connection: HttpsURLConnection? = null
            val result = try {
                val address = TicketmasterRequest.eventsUrl(BuildConfig.TICKETMASTER_API_KEY, settings)
                connection = URL(address).openConnection() as HttpsURLConnection
                connection.connectTimeout = 15_000
                connection.readTimeout = 15_000
                connection.setRequestProperty("Accept", "application/json")
                // Do not follow redirects or log URLs: the query contains the consumer key.
                connection.instanceFollowRedirects = false
                when (connection.responseCode) {
                    200 -> {
                        val body = connection.inputStream.bufferedReader().use { it.readText() }
                        val json = JSONObject(body)
                        // An empty search may omit _embedded entirely; it is not a parsing error.
                        val events = json.optJSONObject("_embedded")?.optJSONArray("events")
                        val titles = (0 until minOf(events?.length() ?: 0, 3)).mapNotNull {
                            events?.optJSONObject(it)?.optString("name")?.takeIf(String::isNotBlank)
                        }
                        TicketmasterPreview(
                            totalEvents = json.optJSONObject("page")?.optInt("totalElements") ?: 0,
                            sampleTitles = titles
                        )
                    }
                    401, 403 -> TicketmasterPreview(error = R.string.ticketmaster_key_rejected)
                    429 -> TicketmasterPreview(error = R.string.ticketmaster_rate_limit)
                    else -> TicketmasterPreview(error = R.string.ticketmaster_server_error)
                }
            } catch (_: java.io.IOException) {
                TicketmasterPreview(error = R.string.ticketmaster_network_error)
            } catch (_: org.json.JSONException) {
                TicketmasterPreview(error = R.string.ticketmaster_invalid_response)
            } finally {
                connection?.disconnect()
            }
            // LiveData delivers this update to the visible Activity on the main thread.
            mutablePreview.postValue(result)
        }
    }

    override fun onCleared() {
        executor.shutdownNow()
        super.onCleared()
    }
}

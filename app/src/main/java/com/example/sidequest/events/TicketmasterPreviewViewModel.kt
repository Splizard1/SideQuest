package com.example.sidequest.events

import com.example.sidequest.community.CommunityEventSearch
import com.example.sidequest.community.CommunityEventMapper
import com.example.sidequest.notifications.ReminderTiming
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.example.sidequest.BuildConfig
import com.example.sidequest.R
import com.example.sidequest.location.EventSearchPreferences
import com.example.sidequest.location.EventSearchSettings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.gson.JsonObject
import com.koushikdutta.async.future.Future
import com.koushikdutta.ion.Ion
import com.koushikdutta.ion.Response

data class TicketmasterPreview(
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val totalEvents: Int = 0,
    val events: List<Event> = emptyList(),
    val page: Int = -1,
    val totalPages: Int = 0,
    val error: Int? = null,
    val notice: Int? = null,
    val ticketmasterError: Int? = null
) {
    // Discovery only allows the first 1,000 results (50 pages of 20).
    val hasMore: Boolean get() = page >= 0 && page + 1 < minOf(totalPages, 50)
}

/** Explore and Map share the same merged event search.
 * approved community quests are filtered locally and do not change API pagination. */
class TicketmasterPreviewViewModel(application: Application) : AndroidViewModel(application) {
    var settings = EventSearchPreferences.read(application)
        private set
    var keyword: String = ""
        private set
    var selectedCategory: String = ""
        private set
    var dateRange: EventDateRange? = null
        private set

    fun selectDates(range: EventDateRange?) {
        updateFilters(keyword, selectedCategory, range)
    }

    // Keep our useful choices visible, including Comedy even if the first page has none.
    val categories = TicketmasterCategories.filters.keys.toList()
    private var request: Future<Response<JsonObject>>? = null
    private var generation = 0
    private var cleared = false
    private var busy = false
    private var requested = false
    // Keep API pagination separate from the community events.
    private var ticketmaster = TicketmasterPreview()
    private var communityEvents: List<Event> = emptyList()
    private var communityLoading = false
    private var communityCached = false
    private var communityError: Int? = null
    private var communitySkipped = false
    private var communityListener: ListenerRegistration? = null
    private var communityUser: String? = null
    private var communityGeneration = 0
    private val mutablePreview = MutableLiveData<TicketmasterPreview>()
    val preview: LiveData<TicketmasterPreview> = mutablePreview

    fun load(retry: Boolean = false) {
        startCommunityFeed()
        if (busy || (requested && !retry)) return
        requested = true
        fetch(page = 0)
    }

    fun loadMore() {
        val current = ticketmaster
        if (busy || !current.hasMore) return
        fetch(current.page + 1)
    }

    fun retry() {
        if (communityError != null || communityCached || communitySkipped) startCommunityFeed(force = true)
        if (ticketmaster.error != null) {
            if (ticketmaster.page >= 0) loadMore() else load(retry = true)
        }
    }

    fun updateSettings(newSettings: EventSearchSettings) {
        if (settings == newSettings) return
        settings = newSettings
        EventSearchPreferences.write(getApplication(), settings)
        restartSearch()
    }

    fun search(query: String) {
        updateFilters(query, selectedCategory)
    }

    fun selectCategory(category: String) {
        updateFilters(keyword, category)
    }

    fun updateFilters(query: String, category: String, dates: EventDateRange? = dateRange) {
        val cleaned = query.trim()
        val label = if (category == "Miscellaneous") "Other" else category
        val supportedCategory = label.takeIf { it in categories }.orEmpty()
        if (keyword == cleaned && selectedCategory == supportedCategory && dateRange == dates) return
        keyword = cleaned
        selectedCategory = supportedCategory
        dateRange = dates
        restartSearch()
    }

    private fun restartSearch() {
        // New filters reset pagination
        generation++
        request?.cancel()
        busy = false
        setTicketmaster(TicketmasterPreview())
        requested = false
        load()
    }

    fun refreshSettings() {
        startCommunityFeed()
        updateSettings(EventSearchPreferences.read(getApplication()))
    }

    private fun fetch(page: Int) {
        val previous = if (page == 0) TicketmasterPreview()
            else ticketmaster
        if (BuildConfig.TICKETMASTER_API_KEY.isBlank()) {
            setTicketmaster(previous.copy(error = R.string.ticketmaster_missing_key))
            return
        }
        busy = true
        val requestGeneration = ++generation
        setTicketmaster(previous.copy(
            loading = page == 0, loadingMore = page > 0, error = null))

        // Page numbers start at zero. Ion supplies a JSON object and a completion callback.
        val categoryFilter = TicketmasterCategories.filters.getValue(selectedCategory)
        val address = TicketmasterRequest.eventsUrl(
            BuildConfig.TICKETMASTER_API_KEY, settings, segmentName = categoryFilter.segmentName,
            page = page, keyword = keyword,
            classificationName = categoryFilter.classificationName, dateRange = dateRange)
        request = Ion.with(getApplication<Application>())
            .load(address)
            .setTimeout(15_000)
            .followRedirect(false)
            .setHeader("Accept", "application/json")
            .asJsonObject()
            .withResponse()
        request?.setCallback { error, response ->
            if (cleared || requestGeneration != generation) return@setCallback
            val status = response?.headers?.code()
            val errorMessage = when {
                status == 401 || status == 403 -> R.string.ticketmaster_key_rejected
                status == 429 -> R.string.ticketmaster_rate_limit
                status != null && status != 200 -> R.string.ticketmaster_server_error
                error != null -> if (error is java.io.IOException) R.string.ticketmaster_network_error
                    else R.string.ticketmaster_invalid_response
                response?.result == null -> R.string.ticketmaster_invalid_response
                else -> null
            }
            val result = if (errorMessage != null) previous.copy(
                loading = false, loadingMore = false, error = errorMessage)
            else try {
                val json = response!!.result
                val pageInfo = json.getAsJsonObject("page")
                val nextEvents = TicketmasterEventParser.parse(json)
                TicketmasterPreview(
                    totalEvents = pageInfo?.get("totalElements")?.asInt ?: 0,
                    events = mergeEventPages(previous.events, nextEvents),
                    page = page,
                    totalPages = pageInfo?.get("totalPages")?.asInt ?: 0
                )
            } catch (_: RuntimeException) {
                previous.copy(error = R.string.ticketmaster_invalid_response)
            }
            // Ion delivers callbacks on the main thread by default.
            busy = false
            setTicketmaster(result)
        }
    }

    private fun setTicketmaster(result: TicketmasterPreview) {
        ticketmaster = result
        publish()
    }

    private fun publish() {
        val now = System.currentTimeMillis()
        val community = communityEvents.filter { event ->
            CommunityEventSearch.matches(event, settings,
                selectedCategory, keyword, dateRange, now)
        }
        val combined = mergeEventPages(ticketmaster.events, community).sortedBy {
            ReminderTiming.startMillis(it.startDateTime) ?: Long.MAX_VALUE
        }
        mutablePreview.value = ticketmaster.copy(events = combined,
            totalEvents = ticketmaster.totalEvents + community.size,
            loading = ticketmaster.loading || (communityLoading && combined.isEmpty()),
            error = ticketmaster.error ?: communityError, ticketmasterError = ticketmaster.error,
            notice = when {
                communityCached -> R.string.community_feed_cached
                communitySkipped -> R.string.community_feed_incomplete
                else -> null
            })
    }

    private fun startCommunityFeed(force: Boolean = false) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (!force && communityListener != null && communityUser == uid) return
        stopCommunityFeed()
        if (communityUser != uid) communityEvents = emptyList()
        communityUser = uid
        communityError = null
        communityCached = false
        communitySkipped = false
        if (uid == null) { communityError = R.string.community_sign_in; publish(); return }
        communityLoading = true
        val version = ++communityGeneration
        publish()
        communityListener = FirebaseFirestore.getInstance()
            .collection("communityQuests").whereEqualTo("status", "approved")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (cleared || version != communityGeneration ||
                    FirebaseAuth.getInstance().currentUser?.uid != uid) return@addSnapshotListener
                communityLoading = false
                if (error != null || snapshot == null) {
                    communityError = R.string.community_feed_error
                } else if (!snapshot.metadata.hasPendingWrites()) {
                    communityEvents = snapshot.documents.mapNotNull { doc ->
                        doc.data?.let { CommunityEventMapper.fromMap(doc.id, it) }
                    }
                    communitySkipped = communityEvents.size < snapshot.size()
                    communityCached = snapshot.metadata.isFromCache
                    communityError = null
                }
                publish()
            }
    }

    fun stopCommunityFeed() {
        communityGeneration++
        communityListener?.remove()
        communityListener = null
        communityLoading = false
    }

    override fun onCleared() {
        cleared = true
        generation++
        request?.cancel()
        stopCommunityFeed()
        super.onCleared()
    }
}

/** Append each event only once. */
internal fun mergeEventPages(existing: List<Event>, incoming: List<Event>): List<Event> =
    (existing + incoming).distinctBy { it.id }


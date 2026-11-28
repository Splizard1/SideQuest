
package com.example.sidequest.explore

import com.example.sidequest.R
import com.example.sidequest.auth.LoginActivity
import com.example.sidequest.events.Event
import com.example.sidequest.events.TicketmasterPreviewViewModel
import com.example.sidequest.location.SearchLocationController
import com.example.sidequest.map.QuestMapActivity
import com.example.sidequest.navigation.eventDetailsIntent
import com.example.sidequest.saved.SavedQuestsActivity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.ConcatAdapter
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import android.content.Intent
import android.view.View
import android.view.MenuItem
import androidx.appcompat.widget.SearchView
import android.widget.TextView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.auth.FirebaseAuth
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.button.MaterialButton


class MainActivity : AppCompatActivity() {
    private var filterSheet: com.google.android.material.bottomsheet.BottomSheetDialog? = null
    private lateinit var locationControls: SearchLocationController
    private lateinit var dateControls: EventDateFilterController
    private lateinit var eventModel: TicketmasterPreviewViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<MaterialToolbar>(R.id.exploreToolbar).setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_sign_out) {
                // End the Firebase session before returning to the login screen.
                FirebaseAuth.getInstance().signOut()
                returnToLogin()
                true
            } else if (item.itemId == R.id.action_filter_quests) {
                showFilters()
                true
            } else false
        }


        val bottomNavigation =
            findViewById<BottomNavigationView>(
                R.id.bottomNavigation
            )

        // Highlight Explore when the app launches
        bottomNavigation.selectedItemId = R.id.nav_explore

        bottomNavigation.setOnItemSelectedListener { item ->

            when (item.itemId) {

                R.id.nav_explore -> {
                    true
                }

                R.id.nav_map -> {
                    val intent = Intent(
                        this,
                        QuestMapActivity::class.java
                    ).apply {
                        // Keep Map on the same keyword and category as the Quest Board.
                        putExtra("search_keyword", eventModel.keyword)
                        putExtra("category_name", eventModel.selectedCategory)
                        eventModel.dateRange?.let {
                            putExtra("date_first", it.firstDay)
                            putExtra("date_last", it.lastDay)
                        }
                    }
                    startActivity(intent)
                    true
                }

                R.id.nav_saved -> {
                    startActivity(Intent(this, SavedQuestsActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    true
                }

                R.id.nav_profile -> {
                    startActivity(Intent(this, com.example.sidequest.profile.ProfileActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    })
                    true
                }

                else -> false
            }
        }



        val model = ViewModelProvider(this)[TicketmasterPreviewViewModel::class.java]
        eventModel = model
        // Search is submitted with the keyboard's Search key, rather than on every keystroke.
        if (savedInstanceState != null) {
            // Restore keyword and category together, so we only start one new request.
            model.updateFilters(
                savedInstanceState.getString("search_keyword", model.keyword),
                savedInstanceState.getString("category_name", model.selectedCategory))
        }
        if (savedInstanceState?.containsKey("date_first") == true) {
            model.selectDates(com.example.sidequest.events.EventDateRange(
                savedInstanceState.getLong("date_first"), savedInstanceState.getLong("date_last")))
        }
        dateControls = EventDateFilterController(this, model)
        val searchItem = findViewById<MaterialToolbar>(R.id.exploreToolbar)
            .menu.findItem(R.id.action_search_quests)
        val searchView = searchItem.actionView as SearchView
        if (model.keyword.isNotEmpty()) {
            searchItem.expandActionView()
            searchView.setQuery(model.keyword, false)
            searchView.clearFocus()
        }
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                model.search(query.orEmpty())
                searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                // Clearing the field returns to all nearby events immediately.
                if (newText.isNullOrBlank() && model.keyword.isNotEmpty()) model.search("")
                return true
            }
        })
        searchItem.setOnActionExpandListener(object : MenuItem.OnActionExpandListener {
            override fun onMenuItemActionExpand(item: MenuItem) = true
            override fun onMenuItemActionCollapse(item: MenuItem): Boolean {
                searchView.setQuery("", false)
                searchView.clearFocus()
                model.search("")
                return true
            }
        })
        locationControls = SearchLocationController(this, model)
        val recyclerView = findViewById<RecyclerView>(R.id.questRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        val chips = findViewById<ChipGroup>(R.id.categoryChipGroup)
        val summary = findViewById<TextView>(R.id.ticketmasterPreview)
        val retry = findViewById<MaterialButton>(R.id.retryTicketmasterButton)
        val empty = findViewById<TextView>(R.id.emptyQuestsMessage)
        var events: List<Event> = emptyList()
        var changingChips = false
        val adapter = QuestAdapter(emptyList()) { event ->
            startActivity(eventDetailsIntent(this, event))
        }
        // ConcatAdapter appends the optional Load more row after the visible event cards.
        val loadMoreFooter = LoadMoreAdapter { model.loadMore() }
        recyclerView.adapter = ConcatAdapter(adapter, loadMoreFooter)

        fun showEvents() {
            // Ticketmaster already applied the category to the entire search, not just this page.
            adapter.submitList(events) {
                // ListAdapter applies changes asynchronously.
                model.preview.value?.let { loadMoreFooter.update(it) }
            }
            empty.visibility = View.GONE
        }

        fun updateCategories() {
            // Stable categories remain available during loading and when a search returns nothing.
            changingChips = true
            chips.removeAllViews()
            model.categories.forEach { category ->
                val chip = (layoutInflater.inflate(R.layout.item_category_filter, chips, false)
                    as com.google.android.material.chip.Chip).apply {
                    id = View.generateViewId()
                    tag = category
                    text = if (category.isEmpty()) getString(R.string.filter_all_quests) else category
                    isCheckable = true
                    chipIcon = androidx.appcompat.content.res.AppCompatResources.getDrawable(
                        this@MainActivity, when (category) {
                            "Music" -> R.drawable.ic_music
                            "Comedy" -> R.drawable.ic_comedy
                            "Sports" -> R.drawable.ic_sports
                            "Arts & Theatre" -> R.drawable.ic_arts
                            else -> R.drawable.ic_compass
                        })
                }
                chips.addView(chip)
                if (category == model.selectedCategory) chips.check(chip.id)
            }
            changingChips = false
        }
        chips.setOnCheckedStateChangeListener { group, ids ->
            if (!changingChips) {
                val selectedCategory = ids.firstOrNull()?.let {
                    group.findViewById<View>(it)?.tag as? String
                }.orEmpty()
                // Each chip maps to its API segment or genre, keeping the keyword and search area.
                model.selectCategory(selectedCategory)
            }
        }
        model.preview.observe(this) { result ->
            events = result.events
            // Keep useful status messages, but hide the count when event cards are available.
            summary.visibility = if (result.loading || result.error != null || events.isEmpty())
                View.VISIBLE else View.GONE
            summary.text = when {
                result.loading -> getString(R.string.ticketmaster_loading)
                result.error != null -> getString(result.error)
                events.isEmpty() && model.selectedCategory.isNotEmpty() -> getString(
                    R.string.ticketmaster_category_empty, model.selectedCategory,
                    model.settings.radiusMiles, model.settings.locationName,
                    if (model.keyword.isBlank()) "" else getString(
                        R.string.ticketmaster_keyword_suffix, model.keyword))
                events.isEmpty() && model.keyword.isNotEmpty() -> getString(
                    R.string.ticketmaster_search_empty, model.keyword,
                    model.settings.radiusMiles, model.settings.locationName)
                events.isEmpty() -> getString(R.string.ticketmaster_empty,
                    model.settings.radiusMiles, model.settings.locationName)
                else -> getString(R.string.ticketmaster_results, events.size, result.totalEvents,
                    model.settings.radiusMiles, model.settings.locationName)
            }
            retry.visibility = if (result.error != null) View.VISIBLE else View.GONE
            updateCategories()
            showEvents()
        }
        retry.setOnClickListener { model.retry() }
        model.load()
    }

    override fun onStart() {
        super.onStart()
        // Explore is reused when Map closes, so restore its tab highlight on every return.
        findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId = R.id.nav_explore
        // Check whenever Explore becomes visible, including when returning from another screen.
        if (FirebaseAuth.getInstance().currentUser == null) returnToLogin()
        else if (::eventModel.isInitialized) eventModel.refreshSettings()
    }

    private fun showFilters() {
        if (supportFragmentManager.isStateSaved || filterSheet?.isShowing == true) return
        val sheet = com.google.android.material.bottomsheet.BottomSheetDialog(this)
        filterSheet = sheet
        val content = layoutInflater.inflate(R.layout.sheet_quest_filters, null)
        sheet.setContentView(content)

        // Keep the summaries current when the location dialog or calendar changes a filter.
        val observer = androidx.lifecycle.Observer<com.example.sidequest.events.TicketmasterPreview> {
            content.findViewById<TextView>(R.id.filterAreaSummary).text = getString(
                R.string.search_area_button, eventModel.settings.locationName,
                eventModel.settings.radiusMiles)
            content.findViewById<TextView>(R.id.filterDatesSummary).text = dateControls.label()
            content.findViewById<View>(R.id.filterClearDatesButton).visibility =
                if (eventModel.dateRange == null) View.GONE else View.VISIBLE
        }
        eventModel.preview.observe(this, observer)
        content.findViewById<View>(R.id.filterAreaButton).setOnClickListener {
            locationControls.showDialog()
        }
        content.findViewById<View>(R.id.filterDatesButton).setOnClickListener {
            dateControls.showCalendar()
        }
        content.findViewById<View>(R.id.filterClearDatesButton).setOnClickListener {
            eventModel.selectDates(null)
        }
        content.findViewById<View>(R.id.filterDoneButton).setOnClickListener { sheet.dismiss() }
        sheet.setOnDismissListener {
            eventModel.preview.removeObserver(observer)
            filterSheet = null
        }
        sheet.setOnShowListener {
            // Open fully so both cards are visible
            sheet.behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
            sheet.behavior.skipCollapsed = true
        }
        sheet.show()
    }

    override fun onDestroy() {
        // Release the dialog and its observer when this Activity is replaced or rotated.
        filterSheet?.dismiss()
        super.onDestroy()
    }

    private fun returnToLogin() {
        startActivity(Intent(this, LoginActivity::class.java).apply {
            // Clear the screen history so Back cannot reopen Explore after signing out.
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("search_keyword", eventModel.keyword)
        outState.putString("category_name", eventModel.selectedCategory)
        eventModel.dateRange?.let {
            outState.putLong("date_first", it.firstDay)
            outState.putLong("date_last", it.lastDay)
        }
        super.onSaveInstanceState(outState)
    }
}

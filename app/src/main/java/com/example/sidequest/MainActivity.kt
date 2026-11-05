
package com.example.sidequest

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import android.content.Intent
import android.view.View
import android.widget.TextView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.auth.FirebaseAuth
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.button.MaterialButton


class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // The toolbar's overflow menu includes Sign out, defined in top_bar_explore_menu.xml.
        findViewById<MaterialToolbar>(R.id.exploreToolbar).setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_sign_out) {
                // End the Firebase session before returning to the login screen.
                FirebaseAuth.getInstance().signOut()
                returnToLogin()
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
                    )
                    startActivity(intent)
                    true
                }

                R.id.nav_saved -> {
                    Snackbar.make(
                        bottomNavigation,
                        "Quest Log coming soon!",
                        Snackbar.LENGTH_SHORT
                    ).show()
                    false
                }

                R.id.nav_profile -> {
                    Snackbar.make(
                        bottomNavigation,
                        "Adventurer Profile coming soon!",
                        Snackbar.LENGTH_SHORT
                    ).show()
                    false
                }

                else -> false
            }
        }



        // The API result is the only event source. No sample events are mixed into the list.
        val model = ViewModelProvider(this)[TicketmasterPreviewViewModel::class.java]
        val recyclerView = findViewById<RecyclerView>(R.id.questRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        val chips = findViewById<ChipGroup>(R.id.categoryChipGroup)
        val summary = findViewById<TextView>(R.id.ticketmasterPreview)
        val retry = findViewById<MaterialButton>(R.id.retryTicketmasterButton)
        val empty = findViewById<TextView>(R.id.emptyQuestsMessage)
        var selectedCategory = savedInstanceState?.getString("category_name").orEmpty()
        var events: List<Event> = emptyList()
        var changingChips = false

        fun showEvents() {
            val filtered = events.filter { selectedCategory.isEmpty() || it.category == selectedCategory }
            recyclerView.adapter = QuestAdapter(filtered) { event ->
                startActivity(eventDetailsIntent(this, event))
            }
            empty.visibility = if (filtered.isEmpty() && events.isNotEmpty()) View.VISIBLE else View.GONE
        }

        fun updateCategories() {
            // Build chips from the API categories instead of inventing Food/Outdoors matches.
            changingChips = true
            chips.removeAllViews()
            val categories = listOf("") + events.map { it.category }.distinct().sorted()
            if (selectedCategory !in categories) selectedCategory = ""
            categories.forEach { category ->
                val chip = (layoutInflater.inflate(R.layout.item_category_filter, chips, false)
                    as com.google.android.material.chip.Chip).apply {
                    id = View.generateViewId()
                    tag = category
                    text = if (category.isEmpty()) getString(R.string.filter_all_quests) else category
                    isCheckable = true
                    chipIcon = androidx.appcompat.content.res.AppCompatResources.getDrawable(
                        this@MainActivity, when (category) {
                            "Music" -> R.drawable.ic_music
                            "Sports" -> R.drawable.ic_sports
                            "Arts & Theatre" -> R.drawable.ic_arts
                            else -> R.drawable.ic_compass
                        })
                }
                chips.addView(chip)
                if (category == selectedCategory) chips.check(chip.id)
            }
            changingChips = false
        }
        chips.setOnCheckedStateChangeListener { group, ids ->
            if (!changingChips) {
                selectedCategory = ids.firstOrNull()?.let {
                    group.findViewById<View>(it)?.tag as? String
                }.orEmpty()
                showEvents()
            }
        }
        model.preview.observe(this) { result ->
            events = result.events
            summary.text = when {
                result.loading -> getString(R.string.ticketmaster_loading)
                result.error != null -> getString(result.error)
                events.isEmpty() -> getString(R.string.ticketmaster_empty,
                    model.settings.radiusMiles, model.settings.locationName)
                else -> getString(R.string.ticketmaster_results, events.size, result.totalEvents,
                    model.settings.radiusMiles, model.settings.locationName)
            }
            retry.visibility = if (result.error != null) View.VISIBLE else View.GONE
            updateCategories()
            showEvents()
        }
        retry.setOnClickListener { model.load(retry = true) }
        model.load()
    }

    override fun onStart() {
        super.onStart()
        // Check whenever Explore becomes visible, including when returning from another screen.
        if (FirebaseAuth.getInstance().currentUser == null) returnToLogin()
    }

    private fun returnToLogin() {
        startActivity(Intent(this, LoginActivity::class.java).apply {
            // Clear the screen history so Back cannot reopen Explore after signing out.
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        val group = findViewById<ChipGroup>(R.id.categoryChipGroup)
        outState.putString("category_name",
            group.findViewById<View>(group.checkedChipId)?.tag as? String)
        super.onSaveInstanceState(outState)
    }
}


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
import java.util.GregorianCalendar


class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)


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


        // Create some example events
        val events = listOf(
            Event(
                1,
                "Waterfall Adventure",
                "Saturday, 24 October",
                "Bannau Brycheiniog",
                "Outdoors",
                R.drawable.ic_quest_landscape,
                time = "9:00 AM – 1:00 PM",
                entryCost = "Free entry",
                startsAt = GregorianCalendar(2026, 9, 24, 9, 0).timeInMillis,
                endsAt = GregorianCalendar(2026, 9, 24, 13, 0).timeInMillis
            ),
            Event(
                2,
                "Swansea Food Festival",
                "Sunday, 25 October",
                "Swansea City Centre",
                "Food",
                R.drawable.ic_quest_landscape,
                time = "10:00 AM – 5:00 PM",
                entryCost = "Free entry · Food purchased separately",
                startsAt = GregorianCalendar(2026, 9, 25, 10, 0).timeInMillis,
                endsAt = GregorianCalendar(2026, 9, 25, 17, 0).timeInMillis
            ),
            Event(
                3,
                "Live Music Night",
                "Friday, 30 October",
                "Swansea Marina",
                "Music",
                R.drawable.ic_quest_landscape,
                time = "7:00 PM – 11:00 PM",
                entryCost = "£10 per person",
                startsAt = GregorianCalendar(2026, 9, 30, 19, 0).timeInMillis,
                endsAt = GregorianCalendar(2026, 9, 30, 23, 0).timeInMillis
            ),
            Event(
                4,
                "Cheese Eating Competition",
                "Sunday, November 1st",
                "Scott's House",
                "Food",
                R.drawable.ic_quest_landscape,
                time = "2:00 PM – 4:00 PM",
                entryCost = "£5 per person",
                startsAt = GregorianCalendar(2026, 10, 1, 14, 0).timeInMillis,
                endsAt = GregorianCalendar(2026, 10, 1, 16, 0).timeInMillis
            )
        )


        // Find the RecyclerView
        val recyclerView =
            findViewById<RecyclerView>(
                R.id.questRecyclerView
            )

        // Control how the items are arranged
        recyclerView.layoutManager =
            LinearLayoutManager(this)


        fun showCategory(checkedId: Int) {
            val category = when (checkedId) {
                R.id.filterMusic -> "Music"
                R.id.filterFood -> "Food"
                R.id.filterOutdoors -> "Outdoors"
                R.id.filterArts -> "Arts"
                R.id.filterSports -> "Sports"
                else -> null
            }
            val filteredEvents = events.filter { category == null || it.category == category }
            findViewById<TextView>(R.id.emptyQuestsMessage).visibility =
                if (filteredEvents.isEmpty()) View.VISIBLE else View.GONE

            recyclerView.adapter = QuestAdapter(filteredEvents) { event ->

                // Create an Intent to open EventDetailsActivity
                val intent = Intent(
                    this,
                    EventDetailsActivity::class.java
                )

                // Attach the selected event's information
                intent.putExtra("event_title", event.title)
                intent.putExtra("event_date", event.date)
                intent.putExtra("event_location", event.location)
                intent.putExtra("event_category", event.category)
                intent.putExtra("event_image", event.imageResId)
                intent.putExtra("event_id", event.id)
                intent.putExtra("event_time", event.time)
                intent.putExtra("event_cost", event.entryCost)
                intent.putExtra("event_start", event.startsAt)
                intent.putExtra("event_end", event.endsAt)

                // Navigate to the new screen
                startActivity(intent)
            }
        }

        val categoryChips = findViewById<ChipGroup>(R.id.categoryChipGroup)
        val selectedCategory = savedInstanceState?.getInt("selected_category") ?: R.id.filterAll
        categoryChips.check(selectedCategory)
        showCategory(selectedCategory)
        categoryChips.setOnCheckedStateChangeListener { _, checkedIds ->
            showCategory(checkedIds.firstOrNull() ?: R.id.filterAll)
        }

    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("selected_category", findViewById<ChipGroup>(R.id.categoryChipGroup).checkedChipId)
        super.onSaveInstanceState(outState)
    }
}


package com.example.sidequest

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import android.content.Intent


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
                R.drawable.ic_quest_landscape
            ),
            Event(
                2,
                "Swansea Food Festival",
                "Sunday, 25 October",
                "Swansea City Centre",
                "Food",
                R.drawable.ic_quest_landscape
            ),
            Event(
                3,
                "Live Music Night",
                "Friday, 30 October",
                "Swansea Marina",
                "Music",
                R.drawable.ic_quest_landscape
            ),
            Event(
                4,
                "Cheese Eating Competition",
                "Sunday, November 1st",
                "Scott's House",
                "Food",
                R.drawable.ic_quest_landscape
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


        recyclerView.adapter = QuestAdapter(events) { event ->

            // Create an Intent to open EventDetailsActivity
            val intent = Intent(
                this,
                EventDetailsActivity::class.java
            )

            // Attach the selected event's information
            intent.putExtra("event_id", event.id)
            intent.putExtra("event_title", event.title)
            intent.putExtra("event_date", event.date)
            intent.putExtra("event_location", event.location)
            intent.putExtra("event_category", event.category)
            intent.putExtra("event_image", event.imageResId)

            // Navigate to the new screen
            startActivity(intent)
        }

    }
}

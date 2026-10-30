
package com.example.sidequest

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.bottomnavigation.BottomNavigationView

class QuestMapActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_quest_map)

        val questMarker =
            findViewById<MaterialButton>(R.id.mapQuestMarker)

        val viewQuestButton =
            findViewById<MaterialButton>(R.id.mapViewQuestButton)


        val bottomNavigation =
            findViewById<BottomNavigationView>(
                R.id.bottomNavigation
            )

        // Highlight the Map tab
        bottomNavigation.selectedItemId = R.id.nav_map

        bottomNavigation.setOnItemSelectedListener { item ->

            when (item.itemId) {

                R.id.nav_explore -> {
                    // Return to the existing Explore screen.
                    finish()
                    true
                }

                R.id.nav_map -> {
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


        // Select the example map marker
        questMarker.setOnClickListener { view ->
            Snackbar.make(
                view,
                "Waterfall Adventure selected!",
                Snackbar.LENGTH_SHORT
            ).show()
        }

        // Open the selected event's details
        viewQuestButton.setOnClickListener {

            val intent = Intent(
                this,
                EventDetailsActivity::class.java
            )

            // Dummy event data for our map
            intent.putExtra("event_title", "Waterfall Adventure")
            intent.putExtra("event_date", "Saturday, 24 October")
            intent.putExtra("event_location", "Bannau Brycheiniog")
            intent.putExtra("event_category", "Outdoors")
            intent.putExtra("event_time", "9:00 AM – 1:00 PM")
            intent.putExtra("event_cost", "Free entry")
            intent.putExtra("event_start", java.util.GregorianCalendar(2026, 9, 24, 9, 0).timeInMillis)
            intent.putExtra("event_end", java.util.GregorianCalendar(2026, 9, 24, 13, 0).timeInMillis)
            intent.putExtra(
                "event_image",
                R.drawable.ic_quest_landscape
            )

            startActivity(intent)
        }

    }
}

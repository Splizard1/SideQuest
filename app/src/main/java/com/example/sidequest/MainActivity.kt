
package com.example.sidequest

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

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

        // Connect our data to the adapter
        recyclerView.adapter = QuestAdapter(events) { event ->

            Snackbar.make(
                recyclerView,
                "Selected: ${event.title}",
                Snackbar.LENGTH_SHORT
            ).show()
        }
    }
}

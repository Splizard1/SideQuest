package com.example.sidequest

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar

class EventDetailsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_event_details)

        // Get the XML
        val title = findViewById<TextView>(R.id.detailTitle)
        val date = findViewById<TextView>(R.id.detailDate)
        val location = findViewById<TextView>(R.id.detailLocation)
        val category = findViewById<Chip>(R.id.detailCategory)
        val image = findViewById<ImageView>(R.id.detailImage)

        val description =
            findViewById<TextView>(R.id.detailDescription)

        val backButton =
            findViewById<MaterialButton>(R.id.backButton)

        val saveButton =
            findViewById<MaterialButton>(R.id.saveQuestButton)

        // Get the information from MainActivity
        val eventId = intent.getIntExtra("event_id", -1)

        val eventTitle =
            intent.getStringExtra("event_title") ?: "Unknown Quest"

        val eventDate =
            intent.getStringExtra("event_date") ?: "Date unavailable"

        val eventLocation =
            intent.getStringExtra("event_location") ?: "Unknown location"

        val eventCategory =
            intent.getStringExtra("event_category") ?: "Other"

        val eventImage = intent.getIntExtra(
            "event_image",
            R.drawable.ic_quest_landscape
        )

        // Update our XML views
        title.text = eventTitle
        date.text = eventDate
        location.text = eventLocation
        category.text = eventCategory
        image.setImageResource(eventImage)

        description.text =
            "Discover ${eventTitle.lowercase()} and enjoy " +
                    "a new experience in $eventLocation."

        // Return to the previous screen
        backButton.setOnClickListener {
            finish()
        }

        // Demonstrate saving a quest
        saveButton.setOnClickListener { view ->

            Snackbar.make(
                view,
                "$eventTitle added to your Quest Log!",
                Snackbar.LENGTH_SHORT
            ).show()
        }
    }
}

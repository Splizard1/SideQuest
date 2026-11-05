package com.example.sidequest

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.koushikdutta.ion.Ion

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

        // Read the selected quest information.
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
        Ion.with(image)
            .placeholder(eventImage)
            .error(eventImage)
            .load(intent.getStringExtra("event_image_url"))
        val eventTime = intent.getStringExtra("event_time") ?: getString(R.string.time_unconfirmed)
        findViewById<TextView>(R.id.detailTime).text = eventTime
        findViewById<TextView>(R.id.detailEntryCost).text =
            intent.getStringExtra("event_cost") ?: getString(R.string.cost_unconfirmed)

        description.text = intent.getStringExtra("event_description")
            ?: getString(R.string.event_description_unavailable)

        // Return to the previous screen
        backButton.setOnClickListener {
            finish()
        }

        // Save, schedule and external map buttons are visual placeholders.
        // Their behaviour will be implemented in the Kotlin development stage.
    }
}

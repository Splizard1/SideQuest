package com.example.sidequest

import android.os.Bundle
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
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
        image.setImageResource(eventImage)
        val eventTime = intent.getStringExtra("event_time") ?: getString(R.string.time_unconfirmed)
        findViewById<TextView>(R.id.detailTime).text = eventTime
        findViewById<TextView>(R.id.detailEntryCost).text =
            intent.getStringExtra("event_cost") ?: getString(R.string.cost_unconfirmed)

        description.text =
            "Discover ${eventTitle.lowercase()} and enjoy " +
                    "a new experience in $eventLocation."

        // Return to the previous screen
        backButton.setOnClickListener {
            finish()
        }

        // Persist saved quests locally, including enough information for a future Quest Log.
        val preferences = getSharedPreferences("saved_quests", MODE_PRIVATE)
        val questKey = "quest_${eventTitle}_${eventLocation}"
        fun updateSaveButton() {
            saveButton.setText(
                if (preferences.contains(questKey)) R.string.remove_saved_quest else R.string.save_quest
            )
        }
        updateSaveButton()
        saveButton.setOnClickListener { view ->
            val alreadySaved = preferences.contains(questKey)
            if (alreadySaved) {
                preferences.edit().remove(questKey).apply()
            } else {
                val savedQuest = org.json.JSONObject().apply {
                    put("title", eventTitle)
                    put("location", eventLocation)
                    put("date", eventDate)
                    put("time", eventTime)
                    put("category", eventCategory)
                    put("image", eventImage)
                    put("cost", findViewById<TextView>(R.id.detailEntryCost).text.toString())
                    put("startsAt", intent.getLongExtra("event_start", 0L))
                    put("endsAt", intent.getLongExtra("event_end", 0L))
                }
                preferences.edit().putString(questKey, savedQuest.toString()).apply()
            }
            updateSaveButton()
            Snackbar.make(view,
                if (alreadySaved) R.string.quest_unsaved else R.string.quest_saved,
                Snackbar.LENGTH_SHORT).show()
        }

        findViewById<MaterialButton>(R.id.viewLocationButton).setOnClickListener { view ->
            val mapIntent = Intent(Intent.ACTION_VIEW,
                Uri.parse("geo:0,0?q=${Uri.encode(eventLocation)}"))
            try {
                startActivity(mapIntent)
            } catch (_: ActivityNotFoundException) {
                Snackbar.make(view, R.string.no_map_app, Snackbar.LENGTH_SHORT).show()
            }
        }

        findViewById<MaterialButton>(R.id.addToScheduleButton).setOnClickListener { view ->
            // Let the user review and confirm the event in their calendar app.
            val calendarIntent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, eventTitle)
                putExtra(CalendarContract.Events.EVENT_LOCATION, eventLocation)
                putExtra(CalendarContract.Events.DESCRIPTION, "$eventDate · $eventTime\n${description.text}")
                val start = intent.getLongExtra("event_start", 0L)
                val end = intent.getLongExtra("event_end", 0L)
                if (start > 0L && end > start) {
                    putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
                    putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
                }
            }
            try {
                startActivity(calendarIntent)
            } catch (_: ActivityNotFoundException) {
                Snackbar.make(view, R.string.no_calendar_app, Snackbar.LENGTH_SHORT).show()
            }
        }
    }
}

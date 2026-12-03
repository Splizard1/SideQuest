package com.example.sidequest.details

import com.example.sidequest.R

import android.os.Bundle
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.ImageView
import android.widget.TextView
import com.example.sidequest.accessibility.SideQuestActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import com.koushikdutta.ion.Ion
import android.view.View
import androidx.lifecycle.ViewModelProvider
import com.example.sidequest.events.Event
import com.example.sidequest.saved.SavedQuestViewModel

class EventDetailsActivity : SideQuestActivity() {
    private var currentCancelled = false
    private lateinit var communityStatus: com.example.sidequest.community.CommunityDetailsViewModel
    private lateinit var attendanceModel: com.example.sidequest.attendance.AttendanceViewModel

    private fun showPendingReward() {
        if (!::attendanceModel.isInitialized || supportFragmentManager.isStateSaved) return
        val reward = attendanceModel.state.value?.reward ?: return
        if (supportFragmentManager.findFragmentByTag(
                com.example.sidequest.attendance.CheckInRewardDialog.TAG) != null) return
        com.example.sidequest.attendance.CheckInRewardDialog.newInstance(reward).show(
            supportFragmentManager, com.example.sidequest.attendance.CheckInRewardDialog.TAG)
        attendanceModel.consumeReward()
    }

    override fun onStart() {
        super.onStart()
        if (::communityStatus.isInitialized) communityStatus.start()
    }
    override fun onStop() {
        if (::communityStatus.isInitialized) communityStatus.stop()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        showPendingReward()
    }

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

        // Update the  XML views
        title.text = eventTitle
        date.text = eventDate
        location.text = eventLocation
        category.text = eventCategory
        category.chipIcon = androidx.appcompat.content.res.AppCompatResources.getDrawable(
            this, com.example.sidequest.events.QuestCategoryIcons.drawable(eventCategory))
        category.isChipIconVisible = true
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

        // Use the same event snapshot for the saved document and the SAved screen.
        val selectedEvent = Event(
            source = intent.getStringExtra("event_source") ?: "ticketmaster",
            communityQuestId = intent.getStringExtra("community_quest_id"),
            cancellationReason = intent.getStringExtra("event_cancellation_reason"),
            ticketUrl = intent.getStringExtra("event_ticketUrl"),
            genres = intent.getStringExtra("event_genres"),
            performers = intent.getStringExtra("event_performers"),
            status = intent.getStringExtra("event_status"),
            importantInfo = intent.getStringExtra("event_importantInfo"),
            venueAddress = intent.getStringExtra("event_venueAddress"),
            venueInfo = intent.getStringExtra("event_venueInfo"),
            startDateTime = intent.getStringExtra("event_start_datetime"),
            timeZone = intent.getStringExtra("event_timezone"),
            localDate = intent.getStringExtra("event_local_date"),
            localTime = intent.getStringExtra("event_local_time"),
            id = intent.getStringExtra("event_id").orEmpty(),
            title = eventTitle,
            date = eventDate,
            location = eventLocation,
            category = eventCategory,
            time = eventTime,
            entryCost = findViewById<TextView>(R.id.detailEntryCost).text.toString(),
            imageUrl = intent.getStringExtra("event_image_url"),
            description = description.text.toString(),
            latitude = if (intent.hasExtra("event_latitude"))
                intent.getDoubleExtra("event_latitude", 0.0) else null,
            longitude = if (intent.hasExtra("event_longitude"))
                intent.getDoubleExtra("event_longitude", 0.0) else null
        )
        currentCancelled = com.example.sidequest.community.CommunityCancellation.isCancelled(selectedEvent.status)
        fun showInfo(groupId: Int, textId: Int, value: String?) {
            findViewById<View>(groupId).visibility = if (value.isNullOrBlank()) View.GONE else View.VISIBLE
            findViewById<TextView>(textId).text = value
        }
        showInfo(R.id.detailGenres, R.id.detailGenres, selectedEvent.genres)
        showInfo(R.id.detailPerformersSection, R.id.detailPerformers, selectedEvent.performers)
        showInfo(R.id.detailImportantSection, R.id.detailImportant, selectedEvent.importantInfo)
        showInfo(R.id.detailVenueInfoSection, R.id.detailVenueInfo, selectedEvent.venueInfo)
        showInfo(R.id.detailAddress, R.id.detailAddress, selectedEvent.venueAddress)
        val statusText = when (selectedEvent.status) {
            "onsale" -> R.string.event_status_onsale
            "offsale" -> R.string.event_status_offsale
            "cancelled", "canceled" -> R.string.event_status_cancelled
            "postponed" -> R.string.event_status_postponed
            "rescheduled" -> R.string.event_status_rescheduled
            else -> null
        }
        showInfo(R.id.detailStatus, R.id.detailStatus, statusText?.let { getString(it) })
        val ticketButton = findViewById<MaterialButton>(R.id.getTicketsButton)
        val bookingUrl = com.example.sidequest.events.EventLinks.bookingUrl(selectedEvent.ticketUrl)
        ticketButton.visibility = if (bookingUrl == null) View.GONE else View.VISIBLE
        if (selectedEvent.status != null && selectedEvent.status != "onsale") {
            ticketButton.setText(R.string.view_ticketmaster)
        }
        if (selectedEvent.entryCost == "Price unavailable") {
            findViewById<TextView>(R.id.detailEntryCost).setText(R.string.check_ticket_prices)
        }
        ticketButton.setOnClickListener {
            bookingUrl?.let { url ->
                try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                catch (_: ActivityNotFoundException) {
                    Snackbar.make(ticketButton, R.string.booking_browser_unavailable, Snackbar.LENGTH_LONG).show()
                }
            }
        }
        val locationButton = findViewById<MaterialButton>(R.id.viewLocationButton)
        locationButton.isEnabled = selectedEvent.hasCoordinates
        if (!selectedEvent.hasCoordinates) {
            locationButton.setText(R.string.event_location_unavailable)
        }
        locationButton.setOnClickListener {
            // A geo intent lets the user use their preferred map app without another API call.
            // Encode the label so punctuation in venue names cannot alter the query.
            val coordinates = "${selectedEvent.latitude},${selectedEvent.longitude}"
            val venue = Uri.encode("$coordinates (${selectedEvent.location})")
            val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$coordinates?q=$venue"))
            try {
                startActivity(mapIntent)
            } catch (_: ActivityNotFoundException) {
                Snackbar.make(locationButton, R.string.event_map_app_unavailable,
                    Snackbar.LENGTH_LONG).show()
            }
        }

        val savedModel = ViewModelProvider(this)[SavedQuestViewModel::class.java]
        val saveButton = findViewById<MaterialButton>(R.id.saveQuestButton)
        val saveFeedback = findViewById<TextView>(R.id.savedQuestFeedback)
        saveButton.setOnClickListener { savedModel.toggle() }
        savedModel.state.observe(this) { state ->
            saveButton.isEnabled = !state.busy
            saveButton.setText(when {
                state.busy && state.saved == null -> R.string.saved_quest_checking
                state.busy && state.saved == true -> R.string.saved_quest_removing
                state.busy -> R.string.saved_quest_saving
                state.saved == null -> R.string.saved_quest_retry
                state.saved -> R.string.unsave_quest
                else -> R.string.save_quest
            })
            saveFeedback.visibility = if (state.message == null) View.GONE else View.VISIBLE
            state.message?.let { saveFeedback.setText(it) }
            saveFeedback.setTextColor(com.google.android.material.color.MaterialColors.getColor(
                saveFeedback, if (state.failed) androidx.appcompat.R.attr.colorError
                else com.google.android.material.R.attr.colorOnSurfaceVariant))
        }
        savedModel.bind(selectedEvent)

        // Scheduling is different to bookmarking: each has its own Firestore document.
        val scheduleModel = ViewModelProvider(this)[
            com.example.sidequest.schedule.ScheduledQuestViewModel::class.java]
        attendanceModel = ViewModelProvider(this)[
            com.example.sidequest.attendance.AttendanceViewModel::class.java]
        attendanceModel.bind(selectedEvent)
        com.example.sidequest.attendance.AttendanceController(this, attendanceModel)
        val renderAttendance: (com.example.sidequest.attendance.AttendanceState) -> Unit = { state ->
            findViewById<MaterialButton>(R.id.attendanceButton).apply {
                isEnabled = !state.busy && state.checkedIn != true && !currentCancelled
                setIconResource(if (state.checkedIn == true) R.drawable.ic_achievement_medal else R.drawable.ic_location_pin)
                setText(when {
                    state.busy -> R.string.attendance_working
                    state.checkedIn == true -> R.string.attendance_completed
                    currentCancelled -> R.string.event_status_cancelled
                    state.checkedIn == null -> R.string.attendance_retry
                    else -> R.string.attendance_action
                })
            }
            findViewById<TextView>(R.id.attendanceFeedback).setText(state.message)
            findViewById<View>(R.id.attendanceProgress).visibility = if (state.busy) View.VISIBLE else View.GONE
            // onResume handles any reward while the Activity state was saved.
            if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) showPendingReward()
        }
        attendanceModel.state.observe(this) { renderAttendance(it) }
        val scheduleButton = findViewById<MaterialButton>(R.id.addToScheduleButton)
        val reminderControls = com.example.sidequest.notifications.EventReminderController(this, selectedEvent)
        val scheduleFeedback = findViewById<TextView>(R.id.scheduleQuestFeedback)
        scheduleButton.setOnClickListener { scheduleModel.toggle() }
        val renderSchedule: (com.example.sidequest.schedule.ScheduledQuestState) -> Unit = { state ->
            reminderControls.setScheduled(state.scheduled == true && !state.busy)
            attendanceModel.setScheduled(state.scheduled)
            scheduleButton.isEnabled = !state.busy && (!currentCancelled || state.scheduled != false)
            scheduleButton.setText(when {
                state.busy && state.scheduled == null -> R.string.scheduled_quest_checking
                state.busy && state.scheduled == true -> R.string.scheduled_quest_removing
                state.busy -> R.string.scheduled_quest_saving
                state.scheduled == null -> R.string.scheduled_quest_retry
                state.scheduled -> R.string.remove_from_schedule
                currentCancelled -> R.string.event_status_cancelled
                else -> R.string.add_to_schedule
            })

            scheduleFeedback.visibility = if (state.message == null) View.GONE else View.VISIBLE
            state.message?.let { scheduleFeedback.setText(it) }
            scheduleFeedback.setTextColor(com.google.android.material.color.MaterialColors.getColor(
                scheduleFeedback, androidx.appcompat.R.attr.colorError))
        }
        scheduleModel.state.observe(this) { renderSchedule(it) }
        scheduleModel.bind(selectedEvent)
        communityStatus = ViewModelProvider(this)[
            com.example.sidequest.community.CommunityDetailsViewModel::class.java]
        communityStatus.bind(selectedEvent)
        communityStatus.event.observe(this) { current ->
            reminderControls.bind(current)
            currentCancelled = com.example.sidequest.community.CommunityCancellation.isCancelled(current.status)
            if (currentCancelled) {
                findViewById<TextView>(R.id.detailStatus).apply {
                    visibility = View.VISIBLE
                    setText(R.string.event_status_cancelled)
                    setTextColor(com.google.android.material.color.MaterialColors.getColor(
                        this, androidx.appcompat.R.attr.colorError))
                }
                ticketButton.visibility = View.GONE
            }
            findViewById<TextView>(R.id.detailCancellationReason).apply {
                visibility = if (currentCancelled && !current.cancellationReason.isNullOrBlank()) View.VISIBLE else View.GONE
                text = current.cancellationReason?.let { getString(R.string.community_cancelled_reason, it) }
            }
            savedModel.bind(current)
            scheduleModel.bind(current)
            attendanceModel.bind(current)
            attendanceModel.state.value?.let { renderAttendance(it) }
            scheduleModel.state.value?.let { renderSchedule(it) }
        }

        // Return to the previous screen
        backButton.setOnClickListener {
            finish()
        }
    }
}

package com.example.sidequest.explore

import androidx.appcompat.app.AppCompatActivity
import androidx.core.util.Pair
import com.example.sidequest.R
import com.example.sidequest.events.EventDateRange
import com.example.sidequest.events.TicketmasterPreviewViewModel
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Calendar UI only, the ViewModel restarts the API search when dates change. */
class EventDateFilterController(
    private val activity: AppCompatActivity,
    private val model: TicketmasterPreviewViewModel
) {
    init {
        // FragmentManager restores an open picker after rotation. Reconnect its callback.
        @Suppress("UNCHECKED_CAST")
        val restored = activity.supportFragmentManager.findFragmentByTag(TAG)
            as? MaterialDatePicker<Pair<Long, Long>>
        restored?.let { connect(it) }
    }

    fun show() {
        MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.event_dates_title)
            .setItems(R.array.event_date_options) { _, option ->
                if (option == 0) showCalendar() else model.selectDates(null)
            }.show()
    }

    fun label(): String {
        val range = model.dateRange ?: return activity.getString(R.string.event_dates_any)
        val format = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return activity.getString(R.string.event_dates_selected,
            format.format(Date(range.firstDay)), format.format(Date(range.lastDay)))
    }

    private fun showCalendar() {
        if (activity.supportFragmentManager.findFragmentByTag(TAG) != null) return
        val builder = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText(R.string.event_dates_choose)
            .setCalendarConstraints(CalendarConstraints.Builder()
                .setValidator(DateValidatorPointForward.now()).build())
        model.dateRange?.let { builder.setSelection(Pair(it.firstDay, it.lastDay)) }
        val picker = builder.build()
        connect(picker)
        picker.show(activity.supportFragmentManager, TAG)
    }

    private fun connect(picker: MaterialDatePicker<Pair<Long, Long>>) {
        picker.clearOnPositiveButtonClickListeners()
        picker.addOnPositiveButtonClickListener { dates ->
            model.selectDates(EventDateRange(dates.first, dates.second))
        }
    }

    private companion object { const val TAG = "event_date_range" }
}

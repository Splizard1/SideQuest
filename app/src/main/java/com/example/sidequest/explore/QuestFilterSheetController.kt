package com.example.sidequest.explore

import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import com.example.sidequest.R
import com.example.sidequest.events.TicketmasterPreview
import com.example.sidequest.events.TicketmasterPreviewViewModel
import com.example.sidequest.location.SearchLocationController
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton

/** The same filter sheet serves the Quest Board and Map, using each screen's search model. */
class QuestFilterSheetController(
    private val activity: AppCompatActivity,
    private val model: TicketmasterPreviewViewModel,
    private val locationControls: SearchLocationController,
    private val dateControls: EventDateFilterController,
    private val doneText: Int = R.string.quest_filters_done
) : DefaultLifecycleObserver {
    private var sheet: BottomSheetDialog? = null
    init { activity.lifecycle.addObserver(this) }

    fun show() {
        if (activity.supportFragmentManager.isStateSaved || sheet?.isShowing == true) return
        val dialog = BottomSheetDialog(activity)
        sheet = dialog
        val content = activity.layoutInflater.inflate(R.layout.sheet_quest_filters, null)
        dialog.setContentView(content)
        val observer = Observer<TicketmasterPreview> {
            content.findViewById<TextView>(R.id.filterAreaSummary).text = activity.getString(
                R.string.search_area_button, model.settings.locationName, model.settings.radiusMiles)
            content.findViewById<TextView>(R.id.filterDatesSummary).text = dateControls.label()
            content.findViewById<View>(R.id.filterClearDatesButton).visibility =
                if (model.dateRange == null) View.GONE else View.VISIBLE
        }
        model.preview.observe(activity, observer)
        content.findViewById<View>(R.id.filterAreaButton).setOnClickListener { locationControls.showDialog() }
        content.findViewById<View>(R.id.filterDatesButton).setOnClickListener { dateControls.showCalendar() }
        content.findViewById<View>(R.id.filterClearDatesButton).setOnClickListener { model.selectDates(null) }
        content.findViewById<MaterialButton>(R.id.filterDoneButton).apply {
            setText(doneText)
            setOnClickListener { dialog.dismiss() }
        }
        dialog.setOnDismissListener {
            model.preview.removeObserver(observer)
            sheet = null
        }
        dialog.setOnShowListener {
            dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            dialog.behavior.skipCollapsed = true
        }
        dialog.show()
    }

    override fun onDestroy(owner: LifecycleOwner) { sheet?.dismiss() }
}

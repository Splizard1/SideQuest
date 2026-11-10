package com.example.sidequest.map

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.sidequest.R
import com.example.sidequest.events.Event
import com.example.sidequest.events.TicketmasterPreviewViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

/** Fragment arguments and results keep this picker working through Activity recreation. */
class VenueEventsBottomSheet : BottomSheetDialogFragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View =
        inflater.inflate(R.layout.sheet_venue_events, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<TextView>(R.id.venueEventsLocation).text =
            requireArguments().getString("venue")
        val list = view.findViewById<RecyclerView>(R.id.venueEventsList)
        list.layoutManager = LinearLayoutManager(requireContext())
        view.findViewById<View>(R.id.closeVenueEvents).setOnClickListener { dismiss() }

        // Use the Activity's existing data so no extra API calls.
        val model = ViewModelProvider(requireActivity())[TicketmasterPreviewViewModel::class.java]
        val ids = requireArguments().getStringArrayList("event_ids").orEmpty().toSet()
        model.preview.observe(viewLifecycleOwner) { result ->
            val events = result.events.filter { it.id in ids }
            list.adapter = VenueEventAdapter(events) { event ->
                parentFragmentManager.setFragmentResult(RESULT, Bundle().apply {
                    putString(EVENT_ID, event.id)
                })
                dismiss()
            }
            view.findViewById<TextView>(R.id.venueEventsStatus).apply {
                visibility = if (events.isEmpty()) View.VISIBLE else View.GONE
                setText(if (result.loading) R.string.ticketmaster_loading
                    else R.string.venue_events_unavailable)
            }
        }

        val padding = view.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(view) { target, insets ->
            val bottom = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            target.setPadding(target.paddingLeft, target.paddingTop, target.paddingRight, padding + bottom)
            insets
        }
        ViewCompat.requestApplyInsets(view)
    }

    override fun onStart() {
        super.onStart()
        // A bounded sheet and weighted RecyclerView keep long venue lists scrollable.
        val sheetDialog = dialog as? BottomSheetDialog ?: return
        val sheet = sheetDialog.findViewById<View>(
            com.google.android.material.R.id.design_bottom_sheet) ?: return
        sheet.layoutParams = sheet.layoutParams.apply {
            height = (resources.displayMetrics.heightPixels * 0.85f).toInt()
        }
        sheetDialog.behavior.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
        }
    }

    companion object {
        const val TAG = "venue_event_picker"
        const val RESULT = "venue_event_selected"
        const val EVENT_ID = "event_id"

        fun newInstance(events: List<Event>) = VenueEventsBottomSheet().apply {
            arguments = Bundle().apply {
                putString("venue", events.firstOrNull()?.location.orEmpty())
                putStringArrayList("event_ids", ArrayList(events.map { it.id }))
            }
        }
    }
}

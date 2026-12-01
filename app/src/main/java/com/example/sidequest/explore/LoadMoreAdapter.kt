package com.example.sidequest.explore

import com.example.sidequest.R
import com.example.sidequest.events.TicketmasterPreview

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton

/** An optional final row, displayed after the quest cards. */
class LoadMoreAdapter(private val onLoadMore: () -> Unit) :
    RecyclerView.Adapter<LoadMoreAdapter.Holder>() {
    private var state = TicketmasterPreview()

    class Holder(val button: MaterialButton) : RecyclerView.ViewHolder(button)

    fun update(newState: TicketmasterPreview) {
        val wasVisible = state.hasMore
        state = newState
        when {
            !wasVisible && state.hasMore -> notifyItemInserted(0)
            wasVisible && !state.hasMore -> notifyItemRemoved(0)
            state.hasMore -> notifyItemChanged(0)
        }
    }

    override fun getItemCount() = if (state.hasMore) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context)
            .inflate(R.layout.item_load_more, parent, false) as MaterialButton)

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.button.isEnabled = !state.loading && !state.loadingMore
        holder.button.setText(when {
            state.loadingMore -> R.string.loading_more_events
            state.ticketmasterError != null -> R.string.retry_more_events
            else -> R.string.load_more_events
        })
        holder.button.setOnClickListener { onLoadMore() }
    }
}

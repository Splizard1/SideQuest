package com.example.sidequest.map

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sidequest.R
import com.example.sidequest.events.Event
import com.google.android.material.button.MaterialButton
import com.koushikdutta.ion.Ion

/** Compact selectable cards, separate from Explore's larger quest cards. */
class VenueEventAdapter(
    private val events: List<Event>,
    private val onSelect: (Event) -> Unit
) : RecyclerView.Adapter<VenueEventAdapter.Holder>() {
    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val image: ImageView = view.findViewById(R.id.venueEventImage)
        val title: TextView = view.findViewById(R.id.venueEventTitle)
        val date: TextView = view.findViewById(R.id.venueEventDate)
        val price: TextView = view.findViewById(R.id.venueEventPrice)
        val select: MaterialButton = view.findViewById(R.id.selectVenueEvent)
    }

    override fun getItemCount() = events.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_venue_event, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val event = events[position]
        holder.title.text = event.title
        holder.date.text = holder.itemView.context.getString(
            R.string.map_event_datetime, event.date, event.time)
        holder.price.text = event.entryCost
        Ion.with(holder.image)
            .placeholder(R.drawable.ic_quest_landscape)
            .error(R.drawable.ic_quest_landscape)
            .load(event.imageUrl)
        // The whole card and its labelled action select the same event.
        holder.itemView.setOnClickListener { onSelect(event) }
        holder.select.setOnClickListener { onSelect(event) }
        holder.select.contentDescription = holder.itemView.context.getString(
            R.string.select_venue_event_description, event.title)
    }
}


package com.example.sidequest.explore

import com.example.sidequest.R
import com.example.sidequest.events.Event

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.DiffUtil
import com.google.android.material.chip.Chip
import com.koushikdutta.ion.Ion

class QuestAdapter(
    events: List<Event>,
    private val reminderSummary: ((Event) -> String?)? = null,
    private val onQuestClick: (Event) -> Unit
) : ListAdapter<Event, QuestAdapter.QuestViewHolder>(EventDiff) {

    init {
        // Restore scroll only after real cards exist, rather than anchoring to an empty list.
        stateRestorationPolicy = RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY
        submitList(events)
    }

    // Only insert/update changed cards, so Load more does not jump back to the top.
    private object EventDiff : DiffUtil.ItemCallback<Event>() {
        override fun areItemsTheSame(oldItem: Event, newItem: Event) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Event, newItem: Event) = oldItem == newItem
    }

    // Holds references to the views inside one card
    class QuestViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val image: ImageView =
            itemView.findViewById(R.id.questImage)

        val title: TextView =
            itemView.findViewById(R.id.questTitle)

        val date: TextView =
            itemView.findViewById(R.id.questDate)

        val location: TextView =
            itemView.findViewById(R.id.questLocation)

        val category: Chip =
            itemView.findViewById(R.id.questCategory)

    }

    // Creates a card layout when RecyclerView needs one
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): QuestViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_quest, parent, false)

        return QuestViewHolder(view)
    }

    // Fills the card with a particular event's data
    override fun onBindViewHolder(
        holder: QuestViewHolder,
        position: Int
    ) {
        val event = getItem(position)
        holder.itemView.findViewById<TextView>(R.id.questReminderSummary).apply {
            text = reminderSummary?.invoke(event)
            visibility = if (text.isNullOrBlank()) View.GONE else View.VISIBLE
        }

        // Ion replaces/cancels the previous image request when RecyclerView reuses this view.
        Ion.with(holder.image)
            .placeholder(R.drawable.ic_quest_landscape)
            .error(R.drawable.ic_quest_landscape)
            .load(event.imageUrl)
        holder.itemView.findViewById<TextView>(R.id.questCancellation).apply {
            visibility = if (com.example.sidequest.community.CommunityCancellation.isCancelled(event.status))
                View.VISIBLE else View.GONE
        }
        holder.title.text = event.title
        holder.date.text = event.date
        holder.location.text = event.location
        holder.category.text = event.category
        holder.category.chipIcon = androidx.appcompat.content.res.AppCompatResources.getDrawable(
            holder.itemView.context, com.example.sidequest.events.QuestCategoryIcons.drawable(event.category))
        holder.category.isChipIconVisible = true

        // The entire card is touchable
        holder.itemView.setOnClickListener {
            onQuestClick(event)
        }
    }
}

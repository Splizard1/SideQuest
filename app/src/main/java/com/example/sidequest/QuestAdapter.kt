
package com.example.sidequest

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip

class QuestAdapter(
    private val events: List<Event>,
    private val onQuestClick: (Event) -> Unit
) : RecyclerView.Adapter<QuestAdapter.QuestViewHolder>() {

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

        val button: MaterialButton =
            itemView.findViewById(R.id.viewQuestButton)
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
        val event = events[position]

        holder.image.setImageResource(event.imageResId)
        holder.title.text = event.title
        holder.date.text = event.date
        holder.location.text = event.location
        holder.category.text = event.category

        holder.button.setOnClickListener {
            onQuestClick(event)
        }
    }

    // Tells RecyclerView how many events exist
    override fun getItemCount(): Int = events.size
}

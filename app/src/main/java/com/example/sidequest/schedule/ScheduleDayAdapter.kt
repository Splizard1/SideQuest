package com.example.sidequest.schedule

import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sidequest.R
import java.text.SimpleDateFormat
import java.util.Locale

/** A single heading placed before the existing quest card adapter for each day. */
class ScheduleDayAdapter(private val day: String?, private val fallback: String) :
    RecyclerView.Adapter<ScheduleDayAdapter.Holder>() {
    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val text: TextView = view.findViewById(R.id.scheduleDayTitle)
    }
    override fun getItemCount() = 1
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_schedule_day, parent, false))
    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.text.text = day?.let {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.UK).parse(it)
            date?.let { value -> SimpleDateFormat("EEEE, d MMM yyyy", Locale.UK).format(value) }
        } ?: fallback
    }
}

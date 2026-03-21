package org.thoughtcrime.securesms.eventschedule

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import org.thoughtcrime.securesms.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EventScheduleAdapter(
  private val onEventClickListener: OnEventClickListener? = null
) : RecyclerView.Adapter<EventScheduleAdapter.EventCardViewHolder>() {

  interface OnEventClickListener {
    fun onEventClick(event: Event)
  }

  private var items: List<Event> = emptyList()

  fun submitList(events: List<Event>) {
    items = events
    notifyDataSetChanged()
  }

  override fun getItemCount(): Int = items.size

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventCardViewHolder {
    val view = LayoutInflater.from(parent.context).inflate(R.layout.item_event_card, parent, false)
    return EventCardViewHolder(view)
  }

  override fun onBindViewHolder(holder: EventCardViewHolder, position: Int) {
    holder.bind(items[position], onEventClickListener)
  }

  class EventCardViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    private val titleText: TextView = itemView.findViewById(R.id.event_title)
    private val dateText: TextView = itemView.findViewById(R.id.event_date)
    private val timeText: TextView = itemView.findViewById(R.id.event_time)
    private val locationText: TextView = itemView.findViewById(R.id.event_location)

    private val dateFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

    fun bind(event: Event, clickListener: OnEventClickListener?) {
      titleText.text = event.title
      dateText.text = dateFormat.format(Date(event.date))
      timeText.text = timeFormat.format(Date(event.time))

      val displayText = event.location.ifBlank { event.description }
      if (displayText.isNotBlank()) {
        locationText.text = displayText
        locationText.visibility = View.VISIBLE
      } else {
        locationText.visibility = View.GONE
      }

      itemView.setOnClickListener {
        clickListener?.onEventClick(event)
      }
    }
  }
}

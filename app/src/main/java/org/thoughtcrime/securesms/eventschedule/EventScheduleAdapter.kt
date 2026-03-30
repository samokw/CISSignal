package org.thoughtcrime.securesms.eventschedule

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.recipients.RecipientId
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar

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
    private val meetingBadge: TextView = itemView.findViewById(R.id.meeting_badge)
    private val participantsText: TextView = itemView.findViewById(R.id.event_participants)

    private val dateFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

    fun bind(event: Event, clickListener: OnEventClickListener?) {
      titleText.text = event.title
      dateText.text = dateFormat.format(Date(event.date))

      val calendar = java.util.Calendar.getInstance()
      calendar.timeInMillis = event.date
      calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
      calendar.set(java.util.Calendar.MINUTE, 0)
      calendar.set(java.util.Calendar.SECOND, 0)
      calendar.set(java.util.Calendar.MILLISECOND, 0)

      val fullEventTime = calendar.timeInMillis + event.time

      timeText.text = timeFormat.format(Date(fullEventTime))
      meetingBadge.isVisible = event.isMeeting

      val displayText = event.location.ifBlank { event.description }
      if (displayText.isNotBlank()) {
        locationText.text = displayText
        locationText.visibility = View.VISIBLE
      } else {
        locationText.visibility = View.GONE
      }

      if (event.isMeeting && event.participantIds.isNotEmpty()) {
        val names = event.participantIds.mapNotNull { id ->
          runCatching {
            Recipient.resolved(RecipientId.from(id)).getShortDisplayName(itemView.context)
          }.getOrNull()
        }
        if (names.isNotEmpty()) {
          participantsText.text = names.joinToString(", ")
          participantsText.visibility = View.VISIBLE
        } else {
          participantsText.visibility = View.GONE
        }
      } else {
        participantsText.visibility = View.GONE
      }

      itemView.setOnClickListener {
        clickListener?.onEventClick(event)
      }
    }
  }
}

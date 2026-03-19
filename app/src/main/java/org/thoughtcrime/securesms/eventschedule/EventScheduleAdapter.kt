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

class EventScheduleAdapter(
  private val onEventClickListener: OnEventClickListener? = null
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

  interface OnEventClickListener {
    fun onEventClick(event: Event)
  }

  companion object {
    private const val VIEW_TYPE_MONTH_HEADER = 0
    private const val VIEW_TYPE_EVENT_CARD = 1
  }

  sealed class ListItem {
    data class MonthHeader(val monthLabel: String) : ListItem()
    data class EventItem(val event: Event) : ListItem()
  }

  private var items: List<ListItem> = emptyList()

  fun submitList(events: List<Event>) {
    items = buildGroupedList(events)
    notifyDataSetChanged()
  }

  private fun buildGroupedList(events: List<Event>): List<ListItem> {
    val result = mutableListOf<ListItem>()
    val monthFormat = SimpleDateFormat("MMMM", Locale.getDefault())
    var currentMonth = ""

    for (event in events) {
      val monthLabel = monthFormat.format(Date(event.date))
      if (monthLabel != currentMonth) {
        currentMonth = monthLabel
        result.add(ListItem.MonthHeader(monthLabel))
      }
      result.add(ListItem.EventItem(event))
    }
    return result
  }

  override fun getItemViewType(position: Int): Int {
    return when (items[position]) {
      is ListItem.MonthHeader -> VIEW_TYPE_MONTH_HEADER
      is ListItem.EventItem -> VIEW_TYPE_EVENT_CARD
    }
  }

  override fun getItemCount(): Int = items.size

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
    val inflater = LayoutInflater.from(parent.context)
    return when (viewType) {
      VIEW_TYPE_MONTH_HEADER -> {
        val view = inflater.inflate(R.layout.item_event_month_header, parent, false)
        MonthHeaderViewHolder(view)
      }
      VIEW_TYPE_EVENT_CARD -> {
        val view = inflater.inflate(R.layout.item_event_card, parent, false)
        EventCardViewHolder(view)
      }
      else -> throw IllegalArgumentException("Unknown view type: $viewType")
    }
  }

  override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
    when (val item = items[position]) {
      is ListItem.MonthHeader -> (holder as MonthHeaderViewHolder).bind(item)
      is ListItem.EventItem -> (holder as EventCardViewHolder).bind(item.event, onEventClickListener)
    }
  }

  class MonthHeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    private val monthText: TextView = itemView.findViewById(R.id.month_header_text)

    fun bind(header: ListItem.MonthHeader) {
      monthText.text = header.monthLabel
    }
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
      timeText.text = timeFormat.format(Date(event.time))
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

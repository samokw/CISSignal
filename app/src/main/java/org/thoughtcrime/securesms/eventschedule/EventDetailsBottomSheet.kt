package org.thoughtcrime.securesms.eventschedule

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import org.thoughtcrime.securesms.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar

/**
 * Bottom sheet displaying event details with action buttons.
 */
class EventDetailsBottomSheet : BottomSheetDialogFragment() {

  private lateinit var event: Event
  private var onEditClicked: ((Event) -> Unit)? = null
  private var onDeleteClicked: ((Event) -> Unit)? = null
  private var onShareClicked: ((Event) -> Unit)? = null
  private var onNotificationClicked: ((Event) -> Unit)? = null
  private var onMeetingClicked: ((Event) -> Unit)? = null

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View? {
    return inflater.inflate(R.layout.event_details_bottom_sheet, container, false)
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    //I genuinely don't know why it shows an error but it works fine
    val titleView = view.findViewById<TextView>(R.id.event_title)
    val dateView = view.findViewById<TextView>(R.id.event_date)
    val timeView = view.findViewById<TextView>(R.id.event_time)
    val locationSection = view.findViewById<LinearLayout>(R.id.location_section)
    val locationView = view.findViewById<TextView>(R.id.event_location)
    val notesSection = view.findViewById<LinearLayout>(R.id.notes_section)
    val notesView = view.findViewById<TextView>(R.id.event_notes)

    val notificationButton = view.findViewById<LinearLayout>(R.id.notification_button)
    val meetingButton = view.findViewById<LinearLayout>(R.id.meeting_button)
    val editButton = view.findViewById<LinearLayout>(R.id.edit_button)
    val deleteButton = view.findViewById<LinearLayout>(R.id.delete_button)
    val shareButton = view.findViewById<LinearLayout>(R.id.share_button)

    // Format date and time
    val dateFormat = SimpleDateFormat("EEEE, MMMM d'st' yyyy", Locale.getDefault())
    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

    titleView.text = event.title
    dateView.text = dateFormat.format(Date(event.date))

    val calendar = Calendar.getInstance()
    calendar.timeInMillis = event.date
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val fullEventTime = calendar.timeInMillis + event.time

    timeView.text = timeFormat.format(Date(fullEventTime))

    // Show/hide optional fields
    if (event.location.isNotBlank()) {
      locationSection.isVisible = true
      locationView.text = event.location
    } else {
      locationSection.isVisible = false
    }

    if (event.description.isNotBlank()) {
      notesSection.isVisible = true
      notesView.text = event.description
    } else {
      notesSection.isVisible = false
    }

    meetingButton.isVisible = event.isMeeting

    // Button click listeners
    notificationButton.setOnClickListener {
      onNotificationClicked?.invoke(event)
      dismiss()
    }

    meetingButton.setOnClickListener {
      onMeetingClicked?.invoke(event)
      dismiss()
    }

    editButton.setOnClickListener {
      onEditClicked?.invoke(event)
      dismiss()
    }

    deleteButton.setOnClickListener {
      onDeleteClicked?.invoke(event)
      dismiss()
    }

    shareButton.setOnClickListener {
      onShareClicked?.invoke(event)
      dismiss()
    }
  }

  companion object {
    const val TAG = "EventDetailsBottomSheet"

    fun create(
      event: Event,
      onEdit: (Event) -> Unit,
      onDelete: (Event) -> Unit,
      onShare: (Event) -> Unit,
      onNotification: (Event) -> Unit,
      onMeeting: (Event) -> Unit = {}
    ): EventDetailsBottomSheet {
      return EventDetailsBottomSheet().apply {
        this.event = event
        this.onEditClicked = onEdit
        this.onDeleteClicked = onDelete
        this.onShareClicked = onShare
        this.onNotificationClicked = onNotification
        this.onMeetingClicked = onMeeting
      }
    }
  }
}
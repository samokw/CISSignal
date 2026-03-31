package org.thoughtcrime.securesms.eventschedule

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.signal.core.util.logging.Log
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.groups.GroupManager
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.recipients.RecipientId
import org.thoughtcrime.securesms.util.CommunicationActions

/**
 * Fragment for displaying the list of scheduled events.
 */
class EventScheduleFragment : Fragment(), EventScheduleAdapter.OnEventClickListener {

  private lateinit var recyclerView: RecyclerView
  private lateinit var emptyStateText: TextView
  private lateinit var adapter: EventScheduleAdapter
  private lateinit var currentSortOption: EventSortOption

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View? {
    return inflater.inflate(R.layout.fragment_event_schedule, container, false)
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    currentSortOption = EventSortOption.getSaved(requireContext())

    recyclerView = view.findViewById(R.id.events_recycler_view)
    emptyStateText = view.findViewById(R.id.empty_state_text)
    val addButton: ImageButton = view.findViewById(R.id.add_event_button)
    val filterTextButton: TextView = view.findViewById(R.id.filter_text_button)

    adapter = EventScheduleAdapter(this)
    recyclerView.layoutManager = LinearLayoutManager(requireContext())
    recyclerView.adapter = adapter

    addButton.setOnClickListener {
      showCreateEventDialog()
    }

    filterTextButton.setOnClickListener {
      showSortDialog()
    }

    loadEvents()
  }

  override fun onEventClick(event: Event) {
    showEventOptionsDialog(event)
  }

  private fun showSortDialog() {
    val options = arrayOf(
      getString(R.string.EventSchedule_sort_date_earliest),
      getString(R.string.EventSchedule_sort_date_latest),
      getString(R.string.EventSchedule_sort_title_az),
      getString(R.string.EventSchedule_sort_title_za)
    )

    val sortValues = arrayOf(
      EventSortOption.DATE_EARLIEST,
      EventSortOption.DATE_LATEST,
      EventSortOption.TITLE_AZ,
      EventSortOption.TITLE_ZA
    )

    val checkedIndex = sortValues.indexOf(currentSortOption)

    com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
      .setTitle(R.string.EventSchedule_sort_by)
      .setSingleChoiceItems(options, checkedIndex) { dialog, which ->
        currentSortOption = sortValues[which]
        EventSortOption.save(requireContext(), currentSortOption)
        loadEvents()
        dialog.dismiss()
      }
      .show()
  }

  private fun loadEvents() {
    viewLifecycleOwner.lifecycleScope.launch {
      try {
        val events = withContext(Dispatchers.IO) {
          val db = SignalDatabase.eventSchedule
          val existing = db.getAllEvents(currentSortOption)
          Log.d(TAG, "Existing events: ${existing.size}")

          db.getAllEvents(currentSortOption)
        }

        Log.d(TAG, "Displaying ${events.size} events")
        if (events.isEmpty()) {
          recyclerView.isVisible = false
          emptyStateText.isVisible = true
        } else {
          recyclerView.isVisible = true
          emptyStateText.isVisible = false
          adapter.submitList(events)
        }
      } catch (e: Exception) {
        Log.e(TAG, "Failed to load events", e)
        if (isAdded) {
          Toast.makeText(requireContext(), "Failed to load events: ${e.message}", Toast.LENGTH_LONG).show()
          emptyStateText.isVisible = true
          recyclerView.isVisible = false
        }
      }
    }
  }

  private fun showCreateEventDialog() {
    val dialog = CreateEventDialog(
      onEventCreated = {
        loadEvents()
      }
    )
    dialog.show(childFragmentManager, CreateEventDialog.TAG)
  }

  private fun showEventOptionsDialog(event: Event) {
    val bottomSheet = EventDetailsBottomSheet.create(
      event = event,
      onEdit = { showEditEventDialog(it) },
      onDelete = { confirmDeleteEvent(it) },
      onShare = { shareEvent(it) },
      onNotification = { handleNotificationClick(it) },
      onMeeting = { startMeeting(it) }
    )
    bottomSheet.show(childFragmentManager, EventDetailsBottomSheet.TAG)
  }

  private fun handleNotificationClick(event: Event) {
    if (!EventNotificationManager.hasNotificationPermission(requireContext())) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        requestPermissions(
          arrayOf(Manifest.permission.POST_NOTIFICATIONS),
          NOTIFICATION_PERMISSION_REQUEST_CODE
        )
        return
      }
    }

    // Show notification options dialog
    val dialog = NotificationOptionsDialog.create { option ->
      when (option) {
        NotificationOption.ALLOW_ALL_EVENTS -> {
          enableNotificationsForAllEvents()
        }
        NotificationOption.ALLOW_THIS_EVENT -> {
          enableNotificationForEvent(event)
        }
        NotificationOption.NOT_NOW -> {
          // if user declined
        }
      }
    }
    dialog.show(childFragmentManager, NotificationOptionsDialog.TAG)
  }

  private fun enableNotificationsForAllEvents() {
    viewLifecycleOwner.lifecycleScope.launch {
      try {
        val events = withContext(Dispatchers.IO) {
          SignalDatabase.eventSchedule.getAllEvents()
        }

        withContext(Dispatchers.IO) {
          events.forEach { event ->
            val notificationId = EventNotificationManager.scheduleNotification(requireContext(), event)
            val updatedEvent = event.copy(
              notificationsEnabled = true,
              notificationScheduledId = notificationId
            )
            SignalDatabase.eventSchedule.updateEvent(updatedEvent)
          }
        }

        if (isAdded) {
          Toast.makeText(requireContext(), "Notifications enabled for all events", Toast.LENGTH_SHORT).show()
        }
        loadEvents()
      } catch (e: Exception) {
        Log.e(TAG, "Failed to enable notifications for all events", e)
        if (isAdded) {
          Toast.makeText(requireContext(), "Failed to enable notifications", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  private fun enableNotificationForEvent(event: Event) {
    viewLifecycleOwner.lifecycleScope.launch {
      try {
        val notificationId = withContext(Dispatchers.IO) {
          EventNotificationManager.scheduleNotification(requireContext(), event)
        }

        val updatedEvent = event.copy(
          notificationsEnabled = true,
          notificationScheduledId = notificationId
        )

        withContext(Dispatchers.IO) {
          SignalDatabase.eventSchedule.updateEvent(updatedEvent)
        }

        if (isAdded) {
          Toast.makeText(requireContext(), "Notification enabled for ${event.title}", Toast.LENGTH_SHORT).show()
        }
        loadEvents()
      } catch (e: Exception) {
        Log.e(TAG, "Failed to enable notification", e)
        if (isAdded) {
          Toast.makeText(requireContext(), "Failed to enable notification", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  private fun startMeeting(event: Event) {
    viewLifecycleOwner.lifecycleScope.launch {
      try {
        val recipientIds = event.participantIds.map { RecipientId.from(it) }.toSet()

        val callRecipient = try {
          withContext(Dispatchers.IO) {
            val result = GroupManager.createGroup(
              requireContext(),
              recipientIds,
              null,
              event.title,
              0
            )
            Recipient.resolved(result.groupRecipient.id)
          }
        } catch (groupErr: Exception) {
          Log.w(TAG, "Group creation failed, falling back to direct call", groupErr)
          withContext(Dispatchers.IO) {
            Recipient.resolved(recipientIds.first())
          }
        }

        CommunicationActions.startVideoCall(requireActivity(), callRecipient) {
          Toast.makeText(requireContext(), "You are already in a call", Toast.LENGTH_SHORT).show()
        }
      } catch (e: Exception) {
        Log.e(TAG, "Failed to start meeting", e)
        if (isAdded) {
          Toast.makeText(requireContext(), "Failed to start meeting: ${e.message}", Toast.LENGTH_LONG).show()
        }
      }
    }
  }

  private fun showEditEventDialog(event: Event) {
    val dialog = CreateEventDialog(
      onEventCreated = {
        loadEvents()
      },
      eventToEdit = event
    )
    dialog.show(childFragmentManager, CreateEventDialog.TAG)
  }

  private fun shareEvent(event: Event) {
    startActivity(EventShareActivity.createIntent(requireContext(), event.toShareText()))
  }

  private fun confirmDeleteEvent(event: Event) {
    com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
      .setTitle("Delete Event")
      .setMessage("Are you sure you want to delete \"${event.title}\"?")
      .setPositiveButton("Delete") { _, _ ->
        deleteEvent(event)
      }
      .setNegativeButton("Cancel", null)
      .show()
  }

  private fun deleteEvent(event: Event) {
    viewLifecycleOwner.lifecycleScope.launch {
      try {
        withContext(Dispatchers.IO) {
          SignalDatabase.eventSchedule.deleteEvent(event.id)
        }
        if (isAdded) {
          Toast.makeText(requireContext(), "Event deleted", Toast.LENGTH_SHORT).show()
        }
        loadEvents()
      } catch (e: Exception) {
        Log.e(TAG, "Failed to delete event", e)
        if (isAdded) {
          Toast.makeText(requireContext(), "Failed to delete event: ${e.message}", Toast.LENGTH_LONG).show()
        }
      }
    }
  }

  companion object {
    private val TAG = Log.tag(EventScheduleFragment::class)
    private const val NOTIFICATION_PERMISSION_REQUEST_CODE = 1001
  }
}

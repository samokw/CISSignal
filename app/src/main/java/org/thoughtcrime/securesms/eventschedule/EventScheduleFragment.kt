package org.thoughtcrime.securesms.eventschedule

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

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View? {
    return inflater.inflate(R.layout.fragment_event_schedule, container, false)
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    recyclerView = view.findViewById(R.id.events_recycler_view)
    emptyStateText = view.findViewById(R.id.empty_state_text)
    val addButton: ImageButton = view.findViewById(R.id.add_event_button)

    adapter = EventScheduleAdapter(this)
    recyclerView.layoutManager = LinearLayoutManager(requireContext())
    recyclerView.adapter = adapter

    addButton.setOnClickListener {
      showCreateEventDialog()
    }

    loadEvents()
  }

  override fun onEventClick(event: Event) {
    showEventOptionsDialog(event)
  }

  private fun loadEvents() {
    viewLifecycleOwner.lifecycleScope.launch {
      try {
        val events = withContext(Dispatchers.IO) {
          val db = SignalDatabase.eventSchedule
          val existing = db.getAllEvents()
          Log.d(TAG, "Existing events: ${existing.size}")

          db.getAllEvents()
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
    val options = if (event.isMeeting) {
      arrayOf("Edit", "Delete", "Share", "Start Meeting")
    } else {
      arrayOf("Edit", "Delete", "Share")
    }
    com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
      .setTitle(event.title)
      .setItems(options) { _, which ->
        when {
          which == 0 -> showEditEventDialog(event)
          which == 1 -> confirmDeleteEvent(event)
          which == 2 -> shareEvent(event)
          which == 3 && event.isMeeting -> startMeeting(event)
        }
      }
      .show()
  }

  private fun startMeeting(event: Event) {
    viewLifecycleOwner.lifecycleScope.launch {
      try {
        val recipientIds = event.participantIds.map { RecipientId.from(it) }.toSet()
        val groupRecipient = withContext(Dispatchers.IO) {
          val result = GroupManager.createGroup(
            requireContext(),
            recipientIds,
            null,
            event.title,
            0
          )
          Recipient.resolved(result.groupRecipient.id)
        }
        CommunicationActions.startVideoCall(requireActivity(), groupRecipient) {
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
  }
}

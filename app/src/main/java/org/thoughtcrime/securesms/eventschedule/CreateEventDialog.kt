package org.thoughtcrime.securesms.eventschedule

import android.app.Activity
import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import org.signal.core.util.getParcelableArrayListExtraCompat
import org.thoughtcrime.securesms.PushContactSelectionActivity
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.contacts.ContactSelectionDisplayMode
import org.thoughtcrime.securesms.contacts.selection.ContactSelectionArguments
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.groups.SelectionLimits
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.recipients.RecipientId
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Dialog for creating a new event.
 */
class CreateEventDialog(
  private val onEventCreated: () -> Unit,
  private val eventToEdit: Event? = null
) : DialogFragment() {

  private lateinit var titleInput: TextInputEditText
  private lateinit var dateSelector: TextView
  private lateinit var timeSelector: TextView
  private lateinit var locationInput: TextInputEditText
  private lateinit var descriptionInput: TextInputEditText
  private lateinit var meetingSwitch: SwitchMaterial
  private lateinit var participantsSection: LinearLayout
  private lateinit var participantsChipGroup: ChipGroup

  private val selectedParticipants = mutableListOf<RecipientId>()
  private lateinit var contactPickerLauncher: ActivityResultLauncher<Intent>

  private var selectedDate: Long = eventToEdit?.date ?: System.currentTimeMillis()
  private var selectedTime: Long = eventToEdit?.time ?: System.currentTimeMillis()
  private var hasSelectedDate = eventToEdit != null
  private var hasSelectedTime = eventToEdit != null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    contactPickerLauncher = registerForActivityResult(
      ActivityResultContracts.StartActivityForResult()
    ) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        val newIds = result.data
          ?.getParcelableArrayListExtraCompat(PushContactSelectionActivity.KEY_SELECTED_RECIPIENTS, RecipientId::class.java)
          ?: emptyList()
        selectedParticipants.clear()
        selectedParticipants.addAll(newIds)
        rebuildParticipantChips()
      }
    }
  }

  override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
    val view = layoutInflater.inflate(R.layout.dialog_create_event, null)

    titleInput = view.findViewById(R.id.event_title_input)
    dateSelector = view.findViewById(R.id.date_selector)
    timeSelector = view.findViewById(R.id.time_selector)
    locationInput = view.findViewById(R.id.event_location_input)
    descriptionInput = view.findViewById(R.id.event_description_input)
    meetingSwitch = view.findViewById(R.id.meeting_switch)
    participantsSection = view.findViewById(R.id.participants_section)
    participantsChipGroup = view.findViewById(R.id.participants_chip_group)
    val addParticipantsButton = view.findViewById<Button>(R.id.add_participants_button)

    // Pre-populate fields if editing
    eventToEdit?.let { event ->
      titleInput.setText(event.title)
      locationInput.setText(event.location)
      descriptionInput.setText(event.description)

      val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
      dateSelector.text = dateFormat.format(event.date)

      val calendar = Calendar.getInstance()
      calendar.timeInMillis = event.date
      calendar.set(Calendar.HOUR_OF_DAY, 0)
      calendar.set(Calendar.MINUTE, 0)
      calendar.set(Calendar.SECOND, 0)
      calendar.set(Calendar.MILLISECOND, 0)
      val fullEventTime = calendar.timeInMillis + event.time

      val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
      timeSelector.text = timeFormat.format(fullEventTime)

      if (event.isMeeting) {
        meetingSwitch.isChecked = true
        participantsSection.isVisible = true
        selectedParticipants.clear()
        selectedParticipants.addAll(event.participantIds.map { RecipientId.from(it) })
        rebuildParticipantChips()
      }
    }

    // Setting up the date selector
    dateSelector.setOnClickListener {
      showDatePicker()
    }

    // Setting up the time selector
    timeSelector.setOnClickListener {
      showTimePicker()
    }

    meetingSwitch.setOnCheckedChangeListener { _, checked ->
      participantsSection.isVisible = checked
    }

    addParticipantsButton.setOnClickListener {
      val args = ContactSelectionArguments(
        displayMode = ContactSelectionDisplayMode.FLAG_PUSH,
        selectionLimits = SelectionLimits.NO_LIMITS,
        canSelectSelf = false,
        currentSelection = selectedParticipants.toSet()
      )
      val intent = Intent(requireContext(), PushContactSelectionActivity::class.java)
      intent.putExtras(args.toArgumentBundle())
      contactPickerLauncher.launch(intent)
    }

    val dialogTitle = if (eventToEdit != null) "Edit Event" else "Create Event"

    // Initializing the dialog
    val dialog = MaterialAlertDialogBuilder(requireContext())
      .setTitle(dialogTitle)
      .setView(view)
      .setPositiveButton("Submit", null)
      .setNegativeButton("Cancel", null)
      .create()

    // Ensures the dialog doesn't close when there is a validation failure
    dialog.setOnShowListener {
      val submitButton = dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE)
      submitButton.setOnClickListener {
        saveEvent()
      }
    }

    return dialog
  }

  private fun showDatePicker() {
    val calendar = Calendar.getInstance()
    calendar.timeInMillis = selectedDate

    DatePickerDialog(
      requireContext(),
      { _, year, month, dayOfMonth ->
        val newCalendar = Calendar.getInstance()
        newCalendar.set(year, month, dayOfMonth, 0, 0, 0)
        newCalendar.set(Calendar.MILLISECOND, 0)
        selectedDate = newCalendar.timeInMillis
        hasSelectedDate = true

        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        dateSelector.text = dateFormat.format(selectedDate)
      },
      calendar.get(Calendar.YEAR),
      calendar.get(Calendar.MONTH),
      calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
  }

  private fun showTimePicker() {
    val hours = (selectedTime / (60 * 60 * 1000)).toInt()
    val minutes = ((selectedTime % (60 * 60 * 1000)) / (60 * 1000)).toInt()

    TimePickerDialog(
      requireContext(),
      { _, hourOfDay, minute ->
        selectedTime = (hourOfDay * 60 * 60 * 1000L) + (minute * 60 * 1000L)
        hasSelectedTime = true

        // For display purposes
        val displayCalendar = Calendar.getInstance()
        displayCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
        displayCalendar.set(Calendar.MINUTE, minute)
        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
        timeSelector.text = timeFormat.format(displayCalendar.time)
      },
      hours,
      minutes,
      false
    ).show()
  }

  private fun saveEvent() {
    val title = titleInput.text?.toString()?.trim() ?: ""

    // Input Validation
    if (title.isEmpty()) {
      Toast.makeText(
        requireContext(),
        "Event title is required",
        Toast.LENGTH_SHORT
      ).show()
      return
    }

    if (!hasSelectedDate) {
      Toast.makeText(
        requireContext(),
        "Please select a date",
        Toast.LENGTH_SHORT
      ).show()
      return
    }

    if (!hasSelectedTime) {
      Toast.makeText(
        requireContext(),
        "Please select a time",
        Toast.LENGTH_SHORT
      ).show()
      return
    }

    val location = locationInput.text?.toString()?.trim() ?: ""
    val description = descriptionInput.text?.toString()?.trim() ?: ""

    val event = Event(
      id = eventToEdit?.id ?: 0,
      title = title,
      date = selectedDate,
      time = selectedTime,
      location = location,
      description = description,
      isMeeting = meetingSwitch.isChecked,
      participantIds = if (meetingSwitch.isChecked)
        selectedParticipants.map { it.serialize() }
      else emptyList()
    )

    // Saving to the new event table in the database
    if (eventToEdit != null) {
      SignalDatabase.eventSchedule.updateEvent(event)
    } else {
      SignalDatabase.eventSchedule.insertEvent(event)
    }

    // Notify the activity to refresh the list
    onEventCreated()

    dismiss()
  }

  private fun rebuildParticipantChips() {
    participantsChipGroup.removeAllViews()
    for (id in selectedParticipants) {
      val recipient = Recipient.resolved(id)
      val chip = Chip(requireContext()).apply {
        text = recipient.getDisplayName(requireContext())
        isCloseIconVisible = false
      }
      participantsChipGroup.addView(chip)
    }
  }

  companion object {
    const val TAG = "CreateEventDialog"
  }
}

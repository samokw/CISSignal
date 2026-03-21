package org.thoughtcrime.securesms.eventschedule

import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.database.SignalDatabase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
val testBuild = 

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

  private var selectedDate: Long = eventToEdit?.date ?: System.currentTimeMillis()
  private var selectedTime: Long = eventToEdit?.time ?: System.currentTimeMillis()
  private var hasSelectedDate = eventToEdit != null
  private var hasSelectedTime = eventToEdit != null

  override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
    val view = layoutInflater.inflate(R.layout.dialog_create_event, null)

    titleInput = view.findViewById(R.id.event_title_input)
    dateSelector = view.findViewById(R.id.date_selector)
    timeSelector = view.findViewById(R.id.time_selector)
    locationInput = view.findViewById(R.id.event_location_input)
    descriptionInput = view.findViewById(R.id.event_description_input)

    // Pre-populate fields if editing
    eventToEdit?.let { event ->
      titleInput.setText(event.title)
      locationInput.setText(event.location)
      descriptionInput.setText(event.description)

      val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
      dateSelector.text = dateFormat.format(event.date)

      val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
      timeSelector.text = timeFormat.format(event.time)
    }

    // Setting up the date selector
    dateSelector.setOnClickListener {
      showDatePicker()
    }

    // Setting up the time selector
    timeSelector.setOnClickListener {
      showTimePicker()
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
        newCalendar.set(year, month, dayOfMonth)
        selectedDate = newCalendar.timeInMillis
        hasSelectedDate = true

        // Updating the display
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        dateSelector.text = dateFormat.format(selectedDate)
      },
      calendar.get(Calendar.YEAR),
      calendar.get(Calendar.MONTH),
      calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
  }

  private fun showTimePicker() {
    val calendar = Calendar.getInstance()
    calendar.timeInMillis = selectedTime

    TimePickerDialog(
      requireContext(),
      { _, hourOfDay, minute ->
        val newCalendar = Calendar.getInstance()
        newCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
        newCalendar.set(Calendar.MINUTE, minute)
        selectedTime = newCalendar.timeInMillis
        hasSelectedTime = true

        // Updating the display
        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
        timeSelector.text = timeFormat.format(selectedTime)
      },
      calendar.get(Calendar.HOUR_OF_DAY),
      calendar.get(Calendar.MINUTE),
      false // 12-hour format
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
      description = description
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

  companion object {
    const val TAG = "CreateEventDialog"
  }
}

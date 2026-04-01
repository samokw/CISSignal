package org.thoughtcrime.securesms.eventschedule

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.thoughtcrime.securesms.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Filters UI for the event list: optional date (single day) and sort order.
 */
class EventFiltersBottomSheet : BottomSheetDialogFragment() {

  private var onFiltersApplied: (() -> Unit)? = null

  private lateinit var dateValue: TextView
  private lateinit var sortValue: TextView

  private var pendingFilterDate: Long? = null
  private lateinit var pendingSort: EventSortOption

  private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View? {
    return inflater.inflate(R.layout.event_filters_bottom_sheet, container, false)
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    pendingFilterDate = EventDateFilter.getSaved(requireContext())
    pendingSort = EventSortOption.getSaved(requireContext())

    view.findViewById<MaterialToolbar>(R.id.filters_toolbar).setNavigationOnClickListener {
      dismiss()
    }

    dateValue = view.findViewById(R.id.filter_date_value)
    sortValue = view.findViewById(R.id.filter_sort_value)

    view.findViewById<View>(R.id.filter_date_field).setOnClickListener {
      showDatePicker()
    }
    view.findViewById<View>(R.id.filter_sort_field).setOnClickListener {
      showSortDialog()
    }

    view.findViewById<MaterialButton>(R.id.filter_apply_button).setOnClickListener {
      applyFilters()
    }
    view.findViewById<MaterialButton>(R.id.filter_clear_all_button).setOnClickListener {
      clearDraft()
    }

    refreshDateDisplay()
    refreshSortDisplay()
  }

  private fun refreshDateDisplay() {
    val d = pendingFilterDate
    if (d == null) {
      dateValue.setText(R.string.EventSchedule_filter_date_placeholder)
      dateValue.setTextColor(ContextCompat.getColor(requireContext(), R.color.signal_colorOnSurfaceVariant))
    } else {
      dateValue.text = dateFormat.format(d)
      dateValue.setTextColor(ContextCompat.getColor(requireContext(), R.color.signal_colorOnSurface))
    }
  }

  private fun refreshSortDisplay() {
    sortValue.setText(sortLabelRes(pendingSort))
  }

  private fun sortLabelRes(option: EventSortOption): Int {
    return when (option) {
      EventSortOption.DATE_EARLIEST -> R.string.EventSchedule_sort_oldest_to_newest
      EventSortOption.DATE_LATEST -> R.string.EventSchedule_sort_newest_to_oldest
      EventSortOption.TITLE_AZ -> R.string.EventSchedule_sort_title_az_short
      EventSortOption.TITLE_ZA -> R.string.EventSchedule_sort_title_za_short
    }
  }

  private fun showDatePicker() {
    val cal = Calendar.getInstance()
    pendingFilterDate?.let { cal.timeInMillis = it }

    DatePickerDialog(
      requireContext(),
      { _, year, month, dayOfMonth ->
        val next = Calendar.getInstance()
        next.set(year, month, dayOfMonth, 0, 0, 0)
        next.set(Calendar.MILLISECOND, 0)
        pendingFilterDate = next.timeInMillis
        refreshDateDisplay()
      },
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH),
      cal.get(Calendar.DAY_OF_MONTH)
    ).show()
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
    val checked = sortValues.indexOf(pendingSort).coerceAtLeast(0)

    MaterialAlertDialogBuilder(requireContext())
      .setTitle(R.string.EventSchedule_sort_by)
      .setSingleChoiceItems(options, checked) { dialog, which ->
        pendingSort = sortValues[which]
        refreshSortDisplay()
        dialog.dismiss()
      }
      .show()
  }

  private fun clearDraft() {
    pendingFilterDate = null
    pendingSort = EventSortOption.DATE_EARLIEST
    refreshDateDisplay()
    refreshSortDisplay()
  }

  private fun applyFilters() {
    EventSortOption.save(requireContext(), pendingSort)
    EventDateFilter.save(requireContext(), pendingFilterDate)
    onFiltersApplied?.invoke()
    dismiss()
  }

  companion object {
    const val TAG = "EventFiltersBottomSheet"

    fun create(onFiltersApplied: () -> Unit): EventFiltersBottomSheet {
      return EventFiltersBottomSheet().apply {
        this.onFiltersApplied = onFiltersApplied
      }
    }
  }
}

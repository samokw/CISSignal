package org.thoughtcrime.securesms.eventschedule

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import org.thoughtcrime.securesms.R

// selecting notification preferences
class NotificationOptionsDialog : BottomSheetDialogFragment() {

  private var onOptionSelected: ((NotificationOption) -> Unit)? = null

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
  ): View? {
    return inflater.inflate(R.layout.notification_options_dialog, container, false)
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    val allowAllEvents = view.findViewById<TextView>(R.id.allow_all_events)
    val allowThisEvent = view.findViewById<TextView>(R.id.allow_this_event)
    val notNow = view.findViewById<TextView>(R.id.not_now)

    allowAllEvents.setOnClickListener {
      onOptionSelected?.invoke(NotificationOption.ALLOW_ALL_EVENTS)
      dismiss()
    }

    allowThisEvent.setOnClickListener {
      onOptionSelected?.invoke(NotificationOption.ALLOW_THIS_EVENT)
      dismiss()
    }

    notNow.setOnClickListener {
      onOptionSelected?.invoke(NotificationOption.NOT_NOW)
      dismiss()
    }
  }

  companion object {
    const val TAG = "NotificationOptionsDialog"

    fun create(onOptionSelected: (NotificationOption) -> Unit): NotificationOptionsDialog {
      return NotificationOptionsDialog().apply {
        this.onOptionSelected = onOptionSelected
      }
    }
  }
}

enum class NotificationOption {
  ALLOW_ALL_EVENTS,
  ALLOW_THIS_EVENT,
  NOT_NOW
}

package org.thoughtcrime.securesms.eventschedule

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun Event.toShareText(): String {
  val dateFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
  val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
  return buildString {
    appendLine("[Event] $title")
    appendLine()
    appendLine("Date: ${dateFormat.format(Date(date))}")
    appendLine("Time: ${timeFormat.format(Date(time))}")
    if (location.isNotBlank()) appendLine("Location: $location")
    if (description.isNotBlank()) appendLine("Description: $description")
  }.trimEnd()
}

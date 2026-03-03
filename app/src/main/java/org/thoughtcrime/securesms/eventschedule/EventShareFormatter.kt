package org.thoughtcrime.securesms.eventschedule

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val EVENT_PREFIX       = "Title: "
private const val DATE_PREFIX        = "Date: "
private const val TIME_PREFIX        = "Time: "
private const val LOCATION_PREFIX    = "Location: "
private const val DESCRIPTION_PREFIX = "Description "

internal fun Event.toShareText(): String {
  val dateFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
  val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
  return buildString {
    appendLine("$EVENT_PREFIX$title")
    appendLine("$DATE_PREFIX${dateFormat.format(Date(date))}")
    appendLine("$TIME_PREFIX${timeFormat.format(Date(time))}")
    if (location.isNotBlank()) appendLine("$LOCATION_PREFIX$location")
    if (description.isNotBlank()) appendLine("$DESCRIPTION_PREFIX$description")
  }.trimEnd()
}

/** Returns true if the text was produced by [Event.toShareText]. */
fun String.isEventMessage(): Boolean = startsWith(EVENT_PREFIX)

/** Structured data parsed from an event share message. */
data class SharedEventData(
  val title: String,
  val date: String,
  val time: String,
  val location: String,
  val description: String
)

/**
 * Parses the emoji-prefixed event format back into [SharedEventData].
 * Returns null if the string is not an event message.
 */
fun String.parseEventMessage(): SharedEventData? {
  if (!isEventMessage()) return null
  var title = ""
  var date = ""
  var time = ""
  var location = ""
  var description = ""
  for (line in lines()) {
    when {
      line.startsWith(EVENT_PREFIX)       -> title       = line.removePrefix(EVENT_PREFIX)
      line.startsWith(DATE_PREFIX)        -> date        = line.removePrefix(DATE_PREFIX)
      line.startsWith(TIME_PREFIX)        -> time        = line.removePrefix(TIME_PREFIX)
      line.startsWith(LOCATION_PREFIX)    -> location    = line.removePrefix(LOCATION_PREFIX)
      line.startsWith(DESCRIPTION_PREFIX) -> description = line.removePrefix(DESCRIPTION_PREFIX)
    }
  }
  return SharedEventData(title, date, time, location, description)
}

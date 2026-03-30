package org.thoughtcrime.securesms.eventschedule

/**
 * Data model representing an event.
 */
data class Event(
  val id: Long = 0,
  val title: String,
  val date: Long, // Date in milliseconds
  val time: Long, // Time in milliseconds
  val location: String = "",
  val description: String = "",
  val isMeeting: Boolean = false,
  val participantIds: List<String> = emptyList(),
  val notificationsEnabled: Boolean = false,
  val notificationScheduledId: Int = 0 // stores notification id
)

package org.thoughtcrime.securesms.eventschedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class EventTest {

  @Test
  fun `event created with default notification fields`() {
    val calendar = Calendar.getInstance()
    calendar.set(2026, Calendar.APRIL, 1, 0, 0, 0)
    calendar.set(Calendar.MILLISECOND, 0)

    val event = Event(
      id = 1,
      title = "Test Event",
      date = calendar.timeInMillis,
      time = 12 * 60 * 60 * 1000L, // noon
      location = "Test Location",
      description = "Test Description"
    )

    assertFalse(event.notificationsEnabled)
    assertEquals(0, event.notificationScheduledId)
  }

  @Test
  fun `event can be created with notifications enabled`() {
    val calendar = Calendar.getInstance()
    calendar.set(2026, Calendar.APRIL, 1, 0, 0, 0)
    calendar.set(Calendar.MILLISECOND, 0)

    val event = Event(
      id = 1,
      title = "Test Event",
      date = calendar.timeInMillis,
      time = 12 * 60 * 60 * 1000L, // noon
      location = "",
      description = "",
      notificationsEnabled = true,
      notificationScheduledId = 123
    )

    assertTrue(event.notificationsEnabled)
    assertEquals(123, event.notificationScheduledId)
  }

  @Test
  fun `event copy updates notification fields correctly`() {
    val calendar = Calendar.getInstance()
    calendar.set(2026, Calendar.APRIL, 1, 0, 0, 0)
    calendar.set(Calendar.MILLISECOND, 0)

    val originalEvent = Event(
      id = 1,
      title = "Test Event",
      date = calendar.timeInMillis,
      time = 12 * 60 * 60 * 1000L, // noon
      location = "",
      description = "",
      notificationsEnabled = false,
      notificationScheduledId = 0
    )

    val updatedEvent = originalEvent.copy(
      notificationsEnabled = true,
      notificationScheduledId = 456
    )

    assertFalse(originalEvent.notificationsEnabled)
    assertEquals(0, originalEvent.notificationScheduledId)

    assertTrue(updatedEvent.notificationsEnabled)
    assertEquals(456, updatedEvent.notificationScheduledId)
  }

  @Test
  fun `meeting event has participants`() {
    val calendar = Calendar.getInstance()
    calendar.set(2026, Calendar.APRIL, 1, 0, 0, 0)
    calendar.set(Calendar.MILLISECOND, 0)

    val event = Event(
      id = 1,
      title = "Team Meeting",
      date = calendar.timeInMillis,
      time = 12 * 60 * 60 * 1000L, // noon
      location = "",
      description = "",
      isMeeting = true,
      participantIds = listOf("1001", "1002", "1003")
    )

    assertTrue(event.isMeeting)
    assertEquals(3, event.participantIds.size)
  }
}

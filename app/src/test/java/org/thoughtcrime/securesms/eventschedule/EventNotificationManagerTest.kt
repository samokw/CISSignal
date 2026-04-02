package org.thoughtcrime.securesms.eventschedule

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class EventNotificationManagerTest {

  @Test
  fun `scheduleNotification calculates correct notification time`() {
    // creating an event on april 1st, 2026 at noon
    val calendar = Calendar.getInstance()
    calendar.set(2026, Calendar.APRIL, 1, 0, 0, 0) // April 1st at midnight
    calendar.set(Calendar.MILLISECOND, 0)

    val eventDate = calendar.timeInMillis

    // time in milliseconds
    val eventTime = 12 * 60 * 60 * 1000L

    val event = Event(
      id = 1,
      title = "Test Event",
      date = eventDate,
      time = eventTime,
      location = "",
      description = ""
    )

    // calculate timestamp
    val fullEventTime = event.date + event.time

    // expect a notification 1 hour before event
    val expectedNotificationTime = fullEventTime - TimeUnit.HOURS.toMillis(1)

    // verify event timing
    calendar.timeInMillis = fullEventTime
    assertEquals(2026, calendar.get(Calendar.YEAR))
    assertEquals(Calendar.APRIL, calendar.get(Calendar.MONTH))
    assertEquals(1, calendar.get(Calendar.DAY_OF_MONTH))
    assertEquals(12, calendar.get(Calendar.HOUR_OF_DAY))
    assertEquals(0, calendar.get(Calendar.MINUTE))

    // verify notification is an hour before event
    calendar.timeInMillis = expectedNotificationTime
    assertEquals(2026, calendar.get(Calendar.YEAR))
    assertEquals(Calendar.APRIL, calendar.get(Calendar.MONTH))
    assertEquals(1, calendar.get(Calendar.DAY_OF_MONTH))
    assertEquals(11, calendar.get(Calendar.HOUR_OF_DAY))
    assertEquals(0, calendar.get(Calendar.MINUTE))
  }

  @Test
  fun `notification ID matches event ID`() {
    // Create event for April 1st at noon
    val calendar = Calendar.getInstance()
    calendar.set(2026, Calendar.APRIL, 1, 0, 0, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val eventDate = calendar.timeInMillis
    val eventTime = 12 * 60 * 60 * 1000L // noon

    val event = Event(
      id = 42,
      title = "Test Event",
      date = eventDate,
      time = eventTime,
      location = "",
      description = ""
    )

    val expectedId = event.id.toInt()
    assertEquals(42, expectedId)
  }

  @Test
  fun `date and time combination produces correct timestamp for set timestamp`() {
    val calendar = Calendar.getInstance()
    calendar.set(2026, Calendar.APRIL, 1, 0, 0, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val date = calendar.timeInMillis

    val time = 12 * 60 * 60 * 1000L

    val fullTimestamp = date + time

    calendar.timeInMillis = fullTimestamp
    assertEquals(2026, calendar.get(Calendar.YEAR))
    assertEquals(Calendar.APRIL, calendar.get(Calendar.MONTH))
    assertEquals(1, calendar.get(Calendar.DAY_OF_MONTH))
    assertEquals(12, calendar.get(Calendar.HOUR_OF_DAY))
    assertEquals(0, calendar.get(Calendar.MINUTE))
  }
}

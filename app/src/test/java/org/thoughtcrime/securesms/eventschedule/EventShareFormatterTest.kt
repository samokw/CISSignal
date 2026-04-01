package org.thoughtcrime.securesms.eventschedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventShareFormatterTest {

  // TEST 1: verify formatting with all fields present
  @Test
  fun toShareTextFull() {
    val event = Event(
      title = "Birthday",
      date = 1672531200000L,
      time = 1672567200000L,
      location = "Guelph",
      description = "Cake and fun"
    )

    val result = event.toShareText()

    assertTrue(result.contains("Title: Birthday"))
    assertTrue(result.contains("Location: Guelph"))
    assertTrue(result.contains("Description Cake and fun"))
    assertTrue(result.contains("Date: "))
    assertTrue(result.contains("Time: "))
  }

  // TEST 2: verify formatting with optional fields empty
  @Test
  fun toShareTextMinimal() {
    val event = Event(
      title = "Birthday Party",
      date = 1672531200000L,
      time = 1672567200000L,
      location = "",
      description = ""
    )

    val result = event.toShareText()

    assertTrue(result.contains("Title: Birthday Party"))
    assertFalse(result.contains("Location:"))
    assertFalse(result.contains("Description"))
  }

  // TEST 3: verify validation for correctly formatted message
  @Test
  fun isEventMessageValid() {
    val message = "Title: Birthday\nDate: Monday\nTime: 12:00 PM"
    assertTrue(message.isEventMessage())
  }

  // TEST 4: verify validation fails for random text
  @Test
  fun isEventMessageInvalid() {
    val message = "Happy Birthday to you!"
    assertFalse(message.isEventMessage())
  }

  // TEST 5: verify parsing correctly extracts data from a valid message
  @Test
  fun parseEventMessageValid() {
    val message = "Title: Birthday\nDate: Sunday\nTime: 1:00 PM\nLocation: Guelph\nDescription Bring presents"
    val data = message.parseEventMessage()

    assertNotNull(data)
    assertEquals("Birthday", data?.title)
    assertEquals("Sunday", data?.date)
    assertEquals("1:00 PM", data?.time)
    assertEquals("Guelph", data?.location)
    assertEquals("Bring presents", data?.description)
  }

  // TEST 6: verify parsing returns null for invalid format
  @Test
  fun parseEventMessageInvalid() {
    val message = "I'm going to a Birthday in Guelph."
    val data = message.parseEventMessage()

    assertNull(data)
  }

  // TEST 7: verify toShareText for a meeting event includes standard fields
  @Test
  fun toShareTextForMeetingEventIncludesStandardFields() {
    val event = Event(
      title = "Sprint Planning",
      date = 1672531200000L,
      time = 1672567200000L,
      isMeeting = true,
      participantIds = listOf("1", "2")
    )

    val result = event.toShareText()

    assertTrue(result.contains("Title:"))
    assertTrue(result.contains("Date:"))
    assertTrue(result.contains("Time:"))
  }

  // TEST 8: verify isEventMessage returns true for meeting event share text
  @Test
  fun isEventMessageReturnsTrueForMeetingEventShareText() {
    val event = Event(
      title = "Sprint Planning",
      date = 1672531200000L,
      time = 1672567200000L,
      isMeeting = true,
      participantIds = listOf("1")
    )

    val shareText = event.toShareText()

    assertTrue(shareText.isEventMessage())
  }
}

package org.thoughtcrime.securesms.eventschedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationOptionTest {

  @Test
  fun `all notification options exist`() {
    val options = NotificationOption.values()

    assertEquals(3, options.size)
    assertTrue(options.contains(NotificationOption.ALLOW_ALL_EVENTS))
    assertTrue(options.contains(NotificationOption.ALLOW_THIS_EVENT))
    assertTrue(options.contains(NotificationOption.NOT_NOW))
  }

  @Test
  fun `notification options have correct names`() {
    assertEquals("ALLOW_ALL_EVENTS", NotificationOption.ALLOW_ALL_EVENTS.name)
    assertEquals("ALLOW_THIS_EVENT", NotificationOption.ALLOW_THIS_EVENT.name)
    assertEquals("NOT_NOW", NotificationOption.NOT_NOW.name)
  }
}

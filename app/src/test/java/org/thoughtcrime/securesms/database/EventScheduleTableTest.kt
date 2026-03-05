package org.thoughtcrime.securesms.database

import android.app.Application
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.thoughtcrime.securesms.eventschedule.Event
import org.thoughtcrime.securesms.testutil.SignalDatabaseRule

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, application = Application::class)
class EventScheduleTableTest {

  @get:Rule
  val signalDatabaseRule = SignalDatabaseRule()

  @Test
  fun `getAllEvents when table is empty returns empty list`() {
    assertThat(SignalDatabase.eventSchedule.getAllEvents()).isEmpty()
  }

  @Test
  fun `insertEvent persists all event fields`() {
    val baseTime = 1_735_000_000_000L
    val event = Event(
      title = "Demo Event",
      date = baseTime,
      time = baseTime + 3_600_000L,
      location = "THRN 1200",
      description = "Project presentation"
    )

    val id = SignalDatabase.eventSchedule.insertEvent(event)
    val inserted = SignalDatabase.eventSchedule.getAllEvents().single()

    assertThat(id).isEqualTo(inserted.id)
    assertThat(inserted.title).isEqualTo("Demo Event")
    assertThat(inserted.date).isEqualTo(baseTime)
    assertThat(inserted.time).isEqualTo(baseTime + 3_600_000L)
    assertThat(inserted.location).isEqualTo("THRN 1200")
    assertThat(inserted.description).isEqualTo("Project presentation")
  }

  @Test
  fun `getAllEvents orders events by date then time ascending`() {
    val jan = 1_735_689_600_000L
    val feb = 1_738_108_800_000L

    val lateJan = Event(title = "Late Jan", date = jan, time = jan + 20_000L)
    val earlyJan = Event(title = "Early Jan", date = jan, time = jan + 10_000L)
    val febEvent = Event(title = "Feb", date = feb, time = feb + 1_000L)

    SignalDatabase.eventSchedule.insertEvent(febEvent)
    SignalDatabase.eventSchedule.insertEvent(lateJan)
    SignalDatabase.eventSchedule.insertEvent(earlyJan)

    val orderedTitles = SignalDatabase.eventSchedule.getAllEvents().map { it.title }

    assertThat(orderedTitles).containsExactly("Early Jan", "Late Jan", "Feb")
  }

  @Test
  fun `updateEvent updates the target row and returns 1`() {
    val originalId = SignalDatabase.eventSchedule.insertEvent(
      Event(
        title = "Original",
        date = 1_735_000_000_000L,
        time = 1_735_000_100_000L,
        location = "Old location",
        description = "Old description"
      )
    )

    val updatedRows = SignalDatabase.eventSchedule.updateEvent(
      Event(
        id = originalId,
        title = "Updated",
        date = 1_736_000_000_000L,
        time = 1_736_000_200_000L,
        location = "New location",
        description = "New description"
      )
    )

    val updated = SignalDatabase.eventSchedule.getAllEvents().single()

    assertThat(updatedRows).isEqualTo(1)
    assertThat(updated.id).isEqualTo(originalId)
    assertThat(updated.title).isEqualTo("Updated")
    assertThat(updated.location).isEqualTo("New location")
    assertThat(updated.description).isEqualTo("New description")
  }

  @Test
  fun `deleteEvent removes event and returns 1`() {
    val toDeleteId = SignalDatabase.eventSchedule.insertEvent(
      Event(title = "Delete Me", date = 1_735_000_000_000L, time = 1_735_000_100_000L)
    )
    SignalDatabase.eventSchedule.insertEvent(
      Event(title = "Keep Me", date = 1_735_000_000_000L, time = 1_735_000_200_000L)
    )

    val deletedRows = SignalDatabase.eventSchedule.deleteEvent(toDeleteId)
    val remainingTitles = SignalDatabase.eventSchedule.getAllEvents().map { it.title }

    assertThat(deletedRows).isEqualTo(1)
    assertThat(remainingTitles).containsExactly("Keep Me")
  }
}

package org.thoughtcrime.securesms.database

import android.app.Application
import assertk.assertThat
import assertk.assertions.containsExactly
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.thoughtcrime.securesms.eventschedule.Event
import org.thoughtcrime.securesms.eventschedule.EventSortOption
import org.thoughtcrime.securesms.testutil.SignalDatabaseRule

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, application = Application::class)
class EventScheduleTableSortTest {

  @get:Rule
  val signalDatabaseRule = SignalDatabaseRule()

  // Fixed timestamps so that chronological order differs from alphabetical order
  private val jan1  = 1_735_689_600_000L
  private val jan10 = 1_736_467_200_000L
  private val feb15 = 1_739_577_600_000L

  // Inserts three events out of chronological order to prove the query sorts them
  @Before
  fun seedEvents() {
    val db = SignalDatabase.eventSchedule
    db.insertEvent(Event(title = "Charlie Workshop", date = jan10, time = jan10 + 1_000L, location = "Room C"))
    db.insertEvent(Event(title = "Alpha Meeting",    date = jan1,  time = jan1  + 1_000L, location = "Room A"))
    db.insertEvent(Event(title = "Bravo Lecture",    date = feb15, time = feb15 + 1_000L, location = "Room B"))
  }

  // TEST 1: verify DATE_EARLIEST sorts by date ascending (Jan 1 → Jan 10 → Feb 15)
  @Test
  fun `getAllEvents with DATE_EARLIEST returns events in ascending date order`() {
    val titles = SignalDatabase.eventSchedule
      .getAllEvents(EventSortOption.DATE_EARLIEST)
      .map { it.title }

    assertThat(titles).containsExactly("Alpha Meeting", "Charlie Workshop", "Bravo Lecture")
  }

  // TEST 2: verify DATE_LATEST sorts by date descending (Feb 15 → Jan 10 → Jan 1)
  @Test
  fun `getAllEvents with DATE_LATEST returns events in descending date order`() {
    val titles = SignalDatabase.eventSchedule
      .getAllEvents(EventSortOption.DATE_LATEST)
      .map { it.title }

    assertThat(titles).containsExactly("Bravo Lecture", "Charlie Workshop", "Alpha Meeting")
  }

  // TEST 3: verify TITLE_AZ sorts alphabetically (Alpha → Bravo → Charlie)
  @Test
  fun `getAllEvents with TITLE_AZ returns events in alphabetical order`() {
    val titles = SignalDatabase.eventSchedule
      .getAllEvents(EventSortOption.TITLE_AZ)
      .map { it.title }

    assertThat(titles).containsExactly("Alpha Meeting", "Bravo Lecture", "Charlie Workshop")
  }

  // TEST 4: verify TITLE_ZA sorts reverse alphabetically (Charlie → Bravo → Alpha)
  @Test
  fun `getAllEvents with TITLE_ZA returns events in reverse alphabetical order`() {
    val titles = SignalDatabase.eventSchedule
      .getAllEvents(EventSortOption.TITLE_ZA)
      .map { it.title }

    assertThat(titles).containsExactly("Charlie Workshop", "Bravo Lecture", "Alpha Meeting")
  }

  // TEST 5: verify calling getAllEvents with no argument defaults to DATE_EARLIEST
  @Test
  fun `getAllEvents without explicit sort uses DATE_EARLIEST by default`() {
    val defaultTitles  = SignalDatabase.eventSchedule.getAllEvents().map { it.title }
    val explicitTitles = SignalDatabase.eventSchedule.getAllEvents(EventSortOption.DATE_EARLIEST).map { it.title }

    assertThat(defaultTitles).containsExactly(*explicitTitles.toTypedArray())
  }

  // TEST 6: verify DATE_EARLIEST uses time as a tiebreaker when dates are equal
  @Test
  fun `getAllEvents DATE_EARLIEST breaks same-date ties by time ascending`() {
    // Clear seeded data and insert two events on the same day with different times
    SignalDatabase.eventSchedule.getAllEvents().forEach { SignalDatabase.eventSchedule.deleteEvent(it.id) }

    val sameDay = 1_735_689_600_000L
    SignalDatabase.eventSchedule.insertEvent(Event(title = "Late Session",  date = sameDay, time = sameDay + 20_000L))
    SignalDatabase.eventSchedule.insertEvent(Event(title = "Early Session", date = sameDay, time = sameDay + 10_000L))

    val titles = SignalDatabase.eventSchedule
      .getAllEvents(EventSortOption.DATE_EARLIEST)
      .map { it.title }

    assertThat(titles).containsExactly("Early Session", "Late Session")
  }
}

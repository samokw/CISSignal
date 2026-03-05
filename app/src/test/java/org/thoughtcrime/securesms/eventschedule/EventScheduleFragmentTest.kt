package org.thoughtcrime.securesms.eventschedule

import android.app.Application
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.RecyclerView
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import io.mockk.every
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast
import org.robolectric.Shadows.shadowOf
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.database.EventScheduleTable
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.testutil.SignalDatabaseRule

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, application = Application::class)
class EventScheduleFragmentTest {

  @get:Rule
  val signalDatabaseRule = SignalDatabaseRule()

  @Test
  fun `when no events exist shows empty state`() {
    val fragment = launchFragment()

    val emptyState = fragment.requireView().findViewById<TextView>(R.id.empty_state_text)
    val recycler = fragment.requireView().findViewById<RecyclerView>(R.id.events_recycler_view)

    assertThat(emptyState.isVisible).isTrue()
    assertThat(recycler.isVisible).isFalse()
  }

  @Test
  fun `when events exist shows recycler and hides empty state`() {
    SignalDatabase.eventSchedule.insertEvent(
      Event(title = "Study Session", date = 1_735_000_000_000L, time = 1_735_000_100_000L)
    )

    val fragment = launchFragment()

    val emptyState = fragment.requireView().findViewById<TextView>(R.id.empty_state_text)
    val recycler = fragment.requireView().findViewById<RecyclerView>(R.id.events_recycler_view)

    assertThat(emptyState.isVisible).isFalse()
    assertThat(recycler.isVisible).isTrue()
    assertThat(recycler.adapter?.itemCount).isEqualTo(2) // month header + event card
  }

  @Test
  fun `deleteEvent removes event and refreshes UI`() {
    val eventId = SignalDatabase.eventSchedule.insertEvent(
      Event(title = "Delete Me", date = 1_735_000_000_000L, time = 1_735_000_100_000L)
    )
    val event = SignalDatabase.eventSchedule.getAllEvents().first { it.id == eventId }
    val fragment = launchFragment()

    val deleteMethod = EventScheduleFragment::class.java.getDeclaredMethod("deleteEvent", Event::class.java)
    deleteMethod.isAccessible = true
    deleteMethod.invoke(fragment, event)
    drainMainThread()

    assertThat(SignalDatabase.eventSchedule.getAllEvents().isEmpty()).isTrue()
    assertThat(ShadowToast.getTextOfLatestToast().toString()).isEqualTo("Event deleted")
  }

  @Test
  fun `when loading events fails shows empty state fallback`() {
    val throwingTable = mockk<EventScheduleTable>()
    every { throwingTable.getAllEvents() } throws RuntimeException("boom")
    every { SignalDatabase.eventSchedule } returns throwingTable

    val fragment = launchFragment()

    val emptyState = fragment.requireView().findViewById<TextView>(R.id.empty_state_text)
    val recycler = fragment.requireView().findViewById<RecyclerView>(R.id.events_recycler_view)

    assertThat(emptyState.isVisible).isTrue()
    assertThat(recycler.isVisible).isFalse()
  }

  private fun launchFragment(): EventScheduleFragment {
    val activity = Robolectric.buildActivity(FragmentActivity::class.java).setup().get()
    val container = FrameLayout(activity).apply { id = View.generateViewId() }
    activity.setContentView(container)

    val fragment = EventScheduleFragment()
    activity.supportFragmentManager.beginTransaction()
      .add(container.id, fragment)
      .commitNow()

    drainMainThread()
    return fragment
  }

  private fun drainMainThread() {
    repeat(6) {
      shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(20)
    }
  }
}

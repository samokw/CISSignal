package org.thoughtcrime.securesms.eventschedule

import android.view.View
import androidx.fragment.app.testing.FragmentScenario
import androidx.fragment.app.testing.launchFragmentInContainer
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.BoundedMatcher
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.hamcrest.Description
import org.hamcrest.Matcher
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.testing.SignalActivityRule

@RunWith(AndroidJUnit4::class)
class EventFilterEspressoTest {

  @get:Rule
  val harness = SignalActivityRule(othersCount = 10)

  @Before
  fun resetEventFilters() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    EventDateFilter.save(context, null)
    EventSortOption.save(context, EventSortOption.DATE_EARLIEST)
  }

  // Fixed timestamps so that chronological order differs from alphabetical order
  private val jan1 = 1_735_689_600_000L
  private val jan10 = 1_736_467_200_000L
  private val feb15 = 1_739_577_600_000L

  // TEST 1: verify the filter button is visible when the fragment loads
  @Test
  fun givenFragmentLoaded_whenViewed_thenFilterButtonIsDisplayed() {
    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)
    waitForLoad()

    onView(withId(R.id.filter_text_button)).check(matches(isDisplayed()))
    onView(withText(R.string.EventSchedule_filter)).check(matches(isDisplayed()))
  }

  // TEST 2: verify clicking the filter button opens the filters sheet
  @Test
  fun givenFragmentLoaded_whenFilterButtonClicked_thenFiltersSheetIsDisplayed() {
    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)
    waitForLoad()

    onView(withId(R.id.filter_text_button)).perform(click())
    waitForLoad()

    onView(withText(R.string.EventSchedule_filters_title)).check(matches(isDisplayed()))
  }

  // TEST 3: verify the sort picker shows all four sort options after opening the sort field
  @Test
  fun givenSortDialogOpen_whenViewed_thenAllFourSortOptionsAreDisplayed() {
    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)
    waitForLoad()

    onView(withId(R.id.filter_text_button)).perform(click())
    waitForLoad()
    onView(withId(R.id.filter_sort_field)).perform(click())

    onView(withText(R.string.EventSchedule_sort_date_earliest)).check(matches(isDisplayed()))
    onView(withText(R.string.EventSchedule_sort_date_latest)).check(matches(isDisplayed()))
    onView(withText(R.string.EventSchedule_sort_title_az)).check(matches(isDisplayed()))
    onView(withText(R.string.EventSchedule_sort_title_za)).check(matches(isDisplayed()))
  }

  // TEST 4: verify selecting "Earliest First" places the earliest-dated event first
  @Test
  fun givenThreeEvents_whenSortByDateEarliest_thenFirstEventIsEarliestDate() {
    seedThreeEvents()

    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)
    waitForLoad()

    onView(withId(R.id.filter_text_button)).perform(click())
    waitForLoad()
    onView(withId(R.id.filter_sort_field)).perform(click())
    onView(withText(R.string.EventSchedule_sort_date_earliest)).perform(click())
    onView(withId(R.id.filter_apply_button)).perform(click())
    waitForLoad()

    // Alpha Meeting (Jan 1) should be first
    onView(withId(R.id.events_recycler_view)).check(
      matches(atPosition(0, hasDescendant(withText("Alpha Meeting"))))
    )
  }

  // TEST 5: verify selecting "Latest First" places the latest-dated event first
  @Test
  fun givenThreeEvents_whenSortByDateLatest_thenFirstEventIsLatestDate() {
    seedThreeEvents()

    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)
    waitForLoad()

    onView(withId(R.id.filter_text_button)).perform(click())
    waitForLoad()
    onView(withId(R.id.filter_sort_field)).perform(click())
    onView(withText(R.string.EventSchedule_sort_date_latest)).perform(click())
    onView(withId(R.id.filter_apply_button)).perform(click())
    waitForLoad()

    // Bravo Lecture (Feb 15) should be first
    onView(withId(R.id.events_recycler_view)).check(
      matches(atPosition(0, hasDescendant(withText("Bravo Lecture"))))
    )
  }

  // TEST 6: verify selecting "Title A-Z" places the alphabetically first event at position 0
  @Test
  fun givenThreeEvents_whenSortByTitleAZ_thenFirstEventIsAlphabeticallyFirst() {
    seedThreeEvents()

    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)
    waitForLoad()

    onView(withId(R.id.filter_text_button)).perform(click())
    waitForLoad()
    onView(withId(R.id.filter_sort_field)).perform(click())
    onView(withText(R.string.EventSchedule_sort_title_az)).perform(click())
    onView(withId(R.id.filter_apply_button)).perform(click())
    waitForLoad()

    // Alpha Meeting should be first alphabetically
    onView(withId(R.id.events_recycler_view)).check(
      matches(atPosition(0, hasDescendant(withText("Alpha Meeting"))))
    )
  }

  // TEST 7: verify selecting "Title Z-A" places the alphabetically last event at position 0
  @Test
  fun givenThreeEvents_whenSortByTitleZA_thenFirstEventIsAlphabeticallyLast() {
    seedThreeEvents()

    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)
    waitForLoad()

    onView(withId(R.id.filter_text_button)).perform(click())
    waitForLoad()
    onView(withId(R.id.filter_sort_field)).perform(click())
    onView(withText(R.string.EventSchedule_sort_title_za)).perform(click())
    onView(withId(R.id.filter_apply_button)).perform(click())
    waitForLoad()

    // Charlie Workshop should be first in reverse alphabetical order
    onView(withId(R.id.events_recycler_view)).check(
      matches(atPosition(0, hasDescendant(withText("Charlie Workshop"))))
    )
  }

  private fun createScenario(): FragmentScenario<EventScheduleFragment> {
    return launchFragmentInContainer<EventScheduleFragment>(
      themeResId = R.style.Signal_DayNight_NoActionBar
    )
  }

  // Inserts three events whose titles and dates produce different orderings for each sort option
  private fun seedThreeEvents() {
    val db = SignalDatabase.eventSchedule
    db.insertEvent(Event(title = "Charlie Workshop", date = jan10, time = jan10 + 1_000L, location = "Room C"))
    db.insertEvent(Event(title = "Alpha Meeting", date = jan1, time = jan1 + 1_000L, location = "Room A"))
    db.insertEvent(Event(title = "Bravo Lecture", date = feb15, time = feb15 + 1_000L, location = "Room B"))
  }

  // Matches the item at a specific position inside a RecyclerView
  private fun atPosition(position: Int, itemMatcher: Matcher<View>): Matcher<View> {
    return object : BoundedMatcher<View, RecyclerView>(RecyclerView::class.java) {
      override fun describeTo(description: Description) {
        description.appendText("has item at position $position matching: ")
        itemMatcher.describeTo(description)
      }

      override fun matchesSafely(recyclerView: RecyclerView): Boolean {
        val viewHolder = recyclerView.findViewHolderForAdapterPosition(position) ?: return false
        return itemMatcher.matches(viewHolder.itemView)
      }
    }
  }

  private fun waitForLoad() {
    Thread.sleep(500)
  }
}

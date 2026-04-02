/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.eventschedule

import androidx.fragment.app.testing.FragmentScenario
import androidx.fragment.app.testing.launchFragmentInContainer
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.testing.SignalActivityRule

@RunWith(AndroidJUnit4::class)
class EventScheduleFragmentTest {

  @get:Rule
  val harness = SignalActivityRule(othersCount = 10)

  @Test
  fun givenNoEvents_whenFragmentLoads_thenEmptyStateDisplayedAndAddButtonVisible() {
    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForLoad()

    onView(withId(R.id.empty_state_text)).check(matches(isDisplayed()))
    onView(withText(R.string.EventSchedule_no_events)).check(matches(isDisplayed()))
    onView(withId(R.id.add_event_button)).check(matches(isDisplayed()))
  }

  @Test
  fun givenNoEvents_whenFragmentLoads_thenTitleAndSearchBarVisible() {
    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForLoad()

    onView(withId(R.id.events_title)).check(matches(isDisplayed()))
    onView(withText(R.string.EventSchedule_title)).check(matches(isDisplayed()))
    onView(withId(R.id.search_bar)).check(matches(isDisplayed()))
  }

  @Test
  fun givenEmptyState_whenAddButtonClicked_thenCreateEventDialogShows() {
    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForLoad()

    onView(withId(R.id.add_event_button)).perform(click())

    onView(withId(R.id.event_title_input)).check(matches(isDisplayed()))
    onView(withId(R.id.date_selector)).check(matches(isDisplayed()))
    onView(withId(R.id.time_selector)).check(matches(isDisplayed()))
    onView(withId(R.id.event_location_input)).check(matches(isDisplayed()))
    onView(withId(R.id.event_description_input)).check(matches(isDisplayed()))
    onView(withText("Cancel")).check(matches(isDisplayed()))
    onView(withText("Submit")).check(matches(isDisplayed()))
  }

  @Test
  fun givenCreateDialog_whenSubmitWithEmptyTitle_thenDialogStaysOpen() {
    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForLoad()

    onView(withId(R.id.add_event_button)).perform(click())
    onView(withText("Submit")).perform(click())

    onView(withId(R.id.event_title_input)).check(matches(isDisplayed()))
  }

  @Test
  fun givenOneEvent_whenFragmentLoads_thenEventDisplayedInList() {
    insertEvent("Team Meeting")

    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForLoad()

    onView(withText("Team Meeting")).check(matches(isDisplayed()))
    onView(withId(R.id.events_recycler_view)).check(matches(isDisplayed()))
  }

  @Test
  fun givenOneEvent_whenEventClicked_thenEditDeleteOptionsShown() {
    insertEvent("Team Meeting")

    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForLoad()

    onView(withText("Team Meeting")).perform(click())
    onView(withText("Edit")).check(matches(isDisplayed()))
    onView(withText("Delete")).check(matches(isDisplayed()))
  }

  @Test
  fun givenOneEvent_whenEditClicked_thenEditDialogShowsWithPrefilledData() {
    insertEvent("Team Meeting")

    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForLoad()

    onView(withText("Team Meeting")).perform(click())
    onView(withText("Edit")).perform(click())

    onView(withId(R.id.event_title_input)).check(matches(isDisplayed()))
    onView(withText("Edit Event")).check(matches(isDisplayed()))
  }

  @Test
  fun givenOneEvent_whenDeleteClickedAndConfirmed_thenEventRemovedFromList() {
    insertEvent("To Delete")

    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForLoad()

    onView(withText("To Delete")).perform(click())
    onView(withText("Delete")).perform(click())
    onView(withText("Delete")).perform(click())

    waitForLoad()

    onView(withId(R.id.empty_state_text)).check(matches(isDisplayed()))
  }

  @Test
  fun givenCreateDialog_whenFillTitleAndCancel_thenDialogDismisses() {
    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForLoad()

    onView(withId(R.id.add_event_button)).check(matches(isDisplayed())).perform(click())
    onView(withId(R.id.event_title_input)).perform(typeText("Cancelled Event"), closeSoftKeyboard())
    Espresso.pressBack()

    onView(withId(R.id.events_title)).check(matches(isDisplayed()))
  }

  @Test
  fun givenMeetingEvent_whenEventClicked_thenStartMeetingOptionShown() {
    insertMeetingEvent("Sprint Planning")

    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForLoad()

    onView(withText("Sprint Planning")).perform(click())
    onView(withText("Start Meeting")).check(matches(isDisplayed()))
  }

  @Test
  fun givenRegularEvent_whenEventClicked_thenStartMeetingOptionNotShown() {
    insertEvent("Stand-up")

    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForLoad()

    onView(withText("Stand-up")).perform(click())
    onView(withText("Start Meeting")).check(doesNotExist())
  }

  @Test
  fun givenEmptyState_whenAddButtonClicked_thenMeetingSwitchVisible() {
    val scenario = createScenario()
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForLoad()

    onView(withId(R.id.add_event_button)).perform(click())
    onView(withId(R.id.meeting_switch)).check(matches(isDisplayed()))
  }

  private fun createScenario(): FragmentScenario<EventScheduleFragment> {
    return launchFragmentInContainer<EventScheduleFragment>(
      themeResId = R.style.Signal_DayNight_NoActionBar
    )
  }

  private fun insertEvent(title: String) {
    val now = System.currentTimeMillis()
    val event = Event(
      title = title,
      date = now,
      time = now,
      location = "",
      description = ""
    )
    SignalDatabase.eventSchedule.insertEvent(event)
  }

  private fun insertMeetingEvent(title: String) {
    val now = System.currentTimeMillis()
    SignalDatabase.eventSchedule.insertEvent(
      Event(title = title, date = now, time = now, isMeeting = true, participantIds = listOf("1"))
    )
  }

  private fun waitForLoad() {
    Thread.sleep(500)
  }
}

/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.eventschedule

import android.Manifest
import android.view.View
import android.widget.DatePicker
import android.widget.TimePicker
import androidx.fragment.app.testing.launchFragmentInContainer
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.PickerActions
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withClassName
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import java.util.Calendar
import org.hamcrest.Matcher
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.anyOf
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.endsWith
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.testing.SignalActivityRule

/**
 * Multi-activity flow: create dialog, system date/time pickers, [PushContactSelectionActivity],
 * then assert persisted meeting event UI. Contact list loads asynchronously; we poll with
 * [RecyclerViewActions.scrollTo] until a harness "Buddy" row exists (see [waitUntilBuddyRowInPicker]).
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class EventScheduleMeetingCreateFlowTest {

  private val harness = SignalActivityRule(othersCount = 10)

  @get:Rule
  val ruleChain: TestRule = RuleChain.outerRule(
    GrantPermissionRule.grant(
      Manifest.permission.READ_CONTACTS,
      Manifest.permission.WRITE_CONTACTS
    )
  ).around(harness)

  /** Matches list row text for [SignalActivityRule] seeded recipients (profile, username, or E164). */
  private val seededContactRowMatcher: Matcher<View> = hasDescendant(
    withText(anyOf(containsString("Buddy"), containsString("e2e_buddy"), containsString("15555551")))
  )

  @Test
  fun createMeetingEvent_fullDialogAndContactPicker_showsMeetingInListAndStartMeetingOption() {
    check(harness.others.isNotEmpty()) { "SignalActivityRule must seed contacts for the picker" }

    val title = "E2E Meeting ${System.currentTimeMillis()}"

    val scenario = launchFragmentInContainer<EventScheduleFragment>(
      themeResId = R.style.Signal_DayNight_NoActionBar
    )
    scenario.moveToState(Lifecycle.State.RESUMED)
    waitForFragmentIdle()

    onView(withId(R.id.add_event_button)).perform(click())
    onView(withId(R.id.event_title_input)).perform(typeText(title), closeSoftKeyboard())

    onView(withId(R.id.date_selector)).perform(click())
    onView(withClassName(endsWith(DatePicker::class.java.simpleName))).perform(
      PickerActions.setDate(2030, Calendar.JUNE, 15)
    )
    onView(withText(android.R.string.ok)).perform(click())

    onView(withId(R.id.time_selector)).perform(click())
    onView(withClassName(endsWith(TimePicker::class.java.simpleName))).perform(
      PickerActions.setTime(14, 30)
    )
    onView(withText(android.R.string.ok)).perform(click())

    onView(withId(R.id.meeting_switch)).perform(click())
    onView(withId(R.id.add_participants_button)).check(matches(isDisplayed()))
    onView(withId(R.id.add_participants_button)).perform(click())

    InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    Thread.sleep(500)

    waitUntilBuddyRowInPicker()
    contactPickerRecycler().perform(
      RecyclerViewActions.actionOnItem<RecyclerView.ViewHolder>(
        seededContactRowMatcher,
        click()
      )
    )
    onView(withText(R.string.AddMembersActivity__done)).perform(click())

    waitForFragmentIdle()

    onView(withText("Submit")).perform(click())

    waitForListRefreshAfterSave()

    onView(withText(title)).check(matches(isDisplayed()))
    onView(withId(R.id.meeting_badge)).check(matches(isDisplayed()))
    onView(allOf(withId(R.id.event_participants), withText(anyOf(containsString("Buddy"), containsString("e2e_buddy"), containsString("15555551"))))).check(matches(isDisplayed()))

    onView(withText(title)).perform(click())
    onView(withText("Start Meeting")).check(matches(isDisplayed()))
  }

  /**
   * [ContactSelectionListFragment] fills the RecyclerView asynchronously. Poll with
   * [RecyclerViewActions.scrollTo] until a row containing "Buddy" (from [SignalActivityRule]) exists.
   */
  private fun contactPickerRecycler() = onView(allOf(withId(R.id.recycler_view), isDisplayed()))

  private fun waitUntilBuddyRowInPicker(timeoutMs: Long = 45_000L) {
    val deadline = System.currentTimeMillis() + timeoutMs
    var lastError: Throwable? = null
    while (System.currentTimeMillis() < deadline) {
      try {
        contactPickerRecycler().perform(
          RecyclerViewActions.scrollTo<RecyclerView.ViewHolder>(seededContactRowMatcher)
        )
        return
      } catch (e: Throwable) {
        lastError = e
        Thread.sleep(250)
      }
    }
    throw AssertionError("No harness contact row (Buddy / e2e_buddy / +15555551) in contact picker within ${timeoutMs}ms", lastError)
  }

  private fun waitForFragmentIdle() {
    Thread.sleep(500)
  }

  /** [EventScheduleFragment.loadEvents] runs on a coroutine; allow the list to update after [CreateEventDialog] dismisses. */
  private fun waitForListRefreshAfterSave() {
    Thread.sleep(1000)
  }
}

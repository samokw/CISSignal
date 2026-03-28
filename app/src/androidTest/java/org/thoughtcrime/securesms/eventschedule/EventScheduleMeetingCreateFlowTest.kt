/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.eventschedule

import android.Manifest
import android.util.Log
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
import org.thoughtcrime.securesms.database.SignalDatabase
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

  /** Matches a single [SignalActivityRule] seeded recipient row (first buddy). */
  private val seededContactRowMatcher: Matcher<View> = hasDescendant(
    withText(anyOf(containsString("Buddy #0"), containsString("e2e_buddy_0"), containsString("15555551000")))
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
    var diagDumped = false
    while (System.currentTimeMillis() < deadline) {
      try {
        contactPickerRecycler().perform(
          RecyclerViewActions.scrollTo<RecyclerView.ViewHolder>(seededContactRowMatcher)
        )
        return
      } catch (e: Throwable) {
        lastError = e
        if (!diagDumped) {
          diagDumped = true
          dumpDiagnostics()
        }
        Thread.sleep(500)
      }
    }
    dumpDiagnostics()
    throw AssertionError("No harness contact row (Buddy #0 / e2e_buddy_0 / +15555551000) in contact picker within ${timeoutMs}ms", lastError)
  }

  private fun dumpDiagnostics() {
    val tag = "E2E_DIAG"
    try {
      val db = SignalDatabase.rawDatabase
      db.rawQuery(
        "SELECT _id, registered, profile_sharing, system_joined_name, profile_joined_name, username, blocked, hidden, group_id FROM recipient WHERE registered = 1 LIMIT 20",
        null
      ).use { cursor ->
        Log.w(tag, "=== Registered recipients (${cursor.count} rows) ===")
        while (cursor.moveToNext()) {
          val id = cursor.getLong(0)
          val reg = cursor.getInt(1)
          val ps = cursor.getInt(2)
          val sysName = cursor.getString(3)
          val profName = cursor.getString(4)
          val uname = cursor.getString(5)
          val blocked = cursor.getInt(6)
          val hidden = cursor.getInt(7)
          val gid = cursor.getString(8)
          Log.w(tag, "  id=$id reg=$reg ps=$ps sys='$sysName' prof='$profName' user='$uname' blk=$blocked hid=$hidden gid=$gid")
        }
      }

      db.rawQuery(
        "SELECT address, verified FROM identities LIMIT 20",
        null
      ).use { cursor ->
        Log.w(tag, "=== Identities (${cursor.count} rows) ===")
        while (cursor.moveToNext()) {
          Log.w(tag, "  addr=${cursor.getString(0)} verified=${cursor.getInt(1)}")
        }
      }

      db.rawQuery(
        """SELECT _id FROM recipient WHERE
           ((registered = 1 AND (NULLIF(system_joined_name, '') NOT NULL OR profile_sharing = 1) AND (username NOT NULL))
           OR (aci IN (SELECT address FROM identities WHERE verified = 1)))
           AND blocked = 0 AND hidden = 0 AND group_id IS NULL
           LIMIT 20""",
        null
      ).use { cursor ->
        Log.w(tag, "=== Contact query match count: ${cursor.count} ===")
      }
    } catch (e: Exception) {
      Log.e(tag, "Diagnostic failed", e)
    }

    try {
      InstrumentationRegistry.getInstrumentation().runOnMainSync {
        val activity = InstrumentationRegistry.getInstrumentation().run {
          val field = javaClass.superclass.getDeclaredField("mActivities")
          field.isAccessible = true
          null
        }
      }
    } catch (_: Exception) {}
  }

  private fun waitForFragmentIdle() {
    Thread.sleep(500)
  }

  /** [EventScheduleFragment.loadEvents] runs on a coroutine; allow the list to update after [CreateEventDialog] dismisses. */
  private fun waitForListRefreshAfterSave() {
    Thread.sleep(1000)
  }
}

/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.eventschedule

import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.conversation.mutiselect.forward.MultiselectForwardFragment
import org.thoughtcrime.securesms.testing.SignalActivityRule

@RunWith(AndroidJUnit4::class)
class EventShareActivityTest {

  @get:Rule
  val harness = SignalActivityRule(othersCount = 10)

  // Allows viewing of Test on emulator
  private val DEBUG_PAUSE = false

  private fun pause(ms: Long = 800) {
    if (DEBUG_PAUSE) Thread.sleep(ms)
  }
  
  // TEST 1: If there is missing event text when activity launches, then the activity finishes
  @Test
  fun missingTextFinishes() {
    val intent = Intent(
      ApplicationProvider.getApplicationContext(),
      EventShareActivity::class.java
    )

    val scenario = ActivityScenario.launch<EventShareActivity>(intent)
    
    assertTrue(scenario.state == Lifecycle.State.DESTROYED)

    scenario.close()
  }

  // TEST 2: If there is event text when activity launches, then the share layout is displayed
  @Test
  fun eventTextDisplaysLayout() {
    val scenario = launchEventShareActivity("Title: Birthday\nDate: Sunday\nTime: 1:00 PM")

    pause()

    onView(withId(R.id.container)).check(matches(isDisplayed()))
    onView(withId(R.id.fragment_container)).check(matches(isDisplayed()))

    scenario.close()
  }

  // TEST 3: verify forward fragment is attached to the container
  @Test
  fun forwardFragmentAttached() {
    val scenario = launchEventShareActivity("Title: Picnic\nDate: Sunday\nTime: 1:00 PM")

    pause()

    scenario.onActivity { activity ->
      val fragment = activity.supportFragmentManager.findFragmentById(R.id.fragment_container)
      assertNotNull(fragment)
      assertTrue(fragment is MultiselectForwardFragment)
    }

    scenario.close()
  }

  // TEST 4: verify forward fragment receives correct arguments
  @Test
  fun forwardFragmentHasArgs() {
    val scenario = launchEventShareActivity("Title: Birthday\nDate: Sunday\nTime: 1:00 PM\nLocation: Guelph")

    pause()

    scenario.onActivity { activity ->
      val fragment = activity.supportFragmentManager.findFragmentById(R.id.fragment_container)
      assertNotNull(fragment)
      assertTrue(fragment is MultiselectForwardFragment)

      val args = fragment!!.arguments
      assertNotNull(args)
      assertTrue(args!!.keySet().isNotEmpty())
    }

    scenario.close()
  }

  private fun launchEventShareActivity(eventText: String): ActivityScenario<EventShareActivity> {
    val intent = EventShareActivity.createIntent(
      ApplicationProvider.getApplicationContext(),
      eventText
    )
    return ActivityScenario.launch(intent)
  }
}

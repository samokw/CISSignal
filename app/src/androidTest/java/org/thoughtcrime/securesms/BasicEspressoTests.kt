/*
 * Basic Espresso UI tests. Run with:
 * ./gradlew :Signal-Android:connectedPlayProdDebugAndroidTest --tests "org.thoughtcrime.securesms.BasicEspressoTests"
 */

package org.thoughtcrime.securesms

import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.eventschedule.EventShareActivity
import org.thoughtcrime.securesms.mediaoverview.MediaOverviewActivity
import org.thoughtcrime.securesms.testing.SignalActivityRule

@RunWith(AndroidJUnit4::class)
class BasicEspressoTests {

  @get:Rule
  val harness = SignalActivityRule(othersCount = 4)

  private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

  @Test
  fun mediaOverview_allThreads_toolbarDisplayed() {
    ActivityScenario.launch<MediaOverviewActivity>(MediaOverviewActivity.forAll(context))

    onView(withId(R.id.toolbar)).check(matches(isDisplayed()))
  }

  @Test
  fun eventShare_withEventText_containerDisplayed() {
    val intent = EventShareActivity.createIntent(
      ApplicationProvider.getApplicationContext(),
      "Title: Test\nDate: Today\nTime: Noon"
    )
    ActivityScenario.launch<EventShareActivity>(intent)

    onView(withId(R.id.fragment_container)).check(matches(isDisplayed()))
  }

  @Test
  fun eventShare_withoutEventText_activityFinishes() {
    val intent = Intent(
      ApplicationProvider.getApplicationContext(),
      EventShareActivity::class.java
    )
    val scenario = ActivityScenario.launch<EventShareActivity>(intent)

    assert(scenario.state == Lifecycle.State.DESTROYED)
  }
}

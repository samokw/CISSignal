package org.thoughtcrime.securesms.mediasend

import android.Manifest
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.conversation.MessageSendType
import org.thoughtcrime.securesms.mediasend.v2.MediaSelectionActivity
import org.thoughtcrime.securesms.testing.SignalActivityRule

@RunWith(AndroidJUnit4::class)
class CameraGridTest {

  @get:Rule
  val harness = SignalActivityRule(othersCount = 4)

  @get:Rule
  val grantPermissionRule: GrantPermissionRule = GrantPermissionRule.grant(
    Manifest.permission.CAMERA,
    Manifest.permission.RECORD_AUDIO
  )

  private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

  // ──────────────────────────────────────────────────────
  // Grid button visibility
  // ──────────────────────────────────────────────────────

  @Test
  fun whenCameraLaunched_thenGridButtonIsDisplayed() {
    launchCamera()

    onView(withId(R.id.camera_grid_button)).check(matches(isDisplayed()))
  }

  // ──────────────────────────────────────────────────────
  // Grid overlay - default state and toggle
  // ──────────────────────────────────────────────────────

  @Test
  fun whenCameraLaunched_thenGridOverlayIsHiddenByDefault() {
    launchCamera()

    onView(withId(R.id.camera_grid_overlay)).check(matches(withEffectiveVisibility(Visibility.GONE)))
  }

  @Test
  fun whenGridButtonClicked_thenGridOverlayAppears() {
    launchCamera()

    onView(withId(R.id.camera_grid_button)).perform(click())

    onView(withId(R.id.camera_grid_overlay)).check(matches(withEffectiveVisibility(Visibility.VISIBLE)))

    // Brief pause so the grid is visible when observing the test run
    Thread.sleep(2500)
  }

  @Test
  fun whenGridButtonClickedTwice_thenGridOverlayHidesAgain() {
    launchCamera()

    onView(withId(R.id.camera_grid_button)).perform(click())
    onView(withId(R.id.camera_grid_overlay)).check(matches(withEffectiveVisibility(Visibility.VISIBLE)))

    // Brief pause so the grid is visible when observing the test run
    Thread.sleep(2500)

    onView(withId(R.id.camera_grid_button)).perform(click())
    onView(withId(R.id.camera_grid_overlay)).check(matches(withEffectiveVisibility(Visibility.GONE)))
  }

  // ──────────────────────────────────────────────────────
  // Helpers
  // ──────────────────────────────────────────────────────

  private fun launchCamera(): ActivityScenario<MediaSelectionActivity> {
    val recipientId = harness.others[0]
    val intent = MediaSelectionActivity.camera(
      context,
      MessageSendType.SignalMessageSendType,
      recipientId,
      isReply = false
    )
    return ActivityScenario.launch(intent)
  }
}

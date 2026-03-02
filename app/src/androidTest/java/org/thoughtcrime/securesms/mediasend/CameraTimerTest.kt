package org.thoughtcrime.securesms.mediasend

import android.Manifest
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.CoreMatchers.anyOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.conversation.MessageSendType
import org.thoughtcrime.securesms.mediasend.v2.MediaSelectionActivity
import org.thoughtcrime.securesms.testing.SignalActivityRule

@RunWith(AndroidJUnit4::class)
class CameraTimerTest {

  @get:Rule
  val harness = SignalActivityRule(othersCount = 4)

  @get:Rule
  val grantPermissionRule: GrantPermissionRule = GrantPermissionRule.grant(
    Manifest.permission.CAMERA,
    Manifest.permission.RECORD_AUDIO
  )

  private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

  // ──────────────────────────────────────────────────────
  // Timer button visibility
  // ──────────────────────────────────────────────────────

  @Test
  fun whenCameraLaunched_thenTimerButtonIsDisplayed() {
    launchCamera()

    onView(withId(R.id.camera_timer_button)).check(matches(isDisplayed()))
  }

  // ──────────────────────────────────────────────────────
  // Timer options - show/hide
  // ──────────────────────────────────────────────────────

  @Test
  fun whenTimerButtonClicked_thenTimerOptionsAppear() {
    launchCamera()

    onView(withId(R.id.camera_timer_button)).perform(click())

    onView(withText(R.string.CameraControls_timer_off)).check(matches(isDisplayed()))
    onView(withText(R.string.CameraControls_timer_3s)).check(matches(isDisplayed()))
    onView(withText(R.string.CameraControls_timer_5s)).check(matches(isDisplayed()))
    onView(withText(R.string.CameraControls_timer_10s)).check(matches(isDisplayed()))
  }

  @Test
  fun when3sSelected_thenTimerOptionsHide() {
    launchCamera()

    onView(withId(R.id.camera_timer_button)).perform(click())
    onView(withText(R.string.CameraControls_timer_3s)).perform(click())

    onView(withId(R.id.camera_timer_options)).check(matches(withEffectiveVisibility(Visibility.GONE)))
  }

  @Test
  fun when5sSelected_thenTimerOptionsHide() {
    launchCamera()

    onView(withId(R.id.camera_timer_button)).perform(click())
    onView(withText(R.string.CameraControls_timer_5s)).perform(click())

    onView(withId(R.id.camera_timer_options)).check(matches(withEffectiveVisibility(Visibility.GONE)))
  }

  @Test
  fun when10sSelected_thenTimerOptionsHide() {
    launchCamera()

    onView(withId(R.id.camera_timer_button)).perform(click())
    onView(withText(R.string.CameraControls_timer_10s)).perform(click())

    onView(withId(R.id.camera_timer_options)).check(matches(withEffectiveVisibility(Visibility.GONE)))
  }

  @Test
  fun whenOffSelected_thenTimerOptionsHide() {
    launchCamera()

    onView(withId(R.id.camera_timer_button)).perform(click())
    onView(withText(R.string.CameraControls_timer_off)).perform(click())

    onView(withId(R.id.camera_timer_options)).check(matches(withEffectiveVisibility(Visibility.GONE)))
  }

  @Test
  fun whenTimerButtonClickedTwice_thenOptionsToggleOff() {
    launchCamera()

    onView(withId(R.id.camera_timer_button)).perform(click())
    onView(withText(R.string.CameraControls_timer_3s)).check(matches(isDisplayed()))

    onView(withId(R.id.camera_timer_button)).perform(click())
    onView(withId(R.id.camera_timer_options)).check(matches(withEffectiveVisibility(Visibility.GONE)))
  }

  // ──────────────────────────────────────────────────────
  // Countdown behavior - timer actually runs before capture
  // ──────────────────────────────────────────────────────

  @Test
  fun when3sSelectedAndCaptureClicked_thenCountdownAppearsAndShowsNumbers() {
    val scenario = launchCamera()
    waitForCameraReady()

    onView(withId(R.id.camera_timer_button)).perform(click())
    onView(withText(R.string.CameraControls_timer_3s)).perform(click())
    onView(withId(R.id.camera_capture_button)).perform(tapCaptureForPhoto())

    onView(withId(R.id.camera_timer_countdown))
      .check(matches(allOf(isDisplayed(), anyOf(withText("3"), withText("2"), withText("1")))))
  }

  @Test
  fun when5sSelectedAndCaptureClicked_thenCountdownAppearsAndShowsNumbers() {
    val scenario = launchCamera()
    waitForCameraReady()

    onView(withId(R.id.camera_timer_button)).perform(click())
    onView(withText(R.string.CameraControls_timer_5s)).perform(click())
    onView(withId(R.id.camera_capture_button)).perform(tapCaptureForPhoto())

    onView(withId(R.id.camera_timer_countdown))
      .check(matches(allOf(isDisplayed(), anyOf(withText("5"), withText("4"), withText("3"), withText("2"), withText("1")))))
  }

  @Test
  fun when10sSelectedAndCaptureClicked_thenCountdownAppearsAndShowsNumbers() {
    val scenario = launchCamera()
    waitForCameraReady()

    onView(withId(R.id.camera_timer_button)).perform(click())
    onView(withText(R.string.CameraControls_timer_10s)).perform(click())
    onView(withId(R.id.camera_capture_button)).perform(tapCaptureForPhoto())

    onView(withId(R.id.camera_timer_countdown))
      .check(matches(allOf(isDisplayed(), anyOf(withText("10"), withText("9"), withText("8"), withText("7"), withText("6"), withText("5"), withText("4"), withText("3"), withText("2"), withText("1")))))
  }

  @Test
  fun when5sSelectedAndCaptureClicked_thenCountdownProgressesBeforePhoto() {
    val scenario = launchCamera()
    waitForCameraReady()

    onView(withId(R.id.camera_timer_button)).perform(click())
    onView(withText(R.string.CameraControls_timer_5s)).perform(click())
    onView(withId(R.id.camera_capture_button)).perform(tapCaptureForPhoto())

    onView(withId(R.id.camera_timer_countdown)).check(matches(isDisplayed()))
    Thread.sleep(1500)
    onView(withId(R.id.camera_timer_countdown))
      .check(matches(anyOf(withText("4"), withText("3"), withText("2"), withText("1"))))
  }

  // ──────────────────────────────────────────────────────
  // Helpers
  // ──────────────────────────────────────────────────────

  /**
   * Taps the capture button via performClick() to trigger photo capture only.
   * Espresso's click() can trigger long-press (video recording) on slow emulators.
   * perform() runs on the main thread, so we call performClick() directly.
   */
  private fun tapCaptureForPhoto(): ViewAction = object : ViewAction {
    override fun getDescription() = "performClick on capture button (photo, not video)"
    override fun getConstraints() = isDisplayed()
    override fun perform(uiController: androidx.test.espresso.UiController, view: View) {
      view.performClick()
    }
  }

  private fun waitForCameraReady() {
    Thread.sleep(6000)
  }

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

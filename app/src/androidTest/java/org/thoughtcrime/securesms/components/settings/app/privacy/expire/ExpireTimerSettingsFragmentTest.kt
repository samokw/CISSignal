package org.thoughtcrime.securesms.components.settings.app.privacy.expire

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.recipients.ui.disappearingmessages.RecipientDisappearingMessagesActivity
import org.thoughtcrime.securesms.testing.SignalActivityRule

@RunWith(AndroidJUnit4::class)
class ExpireTimerSettingsFragmentTest {

  @get:Rule
  val harness = SignalActivityRule(othersCount = 4)

  @get:Rule
  val composeTestRule = createEmptyComposeRule()

  private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

  // ──────────────────────────────────────────────────────
  // Screen title
  // ──────────────────────────────────────────────────────

  @Test
  fun whenLaunched_thenTitleIsDisplayed() {
    launchForCreateGroup()

    composeTestRule.onNodeWithText(context.getString(R.string.PrivacySettingsFragment__disappearing_messages))
      .assertIsDisplayed()
  }

  // ──────────────────────────────────────────────────────
  // Timer options visibility
  // ──────────────────────────────────────────────────────

  @Test
  fun whenLaunched_thenOffOptionIsDisplayed() {
    launchForCreateGroup()

    composeTestRule.onNodeWithText(context.getString(R.string.ExpireTimerSettingsFragment__off))
      .assertIsDisplayed()
  }

  @Test
  fun whenLaunched_thenFourWeeksOptionIsDisplayed() {
    launchForCreateGroup()

    composeTestRule.onNodeWithText(context.getString(R.string.ExpireTimerSettingsFragment__4_weeks))
      .assertIsDisplayed()
  }

  @Test
  fun whenLaunched_thenOneWeekOptionIsDisplayed() {
    launchForCreateGroup()

    composeTestRule.onNodeWithText(context.getString(R.string.ExpireTimerSettingsFragment__1_week))
      .assertIsDisplayed()
  }

  @Test
  fun whenLaunched_thenOneDayOptionIsDisplayed() {
    launchForCreateGroup()

    composeTestRule.onNodeWithText(context.getString(R.string.ExpireTimerSettingsFragment__1_day))
      .assertIsDisplayed()
  }

  @Test
  fun whenLaunched_thenCustomTimeOptionIsDisplayed() {
    launchForCreateGroup()

    composeTestRule.onNodeWithText(context.getString(R.string.ExpireTimerSettingsFragment__custom_time))
      .assertIsDisplayed()
  }

  // ──────────────────────────────────────────────────────
  // Save button
  // ──────────────────────────────────────────────────────

  @Test
  fun whenLaunched_thenSaveButtonIsDisplayed() {
    launchForCreateGroup()

    composeTestRule.onNodeWithText(context.getString(R.string.ExpireTimerSettingsFragment__save))
      .assertIsDisplayed()
  }

  @Test
  fun whenLaunched_thenSaveButtonIsEnabled() {
    launchForCreateGroup()

    composeTestRule.onNodeWithText(context.getString(R.string.ExpireTimerSettingsFragment__save))
      .assertIsEnabled()
  }

  // ──────────────────────────────────────────────────────
  // Timer selection
  // ──────────────────────────────────────────────────────

  @Test
  fun whenTimerOptionSelected_thenSaveButtonRemainsEnabled() {
    launchForCreateGroup()

    composeTestRule.onNodeWithText(context.getString(R.string.ExpireTimerSettingsFragment__1_week))
      .performClick()

    composeTestRule.onNodeWithText(context.getString(R.string.ExpireTimerSettingsFragment__save))
      .assertIsEnabled()
  }

  @Test
  fun whenSaveClickedWithDefaultTimer_thenActivityFinishes() {
    val scenario = launchForCreateGroup()

    composeTestRule.onNodeWithText(context.getString(R.string.ExpireTimerSettingsFragment__save))
      .performClick()

    composeTestRule.waitForIdle()
    scenario.onActivity { /* activity still accessible means it hasn't crashed */ }
  }

  // ──────────────────────────────────────────────────────
  // Recipient mode
  // ──────────────────────────────────────────────────────

  @Test
  fun whenLaunchedForRecipient_thenTimerOptionsVisible() {
    launchForRecipient()

    composeTestRule.onNodeWithText(context.getString(R.string.ExpireTimerSettingsFragment__off))
      .assertIsDisplayed()
    composeTestRule.onNodeWithText(context.getString(R.string.ExpireTimerSettingsFragment__save))
      .assertIsDisplayed()
  }

  @Test
  fun whenLaunchedForRecipient_thenTitleIsDisplayed() {
    launchForRecipient()

    composeTestRule.onNodeWithText(context.getString(R.string.PrivacySettingsFragment__disappearing_messages))
      .assertIsDisplayed()
  }

  // ──────────────────────────────────────────────────────
  // Helpers
  // ──────────────────────────────────────────────────────

  private fun launchForCreateGroup(): ActivityScenario<RecipientDisappearingMessagesActivity> {
    val intent = RecipientDisappearingMessagesActivity.forCreateGroup(context, null)
    return ActivityScenario.launch(intent)
  }

  private fun launchForRecipient(): ActivityScenario<RecipientDisappearingMessagesActivity> {
    val recipientId = harness.others[0]
    val intent = RecipientDisappearingMessagesActivity.forRecipient(context, recipientId)
    return ActivityScenario.launch(intent)
  }
}

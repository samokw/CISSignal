/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.stories.viewer

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.CoreMatchers.not
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.database.MessageType
import org.thoughtcrime.securesms.database.MmsHelper
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.database.model.Mention
import org.thoughtcrime.securesms.database.model.StoryType
import org.thoughtcrime.securesms.keyvalue.SignalStore
import org.thoughtcrime.securesms.mms.IncomingMessage
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.stories.StoryViewerArgs
import org.thoughtcrime.securesms.testing.SignalActivityRule

@RunWith(AndroidJUnit4::class)
class StoryMentionIndicatorTest {

  @get:Rule
  val harness = SignalActivityRule(othersCount = 2)

  @Test
  fun givenStoryWithMention_whenStoryViewerOpened_thenMentionIndicatorIsVisible() {
    val messageId = insertStory(withMention = true)

    launchStoryViewer(messageId)
    waitForLoad()

    onView(withId(R.id.story_mention_indicator)).check(matches(isDisplayed()))
  }

  @Test
  fun givenStoryWithoutMention_whenStoryViewerOpened_thenMentionIndicatorIsHidden() {
    val messageId = insertStory(withMention = false)

    launchStoryViewer(messageId)
    waitForLoad()

    onView(withId(R.id.story_mention_indicator)).check(matches(not(isDisplayed())))
  }

  @Test
  fun givenStoryWithMention_whenMentionIndicatorTapped_thenRecipientBottomSheetIsShown() {
    val messageId = insertStory(withMention = true)

    launchStoryViewer(messageId)
    waitForLoad()

    onView(withId(R.id.story_mention_indicator)).perform(click())

    onView(withId(R.id.rbs_recipient_avatar)).check(matches(isDisplayed()))
  }

  // region helpers

  private fun insertStory(withMention: Boolean): Long {
    val senderId = harness.others[0]
    val sender = Recipient.resolved(senderId)
    val threadId = SignalDatabase.threads.getOrCreateThreadIdFor(sender)
    val now = System.currentTimeMillis()

    SignalDatabase.recipients.setProfileSharing(senderId, true)

    val incomingStory = IncomingMessage(
      type = MessageType.NORMAL,
      from = senderId,
      sentTimeMillis = now,
      serverTimeMillis = now,
      receivedTimeMillis = now,
      storyType = StoryType.STORY_WITH_REPLIES,
      isUnidentified = true
    )

    val messageId = MmsHelper.insert(incomingStory, threadId).get().messageId

    if (withMention) {
      val mentioneeId = harness.others[1]
      SignalDatabase.storyMentions.insert(messageId, listOf(Mention(mentioneeId, 0, 5)))
    }

    return messageId
  }

  private fun launchStoryViewer(storyId: Long): ActivityScenario<StoryViewerActivity> {
    val senderId = harness.others[0]

    // Prevent the first-time navigation dialog from appearing over the story viewer
    SignalStore.story.userHasSeenFirstNavView = true
    SignalStore.story.userHasViewedOnboardingStory = true

    val args = StoryViewerArgs(
      recipientId = senderId,
      isInHiddenStoryMode = false,
      storyId = storyId
    )
    return ActivityScenario.launch(StoryViewerActivity.createIntent(harness.context, args))
  }

  private fun waitForLoad() {
    Thread.sleep(2000)
  }

  // endregion
}

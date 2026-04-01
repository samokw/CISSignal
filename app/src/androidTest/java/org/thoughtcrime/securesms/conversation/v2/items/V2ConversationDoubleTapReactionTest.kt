package org.thoughtcrime.securesms.conversation.v2.items

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.doubleClick
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.CoreMatchers.not
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.conversation.v2.ConversationActivity
import org.thoughtcrime.securesms.database.MessageType
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.mms.IncomingMessage
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.testing.SignalActivityRule

@RunWith(AndroidJUnit4::class)
class V2ConversationDoubleTapReactionTest {

  @get:Rule
  val harness = SignalActivityRule(othersCount = 1)

  @Test
  fun doubleTap_togglesHeartReaction() {
    val buddyId = harness.others[0]
    val buddy = Recipient.resolved(buddyId)
    val threadId = SignalDatabase.threads.getOrCreateThreadIdFor(buddy)
    val messageBody = "Double tap this message"
    val now = System.currentTimeMillis()

    // Allow reactions for this conversation
    SignalDatabase.recipients.setProfileSharing(buddyId, true)

    // Insert an incoming message with known text
    val incomingMessage = IncomingMessage(
      type = MessageType.NORMAL,
      from = buddyId,
      sentTimeMillis = now,
      serverTimeMillis = now,
      receivedTimeMillis = now,
      body = messageBody,
      isUnidentified = true
    )
    SignalDatabase.messages.insertMessageInbox(incomingMessage, threadId)

    // Open the conversation
    harness.launchActivity<ConversationActivity> {
      putExtra("recipient_id", buddyId.serialize())
      putExtra("thread_id", threadId)
    }

    // Double tap the message
    onView(withText(messageBody))
      .check(matches(isDisplayed()))
      .perform(doubleClick())

    // Check that the heart reaction appears
    onView(withId(R.id.conversation_item_reactions))
      .check(matches(isDisplayed()))
      .check(matches(hasDescendant(withContentDescription("❤️"))))

    // Double tap again to remove the reaction
    onView(withText(messageBody))
      .perform(doubleClick())

    // Check that the heart is gone
    onView(withId(R.id.conversation_item_reactions))
      .check(matches(not(hasDescendant(withContentDescription("❤️")))))
  }
}

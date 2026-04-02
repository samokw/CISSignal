package org.thoughtcrime.securesms.conversation.v2

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.reactivex.rxjava3.core.Completable
import org.junit.Test
import org.thoughtcrime.securesms.database.model.MessageRecord
import org.thoughtcrime.securesms.database.model.ReactionRecord
import org.thoughtcrime.securesms.recipients.RecipientId

class ConversationDoubleTapHeartToggleTest {

  private val repository = mockk<ConversationRepository>(relaxed = true)
  private val selfId = mockk<RecipientId>(relaxed = true)

  private fun updateReaction(
    messageRecord: MessageRecord,
    emoji: String
  ): Completable {
    val existing = messageRecord.reactions.firstOrNull {
      it.author == selfId
    }

    return when {
      existing == null -> repository.sendNewReaction(messageRecord, emoji)
      existing.emoji == emoji -> repository.sendReactionRemoval(messageRecord, existing)
      else -> repository.sendNewReaction(messageRecord, emoji)
    }
  }

  // TEST 1: Sends a new heart reaction when the user has not reacted to the message
  @Test
  fun `when no reaction exists, send new heart`() {
    val message = mockk<MessageRecord>()

    // No existing reactions on the message
    every { message.reactions } returns emptyList()

    every { repository.sendNewReaction(any(), any()) } returns Completable.complete()

    updateReaction(message, "❤️").test().assertComplete()

    // Verify that a new heart reaction is sent
    verify { repository.sendNewReaction(message, "❤️") }
  }

  // TEST 2: Removes the heart reaction if the user already reacted with a heart
  @Test
  fun `when heart already exists, remove it`() {
    val message = mockk<MessageRecord>()
    val reaction = mockk<ReactionRecord>()

    // Existing heart reaction from current user
    every { reaction.emoji } returns "❤️"
    every { reaction.author } returns selfId
    every { message.reactions } returns listOf(reaction)

    every { repository.sendReactionRemoval(any(), any()) } returns Completable.complete()

    updateReaction(message, "❤️").test().assertComplete()

    // Verify that the existing heart reaction is removed
    verify { repository.sendReactionRemoval(message, reaction) }
  }

  // TEST 3: Replaces an existing non-heart reaction with a heart reaction
  @Test
  fun `when different reaction exists, replace with heart`() {
    val message = mockk<MessageRecord>()
    val reaction = mockk<ReactionRecord>()

    // Existing reaction is NOT a heart
    every { reaction.emoji } returns "👍"
    every { reaction.author } returns selfId
    every { message.reactions } returns listOf(reaction)

    every { repository.sendNewReaction(any(), any()) } returns Completable.complete()

    updateReaction(message, "❤️").test().assertComplete()

    // Verify that a new heart reaction is sent (replacing the old one)
    verify { repository.sendNewReaction(message, "❤️") }
  }
}

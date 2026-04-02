package org.thoughtcrime.securesms.database

import android.app.Application
import assertk.assertThat
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.thoughtcrime.securesms.database.model.Mention
import org.thoughtcrime.securesms.recipients.RecipientId
import org.thoughtcrime.securesms.testutil.SignalDatabaseRule

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, application = Application::class)
class StoryMentionTableTest {

  @get:Rule
  val signalDatabaseRule = SignalDatabaseRule()

  private fun createMention(recipientId: Long, start: Int = 0, length: Int = 1): Mention {
    return Mention(RecipientId.from(recipientId), start, length)
  }

  @Test
  fun `getMentionsForStory when no mentions exist returns empty list`() {
    assertThat(SignalDatabase.storyMentions.getMentionsForStory(999L)).isEmpty()
  }

  @Test
  fun `insert persists mentions and getMentionsForStory retrieves them`() {
    val messageId = 1L
    val mentions = listOf(
      createMention(10L, 0, 5),
      createMention(20L, 6, 4)
    )

    SignalDatabase.storyMentions.insert(messageId, mentions)

    val result = SignalDatabase.storyMentions.getMentionsForStory(messageId)

    assertThat(result).hasSize(2)
    assertThat(result.map { it.recipientId }).containsExactlyInAnyOrder(
      RecipientId.from(10L),
      RecipientId.from(20L)
    )
  }

  @Test
  fun `getStoriesMentioningUser returns correct message IDs`() {
    val recipientId = RecipientId.from(42L)
    val mention = createMention(42L)

    SignalDatabase.storyMentions.insert(100L, listOf(mention))
    SignalDatabase.storyMentions.insert(200L, listOf(mention))
    SignalDatabase.storyMentions.insert(300L, listOf(createMention(99L)))

    val result = SignalDatabase.storyMentions.getStoriesMentioningUser(recipientId)

    assertThat(result).hasSize(2)
    assertThat(result).containsExactlyInAnyOrder(100L, 200L)
  }

  @Test
  fun `deleteMentionsForStory removes only mentions for given message`() {
    SignalDatabase.storyMentions.insert(1L, listOf(createMention(10L)))
    SignalDatabase.storyMentions.insert(2L, listOf(createMention(20L)))

    SignalDatabase.storyMentions.deleteMentionsForStory(1L)

    assertThat(SignalDatabase.storyMentions.getMentionsForStory(1L)).isEmpty()
    assertThat(SignalDatabase.storyMentions.getMentionsForStory(2L)).hasSize(1)
  }

  @Test
  fun `insert with empty collection does not fail`() {
    SignalDatabase.storyMentions.insert(1L, emptyList())
    assertThat(SignalDatabase.storyMentions.getMentionsForStory(1L)).isEmpty()
  }

  @Test
  fun `getMentionsForStory preserves range_start and range_length`() {
    val mention = Mention(RecipientId.from(5L), 10, 7)
    SignalDatabase.storyMentions.insert(1L, listOf(mention))

    val result = SignalDatabase.storyMentions.getMentionsForStory(1L).single()

    assertThat(result.start).isEqualTo(10)
    assertThat(result.length).isEqualTo(7)
    assertThat(result.recipientId).isEqualTo(RecipientId.from(5L))
  }
}

package org.thoughtcrime.securesms.stories.viewer.reply.composer

import android.app.Application
import android.view.View
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.thoughtcrime.securesms.R

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class StoryReactionBarTest {

  @Test
  fun `Given reaction bar, when emoji clicked, then callback receives emoji`() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val bar = StoryReactionBar(context)

    var selected: String? = null
    bar.callback = object : StoryReactionBar.Callback {
      override fun onTouchOutsideOfReactionBar() = Unit
      override fun onReactionSelected(emoji: String) {
        selected = emoji
      }
      override fun onOpenReactionPicker() = Unit
    }

    val firstEmojiView = bar.findViewById<View>(R.id.reaction_1)
    firstEmojiView.performClick()

    // If the bar is configured with at least one reaction, clicking should produce a non-null emoji.
    // This verifies wiring from view click -> callback without depending on specific emoji values.
    assertEquals(false, selected.isNullOrEmpty())
  }

  @Test
  fun `Given reaction bar, when any emoji clicked, then picker callback invoked`() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val bar = StoryReactionBar(context)

    var opened = false
    bar.callback = object : StoryReactionBar.Callback {
      override fun onTouchOutsideOfReactionBar() = Unit
      override fun onReactionSelected(emoji: String) = Unit
      override fun onOpenReactionPicker() {
        opened = true
      }
    }

    val anyEmojiView = bar.findViewById<View>(R.id.reaction_7)
    anyEmojiView.performClick()

    assertEquals(true, opened)
  }
}


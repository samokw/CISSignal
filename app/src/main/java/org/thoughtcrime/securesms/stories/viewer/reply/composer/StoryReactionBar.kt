package org.thoughtcrime.securesms.stories.viewer.reply.composer

import android.content.Context
import android.util.AttributeSet
import androidx.constraintlayout.widget.ConstraintLayout
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.components.emoji.EmojiImageView
import org.thoughtcrime.securesms.keyvalue.SignalStore

class StoryReactionBar @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null
) : ConstraintLayout(context, attrs) {

  var callback: Callback? = null

  init {
    inflate(context, R.layout.stories_reaction_bar, this)

    val emojiViews: List<EmojiImageView> = listOf(
      findViewById(R.id.reaction_1),
      findViewById(R.id.reaction_2),
      findViewById(R.id.reaction_3),
      findViewById(R.id.reaction_4),
      findViewById(R.id.reaction_5),
      findViewById(R.id.reaction_6),
      findViewById(R.id.reaction_7)
    )

    if (!isInEditMode) {
      val emojis = SignalStore.emoji.reactions
      emojiViews.forEachIndexed { index, emojiImageView ->
        if (index == emojiViews.lastIndex) {
          emojiImageView.setImageResource(R.drawable.ic_any_emoji_32)
          emojiImageView.setOnClickListener { onOpenReactionPicker() }
        } else if (index < emojis.size) {
          val emoji = SignalStore.emoji.getPreferredVariation(emojis[index])
          emojiImageView.setImageEmoji(emoji)
          emojiImageView.setOnClickListener { onEmojiSelected(emoji) }
        }
      }
    }

    setOnClickListener {
      callback?.onTouchOutsideOfReactionBar()
    }
  }

  private fun onEmojiSelected(emoji: String) {
    callback?.onReactionSelected(emoji)
  }

  private fun onOpenReactionPicker() {
    callback?.onOpenReactionPicker()
  }

  interface Callback {
    fun onTouchOutsideOfReactionBar()
    fun onReactionSelected(emoji: String)
    fun onOpenReactionPicker()
  }
}

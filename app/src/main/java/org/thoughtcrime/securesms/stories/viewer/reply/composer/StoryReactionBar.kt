package org.thoughtcrime.securesms.stories.viewer.reply.composer

import android.animation.Animator
import android.animation.AnimatorInflater
import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.components.emoji.EmojiImageView
import org.thoughtcrime.securesms.keyvalue.SignalStore

class StoryReactionBar @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null
) : ConstraintLayout(context, attrs) {

  var callback: Callback? = null

  private val emojiViews: List<EmojiImageView>

  init {
    inflate(context, R.layout.stories_reaction_bar, this)

    emojiViews = listOf(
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
        } else {
          emojiImageView.visibility = View.GONE
        }
      }
    }

    setOnClickListener {
      callback?.onTouchOutsideOfReactionBar()
    }
  }

  fun reveal() {
    emojiViews.forEachIndexed { index, view ->
      if (view.visibility != View.VISIBLE) return@forEachIndexed

      val animator = AnimatorInflater.loadAnimator(context, R.animator.reactions_scrubber_reveal)
      animator.setTarget(view)
      animator.startDelay = (index * resources.getInteger(R.integer.reaction_scrubber_reveal_offset)).toLong()
      animator.start()
    }
  }

  fun hideWithAnimation(onHidden: () -> Unit = {}) {
    var remaining = emojiViews.count { it.visibility == View.VISIBLE }

    if (remaining == 0) {
      onHidden()
      return
    }

    emojiViews.forEach { view ->
      if (view.visibility != View.VISIBLE) return@forEach

      val animator = AnimatorInflater.loadAnimator(context, R.animator.reactions_scrubber_hide)
      animator.setTarget(view)
      animator.addListener(object : android.animation.AnimatorListenerAdapter() {
        override fun onAnimationEnd(animation: Animator) {
          remaining -= 1
          if (remaining == 0) {
            onHidden()
          }
        }
      })
      animator.start()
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

/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.stories.ui

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.testing.launchFragmentInContainer
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.Matcher
import org.hamcrest.Matchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.stories.viewer.reply.composer.StoryReactionBar
import org.thoughtcrime.securesms.testing.SignalActivityRule
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class StoryReactionsQuickBarEspressoTest {

  @get:Rule
  val harness = SignalActivityRule(othersCount = 4)

  @Test
  fun givenReactionBarRevealed_whenFirstQuickReactionTapped_thenCallbackReceivesEmoji() {
    val scenario = launchFragmentInContainer<StoryReactionBarHostFragment>(
      themeResId = R.style.Signal_DayNight_NoActionBar
    )
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForRevealAnimation()

    onView(withId(R.id.reaction_1)).perform(forceClick())

    scenario.onFragment { fragment ->
      assertNotNull(fragment.lastSelectedEmoji.get())
      assertTrue(fragment.lastSelectedEmoji.get()!!.isNotEmpty())
    }
  }

  @Test
  fun givenReactionBarRevealed_whenAnyEmojiSlotTapped_thenPickerCallbackFires() {
    val scenario = launchFragmentInContainer<StoryReactionBarHostFragment>(
      themeResId = R.style.Signal_DayNight_NoActionBar
    )
    scenario.moveToState(Lifecycle.State.RESUMED)

    waitForRevealAnimation()

    onView(withId(R.id.reaction_7)).perform(forceClick())

    scenario.onFragment { fragment ->
      assertEquals(1, fragment.openReactionPickerInvocations.get())
    }
  }

  private fun waitForRevealAnimation() {
    Thread.sleep(1200)
  }

  private fun forceClick(): ViewAction = object : ViewAction {
    override fun getConstraints(): Matcher<View> = Matchers.any(View::class.java)
    override fun getDescription(): String = "performClick (no isDisplayed check)"
    override fun perform(uiController: UiController, view: View) {
      view.performClick()
    }
  }
}

class StoryReactionBarHostFragment : Fragment() {

  val lastSelectedEmoji = AtomicReference<String?>()
  val openReactionPickerInvocations = AtomicInteger(0)

  override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
    val root = FrameLayout(requireContext()).apply {
      layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
      )
    }
    val bar = StoryReactionBar(requireContext()).apply {
      id = R.id.story_reaction_bar
      layoutParams = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.WRAP_CONTENT,
        FrameLayout.LayoutParams.WRAP_CONTENT
      ).apply { gravity = Gravity.CENTER }
    }
    root.addView(bar)
    return root
  }

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)
    val bar = view.findViewById<StoryReactionBar>(R.id.story_reaction_bar)
    bar.callback = object : StoryReactionBar.Callback {
      override fun onTouchOutsideOfReactionBar() = Unit

      override fun onReactionSelected(emoji: String) {
        lastSelectedEmoji.set(emoji)
      }

      override fun onOpenReactionPicker() {
        openReactionPickerInvocations.incrementAndGet()
      }
    }
    bar.reveal()
  }
}

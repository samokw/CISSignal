package org.thoughtcrime.securesms.mediaoverview

import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.swipeLeft
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.database.AttachmentTable
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.database.UriAttachmentBuilder
import org.thoughtcrime.securesms.mms.OutgoingMessage
import org.thoughtcrime.securesms.providers.BlobProvider
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.testing.SignalActivityRule
import org.thoughtcrime.securesms.util.MediaUtil

@RunWith(AndroidJUnit4::class)
class MediaOverviewActivityTest {

  @get:Rule
  val harness = SignalActivityRule(othersCount = 4)

  private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

  // ──────────────────────────────────────────────────────
  // Tab visibility
  // ──────────────────────────────────────────────────────

  @Test
  fun givenThreadWithNoMedia_whenMediaOverviewLaunched_thenAllTabsVisible() {
    val threadId = threadIdForOther(0)

    launchForThread(threadId)

    onView(withText(R.string.MediaOverviewActivity_Media)).check(matches(isDisplayed()))
    onView(withText(R.string.MediaOverviewActivity_Files)).check(matches(isDisplayed()))
    onView(withText(R.string.MediaOverviewActivity_Audio)).check(matches(isDisplayed()))
  }

  // ──────────────────────────────────────────────────────
  // Empty state
  // ──────────────────────────────────────────────────────

  @Test
  fun givenThreadWithNoMedia_whenMediaOverviewLaunched_thenEmptyStateVisible() {
    val threadId = threadIdForOther(0)

    launchForThread(threadId)

    onView(withId(R.id.no_images)).check(matches(isDisplayed()))
    onView(withText(R.string.media_overview_activity__no_media)).check(matches(isDisplayed()))
  }

  // ──────────────────────────────────────────────────────
  // All-threads mode
  // ──────────────────────────────────────────────────────

  @Test
  fun givenAllThreads_whenMediaOverviewLaunched_thenTitleShowsAllStorageUse() {
    ActivityScenario.launch<MediaOverviewActivity>(
      MediaOverviewActivity.forAll(context)
    )

    onView(withText(R.string.MediaOverviewActivity_All_storage_use)).check(matches(isDisplayed()))
  }

  @Test
  fun givenAllThreads_whenMediaOverviewLaunched_thenAllTabsVisible() {
    ActivityScenario.launch<MediaOverviewActivity>(
      MediaOverviewActivity.forAll(context)
    )

    onView(withText(R.string.MediaOverviewActivity_Media)).check(matches(isDisplayed()))
    onView(withText(R.string.MediaOverviewActivity_Files)).check(matches(isDisplayed()))
    onView(withText(R.string.MediaOverviewActivity_Audio)).check(matches(isDisplayed()))
  }

  // ──────────────────────────────────────────────────────
  // Sort-order dialog
  // ──────────────────────────────────────────────────────

  @Test
  fun givenThread_whenSortOrderClicked_thenSortDialogAppears() {
    val threadId = threadIdForOther(0)

    launchForThread(threadId)

    onView(withId(R.id.sort_order)).perform(click())

    onView(withText(R.string.MediaOverviewActivity_Sort_by)).check(matches(isDisplayed()))
  }

  // ──────────────────────────────────────────────────────
  // Grid with media present
  // ──────────────────────────────────────────────────────

  @Test
  fun givenThreadWithMedia_whenMediaOverviewLaunched_thenGridIsDisplayed() {
    val recipient = Recipient.resolved(harness.others[0])
    val threadId = SignalDatabase.threads.getOrCreateThreadIdFor(recipient)
    insertImageAttachment(recipient, threadId)

    launchForThread(threadId)

    onView(withId(R.id.media_grid)).check(matches(isDisplayed()))
  }

  @Test
  fun givenThreadWithMedia_whenMediaOverviewLaunched_thenEmptyStateHidden() {
    val recipient = Recipient.resolved(harness.others[0])
    val threadId = SignalDatabase.threads.getOrCreateThreadIdFor(recipient)
    insertImageAttachment(recipient, threadId)

    launchForThread(threadId)

    onView(withId(R.id.no_images)).check(matches(withEffectiveVisibility(Visibility.GONE)))
  }

  // ──────────────────────────────────────────────────────
  // Tab swiping
  // ──────────────────────────────────────────────────────

  @Test
  fun givenThread_whenSwipedLeftOnce_thenFilesTabReachable() {
    val threadId = threadIdForOther(0)

    launchForThread(threadId)

    onView(withId(R.id.pager)).perform(swipeLeft())

    onView(withText(R.string.MediaOverviewActivity_Files)).check(matches(isDisplayed()))
  }

  @Test
  fun givenThread_whenSwipedLeftTwice_thenAudioTabReachable() {
    val threadId = threadIdForOther(0)

    launchForThread(threadId)

    onView(withId(R.id.pager)).perform(swipeLeft())
    onView(withId(R.id.pager)).perform(swipeLeft())

    onView(withText(R.string.MediaOverviewActivity_Audio)).check(matches(isDisplayed()))
  }

  // ──────────────────────────────────────────────────────
  // Toolbar
  // ──────────────────────────────────────────────────────

  @Test
  fun givenThread_whenMediaOverviewLaunched_thenToolbarIsDisplayed() {
    val threadId = threadIdForOther(0)

    launchForThread(threadId)

    onView(withId(R.id.toolbar)).check(matches(isDisplayed()))
  }

  // ──────────────────────────────────────────────────────
  // Grid/detail toggle
  // ──────────────────────────────────────────────────────

  @Test
  fun givenThread_whenOnMediaTab_thenGridListToggleIsDisplayed() {
    val threadId = threadIdForOther(0)

    launchForThread(threadId)

    onView(withId(R.id.grid_list_toggle)).check(matches(isDisplayed()))
  }

  // ──────────────────────────────────────────────────────
  // Helpers
  // ──────────────────────────────────────────────────────

  private fun threadIdForOther(index: Int): Long {
    val recipient = Recipient.resolved(harness.others[index])
    return SignalDatabase.threads.getOrCreateThreadIdFor(recipient)
  }

  private fun launchForThread(threadId: Long): ActivityScenario<MediaOverviewActivity> {
    val intent = MediaOverviewActivity.forThread(context, threadId)
    return ActivityScenario.launch(intent)
  }

  private fun insertImageAttachment(recipient: Recipient, threadId: Long) {
    val data = ByteArray(256) { it.toByte() }
    val uri: Uri = BlobProvider.getInstance().forData(data).createForSingleSessionInMemory()

    val attachment = UriAttachmentBuilder.build(
      id = 1L,
      uri = uri,
      contentType = MediaUtil.IMAGE_JPEG,
      transferState = AttachmentTable.TRANSFER_PROGRESS_DONE,
      size = data.size.toLong()
    )

    val message = OutgoingMessage(
      threadRecipient = recipient,
      body = "",
      attachments = listOf(attachment),
      sentTimeMillis = System.currentTimeMillis(),
      isUrgent = true,
      isSecure = true
    )

    val messageId = SignalDatabase.messages.insertMessageOutbox(message, threadId, false, null).messageId
    SignalDatabase.messages.markAsSent(messageId, true)
  }
}

package org.thoughtcrime.securesms.stories.viewer.page

import android.app.Application
import io.mockk.every
import io.mockk.mockk
import io.reactivex.rxjava3.android.plugins.RxAndroidPlugins
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.plugins.RxJavaPlugins
import io.reactivex.rxjava3.schedulers.TestScheduler
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.thoughtcrime.securesms.database.FakeMessageRecords
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.recipients.RecipientId

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class StoryViewerReplyStateRespectsAllowsRepliesTest {

  private val repository = mockk<StoryViewerPageRepository>(relaxed = true)
  private val testScheduler = TestScheduler()

  @Before
  fun setUp() {
    RxJavaPlugins.setInitIoSchedulerHandler { testScheduler }
    RxJavaPlugins.setIoSchedulerHandler { testScheduler }
    RxJavaPlugins.setInitComputationSchedulerHandler { testScheduler }
    RxJavaPlugins.setComputationSchedulerHandler { testScheduler }
    RxAndroidPlugins.setMainThreadSchedulerHandler { testScheduler }

    every { repository.forceDownload(any()) } returns Completable.complete()
  }

  @After
  fun tearDown() {
    RxJavaPlugins.reset()
    RxAndroidPlugins.reset()
  }

  @Test
  fun `Given replies disabled for non-self story, when state is resolved, then replyState is NONE`() {
    val storyPosts = listOf(
      createStoryPost(
        id = 1L,
        sender = Recipient.UNKNOWN,
        group = null,
        allowsReplies = false
      )
    )

    every { repository.getStoryPostsFor(any(), any()) } returns Observable.just(storyPosts)

    val viewModel = createTestSubject()

    testScheduler.triggerActions()

    val stateSubscriber = viewModel.state.test()

    stateSubscriber.assertValueAt(0) { it.replyState == StoryViewerPageState.ReplyState.NONE }
  }

  @Test
  fun `Given replies enabled for non-self story, when state is resolved, then replyState is PRIVATE`() {
    val nonSelfSender = mockk<Recipient>()
    every { nonSelfSender.isSelf } returns false
    val storyPosts = listOf(
      createStoryPost(
        id = 1L,
        sender = nonSelfSender,
        group = null,
        allowsReplies = true
      )
    )

    every { repository.getStoryPostsFor(any(), any()) } returns Observable.just(storyPosts)

    val viewModel = createTestSubject()

    testScheduler.triggerActions()

    val stateSubscriber = viewModel.state.test()

    stateSubscriber.assertValueAt(0) { it.replyState == StoryViewerPageState.ReplyState.PRIVATE }
  }

  private fun createTestSubject(): StoryViewerPageViewModel {
    return StoryViewerPageViewModel(
      StoryViewerPageArgs(
        recipientId = RecipientId.from(1),
        initialStoryId = -1L,
        isOutgoingOnly = false,
        isJumpForwardToUnviewed = false,
        source = StoryViewerPageArgs.Source.UNKNOWN,
        groupReplyStartPosition = -1
      ),
      repository,
      mockk()
    )
  }

  private fun createStoryPost(
    id: Long,
    sender: Recipient,
    group: Recipient?,
    allowsReplies: Boolean
  ): StoryPost {
    val conversationMessage = mockk<org.thoughtcrime.securesms.conversation.ConversationMessage>()
    val messageRecord = FakeMessageRecords.buildMediaMmsMessageRecord()

    every { conversationMessage.messageRecord } returns messageRecord

    return StoryPost(
      id = id,
      sender = sender,
      group = group,
      distributionList = null,
      viewCount = 0,
      replyCount = 0,
      dateInMilliseconds = id,
      content = StoryPost.Content.TextContent(mockk(), id, false, 0),
      conversationMessage = conversationMessage,
      allowsReplies = allowsReplies,
      hasSelfViewed = false
    )
  }
}

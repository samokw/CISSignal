package org.thoughtcrime.securesms.jobs

import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.jobmanager.Job
import org.thoughtcrime.securesms.jobmanager.JsonJobData
import org.thoughtcrime.securesms.jobmanager.impl.NetworkConstraint
import org.thoughtcrime.securesms.mms.OutgoingMessage
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.recipients.RecipientId
import org.thoughtcrime.securesms.sms.MessageSender

/**
 * Sends a text message to the mentioned user's 1:1 chat notifying them of the story mention.
 */
class StoryMentionNotificationJob private constructor(
  parameters: Parameters,
  private val mentionedRecipientId: RecipientId
) : BaseJob(parameters) {

  companion object {
    const val KEY = "StoryMentionNotificationJob"
    private const val KEY_RECIPIENT_ID = "recipient_id"
  }

  constructor(mentionedRecipientId: RecipientId) : this(
    Parameters.Builder()
      .setQueue("StoryMentionNotification")
      .addConstraint(NetworkConstraint.KEY)
      .setMaxAttempts(3)
      .build(),
    mentionedRecipientId
  )

  override fun serialize(): ByteArray? {
    return JsonJobData.Builder()
      .putString(KEY_RECIPIENT_ID, mentionedRecipientId.serialize())
      .serialize()
  }

  override fun getFactoryKey(): String = KEY

  override fun onFailure() = Unit

  override fun onShouldRetry(e: Exception): Boolean = e is MultiDeviceStorySendSyncJob.RetryableException

  override fun onRun() {
    val self = Recipient.self()
    val mentioned = Recipient.resolved(mentionedRecipientId)
    val threadId = SignalDatabase.threads.getOrCreateThreadIdFor(mentioned)
    val body = AppDependencies.application.getString(R.string.story_mention_notification, self.getDisplayName(AppDependencies.application))

    val message = OutgoingMessage.text(
      threadRecipient = mentioned,
      body = body,
      expiresIn = 0L
    )

    MessageSender.send(
      AppDependencies.application,
      message,
      threadId,
      MessageSender.SendType.SIGNAL,
      null,
      null
    )
  }

  class Factory : Job.Factory<StoryMentionNotificationJob> {
    override fun create(parameters: Parameters, serializedData: ByteArray?): StoryMentionNotificationJob {
      val data = JsonJobData.deserialize(serializedData)
      return StoryMentionNotificationJob(
        parameters,
        RecipientId.from(data.getString(KEY_RECIPIENT_ID))
      )
    }
  }
}

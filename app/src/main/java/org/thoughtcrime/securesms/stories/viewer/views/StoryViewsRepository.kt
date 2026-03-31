package org.thoughtcrime.securesms.stories.viewer.views

import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.Schedulers
import org.signal.core.util.logging.Log
import org.thoughtcrime.securesms.database.DatabaseObserver
import org.thoughtcrime.securesms.database.GroupReceiptTable
import org.thoughtcrime.securesms.database.MessageTable
import org.thoughtcrime.securesms.database.MessageTypes
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.database.model.MessageRecord
import org.thoughtcrime.securesms.database.model.MmsMessageRecord
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.keyvalue.SignalStore
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.recipients.RecipientId
import org.whispersystems.signalservice.api.push.DistributionId

class StoryViewsRepository {

  companion object {
    private val TAG = Log.tag(StoryViewsRepository::class.java)
  }

  fun isReadReceiptsEnabled(): Boolean = SignalStore.story.viewedReceiptsEnabled

  fun getStoryRecipient(storyId: Long): Single<Recipient> {
    return Single.fromCallable {
      SignalDatabase.messages.getMessageRecord(storyId).toRecipient
    }.subscribeOn(Schedulers.io())
  }

  fun getViews(storyId: Long): Observable<List<StoryViewItemData>> {
    return Observable.create<List<StoryViewItemData>> { emitter ->
      val record: MessageRecord = SignalDatabase.messages.getMessageRecord(storyId)
      val filterIds: Set<RecipientId> = if (record.toRecipient.isDistributionList) {
        val distributionId: DistributionId = SignalDatabase.distributionLists.getDistributionId(record.toRecipient.requireDistributionListId())!!
        SignalDatabase.storySends.getRecipientsForDistributionId(storyId, distributionId)
      } else {
        emptySet()
      }

      fun refresh() {
        val latestReactionByRecipient: Map<RecipientId, String> = getLatestReactionsByRecipient(storyId)
        val views: List<StoryViewItemData> = SignalDatabase.groupReceipts.getGroupReceiptInfo(storyId).filter {
          it.status == GroupReceiptTable.STATUS_VIEWED
        }.filter {
          filterIds.isEmpty() || it.recipientId in filterIds
        }.map {
          StoryViewItemData(
            recipient = Recipient.resolved(it.recipientId),
            timeViewedInMillis = it.timestamp,
            reactionEmoji = latestReactionByRecipient[it.recipientId]
          )
        }

        emitter.onNext(views)
      }

      val observer = DatabaseObserver.MessageObserver { refresh() }

      AppDependencies.databaseObserver.registerMessageUpdateObserver(observer)
      emitter.setCancellable {
        AppDependencies.databaseObserver.unregisterObserver(observer)
      }

      refresh()
    }.subscribeOn(Schedulers.io())
  }

  private fun getLatestReactionsByRecipient(storyId: Long): Map<RecipientId, String> {
    val reactions = linkedMapOf<RecipientId, Pair<Long, String>>()

    // Group story replies are stored with positive parent IDs; direct replies with negative IDs.
    listOf(storyId, -storyId).forEach { parentId ->
      SignalDatabase.messages.getStoryReplies(parentId).use { cursor ->
        val reader = MessageTable.MmsReader(cursor)
        while (cursor.moveToNext()) {
          val record = reader.getCurrent() as? MmsMessageRecord ?: continue
          if (!MessageTypes.isStoryReaction(record.type) || record.isRemoteDelete) continue

          val recipientId = record.fromRecipient.id
          val emoji = record.body.trim()
          if (emoji.isEmpty()) continue

          val existing = reactions[recipientId]
          if (existing == null || record.dateSent >= existing.first) {
            reactions[recipientId] = record.dateSent to emoji
          }
        }
      }
    }

    return reactions.mapValues { it.value.second }
  }

  fun removeUserFromStory(user: Recipient, story: Recipient): Completable {
    return Completable.fromAction {
      val distributionListRecord = SignalDatabase.distributionLists.getList(story.requireDistributionListId())!!
      if (user.id in distributionListRecord.members) {
        SignalDatabase.distributionLists.excludeFromStory(user.id, distributionListRecord)
      } else {
        Log.w(TAG, "User is no longer in the distribution list.")
      }
    }
  }
}

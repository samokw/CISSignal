package org.thoughtcrime.securesms.database

import android.content.Context
import org.signal.core.util.delete
import org.signal.core.util.insertInto
import org.signal.core.util.logging.Log
import org.signal.core.util.readToList
import org.signal.core.util.requireInt
import org.signal.core.util.requireLong
import org.signal.core.util.select
import org.signal.core.util.withinTransaction
import org.thoughtcrime.securesms.database.model.Mention
import org.thoughtcrime.securesms.recipients.RecipientId

class StoryMentionTable(context: Context, databaseHelper: SignalDatabase) : DatabaseTable(context, databaseHelper) {

  companion object {
    private val TAG = Log.tag(StoryMentionTable::class)

    const val TABLE_NAME = "story_mention"
    const val ID = "_id"
    const val MESSAGE_ID = "message_id"
    const val RECIPIENT_ID = "recipient_id"
    const val RANGE_START = "range_start"
    const val RANGE_LENGTH = "range_length"

    private const val MESSAGE_ID_INDEX = "story_mention_message_id_index"
    private const val RECIPIENT_ID_INDEX = "story_mention_recipient_id_index"

    val CREATE_TABLE = """
      CREATE TABLE $TABLE_NAME (
        $ID INTEGER PRIMARY KEY AUTOINCREMENT,
        $MESSAGE_ID INTEGER NOT NULL REFERENCES ${MessageTable.TABLE_NAME} ($ID) ON DELETE CASCADE,
        $RECIPIENT_ID INTEGER NOT NULL,
        $RANGE_START INTEGER NOT NULL,
        $RANGE_LENGTH INTEGER NOT NULL
      )
    """.trimIndent()

    val CREATE_INDEXES = arrayOf(
      "CREATE INDEX $MESSAGE_ID_INDEX ON $TABLE_NAME ($MESSAGE_ID)",
      "CREATE INDEX $RECIPIENT_ID_INDEX ON $TABLE_NAME ($RECIPIENT_ID)"
    )
  }

  fun insert(messageId: Long, mentions: Collection<Mention>) {
    writableDatabase.withinTransaction { db ->
      for (mention in mentions) {
        db.insertInto(TABLE_NAME)
          .values(
            MESSAGE_ID to messageId,
            RECIPIENT_ID to mention.recipientId.toLong(),
            RANGE_START to mention.start,
            RANGE_LENGTH to mention.length
          )
          .run()
      }
    }
  }

  fun getMentionsForStory(messageId: Long): List<Mention> {
    return readableDatabase
      .select()
      .from("$TABLE_NAME INDEXED BY $MESSAGE_ID_INDEX")
      .where("$MESSAGE_ID = $messageId")
      .run()
      .readToList { cursor ->
        Mention(
          RecipientId.from(cursor.requireLong(RECIPIENT_ID)),
          cursor.requireInt(RANGE_START),
          cursor.requireInt(RANGE_LENGTH)
        )
      }
  }

  fun getStoriesMentioningUser(recipientId: RecipientId): List<Long> {
    return readableDatabase
      .select(MESSAGE_ID)
      .from("$TABLE_NAME INDEXED BY $RECIPIENT_ID_INDEX")
      .where("$RECIPIENT_ID = ?", recipientId.toLong())
      .run()
      .readToList { cursor ->
        cursor.requireLong(MESSAGE_ID)
      }
  }

  fun deleteMentionsForStory(messageId: Long) {
    writableDatabase
      .delete("$TABLE_NAME INDEXED BY $MESSAGE_ID_INDEX")
      .where("$MESSAGE_ID = $messageId")
      .run()
  }
}

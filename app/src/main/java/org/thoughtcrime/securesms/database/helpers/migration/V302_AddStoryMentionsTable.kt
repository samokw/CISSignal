package org.thoughtcrime.securesms.database.helpers.migration

import android.app.Application
import org.thoughtcrime.securesms.database.SQLiteDatabase

/**
 * Adds the story_mention table for tracking users mentioned in story posts.
 */
@Suppress("ClassName")
object V302_AddStoryMentionsTable : SignalDatabaseMigration {
  override fun migrate(context: Application, db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    db.execSQL(
      """
      CREATE TABLE story_mention (
        _id INTEGER PRIMARY KEY AUTOINCREMENT,
        message_id INTEGER NOT NULL REFERENCES message (_id) ON DELETE CASCADE,
        recipient_id INTEGER NOT NULL,
        range_start INTEGER NOT NULL,
        range_length INTEGER NOT NULL
      )
      """
    )
    db.execSQL("CREATE INDEX story_mention_message_id_index ON story_mention (message_id)")
    db.execSQL("CREATE INDEX story_mention_recipient_id_index ON story_mention (recipient_id)")
  }
}

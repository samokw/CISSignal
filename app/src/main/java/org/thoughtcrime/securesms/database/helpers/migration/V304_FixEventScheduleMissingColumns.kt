/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.database.helpers.migration

import android.app.Application
import androidx.sqlite.db.SupportSQLiteDatabase
import org.thoughtcrime.securesms.database.SQLiteDatabase

/**
 * Backfills missing event_schedule columns on databases that reached newer versions with older table shapes.
 */
@Suppress("ClassName")
object V304_FixEventScheduleMissingColumns : SignalDatabaseMigration {
  override fun migrate(context: Application, db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    if (!columnExists(db, "event_schedule", "is_meeting")) {
      db.execSQL("ALTER TABLE event_schedule ADD COLUMN is_meeting INTEGER NOT NULL DEFAULT 0")
    }

    if (!columnExists(db, "event_schedule", "meeting_participants")) {
      db.execSQL("ALTER TABLE event_schedule ADD COLUMN meeting_participants TEXT DEFAULT NULL")
    }

    if (!columnExists(db, "event_schedule", "notifications_enabled")) {
      db.execSQL("ALTER TABLE event_schedule ADD COLUMN notifications_enabled INTEGER NOT NULL DEFAULT 0")
    }

    if (!columnExists(db, "event_schedule", "notification_scheduled_id")) {
      db.execSQL("ALTER TABLE event_schedule ADD COLUMN notification_scheduled_id INTEGER NOT NULL DEFAULT 0")
    }
  }

  private fun columnExists(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
    db.query("PRAGMA table_info($table)", arrayOf()).use { cursor ->
      val nameColumnIndex = cursor.getColumnIndexOrThrow("name")
      while (cursor.moveToNext()) {
        if (cursor.getString(nameColumnIndex) == column) {
          return true
        }
      }
    }

    return false
  }
}

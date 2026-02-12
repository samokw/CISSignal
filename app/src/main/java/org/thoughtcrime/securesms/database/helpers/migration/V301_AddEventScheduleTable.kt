/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.database.helpers.migration

import android.app.Application
import org.thoughtcrime.securesms.database.SQLiteDatabase

/**
 * Adds the event_schedule table for storing scheduled events.
 */
@Suppress("ClassName")
object V301_AddEventScheduleTable : SignalDatabaseMigration {
  override fun migrate(context: Application, db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    db.execSQL(
      """
      CREATE TABLE event_schedule (
        _id INTEGER PRIMARY KEY AUTOINCREMENT,
        title TEXT NOT NULL,
        description TEXT DEFAULT NULL,
        event_date INTEGER NOT NULL,
        event_time INTEGER NOT NULL,
        location TEXT DEFAULT NULL
      )
      """
    )
  }
}

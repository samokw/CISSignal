/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.database.helpers.migration

import android.app.Application
import org.thoughtcrime.securesms.database.SQLiteDatabase

/**
 * Adds notification-related columns to the event_schedule table.
 */
@Suppress("ClassName")
object V303_AddNotificationColumnsToEventSchedule : SignalDatabaseMigration {
  override fun migrate(context: Application, db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    db.execSQL("ALTER TABLE event_schedule ADD COLUMN notifications_enabled INTEGER NOT NULL DEFAULT 0")
    db.execSQL("ALTER TABLE event_schedule ADD COLUMN notification_scheduled_id INTEGER NOT NULL DEFAULT 0")
  }
}

/*
 * Copyright 2024 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.database.helpers.migration

import android.app.Application
import org.thoughtcrime.securesms.database.helpers.migration.SignalDatabaseMigration


import org.thoughtcrime.securesms.database.SQLiteDatabase

/**
 * Adds a transcription column to the message table to support voice message transcriptions.
 */
@Suppress("ClassName")
object V300_AddTranscriptionColumn : SignalDatabaseMigration {

  override fun migrate(context: Application, db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    db.execSQL("ALTER TABLE message ADD COLUMN transcription TEXT DEFAULT NULL")
  }
}
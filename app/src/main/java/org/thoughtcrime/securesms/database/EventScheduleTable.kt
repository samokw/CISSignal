/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.database

import android.content.Context
import androidx.core.content.contentValuesOf
import org.signal.core.util.insertInto
import org.signal.core.util.readToList
import org.signal.core.util.requireInt
import org.signal.core.util.requireLong
import org.signal.core.util.requireString
import org.signal.core.util.select
import org.thoughtcrime.securesms.eventschedule.Event
import org.thoughtcrime.securesms.eventschedule.EventSortOption

class EventScheduleTable(context: Context?, databaseHelper: SignalDatabase?) : DatabaseTable(context, databaseHelper) {

  companion object {
    const val TABLE_NAME = "event_schedule"

    const val ID = "_id"
    const val TITLE = "title"
    const val DESCRIPTION = "description"
    const val EVENT_DATE = "event_date"
    const val EVENT_TIME = "event_time"
    const val LOCATION = "location"
    const val IS_MEETING = "is_meeting"
    const val MEETING_PARTICIPANTS = "meeting_participants"
    const val NOTIFICATIONS_ENABLED = "notifications_enabled"
    const val NOTIFICATION_SCHEDULED_ID = "notification_scheduled_id"

    const val CREATE_TABLE = """
      CREATE TABLE $TABLE_NAME (
        $ID INTEGER PRIMARY KEY AUTOINCREMENT,
        $TITLE TEXT NOT NULL,
        $DESCRIPTION TEXT DEFAULT NULL,
        $EVENT_DATE INTEGER NOT NULL,
        $EVENT_TIME INTEGER NOT NULL,
        $LOCATION TEXT DEFAULT NULL,
        $IS_MEETING INTEGER NOT NULL DEFAULT 0,
        $MEETING_PARTICIPANTS TEXT DEFAULT NULL,
        $NOTIFICATIONS_ENABLED INTEGER DEFAULT 0,
        $NOTIFICATION_SCHEDULED_ID INTEGER DEFAULT 0
      )
    """
  }

  fun getAllEvents(sortOption: EventSortOption = EventSortOption.DATE_EARLIEST): List<Event> {
    val orderClause = when (sortOption) {
      EventSortOption.DATE_EARLIEST -> "$EVENT_DATE ASC, $EVENT_TIME ASC"
      EventSortOption.DATE_LATEST -> "$EVENT_DATE DESC, $EVENT_TIME DESC"
      EventSortOption.TITLE_AZ -> "$TITLE COLLATE NOCASE ASC"
      EventSortOption.TITLE_ZA -> "$TITLE COLLATE NOCASE DESC"
    }

    return readableDatabase
      .select(ID, TITLE, DESCRIPTION, EVENT_DATE, EVENT_TIME, LOCATION, IS_MEETING, MEETING_PARTICIPANTS, NOTIFICATIONS_ENABLED, NOTIFICATION_SCHEDULED_ID)
      .from(TABLE_NAME)
      .orderBy(orderClause)
      .run()
      .readToList { cursor ->
        Event(
          id = cursor.requireLong(ID),
          title = cursor.requireString(TITLE) ?: "",
          date = cursor.requireLong(EVENT_DATE),
          time = cursor.requireLong(EVENT_TIME),
          location = cursor.requireString(LOCATION) ?: "",
          description = cursor.requireString(DESCRIPTION) ?: "",
          isMeeting = cursor.requireInt(IS_MEETING) != 0,
          participantIds = cursor.requireString(MEETING_PARTICIPANTS)
            ?.split(",")?.filter { it.isNotEmpty() } ?: emptyList(),
          notificationsEnabled = cursor.requireInt(NOTIFICATIONS_ENABLED) != 0,
          notificationScheduledId = cursor.requireInt(NOTIFICATION_SCHEDULED_ID)
        )
      }
  }

  fun insertEvent(event: Event): Long {
    return writableDatabase
      .insertInto(TABLE_NAME)
      .values(
        TITLE to event.title,
        DESCRIPTION to event.description,
        EVENT_DATE to event.date,
        EVENT_TIME to event.time,
        LOCATION to event.location,
        IS_MEETING to if (event.isMeeting) 1 else 0,
        MEETING_PARTICIPANTS to event.participantIds.joinToString(",").ifEmpty { null },
        NOTIFICATIONS_ENABLED to if (event.notificationsEnabled) 1 else 0,
        NOTIFICATION_SCHEDULED_ID to event.notificationScheduledId
      )
      .run()
  }

  fun updateEvent(event: Event): Int {
    val values = contentValuesOf(
      TITLE to event.title,
      DESCRIPTION to event.description,
      EVENT_DATE to event.date,
      EVENT_TIME to event.time,
      LOCATION to event.location,
      IS_MEETING to if (event.isMeeting) 1 else 0,
      MEETING_PARTICIPANTS to event.participantIds.joinToString(",").ifEmpty { null },
      NOTIFICATIONS_ENABLED to if (event.notificationsEnabled) 1 else 0,
      NOTIFICATION_SCHEDULED_ID to event.notificationScheduledId
    )
    return writableDatabase.update(TABLE_NAME, values, "$ID = ?", arrayOf(event.id.toString()))
  }

  fun deleteEvent(eventId: Long): Int {
    return writableDatabase.delete(TABLE_NAME, "$ID = ?", arrayOf(eventId.toString()))
  }
}

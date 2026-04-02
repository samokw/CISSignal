package org.thoughtcrime.securesms.eventschedule

import android.content.Context
import androidx.preference.PreferenceManager

/**
 * Optional "events on this day" filter, stored as start-of-day millis in the default timezone.
 */
object EventDateFilter {
  private const val PREF_KEY = "event_filter_date_millis"
  private const val NONE = -1L

  fun getSaved(context: Context): Long? {
    val v = PreferenceManager.getDefaultSharedPreferences(context).getLong(PREF_KEY, NONE)
    return if (v == NONE) null else v
  }

  fun save(context: Context, startOfDayMillis: Long?) {
    PreferenceManager.getDefaultSharedPreferences(context).edit()
      .putLong(PREF_KEY, startOfDayMillis ?: NONE)
      .apply()
  }
}

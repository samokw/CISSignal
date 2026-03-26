package org.thoughtcrime.securesms.eventschedule

import android.content.Context
import androidx.preference.PreferenceManager
 
enum class EventSortOption(val key: String) {
  DATE_EARLIEST("date_earliest"),
  DATE_LATEST("date_latest"),
  TITLE_AZ("title_az"),
  TITLE_ZA("title_za");

  companion object {
    private const val PREF_KEY = "event_sort_option"
    private val DEFAULT = DATE_EARLIEST

    fun fromKey(key: String): EventSortOption {
      return entries.firstOrNull { it.key == key } ?: DEFAULT
    }

    fun getSaved(context: Context): EventSortOption {
      val prefs = PreferenceManager.getDefaultSharedPreferences(context)
      return fromKey(prefs.getString(PREF_KEY, DEFAULT.key) ?: DEFAULT.key)
    }

    fun save(context: Context, option: EventSortOption) {
      PreferenceManager.getDefaultSharedPreferences(context)
        .edit()
        .putString(PREF_KEY, option.key)
        .apply()
    }
  }
}

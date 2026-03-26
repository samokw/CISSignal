package org.thoughtcrime.securesms.eventschedule

import android.app.Application
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, application = Application::class)
class EventSortOptionTest {

  // TEST 1: verify fromKey returns the correct enum value for every known key
  @Test
  fun `fromKey returns correct sort option for each valid key`() {
    assertThat(EventSortOption.fromKey("date_earliest")).isEqualTo(EventSortOption.DATE_EARLIEST)
    assertThat(EventSortOption.fromKey("date_latest")).isEqualTo(EventSortOption.DATE_LATEST)
    assertThat(EventSortOption.fromKey("title_az")).isEqualTo(EventSortOption.TITLE_AZ)
    assertThat(EventSortOption.fromKey("title_za")).isEqualTo(EventSortOption.TITLE_ZA)
  }

  // TEST 2: verify fromKey falls back to the default when the key is unrecognised
  @Test
  fun `fromKey returns default DATE_EARLIEST for unknown key`() {
    assertThat(EventSortOption.fromKey("nonexistent_key")).isEqualTo(EventSortOption.DATE_EARLIEST)
  }

  // TEST 3: verify fromKey falls back to the default for an empty string
  @Test
  fun `fromKey returns default DATE_EARLIEST for empty string`() {
    assertThat(EventSortOption.fromKey("")).isEqualTo(EventSortOption.DATE_EARLIEST)
  }

  // TEST 4: verify saving and loading every sort option through SharedPreferences
  @Test
  fun `save and getSaved round-trip preserves every sort option`() {
    val context = ApplicationProvider.getApplicationContext<Application>()

    for (option in EventSortOption.entries) {
      EventSortOption.save(context, option)
      assertThat(EventSortOption.getSaved(context)).isEqualTo(option)
    }
  }

  // TEST 5: verify the default is returned when SharedPreferences has no saved value
  @Test
  fun `getSaved returns default when no preference has been saved`() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit()

    assertThat(EventSortOption.getSaved(context)).isEqualTo(EventSortOption.DATE_EARLIEST)
  }

  // TEST 6: verify saving a new sort option overwrites the previous one
  @Test
  fun `save overwrites a previously stored sort option`() {
    val context = ApplicationProvider.getApplicationContext<Application>()

    EventSortOption.save(context, EventSortOption.TITLE_AZ)
    assertThat(EventSortOption.getSaved(context)).isEqualTo(EventSortOption.TITLE_AZ)

    EventSortOption.save(context, EventSortOption.DATE_LATEST)
    assertThat(EventSortOption.getSaved(context)).isEqualTo(EventSortOption.DATE_LATEST)
  }

  // TEST 7: verify every enum entry has a distinct key to prevent collisions
  @Test
  fun `each sort option has a unique key`() {
    val keys = EventSortOption.entries.map { it.key }
    assertThat(keys.distinct().size).isEqualTo(keys.size)
  }
}

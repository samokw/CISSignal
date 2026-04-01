package org.thoughtcrime.securesms

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StoryReactionUiSmokeTest {

  /**
   * Extremely simple instrumentation test that just verifies we can
   * obtain the app context and that the package name is as expected.
   *
   * This avoids any Activity or Espresso interaction so it is stable
   * even on flaky emulators.
   */
  @Test
  fun givenInstrumentationVariant_whenGettingContext_thenPackageNameHasInstrumentationSuffix() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    // Instrumentation build type adds \".instrumentation\" to the package name.
    assertEquals("org.thoughtcrime.securesms.instrumentation", context.packageName)
  }
}

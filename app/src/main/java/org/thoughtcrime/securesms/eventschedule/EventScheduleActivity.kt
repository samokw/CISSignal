package org.thoughtcrime.securesms.eventschedule

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import org.thoughtcrime.securesms.R

/**
 * Activity for displaying the list of scheduled events.
 */
class EventScheduleActivity : AppCompatActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_event_schedule)
    
    supportActionBar?.apply {
      setDisplayHomeAsUpEnabled(true)
      title = getString(R.string.EventScheduleActivity_title)
    }
  }

  override fun onSupportNavigateUp(): Boolean {
    finish()
    return true
  }

  companion object {
    fun newIntent(context: Context): Intent {
      return Intent(context, EventScheduleActivity::class.java)
    }
  }
}

package org.thoughtcrime.securesms.eventschedule

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.signal.core.util.logging.Log
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.database.EventScheduleTable
import org.thoughtcrime.securesms.database.SignalDatabase
import java.util.Calendar

/**
 * Activity for displaying the list of scheduled events.
 */
class EventScheduleActivity : AppCompatActivity() {

  private lateinit var recyclerView: RecyclerView
  private lateinit var emptyStateText: TextView
  private lateinit var adapter: EventScheduleAdapter


  //Needs to be rewritten to more pull up new form for adding events
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_event_schedule)

    supportActionBar?.hide()

    recyclerView = findViewById(R.id.events_recycler_view)
    emptyStateText = findViewById(R.id.empty_state_text)
    val addButton: ImageButton = findViewById(R.id.add_event_button)

    adapter = EventScheduleAdapter()
    recyclerView.layoutManager = LinearLayoutManager(this)
    recyclerView.adapter = adapter

    addButton.setOnClickListener {
      lifecycleScope.launch {
        withContext(Dispatchers.IO) {

          val cal = Calendar.getInstance()
          //THis is test code and needs to be taken out for proper functionality
          cal.set(2026, Calendar.FEBRUARY, 11, 18, 0, 0)
          SignalDatabase.eventSchedule.insertEvent(Event(title = "Test ADD", date = cal.timeInMillis, time = cal.timeInMillis, location = "By Phone Call"))
        }
        loadEvents()
      }
    }

    loadEvents()
  }

  private fun loadEvents() {
    lifecycleScope.launch {
      try {
        val events = withContext(Dispatchers.IO) {
          val db = SignalDatabase.eventSchedule
          val existing = db.getAllEvents()
          Log.d(TAG, "Existing events: ${existing.size}")

          db.getAllEvents()
        }

        Log.d(TAG, "Displaying ${events.size} events")
        if (events.isEmpty()) {
          recyclerView.isVisible = false
          emptyStateText.isVisible = true
        } else {
          recyclerView.isVisible = true
          emptyStateText.isVisible = false
          adapter.submitList(events)
        }
      } catch (e: Exception) {
        Log.e(TAG, "Failed to load events", e)
        Toast.makeText(this@EventScheduleActivity, "Failed to load events: ${e.message}", Toast.LENGTH_LONG).show()
        emptyStateText.isVisible = true
        recyclerView.isVisible = false
      }
    }
  }



  override fun onSupportNavigateUp(): Boolean {
    finish()
    return true
  }

  companion object {
    private val TAG = Log.tag(EventScheduleActivity::class)

    fun newIntent(context: Context): Intent {
      return Intent(context, EventScheduleActivity::class.java)
    }
  }
}

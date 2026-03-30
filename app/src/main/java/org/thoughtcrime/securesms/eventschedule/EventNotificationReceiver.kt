package org.thoughtcrime.securesms.eventschedule

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import org.signal.core.util.logging.Log
import org.thoughtcrime.securesms.MainActivity
import org.thoughtcrime.securesms.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class EventNotificationReceiver : BroadcastReceiver() {

  companion object {
    private val TAG = Log.tag(EventNotificationReceiver::class.java)
    private const val CHANNEL_ID = "event_reminders"
    private const val CHANNEL_NAME = "Event Reminders"
  }

  override fun onReceive(context: Context, intent: Intent) {
    val eventId = intent.getLongExtra("EVENT_ID", -1)
    val eventTitle = intent.getStringExtra("EVENT_TITLE") ?: "Event"
    val eventTime = intent.getLongExtra("EVENT_TIME", 0)

    Log.d(TAG, "Received notification trigger for event $eventId: $eventTitle")

    createNotificationChannel(context)
    showNotification(context, eventId.toInt(), eventTitle, eventTime)
  }

  private fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        CHANNEL_ID,
        CHANNEL_NAME,
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "Reminders for upcoming events"
      }

      val notificationManager = context.getSystemService(NotificationManager::class.java)
      notificationManager.createNotificationChannel(channel)
    }
  }

  private fun showNotification(context: Context, notificationId: Int, title: String, eventTime: Long) {
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    val fullEventTime = calendar.timeInMillis + eventTime

    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    val formattedTime = timeFormat.format(Date(fullEventTime))

    // Intent to open Signal when notification is tapped
    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }

    val pendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(title)
      .setContentText("Event starts at $formattedTime")
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    val notificationManager = context.getSystemService(NotificationManager::class.java)
    notificationManager.notify(notificationId, notification)

    Log.d(TAG, "Displayed notification for: $title")
  }
}

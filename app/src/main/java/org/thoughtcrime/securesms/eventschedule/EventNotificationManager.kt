package org.thoughtcrime.securesms.eventschedule

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import org.signal.core.util.logging.Log
import java.util.concurrent.TimeUnit


object EventNotificationManager {

  private val TAG = Log.tag(EventNotificationManager::class.java)


  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun scheduleNotification(context: Context, event: Event): Int {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val notificationId = event.id.toInt()

    // Calculate notification time (1 hour before event)
    val eventTime = event.date + event.time
    val notificationTime = eventTime - TimeUnit.HOURS.toMillis(1)

    // Create intent for notification
    val intent = Intent(context, EventNotificationReceiver::class.java).apply {
      putExtra("EVENT_ID", event.id)
      putExtra("EVENT_TITLE", event.title)
      putExtra("EVENT_TIME", event.time)
    }

    val pendingIntent = PendingIntent.getBroadcast(
      context,
      notificationId,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // Schedule the notification
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      if (alarmManager.canScheduleExactAlarms()) {
        alarmManager.setExact(AlarmManager.RTC_WAKEUP, notificationTime, pendingIntent)
        Log.d(TAG, "Scheduled notification for event ${event.id} at $notificationTime")
      } else {
        Log.w(TAG, "Cannot schedule exact alarms - permission not granted")
      }
    } else {
      alarmManager.setExact(AlarmManager.RTC_WAKEUP, notificationTime, pendingIntent)
      Log.d(TAG, "Scheduled notification for event ${event.id} at $notificationTime")
    }

    return notificationId
  }

  fun cancelNotification(context: Context, notificationId: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent = Intent(context, EventNotificationReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      notificationId,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    alarmManager.cancel(pendingIntent)
    pendingIntent.cancel()
    Log.d(TAG, "Cancelled notification $notificationId")
  }
}
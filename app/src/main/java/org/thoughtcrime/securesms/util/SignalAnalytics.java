package org.thoughtcrime.securesms.util;

import android.app.Activity;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.analytics.FirebaseAnalytics;

import org.signal.core.util.logging.Log;

public final class SignalAnalytics {

  private static final String TAG = Log.tag(SignalAnalytics.class);

  private SignalAnalytics() {}

  public static void logScreenView(@NonNull Activity activity) {
    FirebaseAnalytics analytics = FirebaseAnalytics.getInstance(activity);
    Bundle params = new Bundle();
    params.putString(FirebaseAnalytics.Param.SCREEN_NAME, activity.getClass().getSimpleName());
    params.putString(FirebaseAnalytics.Param.SCREEN_CLASS, activity.getClass().getSimpleName());
    analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, params);
    Log.d(TAG, "screen_view: " + activity.getClass().getSimpleName());
  }

  public static void logEvent(@NonNull Activity activity, @NonNull String event) {
    logEvent(activity, event, null);
  }

  public static void logEvent(@NonNull Activity activity, @NonNull String event, @Nullable Bundle params) {
    FirebaseAnalytics analytics = FirebaseAnalytics.getInstance(activity);
    analytics.logEvent(event, params);
    Log.d(TAG, "event: " + event);
  }

  public static void logEvent(@NonNull android.content.Context context, @NonNull String event) {
    logEvent(context, event, null);
  }

  public static void logEvent(@NonNull android.content.Context context, @NonNull String event, @Nullable Bundle params) {
    FirebaseAnalytics analytics = FirebaseAnalytics.getInstance(context);
    analytics.logEvent(event, params);
    Log.d(TAG, "event: " + event);
  }
}

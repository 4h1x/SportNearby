package com.example.sportnearby;

import android.app.Activity;
import android.content.*;
import java.util.concurrent.*;

final class Account {
  static LocalDb db;
  static SharedPreferences session;
  static final ExecutorService queue = Executors.newSingleThreadExecutor();

  static void init(Context c) {
    db = new LocalDb(c);
    session = c.getSharedPreferences("offline_session", Context.MODE_PRIVATE);
    c.getSharedPreferences("session9", Context.MODE_PRIVATE).edit().clear().apply();
  }

  static String id() {
    return session.getString("uid", "");
  }

  static boolean signedIn() {
    return !id().isEmpty();
  }

  static SharedPreferences prefs(Context c) {
    return c.getSharedPreferences("local_" + id(), Context.MODE_PRIVATE);
  }

  static boolean require(Activity a) {
    if (signedIn()) return true;
    launch(a, MainActivity.class);
    return false;
  }

  static void enter(Activity a) {
    launch(a, prefs(a).contains("user_role") ? AthleteHomeActivity.class : RoleActivity.class);
  }

  static void launch(Activity a, Class<?> next) {
    a.startActivity(
        new Intent(a, next)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    a.finish();
  }

  static void logout(Activity a) {
    BookingAlerts.clear(a);
    StepService.stop(a);
    ProtectedActivity.verified = null;
    session.edit().clear().apply();
    launch(a, MainActivity.class);
  }
}

package com.example.sportnearby;

import android.app.*;
import android.content.*;
import android.os.Build;
import androidx.core.app.NotificationCompat;

public final class BookingAlerts extends BroadcastReceiver {
  static final String KEY = "bookingAlerts";
  private static final String CHANNEL = "training_updates";
  private static final int NOTICE = 140;
  private static final String REMIND = "com.example.sportnearby.REMIND";

  static boolean allowed(Context c) {
    NotificationManager manager = c.getSystemService(NotificationManager.class);
    if (!manager.areNotificationsEnabled()) return false;
    if (Build.VERSION.SDK_INT >= 26) {
      NotificationChannel channel = manager.getNotificationChannel(CHANNEL);
      if (channel != null && channel.getImportance() == NotificationManager.IMPORTANCE_NONE)
        return false;
    }
    return true;
  }

  private static boolean enabled(Context c) {
    return Account.signedIn() && Account.prefs(c).getBoolean(KEY, false) && allowed(c);
  }

  private static PendingIntent alarm(Context c, String id) {
    return PendingIntent.getBroadcast(
        c,
        NOTICE,
        new Intent(c, BookingAlerts.class).setAction(REMIND).putExtra("id", id),
        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  static void clear(Context c) {
    c.getSystemService(AlarmManager.class).cancel(alarm(c, ""));
    NotificationManager manager = c.getSystemService(NotificationManager.class);
    for (android.service.notification.StatusBarNotification n : manager.getActiveNotifications())
      if (n.getId() == NOTICE) manager.cancel(n.getTag(), NOTICE);
  }

  static void schedule(Context c, LocalDb.Bookings b) {
    AlarmManager manager = c.getSystemService(AlarmManager.class);
    manager.cancel(alarm(c, ""));
    if (!enabled(c)) return;
    long now = System.currentTimeMillis();
    for (LocalDb.Bookings entry : b.all("athlete")) {
      long at = entry.start() - WorkWeek.HOUR;
      if (entry.status() == BookingStatus.CONFIRMED && at > now) {
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm(c, entry.id()));
        break;
      }
    }
  }

  static void changed(Context c, LocalDb.Bookings b, String title) {
    schedule(c, b);
    if (enabled(c)) post(c, b, title);
  }

  private static void post(Context c, LocalDb.Bookings b, String title) {
    NotificationManager manager = c.getSystemService(NotificationManager.class);
    if (Build.VERSION.SDK_INT >= 26)
      manager.createNotificationChannel(
          new NotificationChannel(
              CHANNEL, "Заявки и тренировки", NotificationManager.IMPORTANCE_DEFAULT));
    Intent target =
        new Intent(c, AthleteHomeActivity.class)
            .putExtra("openBooking", b.text("id", ""))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    PendingIntent open =
        PendingIntent.getActivity(
            c,
            Integer.parseInt(b.id()),
            target,
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    String message = b.text("date", "") + " МСК · " + b.text("venue", "");
    Notification n =
        new NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.nav_schedule)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setTimeoutAfter(
                Math.max(60000L, Math.min(86400000L, b.start() - System.currentTimeMillis())))
            .build();
    try {
      manager.notify(b.id(), NOTICE, n);
    } catch (SecurityException ignored) {
      /* Permission revoked while posting. */
    }
  }

  @Override
  public void onReceive(Context c, Intent intent) {
    if (!enabled(c)) return;
    LocalDb.Bookings b = new LocalDb.Bookings(Account.db, Account.id());
    if (!REMIND.equals(intent.getAction())) {
      schedule(c, b);
      return;
    }
    boolean found = b.select(intent.getStringExtra("id"));
    schedule(c, b);
    if (!found) return;
    long remaining = b.start() - System.currentTimeMillis();
    if (b.status() == BookingStatus.CONFIRMED && remaining > 0 && remaining <= 3600000L)
      post(c, b, "Скоро тренировка");
  }
}

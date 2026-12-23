package com.example.sportnearby;

import android.app.*;
import android.content.*;
import android.hardware.*;
import android.os.*;
import androidx.core.app.NotificationCompat;

public final class StepService extends Service implements SensorEventListener {
  private static final String CHANNEL = "walking";
  private static final String STOP = "com.example.sportnearby.STOP_WALK";
  private static String owner;
  private SensorManager manager;
  private String uid;
  private SharedPreferences prefs;
  private int previous = -1;
  private String lastDay;

  static boolean running() {
    return Account.signedIn() && Account.id().equals(owner);
  }

  static boolean supported(Context c) {
    android.content.pm.PackageManager pm = c.getPackageManager();
    return pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_SENSOR_STEP_COUNTER)
        || pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_SENSOR_STEP_DETECTOR)
        || sensor(c) != null;
  }

  private static Sensor sensor(Context c) {
    SensorManager m = c.getSystemService(SensorManager.class);
    if (m == null) return null;
    Sensor counter = m.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
    return counter != null ? counter : m.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
  }

  static SharedPreferences.Editor dailyEdit(SharedPreferences prefs, long now) {
    String first = StepTotals.key(now, -6);
    SharedPreferences.Editor edit = prefs.edit();
    for (String key : prefs.getAll().keySet())
      if (key.startsWith("walk.") && key.compareTo(first) < 0) edit.remove(key);
    return edit;
  }

  static void stop(Context c) {
    c.stopService(new Intent(c, StepService.class));
  }

  @Override
  public IBinder onBind(Intent intent) {
    return null;
  }

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) {
    if (intent == null
        || STOP.equals(intent.getAction())
        || !Account.signedIn()
        || !Account.id().equals(intent.getStringExtra("owner"))) {
      stopSelf();
      return START_NOT_STICKY;
    }
    if (running()) return START_NOT_STICKY;
    uid = Account.id();
    prefs = Account.prefs(this);
    manager = getSystemService(SensorManager.class);
    try {
      NotificationManager notifications = getSystemService(NotificationManager.class);
      if (Build.VERSION.SDK_INT >= 26)
        notifications.createNotificationChannel(
            new NotificationChannel(CHANNEL, "Подсчёт шагов", NotificationManager.IMPORTANCE_LOW));
      PendingIntent stop =
          PendingIntent.getService(
              this,
              170,
              new Intent(this, StepService.class).setAction(STOP),
              PendingIntent.FLAG_IMMUTABLE);
      PendingIntent open =
          PendingIntent.getActivity(
              this,
              171,
              new Intent(this, AthleteHomeActivity.class)
                  .putExtra("showTracker", true)
                  .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
              PendingIntent.FLAG_IMMUTABLE);
      Notification note =
          new NotificationCompat.Builder(this, CHANNEL)
              .setSmallIcon(R.drawable.ic_steps)
              .setContentTitle("Идёт подсчёт шагов")
              .setContentText("Открыть дневную активность")
              .setContentIntent(open)
              .setOngoing(true)
              .setOnlyAlertOnce(true)
              .addAction(R.drawable.ic_steps, "Остановить", stop)
              .build();
      startForeground(170, note);
      Sensor hardware = sensor(this);
      if (hardware == null
          || !manager.registerListener(this, hardware, SensorManager.SENSOR_DELAY_NORMAL)) {
        failed();
        return START_NOT_STICKY;
      }
      owner = uid;
      prefs.edit().putString("walkState", "active").apply();
    } catch (RuntimeException e) {
      failed();
    }
    return START_NOT_STICKY;
  }

  private void failed() {
    prefs.edit().putString("walkState", "failed").apply();
    stopSelf();
  }

  @Override
  public void onSensorChanged(SensorEvent event) {
    if (!running() || !uid.equals(Account.id())) {
      stopSelf();
      return;
    }
    boolean detector = event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR;
    int count = (int) event.values[0];
    int delta = detector ? 1 : StepTotals.delta(previous, count);
    previous = count;
    long when =
        System.currentTimeMillis()
            - Math.max(0, SystemClock.elapsedRealtimeNanos() - event.timestamp) / 1000000;
    String key = StepTotals.key(when, 0);
    if (!key.equals(lastDay)) {
      lastDay = key;
      dailyEdit(prefs, when).apply();
    }
    if (delta > 0) prefs.edit().putInt(key, prefs.getInt(key, 0) + delta).apply();
  }

  @Override
  public void onAccuracyChanged(Sensor sensor, int accuracy) {}

  @Override
  public void onDestroy() {
    if (manager != null) manager.unregisterListener(this);
    if (uid != null && uid.equals(owner)) {
      owner = null;
      prefs.edit().putString("walkState", "stopped").apply();
    }
    super.onDestroy();
  }
}

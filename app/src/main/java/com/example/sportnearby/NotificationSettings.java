package com.example.sportnearby;

import android.content.Intent;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.widget.SwitchCompat;

final class NotificationSettings {
  private final AthleteHomeActivity a;
  private SwitchCompat alertSwitch;
  private final ActivityResultLauncher<String> permission;

  NotificationSettings(AthleteHomeActivity activity) {
    a = activity;
    permission =
        a.registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            ok -> {
              if (ok) setAlerts(true);
              else {
                syncAlerts();
                Toast.makeText(
                        a,
                        "Уведомления отключены. Разрешение доступно в настройках Android.",
                        Toast.LENGTH_LONG)
                    .show();
              }
            });
  }

  private void setAlerts(boolean enabled) {
    a.prefs.edit().putBoolean(BookingAlerts.KEY, enabled).apply();
    if (enabled) BookingAlerts.schedule(a, a.bookings);
    else BookingAlerts.clear(a);
    syncAlerts();
  }

  void syncAlerts() {
    if (alertSwitch != null)
      alertSwitch.setChecked(
          a.prefs.getBoolean(BookingAlerts.KEY, false) && BookingAlerts.allowed(a));
  }

  private void alertControl(PageViews target) {
    alertSwitch = DesignPage.switchRow(a, "Уведомления о тренировках");
    target.body.addView(alertSwitch);
    target.label("Изменения статуса и напоминание за час до подтверждённой тренировки.");
    syncAlerts();
    alertSwitch.setOnClickListener(
        v -> {
          if (!alertSwitch.isChecked()) {
            setAlerts(false);
            return;
          }
          if (BookingAlerts.allowed(a)) {
            setAlerts(true);
            return;
          }
          alertSwitch.setChecked(false);
          if (android.os.Build.VERSION.SDK_INT >= 33
              && a.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                  != android.content.pm.PackageManager.PERMISSION_GRANTED
              && (!a.prefs.getBoolean("askedAlerts", false)
                  || a.shouldShowRequestPermissionRationale(
                      android.Manifest.permission.POST_NOTIFICATIONS))) {
            a.prefs.edit().putBoolean("askedAlerts", true).apply();
            permission.launch(android.Manifest.permission.POST_NOTIFICATIONS);
          } else {
            a.prefs.edit().putBoolean(BookingAlerts.KEY, true).apply();
            Intent settings =
                android.os.Build.VERSION.SDK_INT >= 26
                    ? new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, a.getPackageName())
                    : new Intent(
                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:" + a.getPackageName()));
            a.startActivity(settings);
          }
        });
  }

  void detach() {
    alertSwitch = null;
  }

  void draw() {
    a.ui.subpage("Уведомления");
    alertControl(new PageViews(a, a.ui.panel()));
  }
}

package com.example.sportnearby;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import java.text.*;
import java.util.*;

final class TrackerPage {
  private final AthleteHomeActivity a;
  private final ActivityResultLauncher<String> permission;
  private TextView steps, km, kcal, state, control;
  private View[] bars;
  private final Locale ru = new Locale("ru");
  private final NumberFormat number = NumberFormat.getIntegerInstance(ru);
  private final SharedPreferences.OnSharedPreferenceChangeListener listener =
      (prefs, key) -> {
        if (key == null || key.startsWith("walk")) refresh();
      };
  private final Runnable tick =
      new Runnable() {
        public void run() {
          if (steps == null) return;
          refresh();
          steps.postDelayed(this, 30000);
        }
      };

  TrackerPage(AthleteHomeActivity activity) {
    a = activity;
    permission =
        a.registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            ok -> {
              if (ok) start();
              else if (!a.isFinishing())
                new AlertDialog.Builder(a)
                    .setTitle("Доступ к физической активности")
                    .setMessage(
                        "Для автоматического подсчёта разрешите доступ в настройках Android. Ввести"
                            + " шаги вручную можно без разрешения.")
                    .setNegativeButton("Закрыть", null)
                    .setPositiveButton(
                        "Настройки",
                        (d, w) ->
                            a.startActivity(
                                new Intent(
                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.parse("package:" + a.getPackageName()))))
                    .show();
            });
  }

  void detach() {
    if (steps != null) steps.removeCallbacks(tick);
    steps = km = kcal = state = control = null;
    bars = null;
  }

  void resume() {
    if (a.prefs == null) return;
    a.prefs.registerOnSharedPreferenceChangeListener(listener);
    if (steps != null) {
      steps.removeCallbacks(tick);
      tick.run();
    }
  }

  void pause() {
    if (a.prefs != null) a.prefs.unregisterOnSharedPreferenceChangeListener(listener);
    if (steps != null) steps.removeCallbacks(tick);
  }

  private void start() {
    try {
      a.prefs.edit().remove("walkState").apply();
      ContextCompat.startForegroundService(
          a, new Intent(a, StepService.class).putExtra("owner", Account.id()));
    } catch (RuntimeException e) {
      Toast.makeText(a, "Не удалось включить шагомер", Toast.LENGTH_LONG).show();
    }
  }

  private void toggle() {
    if (StepService.running()) {
      StepService.stop(a);
      return;
    }
    if (Build.VERSION.SDK_INT >= 29
        && a.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)
            != PackageManager.PERMISSION_GRANTED)
      permission.launch(Manifest.permission.ACTIVITY_RECOGNITION);
    else start();
  }

  private TextView metric(LinearLayout line, String label) {
    LinearLayout cell = a.column();
    line.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
    TextView value = a.text("", 20, a.ink, true);
    value.setSingleLine(true);
    androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
        value, 12, 20, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    cell.addView(value);
    cell.addView(a.text(label, 13, a.muted, false));
    return value;
  }

  void card() {
    boolean detail = a.screen == Screen.TRACKER;
    LinearLayout box = a.ui.panel(), head = a.row(), metrics = a.row();
    box.addView(head);
    ImageView icon = new ImageView(a);
    icon.setImageResource(R.drawable.ic_steps);
    icon.setColorFilter(a.blue);
    head.addView(icon, a.dp(22), a.dp(22));
    TextView title = a.text("Активность сегодня", 16, a.blue, true);
    title.setPadding(a.dp(8), a.dp(3), 0, a.dp(5));
    head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
    if (!detail) {
      ImageView next = new ImageView(a);
      next.setImageResource(R.drawable.ic_next);
      next.setColorFilter(a.blue);
      head.addView(next, a.dp(20), a.dp(20));
      box.setOnClickListener(v -> a.show(Screen.TRACKER));
    }
    metrics.setPadding(0, a.dp(6), 0, 0);
    box.addView(metrics);
    steps = metric(metrics, "Шаги");
    km = metric(metrics, "Километры");
    kcal = metric(metrics, "Ккал");
    tick.run();
  }

  void draw() {
    a.ui.link("‹ Главная", () -> a.show(Screen.HOME));
    a.ui.heading("Трекер шагов");
    card();
    state = a.text("", 14, a.muted, false);
    state.setPadding(0, a.dp(16), 0, a.dp(4));
    a.ui.body.addView(state);
    if (StepService.supported(a)) {
      control = a.text("", 16, a.sportColor(R.attr.sportOnButton), true);
      control.setGravity(Gravity.CENTER);
      control.setBackground(a.shape(a.button, 14));
      a.ui.body.addView(control, -1, a.dp(50));
      control.setOnClickListener(v -> toggle());
    }
    a.ui.soft("Ввести шаги за сегодня", this::manual);
    a.ui.section("Последние 7 дней");
    LinearLayout chart = a.ui.panel();
    bars = new View[7];
    for (int i = 0; i < 7; i++) {
      LinearLayout line = a.row();
      chart.addView(line);
      line.addView(a.text("", 14, a.muted, false), a.dp(68), -2);
      FrameLayout track = new FrameLayout(a);
      track.setBackground(a.shape(a.sportColor(R.attr.sportSelected), 5));
      line.addView(track, new LinearLayout.LayoutParams(0, a.dp(10), 1));
      bars[i] = new View(a);
      bars[i].setBackground(a.shape(a.button, 5));
      track.addView(bars[i], -1, -1);
      bars[i].setPivotX(0);
      TextView count = a.text("", 14, a.ink, true);
      count.setGravity(Gravity.END);
      line.addView(count, a.dp(76), -2);
    }
    a.ui.gap();
    a.ui.label(
        "Расстояние и расход энергии приблизительные. Для расчёта один шаг принят за 75 см и 0,04"
            + " ккал.");
    refresh();
  }

  private void refresh() {
    if (steps == null) return;
    long now = System.currentTimeMillis();
    int total = a.prefs.getInt(StepTotals.key(now, 0), 0);
    steps.setText(number.format(total));
    km.setText(total == 0 ? "0" : "≈ " + StepTotals.distance(total));
    kcal.setText(total == 0 ? "0" : "≈ " + number.format(StepTotals.energy(total)));
    if (state != null) {
      boolean active = StepService.running();
      if (control != null) control.setText(active ? "Остановить подсчёт" : "Включить шагомер");
      state.setText(
          control == null
              ? "На этом устройстве нет датчика шагов. Можно внести данные вручную."
              : active
                  ? "Шагомер работает в фоне. Новый день начинается в полночь."
                  : a.prefs.getString("walkState", "").equals("failed")
                      ? "Не удалось запустить датчик. Проверьте разрешения."
                      : "Шагомер считает шаги с момента включения, даже если свернуть приложение.");
    }
    if (bars == null) return;
    int[] counts = new int[7];
    int peak = 1;
    for (int i = 0; i < 7; i++) {
      counts[i] = a.prefs.getInt(StepTotals.key(now, i - 6), 0);
      peak = Math.max(peak, counts[i]);
    }
    Calendar day = Calendar.getInstance();
    day.setTimeInMillis(now);
    day.add(Calendar.DATE, -6);
    DateFormat fmt = new SimpleDateFormat("d MMM", ru);
    for (int i = 0; i < 7; i++) {
      LinearLayout line = (LinearLayout) bars[i].getParent().getParent();
      ((TextView) line.getChildAt(0)).setText(i == 6 ? "Сегодня" : fmt.format(day.getTime()));
      ((TextView) line.getChildAt(2)).setText(number.format(counts[i]));
      bars[i].setScaleX(counts[i] / (float) peak);
      day.add(Calendar.DATE, 1);
    }
  }

  private void manual() {
    LinearLayout form = a.column();
    form.setPadding(a.dp(22), a.dp(10), a.dp(22), 0);
    form.addView(
        a.text(
            "Новое значение заменит итог за сегодня. Следующие шаги прибавятся к нему.",
            15,
            a.muted,
            false));
    EditText value = new EditText(a);
    value.setInputType(InputType.TYPE_CLASS_NUMBER);
    value.setHint("Количество шагов");
    String key = StepTotals.key(System.currentTimeMillis(), 0);
    int n = a.prefs.getInt(key, 0);
    if (n > 0) {
      value.setText(String.valueOf(n));
      value.selectAll();
    }
    form.addView(value);
    AlertDialog d =
        new AlertDialog.Builder(a)
            .setTitle("Шаги за сегодня")
            .setView(form)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", null)
            .show();
    d.getButton(-1)
        .setOnClickListener(
            v -> {
              int count;
              try {
                count = Integer.parseInt(value.getText().toString());
              } catch (NumberFormatException e) {
                count = -1;
              }
              if (count < 0 || count > 999999) {
                value.setError("Введите от 0 до 999 999");
                return;
              }
              if (!key.equals(StepTotals.key(System.currentTimeMillis(), 0))) {
                d.dismiss();
                refresh();
                return;
              }
              StepService.dailyEdit(a.prefs, System.currentTimeMillis()).putInt(key, count).apply();
              d.dismiss();
              refresh();
            });
  }
}

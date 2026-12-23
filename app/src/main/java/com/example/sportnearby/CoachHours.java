package com.example.sportnearby;

import static com.example.sportnearby.VenueCatalog.*;

import android.widget.*;
import androidx.appcompat.app.AlertDialog;

final class CoachHours {
  final AthleteHomeActivity a;
  final int coach;

  CoachHours(AthleteHomeActivity a) {
    this.a = a;
    coach = a.workingId();
  }

  void draw() {
    a.ui.subpage("Рабочий график");
    a.ui.label(a.providerName(coach) + " · Москва");
    a.ui.label("Выберите площадку и отметьте время начала занятий. Каждая тренировка длится час.");
    for (Site site : SITES) {
      WorkWeek week = a.bookings.week(site, coach);
      int count = 0;
      for (int mask : week.days) count += Integer.bitCount(mask);
      LinearLayout card = a.ui.panel();
      card.addView(a.text(a.providerName(site.id), 17, a.ink, true));
      card.addView(a.text(site.area + " · " + site.sports, 13, a.muted, false));
      card.addView(
          a.text(
              count == 0 ? "Добавить часы  ›" : "Вариантов в неделю · " + count + "   ›",
              14,
              a.blue,
              true));
      card.setOnClickListener(v -> edit(site, week));
    }
  }

  private void edit(Site site, WorkWeek week) {
    ScrollView scroll = new ScrollView(a);
    LinearLayout box = a.column();
    box.setPadding(a.dp(18), a.dp(8), a.dp(18), 0);
    scroll.addView(box);
    box.addView(
        a.text(
            "Нажмите на день, чтобы выбрать часы. Изменения действуют для новых записей.",
            14,
            a.muted,
            false));
    TextView[] rows = new TextView[7];
    Runnable update =
        () -> {
          for (int j = 0; j < 7; j++) {
            rows[j].setText(
                a.getString(R.string.day_hours, AthleteProfile.days[j], week.summary(j)));
            rows[j].setTextColor(week.days[j] == 0 ? a.muted : a.blue);
            rows[j].setBackground(
                a.shape(week.days[j] == 0 ? a.bg : a.sportColor(R.attr.sportSelected), 12));
          }
        };
    for (int i = 0; i < 7; i++) {
      int day = i;
      TextView t = rows[i] = a.text("", 14, a.blue, true);
      t.setPadding(a.dp(12), a.dp(10), a.dp(10), a.dp(10));
      t.setGravity(16);
      t.setMinHeight(a.dp(48));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.topMargin = a.dp(6);
      box.addView(t, lp);
      t.setOnClickListener(
          v -> {
            boolean[] selected = new boolean[WorkWeek.COUNT];
            String[] labels = new String[selected.length];
            for (int j = 0; j < labels.length; j++) {
              labels[j] = WorkWeek.label(j);
              selected[j] = (week.days[day] & (1 << j)) != 0;
            }
            new AlertDialog.Builder(a)
                .setTitle(AthleteProfile.days[day] + " · Начало по Москве")
                .setMultiChoiceItems(labels, selected, (d, n, b) -> selected[n] = b)
                .setNegativeButton("Отмена", null)
                .setNeutralButton(
                    "Выходной",
                    (d, n) -> {
                      week.days[day] = 0;
                      update.run();
                    })
                .setPositiveButton(
                    "Готово",
                    (d, n) -> {
                      int mask = 0;
                      for (int j = 0; j < selected.length; j++) if (selected[j]) mask |= 1 << j;
                      week.days[day] = mask;
                      update.run();
                    })
                .show();
          });
    }
    update.run();
    TextView copy = a.text("Повторить понедельник на все дни", 14, a.blue, true);
    copy.setGravity(17);
    copy.setMinHeight(a.dp(48));
    box.addView(copy);
    copy.setOnClickListener(
        v -> {
          java.util.Arrays.fill(week.days, week.days[0]);
          update.run();
        });
    TextView clear = a.text("Убрать все часы на площадке", 14, a.blue, true);
    clear.setGravity(17);
    clear.setMinHeight(a.dp(48));
    box.addView(clear);
    clear.setOnClickListener(
        v -> {
          java.util.Arrays.fill(week.days, 0);
          update.run();
        });
    new AlertDialog.Builder(a)
        .setTitle(a.providerName(site.id))
        .setView(scroll)
        .setNegativeButton("Отмена", null)
        .setPositiveButton(
            "Сохранить",
            (d, n) -> {
              a.bookings.saveWeek(site, coach, week);
              a.refreshSelection();
            })
        .show();
  }
}

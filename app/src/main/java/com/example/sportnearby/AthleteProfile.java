package com.example.sportnearby;

import android.content.SharedPreferences;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import java.util.*;

final class AthleteProfile {
  private final AthleteHomeActivity a;
  private final SharedPreferences p;

  AthleteProfile(AthleteHomeActivity activity) {
    a = activity;
    p = a.prefs;
  }

  static final String[] days = {"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};
  static final String[] goals = {
    "Заниматься регулярно",
    "Стать выносливее",
    "Развить силу",
    "Улучшить гибкость",
    "Освоить новый спорт",
    "Подготовиться к старту"
  };
  static final String[] sports = {
    "Фитнес", "Теннис", "Йога", "Бег", "Плавание", "Велоспорт", "Футбол", "Танцы"
  };

  void draw(boolean owner) {
    if (a.screen == Screen.ATHLETE_PROFILE) a.ui.link("‹ К заявке", () -> a.show(Screen.STATUS));
    a.profilePhoto.header(
        5, p.getString("name", "Спортсмен"), "Спортсмен · Москва", R.drawable.fig_anna, owner);
    LinearLayout c = a.ui.panel();
    c.addView(a.editHeading("О себе", owner, 17));
    String bio = p.getString("bio", "");
    c.addView(
        a.text(
            bio.isEmpty() ? (owner ? "Добавить описание" : "Описание пока не добавлено") : bio,
            15,
            a.ink,
            false));
    if (owner) c.setOnClickListener(v -> ProfileFields.edit(a, 5, false));
    if (owner) new PrivateProfile(a).draw();
    new ProfileChoices(a, false).draw(owner);
    new ProfileChoices(a, true).draw(owner);
    LinearLayout week = a.ui.panel();
    week.addView(a.editHeading("Удобное время", owner, 17));
    week.addView(a.text("Московское время", 13, a.muted, false));
    boolean any = false;
    for (int i = 0; i < 7; i++) {
      String when = p.getString("weekday" + i, "");
      if (!when.isEmpty()) {
        week.addView(a.text(days[i] + "     " + when, 15, a.ink, true));
        any = true;
      }
    }
    if (!any) week.addView(a.text("График пока не выбран", 14, a.muted, false));
    if (owner) week.setOnClickListener(v -> week());

    if (!owner) a.reviews.render(5);
  }

  void week() {
    String[] options = {
      "Не выбрано", "Утро · 07–12", "День · 12–17", "Вечер · 17–22", "Любое время"
    };
    Spinner[] picks = new Spinner[7];
    LinearLayout list = a.column();
    list.setPadding(a.dp(20), 0, a.dp(12), 0);
    for (int i = 0; i < 7; i++) {
      LinearLayout r = a.row();
      list.addView(r);
      r.addView(a.text(days[i], 16, a.ink, true), a.dp(42), -2);
      Spinner s = picks[i] = new Spinner(a);
      s.setContentDescription(days[i]);
      s.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, options));
      s.setSelection(Math.max(0, Arrays.asList(options).indexOf(p.getString("weekday" + i, ""))));
      r.addView(s, -1, a.dp(50));
    }
    ScrollView scroll = new ScrollView(a);
    scroll.addView(list);
    new AlertDialog.Builder(a)
        .setTitle("Моя неделя")
        .setView(scroll)
        .setNegativeButton("Назад", null)
        .setPositiveButton(
            "Сохранить",
            (d, w) -> {
              SharedPreferences.Editor e = p.edit();
              for (int i = 0; i < 7; i++) {
                int n = picks[i].getSelectedItemPosition();
                e.putString("weekday" + i, n == 0 ? "" : options[n]);
              }
              e.apply();
              a.refreshSelection();
            })
        .show();
  }
}

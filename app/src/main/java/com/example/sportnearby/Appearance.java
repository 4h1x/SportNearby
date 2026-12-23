package com.example.sportnearby;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

enum Appearance {
  LIGHT("light", "Светлая", 0xffF5F7FB, 0xffFFFFFF, 0xff365BD6, 0xff182239),
  DARK("dark", "Тёмная", 0xff0B0F0D, 0xff171E19, 0xff7DF58B, 0xffF0F5F1),
  ORANGE("orange", "Оранжево-белая", 0xffFFF5EA, 0xffFFFFFF, 0xffD95105, 0xff30231C);
  final String key, title;
  final int background, surface, accent, ink;

  Appearance(String key, String title, int background, int surface, int accent, int ink) {
    this.key = key;
    this.title = title;
    this.background = background;
    this.surface = surface;
    this.accent = accent;
    this.ink = ink;
  }

  static Appearance from(String key, boolean legacyDark) {
    for (Appearance m : values()) if (m.key.equals(key)) return m;
    return legacyDark ? DARK : LIGHT;
  }

  private static SharedPreferences prefs(Context c) {
    return c.getSharedPreferences("SportNearbyPrefs", Context.MODE_PRIVATE);
  }

  static Appearance current(Context c) {
    SharedPreferences p = prefs(c);
    return from(p.getString("appearance", null), p.getBoolean("dark_theme", false));
  }

  int nightMode() {
    return this == DARK ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
  }

  void select(AthleteHomeActivity a) {
    Appearance old = current(a);
    if (old == this || a.isFinishing()) return;
    prefs(a).edit().putString("appearance", key).remove("dark_theme").apply();
    if (old.nightMode() != nightMode()) AppCompatDelegate.setDefaultNightMode(nightMode());
    else a.recreate();
  }
}

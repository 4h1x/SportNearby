package com.example.sportnearby;

import android.graphics.Color;
import android.widget.*;
import java.util.*;

final class SavedProviders {
  private static final String KEY = "savedProviders";
  private final AthleteHomeActivity a;

  SavedProviders(AthleteHomeActivity a) {
    this.a = a;
  }

  Set<String> ids() {
    return a.prefs.getStringSet(KEY, Collections.emptySet());
  }

  boolean has(int id) {
    return ids().contains(Integer.toString(id));
  }

  void heart(LinearLayout row, int id) {
    ImageButton heart = new ImageButton(a);
    heart.setBackground(a.shape(a.sportColor(R.attr.sportSelected), 24));
    heart.setPadding(a.dp(11), a.dp(11), a.dp(11), a.dp(11));
    row.addView(heart, a.dp(46), a.dp(46));
    paint(heart, id);
    heart.setOnClickListener(
        v -> {
          Set<String> copy = new HashSet<>(ids());
          if (!copy.add("" + id)) copy.remove("" + id);
          a.prefs.edit().putStringSet(KEY, copy).apply();
          paint(heart, id);
          heart.setScaleX(.78f);
          heart.setScaleY(.78f);
          heart.animate().scaleX(1).scaleY(1).setDuration(160).start();
          if (a.screen == Screen.SAVED) a.refreshSelection();
        });
  }

  private void paint(ImageButton heart, int id) {
    boolean saved = has(id);
    heart.setImageResource(saved ? R.drawable.heart_on : R.drawable.heart_off);
    heart.setColorFilter(saved ? Color.rgb(220, 57, 95) : a.blue);
    heart.setSelected(saved);
    heart.setContentDescription(
        (saved ? "Убрать из избранного · " : "В избранное · ") + a.providerName(id));
  }
}

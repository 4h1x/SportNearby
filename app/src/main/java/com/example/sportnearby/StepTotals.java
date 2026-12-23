package com.example.sportnearby;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

final class StepTotals {
  static String key(long when, int offset) {
    Calendar c = Calendar.getInstance();
    c.setTimeInMillis(when);
    c.add(Calendar.DATE, offset);
    return "walk." + new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(c.getTime());
  }

  static int delta(int previous, int value) {
    if (previous < 0 || value < previous) return 0;
    return value - previous;
  }

  static String distance(int steps) {
    return String.format(new Locale("ru"), "%.2f", steps * 0.00075);
  }

  static long energy(int steps) {
    return Math.round(steps * 0.04);
  }
}

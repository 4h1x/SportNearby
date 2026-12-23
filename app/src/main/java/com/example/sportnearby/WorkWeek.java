package com.example.sportnearby;

import java.util.*;

final class WorkWeek {
  // Start times in half-hour increments, from 07:00 through 22:00.
  static final int COUNT = 31;
  static final long HOUR = 3600000L;
  static final TimeZone ZONE = TimeZone.getTimeZone("Europe/Moscow");
  final int[] days = new int[7];

  WorkWeek(boolean enabled) {
    if (enabled) Arrays.fill(days, (1 << 6) | (1 << 10) | (1 << 22) | (1 << 25));
  }

  static WorkWeek read(String raw) {
    WorkWeek result = new WorkWeek(false);
    String[] masks = raw.split(",");
    if (masks.length == 7) for (int i = 0; i < 7; i++) result.days[i] = Integer.parseInt(masks[i]);
    return result;
  }

  String encode() {
    StringBuilder s = new StringBuilder();
    for (int n : days) {
      if (s.length() > 0) s.append(',');
      s.append(n);
    }
    return s.toString();
  }

  boolean open() {
    for (int mask : days) if (mask != 0) return true;
    return false;
  }

  static int day(Calendar c) {
    return (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;
  }

  static Calendar date(long time) {
    Calendar c = Calendar.getInstance(ZONE);
    c.setTimeInMillis(time);
    return c;
  }

  static long midnight(long time) {
    Calendar c = date(time);
    c.set(Calendar.HOUR_OF_DAY, 0);
    c.set(Calendar.MINUTE, 0);
    c.set(Calendar.SECOND, 0);
    c.set(Calendar.MILLISECOND, 0);
    return c.getTimeInMillis();
  }

  static long start(long day, int index) {
    return midnight(day) + (14 + index) * HOUR / 2;
  }

  static String label(int i) {
    return String.format(Locale.ROOT, "%02d:%02d", 7 + i / 2, (i % 2) * 30);
  }

  boolean allows(long time) {
    Calendar c = date(time);
    int i = (c.get(Calendar.HOUR_OF_DAY) - 7) * 2 + c.get(Calendar.MINUTE) / 30;
    return i >= 0 && i < COUNT && time == start(time, i) && (days[day(c)] & (1 << i)) != 0;
  }

  static boolean overlap(long a, long b) {
    return a < b + HOUR && b < a + HOUR;
  }

  String summary(int i) {
    StringBuilder s = new StringBuilder();
    for (int j = 0; j < COUNT; j++)
      if ((days[i] & (1 << j)) != 0) {
        if (s.length() > 0) s.append("  ·  ");
        s.append(label(j));
      }
    return s.length() == 0 ? "Выходной" : s.toString();
  }
}

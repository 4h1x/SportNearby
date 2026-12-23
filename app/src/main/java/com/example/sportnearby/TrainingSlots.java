package com.example.sportnearby;

import java.util.Calendar;
import java.util.TimeZone;

final class TrainingSlots {
  private static final int[] MINUTES = {600, 720, 1080, 1170};
  static final int COUNT = MINUTES.length;
  private final Calendar now = Calendar.getInstance(TimeZone.getTimeZone("Europe/Moscow"));

  TrainingSlots(long millis) {
    now.setTimeInMillis(millis);
  }

  Calendar at(int day, int time) {
    Calendar c = (Calendar) now.clone();
    c.add(Calendar.DATE, day);
    c.set(Calendar.HOUR_OF_DAY, MINUTES[time] / 60);
    c.set(Calendar.MINUTE, MINUTES[time] % 60);
    c.set(Calendar.SECOND, 0);
    c.set(Calendar.MILLISECOND, 0);
    return c;
  }

  int firstTime(int day) {
    for (int i = 0; i < COUNT; i++) if (at(day, i).after(now)) return i;
    return COUNT;
  }

  int firstDay() {
    return firstTime(0) == COUNT ? 1 : 0;
  }
}

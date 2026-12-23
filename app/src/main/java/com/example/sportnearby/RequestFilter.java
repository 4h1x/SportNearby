package com.example.sportnearby;

import java.util.Calendar;
import java.util.TimeZone;

final class RequestFilter {
  static final String[] DAYS = {
    "Все даты", "Сегодня", "Завтра", "Ближайшие 7 дней", "Прошедшие дни"
  };
  static final String[] HOURS = {
    "Любое время", "Утро · до 12:00", "День · 12:00–18:00", "Вечер · с 18:00"
  };
  static final String[] STATES = new String[BookingStatus.values().length + 2];

  static {
    STATES[0] = "Все статусы";
    STATES[1] = "Нужен мой ответ";
    for (BookingStatus s : BookingStatus.values()) STATES[s.ordinal() + 2] = s.title;
  }

  int day, hour, status;

  boolean applied() {
    return day != 0 || hour != 0 || status != 0;
  }

  boolean matches(long start, BookingStatus state, boolean pending, long now) {
    if (status == 1 && !pending || status >= 2 && status != state.ordinal() + 2) return false;
    Calendar c = Calendar.getInstance(TimeZone.getTimeZone("Europe/Moscow"));
    c.setTimeInMillis(start);
    int h = c.get(Calendar.HOUR_OF_DAY);
    if (hour != 0 && hour != (h < 12 ? 1 : h < 18 ? 2 : 3)) return false;
    if (day == 0) return true;
    c.setTimeInMillis(now);
    c.set(Calendar.HOUR_OF_DAY, 0);
    c.set(Calendar.MINUTE, 0);
    c.set(Calendar.SECOND, 0);
    c.set(Calendar.MILLISECOND, 0);
    if (day == 4) return start < c.getTimeInMillis();
    if (day == 2) c.add(Calendar.DATE, 1);
    if (start < c.getTimeInMillis()) return false;
    c.add(Calendar.DATE, day == 3 ? 7 : 1);
    return start < c.getTimeInMillis();
  }
}

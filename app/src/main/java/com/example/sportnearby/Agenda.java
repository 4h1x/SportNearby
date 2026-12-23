package com.example.sportnearby;

import static com.example.sportnearby.WorkWeek.*;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Agenda {
  private final AthleteHomeActivity a;
  private static final long DAY = 24 * HOUR;
  long month = midnight(System.currentTimeMillis()), filterDate, chosenDate, chosenStart;
  String moving = "";

  Agenda(AthleteHomeActivity a) {
    this.a = a;
  }

  void save(Bundle b) {
    b.putLong("month", month);
    b.putLong("filterDate", filterDate);
    b.putLong("chosenDate", chosenDate);
    b.putLong("chosenStart", chosenStart);
    b.putString("moving", moving);
  }

  void restore(Bundle b) {
    month = b.getLong("month", month);
    filterDate = b.getLong("filterDate");
    chosenDate = b.getLong("chosenDate");
    chosenStart = b.getLong("chosenStart");
    moving = b.getString("moving", "");
  }

  static String format(long time, String pattern) {
    java.text.SimpleDateFormat f = new java.text.SimpleDateFormat(pattern, new Locale("ru"));
    f.setTimeZone(ZONE);
    return f.format(new Date(time));
  }

  private TextView cell(String text, int size, int color) {
    TextView t = a.text(text, size, color, true);
    t.setGravity(Gravity.CENTER);
    t.setPadding(0, 0, 0, 0);
    return t;
  }

  private void add(LinearLayout row, View v, int h) {
    row.addView(v, new LinearLayout.LayoutParams(0, a.dp(h), 1));
  }

  void calendar(PageViews target, List<LocalDb.Bookings> entries) {
    Calendar first = date(month);
    first.set(Calendar.DAY_OF_MONTH, 1);
    Map<Long, Set<Integer>> marks = new HashMap<>();
    for (LocalDb.Bookings b : entries) {
      long day = midnight(b.start());
      marks.computeIfAbsent(day, k -> new LinkedHashSet<>()).add(b.status().tone);
    }
    LinearLayout box = target.panel(), head = a.row();
    box.addView(head);
    TextView left = cell("‹", 26, a.blue), right = cell("›", 26, a.blue);
    left.setContentDescription("Предыдущий месяц");
    right.setContentDescription("Следующий месяц");
    left.setOnClickListener(v -> shift(-1));
    right.setOnClickListener(v -> shift(1));
    head.addView(left, a.dp(46), a.dp(44));
    String title = format(first.getTimeInMillis(), "LLLL yyyy");
    TextView name = cell(Character.toUpperCase(title.charAt(0)) + title.substring(1), 17, a.ink);
    name.setContentDescription(title + ", вернуться к текущему месяцу");
    name.setOnClickListener(
        v -> {
          month = midnight(System.currentTimeMillis());
          filterDate = 0;
          a.show(Screen.SCHEDULE);
        });
    add(head, name, 44);
    head.addView(right, a.dp(46), a.dp(44));
    LinearLayout week = a.row();
    box.addView(week);
    for (String nameOfDay : AthleteProfile.days) add(week, cell(nameOfDay, 12, a.muted), 28);
    int offset = day(first), count = first.getActualMaximum(Calendar.DAY_OF_MONTH);
    long today = midnight(System.currentTimeMillis());
    for (int i = 0; i < ((offset + count + 6) / 7) * 7; i++) {
      if (i % 7 == 0) {
        week = a.row();
        box.addView(week);
      }
      int number = i - offset + 1;
      if (number < 1 || number > count) {
        add(week, new View(a), 44);
        continue;
      }
      long time = first.getTimeInMillis() + (number - 1) * DAY;
      boolean selected = filterDate == time;
      LinearLayout dayBox = a.column();
      dayBox.setGravity(17);
      add(week, dayBox, 44);
      if (selected || time == today)
        dayBox.setBackground(a.shape(selected ? a.button : a.sportColor(R.attr.sportSelected), 12));
      dayBox.setSelected(selected);
      dayBox.setContentDescription(format(time, "d MMMM yyyy"));
      dayBox.addView(
          cell(
              "" + number,
              14,
              selected ? a.sportColor(R.attr.sportOnButton) : time == today ? a.blue : a.ink),
          -1,
          a.dp(25));
      LinearLayout dots = a.row();
      dots.setGravity(17);
      dayBox.addView(dots, -1, a.dp(8));
      Set<Integer> tones = marks.get(time);
      if (tones != null)
        for (int tone : tones) {
          View dot = new View(a);
          dot.setBackground(
              a.shape(selected ? a.sportColor(R.attr.sportOnButton) : a.tone(tone, false), 6));
          LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(a.dp(5), a.dp(5));
          lp.setMargins(a.dp(1), 0, a.dp(1), 0);
          dots.addView(dot, lp);
        }
      dayBox.setOnClickListener(v -> a.schedule.selectDate(selected ? 0 : time));
    }
    LinearLayout legend = a.row();
    box.addView(legend);
    String[] labels = {"Ждём", "1 из 2", "Готово", "Отказ", "Архив"};
    for (int i = 0; i < 5; i++) add(legend, cell("● " + labels[i], 10, a.tone(i, false)), 26);
    if (filterDate != 0)
      target.link(
          format(filterDate, "d MMMM") + "  ·  Сбросить дату",
          () -> {
            filterDate = 0;
            a.show(Screen.SCHEDULE);
          });
  }

  private void shift(int n) {
    Calendar c = date(month);
    c.set(Calendar.DAY_OF_MONTH, 1);
    c.add(Calendar.MONTH, n);
    month = c.getTimeInMillis();
    filterDate = 0;
    a.show(Screen.SCHEDULE);
  }

  private void selectDay(long day) {
    chosenDate = midnight(day);
    chosenStart = 0;
    a.refreshSelection();
  }

  private boolean blocked(List<LocalDb.Bookings> busy, long start) {
    for (LocalDb.Bookings item : busy)
      if (overlap(item.start(), start) && (!moving.equals(item.id()) || item.start() == start))
        return true;
    return false;
  }

  Calendar choose(PageViews target, VenueCatalog.Site site, int coach) {
    long now = System.currentTimeMillis(), today = midnight(now);
    WorkWeek work = a.bookings.week(site, coach);
    List<LocalDb.Bookings> busy = a.bookings.all("athlete");
    busy.removeIf(b -> !b.status().active());
    if (chosenDate < today) {
      chosenDate = today;
      long next = nextOpen(work, busy, today, now);
      if (next != 0) chosenDate = next;
    }
    target.section("Дата и время · Москва");
    LinearLayout row = a.row();
    target.body.addView(row);
    TextView prev = cell("‹", 26, a.blue), next = cell("›", 26, a.blue);
    prev.setContentDescription("Предыдущий день");
    next.setContentDescription("Следующий день");
    prev.setEnabled(chosenDate > today);
    if (!prev.isEnabled()) prev.setAlpha(.35f);
    prev.setOnClickListener(v -> selectDay(chosenDate - DAY));
    next.setOnClickListener(v -> selectDay(chosenDate + DAY));
    row.addView(prev, a.dp(46), a.dp(50));
    TextView date = cell(format(chosenDate, "EEE, d MMM yyyy") + "  ▾", 15, a.ink);
    date.setBackground(a.shape(a.surface, 14));
    date.setContentDescription("Выбрать дату");
    date.setOnClickListener(
        v -> {
          Calendar c = date(chosenDate);
          DatePickerDialog d =
              new DatePickerDialog(
                  a,
                  (picker, y, m, n) -> {
                    Calendar day = date(today);
                    day.set(y, m, n);
                    selectDay(day.getTimeInMillis());
                  },
                  c.get(Calendar.YEAR),
                  c.get(Calendar.MONTH),
                  c.get(Calendar.DAY_OF_MONTH));
          Calendar min = Calendar.getInstance();
          Calendar moscow = date(today);
          min.clear();
          min.set(
              moscow.get(Calendar.YEAR),
              moscow.get(Calendar.MONTH),
              moscow.get(Calendar.DAY_OF_MONTH));
          d.getDatePicker().setMinDate(min.getTimeInMillis());
          d.show();
        });
    add(row, date, 46);
    row.addView(next, a.dp(46), a.dp(50));
    int mask = work.days[day(date(chosenDate))];
    List<Integer> times = new ArrayList<>();
    long initial = 0;
    boolean available = false, hasBusy = false;
    for (int i = 0; i < COUNT; i++) {
      long time = start(chosenDate, i);
      if ((mask & (1 << i)) == 0 || time <= now) continue;
      times.add(i);
      if (blocked(busy, time)) {
        hasBusy = true;
        continue;
      }
      if (initial == 0) initial = time;
      if (time == chosenStart) available = true;
    }
    if (!available) chosenStart = initial;
    for (int n = 0; n < times.size(); n += 4) {
      LinearLayout line = a.row();
      line.setPadding(0, a.dp(8), 0, 0);
      target.body.addView(line);
      for (int j = n; j < n + 4; j++) {
        if (j >= times.size()) {
          add(line, new View(a), 46);
          continue;
        }
        int index = times.get(j);
        long moment = start(chosenDate, index);
        boolean off = blocked(busy, moment), on = chosenStart == moment;
        TextView t =
            cell(label(index), 14, on ? a.sportColor(R.attr.sportOnButton) : off ? a.muted : a.ink);
        t.setBackground(a.shape(on ? a.button : a.surface, 13));
        t.setSelected(on);
        if (off) {
          t.setEnabled(false);
          t.setAlpha(.65f);
          t.setPaintFlags(t.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
          t.setContentDescription(label(index) + ", занято");
        } else
          t.setOnClickListener(
              v -> {
                chosenStart = moment;
                a.refreshSelection();
              });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, a.dp(46), 1);
        if (j != n) lp.leftMargin = a.dp(6);
        line.addView(t, lp);
      }
    }
    if (hasBusy) target.label("Зачёркнутое время уже занято.");
    if (chosenStart == 0) {
      target.label(
          mask == 0
              ? "В этот день тренер здесь не работает."
              : "Свободного времени на этот день нет.");
      long more = nextOpen(work, busy, chosenDate + DAY, now);
      if (more != 0)
        target.soft("Ближайшая дата · " + format(more, "d MMMM"), () -> selectDay(more));
      return null;
    }
    return date(chosenStart);
  }

  private long nextOpen(WorkWeek week, List<LocalDb.Bookings> busy, long from, long now) {
    if (!week.open()) return 0;
    for (int i = 0; i < 14 + busy.size() * 7; i++) {
      long when = from + i * DAY;
      int mask = week.days[day(date(when))];
      for (int j = 0; j < COUNT; j++)
        if ((mask & (1 << j)) != 0) {
          long time = when + (14 + j) * HOUR / 2;
          if (time > now && !blocked(busy, time)) return when;
        }
    }
    return 0;
  }
}

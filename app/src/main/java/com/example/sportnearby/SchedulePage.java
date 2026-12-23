package com.example.sportnearby;

import android.view.View;
import android.widget.TextView;
import java.util.List;

final class SchedulePage {
  private final AthleteHomeActivity a;
  boolean history;

  SchedulePage(AthleteHomeActivity activity) {
    a = activity;
  }

  void resetHistory() {
    history = false;
    a.agenda.filterDate = 0;
  }

  void selectDate(long when) {
    a.agenda.filterDate = when;
    if (when != 0) {
      boolean active = false, archived = false;
      for (LocalDb.Bookings b : a.bookings.all(a.role))
        if (WorkWeek.midnight(b.start()) == when) {
          if (b.status().active()) active = true;
          else archived = true;
        }
      history = archived && !active;
    }
    a.show(Screen.SCHEDULE);
  }

  void draw() {
    View page = a.ui.addLayout(R.layout.page_schedule);
    TextView title = page.findViewById(R.id.pageTitle);
    title.setText(a.athlete() ? R.string.my_trainings : R.string.schedule);
    List<LocalDb.Bookings> entries = a.bookings.all(a.role);
    a.agenda.calendar(new PageViews(a, page.findViewById(R.id.calendar)), entries);
    tab(page.findViewById(R.id.upcoming), false);
    tab(page.findViewById(R.id.history), true);
    if (history) java.util.Collections.reverse(entries);
    int count = 0;
    for (LocalDb.Bookings item : entries) {
      if (history == item.status().active()) continue;
      if (a.agenda.filterDate != 0 && WorkWeek.midnight(item.start()) != a.agenda.filterDate)
        continue;
      new BookingDetails(a, item).summary();
      count++;
    }
    if (count == 0)
      a.ui.emptyCard(
          a.agenda.filterDate != 0
              ? "На эту дату записей нет"
              : history ? "История пуста" : "Пока нет тренировок",
          history
              ? "Здесь появятся прошедшие и отменённые занятия."
              : a.athlete()
                  ? "Выберите площадку и удобное время."
                  : "Новые заявки появятся после записи спортсмена.");
    if (a.athlete()) {
      a.ui.action(
          "Запланировать тренировку",
          () -> {
            a.agenda.chosenDate = Math.max(0, a.agenda.filterDate);
            a.agenda.chosenStart = 0;
            a.show(Screen.MAP);
          });
    } else if (a.role.equals("trainer")) a.ui.soft("Рабочий график", () -> a.show(Screen.HOURS));
  }

  private void tab(TextView tab, boolean archived) {
    boolean selected = history == archived;
    tab.setSelected(selected);
    tab.setTextColor(selected ? a.sportColor(R.attr.sportOnButton) : a.ink);
    tab.setBackground(a.shape(selected ? a.button : a.surface, 13));
    tab.setOnClickListener(
        v -> {
          history = archived;
          a.show(Screen.SCHEDULE);
        });
  }
}

package com.example.sportnearby;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

final class ProviderDashboard {
  private final AthleteHomeActivity a;
  private RequestFilter filters = new RequestFilter();

  ProviderDashboard(AthleteHomeActivity activity) {
    a = activity;
  }

  private void stats(String[] values, String[] captions) {
    LinearLayout r = a.row();
    for (int i = 0; i < values.length; i++) {
      LinearLayout c = a.column();
      c.setPadding(a.dp(12), a.dp(12), a.dp(8), a.dp(12));
      c.setBackground(a.shape(a.surface, 16));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
      if (i > 0) lp.leftMargin = a.dp(8);
      r.addView(c, lp);
      c.addView(a.text(values[i], 19, a.blue, true));
      c.addView(a.text(captions[i], 10, a.muted, false));
    }
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.topMargin = a.dp(14);
    a.ui.body.addView(r, lp);
  }

  private void picker(
      LinearLayout row, String title, String[] choices, int selected, IntConsumer assign) {
    TextView t =
        a.text(
            choices[selected] + "  ▾",
            14,
            selected == 0 ? a.ink : a.sportColor(R.attr.sportOnButton),
            true);
    t.setBackground(a.shape(selected == 0 ? a.surface : a.button, 14));
    t.setGravity(Gravity.CENTER);
    t.setMinimumHeight(a.dp(48));
    t.setContentDescription(title + ", " + choices[selected]);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
    if (row.getChildCount() > 0) lp.leftMargin = a.dp(8);
    row.addView(t, lp);
    t.setOnClickListener(
        v ->
            new AlertDialog.Builder(a)
                .setTitle(title)
                .setSingleChoiceItems(
                    choices,
                    selected,
                    (d, i) -> {
                      assign.accept(i);
                      d.dismiss();
                      a.show(Screen.REQUESTS);
                    })
                .setNegativeButton("Закрыть", null)
                .show());
  }

  void requests() {
    boolean trainerRole = a.role.equals("trainer");
    View page = a.ui.addLayout(R.layout.page_requests);
    TextView title = page.findViewById(R.id.pageTitle);
    title.setText(trainerRole ? R.string.training_requests : R.string.venue_requests);
    LinearLayout when = page.findViewById(R.id.requestTime);
    picker(when, "Дата занятия", RequestFilter.DAYS, filters.day, i -> filters.day = i);
    picker(when, "Время занятия", RequestFilter.HOURS, filters.hour, i -> filters.hour = i);
    LinearLayout states = page.findViewById(R.id.requestState);
    picker(states, "Статус заявки", RequestFilter.STATES, filters.status, i -> filters.status = i);
    if (filters.applied())
      a.ui.link(
          "Сбросить фильтры",
          () -> {
            filters = new RequestFilter();
            a.show(Screen.REQUESTS);
          });
    long now = System.currentTimeMillis();
    List<LocalDb.Bookings> matches = new ArrayList<>();
    for (LocalDb.Bookings item : a.bookings.all(a.role)) {
      if (filters.matches(item.start(), item.status(), item.pending(a.role), now))
        matches.add(item);
    }
    if (matches.isEmpty()) {
      a.ui.emptyCard(
          filters.applied() ? "Совпадений нет" : "Заявок пока нет",
          filters.applied()
              ? "Измените дату, время или статус."
              : "Здесь появятся заявки спортсменов.");
      return;
    }
    a.ui.section("Найдено " + matches.size());
    matches.sort(
        java.util.Comparator.comparingInt(
            b -> b.pending(a.role) ? 0 : b.status().active() ? 1 : 2));
    for (LocalDb.Bookings item : matches) new BookingDetails(a, item).summary();
  }

  void draw() {
    boolean t = a.role.equals("trainer");
    a.ui.header(
        t ? "Кабинет тренера" : "Кабинет площадки",
        a.providerName(a.workingId()),
        ProviderProfile.photo(a.workingId()));
    int waiting = 0, confirmed = 0, past = 0;
    LocalDb.Bookings first = null;
    for (LocalDb.Bookings item : a.bookings.all(a.role)) {
      if (!item.status().active()) {
        past++;
        continue;
      }
      if (item.pending(a.role)) waiting++;
      if (item.status() == BookingStatus.CONFIRMED) confirmed++;
      if (first == null || !first.pending(a.role) && item.pending(a.role)) first = item;
    }
    stats(
        new String[] {"" + waiting, "" + confirmed, "" + past},
        new String[] {"На ответ", "Подтверждено", "В истории"});
    if (first != null) {
      a.ui.section(first.pending(a.role) ? "Нужен ваш ответ" : "Ближайшее занятие");
      new BookingDetails(a, first).summary();
    } else a.ui.emptyCard("Новых заявок нет", "Здесь появятся записи спортсменов.");
    a.ui.action(t ? "Все заявки" : "Все бронирования", () -> a.show(Screen.REQUESTS));
    if (t) a.ui.soft("Рабочий график", () -> a.show(Screen.HOURS));
    a.ui.soft(
        "Открыть расписание",
        () -> {
          a.schedule.resetHistory();
          a.show(Screen.SCHEDULE);
        });
    a.ui.link("Сменить роль", a::changeRole);
  }

  void save(Bundle out) {
    out.putInt("requestDay", filters.day);
    out.putInt("requestHour", filters.hour);
    out.putInt("requestStatus", filters.status);
  }

  void restore(Bundle state) {
    filters.day = state.getInt("requestDay");
    filters.hour = state.getInt("requestHour");
    filters.status = state.getInt("requestStatus");
  }
}

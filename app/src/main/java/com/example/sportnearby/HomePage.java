package com.example.sportnearby;

import static com.example.sportnearby.VenueCatalog.*;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

final class HomePage {
  private final AthleteHomeActivity a;

  HomePage(AthleteHomeActivity activity) {
    a = activity;
  }

  void draw() {
    View top = a.ui.addLayout(R.layout.page_home);
    String name = a.prefs.getString("name", "Спортсмен").trim();
    TextView title = top.findViewById(R.id.greeting);
    title.setText(a.getString(R.string.greeting, name.split(" ")[0]));
    a.avatar(top.findViewById(R.id.homeHeader), R.drawable.fig_anna, 52);
    top.findViewById(R.id.homeSearch).setOnClickListener(v -> a.show(Screen.SEARCH));
    a.tracker.card();
    LocalDb.Bookings soon = null;
    for (LocalDb.Bookings item : a.bookings.all(a.role))
      if (item.status().active()) {
        soon = item;
        break;
      }
    if (soon != null) {
      a.ui.section("Ближайшая тренировка");
      new BookingDetails(a, soon).summary();
    } else {
      LinearLayout banner = a.row();
      banner.setPadding(a.dp(16), a.dp(12), a.dp(12), a.dp(12));
      banner.setBackground(a.shape(a.button, 20));
      LinearLayout c = a.column();
      banner.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
      int on = a.sportColor(R.attr.sportOnButton);
      c.addView(a.text("Твой первый шаг", 19, on, true));
      c.addView(a.text("Найди тренера рядом\nи начни уже сегодня", 13, on, false));
      c.addView(a.text("Выбрать тренировку →", 12, on, true));
      a.avatar(banner, R.drawable.fig_banner, 100);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.topMargin = a.dp(16);
      a.ui.body.addView(banner, lp);
      banner.setOnClickListener(v -> a.show(Screen.SEARCH));
    }
    a.ui.section("Выбери свой спорт");
    String[] names = {"Фитнес", "Теннис", "Йога", "Бег"};
    a.ui.options(
        names,
        -1,
        i -> {
          if (i == 1) {
            a.selection.kind = Kind.COURT;
            a.selection.area = ALL;
            a.selection.siteQuery = "";
            a.map.reset();
            a.show(Screen.VENUES);
          } else {
            a.catalog.filter = names[i];
            a.show(Screen.SEARCH);
          }
        });
    a.ui.section("Тренеры рядом");
    a.catalog.trainerCard(a.ui, 0);
    a.ui.soft("Все тренеры →", () -> a.show(Screen.SEARCH));
    a.ui.section("Места для спорта");
    a.catalog.venueCard(a.ui, get(3));
    a.ui.soft("Все площадки →", () -> a.show(Screen.VENUES));
  }
}

package com.example.sportnearby;

import static com.example.sportnearby.VenueCatalog.*;

import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;
import java.util.Locale;

final class CatalogPage {
  private final AthleteHomeActivity a;
  String filter = "Все";

  CatalogPage(AthleteHomeActivity activity) {
    a = activity;
  }

  private void resultCard(PageViews target, int id, String detail, String price, Runnable open) {
    LinearLayout c = target.panel(), r = a.row(), info = a.column();
    a.avatar(r, ProviderProfile.photo(id), 60);
    info.setPadding(a.dp(12), 0, a.dp(6), 0);
    r.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
    info.addView(a.text(a.providerName(id), 16, a.ink, true));
    info.addView(a.text(detail, 13, a.muted, false));
    Reviews.Rating score = new Reviews.Rating(id, a.reviews.stars(id));
    TextView rating = a.text("★ " + score.average, 16, a.blue, true);
    rating.setBackground(a.shape(a.sportColor(R.attr.sportSelected), 12));
    rating.setPadding(a.dp(9), a.dp(7), a.dp(9), a.dp(7));
    rating.setContentDescription("Рейтинг " + score.average);
    LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(-2, -2);
    right.gravity = Gravity.TOP;
    r.addView(rating, right);
    c.addView(r);
    LinearLayout foot = a.row();
    foot.setPadding(0, a.dp(6), 0, 0);
    foot.addView(a.text(price, 15, a.ink, true), new LinearLayout.LayoutParams(0, -2, 1));
    TextView count = a.text(score.count + "  ›", 13, a.blue, true);
    count.setGravity(Gravity.CENTER);
    count.setMinimumHeight(a.dp(38));
    View.OnClickListener read =
        v -> {
          open.run();
          a.scrollReviews();
        };
    count.setOnClickListener(read);
    rating.setOnClickListener(read);
    foot.addView(count);
    count.setPadding(0, 0, a.dp(9), 0);
    a.saved.heart(foot, id);
    c.addView(foot);
    c.setOnClickListener(v -> open.run());
  }

  void trainerCard(PageViews target, int i) {
    resultCard(target, i, SPORTS[i], FEES[i] + " ₽ / занятие", () -> a.openProfile(i));
  }

  void venueCard(PageViews target, Site site) {
    resultCard(
        target,
        site.id,
        site.sports + " · " + site.area,
        site.fee() + (site.openAccess() ? " · Без брони" : " / час"),
        () -> a.openProfile(site.id));
  }

  void savedPage() {
    a.ui.link("‹ Профиль", () -> a.show(Screen.PROFILE));
    a.ui.heading("Избранное");
    if (a.saved.ids().isEmpty()) {
      a.ui.label("Нажмите на сердце рядом с тренером или площадкой, чтобы сохранить их здесь.");
      a.ui.action("Открыть поиск", () -> a.show(Screen.SEARCH));
      return;
    }
    boolean first = true;
    for (int i = 0; i < COACHES.length; i++)
      if (a.saved.has(i)) {
        if (first) a.ui.section("Тренеры");
        first = false;
        trainerCard(a.ui, i);
      }
    first = true;
    for (Site place : SITES)
      if (a.saved.has(place.id)) {
        if (first) a.ui.section("Площадки");
        first = false;
        venueCard(a.ui, place);
      }
  }

  void search() {
    View page = a.ui.addLayout(R.layout.page_search);
    EditText q = page.findViewById(R.id.query);
    LinearLayout filters = page.findViewById(R.id.sportFilters);
    String[] options = {"Все", "Фитнес", "Йога", "Бег"};
    final String[] sport = {filter};
    filter = "Все";
    LinearLayout results = page.findViewById(R.id.results);
    PageViews cards = new PageViews(a, results);
    Runnable refresh =
        () -> {
          results.removeAllViews();
          String query = q.getText().toString().toLowerCase(Locale.ROOT);
          for (int i = 0; i < COACHES.length; i++)
            if ((sport[0].equals("Все") || SPORTS[i].contains(sport[0]))
                && (a.providerName(i) + " " + SPORTS[i]).toLowerCase(Locale.ROOT).contains(query))
              trainerCard(cards, i);
          if (results.getChildCount() == 0) cards.label("Ничего не найдено");
        };
    Runnable paint =
        () -> {
          for (int j = 0; j < options.length; j++) {
            TextView chip = (TextView) filters.getChildAt(j);
            boolean on = options[j].equals(sport[0]);
            chip.setBackground(a.shape(on ? a.button : a.bg, 12));
            chip.setTextColor(on ? a.sportColor(R.attr.sportOnButton) : a.ink);
            chip.setSelected(on);
          }
        };
    for (String option : options) {
      TextView t = a.text(option, 13, a.blue, true);
      t.setGravity(Gravity.CENTER);
      filters.addView(t, new LinearLayout.LayoutParams(0, a.dp(44), 1));
      t.setOnClickListener(
          v -> {
            sport[0] = option;
            paint.run();
            refresh.run();
          });
    }
    paint.run();
    watchQuery(q, refresh);
    page.findViewById(R.id.showMap).setOnClickListener(v -> a.show(Screen.MAP));
    page.findViewById(R.id.showVenues).setOnClickListener(v -> a.show(Screen.VENUES));
  }

  void venues() {
    a.ui.heading("Спортивные площадки");
    a.ui.gap();
    List<Site> choices = a.selection.matchingSites();
    a.map.siteFilters(choices, false);
    if (choices.isEmpty()) {
      a.map.emptySites();
      return;
    }
    a.ui.gap();
    EditText q = (EditText) a.ui.addLayout(R.layout.field_venue_search);
    q.setText(a.selection.siteQuery);
    LinearLayout results = a.column();
    a.ui.body.addView(results);
    PageViews cards = new PageViews(a, results);
    Runnable refresh =
        () -> {
          results.removeAllViews();
          a.selection.siteQuery = q.getText().toString();
          for (Site site : choices)
            if (site.matches(
                a.providerName(site.id), a.selection.area, a.selection.kind, a.selection.siteQuery))
              venueCard(cards, site);
          if (results.getChildCount() == 0) cards.label("Ничего не найдено");
        };
    watchQuery(q, refresh);
  }

  private void watchQuery(EditText query, Runnable refresh) {
    refresh.run();
    query.addTextChangedListener(
        new android.text.TextWatcher() {
          @Override
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          @Override
          public void onTextChanged(CharSequence s, int start, int before, int count) {
            refresh.run();
          }

          @Override
          public void afterTextChanged(android.text.Editable s) {}
        });
  }
}

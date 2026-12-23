package com.example.sportnearby;

import static com.example.sportnearby.VenueCatalog.*;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import java.util.Calendar;
import java.util.List;

final class MapPage {
  private final AthleteHomeActivity a;
  private double mapZoom = 15d;
  private MapPoint mapCenter;
  private DistrictMap district;
  private LinearLayout mapDetails;

  MapPage(AthleteHomeActivity activity) {
    a = activity;
  }

  private void rememberMap() {
    if (district != null && district.isLaidOut()) {
      mapCenter = district.center();
      mapZoom = district.zoom();
    }
  }

  void reset() {
    district = null;
    mapCenter = null;
  }

  private void changeFilter(String newArea, Kind newKind) {
    if (a.selection.area.equals(newArea) && newKind == a.selection.kind) return;
    a.selection.area = newArea;
    a.selection.kind = newKind;
    reset();
    a.show(a.screen);
  }

  void siteFilters(List<Site> choices, boolean onMap) {
    LinearLayout r = a.row();
    a.ui.body.addView(r);
    String[] areas = areas();
    TextView selector = a.text(a.selection.area + "  ▾", 15, a.ink, true);
    selector.setContentDescription("Район, " + a.selection.area);
    selector.setGravity(Gravity.CENTER);
    selector.setBackground(a.shape(a.surface, 14));
    selector.setMinHeight(a.dp(46));
    r.addView(selector, new LinearLayout.LayoutParams(0, -2, 1.15f));
    selector.setOnClickListener(
        v ->
            new AlertDialog.Builder(a)
                .setTitle("Район")
                .setSingleChoiceItems(
                    areas,
                    java.util.Arrays.asList(areas).indexOf(a.selection.area),
                    (d, i) -> {
                      d.dismiss();
                      changeFilter(areas[i], a.selection.kind);
                    })
                .setNegativeButton("Закрыть", null)
                .show());
    String command = onMap ? "Список · " + choices.size() : "На карте";
    TextView list = a.text(command, 15, a.blue, true);
    list.setGravity(Gravity.CENTER);
    list.setMinHeight(a.dp(46));
    list.setBackground(a.shape(a.sportColor(R.attr.sportSelected), 14));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
    lp.leftMargin = a.dp(10);
    r.addView(list, lp);
    list.setOnClickListener(
        v -> {
          if (!onMap) a.show(Screen.MAP);
          else a.booking.pickSite("Площадки", choices, place -> selectSite(place.id, true));
        });
    if (onMap && choices.isEmpty()) {
      list.setEnabled(false);
      list.setAlpha(.55f);
    }
    Kind[] kinds = Kind.values();
    String[] labels = new String[kinds.length + 1];
    labels[0] = "Все";
    for (Kind k : kinds) labels[k.ordinal() + 1] = k.plural;
    a.ui.options(
        labels,
        a.selection.kind == null ? 0 : a.selection.kind.ordinal() + 1,
        i -> changeFilter(a.selection.area, i == 0 ? null : kinds[i - 1]));
  }

  void emptySites() {
    a.ui.section("Площадок не найдено");
    a.ui.label("Выберите другой район или тип площадки.");
    a.ui.soft("Сбросить фильтры", () -> changeFilter(ALL, null));
  }

  void chooseVenue(Site place) {
    if (a.selection.site != place && !a.bookings.accepts(place, a.selection.coach)) {
      if (a.selection.coach >= 0)
        Toast.makeText(
                a, a.providerName(a.selection.coach) + " здесь не тренирует", Toast.LENGTH_SHORT)
            .show();
      a.selection.coach = place.openAccess() ? SOLO : NONE;
    }
    a.selection.site = place;
  }

  void draw() {
    List<Site> choices = a.selection.matchingSites();
    if (a.selection.coach != NONE && !a.bookings.accepts(a.selection.site, a.selection.coach))
      a.selection.coach = a.selection.site.openAccess() ? SOLO : NONE;
    View header = a.ui.addLayout(R.layout.page_map);
    View expand = header.findViewById(R.id.expandMap);
    expand.setVisibility(choices.isEmpty() ? View.GONE : View.VISIBLE);
    if (!choices.isEmpty()) {
      if (!choices.contains(a.selection.site)) {
        chooseVenue(choices.get(0));
        reset();
      }
      expand.setOnClickListener(v -> VenueMapActivity.open(a, a.selection.site.id, district));
    }
    a.ui.gap();
    siteFilters(choices, true);
    if (choices.isEmpty()) {
      emptySites();
      return;
    }
    a.ui.gap();
    district =
        new DistrictMap(
            a, a.selection.site.id, mapCenter, mapZoom, id -> selectSite(id, false), null, choices);
    a.ui.body.addView(district, -1, a.dp(244));
    mapDetails = a.column();
    a.ui.body.addView(mapDetails);
    refreshDetails();
  }

  private void selectSite(int id, boolean focus) {
    chooseVenue(get(id));
    district.select(id);
    if (focus) district.focus(id);
    refreshDetails();
  }

  void refreshDetails() {
    if (mapDetails == null) return;
    mapDetails.removeAllViews();
    PageViews target = new PageViews(a, mapDetails);
    Site site = a.selection.site;
    int coach = a.selection.coach;
    LinearLayout card = target.panel();
    TextView title = a.text(a.providerName(site.id) + "  ›", 18, a.blue, true);
    title.setOnClickListener(v -> a.openProfile(site.id));
    card.addView(title);
    card.addView(a.text(site.area + " · " + site.sports, 14, a.muted, false));
    target.infoLine(
        card, site.openAccess() ? "Улица · Без брони" : "Площадка · 60 мин", site.fee(), false);
    boolean hasPoint = MapPoint.parse(a.prefs.getString(MapPoint.key(site.id), null)) != null;
    TextView point =
        a.text(
            hasPoint ? "Изменить точку  ›" : "Ориентир · " + site.landmark + "  ›",
            13,
            a.blue,
            true);
    point.setMinHeight(a.dp(40));
    point.setGravity(Gravity.CENTER_VERTICAL);
    point.setContentDescription(hasPoint ? "Изменить точку" : "Указать точку");
    point.setOnClickListener(v -> VenueMapActivity.open(a, site.id));
    card.addView(point);
    {
      Runnable change =
          () ->
              a.booking.pickCoach(
                  site,
                  id -> {
                    a.selection.coach = id;
                    refreshDetails();
                  });
      if (coach == NONE) {
        target.action("Выбрать тренера", change);
        target.label("В списке только те, кто тренирует здесь.");
      } else {
        LinearLayout c = target.panel();
        LinearLayout r = a.row();
        c.addView(r);
        TextView name =
            a.text(
                coach == SOLO ? SOLO_NAME : a.providerName(coach) + "  ›",
                16,
                coach == SOLO ? a.ink : a.blue,
                true);
        if (coach >= 0) name.setOnClickListener(v -> a.openProfile(coach));
        r.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        TextView edit = a.text(coach == SOLO ? "С тренером" : "Сменить", 14, a.blue, true);
        edit.setGravity(Gravity.CENTER);
        edit.setMinHeight(a.dp(44));
        edit.setOnClickListener(v -> change.run());
        r.addView(edit);
        if (coach == SOLO)
          c.addView(
              a.text("Свободный доступ. Время сохранится в вашем расписании.", 14, a.muted, false));
        else target.infoLine(c, "Тренер · 60 мин", FEES[coach] + " ₽", false);
        Calendar selected = a.agenda.choose(target, site, coach);
        if (selected != null)
          target.action(
              coach == SOLO
                  ? "Запланировать бесплатно"
                  : "К записи  ·  " + VenueCatalog.cost(site, coach) + " ₽",
              () -> {
                if (selected.getTimeInMillis() <= System.currentTimeMillis()) {
                  Toast.makeText(a, "Выберите новое время", Toast.LENGTH_SHORT).show();
                  a.refreshSelection();
                } else a.show(Screen.BOOKING);
              });
      }
    }
    VenueMapActivity.externalLink(a, target, site.id);
  }

  void save(Bundle out) {
    rememberMap();
    out.putDouble("mapZoom", mapZoom);
    if (mapCenter != null) out.putString("mapCenter", mapCenter.encode());
  }

  void restore(Bundle state) {
    mapZoom = state.getDouble("mapZoom", 15d);
    mapCenter = MapPoint.parse(state.getString("mapCenter"));
  }

  void detach() {
    rememberMap();
    district = null;
    mapDetails = null;
  }
}

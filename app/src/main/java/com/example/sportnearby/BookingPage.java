package com.example.sportnearby;

import static com.example.sportnearby.VenueCatalog.*;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

final class BookingPage {
  private final AthleteHomeActivity a;
  private final SessionSelection selection;

  BookingPage(AthleteHomeActivity activity) {
    a = activity;
    selection = activity.selection;
  }

  void pickSite(String title, List<Site> choices, Consumer<Site> pick) {
    new SessionPicker(a, title, "Стоимость площадки за 60 минут")
        .sites(choices, selection.site.id, pick);
  }

  void pickCoach(Site place, IntConsumer pick) {
    boolean any = place.openAccess();
    for (int i = 0; i < COACHES.length; i++) any |= a.bookings.accepts(place, i);
    if (!any) {
      Toast.makeText(a, "Тренеры пока не добавили часы на этой площадке", Toast.LENGTH_LONG).show();
      return;
    }
    new SessionPicker(
            a,
            place.openAccess() ? "Как заниматься?" : "Выберите тренера",
            a.providerName(place.id) + " · " + place.area)
        .coaches(place, selection.coach, pick);
  }

  void startFromProfile(int id) {
    if (id < COACHES.length) {
      List<Site> places = new ArrayList<>();
      for (Site s : SITES) if (a.bookings.accepts(s, id)) places.add(s);
      if (places.isEmpty()) {
        Toast.makeText(a, "У тренера пока нет рабочих часов", Toast.LENGTH_SHORT).show();
        return;
      }
      pickSite("Где тренирует " + a.providerName(id), places, s -> startPair(s, id));
    } else {
      Site place = get(id);
      pickCoach(place, i -> startPair(place, i));
    }
  }

  void startPair(Site place, int id) {
    if (!a.bookings.accepts(place, id)) return;
    if (!selection.matches(place)) {
      selection.kind = null;
      selection.area = place.area;
    }
    if (selection.site != place) a.map.reset();
    selection.site = place;
    selection.coach = id;
    a.show(Screen.BOOKING);
  }

  void repeat(boolean move) {
    Site place = find(a.bookings.siteId());
    if (place == null || !a.bookings.accepts(place, a.bookings.coachId())) {
      Toast.makeText(
              a, "Выберите другую площадку или тренера. График изменился.", Toast.LENGTH_LONG)
          .show();
      a.show(Screen.MAP);
      return;
    }
    if (selection.site != place) a.map.reset();
    selection.site = place;
    selection.coach = a.bookings.coachId();
    if (!selection.matches(selection.site)) {
      selection.area = ALL;
      selection.kind = null;
    }
    a.agenda.chosenDate = move ? WorkWeek.midnight(a.bookings.start()) : 0;
    a.agenda.chosenStart = 0;
    a.agenda.moving = move ? a.bookings.id() : "";
    a.show(Screen.BOOKING);
  }

  private void priceBreakdown(Site site, int coach) {
    LinearLayout price = a.ui.panel();
    a.ui.infoLine(price, "Площадка", site.fee(), false);
    if (coach >= 0) a.ui.infoLine(price, "Тренер", TrainingPrice.formatted(FEES[coach]), false);
    int cost = VenueCatalog.cost(site, coach);
    a.ui.infoLine(
        price, "Итого за 60 мин", cost == 0 ? "Бесплатно" : TrainingPrice.formatted(cost), true);
  }

  private void changeSite() {
    List<Site> choices = new ArrayList<>();
    for (Site site : SITES) {
      if (selection.coach == NONE || a.bookings.accepts(site, selection.coach)) choices.add(site);
    }
    pickSite(
        selection.coach == SOLO ? "Бесплатные площадки" : "Площадки тренера",
        choices,
        site -> {
          if (!selection.matches(site)) {
            selection.area = site.area;
            selection.kind = null;
          }
          a.map.reset();
          a.map.chooseVenue(site);
          a.refreshSelection();
        });
  }

  private boolean participants(Site site, int coach, boolean moving) {
    if (moving) {
      a.ui.label("Было · " + a.bookings.text("date", ""));
      a.ui.label(
          a.providerName(site.id) + " · " + (coach == SOLO ? SOLO_NAME : a.providerName(coach)));
      if (coach != SOLO) a.ui.label("После переноса нужно заново получить подтверждение.");
      if (a.bookings.accepts(site, coach)) return true;
      a.ui.label("Это время больше недоступно. Старая запись сохранена.");
      return false;
    }
    a.ui.bookingRow(
        a.ui.panel(),
        site.photo,
        a.providerName(site.id),
        site.area + " · " + site.sports,
        a.muted,
        "Сменить площадку",
        this::changeSite);
    Runnable change =
        () ->
            pickCoach(
                site,
                id -> {
                  selection.coach = id;
                  a.refreshSelection();
                });
    if (!a.bookings.accepts(site, coach)) {
      a.ui.action("Выбрать тренера", change);
      return false;
    }
    a.ui.bookingRow(
        a.ui.panel(),
        coach == SOLO ? R.drawable.fig_anna : ProviderProfile.photo(coach),
        coach == SOLO ? SOLO_NAME : a.providerName(coach),
        coach == SOLO ? "Без тренера" : SPORTS[coach],
        a.muted,
        coach == SOLO ? "Выбрать тренера" : "Сменить тренера",
        change);
    if (site.openAccess()) {
      a.ui.label(
          coach == SOLO
              ? "Добавим в расписание без брони. Место на улице остаётся общедоступным."
              : "Площадка бесплатная. Заявку получит только тренер.");
    } else a.ui.label("Заявку должны подтвердить тренер и площадка.");
    return true;
  }

  void draw() {
    Site site = selection.site;
    int coach = selection.coach;
    boolean moving = !a.agenda.moving.isEmpty();
    View header = a.ui.addLayout(R.layout.page_booking);
    header.findViewById(R.id.back).setOnClickListener(v -> a.show(a.bookingSource));
    TextView title = header.findViewById(R.id.pageTitle);
    title.setText(
        moving
            ? "Перенос тренировки"
            : coach == SOLO ? "План тренировки" : a.getString(R.string.booking_title));
    if (!participants(site, coach, moving)) return;
    Calendar selected = a.agenda.choose(a.ui, site, coach);
    if (selected == null) return;
    if (!moving) priceBreakdown(site, coach);
    else
      a.ui.section(
          "Стоимость · "
              + (a.bookings.total() == 0
                  ? "Бесплатно"
                  : TrainingPrice.formatted(a.bookings.total())));
    long start = selected.getTimeInMillis();
    String date = Agenda.format(start, "d MMMM yyyy · HH:mm");
    a.ui.label(date + " МСК");
    String command =
        moving
            ? "Подтвердить перенос"
            : coach == SOLO ? "Добавить в расписание" : "Отправить заявку";
    a.ui.action(command, () -> submit(site, coach, date, start));
    if (coach != SOLO) a.ui.label("Заявка сохранится на этом устройстве. Оплата не производится.");
  }

  private void submit(Site site, int coach, String date, long start) {
    if (a.screen != Screen.BOOKING) return;
    String moveId = a.agenda.moving;
    if (!a.bookings.reserve(site, coach, date, start, moveId)) {
      Toast.makeText(a, "Время недоступно. Проверьте расписание.", Toast.LENGTH_SHORT).show();
      a.show(Screen.BOOKING);
      return;
    }
    BookingAlerts.changed(
        a,
        a.bookings,
        !moveId.isEmpty()
            ? "Время тренировки изменено"
            : coach == SOLO ? "Тренировка в расписании" : "Новая заявка на тренировку");
    a.schedule.resetHistory();
    a.agenda.month = WorkWeek.midnight(a.bookings.start());
    a.agenda.chosenDate = 0;
    a.agenda.chosenStart = 0;
    a.statusSource = Screen.SCHEDULE;
    a.show(Screen.STATUS);
  }
}

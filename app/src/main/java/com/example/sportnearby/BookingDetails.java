package com.example.sportnearby;

import static com.example.sportnearby.VenueCatalog.*;

import android.content.res.ColorStateList;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

final class BookingDetails {
  private final AthleteHomeActivity a;
  private final LocalDb.Bookings bookings;

  BookingDetails(AthleteHomeActivity activity, LocalDb.Bookings entry) {
    a = activity;
    bookings = entry;
  }

  private boolean booked() {
    return bookings.visible(a.role);
  }

  private boolean approved(String key) {
    return bookings.flag(key);
  }

  private BookingStatus state() {
    return bookings.status();
  }

  private boolean active() {
    return booked() && state().active();
  }

  private boolean pending() {
    return bookings.pending(a.role);
  }

  private String who() {
    return bookings.text("declinedBy", "");
  }

  private String hint() {
    switch (state()) {
      case WAITING:
        return bookings.needsVenue()
            ? "Ждём ответа тренера и площадки"
            : "Ждём ответа тренера · Площадка без брони";
      case PARTIAL:
        return approved("trainer_ok")
            ? "Осталось подтверждение площадки"
            : "Осталось подтверждение тренера";
      case REJECTED:
        return who().equals("trainer")
            ? "Тренер отклонил заявку"
            : who().equals("venue") ? "Площадка отклонила бронь" : "Заявка отклонена";
      case CONFIRMED:
        if (bookings.solo()) return "Самостоятельное занятие без брони";
        return bookings.needsVenue()
            ? "Тренер и площадка подтвердили запись"
            : "Тренер подтвердил · Площадка без брони";
      case CANCELLED:
        return "Спортсмен отменил запись";
      case EXPIRED:
        return "Не все успели подтвердить запись";
      default:
        return "Время тренировки закончилось";
    }
  }

  private void status(LinearLayout card, String subtitle, boolean showArrow) {
    a.badge(card, state().title(bookings.solo()), state().tone);
    TextView date = a.text(bookings.text("date", ""), 20, a.ink, true);
    if (showArrow)
      date.setCompoundDrawablesRelative(null, null, a.icon(R.drawable.ic_next, 20), null);
    card.addView(date);
    card.addView(a.text(subtitle, 14, a.muted, false));
  }

  void summary() {
    LinearLayout c = a.ui.panel();
    boolean needsReply = pending();
    status(c, hint(), !needsReply);
    LinearLayout bars = a.row();
    c.addView(bars);
    for (String key : new String[] {"trainer", "venue"}) {
      if (!bookings.visible(key)) continue;
      View bar = new View(a);
      int color =
          state().active()
              ? (approved(key + "_ok") ? a.tone(2, false) : a.tone(0, false))
              : a.tone(state().tone, true);
      bar.setBackground(a.shape(color, 4));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, a.dp(5), 1);
      lp.setMargins(0, a.dp(8), a.dp(5), a.dp(8));
      bars.addView(bar, lp);
    }
    TrainingPrice price = new TrainingPrice(details(), bookings.total());
    c.addView(a.text(price.description, 15, a.ink, false));
    priceLine(c, price);
    if (needsReply) {
      TextView link = a.text(a.getString(R.string.respond_to_booking), 14, a.blue, true);
      link.setCompoundDrawablesRelative(null, null, a.icon(R.drawable.ic_next, 16), null);
      c.addView(link);
    }
    c.setFocusable(true);
    String id = bookings.id();
    c.setOnClickListener(v -> a.openBooking(id));
  }

  private void divider(LinearLayout c) {
    View divider = new View(a);
    divider.setBackgroundColor(a.sportColor(R.attr.sportBorder));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, a.dp(1));
    lp.setMargins(0, a.dp(8), 0, a.dp(6));
    c.addView(divider, lp);
  }

  private void priceLine(LinearLayout c, TrainingPrice price) {
    if (price.total < 0) return;
    divider(c);
    a.ui.infoLine(c, "Стоимость", price.total == 0 ? "Бесплатно" : price.formatted(), true);
  }

  private String display(String original) {
    int index = providerId(original);
    return index < 0 ? original : a.providerName(index);
  }

  private String details() {
    return (a.athlete() ? "" : a.prefs.getString("name", "Спортсмен") + "\n")
        + display(bookings.text("trainer", ""))
        + "  ·  "
        + display(bookings.text("venue", ""))
        + "\n60 мин";
  }

  private void participant(LinearLayout card, String key, String title, int photo) {
    boolean yes = approved(key + "_ok"), no = who().equals(key);
    String reply = yes ? "подтверждено" : no ? "отказ" : active() ? "ждём ответа" : "без ответа";
    int tone = yes ? 2 : no ? 3 : active() ? 0 : 4;
    divider(card);
    a.ui.bookingRow(
        card,
        photo,
        display(bookings.text(key, "")),
        title + " · " + reply,
        a.tone(tone, false),
        null,
        null);
  }

  private void participants(LinearLayout card) {
    if (!a.athlete()) {
      divider(card);
      a.ui.bookingRow(
          card,
          R.drawable.fig_anna,
          a.prefs.getString("name", "Спортсмен"),
          "Спортсмен",
          a.muted,
          "Профиль спортсмена",
          a.role.equals("trainer") ? () -> a.show(Screen.ATHLETE_PROFILE) : null);
    }
    if (!bookings.solo())
      participant(card, "trainer", "Тренер", ProviderProfile.photo(a.providerFor("trainer")));
    if (bookings.needsVenue()) {
      participant(card, "venue", "Площадка", ProviderProfile.photo(a.providerFor("venue")));
    } else {
      Site site = find(bookings.siteId());
      divider(card);
      a.ui.bookingRow(
          card,
          site == null ? R.drawable.site_park : site.photo,
          display(bookings.text("venue", "")),
          "Уличная площадка · без брони",
          a.muted,
          null,
          null);
    }
  }

  void draw() {
    if (!booked()) {
      a.show(Screen.SCHEDULE);
      return;
    }
    View page = a.ui.addLayout(R.layout.page_status);
    TextView back = page.findViewById(R.id.back);
    if (a.statusSource == Screen.REQUESTS)
      back.setText(a.role.equals("trainer") ? "‹ Заявки" : "‹ Брони");
    if (a.statusSource == Screen.HOME) back.setText("‹ Главная");
    back.setOnClickListener(v -> a.show(a.statusSource));
    TextView title = page.findViewById(R.id.pageTitle);
    title.setText(bookings.solo() ? R.string.my_training : R.string.booking_status);
    LinearLayout card = page.findViewById(R.id.bookingCard);
    Site site = find(bookings.siteId());
    String subtitle =
        active() && site != null
            ? site.area + (bookings.solo() ? " · Самостоятельно" : "") + " · 60 мин"
            : hint() + " · 60 мин";
    status(card, subtitle, false);
    participants(card);
    priceLine(card, new TrainingPrice(details(), bookings.total()));
    if (a.athlete()) athleteActions(page);
    else if (pending()) decisions(page);
  }

  private void athleteActions(View page) {
    boolean knownSite = find(bookings.siteId()) != null;
    if (!active() && !knownSite) return;
    TextView button = page.findViewById(R.id.manageBooking);
    button.setVisibility(View.VISIBLE);
    button.setBackground(a.shape(a.button, 14));
    if (active()) {
      button.setOnClickListener(v -> manage(knownSite));
    } else {
      button.setText(R.string.repeat_booking);
      button.setOnClickListener(v -> a.booking.repeat(false));
    }
  }

  private void manage(boolean knownSite) {
    if (!active()) {
      a.show(Screen.STATUS);
      return;
    }
    BottomSheetDialog sheet = new BottomSheetDialog(a);
    sheet.setContentView(R.layout.sheet_booking_actions);
    TextView date = sheet.findViewById(R.id.bookingDate);
    date.setText(bookings.text("date", ""));
    View move = sheet.findViewById(R.id.moveBooking);
    View repeat = sheet.findViewById(R.id.repeatBooking);
    TextView cancel = sheet.findViewById(R.id.cancelBooking);
    if (!knownSite || bookings.start() <= System.currentTimeMillis()) move.setVisibility(View.GONE);
    if (!knownSite) repeat.setVisibility(View.GONE);
    int red = a.tone(3, false);
    cancel.setTextColor(red);
    cancel.setCompoundDrawableTintList(ColorStateList.valueOf(red));
    cancel.setText(bookings.solo() ? R.string.remove_training : R.string.cancel_booking);
    move.setOnClickListener(
        v -> {
          sheet.dismiss();
          if (active() && bookings.start() > System.currentTimeMillis()) a.booking.repeat(true);
          else a.show(Screen.STATUS);
        });
    repeat.setOnClickListener(
        v -> {
          sheet.dismiss();
          a.booking.repeat(false);
        });
    cancel.setOnClickListener(
        v -> {
          sheet.dismiss();
          confirmRemoval(cancel.getText().toString());
        });
    sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
    sheet.show();
  }

  private void decisions(View page) {
    page.findViewById(R.id.bookingDecisions).setVisibility(View.VISIBLE);
    TextView decline = page.findViewById(R.id.declineBooking);
    decline.setTextColor(a.tone(3, false));
    decline.setBackground(a.shape(a.tone(3, true), 14));
    decline.setOnClickListener(v -> confirmRemoval(a.getString(R.string.decline_request)));
    View approve = page.findViewById(R.id.approveBooking);
    approve.setBackground(a.shape(a.button, 14));
    approve.setOnClickListener(
        v -> {
          if (pending()) {
            bookings.decide(a.role + "_ok", a.role);
            BookingAlerts.changed(
                a,
                bookings,
                state() == BookingStatus.CONFIRMED
                    ? "Тренировка подтверждена"
                    : a.role.equals("trainer")
                        ? "Тренер подтвердил заявку"
                        : "Площадка подтвердила бронь");
          }
          a.show(Screen.STATUS);
        });
  }

  private void confirmRemoval(String title) {
    TrainingPrice price = new TrainingPrice(details(), bookings.total());
    String message = bookings.text("date", "") + "\n" + price.description;
    if (price.total >= 0) message += "\n" + (price.total == 0 ? "Бесплатно" : price.formatted());
    new AlertDialog.Builder(a)
        .setTitle(title + "?")
        .setMessage(message)
        .setNegativeButton("Назад", null)
        .setPositiveButton(
            title,
            (d, w) -> {
              if (a.athlete() && active()) bookings.decide("cancelled", a.role);
              else if (pending()) bookings.decide("rejected", a.role);
              else {
                a.show(Screen.STATUS);
                return;
              }
              BookingAlerts.changed(a, bookings, hint());
              a.schedule.history = true;
              a.agenda.filterDate = 0;
              a.show(Screen.SCHEDULE);
            })
        .show();
  }
}

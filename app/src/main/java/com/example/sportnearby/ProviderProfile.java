package com.example.sportnearby;

import android.widget.*;

final class ProviderProfile {
  private final AthleteHomeActivity a;

  ProviderProfile(AthleteHomeActivity activity) {
    a = activity;
  }

  static final String[] areas = {
    "Фитнес и ОФП · 8 лет опыта", "Йога · 6 лет опыта", "ОФП и бег · 10 лет опыта",
  };
  static final String[] about = {
    "Покажу, как пользоваться тренажёрами, и помогу освоить базовые движения. Работаю индивидуально"
        + " и в парах.",
    "Веду хатха-йогу для начинающих. На занятии чередуем упражнения на подвижность, баланс и"
        + " расслабление.",
    "Помогаю начать бегать и подготовиться к первому старту. Занимаемся на стадионе и в зале.",
  };
  static final int[] photos = {
    R.drawable.fig_alex, R.drawable.fig_maria, R.drawable.fig_dmitry,
  };

  static int photo(int id) {
    return id < 3 ? photos[id] : VenueCatalog.get(id).photo;
  }

  static String name(int id) {
    return id < 3 ? VenueCatalog.COACHES[id] : VenueCatalog.get(id).name;
  }

  static String bio(int id) {
    return id < 3 ? about[id] : VenueCatalog.get(id).description;
  }

  void draw(int id, boolean owner) {
    boolean trainer = id < 3;
    VenueCatalog.Site site = VenueCatalog.find(id);
    boolean visitor = !owner && a.screen != Screen.PROFILE;
    if (visitor) {
      LinearLayout strip = a.row();
      a.ui.body.addView(strip);
      TextView back = a.text("‹ Назад", 15, a.blue, true);
      back.setGravity(16);
      back.setMinHeight(a.dp(48));
      back.setOnClickListener(v -> a.show(a.profileSource));
      strip.addView(back, new LinearLayout.LayoutParams(0, -2, 1));
      a.saved.heart(strip, id);
    }
    a.profilePhoto.header(
        id,
        a.providerName(id),
        trainer ? areas[id] : site.sports + " · " + site.area,
        photo(id),
        owner);
    LinearLayout description = a.ui.panel();
    description.addView(a.editHeading(trainer ? "О тренере" : "О площадке", owner, 17));
    String bio = a.prefs.getString("about." + id, bio(id));
    description.addView(
        a.text(
            bio.isEmpty() ? (owner ? "Добавить описание" : "Описание пока не добавлено") : bio,
            15,
            a.ink,
            false));
    if (owner) description.setOnClickListener(v -> ProfileFields.edit(a, id, false));
    if (owner) return;
    LinearLayout c = a.ui.panel();
    boolean street = !trainer && site.openAccess();
    String cost = trainer ? VenueCatalog.FEES[id] + " ₽" : site.fee();
    c.addView(a.text(cost + (street ? "" : "  /  60 мин"), 20, a.ink, true));
    c.addView(
        a.text(
            street
                ? "Без брони · Тренер оплачивается отдельно"
                : trainer ? "Расписание зависит от площадки" : "Ежедневно · 07:00–23:00",
            14,
            a.muted,
            false));
    if (visitor)
      a.ui.action(
          trainer ? "Выбрать площадку" : street ? "Запланировать занятие" : "Выбрать тренера",
          () -> a.booking.startFromProfile(id));
    if (trainer) {
      a.ui.section("Где тренирует");
      for (VenueCatalog.Site place : VenueCatalog.SITES)
        if (a.bookings.accepts(place, id)) {
          String label = a.providerName(place.id) + " · " + place.area;
          if (visitor) a.ui.link(label + "  ›", () -> a.booking.startPair(place, id));
          else a.ui.label(label);
        }
    } else {
      VenueMapActivity.links(a, id);
      a.ui.section("Тренеры площадки");
      for (int i = 0; i < VenueCatalog.COACHES.length; i++)
        if (a.bookings.accepts(site, i)) {
          int coach = i;
          String label = a.providerName(i) + " · " + VenueCatalog.FEES[i] + " ₽";
          if (visitor) a.ui.link(label + "  ›", () -> a.booking.startPair(site, coach));
          else a.ui.label(label);
        }
    }
    if (!street) {
      a.ui.section("Документы");
      a.documents.render(id, false);
    }
    if (!owner) a.reviews.render(id);
  }
}

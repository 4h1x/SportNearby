package com.example.sportnearby;

import java.util.*;

final class VenueCatalog {
  // IDs 0–2 are coaches, 5 is the athlete. Existing photos and reviews use these IDs.
  static final int NONE = -1, SOLO = -2;
  static final String SOLO_NAME = "Самостоятельно";
  static final String[] COACHES = {"Алексей Смирнов", "Мария Соколова", "Дмитрий Волков"};
  static final String[] SPORTS = {
    "Фитнес · ОФП · Опыт 8 лет", "Йога · Опыт 6 лет", "ОФП · Бег · Опыт 10 лет"
  };

  static final int[] FEES = {1800, 1500, 2200};
  static final String ALL = "Все районы";

  enum Kind {
    HALL("Залы", "Зал", "Фитнес-залы"),
    COURT("Корты", "Корт", "Теннисные корты"),
    STREET("Улица", "Улица", "Уличные спортивные площадки");
    final String plural, shortName, query;

    Kind(String plural, String shortName, String query) {
      this.plural = plural;
      this.shortName = shortName;
      this.query = query;
    }
  }

  static final class Site {
    final int id, rate, photo;
    final String name, area, sports, landmark, description;
    final MapPoint point;
    final Kind kind;
    private final int[] coaches;

    Site(
        int id,
        String name,
        Kind kind,
        String area,
        String sports,
        int rate,
        int photo,
        String landmark,
        double lat,
        double lon,
        String description,
        int... coaches) {
      this.id = id;
      this.name = name;
      this.kind = kind;
      this.area = area;
      this.sports = sports;
      this.rate = rate;
      this.photo = photo;
      this.landmark = landmark;
      this.point = new MapPoint(lat, lon);
      this.description = description;
      this.coaches = coaches;
    }

    boolean openAccess() {
      return kind == Kind.STREET;
    }

    boolean accepts(int coach) {
      if (coach == SOLO) return openAccess();
      for (int id : coaches) if (coach == id) return true;
      return false;
    }

    int total(int coach) {
      if (!accepts(coach))
        throw new IllegalArgumentException("Для этой площадки нужен другой выбор");
      return cost(this, coach);
    }

    String fee() {
      return rate == 0 ? "Бесплатно" : rate + " ₽";
    }

    boolean inArea(String areaFilter, Kind kindFilter) {
      return (ALL.equals(areaFilter) || area.equals(areaFilter))
          && (kindFilter == null || kind == kindFilter);
    }

    boolean matches(String displayName, String areaFilter, Kind kindFilter, String query) {
      if (!inArea(areaFilter, kindFilter)) return false;
      String data =
          clean(
              displayName
                  + " "
                  + area
                  + " "
                  + sports
                  + " "
                  + landmark
                  + " "
                  + kind.shortName
                  + " "
                  + fee());
      for (String word : clean(query).split("\\s+")) if (!data.contains(word)) return false;
      return true;
    }

    private static String clean(String s) {
      return s.trim()
          .toLowerCase(Locale.ROOT)
          .replace('ё', 'е')
          .replace("«", "")
          .replace("»", "")
          .replace("\"", "");
    }
  }

  static final List<Site> SITES =
      Collections.unmodifiableList(
          Arrays.asList(
              new Site(
                  3,
                  "Арена Хамовники",
                  Kind.COURT,
                  "Хамовники",
                  "Теннис и ОФП",
                  1200,
                  R.drawable.fig_arena,
                  "Дворец тенниса",
                  55.7128,
                  37.5642,
                  "Два крытых корта и зал для общей физической подготовки. Есть прокат ракеток,"
                      + " душевые и парковка.",
                  0,
                  2),
              new Site(
                  4,
                  "Студия «Пульс»",
                  Kind.HALL,
                  "Хамовники",
                  "Фитнес и йога",
                  800,
                  R.drawable.fig_pulse,
                  "Аквакомплекс «Лужники»",
                  55.7131,
                  37.5584,
                  "Светлый зал с зеркалами для индивидуальных занятий и небольших групп. Коврики,"
                      + " блоки и шкафчики включены в аренду.",
                  0,
                  1),
              new Site(
                  6,
                  "Зал «Темп»",
                  Kind.HALL,
                  "Хамовники",
                  "Фитнес и ОФП",
                  800,
                  R.drawable.site_tempo,
                  "Комсомольский проспект",
                  55.7203,
                  37.5690,
                  "Зал для силовых тренировок и общей физической подготовки. Есть свободные веса и"
                      + " зона разминки.",
                  0,
                  2),
              new Site(
                  7,
                  "Студия «Баланс»",
                  Kind.HALL,
                  "Якиманка",
                  "Йога и растяжка",
                  900,
                  R.drawable.site_balance,
                  "Крымский Вал",
                  55.7345,
                  37.6120,
                  "Небольшой зал для йоги и растяжки. Коврики и блоки входят в стоимость занятия.",
                  1),
              new Site(
                  8,
                  "Воркаут в Лужниках",
                  Kind.STREET,
                  "Хамовники",
                  "Воркаут и ОФП",
                  0,
                  R.drawable.site_bars,
                  "Лужнецкая набережная",
                  55.71285,
                  37.55505,
                  "Открытая площадка для упражнений с собственным весом. Можно заниматься"
                      + " самостоятельно или с тренером. Место не резервируется.",
                  0,
                  2),
              new Site(
                  9,
                  "Площадка в Парке Горького",
                  Kind.STREET,
                  "Якиманка",
                  "Бег и йога",
                  0,
                  R.drawable.site_park,
                  "Пушкинская набережная",
                  55.7283,
                  37.6004,
                  "Открытая площадка у набережной для разминки, бега и йоги. Возьмите свой коврик."
                      + " Место не резервируется.",
                  1,
                  2)));

  static int cost(Site site, int coach) {
    return site.rate + (coach == SOLO ? 0 : FEES[coach]);
  }

  static Site find(int id) {
    for (Site s : SITES) if (s.id == id) return s;
    return null;
  }

  static Site get(int id) {
    Site s = find(id);
    if (s == null) throw new IllegalArgumentException("Неизвестная площадка " + id);
    return s;
  }

  static int providerId(String original) {
    for (Site s : SITES) if (s.name.equals(original)) return s.id;
    return Arrays.asList(COACHES).indexOf(original);
  }

  static String[] areas() {
    Set<String> names = new LinkedHashSet<>();
    names.add(ALL);
    for (Site s : SITES) names.add(s.area);
    return names.toArray(new String[0]);
  }
}

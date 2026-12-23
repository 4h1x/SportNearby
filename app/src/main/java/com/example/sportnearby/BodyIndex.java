package com.example.sportnearby;

import java.util.Locale;

final class BodyIndex {
  static String summary(String height, String weight) {
    try {
      double cm = Double.parseDouble(height.replace(',', '.')),
          kg = Double.parseDouble(weight.replace(',', '.'));
      if (!(cm > 0 && cm <= 300 && kg > 0 && kg <= 1000)) return "";
      return String.format(new Locale("ru"), "ИМТ · %.1f кг/м²", kg * 10000 / (cm * cm));
    } catch (NumberFormatException ignored) {
      return "";
    }
  }
}

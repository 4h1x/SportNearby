package com.example.sportnearby;

import java.util.regex.*;

final class TrainingPrice {
  private static final Pattern OLD = Pattern.compile("60 мин\\s*/\\s*([0-9]+) ₽$");
  final String description;
  final int total;

  TrainingPrice(String info, int amount) {
    Matcher m = OLD.matcher(info);
    if (m.find()) {
      description = info.substring(0, m.start()) + "60 мин";
      total = amount >= 0 ? amount : Integer.parseInt(m.group(1));
    } else {
      description = info;
      total = amount;
    }
  }

  String formatted() {
    return formatted(total);
  }

  static String formatted(int amount) {
    return String.format(java.util.Locale.US, "%,d ₽", amount).replace(',', '\u00a0');
  }
}

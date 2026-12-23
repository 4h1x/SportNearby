package com.example.sportnearby;

import java.util.Locale;

final class Identity {
  static String phone(String raw) {
    String n = raw.trim().replaceAll("[\\s()\\-]", "");
    if (!n.matches("\\+?[0-9]{10,15}")) return "";
    if (n.length() == 10) n = "7" + n;
    if (n.length() == 11 && n.startsWith("8")) n = "7" + n.substring(1);
    if (!n.startsWith("+")) n = "+" + n;
    return n.startsWith("+0") ? "" : n;
  }

  static String login(String raw) {
    String s = raw.trim().toLowerCase(Locale.ROOT);
    return s.contains("@") ? s : phone(s);
  }

  static boolean valid(String raw) {
    String s = login(raw);
    return !s.isEmpty()
        && (s.startsWith("+") && !s.contains("@")
            || android.util.Patterns.EMAIL_ADDRESS.matcher(s).matches());
  }
}

package com.example.sportnearby;

import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import java.util.*;

final class ProfileFields {
  static final String[] icons = {"🏋️", "🎾", "🧘", "🏃", "🏊", "🚴", "⚽", "💃"};

  static String favorites(Set<String> selected) {
    StringBuilder result = new StringBuilder();
    for (int i = 0; i < AthleteProfile.sports.length; i++)
      if (selected.contains(AthleteProfile.sports[i])) {
        if (result.length() > 0) result.append("  ");
        result.append(icons[i]);
      }
    return result.toString();
  }

  static void edit(AthleteHomeActivity a, int id, boolean name) {
    boolean athlete = id == 5;
    String title =
        name ? (VenueCatalog.find(id) != null ? "Название площадки" : "Имя") : "Описание";
    String key = name ? (athlete ? "name" : "name." + id) : (athlete ? "bio" : "about." + id);
    String initial =
        name
            ? (athlete ? "Спортсмен" : ProviderProfile.name(id))
            : (athlete ? "" : ProviderProfile.bio(id));
    EditText field = new EditText(a);
    field.setHint(name ? title : "Добавьте описание");
    if (name) field.setSingleLine(true);
    else {
      field.setMinLines(3);
      field.setMaxLines(7);
    }
    field.setFilters(
        new android.text.InputFilter[] {
          new android.text.InputFilter.LengthFilter(name ? 60 : 600)
        });
    field.setText(a.prefs.getString(key, initial));
    field.setSelection(field.length());
    LinearLayout form = a.column();
    form.setPadding(a.dp(20), a.dp(8), a.dp(20), 0);
    form.addView(field);
    AlertDialog dialog =
        new AlertDialog.Builder(a)
            .setTitle(title)
            .setView(form)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", null)
            .show();
    dialog
        .getButton(-1)
        .setOnClickListener(
            v -> {
              String value = field.getText().toString().trim();
              if (name && value.isEmpty()) {
                field.setError("Заполните поле");
                return;
              }
              a.prefs.edit().putString(key, value).apply();
              dialog.dismiss();
              a.refreshSelection();
            });
  }
}

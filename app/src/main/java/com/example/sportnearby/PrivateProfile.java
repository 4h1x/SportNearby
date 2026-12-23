package com.example.sportnearby;

import android.content.SharedPreferences;
import android.text.InputType;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;

final class PrivateProfile {
  final AthleteHomeActivity a;
  final SharedPreferences p;
  static final String[] LEVELS = {"Не выбран", "Начинающий", "Средний", "Продвинутый"};

  PrivateProfile(AthleteHomeActivity a) {
    this.a = a;
    p = a.prefs;
  }

  void setup() {
    a.ui.label("Шаг 3 из 3");
    a.ui.heading(
        a.athlete()
            ? "Профиль спортсмена"
            : a.role.equals("trainer") ? "Профиль тренера" : "Профиль площадки");
    a.ui.label("Заполните то, что хотите. Дополнить профиль можно в настройках.");
    a.ui.soft("Завершить позже", this::finish);
    if (a.athlete()) {
      levelCard();
      new ProfileChoices(a, true).draw(true);
      new ProfileChoices(a, false).draw(true);
    } else {
      int id = a.workingId();
      a.ui.section("Публичный профиль");
      a.ui.menu(
          R.drawable.ic_edit,
          a.providerName(id),
          a.role.equals("venue") ? "Изменить название" : "Изменить имя",
          () -> ProfileFields.edit(a, id, true));
      a.ui.menu(
          R.drawable.nav_profile,
          "Описание",
          p.getString("about." + id, "").isEmpty()
              ? "Добавить описание"
              : p.getString("about." + id, ""),
          () -> ProfileFields.edit(a, id, false));
    }
    a.ui.action("Готово", this::finish);
  }

  void finish() {
    p.edit().remove("setup").apply();
    a.show(Screen.HOME);
  }

  void draw() {
    a.ui.section("Личные данные");
    a.ui.label("Видны только вам. Дополнительный номер не используется для входа.");
    LinearLayout c = a.ui.panel();
    c.addView(a.editHeading("Контакты и возраст", true, 16));
    c.addView(a.text(Account.db.email(Account.id()), 14, a.muted, false));
    String phone = p.getString("contactPhone", ""), age = p.getString("age", "");
    c.addView(a.text(phone.isEmpty() ? "Добавить номер" : phone, 15, a.blue, true));
    c.addView(a.text(age.isEmpty() ? "Указать возраст" : "Возраст · " + age, 14, a.muted, false));
    c.setOnClickListener(v -> edit(false));
    if (a.athlete()) {
      LinearLayout measures = a.ui.panel();
      measures.setTag("metrics");
      measures.addView(a.editHeading("Рост и вес", true, 16));
      String h = p.getString("height", ""), w = p.getString("weight", "");
      measures.addView(
          a.text(
              (h.isEmpty() ? "—" : h) + " см   ·   " + (w.isEmpty() ? "—" : w) + " кг",
              18,
              a.ink,
              true));
      String reference = BodyIndex.summary(h, w);
      if (!reference.isEmpty()) measures.addView(a.text(reference, 14, a.muted, false));
      levelCard();
      measures.setOnClickListener(v -> edit(true));
    }
  }

  private void levelCard() {
    a.ui.menu(
        R.drawable.ic_steps,
        "Уровень подготовки",
        LEVELS[p.getInt("level", 0)],
        () ->
            new AlertDialog.Builder(a)
                .setTitle("Уровень подготовки")
                .setSingleChoiceItems(
                    LEVELS,
                    p.getInt("level", 0),
                    (d, i) -> {
                      p.edit().putInt("level", i).apply();
                      d.dismiss();
                      a.refreshSelection();
                    })
                .setNegativeButton("Отмена", null)
                .show());
  }

  private EditText field(LinearLayout form, String key, String title, int type) {
    form.addView(a.text(title, 14, a.muted, true));
    EditText e = new EditText(a);
    e.setSingleLine(true);
    e.setInputType(type);
    e.setHint("Необязательно");
    e.setText(p.getString(key, ""));
    e.setContentDescription(title);
    e.setMinHeight(a.dp(48));
    form.addView(e);
    return e;
  }

  private String value(EditText e) {
    return e.getText().toString().trim().replace(',', '.');
  }

  private boolean number(EditText e, double max) {
    String v = value(e);
    if (v.isEmpty()) return true;
    try {
      double n = Double.parseDouble(v);
      if (n > 0 && n <= max) return true;
    } catch (NumberFormatException ignored) {
    }
    e.setError("Проверьте значение");
    e.requestFocus();
    return false;
  }

  private void edit(boolean physical) {
    ScrollView scroll = new ScrollView(a);
    LinearLayout form = a.column();
    form.setPadding(a.dp(20), a.dp(12), a.dp(20), 0);
    scroll.addView(form);
    int decimal = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
    EditText one =
        physical
            ? field(form, "height", "Рост, см", decimal)
            : field(form, "contactPhone", "Дополнительный номер", InputType.TYPE_CLASS_PHONE);
    EditText two =
        physical
            ? field(form, "weight", "Вес, кг", decimal)
            : field(form, "age", "Возраст, лет", InputType.TYPE_CLASS_NUMBER);
    AlertDialog d =
        new AlertDialog.Builder(a)
            .setTitle(physical ? "Данные спортсмена" : "Контакты и возраст")
            .setView(scroll)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", null)
            .show();
    d.getButton(-1)
        .setOnClickListener(
            v -> {
              var e = p.edit();
              if (physical) {
                if (!number(one, 300) || !number(two, 1000)) return;
                e.putString("height", value(one)).putString("weight", value(two));
              } else {
                String raw = value(one), n = Identity.phone(raw);
                if (!raw.isEmpty() && (n.isEmpty() || n.equals(Account.db.email(Account.id())))) {
                  one.setError("Укажите другой номер с кодом страны");
                  return;
                }
                if (!number(two, 130)) return;
                e.putString("contactPhone", n).putString("age", value(two));
              }
              e.apply();
              d.dismiss();
              a.refreshSelection();
              if (physical) {
                android.view.View metrics = a.ui.body.findViewWithTag("metrics");
                if (metrics != null)
                  metrics.post(
                      () ->
                          metrics.requestRectangleOnScreen(
                              new android.graphics.Rect(
                                  0, 0, metrics.getWidth(), metrics.getHeight() + a.dp(12)),
                              true));
              }
            });
  }
}

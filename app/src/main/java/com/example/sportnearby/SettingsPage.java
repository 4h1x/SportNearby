package com.example.sportnearby;

import static com.example.sportnearby.VenueCatalog.*;

import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import java.util.ArrayList;
import java.util.List;

final class SettingsPage {
  private final AthleteHomeActivity a;

  SettingsPage(AthleteHomeActivity activity) {
    a = activity;
  }

  void profile() {
    View header = a.ui.addLayout(R.layout.page_profile);
    TextView gear = header.findViewById(R.id.openSettings);
    gear.setCompoundDrawables(a.icon(R.drawable.ic_gear, 18), null, null, null);
    gear.setOnClickListener(v -> a.show(Screen.SETTINGS));
    if (a.athlete())
      a.ui.menu(
          R.drawable.heart_off,
          "Избранное",
          "Тренеры и площадки · " + a.saved.ids().size(),
          () -> a.show(Screen.SAVED));
    profileDetails(false);
  }

  private void profileDetails(boolean edit) {
    if (a.athlete()) new AthleteProfile(a).draw(edit);
    else {
      new ProviderProfile(a).draw(a.workingId(), edit);
    }
  }

  private void chooseWorking() {
    List<Integer> ids = new ArrayList<>();
    if (a.role.equals("trainer")) {
      for (int i = 0; i < COACHES.length; i++) ids.add(i);
    } else for (Site s : SITES) if (!s.openAccess()) ids.add(s.id);
    String[] names = new String[ids.size()];
    for (int i = 0; i < names.length; i++) names[i] = a.providerName(ids.get(i));
    new AlertDialog.Builder(a)
        .setTitle("Рабочий профиль")
        .setSingleChoiceItems(
            names,
            ids.indexOf(a.workingId()),
            (d, i) -> {
              a.prefs.edit().putInt("working." + a.role, ids.get(i)).apply();
              d.dismiss();
              a.show(Screen.SETTINGS);
            })
        .setNegativeButton("Отмена", null)
        .show();
  }

  void draw() {
    View header = a.ui.addLayout(R.layout.page_settings);
    header.findViewById(R.id.back).setOnClickListener(v -> a.show(Screen.PROFILE));
    boolean trainer = a.role.equals("trainer");
    View working = header.findViewById(R.id.workingProfile);
    View documents = header.findViewById(R.id.documents);
    View hours = header.findViewById(R.id.hours);
    if (a.athlete()) {
      working.setVisibility(View.GONE);
      documents.setVisibility(View.GONE);
    } else {
      a.ui.bindMenu(
          working,
          R.drawable.ic_role,
          "Рабочий профиль",
          a.providerName(a.workingId()),
          this::chooseWorking);
      a.ui.bindMenu(
          documents,
          R.drawable.ic_shield,
          "Документы",
          "Сертификаты, даты и файлы",
          () -> a.show(Screen.DOCUMENTS));
    }
    if (trainer) {
      a.ui.bindMenu(
          hours,
          R.drawable.nav_schedule,
          "Рабочий график",
          "Площадки, дни и время",
          () -> a.show(Screen.HOURS));
    } else {
      hours.setVisibility(View.GONE);
    }
    String profileHint =
        a.athlete()
            ? "Рост, вес, контакты, цели и график"
            : trainer ? "Фото, имя и описание" : "Фото, название и описание";
    a.ui.bindMenu(
        header.findViewById(R.id.editProfile),
        R.drawable.nav_profile,
        "Профиль",
        profileHint,
        () -> a.show(Screen.EDIT_PROFILE));
    a.ui.bindMenu(
        header.findViewById(R.id.security),
        R.drawable.ic_shield,
        "Безопасность",
        "Логин, пароль и PIN-код",
        () -> a.show(Screen.SECURITY));
    a.ui.bindMenu(
        header.findViewById(R.id.design),
        R.drawable.ic_palette,
        "Дизайн",
        "Темы и зимнее оформление",
        () -> a.show(Screen.DESIGN));
    a.ui.bindMenu(
        header.findViewById(R.id.notifications),
        R.drawable.ic_bell,
        "Уведомления",
        "Заявки и напоминания",
        () -> a.show(Screen.NOTIFICATIONS));
    a.ui.section("Аккаунт");
    a.ui.menu(
        R.drawable.ic_role,
        "Сменить роль",
        a.athlete() ? "Спортсмен" : a.role.equals("trainer") ? "Тренер" : "Площадка",
        a::changeRole);
    a.ui.link("Выйти из аккаунта", () -> Account.logout(a));
  }

  void security() {
    a.ui.subpage("Безопасность");
    a.ui.menu(
        R.drawable.ic_edit,
        "Изменить логин",
        Account.db.email(Account.id()),
        () -> CredentialEditor.open(a, true));
    a.ui.menu(
        R.drawable.ic_shield,
        "Изменить пароль",
        "Вход по почте или телефону",
        () -> CredentialEditor.open(a, false));
    a.ui.section("PIN-код приложения");
    if (PinDialog.enabled(a.prefs)) {
      a.ui.label("PIN-код при запуске и после сворачивания");
      a.ui.soft("Изменить PIN-код", () -> a.openPin(PinDialog.CHANGE));
      a.ui.link("Отключить PIN-код", () -> a.openPin(PinDialog.REMOVE));
    } else {
      a.ui.label("Четыре цифры для входа в приложение");
      a.ui.soft("Установить PIN-код", () -> a.openPin(PinDialog.SET));
    }
  }

  void editProfile() {
    a.ui.subpage("Профиль");
    profileDetails(true);
    if (!a.athlete()) new PrivateProfile(a).draw();
  }
}

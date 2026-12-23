package com.example.sportnearby;

import android.text.InputType;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;

final class CredentialEditor {
  private static EditText input(
      AthleteHomeActivity a, LinearLayout form, String hint, boolean secret) {
    EditText field = new EditText(a);
    field.setHint(hint);
    field.setSingleLine(true);
    field.setInputType(
        InputType.TYPE_CLASS_TEXT
            | (secret
                ? InputType.TYPE_TEXT_VARIATION_PASSWORD
                : InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS));
    field.setSaveEnabled(false);
    field.setMinHeight(a.dp(54));
    field.setTextSize(16);
    form.addView(field);
    return field;
  }

  static void open(AthleteHomeActivity a, boolean email) {
    String uid = Account.id();
    ScrollView scroll = new ScrollView(a);
    LinearLayout form = a.column();
    form.setPadding(a.dp(22), a.dp(12), a.dp(22), 0);
    scroll.addView(form);
    EditText current = input(a, form, "Текущий пароль", true);
    EditText next = input(a, form, email ? "Новая почта или телефон" : "Новый пароль", !email);
    EditText again = email ? null : input(a, form, "Повторите пароль", true);
    TextView message =
        a.text(
            email
                ? "Для входа подойдёт почта или телефон. Дополнительный номер остаётся в профиле."
                : "Минимум 6 символов",
            14,
            a.muted,
            false);
    form.addView(message);
    AlertDialog d =
        new AlertDialog.Builder(a)
            .setTitle(email ? "Изменить логин" : "Изменить пароль")
            .setView(scroll)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", null)
            .create();
    d.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
    d.show();
    d.getButton(-1)
        .setOnClickListener(
            v -> {
              String before = current.getText().toString();
              String value = email ? next.getText().toString().trim() : next.getText().toString();
              if (before.isEmpty()) {
                current.setError("Введите текущий пароль");
                return;
              }
              if (email && !Identity.valid(value)) {
                next.setError("Проверьте почту или номер телефона");
                return;
              }
              if (email && Identity.login(value).equals(Account.db.email(uid))) {
                next.setError("Введите другой логин");
                return;
              }
              if (!email) {
                if (value.length() < 6) {
                  next.setError("Минимум 6 символов");
                  return;
                }
                if (value.equals(before)) {
                  next.setError("Введите другой пароль");
                  return;
                }
                if (!value.equals(again.getText().toString())) {
                  again.setError("Пароли не совпадают");
                  return;
                }
              }
              d.setCancelable(false);
              for (int i = 0; i < form.getChildCount(); i++) form.getChildAt(i).setEnabled(false);
              d.getButton(-1).setEnabled(false);
              d.getButton(-2).setEnabled(false);
              message.setText("Проверяем пароль…");
              Account.queue.execute(
                  () -> {
                    String error = null;
                    try {
                      if (!Account.db.updateLogin(uid, before, email, value))
                        error = "Неверный текущий пароль";
                    } catch (android.database.sqlite.SQLiteConstraintException ex) {
                      error = "Этот логин уже занят";
                    } catch (Exception ex) {
                      error = "Не удалось сохранить изменения";
                    }
                    String feedback = error;
                    a.runOnUiThread(
                        () -> {
                          if (a.isDestroyed() || a.isFinishing() || !uid.equals(Account.id()))
                            return;
                          if (feedback == null) {
                            if (email
                                && Identity.login(value)
                                    .equals(a.prefs.getString("contactPhone", "")))
                              a.prefs.edit().remove("contactPhone").apply();
                            d.dismiss();
                            if (a.screen == Screen.SECURITY) a.show(Screen.SECURITY);
                            Toast.makeText(
                                    a,
                                    email ? "Логин изменён" : "Пароль изменён",
                                    Toast.LENGTH_SHORT)
                                .show();
                          } else {
                            for (int i = 0; i < form.getChildCount(); i++)
                              form.getChildAt(i).setEnabled(true);
                            d.setCancelable(true);
                            d.getButton(-1).setEnabled(true);
                            d.getButton(-2).setEnabled(true);
                            message.setText(feedback);
                            message.setTextColor(a.sportColor(R.attr.sportInk));
                          }
                        });
                  });
            });
  }
}

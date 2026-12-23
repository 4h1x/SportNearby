package com.example.sportnearby;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Build;
import android.util.Base64;
import android.view.*;
import android.widget.*;
import java.security.MessageDigest;

final class PinDialog extends Dialog {
  static final int UNLOCK = 0, SET = 1, CHANGE = 2, REMOVE = 3;
  private final ProtectedActivity a;
  private final int mode;
  private final String uid = Account.id();
  private final SharedPreferences p;
  private final TextView title, dots, message;
  private String digits = "", first;
  private boolean checking, busy;

  static boolean enabled(SharedPreferences p) {
    return p.contains("pinHash");
  }

  private int dp(int n) {
    return Math.round(n * a.getResources().getDisplayMetrics().density);
  }

  private TextView label(String name, int size, int color) {
    TextView t = new TextView(a);
    t.setText(name);
    t.setTextSize(size);
    t.setTextColor(a.sportColor(color));
    t.setGravity(Gravity.CENTER);
    return t;
  }

  PinDialog(ProtectedActivity activity, int action) {
    super(activity, android.R.style.Theme_Material_Light_NoActionBar);
    a = activity;
    mode = action;
    p = Account.prefs(a);
    checking = mode != SET;
    setCancelable(mode != UNLOCK);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    ScrollView scroll = new ScrollView(a);
    scroll.setFillViewport(true);
    scroll.setBackgroundColor(a.sportColor(R.attr.sportBackground));
    LinearLayout box = new LinearLayout(a);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setGravity(Gravity.CENTER);
    box.setPadding(dp(12), dp(40), dp(12), dp(36));
    scroll.addView(box);
    ImageView logo = new ImageView(a);
    logo.setImageResource(R.drawable.fig_logo);
    logo.setColorFilter(a.sportColor(R.attr.sportInk));
    box.addView(logo, dp(62), dp(62));
    title = label("", 23, R.attr.sportInk);
    title.setTypeface(null, Typeface.BOLD);
    box.addView(title, -1, dp(56));
    dots = label("", 26, R.attr.sportAccent);
    box.addView(dots, -1, dp(42));
    message = label("", 14, R.attr.sportMuted);
    box.addView(message, -1, dp(46));
    for (int r = 0; r < 4; r++) {
      LinearLayout row = new LinearLayout(a);
      row.setGravity(Gravity.CENTER);
      box.addView(row, -1, -2);
      for (int c = 0; c < 3; c++) {
        int n = r * 3 + c + 1;
        String key = n == 10 ? "" : n == 11 ? "0" : n == 12 ? "⌫" : String.valueOf(n);
        TextView t = label(key, 26, R.attr.sportInk);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(68), dp(64));
        lp.setMargins(dp(10), dp(5), dp(10), dp(5));
        row.addView(t, lp);
        if (n == 10) continue;
        android.graphics.drawable.GradientDrawable shape =
            new android.graphics.drawable.GradientDrawable();
        shape.setColor(a.sportColor(R.attr.sportSurface));
        shape.setCornerRadius(dp(32));
        shape.setStroke(dp(1), a.sportColor(R.attr.sportBorder));
        t.setBackground(
            new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(
                    androidx.core.graphics.ColorUtils.setAlphaComponent(
                        a.sportColor(R.attr.sportAccent), 58)),
                shape,
                null));
        if (n == 12) t.setContentDescription("Стереть цифру");
        t.setOnClickListener(v -> press(key));
      }
    }
    TextView back =
        label(
            mode == UNLOCK ? "Сбросить PIN через вход по паролю" : "Отмена",
            15,
            R.attr.sportAccent);
    box.addView(back, -1, dp(54));
    back.setOnClickListener(
        v -> {
          if (busy) return;
          if (mode == UNLOCK) {
            p.edit().putBoolean("resetAfterLogin", true).apply();
            Account.logout(a);
          } else dismiss();
        });
    setContentView(scroll);
    update();
  }

  @Override
  public void show() {
    super.show();
    getWindow().setLayout(-1, -1);
  }

  private void update() {
    title.setText(
        checking
            ? (mode == UNLOCK ? "Введите PIN-код" : "Текущий PIN-код")
            : first == null ? "Придумайте PIN-код" : "Повторите PIN-код");
    StringBuilder s = new StringBuilder();
    for (int i = 0; i < 4; i++) s.append(i < digits.length() ? "●  " : "○  ");
    dots.setText(s.toString().trim());
    dots.setContentDescription("Введено цифр: " + digits.length());
  }

  private void press(String key) {
    if (busy) return;
    if (checking && p.getLong("pinWait", 0) > System.currentTimeMillis()) {
      long seconds = (p.getLong("pinWait", 0) - System.currentTimeMillis()) / 1000 + 1;
      message.setText(a.getString(R.string.pin_wait, seconds));
      return;
    }
    message.setText("");
    if (key.equals("⌫")) {
      if (!digits.isEmpty()) digits = digits.substring(0, digits.length() - 1);
      update();
      return;
    }
    digits += key;
    update();
    if (digits.length() != 4) return;
    String code = digits;
    digits = "";
    if (!checking && first == null) {
      first = code;
      update();
      return;
    }
    if (!checking && !code.equals(first)) {
      first = null;
      update();
      message.setText("Коды не совпали. Начните заново");
      return;
    }
    busy = true;
    message.setText(checking ? "Проверяем…" : "Сохраняем…");
    boolean verify = checking;
    Account.queue.execute(
        () -> {
          try {
            String alg =
                verify
                    ? p.getString("pinAlg", "")
                    : Build.VERSION.SDK_INT >= 26 ? "PBKDF2WithHmacSHA256" : "PBKDF2WithHmacSHA1";
            byte[] salt = verify ? Base64.decode(p.getString("pinSalt", ""), 0) : Password.salt();
            byte[] hash = Password.derive(code, salt, alg);
            boolean valid =
                !verify
                    || MessageDigest.isEqual(hash, Base64.decode(p.getString("pinHash", ""), 0));
            a.runOnUiThread(
                () -> {
                  if (!isShowing() || !uid.equals(Account.id())) return;
                  busy = false;
                  update();
                  if (!valid) {
                    int tries = p.getInt("pinFails", 0) + 1;
                    p.edit()
                        .putInt("pinFails", tries % 5)
                        .putLong("pinWait", tries >= 5 ? System.currentTimeMillis() + 30000 : 0)
                        .apply();
                    message.setText(
                        tries >= 5 ? "Слишком много попыток. Подождите 30 с" : "Неверный PIN-код");
                    return;
                  }
                  SharedPreferences.Editor edit = p.edit().remove("pinFails").remove("pinWait");
                  if (verify && mode == CHANGE) {
                    edit.apply();
                    checking = false;
                    message.setText("");
                    update();
                    return;
                  }
                  if (mode == REMOVE) edit.remove("pinSalt").remove("pinAlg").remove("pinHash");
                  else if (!verify)
                    edit.putString("pinSalt", Base64.encodeToString(salt, 2))
                        .putString("pinAlg", alg)
                        .putString("pinHash", Base64.encodeToString(hash, 2));
                  edit.apply();
                  ProtectedActivity.verified = uid;
                  dismiss();
                  a.protectPreview();
                  if (mode != UNLOCK && a instanceof AthleteHomeActivity)
                    ((AthleteHomeActivity) a).show(Screen.SECURITY);
                });
          } catch (Exception e) {
            a.runOnUiThread(
                () -> {
                  busy = false;
                  update();
                  message.setText("Ошибка проверки. Попробуйте ещё раз");
                });
          }
        });
  }
}

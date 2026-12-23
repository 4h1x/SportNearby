package com.example.sportnearby;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.ColorUtils;

final class DesignPage {
  private final AthleteHomeActivity a;

  DesignPage(AthleteHomeActivity a) {
    this.a = a;
  }

  void draw() {
    a.ui.subpage("Дизайн");
    a.ui.menu(
        R.drawable.ic_palette, "Темы", Appearance.current(a).title, () -> a.show(Screen.THEMES));
    a.ui.section("Зимнее оформление");
    LinearLayout box = a.ui.panel();
    box.setPadding(a.dp(16), a.dp(4), a.dp(16), a.dp(4));
    toggle(box, "Падающий снег", "snow");
    toggle(box, "Новогодний фон", "winter");
    toggle(box, "Шапка на аватарке", "hat");
  }

  static SwitchCompat switchRow(AthleteHomeActivity a, String title) {
    SwitchCompat row = new SwitchCompat(a);
    row.setText(title);
    row.setTextSize(16);
    row.setTextColor(a.ink);
    row.setSwitchPadding(a.dp(12));
    row.setSwitchMinWidth(a.dp(44));
    row.setMinimumHeight(a.dp(60));
    row.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
    row.setShowText(false);
    int[][] states = {{android.R.attr.state_checked}, {}};
    row.setTrackTintList(
        new ColorStateList(
            states,
            new int[] {
              ColorUtils.setAlphaComponent(a.blue, 112), ColorUtils.setAlphaComponent(a.muted, 85)
            }));
    row.setThumbTintList(new ColorStateList(states, new int[] {a.blue, Color.rgb(247, 248, 250)}));
    return row;
  }

  private void toggle(LinearLayout box, String title, String key) {
    if (box.getChildCount() > 0) {
      View line = new View(a);
      line.setBackgroundColor(a.sportColor(R.attr.sportBorder));
      box.addView(line, -1, a.dp(1));
    }
    SwitchCompat row = switchRow(a, title);
    row.setChecked(a.prefs.getBoolean(key, false));
    box.addView(row, -1, -2);
    row.setOnCheckedChangeListener(
        (v, on) -> {
          a.prefs.edit().putBoolean(key, on).apply();
          if (!key.equals("hat")) Winter.update(a);
        });
  }

  void themes() {
    a.ui.link("‹ Дизайн", () -> a.show(Screen.DESIGN));
    a.ui.heading("Темы");
    for (Appearance theme : Appearance.values()) {
      boolean active = theme == Appearance.current(a);
      LinearLayout box = a.ui.panel(), row = a.row();
      box.setPadding(a.dp(12), a.dp(12), a.dp(12), a.dp(12));
      if (active) {
        GradientDrawable bg = a.shape(a.surface, 20);
        bg.setStroke(a.dp(2), a.blue);
        box.setBackground(bg);
      }
      box.addView(row);
      row.addView(new Preview(a, theme), a.dp(84), a.dp(76));
      LinearLayout labels = a.column();
      labels.setPadding(a.dp(14), 0, a.dp(4), 0);
      row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
      labels.addView(a.text(theme.title, 16, a.ink, true));
      LinearLayout colors = a.row();
      labels.addView(colors);
      for (int color : new int[] {theme.accent, theme.background, theme.ink}) {
        View circle = new View(a);
        GradientDrawable dot = a.shape(color, 10);
        dot.setStroke(a.dp(1), ColorUtils.setAlphaComponent(a.ink, 30));
        circle.setBackground(dot);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(a.dp(16), a.dp(16));
        lp.setMarginEnd(a.dp(5));
        colors.addView(circle, lp);
      }
      RadioButton radio = new RadioButton(a);
      radio.setButtonTintList(ColorStateList.valueOf(active ? a.blue : a.muted));
      radio.setClickable(false);
      radio.setFocusable(false);
      radio.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      radio.setChecked(active);
      row.addView(radio);
      box.setSelected(active);
      box.setContentDescription(theme.title);
      box.setOnClickListener(v -> theme.select(a));
    }
  }

  // Miniature of the home page, painted in the candidate palette.
  private static class Preview extends View {
    private final Appearance palette;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    Preview(AthleteHomeActivity a, Appearance palette) {
      super(a);
      this.palette = palette;
    }

    void rect(Canvas canvas, int color, float x, float y, float width, float height, float r) {
      p.setColor(color);
      canvas.drawRoundRect(x, y, x + width, y + height, r, r, p);
    }

    @Override
    protected void onDraw(Canvas c) {
      c.scale(getWidth() / 84f, getHeight() / 76f);
      rect(c, palette.background, 0, 0, 84, 76, 12);
      rect(c, palette.ink, 9, 11, 30, 4, 2);
      rect(c, ColorUtils.setAlphaComponent(palette.ink, 95), 9, 19, 19, 3, 2);
      rect(c, palette.accent, 62, 9, 13, 13, 7);
      rect(c, palette.surface, 8, 29, 68, 22, 6);
      rect(c, palette.accent, 13, 35, 10, 10, 5);
      rect(c, palette.ink, 28, 36, 23, 3, 2);
      rect(c, ColorUtils.setAlphaComponent(palette.ink, 95), 28, 42, 37, 2, 1);
      rect(c, palette.accent, 8, 56, 68, 12, 6);
      rect(c, palette.surface, 31, 61, 22, 2, 1);
    }
  }
}

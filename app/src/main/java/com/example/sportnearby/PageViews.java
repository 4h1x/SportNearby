package com.example.sportnearby;

import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.IntConsumer;

final class PageViews {
  private final AthleteHomeActivity a;
  final LinearLayout body;

  PageViews(AthleteHomeActivity activity, LinearLayout parent) {
    a = activity;
    body = parent;
  }

  View addLayout(@androidx.annotation.LayoutRes int layout) {
    View view = a.getLayoutInflater().inflate(layout, body, false);
    body.addView(view);
    return view;
  }

  void label(String s) {
    body.addView(a.text(s, 14, a.muted, false));
  }

  void heading(String s) {
    body.addView(a.text(s, 23, a.ink, true));
  }

  void gap() {
    body.addView(new View(a), new LinearLayout.LayoutParams(1, a.dp(12)));
  }

  void action(String s, Runnable run) {
    TextView t = a.text(s, 15, a.sportColor(R.attr.sportOnButton), true);
    t.setGravity(Gravity.CENTER);
    t.setBackground(a.shape(a.button, 14));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, a.dp(52));
    p.topMargin = a.dp(10);
    body.addView(t, p);
    t.setOnClickListener(v -> run.run());
  }

  void link(String s, Runnable run) {
    TextView t = a.text(s, 15, a.blue, true);
    t.setPadding(a.dp(8), a.dp(14), a.dp(8), a.dp(14));
    body.addView(t);
    t.setOnClickListener(v -> run.run());
  }

  void emptyCard(String title, String detail) {
    LinearLayout c = a.column();
    c.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(12));
    c.setBackground(a.shape(a.surface, 16));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.topMargin = a.dp(10);
    body.addView(c, p);
    c.addView(a.text(title, 18, a.ink, true));
    c.addView(a.text(detail, 14, a.muted, false));
  }

  LinearLayout panel() {
    LinearLayout c = a.column();
    c.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(14));
    c.setBackgroundResource(R.drawable.panel_background);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.topMargin = a.dp(12);
    body.addView(c, lp);
    return c;
  }

  void header(String title, String sub, int image) {
    LinearLayout r = a.row();
    LinearLayout c = a.column();
    r.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
    c.addView(a.text(title, 24, a.ink, true));
    c.addView(a.text(sub, 12, a.muted, false));
    a.avatar(r, image, 52);
    body.addView(r);
  }

  TextView section(String title) {
    TextView t = a.text(title, 18, a.ink, true);
    t.setPadding(0, a.dp(18), 0, a.dp(2));
    body.addView(t);
    return t;
  }

  void soft(String title, Runnable run) {
    TextView t = a.text(title, 15, a.blue, true);
    t.setGravity(Gravity.CENTER);
    t.setBackground(a.shape(a.sportColor(R.attr.sportSelected), 14));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, a.dp(52));
    lp.topMargin = a.dp(14);
    body.addView(t, lp);
    t.setOnClickListener(v -> run.run());
  }

  void options(String[] items, int selected, IntConsumer click) {
    LinearLayout r = a.row();
    gap();
    body.addView(r);
    for (int i = 0; i < items.length; i++) {
      int index = i;
      boolean on = i == selected;
      TextView t = a.text(items[i], 13, on ? a.sportColor(R.attr.sportOnButton) : a.ink, true);
      t.setBackground(a.shape(on ? a.button : a.surface, 13));
      t.setGravity(Gravity.CENTER);
      t.setSelected(on);
      t.setMinimumHeight(a.dp(48));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
      if (i > 0) lp.leftMargin = a.dp(6);
      r.addView(t, lp);
      t.setOnClickListener(v -> click.accept(index));
    }
  }

  void bookingRow(
      LinearLayout parent,
      int photo,
      String title,
      String detail,
      int detailColor,
      String actionLabel,
      Runnable action) {
    LinearLayout row = a.row();
    parent.addView(row);
    a.avatar(row, photo, 48);
    LinearLayout info = a.column();
    info.setPadding(a.dp(12), 0, a.dp(6), 0);
    row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
    info.addView(a.text(title, 16, a.ink, true));
    info.addView(a.text(detail, 13, detailColor, false));
    if (action == null) return;
    ImageView arrow = new ImageView(a);
    arrow.setImageDrawable(a.icon(R.drawable.ic_next, 20));
    row.addView(arrow, a.dp(20), a.dp(20));
    row.setContentDescription(actionLabel + ", " + title + ", " + detail);
    row.setFocusable(true);
    row.setOnClickListener(v -> action.run());
  }

  void subpage(String title) {
    link("‹ Настройки", () -> a.show(Screen.SETTINGS));
    heading(title);
  }

  void menu(int drawable, String title, String hint, Runnable action) {
    bindMenu(addLayout(R.layout.item_menu), drawable, title, hint, action);
  }

  void bindMenu(View card, int drawable, String title, String hint, Runnable action) {
    ImageView symbol = card.findViewById(R.id.menuIcon);
    symbol.setImageDrawable(a.icon(drawable, 22));
    symbol.setBackground(a.shape(a.sportColor(R.attr.sportSelected), 13));
    TextView name = card.findViewById(R.id.menuTitle);
    TextView description = card.findViewById(R.id.menuHint);
    name.setText(title);
    description.setText(hint);
    ImageView arrow = card.findViewById(R.id.menuArrow);
    arrow.setImageDrawable(a.icon(R.drawable.ic_next, 18));
    card.setOnClickListener(v -> action.run());
  }

  void infoLine(LinearLayout parent, String label, String value, boolean total) {
    LinearLayout r = a.row();
    r.addView(
        a.text(label, total ? 17 : 14, total ? a.ink : a.muted, total),
        new LinearLayout.LayoutParams(0, -2, 1));
    r.addView(a.text(value, total ? 21 : 15, a.ink, true));
    parent.addView(r);
  }
}

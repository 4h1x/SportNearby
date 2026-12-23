package com.example.sportnearby;

import android.animation.ValueAnimator;
import android.graphics.Typeface;
import android.os.Build;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;

final class PageHost {
  private final AthleteHomeActivity a;
  private final FrameLayout pages;
  private final FrameLayout bar;
  private final LinearLayout row;
  private final View indicator;
  private final List<Screen> keys = new ArrayList<>();
  private int selected = -1;
  private View outgoing;
  private final PathInterpolator ease = new PathInterpolator(.2f, 0f, .12f, 1f);

  PageHost(AthleteHomeActivity activity) {
    a = activity;
    pages = a.root.findViewById(R.id.pages);
    bar = a.root.findViewById(R.id.bottomBar);
    indicator = a.root.findViewById(R.id.tabIndicator);
    indicator.setBackground(a.shape(a.sportColor(R.attr.sportSelected), 18));
    row = a.root.findViewById(R.id.tabRow);
    item(Screen.HOME, R.string.tab_home, R.drawable.nav_home);
    if (a.athlete()) {
      item(Screen.SEARCH, R.string.tab_search, R.drawable.nav_search);
      item(Screen.MAP, R.string.map_title, R.drawable.nav_map);
    } else {
      int title = a.role.equals("trainer") ? R.string.tab_requests : R.string.tab_reservations;
      item(Screen.REQUESTS, title, R.drawable.nav_requests);
    }
    item(Screen.SCHEDULE, R.string.schedule, R.drawable.nav_schedule);
    item(Screen.PROFILE, R.string.profile, R.drawable.nav_profile);
    bar.addOnLayoutChangeListener(
        (v, l, t, r, b, ol, ot, or, ob) -> {
          if (selected >= 0 && r - l != or - ol) place(false);
        });
  }

  private void item(Screen key, int label, int drawable) {
    keys.add(key);
    String name = a.getString(label);
    LinearLayout cell = a.column();
    cell.setGravity(Gravity.CENTER_HORIZONTAL);
    cell.setPadding(0, a.dp(11), 0, 0);
    cell.setContentDescription(name);
    cell.setFocusable(true);
    ImageView icon = new ImageView(a);
    icon.setImageResource(drawable);
    cell.addView(icon, a.dp(24), a.dp(24));
    TextView text = a.text(name, 11, a.muted, false);
    text.setSingleLine(true);
    text.setGravity(Gravity.CENTER);
    text.setPadding(0, a.dp(4), 0, 0);
    androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
        text, 8, 11, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    cell.addView(text, -1, a.dp(27));
    row.addView(cell, new LinearLayout.LayoutParams(0, -1, 1));
    cell.setOnClickListener(
        v -> {
          if (key == Screen.SCHEDULE) a.schedule.resetHistory();
          a.show(key);
        });
  }

  private void place(boolean animate) {
    View target = row.getChildAt(selected);
    float end = target.getLeft() + (target.getWidth() - indicator.getWidth()) / 2f;
    indicator.animate().cancel();
    if (animate)
      indicator.animate().translationX(end).setInterpolator(ease).setDuration(290).start();
    else indicator.setTranslationX(end);
  }

  private int bottomInset;

  void setBottomInset(int inset) {
    bottomInset = inset;
    bar.setPadding(0, 0, 0, inset);
    ViewGroup.LayoutParams lp = bar.getLayoutParams();
    lp.height = a.dp(66) + inset;
    bar.setLayoutParams(lp);
    pages.setPadding(0, 0, 0, selected < 0 ? inset : 0);
  }

  private void select(int next, boolean animate) {
    bar.setVisibility(next < 0 ? View.GONE : View.VISIBLE);
    int last = selected;
    selected = next;
    pages.setPadding(0, 0, 0, next < 0 ? bottomInset : 0);
    if (next < 0) return;
    if (last == next) return;
    boolean slide = animate && last >= 0;
    place(slide);
    for (int i = 0; i < keys.size(); i++) {
      LinearLayout cell = (LinearLayout) row.getChildAt(i);
      ImageView icon = (ImageView) cell.getChildAt(0);
      TextView title = (TextView) cell.getChildAt(1);
      boolean on = i == selected;
      int color = on ? a.blue : a.muted;
      cell.setSelected(on);
      icon.setColorFilter(color);
      title.setTextColor(color);
      title.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
      icon.animate().cancel();
      float end = on ? 1.06f : .93f;
      if (slide && (on || i == last)) {
        if (on) icon.setTranslationY(a.dp(3));
        icon.animate()
            .scaleX(end)
            .scaleY(end)
            .translationY(0)
            .setDuration(245)
            .setInterpolator(ease)
            .start();
      } else {
        icon.setTranslationY(0);
        icon.setScaleX(end);
        icon.setScaleY(end);
      }
    }
  }

  private int index(Screen page) {
    return keys.indexOf(page.tab());
  }

  private void clearOutgoing() {
    if (outgoing == null) return;
    outgoing.animate().cancel();
    pages.getOverlay().remove(outgoing);
    outgoing = null;
  }

  void display(ScrollView page, Screen from, Screen to) {
    clearOutgoing();
    View old = pages.getChildAt(0);
    boolean animate =
        old != null
            && old.isLaidOut()
            && from != to
            && (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled());
    int prev = index(from), next = index(to);
    boolean tabs = prev >= 0 && next >= 0 && prev != next;
    int direction = tabs ? (next > prev ? 1 : -1) : (to.depth() < from.depth() ? -1 : 1);
    select(next, animate);
    if (old != null) {
      old.animate().cancel();
      pages.removeView(old);
    }
    pages.addView(page, -1, -1);
    if (!animate) return;
    // The old page fades on a visual overlay and cannot receive another tap.
    outgoing = old;
    pages.getOverlay().add(old);
    old.animate()
        .alpha(0)
        .translationX(-a.dp(18) * direction)
        .setDuration(135)
        .setInterpolator(ease)
        .withEndAction(
            () -> {
              if (outgoing == old) {
                pages.getOverlay().remove(old);
                outgoing = null;
              }
            })
        .start();
    page.setAlpha(.16f);
    page.setTranslationX(direction * a.dp(tabs ? 26 : 38));
    page.animate()
        .alpha(1)
        .translationX(0)
        .setInterpolator(ease)
        .setDuration(tabs ? 245 : 280)
        .start();
  }
}

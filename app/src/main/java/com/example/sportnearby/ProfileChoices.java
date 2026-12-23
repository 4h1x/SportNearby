package com.example.sportnearby;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.core.graphics.ColorUtils;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.ChipGroup;
import java.util.*;

final class ProfileChoices {
  private final AthleteHomeActivity a;
  private final String key, title;
  private final String[] items;
  private final boolean sports;

  ProfileChoices(AthleteHomeActivity a, boolean sports) {
    this.a = a;
    this.sports = sports;
    title = sports ? "Любимые виды спорта" : "Цели";
    key = sports ? "favorites" : "goals";
    items = sports ? AthleteProfile.sports : AthleteProfile.goals;
  }

  private String label(int i) {
    return sports ? ProfileFields.icons[i] + "  " + items[i] : items[i];
  }

  private ChipGroup group() {
    ChipGroup wrap = new ChipGroup(a);
    wrap.setChipSpacingHorizontal(a.dp(7));
    wrap.setChipSpacingVertical(a.dp(8));
    wrap.setPadding(0, a.dp(7), 0, a.dp(3));
    return wrap;
  }

  void draw(boolean edit) {
    LinearLayout box = a.ui.panel();
    box.addView(a.editHeading(title, edit, 17));
    Set<String> selected = a.prefs.getStringSet(key, Collections.emptySet());
    if (selected.isEmpty()) {
      box.addView(
          a.text(
              edit ? (sports ? "Выбрать виды спорта" : "Выбрать цели") : "Пока не выбрано",
              15,
              edit ? a.blue : a.muted,
              edit));
    } else {
      ChipGroup wrap = group();
      box.addView(wrap);
      for (int i = 0; i < items.length; i++) {
        if (!selected.contains(items[i])) continue;
        TextView text = a.text(label(i), 14, a.ink, false);
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.setGravity(Gravity.CENTER_VERTICAL);
        text.setPadding(a.dp(11), a.dp(8), a.dp(11), a.dp(8));
        text.setBackground(a.shape(sports ? a.bg : a.sportColor(R.attr.sportSelected), 12));
        wrap.addView(text, new ChipGroup.LayoutParams(-2, -2));
      }
    }
    if (edit) box.setOnClickListener(v -> choose(selected));
  }

  private void style(ToggleButton option, boolean checked) {
    GradientDrawable bg = a.shape(checked ? a.sportColor(R.attr.sportSelected) : a.surface, 16);
    bg.setStroke(a.dp(1), checked ? a.blue : a.sportColor(R.attr.sportBorder));
    option.setBackground(bg);
    option.setPadding(a.dp(14), a.dp(10), a.dp(14), a.dp(10));
    option.setTextColor(checked ? a.blue : a.ink);
  }

  private void choose(Set<String> selected) {
    BottomSheetDialog sheet = new BottomSheetDialog(a);
    ScrollView scroll = new ScrollView(a);
    LinearLayout content = a.column();
    content.setBackground(a.shape(a.surface, 24));
    content.setPadding(a.dp(20), a.dp(12), a.dp(20), a.dp(24));
    scroll.addView(content);
    View handle = new View(a);
    handle.setBackground(a.shape(ColorUtils.setAlphaComponent(a.muted, 70), 3));
    LinearLayout.LayoutParams grip = new LinearLayout.LayoutParams(a.dp(42), a.dp(4));
    grip.gravity = Gravity.CENTER_HORIZONTAL;
    grip.bottomMargin = a.dp(14);
    content.addView(handle, grip);
    content.addView(a.text(title, 21, a.ink, true));
    content.addView(a.text("Можно выбрать несколько вариантов", 14, a.muted, false));
    ChipGroup wrap = group();
    content.addView(wrap);
    ToggleButton[] options = new ToggleButton[items.length];
    for (int i = 0; i < items.length; i++) {
      ToggleButton option = options[i] = new ToggleButton(a);
      String text = label(i);
      option.setTextOn(text);
      option.setTextOff(text);
      option.setText(text);
      option.setAllCaps(false);
      option.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
      option.setTextSize(15);
      option.setGravity(Gravity.CENTER);
      option.setMinHeight(a.dp(48));
      option.setMinimumHeight(a.dp(48));
      option.setStateListAnimator(null);
      option.setBackgroundTintList(null);
      option.setChecked(selected.contains(items[i]));
      style(option, option.isChecked());
      option.setOnCheckedChangeListener((v, checked) -> style(option, checked));
      wrap.addView(option, new ChipGroup.LayoutParams(-2, -2));
    }
    TextView save = a.text("Сохранить", 16, a.sportColor(R.attr.sportOnButton), true);
    save.setGravity(Gravity.CENTER);
    save.setBackground(a.shape(a.button, 16));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, a.dp(52));
    lp.topMargin = a.dp(18);
    content.addView(save, lp);
    save.setOnClickListener(
        v -> {
          Set<String> values = new HashSet<>();
          for (int i = 0; i < items.length; i++) if (options[i].isChecked()) values.add(items[i]);
          a.prefs.edit().putStringSet(key, values).apply();
          sheet.dismiss();
          a.refreshSelection();
        });
    sheet.setContentView(scroll);
    sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
    sheet.show();
  }
}

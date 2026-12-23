package com.example.sportnearby;

import static com.example.sportnearby.VenueCatalog.*;

import android.view.*;
import android.widget.*;
import com.google.android.material.bottomsheet.*;
import java.util.List;
import java.util.function.*;

final class SessionPicker {
  private final AthleteHomeActivity a;
  private final BottomSheetDialog sheet;
  private final LinearLayout content, items;

  SessionPicker(AthleteHomeActivity a, String title, String detail) {
    this.a = a;
    sheet = new BottomSheetDialog(a);
    content = a.column();
    content.setBackground(a.shape(a.surface, 24));
    content.setPadding(a.dp(18), a.dp(12), a.dp(18), a.dp(28));
    View grip = new View(a);
    grip.setBackground(a.shape(a.sportColor(R.attr.sportBorder), 3));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(a.dp(44), a.dp(4));
    lp.gravity = Gravity.CENTER_HORIZONTAL;
    lp.bottomMargin = a.dp(14);
    content.addView(grip, lp);
    content.addView(a.text(title, 21, a.ink, true));
    if (detail != null) content.addView(a.text(detail, 14, a.muted, false));
    items = a.column();
  }

  private void show() {
    androidx.core.widget.NestedScrollView scroll = new androidx.core.widget.NestedScrollView(a);
    content.addView(items);
    scroll.addView(content);
    sheet.setContentView(scroll);
    sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
    sheet.show();
  }

  private void option(
      int id, String name, String detail, String cost, boolean current, Runnable select) {
    LinearLayout row = a.row(), info = a.column();
    row.setPadding(a.dp(10), a.dp(9), a.dp(10), a.dp(9));
    row.setSelected(current);
    row.setBackground(a.shape(current ? a.sportColor(R.attr.sportSelected) : a.bg, 16));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.topMargin = a.dp(10);
    items.addView(row, lp);
    a.avatar(row, id == SOLO ? R.drawable.fig_anna : ProviderProfile.photo(id), 44);
    info.setPadding(a.dp(10), 0, a.dp(6), 0);
    row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
    info.addView(a.text(name, 15, a.ink, true));
    info.addView(a.text(detail, 12, a.muted, false));
    TextView fee = a.text(cost, 14, a.blue, true);
    row.addView(fee);
    row.setOnClickListener(
        v -> {
          sheet.dismiss();
          select.run();
        });
  }

  void sites(List<Site> choices, int selected, Consumer<Site> pick) {
    EditText query = new EditText(a);
    if (choices.size() > 4) {
      query.setHint("Название, район или спорт");
      query.setSingleLine(true);
      query.setTextSize(15);
      query.setTextColor(a.ink);
      query.setHintTextColor(a.muted);
      query.setMinimumHeight(a.dp(48));
      content.addView(query);
    }
    Runnable refresh =
        () -> {
          items.removeAllViews();
          for (Site site : choices) {
            String name = a.providerName(site.id);
            if (site.matches(name, ALL, null, query.getText().toString()))
              option(
                  site.id,
                  name,
                  site.area + " · " + site.sports,
                  site.fee(),
                  selected == site.id,
                  () -> pick.accept(site));
          }
          if (items.getChildCount() == 0)
            items.addView(a.text("Площадок не найдено", 14, a.muted, false));
        };
    query.addTextChangedListener(
        new android.text.TextWatcher() {
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          public void onTextChanged(CharSequence s, int start, int before, int count) {
            refresh.run();
          }

          public void afterTextChanged(android.text.Editable s) {}
        });
    refresh.run();
    show();
  }

  void coaches(Site site, int selected, IntConsumer pick) {
    if (site.openAccess())
      option(
          SOLO,
          SOLO_NAME,
          "Без тренера и брони",
          "Бесплатно",
          selected == SOLO,
          () -> pick.accept(SOLO));
    for (int id = 0; id < COACHES.length; id++) {
      if (!a.bookings.accepts(site, id)) continue;
      int key = id;
      option(
          id,
          a.providerName(id),
          VenueCatalog.SPORTS[id],
          FEES[id] + " ₽",
          selected == id,
          () -> pick.accept(key));
    }
    show();
  }
}

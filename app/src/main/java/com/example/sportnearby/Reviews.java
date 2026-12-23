package com.example.sportnearby;

import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import java.util.Locale;

final class Reviews {
  private final AthleteHomeActivity a;

  Reviews(AthleteHomeActivity activity) {
    a = activity;
  }

  private static final String[][] catalog = {
    {"Спокойно разобрали технику приседаний.", "Подобрал упражнения для домашней разминки."},
    {"Понятные подсказки для новичка.", "Удобно заниматься в небольшой группе."},
    {"Помог подобрать комфортный темп бега.", "Понравилась разминка перед пробежкой."},
    {"Ровное покрытие, хороший свет.", "Удобные раздевалки, вечером бывает людно."},
    {"Много места для упражнений на коврике.", "Чисто, инвентарь в хорошем состоянии."},
    {"Приходит вовремя, предупреждает об изменениях.", "Внимательно относится к другим участникам."}
  };

  static int second(int id) {
    return id == 1 || id == 4 ? 5 : 4;
  }

  static final class Rating {
    final String average;
    final String count;

    Rating(int id, int own) {
      if (id >= catalog.length) {
        average = own == 0 ? "—" : own + ",0";
        count = own == 0 ? "Нет отзывов" : "1 отзыв";
      } else {
        int total = own == 0 ? 2 : 3;
        average = String.format(new Locale("ru"), "%.1f", (5 + second(id) + own) / (double) total);
        count = total + " отзыва";
      }
    }

    String label() {
      return "★ " + average + " · " + count;
    }
  }

  static String score(int id, int own) {
    return new Rating(id, own).label();
  }

  int stars(int id) {
    return a.prefs.getInt("stars." + id, 0);
  }

  String rating(int id) {
    return score(id, stars(id));
  }

  void render(int id) {
    int own = stars(id);
    a.ui.section("Отзывы").setTag("reviews");
    LinearLayout box = a.ui.panel();
    if (id >= catalog.length) {
      if (own == 0) box.addView(a.text("Пока нет отзывов", 14, a.muted, false));
    } else {
      box.addView(a.text("Из каталога", 12, a.muted, false));
      for (int i = 0; i < 2; i++)
        entry(box, i == 0 ? "Саша" : "Никита", i == 0 ? 5 : second(id), catalog[id][i]);
    }
    if (own > 0)
      entry(box, id == 5 ? "Тренер" : "Спортсмен", own, a.prefs.getString("comment." + id, ""));
    if ((id != 5 && a.athlete()) || (id == 5 && a.role.equals("trainer"))) {
      a.ui.soft(own == 0 ? "Оставить отзыв" : "Изменить свой отзыв", () -> edit(id));
    }
  }

  void entry(LinearLayout box, String name, int n, String note) {
    View line = new View(a);
    line.setBackgroundColor(a.sportColor(R.attr.sportBorder));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, a.dp(1));
    lp.topMargin = a.dp(10);
    lp.bottomMargin = a.dp(7);
    box.addView(line, lp);
    box.addView(
        a.text(name + "    " + "★★★★★".substring(0, n) + "☆☆☆☆☆".substring(n), 15, a.blue, true));
    box.addView(a.text(note, 15, a.ink, false));
  }

  void edit(int id) {
    View form = a.getLayoutInflater().inflate(R.layout.dialog_review, null);
    RatingBar bar = form.findViewById(R.id.reviewStars);
    bar.setRating(stars(id));
    EditText comment = form.findViewById(R.id.reviewText);
    comment.setText(a.prefs.getString("comment." + id, ""));
    AlertDialog.Builder b =
        new AlertDialog.Builder(a)
            .setTitle("Ваш отзыв")
            .setView(form)
            .setNegativeButton("Назад", null)
            .setPositiveButton("Сохранить", null);
    if (stars(id) > 0)
      b.setNeutralButton(
          "Удалить",
          (d, w) ->
              new AlertDialog.Builder(a)
                  .setTitle("Удалить отзыв?")
                  .setNegativeButton("Назад", null)
                  .setPositiveButton(
                      "Удалить",
                      (x, y) -> {
                        a.prefs.edit().remove("stars." + id).remove("comment." + id).apply();
                        a.show(a.screen);
                        a.scrollReviews();
                      })
                  .show());
    AlertDialog dialog = b.show();
    dialog
        .getButton(-1)
        .setOnClickListener(
            v -> {
              int value = (int) bar.getRating();
              String note = comment.getText().toString().trim();
              if (value < 1 || note.isEmpty()) {
                comment.setError("Поставьте оценку и добавьте текст");
                return;
              }
              a.prefs.edit().putInt("stars." + id, value).putString("comment." + id, note).apply();
              dialog.dismiss();
              a.show(a.screen);
              a.scrollReviews();
            });
  }
}

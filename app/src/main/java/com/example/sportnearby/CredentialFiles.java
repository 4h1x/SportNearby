package com.example.sportnearby;

import android.app.DatePickerDialog;
import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import java.io.*;
import java.util.*;
import org.json.*;

final class CredentialFiles {
  private final AthleteHomeActivity a;
  private final ActivityResultLauncher<String[]> picker;
  private static final String PENDING = "certificateTarget";
  private static final int LIMIT = 10 * 1024 * 1024;

  CredentialFiles(AthleteHomeActivity a) {
    this.a = a;
    picker =
        a.registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::importFile);
  }

  private String key(int owner) {
    return "documents." + owner;
  }

  private JSONArray list(int owner) {
    try {
      return new JSONArray(a.prefs.getString(key(owner), "[]"));
    } catch (JSONException ex) {
      return new JSONArray();
    }
  }

  private File path(String uid, int owner, String id) {
    if (!id.matches("[0-9a-f-]{36}")) throw new IllegalArgumentException();
    return new File(a.getNoBackupFilesDir(), "proof-" + uid + "-" + owner + "-" + id);
  }

  void draw() {
    int owner = a.workingId();
    a.ui.subpage("Документы");
    a.ui.label(a.providerName(owner));
    a.ui.label(
        "Файлы видны только вам. В профиле показываются названия, даты и статус загрузки. Проверка"
            + " подлинности не проводится.");
    a.ui.action(
        "Добавить документ",
        () -> {
          a.prefs.edit().putInt(PENDING, owner).apply();
          picker.launch(new String[] {"application/pdf", "image/jpeg", "image/png", "image/webp"});
        });
    a.ui.label("PDF, JPG, PNG или WebP · до 10 МБ");
    render(owner, true);
  }

  void render(int owner, boolean edit) {
    JSONArray rows = list(owner);
    if (rows.length() == 0) {
      a.ui.label(owner < 3 ? "Сертификаты пока не добавлены" : "Документы пока не добавлены");
      return;
    }
    for (int i = rows.length() - 1; i >= 0; i--) {
      JSONObject row = rows.optJSONObject(i);
      if (row == null) continue;
      String id = row.optString("id");
      long issued = row.optLong("issued"), until = row.optLong("until");
      boolean expired = until > 0 && until < WorkWeek.midnight(System.currentTimeMillis());
      LinearLayout card = a.ui.panel();
      a.badge(card, expired ? "Срок истёк" : edit ? "Загружен" : "Без проверки", expired ? 3 : 1);
      card.addView(a.text(row.optString("title"), 17, a.ink, true));
      if (issued > 0)
        card.addView(a.text("Выдан " + Agenda.format(issued, "dd.MM.yyyy"), 14, a.muted, false));
      if (until > 0)
        card.addView(
            a.text("Действует до " + Agenda.format(until, "dd.MM.yyyy"), 14, a.muted, false));
      if (!edit) continue;
      LinearLayout controls = a.row();
      card.addView(controls);
      button(controls, "Открыть", () -> preview(owner, id, row.optBoolean("pdf")));
      button(controls, "Изменить", () -> metadata(owner, row));
      button(
          controls,
          "Удалить",
          () ->
              new AlertDialog.Builder(a)
                  .setTitle("Удалить документ?")
                  .setMessage(row.optString("title"))
                  .setNegativeButton("Отмена", null)
                  .setPositiveButton(
                      "Удалить",
                      (dialog, n) -> {
                        File file = path(Account.id(), owner, id);
                        if (file.exists() && !file.delete()) {
                          message("Не удалось удалить файл");
                          return;
                        }
                        JSONArray now = list(owner);
                        for (int j = 0; j < now.length(); j++)
                          if (id.equals(now.optJSONObject(j).optString("id"))) {
                            now.remove(j);
                            break;
                          }
                        store(owner, now);
                      })
                  .show());
    }
  }

  private void button(LinearLayout box, String title, Runnable click) {
    TextView t = a.text(title, 14, a.blue, true);
    t.setGravity(17);
    t.setMinHeight(a.dp(48));
    t.setOnClickListener(v -> click.run());
    box.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
  }

  private void message(String text) {
    Toast.makeText(a, text, Toast.LENGTH_LONG).show();
  }

  private void store(int owner, JSONArray rows) {
    a.prefs.edit().putString(key(owner), rows.toString()).apply();
    a.refreshSelection();
  }

  private void importFile(Uri uri) {
    if (uri == null || a.prefs == null || a.athlete() || !"content".equals(uri.getScheme())) return;
    int owner = a.prefs.getInt(PENDING, -1);
    if (owner != a.workingId()) return;
    a.prefs.edit().remove(PENDING).apply();
    String uid = Account.id(), id = UUID.randomUUID().toString();
    File file = path(uid, owner, id);
    Account.queue.execute(
        () -> {
          try {
            try (InputStream in = a.getContentResolver().openInputStream(uri);
                FileOutputStream out = new FileOutputStream(file)) {
              if (in == null) throw new IOException();
              byte[] buf = new byte[16384];
              int total = 0, n;
              while ((n = in.read(buf)) != -1) {
                total += n;
                if (total > LIMIT) throw new IOException();
                out.write(buf, 0, n);
              }
            }
            byte[] sig = new byte[5];
            try (FileInputStream in = new FileInputStream(file)) {
              if (in.read(sig) != 5) throw new IOException();
            }
            boolean pdf = Arrays.equals(sig, new byte[] {37, 80, 68, 70, 45});
            if (pdf) {
              try (ParcelFileDescriptor fd =
                      ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
                  PdfRenderer doc = new PdfRenderer(fd)) {
                if (doc.getPageCount() == 0) throw new IOException();
              }
            } else {
              BitmapFactory.Options opts = new BitmapFactory.Options();
              opts.inJustDecodeBounds = true;
              BitmapFactory.decodeFile(file.getPath(), opts);
              if (opts.outWidth <= 0
                  || opts.outHeight <= 0
                  || !Arrays.asList("image/png", "image/jpeg", "image/webp")
                      .contains(opts.outMimeType)) throw new IOException();
            }
            JSONObject row =
                new JSONObject()
                    .put("id", id)
                    .put("pdf", pdf)
                    .put("title", owner < 3 ? "Сертификат" : "Документ");
            a.runOnUiThread(
                () -> {
                  if (a.isDestroyed() || a.isFinishing() || !uid.equals(Account.id())) {
                    file.delete();
                    return;
                  }
                  JSONArray rows = list(owner);
                  rows.put(row);
                  store(owner, rows);
                  if (a.screen == Screen.DOCUMENTS
                      && (!PinDialog.enabled(a.prefs) || uid.equals(ProtectedActivity.verified)))
                    metadata(owner, row);
                });
          } catch (Exception e) {
            file.delete();
            a.runOnUiThread(
                () ->
                    message(
                        "Проверьте формат и размер файла. Нужен PDF без пароля или изображение до"
                            + " 10 МБ."));
          }
        });
  }

  private void metadata(int owner, JSONObject row) {
    LinearLayout box = a.column();
    box.setPadding(a.dp(22), a.dp(8), a.dp(22), 0);
    EditText name = new EditText(a);
    name.setSingleLine(true);
    name.setHint("Название документа");
    name.setText(row.optString("title"));
    name.setSelectAllOnFocus(true);
    name.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(80)});
    box.addView(name);
    long[] dates = {row.optLong("issued"), row.optLong("until")};
    for (int i = 0; i < 2; i++) {
      int index = i;
      LinearLayout choices = a.row();
      box.addView(choices);
      TextView date = a.text("", 15, a.blue, true);
      date.setGravity(16);
      date.setMinHeight(a.dp(50));
      choices.addView(date, new LinearLayout.LayoutParams(0, -2, 2));
      Runnable refresh =
          () ->
              date.setText(
                  a.getString(
                      R.string.document_date,
                      index == 0 ? "Выдан" : "Действует до",
                      dates[index] == 0 ? "Выбрать" : Agenda.format(dates[index], "dd.MM.yyyy")));
      refresh.run();
      date.setOnClickListener(
          v -> {
            Calendar c =
                WorkWeek.date(dates[index] > 0 ? dates[index] : System.currentTimeMillis());
            new DatePickerDialog(
                    a,
                    (picker, y, m, d) -> {
                      c.clear();
                      c.set(y, m, d);
                      dates[index] = c.getTimeInMillis();
                      refresh.run();
                    },
                    c.get(Calendar.YEAR),
                    c.get(Calendar.MONTH),
                    c.get(Calendar.DAY_OF_MONTH))
                .show();
          });
      button(
          choices,
          "Сбросить",
          () -> {
            dates[index] = 0;
            refresh.run();
          });
    }
    box.addView(a.text("Даты можно пропустить", 13, a.muted, false));
    AlertDialog d =
        new AlertDialog.Builder(a)
            .setTitle("О документе")
            .setView(box)
            .setPositiveButton("Сохранить", null)
            .setNegativeButton("Закрыть", null)
            .show();
    d.getButton(-1)
        .setOnClickListener(
            v -> {
              String title = name.getText().toString().trim();
              if (title.isEmpty()) {
                name.setError("Введите название");
                return;
              }
              if (dates[0] > System.currentTimeMillis() || dates[1] != 0 && dates[1] < dates[0]) {
                message("Проверьте даты выдачи и окончания");
                return;
              }
              try {
                JSONArray rows = list(owner);
                for (int i = 0; i < rows.length(); i++) {
                  JSONObject current = rows.getJSONObject(i);
                  if (row.getString("id").equals(current.getString("id")))
                    current.put("title", title).put("issued", dates[0]).put("until", dates[1]);
                }
                store(owner, rows);
                d.dismiss();
              } catch (JSONException e) {
                message("Не удалось сохранить");
              }
            });
  }

  private void preview(int owner, String id, boolean pdf) {
    File file = path(Account.id(), owner, id);
    LinearLayout box = a.column();
    ImageView page = new ImageView(a);
    page.setScaleType(ImageView.ScaleType.FIT_CENTER);
    page.setAdjustViewBounds(true);
    ScrollView scroll = new ScrollView(a);
    scroll.addView(page, -1, -2);
    box.addView(scroll, -1, (int) (a.getResources().getDisplayMetrics().heightPixels * .58));
    LinearLayout controls = a.row();
    if (pdf) box.addView(controls);
    int[] at = {0, 1};
    TextView count = a.text("", 14, a.ink, true);
    AlertDialog dialog =
        new AlertDialog.Builder(a).setView(box).setPositiveButton("Закрыть", null).create();
    dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
    Runnable render =
        () -> {
          int number = at[0];
          page.setImageDrawable(null);
          Account.queue.execute(
              () -> {
                try {
                  Bitmap image;
                  int pages;
                  if (pdf) {
                    try (ParcelFileDescriptor fd =
                            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
                        PdfRenderer renderer = new PdfRenderer(fd);
                        PdfRenderer.Page sheet = renderer.openPage(number)) {
                      pages = renderer.getPageCount();
                      float scale = 1900f / Math.max(sheet.getWidth(), sheet.getHeight());
                      image =
                          Bitmap.createBitmap(
                              Math.max(1, (int) (sheet.getWidth() * scale)),
                              Math.max(1, (int) (sheet.getHeight() * scale)),
                              Bitmap.Config.ARGB_8888);
                      image.eraseColor(Color.WHITE);
                      sheet.render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    }
                  } else {
                    pages = 1;
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inJustDecodeBounds = true;
                    BitmapFactory.decodeFile(file.getPath(), options);
                    options.inSampleSize = 1;
                    while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize
                        > 2200) options.inSampleSize *= 2;
                    options.inJustDecodeBounds = false;
                    image = BitmapFactory.decodeFile(file.getPath(), options);
                    if (image == null) throw new IOException();
                  }
                  a.runOnUiThread(
                      () -> {
                        if (!dialog.isShowing() || number != at[0]) return;
                        at[1] = pages;
                        count.setText(a.getString(R.string.document_page, number + 1, pages));
                        page.setImageBitmap(image);
                        scroll.scrollTo(0, 0);
                      });
                } catch (Exception ex) {
                  a.runOnUiThread(
                      () -> {
                        dialog.dismiss();
                        message("Не удалось открыть документ");
                      });
                }
              });
        };
    button(
        controls,
        "Назад",
        () -> {
          if (at[0] > 0) {
            at[0]--;
            render.run();
          }
        });
    controls.addView(count);
    button(
        controls,
        "Далее",
        () -> {
          if (at[0] + 1 < at[1]) {
            at[0]++;
            render.run();
          }
        });
    dialog.show();
    render.run();
  }
}

package com.example.sportnearby;

import android.graphics.*;
import android.net.Uri;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import java.io.*;

final class ProfilePhoto {
  private final AthleteHomeActivity a;
  private final String owner;
  private final ActivityResultLauncher<String> picker;

  ProfilePhoto(AthleteHomeActivity activity) {
    a = activity;
    owner = Account.signedIn() ? Account.id() : "";
    picker =
        a.registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
              if (uri == null) return;
              int id = a.prefs.getInt("photoTarget", -1);
              if (id < 0 || (id >= 3 && id != 5 && VenueCatalog.find(id) == null)) return;
              new Thread(
                      () -> {
                        try {
                          Bitmap bitmap = decode(uri);
                          if (bitmap == null) throw new IOException();
                          Bitmap thumb =
                              android.media.ThumbnailUtils.extractThumbnail(bitmap, 384, 384);
                          File temp = File.createTempFile("photo", ".jpg", a.getNoBackupFilesDir());
                          try (FileOutputStream out = new FileOutputStream(temp)) {
                            if (!thumb.compress(Bitmap.CompressFormat.JPEG, 90, out))
                              throw new IOException();
                          }
                          if (!temp.renameTo(file(id))) throw new IOException();
                          a.runOnUiThread(
                              () -> {
                                if (!a.isDestroyed() && !a.isFinishing()) a.show(a.screen);
                              });
                        } catch (Exception e) {
                          a.runOnUiThread(
                              () ->
                                  Toast.makeText(
                                          a,
                                          "Не удалось открыть фото. Выберите другое изображение.",
                                          Toast.LENGTH_LONG)
                                      .show());
                        }
                      },
                      "profile-photo")
                  .start();
            });
  }

  private Bitmap decode(Uri uri) throws IOException {
    if (android.os.Build.VERSION.SDK_INT >= 28) {
      return ImageDecoder.decodeBitmap(
          ImageDecoder.createSource(a.getContentResolver(), uri),
          (d, info, src) -> {
            int side = Math.max(info.getSize().getWidth(), info.getSize().getHeight());
            d.setTargetSampleSize(Math.max(1, side / 768));
            d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
          });
    }
    BitmapFactory.Options opts = new BitmapFactory.Options();
    opts.inJustDecodeBounds = true;
    try (InputStream in = a.getContentResolver().openInputStream(uri)) {
      BitmapFactory.decodeStream(in, null, opts);
    }
    opts.inJustDecodeBounds = false;
    opts.inSampleSize = 1;
    while (Math.max(opts.outWidth, opts.outHeight) / opts.inSampleSize > 1536)
      opts.inSampleSize *= 2;
    try (InputStream in = a.getContentResolver().openInputStream(uri)) {
      return BitmapFactory.decodeStream(in, null, opts);
    }
  }

  private File file(int id) {
    return new File(a.getNoBackupFilesDir(), owner + "_avatar" + id + ".jpg");
  }

  void apply(ImageView view, int fallback) {
    int id = fallback == R.drawable.fig_anna ? 5 : -1;
    for (int i = 0; i < 3; i++) if (ProviderProfile.photo(i) == fallback) id = i;
    for (VenueCatalog.Site site : VenueCatalog.SITES) if (site.photo == fallback) id = site.id;
    File f = file(id);
    Bitmap b = id >= 0 && f.isFile() ? BitmapFactory.decodeFile(f.getPath()) : null;
    if (b == null) view.setImageResource(fallback);
    else view.setImageBitmap(b);
  }

  void change(int id) {
    String[] actions =
        file(id).exists()
            ? new String[] {"Выбрать из галереи", "Вернуть исходное фото"}
            : new String[] {"Выбрать из галереи"};
    new AlertDialog.Builder(a)
        .setTitle("Фото профиля")
        .setItems(
            actions,
            (d, i) -> {
              if (i == 0) {
                a.prefs.edit().putInt("photoTarget", id).apply();
                picker.launch("image/*");
              } else {
                if (!file(id).delete())
                  Toast.makeText(a, "Не удалось удалить фото", Toast.LENGTH_SHORT).show();
                a.show(a.screen);
              }
            })
        .setNegativeButton("Назад", null)
        .show();
  }

  void header(int id, String name, String subtitle, int image, boolean owner) {
    LinearLayout row = a.row(), info = a.column();
    a.ui.gap();
    a.ui.body.addView(row);
    ImageView icon = new ImageView(a);
    apply(icon, image);
    icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
    icon.setBackground(a.shape(a.surface, 44));
    icon.setClipToOutline(true);
    if (owner || a.screen == Screen.PROFILE) Winter.avatar(a, row, icon, 84);
    else row.addView(icon, a.dp(84), a.dp(84));
    info.setPadding(a.dp(16), 0, 0, 0);
    row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
    TextView title = a.editHeading(name, owner, 21);
    if (owner) {
      title.setMinimumHeight(a.dp(44));
      title.setGravity(16);
      title.setOnClickListener(v -> ProfileFields.edit(a, id, true));
    }
    info.addView(title);
    info.addView(a.text(subtitle, 13, a.muted, false));
    if (!owner) {
      TextView rating = a.text(a.reviews.rating(id) + "  ›", 15, a.blue, true);
      rating.setMinHeight(a.dp(40));
      rating.setGravity(16);
      rating.setOnClickListener(v -> a.scrollReviews());
      info.addView(rating);
    }
    if (id == 5) {
      java.util.Set<String> favorites =
          a.prefs.getStringSet("favorites", java.util.Collections.emptySet());
      if (!favorites.isEmpty()) {
        TextView emoji = a.text(ProfileFields.favorites(favorites), 19, a.ink, false);
        emoji.setContentDescription(
            "Любимые виды спорта, " + android.text.TextUtils.join(", ", favorites));
        info.addView(emoji);
      }
    }
    if (owner) {
      icon.setContentDescription("Изменить фото");
      icon.setOnClickListener(v -> change(id));
      a.ui.link("Изменить фото", () -> change(id));
    }
  }
}

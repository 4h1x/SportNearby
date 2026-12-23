package com.example.sportnearby;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.Random;

final class Winter extends View {
  private final boolean flakes, dark;
  private final float d;
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final float[] seeds = new float[4 * 60];
  private final Path path = new Path();
  private long last;
  private float time;

  Winter(AthleteHomeActivity a, boolean snow) {
    super(a);
    flakes = snow;
    d = getResources().getDisplayMetrics().density;
    dark = (getResources().getConfiguration().uiMode & 48) == 32;
    Random random = new Random(31);
    for (int i = 0; i < seeds.length; i++) seeds[i] = random.nextFloat();
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  static void update(AthleteHomeActivity a) {
    FrameLayout scene = a.findViewById(R.id.seasonalScene);
    for (int i = scene.getChildCount() - 1; i >= 0; i--)
      if (scene.getChildAt(i) instanceof Winter) scene.removeViewAt(i);
    boolean winter = a.prefs.getBoolean("winter", false);
    a.root.setBackgroundColor(winter ? Color.TRANSPARENT : a.bg);
    FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) a.root.getLayoutParams();
    lp.topMargin = winter ? a.dp(34) : 0;
    a.root.setLayoutParams(lp);
    if (winter) scene.addView(new Winter(a, false), 0, new FrameLayout.LayoutParams(-1, -1));
    if (a.prefs.getBoolean("snow", false)) scene.addView(new Winter(a, true), -1, -1);
  }

  @Override
  protected void onDraw(Canvas c) {
    float w = getWidth() / d, h = getHeight() / d;
    c.scale(d, d);
    if (!flakes) {
      landscape(c, w, h);
      return;
    }
    long now = android.os.SystemClock.uptimeMillis();
    time += Math.min(60, now - last) / 1000f;
    last = now;
    for (int i = 0; i < seeds.length; i += 4) {
      float z = seeds[i + 2],
          x = seeds[i] * w + 12 * (float) Math.sin(time * .7 + seeds[i + 3] * 9);
      float y = (seeds[i + 1] * (h + 14) + time * (21 + z * 38)) % (h + 14) - 7;
      p.setColor(dark ? 0x99ecfaff : 0x786baadd);
      if (i % 20 == 0) {
        c.save();
        c.translate(x, y);
        c.rotate(time * 15 + i);
        p.setStrokeWidth(1);
        for (int j = 0; j < 3; j++) {
          c.drawLine(-4, 0, 4, 0, p);
          c.rotate(60);
        }
        c.restore();
      } else {
        c.drawCircle(x, y, 1 + z * 1.7f, p);
        p.setColor(0x99ffffff);
        c.drawCircle(x, y, .6f + z, p);
      }
    }
    if (isShown() && getWindowVisibility() == VISIBLE) postInvalidateDelayed(32);
  }

  private void landscape(Canvas c, float w, float h) {
    p.setShader(
        new LinearGradient(
            0,
            0,
            0,
            h,
            dark
                ? new int[] {0xff102f50, 0xff0a192a, 0xff153853}
                : new int[] {0xffc7e6ff, 0xfff1f8ff, 0xffc7e3fa},
            null,
            Shader.TileMode.CLAMP));
    c.drawRect(0, 0, w, h, p);
    p.setShader(null);
    p.setColor(dark ? 0x6066a5bb : 0x85ffffff);
    for (int i = 0; i < seeds.length; i += 2)
      c.drawCircle(w * seeds[i], h * seeds[i + 1], i % 3 + 1, p);
    for (int layer = 0; layer < 2; layer++) {
      p.setColor(
          dark ? (layer == 0 ? 0xff1a4059 : 0xff205672) : (layer == 0 ? 0xffb7d9ed : 0xff92c4dd));
      for (int i = 0; i < 12; i++) {
        float x = (i + layer * .4f) * w / 11, base = h - 64 + layer * 26;
        float size = (54 + 95 * seeds[i + layer * 12]) * (1 - .45f * (float) Math.sin(i * .285));
        for (int k = 0; k < 4; k++) {
          float r = size * (.15f + k * .045f), y = base - size + k * size * .2f;
          path.reset();
          path.moveTo(x, y);
          path.lineTo(x - r, y + size * .4f);
          path.lineTo(x + r, y + size * .4f);
          path.close();
          c.drawPath(path, p);
        }
      }
    }
    p.setColor(dark ? 0xff346683 : 0xffe6f6ff);
    c.drawOval(-w * .4f, h - 91, w * .75f, h + 55, p);
    c.drawOval(w * .32f, h - 82, w * 1.4f, h + 46, p);
    int[] lights = {0xffff585f, 0xffffb636, 0xff28b791, 0xff6188ff};
    p.setColor(0x88436175);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(1.3f);
    path.reset();
    path.moveTo(0, 17);
    path.quadTo(w * .25f, 53, w * .5f, 22);
    path.quadTo(w * .75f, 53, w, 17);
    c.drawPath(path, p);
    p.setStyle(Paint.Style.FILL);
    for (int i = 0; i < 16; i++) {
      float x = (i + .5f) * w / 16, t = i < 8 ? x * 2 / w : 2 - x * 2 / w;
      float y = 17 * (1 - t) * (1 - t) + 106 * t * (1 - t) + 22 * t * t + 4;
      p.setColor(lights[i % 4]);
      p.setAlpha(45);
      c.drawCircle(x, y, 8, p);
      p.setColor(lights[i % 4]);
      c.drawOval(x - 3, y - 4, x + 3, y + 4, p);
      p.setColor(0xbaffffff);
      c.drawCircle(x - 1, y - 1, 1, p);
    }
  }

  static void avatar(AthleteHomeActivity a, LinearLayout parent, ImageView icon, int size) {
    if (!a.prefs.getBoolean("hat", false)) {
      parent.addView(icon, a.dp(size), a.dp(size));
      return;
    }
    FrameLayout wrap = new FrameLayout(a);
    int s = a.dp(size), rise = s * 36 / 100;
    parent.addView(wrap, s + s / 8, s + rise);
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(s, s);
    lp.topMargin = rise;
    lp.leftMargin = s / 10;
    wrap.addView(icon, lp);
    ImageView hat = new ImageView(a);
    hat.setImageResource(R.drawable.winter_hat);
    hat.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    wrap.addView(hat, s, s * 61 / 100);
  }
}

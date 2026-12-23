package com.example.sportnearby;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.gms.maps.*;
import com.google.android.gms.maps.model.*;

public final class VenueMapActivity extends ProtectedActivity {
  private DistrictMap streetMap;
  private int site;
  private String name;
  private LatLng point;
  private TextView save, reset, hint;
  private GoogleMap map;

  private static String key(int site) {
    return MapPoint.key(site);
  }

  static void open(AthleteHomeActivity a, int id) {
    open(a, id, null);
  }

  static void open(AthleteHomeActivity a, int id, DistrictMap camera) {
    Intent intent =
        new Intent(a, VenueMapActivity.class)
            .putExtra("site", id)
            .putExtra("name", a.providerName(id));
    if (camera != null)
      intent.putExtra("center", camera.center().encode()).putExtra("zoom", camera.zoom());
    a.openVenueMap.launch(intent);
  }

  static void links(AthleteHomeActivity a, int id) {
    a.ui.soft("Карта площадки", () -> open(a, id));
    externalLink(a, a.ui, id);
  }

  static void externalLink(AthleteHomeActivity a, PageViews target, int id) {
    target.link(
        MapPoint.parse(a.prefs.getString(key(id), null)) != null
            ? "Открыть точку в Google Картах"
            : "Открыть ориентир в Google Картах",
        () -> external(a, id));
  }

  private static void external(Activity a, int site) {
    MapPoint saved = MapPoint.parse(Account.prefs(a).getString(key(site), null));
    String url = MapSearch.url(site, (saved == null ? MapPoint.reference(site) : saved).encode());
    try {
      a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    } catch (ActivityNotFoundException e) {
      Toast.makeText(a, "Установите браузер или Google Карты", Toast.LENGTH_LONG).show();
    }
  }

  private int dp(int value) {
    return Math.round(value * getResources().getDisplayMetrics().density);
  }

  private TextView button(LinearLayout row, String title, Runnable run) {
    TextView t = new TextView(this);
    t.setText(title);
    t.setTextSize(15);
    t.setTextColor(sportColor(R.attr.sportAccent));
    t.setGravity(Gravity.CENTER);
    t.setMinimumHeight(dp(52));
    t.setOnClickListener(v -> run.run());
    row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    return t;
  }

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    if (!Account.require(this)) return;
    site = getIntent().getIntExtra("site", -1);
    if (VenueCatalog.find(site) == null) {
      finish();
      return;
    }
    androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
    name = getIntent().getStringExtra("name");
    MapPoint saved = MapPoint.parse(Account.prefs(this).getString(key(site), null));
    MapPoint position = state == null ? saved : MapPoint.parse(state.getString("point"));
    if (position != null) point = new LatLng(position.lat, position.lon);
    MapPoint ref = MapPoint.reference(site);
    LatLng district = new LatLng(ref.lat, ref.lon);
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(sportColor(R.attr.sportBackground));
    ViewCompat.setOnApplyWindowInsetsListener(
        root,
        (v, in) -> {
          var b =
              in.getInsets(
                  WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
          v.setPadding(b.left, b.top, b.right, b.bottom);
          return in;
        });
    LinearLayout header = new LinearLayout(this);
    root.addView(header);
    button(header, "‹ Назад", this::finish);
    button(header, "Google Карты ↗", () -> external(this, site));
    TextView title = new TextView(this);
    title.setText(name);
    title.setTypeface(null, android.graphics.Typeface.BOLD);
    title.setSingleLine(true);
    title.setEllipsize(android.text.TextUtils.TruncateAt.END);
    title.setTextSize(22);
    title.setTextColor(sportColor(R.attr.sportInk));
    title.setPadding(dp(18), 0, dp(18), dp(6));
    root.addView(title);
    hint = new TextView(this);
    hint.setTextColor(sportColor(R.attr.sportMuted));
    hint.setPadding(dp(18), 0, dp(18), dp(12));
    root.addView(hint);
    FrameLayout frame = new FrameLayout(this);
    frame.setId(R.id.venue_map);
    root.addView(frame, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout footer = new LinearLayout(this);
    footer.setPadding(dp(12), dp(10), dp(12), dp(10));
    root.addView(footer);
    reset =
        button(
            footer,
            "Убрать точку",
            () -> {
              Account.prefs(this).edit().remove(key(site)).apply();
              setResult(RESULT_OK);
              finish();
            });
    reset.setVisibility(saved == null ? View.GONE : View.VISIBLE);
    save =
        button(
            footer,
            "Сохранить точку",
            () -> {
              if (point != null) {
                Account.prefs(this).edit().putString(key(site), coords()).apply();
                setResult(RESULT_OK);
                finish();
              }
            });
    android.graphics.drawable.GradientDrawable fill =
        new android.graphics.drawable.GradientDrawable();
    fill.setCornerRadius(dp(15));
    fill.setColor(sportColor(R.attr.sportButton));
    save.setBackground(fill);
    save.setTypeface(null, android.graphics.Typeface.BOLD);
    save.setTextColor(sportColor(R.attr.sportOnButton));
    save.setEnabled(false);
    save.setAlpha(.5f);
    hint.setText(R.string.map_loading);
    setContentView(root);
    Bundle camera = state == null ? getIntent().getExtras() : state;
    MapPoint center = MapPoint.parse(camera.getString("center"));
    double zoom = camera.getDouble("zoom", 16d);
    if (!getResources().getBoolean(R.bool.maps_enabled)) {
      streetMap =
          new DistrictMap(this, site, center, zoom, null, p -> mark(new LatLng(p.lat, p.lon)));
      frame.addView(streetMap, -1, -1);
      if (position != null) {
        streetMap.place(position);
        mark(point);
      } else hint.setText(getString(R.string.map_hint, MapPoint.landmark(site)));
      return;
    }
    SupportMapFragment fragment =
        (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.venue_map);
    if (fragment == null) {
      fragment = SupportMapFragment.newInstance();
      getSupportFragmentManager().beginTransaction().add(R.id.venue_map, fragment).commitNow();
    }
    fragment.getMapAsync(
        g -> {
          if (isFinishing() || isDestroyed()) return;
          map = g;
          g.getUiSettings().setZoomControlsEnabled(true);
          if (state == null)
            g.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                    center != null
                        ? new LatLng(center.lat, center.lon)
                        : point == null ? district : point,
                    (float) zoom));
          g.setOnMapLongClickListener(this::mark);
          if (point != null) mark(point);
          else {
            g.addMarker(
                new MarkerOptions()
                    .position(district)
                    .title("Ориентир · " + MapPoint.landmark(site)));
            hint.setText(getString(R.string.map_hint, MapPoint.landmark(site)));
          }
        });
  }

  private String coords() {
    return point.latitude + "," + point.longitude;
  }

  private void mark(LatLng p) {
    point = p;
    if (map != null) {
      map.clear();
      map.addMarker(new MarkerOptions().position(p).title(name));
    }
    hint.setText(R.string.map_move);
    save.setEnabled(true);
    save.setAlpha(1f);
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    if (point != null) out.putString("point", coords());
    if (streetMap != null && streetMap.isLaidOut()) {
      out.putString("center", streetMap.center().encode());
      out.putDouble("zoom", streetMap.zoom());
    }
    super.onSaveInstanceState(out);
  }
}

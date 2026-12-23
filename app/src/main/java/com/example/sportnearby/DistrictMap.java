package com.example.sportnearby;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import androidx.lifecycle.*;
import java.io.File;
import java.util.*;
import java.util.function.*;
import org.osmdroid.api.IGeoPoint;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.TileStates;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;

final class DistrictMap extends FrameLayout implements DefaultLifecycleObserver {
  private final ThemedActivity a;
  private final MapView map;
  private final TextView message;
  private final TextView plus, minus;
  private final Map<Integer, LinearLayout> pins = new LinkedHashMap<>();
  private final Map<Integer, MapPoint> positions = new LinkedHashMap<>();
  private final Map<Integer, List<Integer>> groups = new LinkedHashMap<>();
  private final IntConsumer selectSite;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private int selected;
  private final boolean editor;
  private boolean released;
  private long waitingSince;
  private final Runnable dispose = () -> releaseIfDetached();

  private static void configure(Context c) {
    var config = Configuration.getInstance();
    File dir = new File(c.getCacheDir(), "osm");
    config.setOsmdroidBasePath(dir);
    config.setOsmdroidTileCache(new File(dir, "tiles"));
    config.setUserAgentValue("SportNearbyAndroid/1.20 (" + c.getPackageName() + ")");
    config.setTileDownloadThreads((short) 2);
    config.setTileFileSystemCacheMaxBytes(64L * 1024 * 1024);
    config.setTileFileSystemCacheTrimBytes(48L * 1024 * 1024);
  }

  private int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  private GradientDrawable shape(int color, int radius) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(radius));
    return d;
  }

  private static GeoPoint geo(MapPoint p) {
    return new GeoPoint(p.lat, p.lon);
  }

  MapPoint center() {
    IGeoPoint p = map.getMapCenter();
    return new MapPoint(p.getLatitude(), p.getLongitude());
  }

  double zoom() {
    return map.getZoomLevelDouble();
  }

  boolean loaded() {
    TileStates states = map.getMapOverlay().getTileStates();
    return states.getUpToDate() + states.getExpired() + states.getScaled() > 0;
  }

  private MapPoint saved(int id) {
    return MapPoint.parse(Account.prefs(a).getString(MapPoint.key(id), null));
  }

  DistrictMap(
      ThemedActivity activity,
      int site,
      MapPoint camera,
      double level,
      IntConsumer select,
      Consumer<MapPoint> mark) {
    this(
        activity,
        site,
        camera,
        level,
        select,
        mark,
        Collections.singletonList(VenueCatalog.get(site)));
  }

  DistrictMap(
      ThemedActivity activity,
      int site,
      MapPoint camera,
      double level,
      IntConsumer select,
      Consumer<MapPoint> mark,
      List<VenueCatalog.Site> sites) {
    super(activity);
    selectSite = select;
    a = activity;
    selected = site;
    editor = mark != null;
    configure(a);
    setBackground(shape(a.sportColor(R.attr.sportSelected), editor ? 0 : 20));
    setClipToOutline(true);
    map = new MapView(a);
    map.setDestroyMode(false);
    map.setTileSource(TileSourceFactory.MAPNIK);
    map.setTilesScaledToDpi(true);
    map.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
    map.setMultiTouchControls(true);
    map.setMinZoomLevel(3d);
    map.setMaxZoomLevel(19d);
    map.setVerticalMapRepetitionEnabled(false);
    map.getMapOverlay().setLoadingBackgroundColor(a.sportColor(R.attr.sportBackground));
    map.getMapOverlay().setLoadingLineColor(a.sportColor(R.attr.sportBorder));
    addView(map, -1, -1);

    for (VenueCatalog.Site item : sites) {
      MapPoint p = saved(item.id);
      positions.put(item.id, p != null ? p : item.point);
      if (!editor) addPin(item.id, () -> clickPin(item.id));
    }
    map.getController().setZoom(camera != null ? level : 16d);
    map.setExpectedCenter(geo(camera != null ? camera : positions.get(site)));
    if (!editor && camera == null && positions.size() > 1) {
      // Position child views after the first layout, when osmdroid knows the viewport.
      map.addOnFirstLayoutListener(
          (v, x, y, w, h) ->
              map.post(
                  () -> {
                    if (released || !isAttachedToWindow()) return;
                    List<GeoPoint> points = new ArrayList<>();
                    for (MapPoint p : positions.values()) points.add(geo(p));
                    org.osmdroid.util.BoundingBox bounds =
                        org.osmdroid.util.BoundingBox.fromGeoPoints(points);
                    if (bounds.getLatitudeSpan() > 0 || bounds.getLongitudeSpanWithDateLine() > 0) {
                      double fit =
                          MapView.getTileSystem()
                              .getBoundingBoxZoom(
                                  bounds,
                                  Math.max(dp(50), map.getWidth() - dp(150)),
                                  map.getHeight() - dp(110));
                      map.getController().setZoom(Math.min(16d, fit));
                      map.setExpectedCenter(bounds.getCenterWithDateLine(), -dp(24), dp(8));
                    }
                    separatePins();
                    map.requestLayout();
                  }));
    }
    if (editor) {
      map.getOverlays()
          .add(
              new MapEventsOverlay(
                  new MapEventsReceiver() {
                    public boolean singleTapConfirmedHelper(GeoPoint g) {
                      return false;
                    }

                    public boolean longPressHelper(GeoPoint g) {
                      MapPoint point = new MapPoint(g.getLatitude(), g.getLongitude());
                      place(point);
                      mark.accept(point);
                      return true;
                    }
                  }));
    }
    plus = control("+", "Приблизить", 12, () -> map.getController().zoomIn());
    minus = control("−", "Отдалить", 64, () -> map.getController().zoomOut());
    ImageView locate = new ImageView(a);
    locate.setImageResource(R.drawable.ic_locate);
    locate.setColorFilter(a.sportColor(R.attr.sportAccent));
    locate.setPadding(dp(11), dp(11), dp(11), dp(11));
    floating(locate, "Показать выбранную площадку", 120, () -> focus(selected));

    TextView credit = new TextView(a);
    credit.setText(R.string.map_credit);
    credit.setTextSize(11);
    credit.setTextColor(Color.rgb(38, 51, 70));
    credit.setBackgroundColor(0xEDFFFFFF);
    credit.setPadding(dp(7), dp(5), dp(7), dp(5));
    credit.setOnClickListener(
        v -> {
          try {
            a.startActivity(
                new Intent(
                    Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/copyright")));
          } catch (ActivityNotFoundException e) {
            Toast.makeText(a, "openstreetmap.org/copyright", Toast.LENGTH_LONG).show();
          }
        });
    LayoutParams attribution = new LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.START);
    attribution.leftMargin = dp(9);
    attribution.bottomMargin = dp(6);
    addView(credit, attribution);
    message = new TextView(a);
    message.setTextColor(a.sportColor(R.attr.sportInk));
    message.setTextSize(13);
    message.setGravity(Gravity.CENTER);
    message.setPadding(dp(12), dp(8), dp(12), dp(8));
    message.setBackground(shape(a.sportColor(R.attr.sportSurface), 14));
    LayoutParams status = new LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    status.bottomMargin = dp(39);
    status.leftMargin = dp(8);
    status.rightMargin = dp(8);
    addView(message, status);
    message.setOnClickListener(
        v -> {
          waitingSince = 0;
          map.invalidate();
          checkTiles();
        });
    message.setVisibility(GONE);
    if (editor) {
      addPin(site, null);
      pinTitle("Ориентир");
    } else {
      map.addMapListener(
          new org.osmdroid.events.MapAdapter() {
            @Override
            public boolean onZoom(org.osmdroid.events.ZoomEvent event) {
              map.removeCallbacks(recluster);
              map.post(recluster);
              return false;
            }
          });
    }
    select(site);
  }

  private TextView control(String label, String desc, int y, Runnable action) {
    TextView view = new TextView(a);
    view.setText(label);
    view.setTextSize(25);
    view.setGravity(Gravity.CENTER);
    view.setTextColor(a.sportColor(R.attr.sportInk));
    floating(view, desc, y, action);
    return view;
  }

  private void floating(View child, String desc, int y, Runnable action) {
    child.setBackground(shape(a.sportColor(R.attr.sportSurface), 14));
    child.setElevation(dp(4));
    child.setContentDescription(desc);
    child.setOnClickListener(v -> action.run());
    LayoutParams lp = new LayoutParams(dp(46), dp(46), Gravity.TOP | Gravity.END);
    lp.topMargin = dp(y);
    lp.setMarginEnd(dp(12));
    addView(child, lp);
  }

  private void addPin(int id, Runnable click) {
    LinearLayout pin = new LinearLayout(a);
    pin.setOrientation(LinearLayout.VERTICAL);
    pin.setGravity(Gravity.CENTER_HORIZONTAL);
    TextView chip = new TextView(a);
    chip.setText(editor ? "Моя точка" : VenueCatalog.get(id).kind.shortName);
    chip.setTextSize(14);
    chip.setTypeface(Typeface.DEFAULT_BOLD);
    chip.setGravity(Gravity.CENTER);
    chip.setPadding(dp(10), 0, dp(10), 0);
    chip.setMinWidth(dp(56));
    chip.setElevation(dp(3));
    pin.addView(chip, -2, dp(36));
    View stem = new View(a);
    pin.addView(stem, dp(3), dp(8));
    View dot = new View(a);
    pin.addView(dot, dp(10), dp(10));
    pin.setContentDescription(editor ? "Моя точка" : VenueCatalog.get(id).name);
    if (click != null) pin.setOnClickListener(v -> click.run());
    pins.put(id, pin);
    map.addView(
        pin,
        new MapView.LayoutParams(
            -2, -2, geo(positions.get(id)), MapView.LayoutParams.BOTTOM_CENTER, 0, dp(5)));
  }

  private void pinTitle(String label) {
    LinearLayout pin = pins.get(selected);
    ((TextView) pin.getChildAt(0)).setText(label);
    pin.setContentDescription(label);
  }

  private final Runnable recluster = this::separatePins;

  private void clickPin(int id) {
    List<Integer> group = groups.get(id);
    if (group == null || group.size() < 2) {
      selectSite.accept(id);
      return;
    }
    List<VenueCatalog.Site> nearby = new ArrayList<>();
    for (int key : group) nearby.add(VenueCatalog.get(key));
    ((AthleteHomeActivity) a)
        .booking.pickSite(
            "Рядом на карте",
            nearby,
            site -> {
              selectSite.accept(site.id);
              focus(site.id);
            });
  }

  private void separatePins() {
    if (editor || released) return;
    groups.clear();
    List<Integer> order = new ArrayList<>(pins.keySet());
    order.remove(Integer.valueOf(selected));
    order.add(0, selected);
    Map<Integer, Point> anchors = new LinkedHashMap<>();
    for (int id : order) {
      Point here = map.getProjection().toPixels(geo(positions.get(id)), null);
      int owner = id;
      for (Map.Entry<Integer, Point> e : anchors.entrySet()) {
        Point p = e.getValue();
        if (Math.abs(here.x - p.x) < dp(74) && Math.abs(here.y - p.y) < dp(55)) {
          owner = e.getKey();
          break;
        }
      }
      if (owner == id) {
        anchors.put(id, here);
        groups.put(id, new ArrayList<>());
      }
      groups.get(owner).add(id);
      pins.get(id).setVisibility(owner == id ? VISIBLE : INVISIBLE);
    }
    for (Map.Entry<Integer, List<Integer>> entry : groups.entrySet()) {
      int id = entry.getKey(), count = entry.getValue().size();
      LinearLayout pin = pins.get(id);
      TextView title = (TextView) pin.getChildAt(0);
      String label = count > 1 ? String.valueOf(count) : VenueCatalog.get(id).kind.shortName;
      if (!label.contentEquals(title.getText())) title.setText(label);
      pin.setContentDescription(
          count > 1 ? "Площадок рядом · " + count : ((AthleteHomeActivity) a).providerName(id));
    }
  }

  void place(MapPoint p) {
    int i = selected;
    positions.put(i, p);
    pinTitle("Моя точка");
    MapView.LayoutParams lp = (MapView.LayoutParams) pins.get(i).getLayoutParams();
    lp.geoPoint = geo(p);
    pins.get(i).setLayoutParams(lp);
    select(selected);
    map.requestLayout();
    map.invalidate();
  }

  void select(int id) {
    selected = id;
    separatePins();
    for (int i : pins.keySet()) {
      LinearLayout pin = pins.get(i);
      boolean on = id == i;
      pin.setSelected(on);
      pin.setElevation(dp(on ? 5 : 2));
      int accent = a.sportColor(R.attr.sportButton);
      TextView chip = (TextView) pin.getChildAt(0);
      chip.setSelected(on);
      chip.setTextColor(on ? a.sportColor(R.attr.sportOnButton) : a.sportColor(R.attr.sportAccent));
      GradientDrawable fill = shape(on ? accent : a.sportColor(R.attr.sportSurface), 19);
      fill.setStroke(dp(1), accent);
      chip.setBackground(fill);
      pin.getChildAt(1).setBackgroundColor(accent);
      GradientDrawable dot = shape(accent, 6);
      dot.setStroke(dp(2), Color.WHITE);
      pin.getChildAt(2).setBackground(dot);
    }
    map.invalidate();
  }

  void focus(int id) {
    map.getController().animateTo(geo(positions.get(id)), Math.max(15.65d, zoom()), 350L);
  }

  @Override
  public boolean dispatchTouchEvent(MotionEvent event) {
    int action = event.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN && getParent() != null)
      getParent().requestDisallowInterceptTouchEvent(true);
    if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)
      getParent().requestDisallowInterceptTouchEvent(false);
    return super.dispatchTouchEvent(event);
  }

  private final Runnable statusCheck = () -> checkTiles();

  private void checkTiles() {
    ui.removeCallbacks(statusCheck);
    if (!isAttachedToWindow() || released) return;
    plus.setEnabled(map.canZoomIn());
    minus.setEnabled(map.canZoomOut());
    plus.setAlpha(plus.isEnabled() ? 1f : .45f);
    minus.setAlpha(minus.isEnabled() ? 1f : .45f);
    if (loaded()) {
      waitingSince = 0;
      message.setVisibility(GONE);
    } else {
      long now = SystemClock.elapsedRealtime();
      if (waitingSince == 0) waitingSince = now;
      boolean failed = now - waitingSince > 8000;
      message.setText(failed ? "Карта недоступна · Повторить" : "Загружаем карту…");
      message.setClickable(failed);
      message.setVisibility(VISIBLE);
    }
    ui.postDelayed(statusCheck, 1000);
  }

  @Override
  protected void onAttachedToWindow() {
    super.onAttachedToWindow();
    ui.removeCallbacks(dispose);
    a.getLifecycle().addObserver(this);
  }

  @Override
  public void onResume(LifecycleOwner owner) {
    map.onResume();
    ui.removeCallbacks(statusCheck);
    ui.postDelayed(statusCheck, 400);
  }

  @Override
  public void onPause(LifecycleOwner owner) {
    ui.removeCallbacks(statusCheck);
    map.onPause();
  }

  @Override
  protected void onDetachedFromWindow() {
    map.removeCallbacks(recluster);
    a.getLifecycle().removeObserver(this);
    ui.removeCallbacks(statusCheck);
    super.onDetachedFromWindow();
    // PageHost can reattach the page to its transition overlay within this frame.
    ui.post(dispose);
  }

  private void releaseIfDetached() {
    if (!isAttachedToWindow() && !released) {
      released = true;
      map.onDetach();
    }
  }
}

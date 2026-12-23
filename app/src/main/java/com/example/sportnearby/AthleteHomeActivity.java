package com.example.sportnearby;

import static com.example.sportnearby.VenueCatalog.*;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class AthleteHomeActivity extends ProtectedActivity {
  SharedPreferences prefs;
  LocalDb.Bookings bookings;
  String role;
  Screen screen = Screen.HOME, profileSource = Screen.HOME, bookingSource = Screen.HOME;
  Screen statusSource = Screen.SCHEDULE;
  int viewed;
  LinearLayout root;
  PageViews ui;
  private PageHost host;
  int blue, ink, muted, bg, surface, button;
  private long nextBoundary;
  private final Runnable updateStatus = () -> show(screen);

  final ProfilePhoto profilePhoto = new ProfilePhoto(this);
  final Reviews reviews = new Reviews(this);
  final CredentialFiles documents = new CredentialFiles(this);
  final Agenda agenda = new Agenda(this);
  final SavedProviders saved = new SavedProviders(this);
  final SessionSelection selection = new SessionSelection();
  final CatalogPage catalog = new CatalogPage(this);
  final MapPage map = new MapPage(this);
  final BookingPage booking = new BookingPage(this);
  final SchedulePage schedule = new SchedulePage(this);
  final ProviderDashboard dashboard = new ProviderDashboard(this);

  final androidx.activity.result.ActivityResultLauncher<Intent> openVenueMap =
      registerForActivityResult(
          new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
          result -> {
            if (result.getResultCode() == RESULT_OK) {
              if (screen == Screen.MAP) map.reset();
              show(screen);
            }
          });
  final NotificationSettings notifications = new NotificationSettings(this);
  final TrackerPage tracker = new TrackerPage(this);

  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    if (!Account.require(this)) return;
    androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
    prefs = Account.prefs(this);
    role = prefs.getString("user_role", "athlete");
    bookings = new LocalDb.Bookings(Account.db, Account.id());
    if (state == null) {
      if (getIntent().getBooleanExtra("showTracker", false)) screen = Screen.TRACKER;
      if (bookings.select(getIntent().getStringExtra("openBooking")) && bookings.visible(role)) {
        screen = Screen.STATUS;
      }
      if (prefs.getBoolean("setup", false)) screen = Screen.SETUP;
    } else {
      restore(state);
    }
    getOnBackPressedDispatcher()
        .addCallback(
            this,
            new androidx.activity.OnBackPressedCallback(true) {
              @Override
              public void handleOnBackPressed() {
                if (screen == Screen.HOME) finish();
                else if (screen == Screen.SETUP)
                  new PrivateProfile(AthleteHomeActivity.this).finish();
                else show(screen.back(bookingSource, profileSource, statusSource));
              }
            });
    createWindow();
    show(screen);
  }

  private void createWindow() {
    blue = sportColor(R.attr.sportAccent);
    ink = sportColor(R.attr.sportInk);
    muted = sportColor(R.attr.sportMuted);
    bg = sportColor(R.attr.sportBackground);
    surface = sportColor(R.attr.sportSurface);
    button = sportColor(R.attr.sportButton);

    setContentView(R.layout.activity_athlete_home);
    root = findViewById(R.id.homeRoot);
    host = new PageHost(this);
    ViewCompat.setOnApplyWindowInsetsListener(
        root,
        (v, in) -> {
          Insets b =
              in.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
          v.setPadding(b.left, b.top, b.right, 0);
          host.setBottomInset(b.bottom);
          return in;
        });
    Winter.update(this);
    ViewCompat.requestApplyInsets(root);
  }

  private void restore(Bundle state) {
    screen = Screen.restore(state.getString("screen"));
    profileSource = Screen.restore(state.getString("profileSource"));
    bookingSource = Screen.restore(state.getString("bookingSource"));
    statusSource = Screen.restore(state.getString("statusSource", Screen.SCHEDULE.key));
    viewed = state.getInt("viewed");
    bookings.select(state.getString("bookingId"));
    schedule.history = state.getBoolean("history");
    agenda.restore(state);
    dashboard.restore(state);
    map.restore(state);
    selection.restore(state, bookings);
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    if (bookings == null) return;
    out.putString("screen", screen.key);
    out.putString("profileSource", profileSource.key);
    out.putString("bookingSource", bookingSource.key);
    out.putString("statusSource", statusSource.key);
    out.putInt("viewed", viewed);
    out.putString("bookingId", bookings.id());
    out.putBoolean("history", schedule.history);
    agenda.save(out);
    dashboard.save(out);
    map.save(out);
    selection.save(out);
  }

  @Override
  protected void onStart() {
    super.onStart();
    if (root == null) return;
    watchStatus();
    BookingAlerts.schedule(this, bookings);
    notifications.syncAlerts();
    tracker.resume();
  }

  @Override
  protected void onStop() {
    if (root != null) root.removeCallbacks(updateStatus);
    tracker.pause();
    super.onStop();
  }

  private void watchStatus() {
    root.removeCallbacks(updateStatus);
    long now = System.currentTimeMillis();
    if (nextBoundary > 0 && now >= nextBoundary) {
      root.post(updateStatus);
      return;
    }
    nextBoundary = Long.MAX_VALUE;
    for (LocalDb.Bookings b : bookings.all(role))
      if (b.status().active()) {
        long end = b.start() + (b.status() == BookingStatus.CONFIRMED ? WorkWeek.HOUR : 0L);
        if (end > now) nextBoundary = Math.min(nextBoundary, end);
      }
    if (nextBoundary != Long.MAX_VALUE)
      root.postDelayed(updateStatus, Math.max(1, nextBoundary - now));
  }

  void show(Screen next) {
    Screen previous = screen;
    if (next == Screen.BOOKING && previous != Screen.BOOKING) bookingSource = previous;
    if (next != Screen.BOOKING) agenda.moving = "";
    if (next == Screen.STATUS)
      schedule.history = !(bookings.visible(role) && bookings.status().active());
    if (next == Screen.VENUES && previous != Screen.VENUE && previous != Screen.VENUES)
      selection.siteQuery = "";

    root.removeCallbacks(updateStatus);
    nextBoundary = 0;
    tracker.detach();
    notifications.detach();
    map.detach();
    screen = next;
    ScrollView scroll = new ScrollView(this);
    host.display(scroll, previous, next);
    LinearLayout body = column();
    body.setPadding(dp(20), dp(18), dp(20), dp(20));
    scroll.addView(body);
    ui = new PageViews(this, body);
    drawPage(next);
    watchStatus();
  }

  private void drawPage(Screen page) {
    switch (page) {
      case HOME:
        if (athlete()) new HomePage(this).draw();
        else dashboard.draw();
        break;
      case SEARCH:
        catalog.search();
        break;
      case VENUES:
        catalog.venues();
        break;
      case SAVED:
        catalog.savedPage();
        break;
      case MAP:
        map.draw();
        break;
      case BOOKING:
        booking.draw();
        break;
      case STATUS:
        new BookingDetails(this, bookings).draw();
        break;
      case SCHEDULE:
        schedule.draw();
        break;
      case REQUESTS:
        dashboard.requests();
        break;
      case TRAINER:
      case VENUE:
        new ProviderProfile(this).draw(viewed, false);
        break;
      case ATHLETE_PROFILE:
        new AthleteProfile(this).draw(false);
        break;
      case PROFILE:
        new SettingsPage(this).profile();
        break;
      case EDIT_PROFILE:
        new SettingsPage(this).editProfile();
        break;
      case SETUP:
        new PrivateProfile(this).setup();
        break;
      case TRACKER:
        tracker.draw();
        break;
      case SETTINGS:
        new SettingsPage(this).draw();
        break;
      case SECURITY:
        new SettingsPage(this).security();
        break;
      case NOTIFICATIONS:
        notifications.draw();
        break;
      case DESIGN:
        new DesignPage(this).draw();
        break;
      case THEMES:
        new DesignPage(this).themes();
        break;
      case DOCUMENTS:
        documents.draw();
        break;
      case HOURS:
        new CoachHours(this).draw();
        break;
    }
  }

  void refreshSelection() {
    int y = ((ScrollView) ui.body.getParent()).getScrollY();
    if (screen == Screen.MAP) map.refreshDetails();
    else show(screen);
    ScrollView scroll = (ScrollView) ui.body.getParent();
    scroll.post(() -> scroll.scrollTo(0, y));
  }

  void openProfile(int id) {
    profileSource = screen;
    viewed = id;
    show(id < COACHES.length ? Screen.TRAINER : Screen.VENUE);
  }

  void openBooking(String id) {
    if (!bookings.select(id) || !bookings.visible(role)) return;
    statusSource = screen == Screen.REQUESTS || screen == Screen.HOME ? screen : Screen.SCHEDULE;
    show(Screen.STATUS);
  }

  void changeRole() {
    startActivity(new Intent(this, RoleActivity.class));
  }

  boolean athlete() {
    return role.equals("athlete");
  }

  String providerName(int id) {
    return prefs.getString("name." + id, ProviderProfile.name(id));
  }

  int providerFor(String key) {
    boolean t = key.equals("trainer");
    int id = t ? bookings.coachId() : bookings.siteId();
    if (bookings.visible(key) && (t ? id >= 0 && id < COACHES.length : find(id) != null)) return id;
    return t ? 0 : 3;
  }

  int workingId() {
    if (athlete()) return 5;
    String key = "working." + role;
    int id = prefs.getInt(key, -1);
    if (id < 0) {
      id = providerFor(role);
      prefs.edit().putInt(key, id).apply();
    }
    return id;
  }

  void scrollReviews() {
    ScrollView list = (ScrollView) ui.body.getParent();
    View heading = ui.body.findViewWithTag("reviews");
    if (heading == null) return;
    if (heading.isLaidOut()) {
      list.smoothScrollTo(0, heading.getTop());
    } else {
      heading.addOnLayoutChangeListener(
          new View.OnLayoutChangeListener() {
            public void onLayoutChange(
                View view,
                int left,
                int top,
                int right,
                int bottom,
                int ol,
                int ot,
                int or,
                int ob) {
              view.removeOnLayoutChangeListener(this);
              list.post(() -> list.smoothScrollTo(0, view.getTop()));
            }
          });
    }
  }

  int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  GradientDrawable shape(int color, int radius) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(radius));
    return d;
  }

  LinearLayout column() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    return l;
  }

  LinearLayout row() {
    LinearLayout r = new LinearLayout(this);
    r.setGravity(android.view.Gravity.CENTER_VERTICAL);
    return r;
  }

  TextView text(String s, int size, int color, boolean bold) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(color);
    if (bold) t.setTypeface(null, Typeface.BOLD);
    t.setPadding(0, dp(5), 0, dp(5));
    return t;
  }

  void avatar(LinearLayout r, int image, int size) {
    ImageView i = new ImageView(this);
    profilePhoto.apply(i, image);
    i.setScaleType(ImageView.ScaleType.CENTER_CROP);
    i.setBackground(shape(surface, 16));
    i.setClipToOutline(true);
    if (size == 52) Winter.avatar(this, r, i, size);
    else r.addView(i, new LinearLayout.LayoutParams(dp(size), dp(size)));
  }

  int tone(int index, boolean fill) {
    boolean dark = Appearance.current(this) == Appearance.DARK;
    String[] colors =
        dark
            ? (fill
                ? new String[] {"#422F14", "#192F51", "#103A2B", "#472129", "#30373D"}
                : new String[] {"#FFD079", "#9CC6FF", "#78E9B3", "#FFA1AE", "#D0D6E1"})
            : (fill
                ? new String[] {"#FFF1D2", "#E7EFFF", "#DCF8EA", "#FFE6EA", "#EBEEF4"}
                : new String[] {"#885000", "#224FC0", "#086746", "#AF213D", "#485569"});
    return Color.parseColor(colors[index]);
  }

  void badge(LinearLayout parent, String title, int index) {
    TextView pill = text("●  " + title, 13, tone(index, false), true);
    pill.setPadding(dp(12), dp(7), dp(12), dp(7));
    pill.setBackground(shape(tone(index, true), 24));
    parent.addView(pill, new LinearLayout.LayoutParams(-2, -2));
  }

  android.graphics.drawable.Drawable icon(int res, int size) {
    android.graphics.drawable.Drawable d =
        androidx.appcompat.content.res.AppCompatResources.getDrawable(this, res).mutate();
    d.setTint(blue);
    d.setBounds(0, 0, dp(size), dp(size));
    return d;
  }

  TextView editHeading(String title, boolean editable, int size) {
    TextView t = text(title, size, ink, true);
    if (editable) {
      t.setCompoundDrawablePadding(dp(8));
      t.setCompoundDrawables(null, null, icon(R.drawable.ic_edit, 16), null);
    }
    return t;
  }
}

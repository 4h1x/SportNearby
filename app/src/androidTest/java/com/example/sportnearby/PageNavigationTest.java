package com.example.sportnearby;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.*;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.action.ViewActions;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class PageNavigationTest {
  private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
  private LocalDb originalDb;
  private SharedPreferences originalSession;
  private String uid;

  @Before
  public void createAccount() throws Exception {
    originalDb = Account.db;
    originalSession = Account.session;
    Account.db = new LocalDb(context, null);
    uid = Account.db.authenticate("pages@example.invalid", "sample123", true);
    Account.session = context.getSharedPreferences("navigation_test", Context.MODE_PRIVATE);
    Account.session.edit().putString("uid", uid).commit();
  }

  @After
  public void restoreAccount() {
    Account.db.close();
    Account.db = originalDb;
    Account.session = originalSession;
    if (uid != null) context.deleteSharedPreferences("local_" + uid);
    context.deleteSharedPreferences("navigation_test");
    if (Account.signedIn())
      BookingAlerts.schedule(context, new LocalDb.Bookings(Account.db, Account.id()));
  }

  private ActivityScenario<AthleteHomeActivity> launch(String role) {
    Account.prefs(context).edit().putString("user_role", role).commit();
    return ActivityScenario.launch(AthleteHomeActivity.class);
  }

  private static View findText(View view, String title) {
    if (view instanceof TextView && title.contentEquals(((TextView) view).getText())) return view;
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int i = 0; i < group.getChildCount(); i++) {
        View match = findText(group.getChildAt(i), title);
        if (match != null) return match;
      }
    }
    return null;
  }

  private static void click(AthleteHomeActivity a, String title) {
    View view = findText(a.ui.body, title);
    assertNotNull(title, view);
    while (!view.isClickable() && view.getParent() instanceof View) view = (View) view.getParent();
    assertTrue(title, view.performClick());
  }

  @Test
  public void entryLayoutsAndLoginModes() {
    Account.session.edit().remove("uid").commit();
    try (ActivityScenario<MainActivity> start = ActivityScenario.launch(MainActivity.class)) {
      start.onActivity(
          a -> {
            assertTrue(a.findViewById(R.id.btnLogin).isClickable());
            assertTrue(a.findViewById(R.id.btnRegister).isClickable());
          });
    }
    try (ActivityScenario<LoginActivity> form = ActivityScenario.launch(LoginActivity.class)) {
      form.onActivity(
          a -> {
            View fields = a.findViewById(R.id.registerFields);
            assertEquals(View.GONE, fields.getVisibility());
            a.findViewById(R.id.toggle).performClick();
            assertEquals(View.VISIBLE, fields.getVisibility());
          });
    }
    Account.session.edit().putString("uid", uid).commit();
    try (ActivityScenario<RoleActivity> roles = ActivityScenario.launch(RoleActivity.class)) {
      roles.onActivity(
          a -> {
            ViewGroup group = a.findViewById(R.id.radioGroupRoles);
            assertEquals(3, group.getChildCount());
            assertTrue(a.findViewById(R.id.btnContinueRole).isClickable());
          });
    }
  }

  @Test
  public void searchProfileAndBack() {
    try (ActivityScenario<AthleteHomeActivity> scenario = launch("athlete")) {
      scenario.onActivity(
          a -> {
            assertEquals(Screen.HOME, a.screen);
            assertTrue(a.findViewById(R.id.homeSearch).performClick());
            EditText query = a.findViewById(R.id.query);
            query.setText("Мария");
            ViewGroup results = a.findViewById(R.id.results);
            assertEquals(1, results.getChildCount());
            assertTrue(results.getChildAt(0).performClick());
            assertEquals(Screen.TRAINER, a.screen);
            a.getOnBackPressedDispatcher().onBackPressed();
            assertEquals(Screen.SEARCH, a.screen);
            assertTrue(a.findViewById(R.id.showVenues).performClick());
            assertEquals(Screen.VENUES, a.screen);
            ((EditText) a.findViewById(R.id.venueQuery)).setText("Пульс");
            click(a, "Студия «Пульс»");
            assertEquals(Screen.VENUE, a.screen);
            ViewGroup tabs = a.findViewById(R.id.tabRow);
            assertEquals(5, tabs.getChildCount());
            assertTrue(tabs.getChildAt(4).performClick());
            assertTrue(a.findViewById(R.id.openSettings).performClick());
            assertEquals(Screen.SETTINGS, a.screen);
            click(a, "Дизайн");
            click(a, "Темы");
            assertEquals(Screen.THEMES, a.screen);
          });
      scenario.recreate();
      scenario.onActivity(
          a -> {
            assertEquals(Screen.THEMES, a.screen);
            a.getOnBackPressedDispatcher().onBackPressed();
            assertEquals(Screen.DESIGN, a.screen);
            a.getOnBackPressedDispatcher().onBackPressed();
            assertEquals(Screen.SETTINGS, a.screen);
            for (Screen page :
                new Screen[] {
                  Screen.SECURITY,
                  Screen.EDIT_PROFILE,
                  Screen.NOTIFICATIONS,
                  Screen.SAVED,
                  Screen.TRACKER,
                  Screen.MAP
                }) {
              a.show(page);
              assertEquals(page, a.screen);
              assertTrue(a.ui.body.getChildCount() > 0);
            }
          });
    }
  }

  @Test
  public void oneBookingAcrossAllThreeRoles() {
    try (ActivityScenario<AthleteHomeActivity> scenario = launch("athlete")) {
      scenario.onActivity(
          a -> {
            a.openProfile(1);
            a.booking.startPair(VenueCatalog.get(4), 1);
            assertEquals(Screen.BOOKING, a.screen);
          });
      scenario.recreate();
      scenario.onActivity(
          a -> {
            assertEquals(Screen.BOOKING, a.screen);
            assertEquals(Screen.TRAINER, a.bookingSource);
            click(a, "Отправить заявку");
            assertEquals(Screen.STATUS, a.screen);
            assertEquals(2300, a.bookings.total());
            assertEquals(BookingStatus.WAITING, a.bookings.status());
            a.findViewById(R.id.back).performClick();
            assertEquals(Screen.SCHEDULE, a.screen);
            a.findViewById(R.id.history).performClick();
            assertTrue(a.schedule.history);
            a.findViewById(R.id.upcoming).performClick();
            assertFalse(a.schedule.history);
            click(a, a.bookings.text("date", ""));
            assertEquals(Screen.STATUS, a.screen);
          });
    }
    for (String role : new String[] {"trainer", "venue"}) {
      try (ActivityScenario<AthleteHomeActivity> scenario = launch(role)) {
        scenario.onActivity(
            a -> {
              ViewGroup tabs = a.findViewById(R.id.tabRow);
              assertEquals(4, tabs.getChildCount());
              assertTrue(tabs.getChildAt(1).performClick());
              assertEquals(Screen.REQUESTS, a.screen);
              click(a, "Ответить на заявку");
              assertEquals(View.VISIBLE, a.findViewById(R.id.bookingDecisions).getVisibility());
              if (role.equals("trainer")) {
                click(a, "Спортсмен");
                assertEquals(Screen.ATHLETE_PROFILE, a.screen);
                a.getOnBackPressedDispatcher().onBackPressed();
                assertEquals(Screen.STATUS, a.screen);
              }
              click(a, "Подтвердить");
              assertEquals(View.GONE, a.findViewById(R.id.bookingDecisions).getVisibility());
              a.findViewById(R.id.back).performClick();
              assertEquals(Screen.REQUESTS, a.screen);
              assertEquals(
                  role.equals("trainer") ? BookingStatus.PARTIAL : BookingStatus.CONFIRMED,
                  a.bookings.status());
              a.show(Screen.DOCUMENTS);
              if (role.equals("trainer")) a.show(Screen.HOURS);
            });
      }
    }
  }

  private void createTraining(AthleteHomeActivity a, boolean solo) {
    long start = WorkWeek.midnight(System.currentTimeMillis()) + 42 * WorkWeek.HOUR;
    assertTrue(
        a.bookings.create(
            VenueCatalog.get(solo ? 9 : 4),
            solo ? VenueCatalog.SOLO : 1,
            Agenda.format(start, "d MMMM yyyy · HH:mm"),
            start));
    a.show(Screen.STATUS);
  }

  private void tap(int id) {
    onView(withId(id)).perform(ViewActions.click());
  }

  @Test
  public void athleteCanMoveRepeatOrCancelFromOneMenu() {
    try (ActivityScenario<AthleteHomeActivity> scenario = launch("athlete")) {
      scenario.onActivity(
          a -> {
            createTraining(a, false);
            assertNull(findText(a.ui.body, "Повторить тренировку"));
            assertNull(findText(a.ui.body, "Сменить роль"));
            assertNull(findText(a.ui.body, "Открыть расписание"));
            assertNull(findText(a.ui.body, "Уведомления о тренировках"));
            assertEquals(View.GONE, a.findViewById(R.id.bookingDecisions).getVisibility());
          });
      tap(R.id.manageBooking);
      tap(R.id.repeatBooking);
      scenario.onActivity(
          a -> {
            assertEquals(Screen.BOOKING, a.screen);
            assertTrue(a.agenda.moving.isEmpty());
            assertEquals(a.bookings.siteId(), a.selection.site.id);
            assertEquals(a.bookings.coachId(), a.selection.coach);
            a.getOnBackPressedDispatcher().onBackPressed();
            assertEquals(Screen.STATUS, a.screen);
          });
      tap(R.id.manageBooking);
      tap(R.id.moveBooking);
      scenario.onActivity(
          a -> {
            String id = a.bookings.id();
            long before = a.bookings.start();
            assertEquals(id, a.agenda.moving);
            click(a, "Подтвердить перенос");
            assertEquals(id, a.bookings.id());
            assertNotEquals(before, a.bookings.start());
            assertEquals(1, a.bookings.all(a.role).size());
          });
      tap(R.id.manageBooking);
      tap(R.id.cancelBooking);
      tap(android.R.id.button2);
      scenario.onActivity(a -> assertEquals(BookingStatus.WAITING, a.bookings.status()));
      tap(R.id.manageBooking);
      tap(R.id.cancelBooking);
      tap(android.R.id.button1);
      scenario.onActivity(
          a -> {
            assertEquals(Screen.SCHEDULE, a.screen);
            assertTrue(a.schedule.history);
            assertEquals(BookingStatus.CANCELLED, a.bookings.status());
            a.openBooking(a.bookings.id());
            click(a, "Повторить тренировку");
            assertEquals(Screen.BOOKING, a.screen);
            click(a, "Отправить заявку");
            assertEquals(2, a.bookings.all(a.role).size());
          });
    }
  }

  @Test
  public void soloRemovalNeedsConfirmation() {
    try (ActivityScenario<AthleteHomeActivity> scenario = launch("athlete")) {
      scenario.onActivity(a -> createTraining(a, true));
      tap(R.id.manageBooking);
      onView(withText(R.string.remove_training)).perform(ViewActions.click());
      scenario.onActivity(a -> assertEquals(BookingStatus.CONFIRMED, a.bookings.status()));
      tap(android.R.id.button1);
      scenario.onActivity(a -> assertEquals(BookingStatus.CANCELLED, a.bookings.status()));
    }
  }

  @Test
  public void declineRequiresConfirmation() {
    try (ActivityScenario<AthleteHomeActivity> scenario = launch("trainer")) {
      scenario.onActivity(a -> createTraining(a, false));
      tap(R.id.declineBooking);
      tap(android.R.id.button2);
      scenario.onActivity(a -> assertTrue(a.bookings.pending("trainer")));
      tap(R.id.declineBooking);
      tap(android.R.id.button1);
      scenario.onActivity(a -> assertEquals(BookingStatus.REJECTED, a.bookings.status()));
    }
  }
}

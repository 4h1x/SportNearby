package com.example.sportnearby;

import static org.junit.Assert.*;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.UUID;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class LocalDbTest {
  @Test
  public void accountsAndBookings() throws Exception {
    Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    String email = UUID.randomUUID() + "@example.invalid";
    try (LocalDb db = new LocalDb(context, "db-test.sqlite")) {
      String uid = db.authenticate(email, "sample123", true);
      assertNull(db.authenticate(email, "password", false));
      assertEquals(
          uid, db.authenticate(email.toUpperCase(java.util.Locale.ROOT), "sample123", false));
      LocalDb.Bookings b = new LocalDb.Bookings(db, uid);
      assertFalse(b.exists());
      b.create(
          VenueCatalog.get(6),
          2,
          "Завтра",
          new TrainingSlots(System.currentTimeMillis()).at(1, 0).getTimeInMillis());
      b.decide("trainer_ok", "trainer");
      b = new LocalDb.Bookings(db, uid);
      assertTrue(b.flag("trainer_ok"));
      assertFalse(b.flag("venue_ok"));
      b.decide("venue_ok", "venue");
      assertTrue(b.flag("venue_ok"));
      assertEquals(3000, b.total());
      String other = db.authenticate("second" + email, "other123", true);
      assertFalse(new LocalDb.Bookings(db, other).exists());
      b.decide("cancelled", "athlete");
      b.create(
          VenueCatalog.get(4),
          1,
          "Позже",
          new TrainingSlots(System.currentTimeMillis()).at(2, 0).getTimeInMillis());
      assertEquals(1, b.past("athlete").size());
      assertEquals("Отменена", b.past("athlete").get(0).status().title);
      b.decide("rejected", "venue");
      assertTrue(b.flag("rejected"));
      assertEquals("venue", b.text("declinedBy", ""));
    } finally {
      context.deleteDatabase("db-test.sqlite");
    }
  }

  @Test
  public void updateLoginKeepsBookingsAndRejectsDuplicateEmail() throws Exception {
    Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    String dbName = "login-" + UUID.randomUUID() + ".sqlite";
    try (LocalDb db = new LocalDb(context, dbName)) {
      String uid = db.authenticate("one@example.invalid", "sample123", true);
      db.authenticate("two@example.invalid", "other123", true);
      new LocalDb.Bookings(db, uid)
          .create(
              VenueCatalog.get(6),
              2,
              "Завтра",
              new TrainingSlots(System.currentTimeMillis()).at(1, 0).getTimeInMillis());
      assertFalse(db.updateLogin(uid, "wrong123", true, "new@example.invalid"));
      assertFalse(db.updateLogin(uid, "wrong123", false, "changed123"));
      try {
        db.updateLogin(uid, "sample123", true, "TWO@example.invalid");
        fail("Duplicate address");
      } catch (android.database.sqlite.SQLiteConstraintException expected) {
      }
      assertEquals("one@example.invalid", db.email(uid));
      assertTrue(db.updateLogin(uid, "sample123", true, " NEW@example.invalid "));
      assertEquals("new@example.invalid", db.email(uid));
      assertNull(db.authenticate("one@example.invalid", "sample123", false));
      assertTrue(db.updateLogin(uid, "sample123", false, "changed123"));
      assertNull(db.authenticate("new@example.invalid", "sample123", false));
      assertEquals(uid, db.authenticate("new@example.invalid", "changed123", false));
      assertEquals(3000, new LocalDb.Bookings(db, uid).total());
    } finally {
      context.deleteDatabase(dbName);
    }
  }

  @Test
  public void outdoorParticipationAndHistory() throws Exception {
    Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
    String name = "sessions-" + UUID.randomUUID() + ".sqlite";
    try (LocalDb db = new LocalDb(c, name)) {
      String uid = db.authenticate("outdoor@example.invalid", "sample123", true);
      LocalDb.Bookings b = new LocalDb.Bookings(db, uid);
      long time = new TrainingSlots(System.currentTimeMillis()).at(1, 0).getTimeInMillis();
      b.create(VenueCatalog.get(8), VenueCatalog.SOLO, "Завтра", time);
      b = new LocalDb.Bookings(db, uid);
      assertTrue(b.solo());
      assertEquals(0, b.total());
      assertEquals(BookingStatus.CONFIRMED, b.status());
      assertFalse(b.visible("trainer"));
      assertFalse(b.visible("venue"));
      assertFalse(b.flag("trainer_ok"));
      assertFalse(b.flag("venue_ok"));
      b.decide("rejected", "trainer");
      assertEquals(BookingStatus.CONFIRMED, b.status());
      b.decide("cancelled", "athlete");
      assertEquals(BookingStatus.CANCELLED, b.status());
      b.create(VenueCatalog.get(9), 1, "Завтра", time);
      assertTrue(b.visible("trainer"));
      assertFalse(b.visible("venue"));
      assertEquals(1500, b.total());
      assertEquals(BookingStatus.WAITING, b.status());
      b.decide("venue_ok", "venue");
      assertFalse(b.flag("venue_ok"));
      b.decide("trainer_ok", "trainer");
      b = new LocalDb.Bookings(db, uid);
      assertEquals(BookingStatus.CONFIRMED, b.status());
      assertEquals(9, b.siteId());
      assertEquals(1, b.coachId());
      b.decide("cancelled", "athlete");
      b.create(VenueCatalog.get(3), 0, "Послезавтра", time + 86400000);
      assertEquals(0, b.past("venue").size());
      assertEquals(1, b.past("trainer").size());
      assertEquals(2, b.past("athlete").size());
      b.decide("venue_ok", "venue");
      assertEquals(BookingStatus.PARTIAL, b.status());
      b.decide("trainer_ok", "trainer");
      assertEquals(BookingStatus.CONFIRMED, b.status());
    } finally {
      c.deleteDatabase(name);
    }
  }

  @Test
  public void existingBookingSurvivesUpgrade() throws Exception {
    Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
    String name = "upgrade-" + UUID.randomUUID() + ".sqlite";
    try {
      try (android.database.sqlite.SQLiteDatabase old = c.openOrCreateDatabase(name, 0, null)) {
        old.execSQL(
            "CREATE TABLE bookings(id INTEGER PRIMARY KEY,uid TEXT,trainer TEXT,venue TEXT,date"
                + " TEXT,start INTEGER,total INTEGER,trainer_ok INTEGER,venue_ok INTEGER,rejected"
                + " INTEGER,cancelled INTEGER,declinedBy TEXT)");
        old.execSQL(
            "INSERT INTO bookings VALUES(21,'abc','Мария Соколова','Студия"
                + " «Пульс»','Завтра',?,2350,1,0,0,0,'')",
            new Object[] {
              new TrainingSlots(System.currentTimeMillis()).at(1, 0).getTimeInMillis()
            });
        old.setVersion(1);
      }
      try (LocalDb db = new LocalDb(c, name)) {
        LocalDb.Bookings b = new LocalDb.Bookings(db, "abc");
        assertEquals(4, b.siteId());
        assertEquals(1, b.coachId());
        assertTrue(b.needsVenue());
        assertEquals(2350, b.total());
        assertEquals(BookingStatus.PARTIAL, b.status());
        b.decide("venue_ok", "venue");
        assertEquals(BookingStatus.CONFIRMED, b.status());
      }
    } finally {
      c.deleteDatabase(name);
    }
  }

  @Test
  public void manySessionsAndWorkingHours() throws Exception {
    Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
    String name = "sessions-" + UUID.randomUUID() + ".sqlite";
    try (LocalDb db = new LocalDb(c, name)) {
      String uid = db.authenticate("+7 999 000 12 34", "example1", true);
      assertEquals(uid, db.authenticate("8 (999) 000-12-34", "example1", false));
      LocalDb.Bookings b = new LocalDb.Bookings(db, uid);
      long time = new TrainingSlots(System.currentTimeMillis()).at(1, 0).getTimeInMillis();
      VenueCatalog.Site gym = VenueCatalog.get(7), park = VenueCatalog.get(8);
      assertFalse(b.create(gym, 2, "Утро", time));
      WorkWeek week = new WorkWeek(false);
      week.days[WorkWeek.day(WorkWeek.date(time))] = (1 << 6) | (1 << 10);
      b.saveWeek(gym, 2, week);
      assertTrue(b.create(gym, 2, "Утро", time));
      String id = b.id();
      b.decide("trainer_ok", "trainer");
      b.decide("venue_ok", "venue");
      assertEquals(BookingStatus.CONFIRMED, b.status());
      assertFalse(b.create(park, VenueCatalog.SOLO, "Пересечение", time + 1800000));
      assertTrue(b.create(park, VenueCatalog.SOLO, "После", time + 3600000));
      String other = b.id();
      assertEquals(2, b.all("athlete").size());
      assertEquals(1, b.all("trainer").size());
      assertTrue(b.select(id));
      assertFalse(b.reserve(gym, 2, "Занято", time + 3600000, id));
      assertEquals(time, b.start());
      assertTrue(b.reserve(gym, 2, "Полдень", time + 7200000, id));
      assertEquals(id, b.id());
      assertEquals(BookingStatus.WAITING, b.status());
      assertFalse(b.flag("trainer_ok"));
      assertFalse(b.flag("venue_ok"));
      assertTrue(b.select(other));
      assertEquals(BookingStatus.CONFIRMED, b.status());
      b.decide("cancelled", "athlete");
      assertTrue(b.create(park, VenueCatalog.SOLO, "Повтор", time + 3600000));
      assertEquals(3, b.all("athlete").size());
      assertEquals(1, b.past("athlete").size());
      b.saveWeek(gym, 2, new WorkWeek(false));
      assertFalse(b.accepts(gym, 2));
      assertTrue(b.select(id));
      assertTrue(b.status().active());
      String uid2 = db.authenticate("second@example.invalid", "example1", true);
      LocalDb.Bookings otherUser = new LocalDb.Bookings(db, uid2);
      assertFalse(otherUser.select(id));
      assertTrue(otherUser.all("athlete").isEmpty());
      assertTrue(otherUser.create(park, VenueCatalog.SOLO, "Отдельный аккаунт", time + 3600000));
    } finally {
      c.deleteDatabase(name);
    }
  }

  @Test
  public void upgradeFromSportNearby20PreservesData() throws Exception {
    Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
    String name = "upgrade20-" + UUID.randomUUID() + ".sqlite";
    try {
      long start = new TrainingSlots(System.currentTimeMillis()).at(2, 0).getTimeInMillis();
      try (android.database.sqlite.SQLiteDatabase old = c.openOrCreateDatabase(name, 0, null)) {
        old.execSQL(
            "CREATE TABLE bookings(id INTEGER PRIMARY KEY,uid TEXT,trainer TEXT,venue TEXT,date"
                + " TEXT,start INTEGER,total INTEGER,trainer_ok INTEGER,venue_ok INTEGER,rejected"
                + " INTEGER,cancelled INTEGER,declinedBy TEXT,site_id INTEGER,coach_id"
                + " INTEGER,needs_venue INTEGER)");
        old.execSQL(
            "INSERT INTO bookings VALUES(3,'abc','Мария Соколова','Студия"
                + " «Пульс»','Завтра',?,2300,1,1,0,0,'',4,1,1)",
            new Object[] {start});
        old.execSQL(
            "INSERT INTO bookings VALUES(4,'abc','Самостоятельно','Воркаут в"
                + " Лужниках','Вчера',?,0,0,0,0,1,'',8,-2,0)",
            new Object[] {start - 4 * 86400000L});
        old.setVersion(2);
      }
      try (LocalDb db = new LocalDb(c, name)) {
        LocalDb.Bookings b = new LocalDb.Bookings(db, "abc");
        assertEquals(2, b.all("athlete").size());
        assertEquals(1, b.all("trainer").size());
        assertTrue(b.solo());
        assertEquals(BookingStatus.CANCELLED, b.status());
        assertTrue(b.select("3"));
        assertEquals(BookingStatus.CONFIRMED, b.status());
        assertEquals(2300, b.total());
        assertTrue(b.conflict(start, ""));
        assertTrue(b.accepts(VenueCatalog.get(4), 1));
        assertEquals(1, b.past("athlete").size());
      }
    } finally {
      c.deleteDatabase(name);
    }
  }
}

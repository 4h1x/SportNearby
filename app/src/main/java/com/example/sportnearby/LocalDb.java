package com.example.sportnearby;

import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.os.Build;
import java.security.*;
import java.util.*;

final class LocalDb extends SQLiteOpenHelper {
  LocalDb(Context c) {
    this(c, "sportnearby.db");
  }

  LocalDb(Context c, String name) {
    super(c, name, null, 3);
  }

  @Override
  public void onConfigure(SQLiteDatabase db) {
    db.setForeignKeyConstraintsEnabled(true);
  }

  @Override
  public void onCreate(SQLiteDatabase db) {
    db.execSQL(
        "CREATE TABLE users(uid TEXT PRIMARY KEY NOT NULL,email TEXT NOT NULL UNIQUE,salt BLOB NOT"
            + " NULL,algorithm TEXT NOT NULL,digest BLOB NOT NULL)");
    db.execSQL(
        "CREATE TABLE bookings(id INTEGER PRIMARY KEY,uid TEXT NOT NULL REFERENCES"
            + " users(uid),trainer TEXT NOT NULL,venue TEXT NOT NULL,date TEXT NOT NULL,start"
            + " INTEGER NOT NULL,total INTEGER NOT NULL,trainer_ok INTEGER DEFAULT 0,venue_ok"
            + " INTEGER DEFAULT 0,rejected INTEGER DEFAULT 0,cancelled INTEGER DEFAULT 0,declinedBy"
            + " TEXT DEFAULT '')");
    db.execSQL("CREATE INDEX by_owner ON bookings(uid,id)");
    addParticipants(db);
    addSchedule(db);
  }

  private static void addSchedule(SQLiteDatabase db) {
    db.execSQL("CREATE INDEX IF NOT EXISTS by_start ON bookings(uid,start)");
    db.execSQL(
        "CREATE TABLE work_week(uid TEXT NOT NULL,coach INTEGER NOT NULL,site INTEGER NOT NULL,days"
            + " TEXT NOT NULL,PRIMARY KEY(uid,coach,site))");
  }

  private static void addParticipants(SQLiteDatabase db) {
    db.execSQL("ALTER TABLE bookings ADD COLUMN site_id INTEGER");
    db.execSQL("ALTER TABLE bookings ADD COLUMN coach_id INTEGER");
    db.execSQL("ALTER TABLE bookings ADD COLUMN needs_venue INTEGER NOT NULL DEFAULT 1");
  }

  @Override
  public void onUpgrade(SQLiteDatabase db, int before, int after) {
    if (before < 3) addSchedule(db);
    if (before < 2) {
      addParticipants(db);
      for (VenueCatalog.Site site : VenueCatalog.SITES)
        db.execSQL(
            "UPDATE bookings SET site_id=? WHERE venue=?", new Object[] {site.id, site.name});
      for (int i = 0; i < VenueCatalog.COACHES.length; i++)
        db.execSQL(
            "UPDATE bookings SET coach_id=? WHERE trainer=?",
            new Object[] {i, VenueCatalog.COACHES[i]});
    }
  }

  String authenticate(String address, String password, boolean register)
      throws GeneralSecurityException {
    String email = Identity.login(address);
    if (!Identity.valid(email)) throw new IllegalArgumentException();
    SQLiteDatabase db = getWritableDatabase();
    if (register) {
      String uid = UUID.randomUUID().toString();
      ContentValues v = passwordValues(password);
      v.put("uid", uid);
      v.put("email", email);
      db.insertOrThrow("users", null, v);
      return uid;
    }
    try (Cursor c =
        db.rawQuery(
            "SELECT uid,salt,algorithm,digest FROM users WHERE email=?", new String[] {email})) {
      if (!c.moveToFirst()) return null;
      return MessageDigest.isEqual(
              c.getBlob(3), Password.derive(password, c.getBlob(1), c.getString(2)))
          ? c.getString(0)
          : null;
    }
  }

  private ContentValues passwordValues(String password) throws GeneralSecurityException {
    byte[] salt = Password.salt();
    String algorithm = Build.VERSION.SDK_INT >= 26 ? "PBKDF2WithHmacSHA256" : "PBKDF2WithHmacSHA1";
    ContentValues values = new ContentValues();
    values.put("salt", salt);
    values.put("algorithm", algorithm);
    values.put("digest", Password.derive(password, salt, algorithm));
    return values;
  }

  String email(String uid) {
    try (Cursor row =
        getReadableDatabase().rawQuery("SELECT email FROM users WHERE uid=?", new String[] {uid})) {
      return row.moveToFirst() ? row.getString(0) : "";
    }
  }

  boolean updateLogin(String uid, String current, boolean changeEmail, String value)
      throws GeneralSecurityException {
    String address = email(uid);
    if (address.isEmpty() || !uid.equals(authenticate(address, current, false))) return false;
    ContentValues values;
    if (changeEmail) {
      String next = Identity.login(value);
      if (!Identity.valid(next)) throw new IllegalArgumentException();
      values = new ContentValues();
      values.put("email", next);
    } else {
      if (value.length() < 6 || value.equals(current)) throw new IllegalArgumentException();
      values = passwordValues(value);
    }
    return getWritableDatabase()
            .update("users", values, "uid=? AND email=?", new String[] {uid, address})
        == 1;
  }

  static final class Bookings {
    private final SQLiteDatabase db;
    private final String uid;
    private ContentValues selectedRow;

    Bookings(LocalDb helper, String uid) {
      this.uid = uid;
      db = helper.getWritableDatabase();
      reload();
    }

    private Bookings(SQLiteDatabase db, String uid, Cursor row) {
      this.uid = uid;
      this.db = db;
      selectedRow = new ContentValues();
      DatabaseUtils.cursorRowToContentValues(row, selectedRow);
    }

    private void reload() {
      selectedRow = new ContentValues();
      try (Cursor row =
          db.rawQuery(
              "SELECT * FROM bookings WHERE uid=? ORDER BY id DESC LIMIT 1", new String[] {uid})) {
        if (row.moveToFirst()) DatabaseUtils.cursorRowToContentValues(row, selectedRow);
      }
    }

    String id() {
      return text("id", "");
    }

    boolean select(String id) {
      if (id == null || id.isEmpty()) return false;
      try (Cursor c =
          db.rawQuery("SELECT * FROM bookings WHERE uid=? AND id=?", new String[] {uid, id})) {
        if (!c.moveToFirst()) return false;
        selectedRow = new ContentValues();
        DatabaseUtils.cursorRowToContentValues(c, selectedRow);
        return true;
      }
    }

    List<Bookings> all(String role) {
      List<Bookings> rows = new ArrayList<>();
      try (Cursor c =
          db.rawQuery("SELECT * FROM bookings WHERE uid=? ORDER BY start,id", new String[] {uid})) {
        while (c.moveToNext()) {
          Bookings item = new Bookings(db, uid, c);
          if (item.visible(role)) rows.add(item);
        }
      }
      return rows;
    }

    boolean pending(String role) {
      return visible(role) && !"athlete".equals(role) && status().active() && !flag(role + "_ok");
    }

    WorkWeek week(VenueCatalog.Site site, int coach) {
      if (coach == VenueCatalog.SOLO) {
        WorkWeek free = new WorkWeek(false);
        if (site.openAccess()) Arrays.fill(free.days, Integer.MAX_VALUE);
        return free;
      }
      if (coach < 0 || coach >= VenueCatalog.COACHES.length) return new WorkWeek(false);
      try (Cursor c =
          db.rawQuery(
              "SELECT days FROM work_week WHERE uid=? AND coach=? AND site=?",
              new String[] {uid, "" + coach, "" + site.id})) {
        return c.moveToFirst() ? WorkWeek.read(c.getString(0)) : new WorkWeek(site.accepts(coach));
      }
    }

    void saveWeek(VenueCatalog.Site site, int coach, WorkWeek week) {
      if (coach < 0 || coach >= VenueCatalog.COACHES.length) throw new IllegalArgumentException();
      db.execSQL(
          "INSERT OR REPLACE INTO work_week(uid,coach,site,days) VALUES(?,?,?,?)",
          new Object[] {uid, coach, site.id, week.encode()});
    }

    boolean accepts(VenueCatalog.Site site, int coach) {
      return week(site, coach).open();
    }

    boolean conflict(long time, String except) {
      try (Cursor c =
          db.rawQuery(
              "SELECT * FROM bookings WHERE uid=? AND start>? AND start<? AND rejected=0 AND"
                  + " cancelled=0",
              new String[] {uid, "" + (time - WorkWeek.HOUR), "" + (time + WorkWeek.HOUR)})) {
        while (c.moveToNext()) {
          Bookings b = new Bookings(db, uid, c);
          if (!b.id().equals(except) && b.status().active()) return true;
        }
      }
      return false;
    }

    BookingStatus status() {
      return BookingStatus.session(
          needsVenue(),
          solo(),
          flag("trainer_ok"),
          flag("venue_ok"),
          flag("rejected"),
          flag("cancelled"),
          start(),
          System.currentTimeMillis());
    }

    boolean needsVenue() {
      return !exists() || flag("needs_venue");
    }

    boolean solo() {
      return coachId() == VenueCatalog.SOLO;
    }

    int coachId() {
      Integer id = selectedRow.getAsInteger("coach_id");
      return id == null ? VenueCatalog.NONE : id;
    }

    int siteId() {
      Integer id = selectedRow.getAsInteger("site_id");
      return id == null ? VenueCatalog.NONE : id;
    }

    boolean visible(String role) {
      return exists() && participates(role, needsVenue(), solo());
    }

    private static boolean participates(String role, boolean needsVenue, boolean solo) {
      return !("venue".equals(role) && !needsVenue || "trainer".equals(role) && solo);
    }

    boolean exists() {
      return selectedRow.containsKey("id");
    }

    String text(String key, String fallback) {
      return selectedRow.containsKey(key) ? selectedRow.getAsString(key) : fallback;
    }

    boolean flag(String key) {
      return "1".equals(text(key, "0"));
    }

    long start() {
      return exists() ? selectedRow.getAsLong("start") : 0;
    }

    int total() {
      return exists() ? selectedRow.getAsInteger("total") : 0;
    }

    boolean create(VenueCatalog.Site site, int coach, String date, long start) {
      return reserve(site, coach, date, start, "");
    }

    boolean reserve(VenueCatalog.Site site, int coach, String date, long start, String moveId) {
      db.beginTransaction();
      try {
        if (start <= System.currentTimeMillis()
            || !week(site, coach).allows(start)
            || conflict(start, moveId)) return false;
        boolean moving = !moveId.isEmpty();
        if (moving
            && (!select(moveId)
                || !status().active()
                || start() == start
                || start() <= System.currentTimeMillis()
                || siteId() != site.id
                || coachId() != coach)) return false;
        ContentValues v = new ContentValues();
        v.put("uid", uid);
        v.put("site_id", site.id);
        v.put("coach_id", coach);
        v.put("needs_venue", !site.openAccess());
        v.put(
            "trainer",
            coach == VenueCatalog.SOLO ? VenueCatalog.SOLO_NAME : VenueCatalog.COACHES[coach]);
        v.put("venue", site.name);
        v.put("date", date);
        v.put("start", start);
        v.put("total", moving ? total() : VenueCatalog.cost(site, coach));
        v.put("trainer_ok", 0);
        v.put("venue_ok", 0);
        String saved = moveId;
        if (moving) {
          if (db.update("bookings", v, "uid=? AND id=?", new String[] {uid, moveId}) != 1)
            return false;
        } else saved = Long.toString(db.insertOrThrow("bookings", null, v));
        if (!select(saved)) return false;
        db.setTransactionSuccessful();
        return true;
      } finally {
        db.endTransaction();
      }
    }

    void decide(String field, String role) {
      if (!select(id()) || !visible(role) || !status().active()) return;
      boolean cancelling = "athlete".equals(role) && "cancelled".equals(field);
      boolean responding =
          !"athlete".equals(role)
              && !flag(role + "_ok")
              && ("rejected".equals(field) || field.equals(role + "_ok"));
      if (!cancelling && !responding) return;
      ContentValues v = new ContentValues();
      v.put(field, 1);
      if (field.equals("rejected")) v.put("declinedBy", role);
      db.update(
          "bookings",
          v,
          "uid=? AND id=? AND rejected=0 AND cancelled=0",
          new String[] {uid, text("id", "")});
      select(id());
    }

    List<Bookings> past(String role) {
      List<Bookings> entries = all(role);
      entries.removeIf(b -> b.status().active());
      Collections.reverse(entries);
      return entries;
    }
  }
}

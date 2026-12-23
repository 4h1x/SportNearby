package com.example.sportnearby;

import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

public class RequestFilterTest {
  private final RequestFilter f = new RequestFilter();

  private long at(int day, int hour) {
    Calendar c = Calendar.getInstance(TimeZone.getTimeZone("Europe/Moscow"));
    c.clear();
    c.set(2026, 11, day, hour, 0);
    return c.getTimeInMillis();
  }

  private boolean matches(int day, int hour) {
    return f.matches(at(day, hour), BookingStatus.REJECTED, false, at(31, 23));
  }

  @Test
  public void dateRanges() {
    f.day = 1;
    assertTrue(matches(31, 0));
    assertFalse(matches(32, 0));
    f.day = 2;
    assertTrue(matches(32, 0));
    assertFalse(matches(33, 0));
    f.day = 3;
    assertTrue(matches(37, 23));
    assertFalse(matches(38, 0));
    f.day = 4;
    assertTrue(matches(30, 23));
    assertFalse(matches(31, 0));
  }

  @Test
  public void hours() {
    f.hour = 1;
    assertTrue(matches(31, 11));
    assertFalse(matches(31, 12));
    f.hour = 2;
    assertTrue(matches(31, 12));
    assertFalse(matches(31, 18));
    f.hour = 3;
    assertTrue(matches(31, 18));
  }

  @Test
  public void intersection() {
    f.day = 2;
    f.hour = 2;
    f.status = BookingStatus.REJECTED.ordinal() + 2;
    assertTrue(matches(32, 12));
    assertFalse(matches(32, 19));
    assertFalse(matches(31, 12));
    f.status = BookingStatus.CONFIRMED.ordinal() + 2;
    assertFalse(matches(32, 12));
  }

  @Test
  public void roleSpecificPending() {
    f.status = 1;
    assertTrue(f.matches(1, BookingStatus.PARTIAL, true, 0));
    assertFalse(f.matches(1, BookingStatus.PARTIAL, false, 0));
  }
}

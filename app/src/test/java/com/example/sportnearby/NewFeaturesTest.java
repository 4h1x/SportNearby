package com.example.sportnearby;

import static org.junit.Assert.*;

import org.junit.Test;

public class NewFeaturesTest {
  @Test
  public void russianLocalAndInternationalPhones() {
    assertEquals("+79990001234", Identity.phone("8 (999) 000-12-34"));
    assertEquals("+79990001234", Identity.phone("+7 999 000 12 34"));
    assertEquals("+79990001234", Identity.phone("9990001234"));
    assertEquals("+12025550183", Identity.phone("+1 202 555 0183"));
    assertEquals("", Identity.phone("abc+79990001234"));
    assertEquals("", Identity.phone("12345"));
    assertEquals("name@example.com", Identity.login(" Name@EXAMPLE.Com "));
  }

  @Test
  public void indexIsOnlyNumeric() {
    assertEquals("ИМТ · 22,2 кг/м²", BodyIndex.summary("180", "72"));
    assertEquals("ИМТ · 22,2 кг/м²", BodyIndex.summary("180,0", "72.0"));
    assertEquals("", BodyIndex.summary("", "70"));
    assertEquals("", BodyIndex.summary("0", "80"));
    assertEquals("", BodyIndex.summary("135", "-22"));
  }

  @Test
  public void adjacentHoursAllowed() {
    assertFalse(WorkWeek.overlap(0, WorkWeek.HOUR));
    assertTrue(WorkWeek.overlap(WorkWeek.HOUR - 1, 0));
    assertTrue(WorkWeek.overlap(0, WorkWeek.HOUR / 2));
  }

  @Test
  public void customWeekRoundTrip() {
    WorkWeek w = new WorkWeek(false);
    long date = System.currentTimeMillis();
    int day = WorkWeek.day(WorkWeek.date(date));
    w.days[day] = (1 << 30) | 1;
    WorkWeek read = WorkWeek.read(w.encode());
    assertEquals("07:00  ·  22:00", read.summary(day));
    assertTrue(read.allows(WorkWeek.start(date, 0)));
    assertTrue(read.allows(WorkWeek.start(date, 30)));
    assertFalse(read.allows(WorkWeek.start(date, 30) + 1));
    assertFalse(read.allows(WorkWeek.start(date, 0) + 24 * WorkWeek.HOUR));
    assertTrue(read.open());
  }
}

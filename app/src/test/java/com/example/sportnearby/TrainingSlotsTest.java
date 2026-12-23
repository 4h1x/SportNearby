package com.example.sportnearby;

import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

public class TrainingSlotsTest {
  private TrainingSlots at(int h, int m) {
    Calendar c = Calendar.getInstance(TimeZone.getTimeZone("Europe/Moscow"));
    c.clear();
    c.set(2026, Calendar.DECEMBER, 31, h, m);
    return new TrainingSlots(c.getTimeInMillis());
  }

  @Test
  public void onlyFutureTimes() {
    assertEquals(0, at(9, 59).firstTime(0));
    assertEquals(1, at(10, 0).firstTime(0));
    assertEquals(2, at(12, 0).firstTime(0));
    assertEquals(3, at(19, 29).firstTime(0));
  }

  @Test
  public void afterLastTime() {
    TrainingSlots s = at(19, 30);
    assertEquals(1, s.firstDay());
    assertEquals(0, s.firstTime(1));
    assertEquals(2027, s.at(1, 0).get(Calendar.YEAR));
  }

  @Test
  public void selectedTimeIsMoscowTime() {
    Calendar c = at(23, 54).at(1, 3);
    assertEquals(19, c.get(Calendar.HOUR_OF_DAY));
    assertEquals(30, c.get(Calendar.MINUTE));
    assertEquals("Europe/Moscow", c.getTimeZone().getID());
  }
}

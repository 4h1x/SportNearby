package com.example.sportnearby;

import static org.junit.Assert.*;

import java.util.Calendar;
import org.junit.Test;

public class StepTotalsTest {
  @Test
  public void onlyCountsChangesAfterStarting() {
    assertEquals(0, StepTotals.delta(-1, 2700));
    assertEquals(6, StepTotals.delta(2700, 2706));
    assertEquals(0, StepTotals.delta(2706, 2706));
    assertEquals(0, StepTotals.delta(2706, 1));
    assertEquals(3, StepTotals.delta(1, 4));
  }

  @Test
  public void rollsOverAtLocalMidnight() {
    Calendar d = Calendar.getInstance();
    d.clear();
    d.set(2026, Calendar.DECEMBER, 31, 23, 59, 59);
    String key = StepTotals.key(d.getTimeInMillis(), 0);
    d.add(Calendar.SECOND, 1);
    assertNotEquals(key, StepTotals.key(d.getTimeInMillis(), 0));
    assertEquals(key, StepTotals.key(d.getTimeInMillis(), -1));
  }

  @Test
  public void formatsEstimates() {
    assertEquals("1,50", StepTotals.distance(2000));
    assertEquals(80L, StepTotals.energy(2000));
    assertEquals("0,00", StepTotals.distance(0));
    assertEquals(0L, StepTotals.energy(0));
  }
}

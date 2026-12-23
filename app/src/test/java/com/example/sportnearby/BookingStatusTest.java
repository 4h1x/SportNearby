package com.example.sportnearby;

import static com.example.sportnearby.BookingStatus.*;
import static org.junit.Assert.*;

import org.junit.Test;

public class BookingStatusTest {
  @Test
  public void bothOrders() {
    assertEquals(WAITING, resolve(false, false, false, false, 100, 1));
    assertEquals(PARTIAL, resolve(true, false, false, false, 100, 1));
    assertEquals(PARTIAL, resolve(false, true, false, false, 100, 1));
    assertEquals(CONFIRMED, resolve(true, true, false, false, 100, 100));
  }

  @Test
  public void terminalDecisions() {
    assertEquals(REJECTED, resolve(true, false, true, false, 100, 110));
    assertEquals(CANCELLED, resolve(true, true, false, true, 100, 110));
    assertFalse(CANCELLED.active());
    assertFalse(REJECTED.active());
  }

  @Test
  public void deadlines() {
    assertEquals(EXPIRED, resolve(false, true, false, false, 100, 100));
    assertEquals(FINISHED, resolve(true, true, false, false, 100, 3600100));
    assertFalse(EXPIRED.active());
    assertFalse(FINISHED.active());
  }
}

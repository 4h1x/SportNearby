package com.example.sportnearby;

import static com.example.sportnearby.VenueCatalog.*;
import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

public class VenueCatalogTest {
  @Test
  public void stableProfiles() {
    Set<Integer> ids = new HashSet<>();
    Set<String> names = new HashSet<>();
    for (Site s : SITES) {
      assertTrue(s.id >= 3 && s.id != 5);
      assertTrue(ids.add(s.id));
      assertTrue(names.add(s.name));
      assertEquals(s.id, providerId(s.name));
      assertNotNull(MapPoint.parse(MapPoint.reference(s.id).encode()));
      assertTrue(Arrays.asList(areas()).contains(s.area));
    }
  }

  @Test
  public void districtAndSport() {
    assertTrue(get(6).matches("Зал «Темп»", "Хамовники", Kind.HALL, "ТЕМП фитнес"));
    assertFalse(get(6).matches("Зал «Темп»", "Якиманка", Kind.HALL, ""));
    assertFalse(get(6).matches("Зал «Темп»", ALL, Kind.STREET, ""));
    assertTrue(get(8).matches("Воркаут", ALL, Kind.STREET, "бесплатно"));
    assertTrue(get(9).matches("Парковая", ALL, Kind.STREET, "парковая"));
  }

  @Test
  public void sameRateDifferentCoaches() {
    assertEquals(get(4).rate, get(6).rate);
    assertTrue(get(4).accepts(1));
    assertFalse(get(6).accepts(1));
    assertTrue(get(6).accepts(2));
    assertFalse(get(4).accepts(2));
    assertEquals(2300, get(4).total(1));
    assertEquals(3000, get(6).total(2));
  }

  @Test(expected = IllegalArgumentException.class)
  public void unavailableCoach() {
    get(7).total(2);
  }

  @Test(expected = IllegalArgumentException.class)
  public void missingChoice() {
    get(4).total(NONE);
  }

  @Test(expected = IllegalArgumentException.class)
  public void cannotBypassRental() {
    get(3).total(SOLO);
  }

  @Test
  public void outdoorSessions() {
    assertEquals(0, get(8).total(SOLO));
    assertEquals(FEES[1], get(9).total(1));
    assertEquals(
        BookingStatus.WAITING,
        BookingStatus.session(false, false, false, false, false, false, 200L, 100L));
    assertEquals(
        BookingStatus.CONFIRMED,
        BookingStatus.session(false, false, true, false, false, false, 200L, 100L));
    assertEquals(
        BookingStatus.CONFIRMED,
        BookingStatus.session(false, true, false, false, false, false, 200L, 100L));
    assertEquals(
        BookingStatus.EXPIRED,
        BookingStatus.session(false, false, false, false, false, false, 200L, 250L));
    assertEquals(
        BookingStatus.CANCELLED,
        BookingStatus.session(false, true, false, false, false, true, 200L, 100L));
    assertEquals(
        BookingStatus.FINISHED,
        BookingStatus.session(false, true, false, false, false, false, 200L, 3600200L));
  }

  @Test
  public void ratingsForNewSitesStartEmpty() {
    assertEquals("★ — · Нет отзывов", Reviews.score(6, 0));
    assertEquals("★ 4,0 · 1 отзыв", Reviews.score(6, 4));
  }
}

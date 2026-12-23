package com.example.sportnearby;

import static org.junit.Assert.*;

import org.junit.Test;

public class MapPointTest {
  @Test
  public void stableCoordinatesAcrossLocales() {
    MapPoint point = new MapPoint(55.7128, 37.5642);
    assertEquals("55.7128,37.5642", point.encode());
    MapPoint result = MapPoint.parse(point.encode());
    assertNotNull(result);
    assertEquals(point.lat, result.lat, 0);
    assertEquals(point.lon, result.lon, 0);
  }

  @Test
  public void corruptedPointsAreNotShownOrShared() {
    for (String v :
        new String[] {
          null,
          "",
          "55,",
          "55.4,37.6,15",
          "NaN,3",
          "30,Infinity",
          "123,0",
          "0,181",
          "0,-181",
          "bad,point"
        }) assertNull(v, MapPoint.parse(v));
  }

  @Test
  public void referencesAndStorageAreSeparate() {
    assertNotEquals(MapPoint.reference(3).encode(), MapPoint.reference(4).encode());
    assertEquals("mapPoint.3", MapPoint.key(3));
    assertEquals("mapPoint.4", MapPoint.key(4));
  }
}

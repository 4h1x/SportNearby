package com.example.sportnearby;

// Geographic references for the catalog, not verified addresses of catalog accounts.
final class MapPoint {
  final double lat, lon;

  MapPoint(double lat, double lon) {
    this.lat = lat;
    this.lon = lon;
  }

  static MapPoint reference(int id) {
    return VenueCatalog.get(id).point;
  }

  static String landmark(int id) {
    return VenueCatalog.get(id).landmark;
  }

  static String key(int id) {
    return "mapPoint." + id;
  }

  static MapPoint parse(String coordinates) {
    if (coordinates == null) return null;
    String[] xy = coordinates.split(",", -1);
    if (xy.length != 2) return null;
    try {
      double lat = Double.parseDouble(xy[0]), lon = Double.parseDouble(xy[1]);
      return Math.abs(lat) <= 85.05112878 && Math.abs(lon) <= 180 ? new MapPoint(lat, lon) : null;
    } catch (NumberFormatException e) {
      return null;
    }
  }

  String encode() {
    return lat + "," + lon;
  }
}

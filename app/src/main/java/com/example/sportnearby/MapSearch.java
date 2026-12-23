package com.example.sportnearby;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

final class MapSearch {
  static String url(int id, String point) {
    VenueCatalog.Site site = VenueCatalog.get(id);
    String q = point == null ? site.kind.query + ", " + site.area + ", Москва" : point;
    try {
      return "https://www.google.com/maps/search/?api=1&query=" + URLEncoder.encode(q, "UTF-8");
    } catch (UnsupportedEncodingException impossible) {
      throw new AssertionError(impossible);
    }
  }
}

package com.example.sportnearby;

import static com.example.sportnearby.VenueCatalog.*;

import android.os.Bundle;
import java.util.ArrayList;
import java.util.List;

final class SessionSelection {
  Site site = get(3);
  int coach = NONE;
  String area = ALL, siteQuery = "";
  Kind kind;

  void save(Bundle out) {
    out.putInt("coach", coach);
    out.putInt("site", site.id);
    out.putString("area", area);
    if (kind != null) out.putString("kind", kind.name());
    out.putString("siteQuery", siteQuery);
  }

  void restore(Bundle state, LocalDb.Bookings bookings) {
    Site restored = find(state.getInt("site", 3));
    if (restored != null) site = restored;
    coach = state.getInt("coach", NONE);
    if (!bookings.accepts(site, coach)) coach = NONE;
    area = state.getString("area", ALL);
    siteQuery = state.getString("siteQuery", "");
    String type = state.getString("kind");
    for (Kind k : Kind.values()) if (k.name().equals(type)) kind = k;
  }

  List<Site> matchingSites() {
    List<Site> list = new ArrayList<>();
    for (Site candidate : SITES) if (matches(candidate)) list.add(candidate);
    return list;
  }

  boolean matches(Site candidate) {
    return candidate.inArea(area, kind);
  }
}

package com.example.sportnearby;

/** Stable keys keep saved navigation state compatible across refactors. */
enum Screen {
  HOME("home"),
  SEARCH("search"),
  MAP("map"),
  SCHEDULE("schedule"),
  PROFILE("profile"),
  REQUESTS("requests"),
  SETTINGS("settings"),
  TRACKER("tracker"),
  THEMES("themes"),
  SECURITY("security"),
  NOTIFICATIONS("notifications"),
  DESIGN("design"),
  DOCUMENTS("documents"),
  EDIT_PROFILE("editProfile"),
  HOURS("hours"),
  SETUP("setup"),
  ATHLETE_PROFILE("athleteProfile"),
  TRAINER("trainer"),
  VENUE("venue"),
  SAVED("saved"),
  VENUES("venues"),
  BOOKING("booking"),
  STATUS("status");

  final String key;

  Screen(String key) {
    this.key = key;
  }

  static Screen restore(String key) {
    for (Screen screen : values()) if (screen.key.equals(key)) return screen;
    return HOME;
  }

  Screen tab() {
    switch (this) {
      case VENUES:
        return SEARCH;
      case SAVED:
        return PROFILE;
      case ATHLETE_PROFILE:
        return REQUESTS;
      default:
        return this;
    }
  }

  int depth() {
    switch (this) {
      case HOME:
      case SEARCH:
      case MAP:
      case SCHEDULE:
      case PROFILE:
      case REQUESTS:
      case SAVED:
        return 0;
      case SETTINGS:
      case TRACKER:
      case TRAINER:
      case VENUE:
      case VENUES:
      case ATHLETE_PROFILE:
        return 1;
      case THEMES:
        return 3;
      default:
        return 2;
    }
  }

  Screen back(Screen bookingSource, Screen profileSource, Screen statusSource) {
    switch (this) {
      case SAVED:
      case SETTINGS:
        return PROFILE;
      case THEMES:
        return DESIGN;
      case HOURS:
      case DOCUMENTS:
      case SECURITY:
      case NOTIFICATIONS:
      case EDIT_PROFILE:
      case DESIGN:
        return SETTINGS;
      case BOOKING:
        return bookingSource;
      case TRAINER:
      case VENUE:
        return profileSource;
      case ATHLETE_PROFILE:
        return STATUS;
      case STATUS:
        return statusSource;
      default:
        return HOME;
    }
  }
}

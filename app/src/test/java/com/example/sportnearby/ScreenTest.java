package com.example.sportnearby;

import static org.junit.Assert.*;

import org.junit.Test;

public class ScreenTest {
  @Test
  public void keysSurviveRecreation() {
    for (Screen page : Screen.values()) assertSame(page, Screen.restore(page.key));
    assertSame(Screen.EDIT_PROFILE, Screen.restore("editProfile"));
    assertSame(Screen.ATHLETE_PROFILE, Screen.restore("athleteProfile"));
    assertSame(Screen.HOME, Screen.restore(null));
    assertSame(Screen.HOME, Screen.restore("obsolete"));
  }

  @Test
  public void secondaryPagesKeepTheirTab() {
    assertSame(Screen.SEARCH, Screen.VENUES.tab());
    assertSame(Screen.PROFILE, Screen.SAVED.tab());
    assertSame(Screen.REQUESTS, Screen.ATHLETE_PROFILE.tab());
    assertTrue(Screen.THEMES.depth() > Screen.DESIGN.depth());
  }

  @Test
  public void backUsesActualEntryPoint() {
    assertSame(Screen.TRAINER, Screen.BOOKING.back(Screen.TRAINER, Screen.SAVED, Screen.SCHEDULE));
    assertSame(Screen.SAVED, Screen.TRAINER.back(Screen.TRAINER, Screen.SAVED, Screen.SCHEDULE));
    assertSame(Screen.MAP, Screen.VENUE.back(Screen.VENUE, Screen.MAP, Screen.SCHEDULE));
    assertSame(Screen.DESIGN, Screen.THEMES.back(Screen.HOME, Screen.HOME, Screen.SCHEDULE));
    assertSame(Screen.SETTINGS, Screen.SECURITY.back(Screen.HOME, Screen.HOME, Screen.SCHEDULE));
    assertSame(Screen.REQUESTS, Screen.STATUS.back(Screen.HOME, Screen.HOME, Screen.REQUESTS));
    assertSame(
        Screen.STATUS, Screen.ATHLETE_PROFILE.back(Screen.HOME, Screen.HOME, Screen.REQUESTS));
    assertSame(Screen.SCHEDULE, Screen.STATUS.back(Screen.HOME, Screen.HOME, Screen.SCHEDULE));
  }
}

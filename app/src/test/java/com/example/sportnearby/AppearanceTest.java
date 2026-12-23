package com.example.sportnearby;

import static org.junit.Assert.*;

import org.junit.Test;

public class AppearanceTest {
  @Test
  public void existingThemeSurvivesUpgrade() {
    assertEquals(Appearance.DARK, Appearance.from(null, true));
    assertEquals(Appearance.LIGHT, Appearance.from(null, false));
  }

  @Test
  public void storedThemeOverridesLegacySetting() {
    for (Appearance mode : Appearance.values()) {
      assertEquals(mode, Appearance.from(mode.key, false));
      assertEquals(mode, Appearance.from(mode.key, true));
    }
  }

  @Test
  public void invalidSettingFallsBack() {
    assertEquals(Appearance.LIGHT, Appearance.from("unavailable", false));
  }
}

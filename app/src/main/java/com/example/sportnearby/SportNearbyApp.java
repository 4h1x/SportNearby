package com.example.sportnearby;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

public class SportNearbyApp extends Application {
  @Override
  public void onCreate() {
    super.onCreate();
    Account.init(this);
    AppCompatDelegate.setDefaultNightMode(Appearance.current(this).nightMode());
  }
}

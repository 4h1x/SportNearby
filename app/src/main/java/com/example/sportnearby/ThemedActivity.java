package com.example.sportnearby;

import android.os.Bundle;
import android.util.TypedValue;
import androidx.annotation.AttrRes;
import androidx.annotation.ColorInt;
import androidx.appcompat.app.AppCompatActivity;

abstract class ThemedActivity extends AppCompatActivity {
  @Override
  protected void onCreate(Bundle state) {
    if (Appearance.current(this) == Appearance.ORANGE) setTheme(R.style.Theme_SportNearby_Orange);
    super.onCreate(state);
  }

  @ColorInt
  final int sportColor(@AttrRes int attr) {
    TypedValue value = new TypedValue();
    if (!getTheme().resolveAttribute(attr, value, true))
      throw new IllegalArgumentException("Unknown theme color");
    return value.data;
  }
}

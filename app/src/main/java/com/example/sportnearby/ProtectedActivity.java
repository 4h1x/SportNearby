package com.example.sportnearby;

import android.os.Build;
import android.view.WindowManager;

abstract class ProtectedActivity extends ThemedActivity {
  static String verified;
  private static int visible;
  private PinDialog pin;

  void protectPreview() {
    boolean enabled = Account.signedIn() && PinDialog.enabled(Account.prefs(this));
    if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!enabled);
    else if (enabled) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
  }

  @Override
  protected void onStart() {
    super.onStart();
    visible++;
    protectPreview();
    if (isFinishing() || !Account.signedIn() || !PinDialog.enabled(Account.prefs(this))) return;
    if (!Account.id().equals(verified)) openPin(PinDialog.UNLOCK);
  }

  void openPin(int mode) {
    if (pin != null && pin.isShowing()) return;
    pin = new PinDialog(this, mode);
    pin.show();
  }

  @Override
  protected void onStop() {
    if (--visible == 0 && !isChangingConfigurations()) verified = null;
    if (pin != null) {
      pin.dismiss();
      pin = null;
    }
    super.onStop();
  }
}

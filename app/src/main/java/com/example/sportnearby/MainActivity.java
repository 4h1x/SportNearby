package com.example.sportnearby;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends ThemedActivity {

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    if (Account.signedIn()) {
      Account.enter(this);
      return;
    }

    WindowCompat.enableEdgeToEdge(getWindow());
    setContentView(R.layout.activity_main);
    findViewById(R.id.welcomePhoto).setClipToOutline(true);

    ViewCompat.setOnApplyWindowInsetsListener(
        findViewById(R.id.main),
        (v, insets) -> {
          Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

          v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);

          return insets;
        });

    Button btnRegister = findViewById(R.id.btnRegister);
    Button btnLogin = findViewById(R.id.btnLogin);

    // Кнопка «Начать»
    btnRegister.setOnClickListener(
        v -> {
          Intent intent = new Intent(MainActivity.this, LoginActivity.class);

          intent.putExtra("openRegistration", true);
          startActivity(intent);
        });

    // Кнопка «У меня уже есть аккаунт»
    btnLogin.setOnClickListener(
        v -> {
          Intent intent = new Intent(MainActivity.this, LoginActivity.class);

          intent.putExtra("openRegistration", false);
          startActivity(intent);
        });
  }
}

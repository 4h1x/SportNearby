package com.example.sportnearby;

import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

public class LoginActivity extends ThemedActivity {
  private EditText email, password, first, last, age;
  private TextView title, toggle, message, back;
  private Button submit;
  private boolean register, busy;

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    setContentView(R.layout.activity_login);
    email = findViewById(R.id.email);
    first = findViewById(R.id.firstName);
    last = findViewById(R.id.lastName);
    age = findViewById(R.id.age);
    password = findViewById(R.id.password);
    title = findViewById(R.id.authTitle);
    toggle = findViewById(R.id.toggle);
    message = findViewById(R.id.feedback);
    submit = findViewById(R.id.submit);
    back = findViewById(R.id.back);
    register =
        b == null
            ? getIntent().getBooleanExtra("openRegistration", false)
            : b.getBoolean("register");
    back.setOnClickListener(v -> finish());
    toggle.setOnClickListener(
        v -> {
          register = !register;
          password.setText("");
          render();
        });
    submit.setOnClickListener(v -> authenticate());
    password.setOnEditorActionListener(
        (v, id, event) -> {
          if (id != EditorInfo.IME_ACTION_DONE) return false;
          authenticate();
          return true;
        });
    render();
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    out.putBoolean("register", register);
    super.onSaveInstanceState(out);
  }

  @Override
  protected void onStart() {
    super.onStart();
    if (!busy && Account.signedIn()) Account.enter(this);
  }

  void render() {
    findViewById(R.id.registerFields)
        .setVisibility(register ? android.view.View.VISIBLE : android.view.View.GONE);
    title.setText(register ? R.string.register : R.string.login_title);
    submit.setText(register ? R.string.select_role : R.string.sign_in);
    toggle.setText(register ? R.string.account_exists : R.string.create_account);
    message.setText(register ? getString(R.string.password_hint) : "");
  }

  void authenticate() {
    if (busy) return;
    String address = email.getText().toString().trim(), secret = password.getText().toString();
    String f = first.getText().toString().trim(),
        l = last.getText().toString().trim(),
        years = age.getText().toString().trim();
    if (register) {
      if (f.isEmpty() || l.isEmpty()) {
        EditText missing = f.isEmpty() ? first : last;
        missing.setError("Заполните поле");
        missing.requestFocus();
        return;
      }
      if (!years.isEmpty()
          && (!years.matches("[0-9]{1,3}")
              || Integer.parseInt(years) < 1
              || Integer.parseInt(years) > 130)) {
        age.setError("Проверьте возраст");
        age.requestFocus();
        return;
      }
    }
    if (!Identity.valid(address)) {
      message.setText("Проверьте почту или номер с кодом страны");
      email.requestFocus();
      return;
    }
    if (secret.isEmpty() || (register && secret.length() < 6)) {
      message.setText(register ? "Нужно хотя бы 6 символов" : "Введите пароль");
      password.requestFocus();
      return;
    }
    lock(true);
    message.setText(register ? "Создаём аккаунт…" : "Входим…");
    boolean creating = register;
    Account.queue.execute(
        () -> {
          String uid = null, error = "Проверьте логин и пароль";
          try {
            uid = Account.db.authenticate(address, secret, creating);
          } catch (android.database.sqlite.SQLiteConstraintException e) {
            error = "Этот логин уже занят. Нажмите «Войти»";
          } catch (Exception e) {
            error = "Не удалось открыть локальную базу. Проверьте свободное место.";
          }
          String result = uid, feedback = error;
          runOnUiThread(
              () -> {
                if (isDestroyed() || isFinishing()) return;
                lock(false);
                if (result == null) {
                  message.setText(feedback);
                  return;
                }
                Account.session.edit().putString("uid", result).apply();
                ProtectedActivity.verified = result;
                var prefs = Account.prefs(this);
                if (creating)
                  prefs
                      .edit()
                      .putString("name", f + " " + l)
                      .putString("age", years)
                      .putBoolean("setup", true)
                      .apply();
                if (prefs.getBoolean("resetAfterLogin", false)) {
                  prefs
                      .edit()
                      .remove("resetAfterLogin")
                      .remove("pinHash")
                      .remove("pinAlg")
                      .remove("pinSalt")
                      .remove("pinWait")
                      .remove("pinFails")
                      .apply();
                  android.widget.Toast.makeText(
                          this,
                          "PIN сброшен. Новый код можно задать в настройках.",
                          android.widget.Toast.LENGTH_LONG)
                      .show();
                }
                password.setText("");
                Account.enter(this);
              });
        });
  }

  void lock(boolean value) {
    busy = value;
    for (android.view.View v :
        new android.view.View[] {email, password, first, last, age, toggle, back, submit})
      v.setEnabled(!value);
  }
}

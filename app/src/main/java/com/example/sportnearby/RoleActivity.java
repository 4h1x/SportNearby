package com.example.sportnearby;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.Toast;

public class RoleActivity extends ProtectedActivity {

  private RadioGroup radioGroupRoles;
  private Button btnContinueRole;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    if (!Account.require(this)) return;
    setContentView(R.layout.activity_role);

    boolean setup = Account.prefs(this).getBoolean("setup", false);
    if (setup)
      ((android.widget.TextView) findViewById(R.id.roleTitle)).setText("Шаг 2 из 3 · Роль");
    radioGroupRoles = findViewById(R.id.radioGroupRoles);
    btnContinueRole = findViewById(R.id.btnContinueRole);

    int[] ids = {R.id.radioAthlete, R.id.radioTrainer, R.id.radioVenue};
    int[] pictures = {R.drawable.fig_anna, R.drawable.fig_alex, R.drawable.fig_arena};
    String last = Account.prefs(this).getString("user_role", "athlete");
    for (int i = 0; i < ids.length; i++) {
      android.widget.RadioButton item = findViewById(ids[i]);
      android.text.SpannableString caption = new android.text.SpannableString(item.getText());
      int end = caption.toString().indexOf('\n');
      caption.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, end, 33);
      caption.setSpan(new android.text.style.RelativeSizeSpan(1.32f), 0, end, 33);
      caption.setSpan(
          new android.text.style.ForegroundColorSpan(sportColor(R.attr.sportMuted)),
          end + 1,
          caption.length(),
          33);
      item.setText(caption);
      int size = Math.round(56 * getResources().getDisplayMetrics().density);
      android.graphics.Bitmap thumb =
          android.media.ThumbnailUtils.extractThumbnail(
              android.graphics.BitmapFactory.decodeResource(getResources(), pictures[i]),
              size,
              size);
      androidx.core.graphics.drawable.RoundedBitmapDrawable icon =
          androidx.core.graphics.drawable.RoundedBitmapDrawableFactory.create(
              getResources(), thumb);
      icon.setCornerRadius(size * .28f);
      icon.setBounds(0, 0, size, size);
      item.setCompoundDrawables(icon, null, null, null);
    }
    radioGroupRoles.setOnCheckedChangeListener(
        (group, id) ->
            btnContinueRole.setText(
                id == ids[0]
                    ? "Войти как спортсмен"
                    : id == ids[1] ? "Войти как тренер" : "Открыть кабинет площадки"));
    radioGroupRoles.check(ids[last.equals("trainer") ? 1 : last.equals("venue") ? 2 : 0]);
    btnContinueRole.setOnClickListener(
        v -> {
          int selectedId = radioGroupRoles.getCheckedRadioButtonId();

          if (selectedId == -1) {
            Toast.makeText(this, "Выберите свою роль", Toast.LENGTH_SHORT).show();
            return;
          }

          String selectedRole;

          if (selectedId == R.id.radioAthlete) {
            selectedRole = "athlete";
          } else if (selectedId == R.id.radioTrainer) {
            selectedRole = "trainer";
          } else {
            selectedRole = "venue";
          }

          SharedPreferences preferences = Account.prefs(this);

          var changes = preferences.edit().putString("user_role", selectedRole);
          if (setup && selectedRole.equals("trainer"))
            changes.putString("name.0", preferences.getString("name", "Тренер"));
          if (setup && !selectedRole.equals("athlete"))
            changes.putString(selectedRole.equals("trainer") ? "about.0" : "about.3", "");
          changes.apply();

          startActivity(
              new Intent(this, AthleteHomeActivity.class)
                  .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
          finish();
        });
  }
}

package com.example.myapplication;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class PreferencesActivity extends AppCompatActivity {

    CheckBox cbMusic, cbSports, cbWorkshop, cbFestival;
    Button btnSave;

    SharedPreferences prefs;

    CheckBox cbDailyDigest;

    int userId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preferences);

        cbMusic = findViewById(R.id.cbMusic);
        cbSports = findViewById(R.id.cbSports);
        cbWorkshop = findViewById(R.id.cbWorkshop);
        cbFestival = findViewById(R.id.cbFestival);
        btnSave = findViewById(R.id.btnSavePrefs);
        cbDailyDigest = findViewById(R.id.cbDailyDigest);

        prefs = getSharedPreferences("USER_PREFS", MODE_PRIVATE);

        userId = getIntent().getIntExtra("user_id", -1);
        prefs = getSharedPreferences("USER_PREFS_" + userId, MODE_PRIVATE);

        loadSavedPrefs();

        btnSave.setOnClickListener(v -> savePrefs());
    }

    private void savePrefs() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean("music", cbMusic.isChecked());
        editor.putBoolean("sports", cbSports.isChecked());
        editor.putBoolean("workshop", cbWorkshop.isChecked());
        editor.putBoolean("festival", cbFestival.isChecked());
        editor.apply();

        SharedPreferences.Editor appEditor = getSharedPreferences("APP_SETTINGS", MODE_PRIVATE).edit();
        appEditor.putBoolean("daily_digest", cbDailyDigest.isChecked());
        appEditor.putInt("user_id", userId);
        appEditor.apply();

        if (cbDailyDigest.isChecked()) {
            NotificationScheduler.scheduleDailyDigest(this, userId);
        } else {
            NotificationScheduler.cancelDailyDigest(this);
        }

        Toast.makeText(this, "Preferences saved ❤️", Toast.LENGTH_SHORT).show();
        finish(); // ← only change: closes this screen and returns to Home_page
    }

    private void loadSavedPrefs() {
        cbMusic.setChecked(prefs.getBoolean("music", false));
        cbSports.setChecked(prefs.getBoolean("sports", false));
        cbWorkshop.setChecked(prefs.getBoolean("workshop", false));
        cbFestival.setChecked(prefs.getBoolean("festival", false));

        SharedPreferences appSettings = getSharedPreferences("APP_SETTINGS", MODE_PRIVATE);
        cbDailyDigest.setChecked(appSettings.getBoolean("daily_digest", false));
    }
}
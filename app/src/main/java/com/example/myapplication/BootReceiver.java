package com.example.myapplication;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;

        SharedPreferences prefs = context.getSharedPreferences("APP_SETTINGS", Context.MODE_PRIVATE);
        boolean digestEnabled = prefs.getBoolean("daily_digest", false);
        int userId = prefs.getInt("user_id", -1);

        if (digestEnabled && userId != -1) {
            NotificationScheduler.scheduleDailyDigest(context, userId);
        }
    }
}
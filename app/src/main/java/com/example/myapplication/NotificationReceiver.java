package com.example.myapplication;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;

public class NotificationReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "event_reminders";

    @Override
    public void onReceive(Context context, Intent intent) {

        String type = intent.getStringExtra("type");

        createNotificationChannel(context);

        if ("digest".equals(type)) {
            int userId = intent.getIntExtra("user_id", -1);
            if (userId == -1) return;

            // Fetch real saved events count from server, then show notification
            fetchUpcomingCountAndNotify(context, userId);

        } else {
            // Reminder — fire immediately with event details
            String title = intent.getStringExtra("title");
            String venue = intent.getStringExtra("venue");

            showNotification(context,
                    "Event starting soon!",
                    title + " starts in 1 hour at " + venue,
                    NotificationCompat.PRIORITY_HIGH);
        }
    }

    private void fetchUpcomingCountAndNotify(Context context, int userId) {
        OkHttpClient client = new OkHttpClient();

        Request request = new Request.Builder()
                .url("https://wmc.ms.wits.ac.za/students/sgroup2735/get_saved_events.php?user_id=" + userId)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                // Network failed — still show notification with unknown count
                showDigestNotification(context, -1);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                int upcomingCount = 0;
                try {
                    String body = response.body() != null ? response.body().string() : "";
                    JSONObject obj = new JSONObject(body);
                    JSONArray events = obj.optJSONArray("events");

                    if (events != null) {
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                        String today = sdf.format(new Date());

                        for (int i = 0; i < events.length(); i++) {
                            String eventDate = events.getJSONObject(i).optString("event_date", "");
                            // Count events that are today or in the future
                            if (!eventDate.isEmpty() && eventDate.compareTo(today) >= 0) {
                                upcomingCount++;
                            }
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                showDigestNotification(context, upcomingCount);
            }
        });
    }

    private void showDigestNotification(Context context, int count) {
        String message;
        if (count == -1) {
            message = "Check your saved events for upcoming activities!";
        } else if (count == 0) {
            message = "No upcoming saved events. Explore and save some!";
        } else if (count == 1) {
            message = "You have 1 upcoming saved event. Don't miss it!";
        } else {
            message = "You have " + count + " upcoming saved events. Don't miss them!";
        }
        showNotification(context, "Good morning! 👋", message, NotificationCompat.PRIORITY_DEFAULT);
    }

    private void showNotification(Context context, String title, String message, int priority) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(priority)
                .setAutoCancel(true);

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        manager.notify((int) System.currentTimeMillis(), builder.build());
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Event Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Reminders for your saved events");
            NotificationManager manager =
                    context.getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }
}
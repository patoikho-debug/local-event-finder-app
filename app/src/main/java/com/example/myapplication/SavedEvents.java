package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class SavedEvents extends AppCompatActivity {

    OkHttpClient client;
    LinearLayout container;
    TextView tvNoSavedEvents;

    String savedEventsUrl =
            "https://wmc.ms.wits.ac.za/students/sgroup2735/get_saved_events.php";

    int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saved_events);

        userId = getIntent().getIntExtra("user_id", -1);

        client          = new OkHttpClient();
        container       = findViewById(R.id.savedContainer);
        tvNoSavedEvents = findViewById(R.id.tvNoSavedEvents);

        loadSavedEvents(userId);
    }

    private void loadSavedEvents(int userId) {
        Request request = new Request.Builder()
                .url(savedEventsUrl + "?user_id=" + userId)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(SavedEvents.this,
                                "Failed to load saved events", Toast.LENGTH_SHORT).show());
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                String data = response.body().string();
                runOnUiThread(() -> displaySavedEvents(data));
            }
        });
    }

    private void displaySavedEvents(String data) {
        try {
            JSONObject obj    = new JSONObject(data);
            JSONArray  events = obj.getJSONArray("events");

            container.removeAllViews();

            if (events.length() == 0) {
                tvNoSavedEvents.setVisibility(View.VISIBLE);
                return;
            }

            tvNoSavedEvents.setVisibility(View.GONE);

            for (int i = 0; i < events.length(); i++) {
                JSONObject event = events.getJSONObject(i);

                View card = LayoutInflater.from(this)
                        .inflate(R.layout.event_card, container, false);

                TextView tvTitle    = card.findViewById(R.id.tvTitle);
                TextView tvCategory = card.findViewById(R.id.tvCategory);
                TextView tvVenue    = card.findViewById(R.id.tvVenue);
                TextView tvCardDate = card.findViewById(R.id.tvCardDate);
                TextView tvCardTime = card.findViewById(R.id.tvCardTime);
                Button   btnView    = card.findViewById(R.id.btnView);
                Button   btnRemove  = card.findViewById(R.id.btnRemove);

                int    eventId     = event.getInt("event_id");
                String title       = event.optString("title");
                String category    = event.optString("category");
                String venue       = event.optString("venue");
                String date        = event.optString("event_date");
                String time        = event.optString("time");
                String price       = event.optString("price");
                String description = event.optString("description");

                tvTitle.setText(title.isEmpty()    ? "No Title"    : title);
                tvCategory.setText(category.isEmpty() ? "No Category" : category);
                tvVenue.setText("📍 " + (venue.isEmpty() ? "Venue TBC" : venue));
                tvCardDate.setText("📅 " + (date.isEmpty() ? "Date TBC" : date));
                tvCardTime.setText("🕐 " + (time.isEmpty() ? "Time TBC" : time));

                btnView.setOnClickListener(v -> {
                    Intent intent = new Intent(SavedEvents.this, EventDetailActivity.class);
                    intent.putExtra("event_id",   eventId);
                    intent.putExtra("title",       title);
                    intent.putExtra("category",    category);
                    intent.putExtra("venue",       venue);
                    intent.putExtra("date",        date);
                    intent.putExtra("time",        time);
                    intent.putExtra("price",       price);
                    intent.putExtra("description", description);
                    intent.putExtra("user_id",     userId);
                    intent.putExtra("from_saved",  true);
                    startActivity(intent);
                });

                btnRemove.setOnClickListener(v -> {
                    RequestBody body = new FormBody.Builder()
                            .add("user_id",  String.valueOf(userId))
                            .add("event_id", String.valueOf(eventId))
                            .build();

                    Request removeRequest = new Request.Builder()
                            .url("https://wmc.ms.wits.ac.za/students/sgroup2735/delete_saved_event.php")
                            .post(body)
                            .build();

                    client.newCall(removeRequest).enqueue(new Callback() {
                        @Override public void onFailure(Call call, IOException e) {
                            runOnUiThread(() ->
                                    Toast.makeText(SavedEvents.this, "Failed to remove", Toast.LENGTH_SHORT).show());
                        }

                        @Override public void onResponse(Call call, Response response) throws IOException {
                            String res = response.body() != null ? response.body().string() : "";
                            runOnUiThread(() -> {
                                if (res.contains("success")) {
                                    container.removeView(card);
                                    if (container.getChildCount() == 0) {
                                        tvNoSavedEvents.setVisibility(View.VISIBLE);
                                    }
                                    Toast.makeText(SavedEvents.this, "Event removed ✓", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(SavedEvents.this, "Error removing", Toast.LENGTH_SHORT).show();
                                }
                            });
                        }
                    });
                });

                container.addView(card);
            }

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error loading saved events: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}
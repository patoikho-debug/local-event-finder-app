package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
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

public class EventDetailActivity extends AppCompatActivity {

    TextView tvTitle, tvCategory, tvLocation, tvDate, tvTime, tvPrice, tvDescription;
    Button btnSave, btnBookTicket;

    OkHttpClient client;

    String saveUrl    = "https://wmc.ms.wits.ac.za/students/sgroup2735/save_events.php";
    String bookUrl    = "https://wmc.ms.wits.ac.za/students/sgroup2735/book_event.php";

    int eventId = -1;
    int userId  = -1;

    boolean isSaved  = false;
    boolean isBooked = false;

    String eventTitle, eventVenue, eventDate, eventTime, eventPrice;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_detail);

        client = new OkHttpClient();

        tvTitle       = findViewById(R.id.tvTitle);
        tvCategory    = findViewById(R.id.tvCategory);
        tvLocation    = findViewById(R.id.tvLocation);
        tvDate        = findViewById(R.id.tvDate);
        tvTime        = findViewById(R.id.tvTime);
        tvPrice       = findViewById(R.id.tvPrice);
        tvDescription = findViewById(R.id.tvDescription);
        btnSave       = findViewById(R.id.btnSave);
        btnBookTicket = findViewById(R.id.btnBookTicket);

        Intent intent = getIntent();
        if (intent != null) {
            userId       = intent.getIntExtra("user_id", -1);
            eventId      = intent.getIntExtra("event_id", -1);
            boolean fromSaved = intent.getBooleanExtra("from_saved", false);

            eventTitle   = intent.getStringExtra("title");
            String category    = intent.getStringExtra("category");
            eventVenue   = intent.getStringExtra("venue");
            eventDate    = intent.getStringExtra("date");
            eventTime    = intent.getStringExtra("time");
            eventPrice   = intent.getStringExtra("price");
            String description = intent.getStringExtra("description");

            tvTitle.setText(eventTitle != null ? eventTitle : "No Title");
            tvCategory.setText(category != null ? category : "Uncategorised");
            tvLocation.setText("📍 " + (eventVenue != null && !eventVenue.isEmpty() ? eventVenue : "Venue TBC"));
            tvDate.setText("📅 " + (eventDate != null && !eventDate.isEmpty() ? eventDate : "Date TBC"));
            tvTime.setText("🕐 " + (eventTime != null && !eventTime.isEmpty() ? eventTime : "Time TBC"));

            // Show Free if price is 0 or empty
            if (eventPrice == null || eventPrice.isEmpty() || eventPrice.equals("0") || eventPrice.equals("0.00")) {
                tvPrice.setText("🎟️  Free Entry");
            } else {
                tvPrice.setText("💰 R " + eventPrice);
            }

            tvDescription.setText(description != null && !description.isEmpty()
                    ? description : "No description available.");

            if (fromSaved) {
                isSaved = true;
                btnSave.setText("Saved ❤️");
                btnSave.setEnabled(false);
            }
        }

        btnSave.setOnClickListener(v -> saveEvent());
        btnBookTicket.setOnClickListener(v -> showBookingDialog());

        if (!isSaved) checkIfAlreadySaved();
        checkIfAlreadyBooked();
    }

    // ── Booking ──────────────────────────────────────────────────────────────

    private void showBookingDialog() {
        if (isBooked) {
            Toast.makeText(this, "You already have a ticket for this event ✔", Toast.LENGTH_SHORT).show();
            return;
        }

        String priceDisplay = (eventPrice == null || eventPrice.isEmpty()
                || eventPrice.equals("0") || eventPrice.equals("0.00"))
                ? "Free" : "R " + eventPrice;

        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_confirm_booking, null);

        ((TextView) dialogView.findViewById(R.id.tvBookingTitle))
                .setText(eventTitle != null ? eventTitle : "This event");
        ((TextView) dialogView.findViewById(R.id.tvBookingDate))
                .setText("📅 " + (eventDate != null ? eventDate : "TBC"));
        ((TextView) dialogView.findViewById(R.id.tvBookingTime))
                .setText("🕐 " + (eventTime != null ? eventTime : "TBC"));
        ((TextView) dialogView.findViewById(R.id.tvBookingVenue))
                .setText("📍 " + (eventVenue != null ? eventVenue : "TBC"));
        ((TextView) dialogView.findViewById(R.id.tvBookingPrice))
                .setText("💰 " + priceDisplay);

        new AlertDialog.Builder(this)
                .setTitle("Confirm Booking")
                .setView(dialogView)
                .setPositiveButton("Confirm", (d, w) -> bookTicket())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void bookTicket() {
        RequestBody body = new FormBody.Builder()
                .add("action",   "book")
                .add("user_id",  String.valueOf(userId))
                .add("event_id", String.valueOf(eventId))
                .build();

        Request request = new Request.Builder()
                .url(bookUrl)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(EventDetailActivity.this,
                                "Booking failed — check your connection", Toast.LENGTH_SHORT).show());
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                String res = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    try {
                        JSONObject obj = new JSONObject(res);
                        String status  = obj.getString("status");

                        if (status.equals("success") || status.equals("exists")) {
                            isBooked = true;
                            btnBookTicket.setText("🎟️  Ticket Booked ✔");
                            btnBookTicket.setEnabled(false);
                            btnBookTicket.setBackgroundTintList(
                                    android.content.res.ColorStateList.valueOf(0xFF757575));

                            if (status.equals("success")) {
                                Toast.makeText(EventDetailActivity.this,
                                        "Booking confirmed! 🎉", Toast.LENGTH_LONG).show();

                                // Also auto-save the event when booked
                                if (!isSaved) saveEvent();
                            }
                        } else {
                            Toast.makeText(EventDetailActivity.this,
                                    "Booking failed. Please try again.", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(EventDetailActivity.this,
                                "Error processing booking", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void checkIfAlreadyBooked() {
        RequestBody body = new FormBody.Builder()
                .add("action",   "check")
                .add("user_id",  String.valueOf(userId))
                .add("event_id", String.valueOf(eventId))
                .build();

        client.newCall(new Request.Builder().url(bookUrl).post(body).build())
                .enqueue(new Callback() {
                    @Override public void onFailure(Call call, IOException e) { }

                    @Override public void onResponse(Call call, Response response) throws IOException {
                        String res = response.body() != null ? response.body().string() : "";
                        runOnUiThread(() -> {
                            try {
                                JSONObject obj = new JSONObject(res);
                                if (obj.getBoolean("booked")) {
                                    isBooked = true;
                                    btnBookTicket.setText("🎟️  Ticket Booked ✔");
                                    btnBookTicket.setEnabled(false);
                                    btnBookTicket.setBackgroundTintList(
                                            android.content.res.ColorStateList.valueOf(0xFF757575));
                                }
                            } catch (Exception e) { e.printStackTrace(); }
                        });
                    }
                });
    }

    // ── Save event ───────────────────────────────────────────────────────────

    private void saveEvent() {
        if (eventId == -1) {
            Toast.makeText(this, "Invalid event", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isSaved) {
            Toast.makeText(this, "Already saved ❤️", Toast.LENGTH_SHORT).show();
            return;
        }

        RequestBody body = new FormBody.Builder()
                .add("user_id",  String.valueOf(userId))
                .add("event_id", String.valueOf(eventId))
                .build();

        client.newCall(new Request.Builder().url(saveUrl).post(body).build())
                .enqueue(new Callback() {
                    @Override public void onFailure(Call call, IOException e) {
                        runOnUiThread(() ->
                                Toast.makeText(EventDetailActivity.this, "Save failed", Toast.LENGTH_SHORT).show());
                    }

                    @Override public void onResponse(Call call, Response response) throws IOException {
                        String res = response.body() != null ? response.body().string() : "";
                        runOnUiThread(() -> {
                            if (res.contains("success") || res.contains("exists")) {
                                isSaved = true;
                                btnSave.setText("Saved ❤️");
                                btnSave.setEnabled(false);

                                if (res.contains("success")) {
                                    NotificationScheduler.scheduleEventReminder(
                                            EventDetailActivity.this,
                                            eventId, eventTitle, eventVenue, eventDate, eventTime
                                    );
                                }
                            } else {
                                Toast.makeText(EventDetailActivity.this,
                                        "Error saving event", Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                });
    }

    private void checkIfAlreadySaved() {
        Request request = new Request.Builder()
                .url("https://wmc.ms.wits.ac.za/students/sgroup2735/get_saved_events.php?user_id=" + userId)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) { }

            @Override public void onResponse(Call call, Response response) throws IOException {
                String res = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    try {
                        JSONArray events = new JSONObject(res).getJSONArray("events");
                        for (int i = 0; i < events.length(); i++) {
                            if (events.getJSONObject(i).getInt("event_id") == eventId) {
                                isSaved = true;
                                btnSave.setText("Saved ❤️");
                                btnSave.setEnabled(false);
                                break;
                            }
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                });
            }
        });
    }
}
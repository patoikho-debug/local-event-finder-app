package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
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

public class MyBookingsActivity extends AppCompatActivity {

    LinearLayout bookingsContainer;
    TextView tvNoBookings;
    OkHttpClient client;

    int userId = -1;
    String bookUrl = "https://wmc.ms.wits.ac.za/students/sgroup2735/book_event.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_bookings);

        userId = getIntent().getIntExtra("user_id", -1);
        client = new OkHttpClient();

        bookingsContainer = findViewById(R.id.bookingsContainer);
        tvNoBookings      = findViewById(R.id.tvNoBookings);

        findViewById(R.id.btnBackFromBookings).setOnClickListener(v -> finish());

        loadBookings();
    }

    private void loadBookings() {
        RequestBody body = new FormBody.Builder()
                .add("action",  "get")
                .add("user_id", String.valueOf(userId))
                .build();

        Request request = new Request.Builder()
                .url(bookUrl)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(MyBookingsActivity.this,
                                "Failed to load bookings: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                String data = response.body() != null ? response.body().string() : "";
                Log.d("MY_BOOKINGS", "Response: " + data);
                runOnUiThread(() -> displayBookings(data));
            }
        });
    }

    private void displayBookings(String data) {
        try {
            JSONObject obj = new JSONObject(data);

            // Show error detail if something went wrong
            if (!obj.optString("status").equals("success")) {
                String detail = obj.optString("detail", obj.optString("message", "Unknown error"));
                Toast.makeText(this, "Error: " + detail, Toast.LENGTH_LONG).show();
                tvNoBookings.setVisibility(View.VISIBLE);
                tvNoBookings.setText("Could not load bookings.\n\n" + detail);
                return;
            }

            JSONArray bookings = obj.optJSONArray("bookings");

            bookingsContainer.removeAllViews();

            if (bookings == null || bookings.length() == 0) {
                tvNoBookings.setVisibility(View.VISIBLE);
                return;
            }

            tvNoBookings.setVisibility(View.GONE);

            for (int i = 0; i < bookings.length(); i++) {
                JSONObject b = bookings.getJSONObject(i);

                String title       = b.optString("title", "");
                String category    = b.optString("category", "");
                String venue       = b.optString("venue", "");
                String date        = b.optString("event_date", "");
                String time        = b.optString("time", "");
                String price       = b.optString("price", "");
                String bookedAt    = b.optString("booked_at", "");
                String description = b.optString("description", "");
                int    eventId     = b.optInt("event_id");

                View card = LayoutInflater.from(this)
                        .inflate(R.layout.booking_card, bookingsContainer, false);

                ((TextView) card.findViewById(R.id.tvBookingEventTitle))
                        .setText(title.isEmpty() ? "No Title" : title);
                ((TextView) card.findViewById(R.id.tvBookingCategory))
                        .setText(category.isEmpty() ? "Uncategorised" : category);
                ((TextView) card.findViewById(R.id.tvBookingVenue))
                        .setText("📍 " + (venue.isEmpty() ? "Venue TBC" : venue));
                ((TextView) card.findViewById(R.id.tvBookingDate))
                        .setText("📅 " + (date.isEmpty() ? "Date TBC" : date));
                ((TextView) card.findViewById(R.id.tvBookingTime))
                        .setText("🕐 " + (time.isEmpty() ? "Time TBC" : time));

                String priceDisplay = (price.isEmpty() || price.equals("0") || price.equals("0.00"))
                        ? "Free Entry" : "R " + price;
                ((TextView) card.findViewById(R.id.tvBookingPrice))
                        .setText("💰 " + priceDisplay);

                // Format booked_at nicely — trim milliseconds if present
                String bookedDisplay = bookedAt.isEmpty() ? "Unknown"
                        : bookedAt.replace(".000000", "").replace("T", " ");
                ((TextView) card.findViewById(R.id.tvBookedAt))
                        .setText("Booked on: " + bookedDisplay);

                // Tap card to view full event detail
                card.setOnClickListener(v -> {
                    Intent intent = new Intent(MyBookingsActivity.this, EventDetailActivity.class);
                    intent.putExtra("event_id",   eventId);
                    intent.putExtra("title",       title);
                    intent.putExtra("category",    category);
                    intent.putExtra("venue",       venue);
                    intent.putExtra("date",        date);
                    intent.putExtra("time",        time);
                    intent.putExtra("price",       price);
                    intent.putExtra("description", description);
                    intent.putExtra("user_id",     userId);
                    intent.putExtra("from_saved",  false);
                    startActivity(intent);
                });

                bookingsContainer.addView(card);
            }

        } catch (Exception e) {
            Log.e("MY_BOOKINGS", "Parse error: " + e.getMessage() + " | raw: " + data);
            Toast.makeText(this, "Error parsing bookings: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}
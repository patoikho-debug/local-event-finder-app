package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.net.Uri;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class Home_page extends AppCompatActivity {

    OkHttpClient client;
    LinearLayout container;

    int userId = -1;
    String fullName, email;

    EditText edtSearch;
    Button btnSaved, btnPrefs, btnProfile, btnDatePicker, btnMyBookings;
    TextView tvNoEvents;

    String getEventsUrl = "https://wmc.ms.wits.ac.za/students/sgroup2735/get_events.php";
    String searchUrl    = "https://wmc.ms.wits.ac.za/students/sgroup2735/search_events.php";
    String savedUrl     = "https://wmc.ms.wits.ac.za/students/sgroup2735/get_saved_events.php";
    String bookUrl      = "https://wmc.ms.wits.ac.za/students/sgroup2735/book_event.php";

    Set<Integer> savedEventIds  = new HashSet<>();
    Set<Integer> bookedEventIds = new HashSet<>();

    SharedPreferences prefs;

    private final android.os.Handler searchHandler = new android.os.Handler();
    private Runnable searchRunnable;

    boolean isFinalSearch = false;

    private void hideKeyboard() {
        android.view.inputmethod.InputMethodManager imm =
                (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(edtSearch.getWindowToken(), 0);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home_page);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { /* locked */ }
        });

        userId   = getIntent().getIntExtra("user_id", -1);
        fullName = getIntent().getStringExtra("full_name");
        email    = getIntent().getStringExtra("email");

        client = new OkHttpClient();
        prefs  = getSharedPreferences("USER_PREFS_" + userId, MODE_PRIVATE);

        container     = findViewById(R.id.container);
        edtSearch     = findViewById(R.id.edtSearch);
        btnSaved      = findViewById(R.id.btnViewSaved);
        btnPrefs      = findViewById(R.id.btnPreferences);
        btnProfile    = findViewById(R.id.btnProfile);
        btnDatePicker = findViewById(R.id.btnDatePicker);
        btnMyBookings = findViewById(R.id.btnMyBookings);
        tvNoEvents    = findViewById(R.id.tvNoEvents);

        btnDatePicker.setOnClickListener(v -> showDatePicker());

        btnMyBookings.setOnClickListener(v -> {
            Intent intent = new Intent(this, MyBookingsActivity.class);
            intent.putExtra("user_id", userId);
            startActivity(intent);
        });

        btnSaved.setOnClickListener(v -> {
            Intent intent = new Intent(this, SavedEvents.class);
            intent.putExtra("user_id", userId);
            startActivity(intent);
        });

        btnPrefs.setOnClickListener(v -> {
            Intent intent = new Intent(this, PreferencesActivity.class);
            intent.putExtra("user_id", userId);
            startActivity(intent);
        });

        btnProfile.setOnClickListener(v -> {
            Intent intent = new Intent(this, ProfileActivity.class);
            intent.putExtra("user_id", userId);
            intent.putExtra("full_name", fullName);
            intent.putExtra("email", email);
            startActivity(intent);
        });

        edtSearch.setOnEditorActionListener((v, actionId, event) -> {
            isFinalSearch = true;
            searchEvents();
            hideKeyboard();
            return true;
        });

        edtSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (searchRunnable != null) searchHandler.removeCallbacks(searchRunnable);

                if (s.toString().trim().isEmpty()) {
                    isFinalSearch = false;
                    loadEvents();
                    hideKeyboard();
                    return;
                }

                isFinalSearch  = false;
                searchRunnable = () -> searchEvents();
                searchHandler.postDelayed(searchRunnable, 400);
            }

            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        loadSavedIds();
        loadBookedIds();
        loadEvents();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSavedIds();
        loadBookedIds();
        String current = edtSearch.getText().toString().trim();
        if (current.isEmpty()) {
            loadEvents();
        } else {
            isFinalSearch = true;
            searchEvents();
        }
    }

    // ── Date picker ──────────────────────────────────────────────────────────

    private void showDatePicker() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        new android.app.DatePickerDialog(this, (view, year, month, day) -> {
            String date = String.format(java.util.Locale.getDefault(),
                    "%04d-%02d-%02d", year, month + 1, day);
            edtSearch.setText(date);
            isFinalSearch = true;
            searchEvents();
            hideKeyboard();
        },
                cal.get(java.util.Calendar.YEAR),
                cal.get(java.util.Calendar.MONTH),
                cal.get(java.util.Calendar.DAY_OF_MONTH)).show();
    }

    // ── Load saved IDs ───────────────────────────────────────────────────────

    private void loadSavedIds() {
        client.newCall(new Request.Builder()
                        .url(savedUrl + "?user_id=" + userId).build())
                .enqueue(new Callback() {
                    @Override public void onFailure(Call call, IOException e) { }

                    @Override public void onResponse(Call call, Response response) throws IOException {
                        String data = response.body() != null ? response.body().string() : "";
                        try {
                            JSONArray events  = new JSONObject(data).optJSONArray("events");
                            Set<Integer> ids  = new HashSet<>();
                            if (events != null) {
                                for (int i = 0; i < events.length(); i++) {
                                    ids.add(events.getJSONObject(i).optInt("event_id"));
                                }
                            }
                            savedEventIds = ids;
                        } catch (Exception e) { e.printStackTrace(); }
                    }
                });
    }

    // ── Load booked IDs ──────────────────────────────────────────────────────

    private void loadBookedIds() {
        RequestBody body = new FormBody.Builder()
                .add("action",  "get")
                .add("user_id", String.valueOf(userId))
                .build();

        client.newCall(new Request.Builder().url(bookUrl).post(body).build())
                .enqueue(new Callback() {
                    @Override public void onFailure(Call call, IOException e) { }

                    @Override public void onResponse(Call call, Response response) throws IOException {
                        String data = response.body() != null ? response.body().string() : "";
                        try {
                            JSONObject obj      = new JSONObject(data);
                            JSONArray  bookings = obj.optJSONArray("bookings");
                            Set<Integer> ids    = new HashSet<>();
                            if (bookings != null) {
                                for (int i = 0; i < bookings.length(); i++) {
                                    ids.add(bookings.getJSONObject(i).optInt("event_id"));
                                }
                            }
                            bookedEventIds = ids;
                            // Refresh the list so badges appear immediately
                            runOnUiThread(() -> {
                                String current = edtSearch.getText().toString().trim();
                                if (current.isEmpty()) loadEvents(); else searchEvents();
                            });
                        } catch (Exception e) { e.printStackTrace(); }
                    }
                });
    }

    // ── Load & search events ─────────────────────────────────────────────────

    private void loadEvents() {
        client.newCall(new Request.Builder().url(getEventsUrl).build())
                .enqueue(new Callback() {
                    @Override public void onFailure(Call call, IOException e) {
                        runOnUiThread(() ->
                                Toast.makeText(Home_page.this, "Failed to load events", Toast.LENGTH_SHORT).show());
                    }
                    @Override public void onResponse(Call call, Response response) throws IOException {
                        String data = response.body() != null ? response.body().string() : "";
                        runOnUiThread(() -> displayEvents(data));
                    }
                });
    }

    private void searchEvents() {
        String query = edtSearch.getText().toString().trim();
        client.newCall(new Request.Builder()
                        .url(searchUrl + "?q=" + Uri.encode(query)).build())
                .enqueue(new Callback() {
                    @Override public void onFailure(Call call, IOException e) {
                        runOnUiThread(() ->
                                Toast.makeText(Home_page.this, "Search failed", Toast.LENGTH_SHORT).show());
                    }
                    @Override public void onResponse(Call call, Response response) throws IOException {
                        String data = response.body() != null ? response.body().string() : "";
                        runOnUiThread(() -> displayEvents(data));
                    }
                });
    }

    // ── Display ──────────────────────────────────────────────────────────────

    private void showNoEvents(String message) {
        container.removeAllViews();
        tvNoEvents.setVisibility(View.VISIBLE);
        tvNoEvents.setText(message);
    }

    private void displayEvents(String data) {
        try {
            JSONObject obj    = new JSONObject(data);
            JSONArray  events = obj.optJSONArray("events");

            if (events == null || events.length() == 0) {
                String searchText = edtSearch.getText().toString().trim();
                showNoEvents(searchText.isEmpty()
                        ? "No events available 😕"
                        : (isFinalSearch
                        ? "No events found for \"" + searchText + "\" 😕"
                        : "No matching events 😕"));
                return;
            }

            container.removeAllViews();
            int eventsShown = 0;

            for (int i = 0; i < events.length(); i++) {
                JSONObject event    = events.getJSONObject(i);
                String     category = event.optString("category", "");

                if (!matchesPreferences(category)) continue;

                eventsShown++;

                View card = LayoutInflater.from(this)
                        .inflate(R.layout.event_card, container, false);

                TextView tvTitle      = card.findViewById(R.id.tvTitle);
                TextView tvCategory   = card.findViewById(R.id.tvCategory);
                TextView tvVenue      = card.findViewById(R.id.tvVenue);
                TextView tvCardDate   = card.findViewById(R.id.tvCardDate);
                TextView tvCardTime   = card.findViewById(R.id.tvCardTime);
                TextView tvGoingBadge = card.findViewById(R.id.tvGoingBadge);
                Button   btnView      = card.findViewById(R.id.btnView);
                Button   btnRemove    = card.findViewById(R.id.btnRemove);

                int    eventId     = event.optInt("event_id");
                String title       = event.optString("title", "");
                String venue       = event.optString("venue", "");
                String date        = event.optString("event_date", "");
                String time        = event.optString("time", "");
                String price       = event.optString("price", "");
                String description = event.optString("description", "");

                tvTitle.setText(title.isEmpty()    ? "No Title"    : title);
                tvCategory.setText(category.isEmpty() ? "No Category" : category);
                tvVenue.setText("📍 " + (venue.isEmpty() ? "Venue TBC" : venue));
                tvCardDate.setText("📅 " + (date.isEmpty() ? "Date TBC" : date));
                tvCardTime.setText("🕐 " + (time.isEmpty() ? "Time TBC" : time));

                // Show "You're Going!" badge if booked
                if (bookedEventIds.contains(eventId)) {
                    tvGoingBadge.setVisibility(View.VISIBLE);
                } else {
                    tvGoingBadge.setVisibility(View.GONE);
                }

                btnRemove.setVisibility(View.GONE);

                btnView.setOnClickListener(v -> {
                    Intent intent = new Intent(Home_page.this, EventDetailActivity.class);
                    intent.putExtra("event_id",   eventId);
                    intent.putExtra("title",       title);
                    intent.putExtra("category",    category);
                    intent.putExtra("venue",       venue);
                    intent.putExtra("date",        date);
                    intent.putExtra("time",        time);
                    intent.putExtra("price",       price);
                    intent.putExtra("description", description);
                    intent.putExtra("user_id",     userId);
                    intent.putExtra("from_saved",  savedEventIds.contains(eventId));
                    startActivity(intent);
                });

                container.addView(card);
            }

            if (eventsShown == 0) {
                String searchText = edtSearch.getText().toString().trim();
                showNoEvents(searchText.isEmpty()
                        ? "No events available 😕"
                        : (isFinalSearch
                        ? "No events found for \"" + searchText + "\" 😕"
                        : "No matching events 😕"));
            } else {
                tvNoEvents.setVisibility(View.GONE);
            }

        } catch (Exception e) {
            Toast.makeText(this, "Error loading data: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // ── Preference filter ────────────────────────────────────────────────────

    private boolean matchesPreferences(String category) {
        boolean music    = prefs.getBoolean("music",    false);
        boolean sports   = prefs.getBoolean("sports",   false);
        boolean workshop = prefs.getBoolean("workshop", false);
        boolean festival = prefs.getBoolean("festival", false);

        boolean filterOn = music || sports || workshop || festival;
        if (!filterOn) return true;

        String cat = category.toLowerCase().trim();

        if (sports   && Arrays.asList("sports", "sport", "soccer", "rugby", "hockey",
                "cricket", "basketball", "tennis", "football").contains(cat)) return true;
        if (music    && Arrays.asList("music", "concert", "concerts", "live music",
                "jazz", "hip hop", "afrobeats", "amapiano").contains(cat)) return true;
        if (workshop && Arrays.asList("workshop", "workshops", "seminar", "training",
                "class", "course").contains(cat)) return true;
        if (festival && Arrays.asList("festival", "festivals", "carnival", "fair",
                "expo", "celebration").contains(cat)) return true;

        return false;
    }
}
package com.example.myapplication;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;

import com.google.android.material.textfield.TextInputEditText;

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

public class AdminActivity extends AppCompatActivity {

    LinearLayout eventListContainer;
    OkHttpClient client;
    int userId = -1;
    String fullName = "", email = "";

    static final String BASE            = "https://wmc.ms.wits.ac.za/students/sgroup2735/";
    static final String URL_GET         = BASE + "get_events.php";
    static final String URL_ADD         = BASE + "add_event.php";
    static final String URL_UPDATE      = BASE + "update_event.php";
    static final String URL_DELETE      = BASE + "delete_event.php";
    static final String URL_DELETE_ACCT = BASE + "delete_account.php";

    private static final String[] CATEGORIES = {
            "Select a category…",
            "Music", "Festival", "Sport", "Business", "Workshop",
            "Conference", "Networking", "Food & Drink", "Community",
            "Technology", "Gaming", "Wellness", "Outdoor",
            "Arts", "Education", "Virtual", "Family"
    };

    // ── Lifecycle ────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { /* locked */ }
        });

        userId   = getIntent().getIntExtra("user_id", -1);
        fullName = getIntent().getStringExtra("full_name") != null
                ? getIntent().getStringExtra("full_name") : "Admin";
        email    = getIntent().getStringExtra("email") != null
                ? getIntent().getStringExtra("email") : "";

        client = new OkHttpClient();
        eventListContainer = findViewById(R.id.eventListContainer);
        findViewById(R.id.btnShowAddForm).setOnClickListener(v -> showAddDialog());

        ImageButton btnProfile = findViewById(R.id.btnAdminProfile);
        btnProfile.setOnClickListener(v -> showAdminProfileDialog());

        loadEvents();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadEvents();
    }

    // ── Admin Profile Dialog ─────────────────────────────────────────────────

    private void showAdminProfileDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(60, 40, 60, 20);

        TextView tvAvatar = new TextView(this);
        String initial = fullName.isEmpty() ? "A" : String.valueOf(fullName.charAt(0)).toUpperCase();
        tvAvatar.setText(initial);
        tvAvatar.setTextSize(36f);
        tvAvatar.setTextColor(0xFFFFFFFF);
        tvAvatar.setGravity(Gravity.CENTER);
        tvAvatar.setTypeface(null, android.graphics.Typeface.BOLD);
        tvAvatar.setBackgroundColor(0xFF3F51B5);
        LinearLayout.LayoutParams avatarLp = new LinearLayout.LayoutParams(160, 160);
        avatarLp.gravity = Gravity.CENTER_HORIZONTAL;
        avatarLp.setMargins(0, 0, 0, 20);
        tvAvatar.setLayoutParams(avatarLp);
        layout.addView(tvAvatar);

        TextView tvBadge = new TextView(this);
        tvBadge.setText("ADMINISTRATOR");
        tvBadge.setTextSize(11f);
        tvBadge.setTextColor(0xFFFFFFFF);
        tvBadge.setBackgroundColor(0xFF388E3C);
        tvBadge.setPadding(24, 8, 24, 8);
        tvBadge.setGravity(Gravity.CENTER);
        tvBadge.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams badgeLp =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        badgeLp.gravity = Gravity.CENTER_HORIZONTAL;
        badgeLp.setMargins(0, 0, 0, 24);
        tvBadge.setLayoutParams(badgeLp);
        layout.addView(tvBadge);

        layout.addView(makeInfoRow("👤  Name",    fullName));
        layout.addView(makeInfoRow("✉️  Email",   email));
        layout.addView(makeInfoRow("🔑  User ID", String.valueOf(userId)));

        Button btnChangePass = new Button(this);
        btnChangePass.setText("Change Password");
        btnChangePass.setBackgroundColor(0xFF3F51B5);
        btnChangePass.setTextColor(0xFFFFFFFF);
        LinearLayout.LayoutParams passBtnLp =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        passBtnLp.setMargins(0, 16, 0, 8);
        btnChangePass.setLayoutParams(passBtnLp);

        Button btnLogout = new Button(this);
        btnLogout.setText("Logout");
        btnLogout.setBackgroundColor(0xFFD32F2F);
        btnLogout.setTextColor(0xFFFFFFFF);
        LinearLayout.LayoutParams logoutLp =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        logoutLp.setMargins(0, 0, 0, 8);
        btnLogout.setLayoutParams(logoutLp);

        Button btnDeleteAccount = new Button(this);
        btnDeleteAccount.setText("Delete Account");
        btnDeleteAccount.setBackgroundColor(0xFFFFEBEE);
        btnDeleteAccount.setTextColor(0xFFB71C1C);
        btnDeleteAccount.setLayoutParams(
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));

        layout.addView(btnChangePass);
        layout.addView(btnLogout);
        layout.addView(btnDeleteAccount);

        AlertDialog profileDialog = new AlertDialog.Builder(this)
                .setView(layout)
                .setNegativeButton("Close", null)
                .create();

        btnChangePass.setOnClickListener(v -> { profileDialog.dismiss(); showChangePasswordDialog(); });

        btnLogout.setOnClickListener(v -> {
            profileDialog.dismiss();
            new AlertDialog.Builder(this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout?")
                    .setPositiveButton("Logout", (d, w) -> {
                        Intent intent = new Intent(AdminActivity.this, MainActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        btnDeleteAccount.setOnClickListener(v -> { profileDialog.dismiss(); showDeleteAccountDialog(); });

        profileDialog.show();
    }

    private LinearLayout makeInfoRow(String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rowLp =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.setMargins(0, 0, 0, 16);
        row.setLayoutParams(rowLp);

        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextSize(11f);
        tvLabel.setTextColor(0xFF9E9E9E);
        tvLabel.setTypeface(null, android.graphics.Typeface.BOLD);
        row.addView(tvLabel);

        TextView tvValue = new TextView(this);
        tvValue.setText(value);
        tvValue.setTextSize(15f);
        tvValue.setTextColor(0xFF212121);
        row.addView(tvValue);

        View divider = new View(this);
        divider.setBackgroundColor(0xFFEEEEEE);
        divider.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1));
        row.addView(divider);

        return row;
    }

    // ── Delete Account Dialog ────────────────────────────────────────────────

    private void showDeleteAccountDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(60, 30, 60, 10);

        LinearLayout.LayoutParams fieldLp =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        fieldLp.setMargins(0, 0, 0, 12);

        EditText edtPassword = new EditText(this);
        edtPassword.setHint("Password");
        edtPassword.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        edtPassword.setLayoutParams(fieldLp);

        EditText edtAdminCode = new EditText(this);
        edtAdminCode.setHint("Admin access code");
        edtAdminCode.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        edtAdminCode.setLayoutParams(fieldLp);

        layout.addView(edtPassword);
        layout.addView(edtAdminCode);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Delete Account")
                .setMessage("This action is permanent and cannot be undone.")
                .setView(layout)
                .setPositiveButton("Delete", null)
                .setNegativeButton("Cancel", null)
                .setCancelable(false)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String password  = edtPassword.getText().toString().trim();
                String adminCode = edtAdminCode.getText().toString().trim();
                if (password.isEmpty() && adminCode.isEmpty()) { toast("Please fill in all required fields"); return; }
                if (password.isEmpty()) { toast("Please enter your password"); return; }
                if (adminCode.isEmpty()) { toast("Please enter the admin access code"); return; }
                attemptDeleteAccount(password, adminCode, dialog);
            });
        });

        dialog.show();
    }

    private void attemptDeleteAccount(String password, String adminCode, AlertDialog dialog) {
        RequestBody body = new FormBody.Builder()
                .add("user_id",    String.valueOf(userId))
                .add("email",      email)
                .add("password",   password)
                .add("is_admin",   "true")
                .add("admin_code", adminCode)
                .build();

        client.newCall(new Request.Builder().url(URL_DELETE_ACCT).post(body).build())
                .enqueue(new Callback() {
                    @Override public void onFailure(Call call, IOException e) {
                        runOnUiThread(() -> toast("Connection failed."));
                    }
                    @Override public void onResponse(Call call, Response response) throws IOException {
                        String res = response.body() != null ? response.body().string().trim() : "";
                        String cleaned = res.replaceAll("^[^{]*", "").trim();
                        runOnUiThread(() -> {
                            if (res.isEmpty()) { toast("No response from server"); return; }
                            try {
                                JSONObject obj = new JSONObject(cleaned);
                                if (obj.getString("status").equals("success")) {
                                    dialog.dismiss();
                                    toast("Account deleted successfully");
                                    Intent intent = new Intent(AdminActivity.this, MainActivity.class);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    finish();
                                } else {
                                    toast(obj.optString("message", "Incorrect credentials"));
                                }
                            } catch (Exception e) {
                                toast("Server error. Please try again later.");
                            }
                        });
                    }
                });
    }

    // ── Change Password Dialog ───────────────────────────────────────────────

    private void showChangePasswordDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(60, 30, 60, 10);

        LinearLayout.LayoutParams fieldLp =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        fieldLp.setMargins(0, 0, 0, 12);

        EditText edtCurrent = new EditText(this);
        edtCurrent.setHint("Current Password");
        edtCurrent.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        edtCurrent.setLayoutParams(fieldLp);

        EditText edtNew = new EditText(this);
        edtNew.setHint("New Password");
        edtNew.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout.LayoutParams newLp =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        newLp.setMargins(0, 0, 0, 4);
        edtNew.setLayoutParams(newLp);

        TextView tvHint = new TextView(this);
        tvHint.setText("• At least 6 characters\n• Must contain at least one number");
        tvHint.setTextSize(11f);
        tvHint.setTextColor(0xFF888888);
        LinearLayout.LayoutParams hintLp =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        hintLp.setMargins(4, 0, 0, 12);
        tvHint.setLayoutParams(hintLp);

        EditText edtConfirm = new EditText(this);
        edtConfirm.setHint("Confirm New Password");
        edtConfirm.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        edtConfirm.setLayoutParams(fieldLp);

        layout.addView(edtCurrent);
        layout.addView(edtNew);
        layout.addView(tvHint);
        layout.addView(edtConfirm);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Change Password")
                .setView(layout)
                .setPositiveButton("Update", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String current = edtCurrent.getText().toString().trim();
                String newPass = edtNew.getText().toString().trim();
                String confirm = edtConfirm.getText().toString().trim();
                if (current.isEmpty() || newPass.isEmpty() || confirm.isEmpty()) { toast("Please fill in all fields"); return; }
                if (!newPass.equals(confirm)) { toast("New passwords do not match"); return; }
                if (newPass.length() < 6) { toast("Password must be at least 6 characters"); return; }
                if (!newPass.matches(".*\\d.*")) { toast("Password must contain at least one number"); return; }

                RequestBody body = new FormBody.Builder()
                        .add("user_id",      String.valueOf(userId))
                        .add("old_password", current)
                        .add("new_password", newPass)
                        .build();

                client.newCall(new Request.Builder().url(BASE + "update_password.php").post(body).build())
                        .enqueue(new Callback() {
                            @Override public void onFailure(Call call, IOException e) {
                                runOnUiThread(() -> toast("Connection failed"));
                            }
                            @Override public void onResponse(Call call, Response response) throws IOException {
                                String res = response.body() != null ? response.body().string() : "";
                                runOnUiThread(() -> {
                                    try {
                                        JSONObject obj = new JSONObject(res);
                                        if (obj.getString("status").equals("success")) {
                                            toast("Password updated ✔");
                                            dialog.dismiss();
                                        } else {
                                            toast(obj.optString("message", "Update failed"));
                                        }
                                    } catch (Exception ex) {
                                        toast("Server error. Please try again later.");
                                    }
                                });
                            }
                        });
            });
        });

        dialog.show();
    }

    // ── Load & display all events ────────────────────────────────────────────

    private void loadEvents() {
        client.newCall(new Request.Builder().url(URL_GET).build()).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> toast("Network error: " + e.getMessage()));
            }
            @Override public void onResponse(Call call, Response response) throws IOException {
                String body = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> renderEvents(body));
            }
        });
    }

    private void renderEvents(String json) {
        eventListContainer.removeAllViews();
        try {
            JSONObject obj    = new JSONObject(json);
            JSONArray  events = obj.optJSONArray("events");

            if (events == null || events.length() == 0) {
                TextView empty = new TextView(this);
                empty.setText("No events found.");
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(0, 40, 0, 0);
                eventListContainer.addView(empty);
                return;
            }

            for (int i = 0; i < events.length(); i++) {
                JSONObject e = events.getJSONObject(i);
                eventListContainer.addView(buildEventCard(
                        e.optInt("event_id"),
                        e.optString("title", ""),
                        e.optString("category", ""),
                        e.optString("venue", ""),
                        e.optString("event_date", ""),
                        e.optString("time", ""),
                        e.optString("description", ""),
                        e.optString("price", "")
                ));
            }
        } catch (Exception ex) {
            toast("Parse error: " + ex.getMessage());
        }
    }

    private View buildEventCard(int eventId, String title, String category,
                                String venue, String date, String time,
                                String description, String price) {

        View card = LayoutInflater.from(this)
                .inflate(R.layout.event_card, eventListContainer, false);

        ((TextView) card.findViewById(R.id.tvTitle))
                .setText(title.isEmpty() ? "No Title" : title);
        ((TextView) card.findViewById(R.id.tvCategory))
                .setText(category.isEmpty() ? "Uncategorised" : category);
        ((TextView) card.findViewById(R.id.tvVenue))
                .setText(venue.isEmpty() ? "Venue TBC" : "📍 " + venue);

        Button btnView   = card.findViewById(R.id.btnView);
        Button btnRemove = card.findViewById(R.id.btnRemove);

        btnView.setText("Edit");
        btnView.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFFB8F2FC));
        btnView.setTextColor(0xFF000000);
        btnView.setOnClickListener(v ->
                showEditDialog(eventId, title, category, venue, date, time, description, price));

        btnRemove.setVisibility(View.VISIBLE);
        btnRemove.setText("Delete");
        btnRemove.setOnClickListener(v -> confirmDelete(eventId, title));

        return card;
    }

    // ── Add Dialog ───────────────────────────────────────────────────────────

    private void showAddDialog() {
        View form = LayoutInflater.from(this)
                .inflate(R.layout.admin_event_form, null);

        setupDatePicker(form);
        setupCategorySpinner(form, null);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Add New Event")
                .setView(form)
                .setPositiveButton("Add", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    String title    = getFormField(form, R.id.etFormTitle);
                    String category = getSpinnerCategory(form);
                    String venue    = getFormField(form, R.id.etFormVenue);
                    String date     = getFormField(form, R.id.etFormDate);
                    String time     = getFormField(form, R.id.etFormTime);
                    String desc     = getFormField(form, R.id.etFormDescription);
                    String price    = getFormField(form, R.id.etFormPrice);

                    if (title.isEmpty() || category.isEmpty() || venue.isEmpty()
                            || date.isEmpty() || time.isEmpty()) {
                        toast("Please fill all required fields"); return;
                    }
                    if (!price.isEmpty()) {
                        try { if (Double.parseDouble(price) < 0) { toast("Price cannot be negative"); return; } }
                        catch (NumberFormatException e) { toast("Enter a valid price"); return; }
                    }
                    addEvent(title, category, venue, date, time, desc, price);
                    dialog.dismiss();
                })
        );

        dialog.show();
    }

    // ── Edit Dialog ──────────────────────────────────────────────────────────

    private void showEditDialog(int eventId, String title, String category,
                                String venue, String date, String time,
                                String description, String price) {

        View form = LayoutInflater.from(this)
                .inflate(R.layout.admin_event_form, null);

        setFormField(form, R.id.etFormTitle,       title);
        setFormField(form, R.id.etFormVenue,       venue);
        setFormField(form, R.id.etFormDate,        date);
        setFormField(form, R.id.etFormTime,        time);
        setFormField(form, R.id.etFormDescription, description);
        setFormField(form, R.id.etFormPrice,       price);

        setupDatePicker(form);
        setupCategorySpinner(form, category);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit Event")
                .setView(form)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    String newTitle    = getFormField(form, R.id.etFormTitle);
                    String newCategory = getSpinnerCategory(form);
                    String newVenue    = getFormField(form, R.id.etFormVenue);
                    String newDate     = getFormField(form, R.id.etFormDate);
                    String newTime     = getFormField(form, R.id.etFormTime);
                    String newDesc     = getFormField(form, R.id.etFormDescription);
                    String newPrice    = getFormField(form, R.id.etFormPrice);

                    if (newTitle.isEmpty() || newCategory.isEmpty() || newVenue.isEmpty()
                            || newDate.isEmpty() || newTime.isEmpty()) {
                        toast("Please fill all required fields"); return;
                    }
                    if (!newPrice.isEmpty()) {
                        try { if (Double.parseDouble(newPrice) < 0) { toast("Price cannot be negative"); return; } }
                        catch (NumberFormatException e) { toast("Enter a valid price"); return; }
                    }
                    updateEvent(eventId, newTitle, newCategory, newVenue, newDate, newTime, newDesc, newPrice);
                    dialog.dismiss();
                })
        );

        dialog.show();
    }

    // ── Form helpers ─────────────────────────────────────────────────────────

    private void setupCategorySpinner(View form, String selected) {
        Spinner spinner = form.findViewById(R.id.spinnerCategory);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, CATEGORIES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);

        if (selected != null && !selected.isEmpty()) {
            for (int i = 0; i < CATEGORIES.length; i++) {
                if (CATEGORIES[i].equalsIgnoreCase(selected)) {
                    spinner.setSelection(i);
                    break;
                }
            }
        }
    }

    private String getSpinnerCategory(View form) {
        Spinner spinner = form.findViewById(R.id.spinnerCategory);
        String selected = spinner.getSelectedItem().toString();
        return selected.equals("Select a category…") ? "" : selected;
    }

    private void setupDatePicker(View form) {
        TextInputEditText etDate = form.findViewById(R.id.etFormDate);
        form.findViewById(R.id.btnFormDatePicker).setOnClickListener(v -> {
            java.util.Calendar cal = java.util.Calendar.getInstance();
            String existing = etDate.getText() != null ? etDate.getText().toString() : "";
            if (!existing.isEmpty()) {
                try {
                    String[] p = existing.split("-");
                    cal.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
                } catch (Exception ignored) {}
            }
            new android.app.DatePickerDialog(this,
                    (view, year, month, day) -> etDate.setText(
                            String.format(java.util.Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, day)),
                    cal.get(java.util.Calendar.YEAR),
                    cal.get(java.util.Calendar.MONTH),
                    cal.get(java.util.Calendar.DAY_OF_MONTH)
            ).show();
        });
    }

    private String getFormField(View form, int id) {
        TextInputEditText et = form.findViewById(id);
        return et != null && et.getText() != null ? et.getText().toString().trim() : "";
    }

    private void setFormField(View form, int id, String value) {
        TextInputEditText et = form.findViewById(id);
        if (et != null) et.setText(value);
    }

    // ── Delete confirmation ──────────────────────────────────────────────────

    private void confirmDelete(int eventId, String title) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Event")
                .setMessage("Delete \"" + title + "\"? This cannot be undone.")
                .setPositiveButton("Delete", (d, w) -> deleteEvent(eventId))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ── API calls ────────────────────────────────────────────────────────────

    private void addEvent(String title, String category, String venue,
                          String date, String time, String desc, String price) {
        post(URL_ADD, new FormBody.Builder()
                        .add("user_id", String.valueOf(userId))
                        .add("title", title).add("category", category).add("venue", venue)
                        .add("event_date", date).add("time", time)
                        .add("description", desc).add("price", price).build(),
                "Event added ✔", "Failed to add event");
    }

    private void updateEvent(int eventId, String title, String category, String venue,
                             String date, String time, String desc, String price) {
        post(URL_UPDATE, new FormBody.Builder()
                        .add("user_id", String.valueOf(userId))
                        .add("event_id", String.valueOf(eventId))
                        .add("title", title).add("category", category).add("venue", venue)
                        .add("event_date", date).add("time", time)
                        .add("description", desc).add("price", price).build(),
                "Event updated ✔", "Failed to update event");
    }

    private void deleteEvent(int eventId) {
        post(URL_DELETE, new FormBody.Builder()
                        .add("user_id", String.valueOf(userId))
                        .add("event_id", String.valueOf(eventId)).build(),
                "Event deleted ✔", "Failed to delete event");
    }

    private void post(String url, RequestBody body, String successMsg, String failMsg) {
        client.newCall(new Request.Builder().url(url).post(body).build()).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> toast("Network error: " + e.getMessage()));
            }
            @Override public void onResponse(Call call, Response response) throws IOException {
                String res = response.body() != null ? response.body().string() : "";
                runOnUiThread(() -> {
                    if (res.contains("success")) { toast(successMsg); loadEvents(); }
                    else { toast(failMsg); }
                });
            }
        });
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ProfileActivity extends AppCompatActivity {

    TextView tvFullName, tvEmail;
    EditText edtCurrentPassword, edtNewPassword, edtConfirmPassword;
    Button btnUpdatePassword, btnLogout, btnDeleteAccount;

    OkHttpClient client;

    int userId = -1;
    String userEmail = "";

    String updatePasswordUrl =
            "https://wmc.ms.wits.ac.za/students/sgroup2735/update_password.php";
    String deleteAccountUrl =
            "https://wmc.ms.wits.ac.za/students/sgroup2735/delete_account.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        client = new OkHttpClient();

        userId    = getIntent().getIntExtra("user_id", -1);
        String fullName = getIntent().getStringExtra("full_name");
        userEmail       = getIntent().getStringExtra("email");

        tvFullName = findViewById(R.id.tvFullName);
        tvEmail    = findViewById(R.id.tvEmail);

        edtCurrentPassword = findViewById(R.id.edtCurrentPassword);
        edtNewPassword     = findViewById(R.id.edtNewPassword);
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword);
        btnUpdatePassword  = findViewById(R.id.btnUpdatePassword);
        btnLogout          = findViewById(R.id.logout);
        btnDeleteAccount   = findViewById(R.id.btnDeleteAccount);

        tvFullName.setText(fullName);
        tvEmail.setText(userEmail);

        btnUpdatePassword.setOnClickListener(v -> attemptPasswordUpdate());

        btnLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout?")
                    .setPositiveButton("Logout", (dialog, which) -> {
                        Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .setNegativeButton("Cancel", null)
                    .setCancelable(false)
                    .show();
        });

        btnDeleteAccount.setOnClickListener(v -> showDeleteAccountDialog());
    }

    // ── Delete Account ───────────────────────────────────────────────────────

    private void showDeleteAccountDialog() {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_delete_account, null);

        EditText edtEmail    = dialogView.findViewById(R.id.edtDeleteEmail);
        EditText edtPassword = dialogView.findViewById(R.id.edtDeletePassword);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Delete Account")
                .setMessage("This action is permanent and cannot be undone. Please enter your email and password to confirm.")
                .setView(dialogView)
                .setPositiveButton("Delete", null)
                .setNegativeButton("Cancel", null)
                .setCancelable(false)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String email    = edtEmail.getText().toString().trim();
                String password = edtPassword.getText().toString().trim();

                if (email.isEmpty() && password.isEmpty()) {
                    Toast.makeText(this, "Please fill in all required fields", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (email.isEmpty()) {
                    Toast.makeText(this, "Please enter your email", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (password.isEmpty()) {
                    Toast.makeText(this, "Please enter your password", Toast.LENGTH_SHORT).show();
                    return;
                }

                attemptDeleteAccount(email, password, dialog);
            });
        });

        dialog.show();
    }

    private void attemptDeleteAccount(String email, String password, AlertDialog dialog) {
        RequestBody body = new FormBody.Builder()
                .add("user_id",  String.valueOf(userId))
                .add("email",    email)
                .add("password", password)
                .build();

        Request request = new Request.Builder()
                .url(deleteAccountUrl)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(ProfileActivity.this,
                                "Connection failed. Check your internet.", Toast.LENGTH_SHORT).show()
                );
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String res = response.body() != null ? response.body().string().trim() : "";

                // Log the raw response so we can see exactly what PHP is returning
                Log.d("DELETE_ACCOUNT", "Raw response: " + res);

                runOnUiThread(() -> {
                    if (res.isEmpty()) {
                        Toast.makeText(ProfileActivity.this,
                                "No response from server", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Strip any BOM or whitespace characters PHP might output before JSON
                    String cleaned = res.replaceAll("^[^{]*", "").trim();

                    try {
                        JSONObject obj = new JSONObject(cleaned);
                        String status  = obj.getString("status");

                        if (status.equals("success")) {
                            dialog.dismiss();
                            Toast.makeText(ProfileActivity.this,
                                    "Account deleted successfully", Toast.LENGTH_SHORT).show();
                            Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            finish();
                        } else {
                            String message = obj.optString("message", "Incorrect credentials");
                            Toast.makeText(ProfileActivity.this, message, Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        // Show the raw response in the toast so we can see what PHP returned
                        Log.e("DELETE_ACCOUNT", "Parse error: " + e.getMessage());
                        Toast.makeText(ProfileActivity.this,
                                "Server returned: " + res.substring(0, Math.min(res.length(), 100)),
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    // ── Update Password ──────────────────────────────────────────────────────

    private void attemptPasswordUpdate() {
        String currentPassword = edtCurrentPassword.getText().toString().trim();
        String newPassword     = edtNewPassword.getText().toString().trim();
        String confirmPassword = edtConfirmPassword.getText().toString().trim();

        if (currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            Toast.makeText(this, "New passwords do not match", Toast.LENGTH_SHORT).show();
            return;
        }

        if (newPassword.length() < 6) {
            Toast.makeText(this, "New password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!newPassword.matches(".*\\d.*")) {
            Toast.makeText(this, "New password must contain at least one number", Toast.LENGTH_SHORT).show();
            return;
        }

        RequestBody body = new FormBody.Builder()
                .add("user_id",      String.valueOf(userId))
                .add("old_password", currentPassword)
                .add("new_password", newPassword)
                .build();

        Request request = new Request.Builder()
                .url(updatePasswordUrl)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(ProfileActivity.this,
                                "Connection failed. Check your internet.", Toast.LENGTH_SHORT).show()
                );
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String res = response.body() != null ? response.body().string().trim() : "";
                Log.d("UPDATE_PASSWORD", "Raw response: " + res);

                String cleaned = res.replaceAll("^[^{]*", "").trim();

                runOnUiThread(() -> {
                    if (res.isEmpty()) {
                        Toast.makeText(ProfileActivity.this,
                                "No response from server", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        JSONObject obj = new JSONObject(cleaned);
                        String status  = obj.getString("status");

                        if (status.equals("success")) {
                            Toast.makeText(ProfileActivity.this,
                                    "Password updated ✓", Toast.LENGTH_SHORT).show();
                            edtCurrentPassword.setText("");
                            edtNewPassword.setText("");
                            edtConfirmPassword.setText("");
                        } else {
                            String message = obj.optString("message", "Update failed");
                            Toast.makeText(ProfileActivity.this, message, Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Log.e("UPDATE_PASSWORD", "Parse error: " + e.getMessage());
                        Toast.makeText(ProfileActivity.this,
                                "Server returned: " + res.substring(0, Math.min(res.length(), 100)),
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }
}
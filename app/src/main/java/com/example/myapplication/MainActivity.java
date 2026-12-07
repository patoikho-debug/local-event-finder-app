package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.os.Build;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private static final int NOTIF_PERMISSION_CODE = 100;

    TextInputEditText edtEmailLog, edtPasswordLog;
    Button btnLog, btnReg;
    TextView tvForgotPassword;

    OkHttpClient client;

    String loginURL = "https://wmc.ms.wits.ac.za/students/sgroup2735/login.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        client = new OkHttpClient();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        NOTIF_PERMISSION_CODE
                );
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        edtEmailLog      = findViewById(R.id.edtEmailLog);
        edtPasswordLog   = findViewById(R.id.edtPasswordLog);
        btnLog           = findViewById(R.id.btnLog);
        btnReg           = findViewById(R.id.btnReg);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);

        btnReg.setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, Register.class);
            startActivity(i);
        });

        btnLog.setOnClickListener(v -> attemptLogin());

        tvForgotPassword.setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, ForgotPasswordActivity.class);
            startActivity(i);
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == NOTIF_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Notifications enabled", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Notifications disabled — you won't receive event reminders", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void attemptLogin() {
        String email    = edtEmailLog.getText().toString().trim();
        String password = edtPasswordLog.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
            return;
        }

        RequestBody requestBody = new FormBody.Builder()
                .add("email", email)
                .add("password", password)
                .build();

        Request request = new Request.Builder()
                .url(loginURL)
                .post(requestBody)
                .build();

        client.newCall(request).enqueue(new Callback() {

            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(MainActivity.this, "Connection Failed", Toast.LENGTH_SHORT).show()
                );
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (response.isSuccessful()) {
                    final String responseData = response.body().string();

                    runOnUiThread(() -> {
                        try {
                            JSONObject obj = new JSONObject(responseData);
                            String status = obj.getString("status");

                            if (status.equals("success")) {
                                String role     = obj.getString("role");
                                int    userId   = obj.getInt("user_id");
                                String fullName = obj.getString("full_name");
                                String email    = obj.getString("email");

                                Toast.makeText(MainActivity.this, "Login Successful", Toast.LENGTH_SHORT).show();

                                if (role.equals("admin")) {
                                    Intent i = new Intent(MainActivity.this, AdminActivity.class);
                                    i.putExtra("user_id", userId);
                                    i.putExtra("full_name", fullName);
                                    i.putExtra("email", email);
                                    startActivity(i);
                                } else {
                                    Intent i = new Intent(MainActivity.this, Home_page.class);
                                    i.putExtra("user_id", userId);
                                    i.putExtra("full_name", fullName);
                                    i.putExtra("email", email);
                                    startActivity(i);
                                }

                                finish();

                            } else {
                                Toast.makeText(MainActivity.this, "Invalid Login", Toast.LENGTH_SHORT).show();
                            }

                        } catch (Exception e) {
                            e.printStackTrace();
                            Toast.makeText(MainActivity.this, "Error parsing response", Toast.LENGTH_SHORT).show();
                        }
                    });

                } else {
                    runOnUiThread(() ->
                            Toast.makeText(MainActivity.this, "Server Error", Toast.LENGTH_SHORT).show()
                    );
                }
            }
        });
    }
}
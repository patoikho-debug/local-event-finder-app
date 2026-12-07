package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class Register extends AppCompatActivity {

    TextInputEditText txtUserName, txtEmail, txtPassword, txtConfirmPassword,
            txtSecurityQuestion, txtSecurityAnswer, txtAdminCode;

    TextInputLayout layoutAdminCode;
    TextView tvAdminHint;
    RadioGroup rgRole;
    RadioButton rbUser, rbAdmin;
    Button button, btnExit;

    OkHttpClient client;

    // Admin access code — change this to whatever your group decides
    private static final String ADMIN_ACCESS_CODE = "admin2735";

    String registerURL = "https://wmc.ms.wits.ac.za/students/sgroup2735/register.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        client = new OkHttpClient();

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        txtUserName         = findViewById(R.id.txtUserName);
        txtEmail            = findViewById(R.id.txtEmail);
        txtPassword         = findViewById(R.id.txtPassword);
        txtConfirmPassword  = findViewById(R.id.txtConfirmPassword);
        txtSecurityQuestion = findViewById(R.id.txtSecurityQuestion);
        txtSecurityAnswer   = findViewById(R.id.txtSecurityAnswer);
        txtAdminCode        = findViewById(R.id.txtAdminCode);
        layoutAdminCode     = findViewById(R.id.layoutAdminCode);
        tvAdminHint         = findViewById(R.id.tvAdminHint);
        rgRole              = findViewById(R.id.rgRole);
        rbUser              = findViewById(R.id.rbUser);
        rbAdmin             = findViewById(R.id.rbAdmin);
        button              = findViewById(R.id.button);
        btnExit             = findViewById(R.id.btnExit);

        // Show/hide admin code field based on role selection
        rgRole.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbAdmin) {
                layoutAdminCode.setVisibility(View.VISIBLE);
                tvAdminHint.setVisibility(View.VISIBLE);
            } else {
                layoutAdminCode.setVisibility(View.GONE);
                tvAdminHint.setVisibility(View.GONE);
                txtAdminCode.setText("");
            }
        });

        button.setOnClickListener(v -> attemptRegister());

        btnExit.setOnClickListener(v -> {
            startActivity(new Intent(Register.this, MainActivity.class));
            finish();
        });
    }

    private void attemptRegister() {

        String fullName         = txtUserName.getText().toString().trim();
        String email            = txtEmail.getText().toString().trim();
        String password         = txtPassword.getText().toString().trim();
        String confirmPassword  = txtConfirmPassword.getText().toString().trim();
        String securityQuestion = txtSecurityQuestion.getText().toString().trim();
        String securityAnswer   = txtSecurityAnswer.getText().toString().trim();
        boolean isAdmin         = rbAdmin.isChecked();
        String adminCode        = txtAdminCode.getText().toString().trim();

        // --- Validation ---
        if (fullName.isEmpty() || email.isEmpty() || password.isEmpty()
                || confirmPassword.isEmpty() || securityQuestion.isEmpty()
                || securityAnswer.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (fullName.length() < 2) {
            Toast.makeText(this, "Please enter a valid name", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!password.matches(".*\\d.*")) {
            Toast.makeText(this, "Password must contain at least one number", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!password.equals(confirmPassword)) {
            Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
            return;
        }

        if (securityQuestion.length() < 5) {
            Toast.makeText(this, "Please enter a valid security question", Toast.LENGTH_SHORT).show();
            return;
        }

        if (securityAnswer.length() < 2) {
            Toast.makeText(this, "Please enter a valid security answer", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate admin code if admin role selected
        if (isAdmin) {
            if (adminCode.isEmpty()) {
                Toast.makeText(this, "Please enter the admin access code", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!adminCode.equals(ADMIN_ACCESS_CODE)) {
                Toast.makeText(this, "Invalid admin access code", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        // --- Send to server ---
        String role = isAdmin ? "admin" : "user";

        RequestBody requestBody = new FormBody.Builder()
                .add("full_name",         fullName)
                .add("email",             email)
                .add("password",          password)
                .add("security_question", securityQuestion)
                .add("security_answer",   securityAnswer)
                .add("role",              role)
                .build();

        Request request = new Request.Builder()
                .url(registerURL)
                .post(requestBody)
                .build();

        client.newCall(request).enqueue(new Callback() {

            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(Register.this, "Connection Failed", Toast.LENGTH_SHORT).show()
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
                                Toast.makeText(Register.this, "Registration Successful", Toast.LENGTH_SHORT).show();
                                startActivity(new Intent(Register.this, MainActivity.class));
                                finish();
                            } else {
                                String message = obj.optString("message", "Registration Failed");
                                Toast.makeText(Register.this, message, Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Toast.makeText(Register.this, "Error parsing response", Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    runOnUiThread(() ->
                            Toast.makeText(Register.this, "Server Error", Toast.LENGTH_SHORT).show()
                    );
                }
            }
        });
    }
}
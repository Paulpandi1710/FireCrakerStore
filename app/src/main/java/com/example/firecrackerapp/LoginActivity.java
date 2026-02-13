package com.example.firecrackerapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class LoginActivity extends AppCompatActivity {

    // Views
    private EditText etMobile, etPassword;
    private Button btnLogin;
    private TextView tvGoToSignUp;

    // Firebase
    private DatabaseReference databaseUsers;
    private DatabaseReference databaseAdmins; // NEW: Reference for admins

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // --- 1. AUTO-LOGIN CHECK ---
        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        String savedMobile = prefs.getString("mobile", "");
        boolean isAdmin = prefs.getBoolean("isAdmin", false);

        if (!savedMobile.isEmpty()) {
            if (isAdmin) {
                startActivity(new Intent(LoginActivity.this, AdminDashboardActivity.class));
            } else {
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
            }
            finish();
            return;
        }

        // 2. Initialize Firebase
        databaseUsers = FirebaseDatabase.getInstance().getReference("users");
        databaseAdmins = FirebaseDatabase.getInstance().getReference("admins"); // NEW

        // 3. Link Views
        etMobile = findViewById(R.id.etLoginEmail);
        etPassword = findViewById(R.id.etLoginPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvGoToSignUp = findViewById(R.id.tvGoToSignUp);

        // Animation
        Animation pulse = AnimationUtils.loadAnimation(this, R.anim.fire_pulse);
        btnLogin.startAnimation(pulse);

        // 4. Click Listener
        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String mobile = etMobile.getText().toString().trim();
                String password = etPassword.getText().toString().trim();

                if (mobile.isEmpty() || password.isEmpty()) {
                    Toast.makeText(LoginActivity.this, "Enter Mobile and Password", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!NetworkUtils.isConnected(LoginActivity.this)) {
                    Toast.makeText(LoginActivity.this, "No Internet Connection!", Toast.LENGTH_SHORT).show();
                    return;
                }

                LoadingUtils.show(LoginActivity.this);
                checkLogin(mobile, password);
            }
        });

        tvGoToSignUp.setOnClickListener(v -> startActivity(new Intent(LoginActivity.this, SignUpActivity.class)));
    }

    private void checkLogin(String mobile, String password) {
        // Step 1: Check if User exists and Password is correct in "users" table
        databaseUsers.child(mobile).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    User user = snapshot.getValue(User.class);

                    if (user != null && user.password != null && user.password.equals(password)) {
                        // Password is Correct! Now Check Role.
                        checkIfAdmin(mobile);
                    } else {
                        LoadingUtils.hide();
                        Toast.makeText(LoginActivity.this, "Wrong Password", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    LoadingUtils.hide();
                    Toast.makeText(LoginActivity.this, "User not found. Please Register.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                LoadingUtils.hide();
                Toast.makeText(LoginActivity.this, "Database Error", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // --- NEW FUNCTION: CHECK "admins" FOLDER ---
    private void checkIfAdmin(String mobile) {
        databaseAdmins.child(mobile).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                LoadingUtils.hide(); // Hide loading now that we know everything

                boolean isAdmin = snapshot.exists(); // If mobile number exists in "admins" folder, they are Admin

                // Save Session
                SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
                SharedPreferences.Editor editor = prefs.edit();
                editor.putString("mobile", mobile);
                editor.putBoolean("isAdmin", isAdmin); // Save the role
                editor.apply();

                if (isAdmin) {
                    Toast.makeText(LoginActivity.this, "Welcome Admin! \uD83D\uDE0E", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(LoginActivity.this, AdminDashboardActivity.class));
                } else {
                    Toast.makeText(LoginActivity.this, "Login Successful!", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(LoginActivity.this, MainActivity.class));
                }
                finish();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                LoadingUtils.hide();
                // If admin check fails, default to normal user to be safe
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                finish();
            }
        });
    }
}
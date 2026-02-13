package com.example.firecrackerapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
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

public class ProfileActivity extends AppCompatActivity {

    private EditText etName, etEmail, etLocation, etPassword;
    private TextView tvMobile, tvHeaderName;
    private Button btnLogout, btnEdit, btnSave, btnMyOrders;

    private View viewProfileGlow;
    private DatabaseReference databaseUsers;
    private String userMobile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // 1. Link Views
        tvHeaderName = findViewById(R.id.tvHeaderName);
        tvMobile = findViewById(R.id.tvProfileMobile);
        viewProfileGlow = findViewById(R.id.viewProfileGlow);

        etName = findViewById(R.id.etProfileName);
        etEmail = findViewById(R.id.etProfileEmail);
        etLocation = findViewById(R.id.etProfileLocation);
        etPassword = findViewById(R.id.etProfilePassword);

        btnEdit = findViewById(R.id.btnEditProfile);
        btnSave = findViewById(R.id.btnSaveProfile);
        btnMyOrders = findViewById(R.id.btnMyOrders);
        btnLogout = findViewById(R.id.btnLogout);

        // Animation
        Animation pulse = AnimationUtils.loadAnimation(this, R.anim.fire_pulse);
        viewProfileGlow.startAnimation(pulse);

        // 2. Get User Session
        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        userMobile = prefs.getString("mobile", "");

        if (userMobile.isEmpty()) {
            Toast.makeText(this, "Session Expired.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvMobile.setText(userMobile);
        fetchUserData();

        // 3. Logic Listeners
        btnEdit.setOnClickListener(v -> enableEditing(true));

        btnSave.setOnClickListener(v -> saveChanges());

        btnMyOrders.setOnClickListener(v -> {
            try {
                startActivity(new Intent(ProfileActivity.this, MyOrdersActivity.class));
            } catch (Exception e) {
                Toast.makeText(ProfileActivity.this, "Orders Page Not Found", Toast.LENGTH_SHORT).show();
            }
        });

        btnLogout.setOnClickListener(v -> {
            SharedPreferences.Editor editor = prefs.edit();
            editor.clear();
            editor.apply();
            Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }

    private void fetchUserData() {
        databaseUsers = FirebaseDatabase.getInstance().getReference("users").child(userMobile);
        databaseUsers.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String name = snapshot.child("name").getValue(String.class);
                    String email = snapshot.child("email").getValue(String.class);
                    String location = snapshot.child("location").getValue(String.class);
                    String password = snapshot.child("password").getValue(String.class);

                    if(name != null) {
                        etName.setText(name);
                        tvHeaderName.setText(name);
                    }
                    if(email != null) etEmail.setText(email);
                    if(location != null) etLocation.setText(location);
                    if(password != null) etPassword.setText(password);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void saveChanges() {
        // Only get the Location
        String newLocation = etLocation.getText().toString().trim();

        if (newLocation.isEmpty()) {
            etLocation.setError("Address cannot be empty");
            return;
        }

        databaseUsers = FirebaseDatabase.getInstance().getReference("users").child(userMobile);
        // Only Update Location in Database
        databaseUsers.child("location").setValue(newLocation);

        Toast.makeText(this, "Address Updated Successfully!", Toast.LENGTH_SHORT).show();
        enableEditing(false);
    }

    // --- SMART EDITING: ONLY LOCATION UNLOCKS ---
    private void enableEditing(boolean enable) {
        // Name, Email, Password always stay DISABLED (False)
        etName.setEnabled(false);
        etEmail.setEnabled(false);
        etPassword.setEnabled(false);

        // Only Location status changes
        etLocation.setEnabled(enable);

        if(enable) {
            btnSave.setVisibility(View.VISIBLE);
            btnEdit.setVisibility(View.GONE);

            // Highlight the Location box to show it's editable
            etLocation.requestFocus();
            etLocation.setSelection(etLocation.getText().length());
            etLocation.setBackgroundResource(R.drawable.bg_button_white); // Or a border drawable if you have one
        } else {
            btnSave.setVisibility(View.GONE);
            btnEdit.setVisibility(View.VISIBLE);
        }
    }
}
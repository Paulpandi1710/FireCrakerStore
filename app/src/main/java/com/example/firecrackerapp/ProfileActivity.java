package com.example.firecrackerapp;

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

public class ProfileActivity extends AppCompatActivity {

    private EditText etName, etEmail, etLocation, etPassword;
    private TextView tvMobile, tvHeaderName;
    private Button btnEdit, btnSave;
    private View viewProfileGlow;
    private DatabaseReference databaseUsers;
    private String userMobile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        tvHeaderName = findViewById(R.id.tvHeaderName);
        tvMobile = findViewById(R.id.tvProfileMobile);
        viewProfileGlow = findViewById(R.id.viewProfileGlow);
        etName = findViewById(R.id.etProfileName);
        etEmail = findViewById(R.id.etProfileEmail);
        etLocation = findViewById(R.id.etProfileLocation);
        etPassword = findViewById(R.id.etProfilePassword);
        btnEdit = findViewById(R.id.btnEditProfile);
        btnSave = findViewById(R.id.btnSaveProfile);

        Animation pulse = AnimationUtils.loadAnimation(this, R.anim.fire_pulse);
        viewProfileGlow.startAnimation(pulse);

        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        userMobile = prefs.getString("mobile", "");

        if (userMobile.isEmpty()) {
            Toast.makeText(this, "Session Expired.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvMobile.setText(userMobile);
        fetchUserData();

        btnEdit.setOnClickListener(v -> enableEditing(true));
        btnSave.setOnClickListener(v -> saveChanges());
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

                    if(name != null) { etName.setText(name); tvHeaderName.setText(name); }
                    if(email != null) etEmail.setText(email);
                    if(location != null) etLocation.setText(location);
                    if(password != null) etPassword.setText(password);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void saveChanges() {
        String newLocation = etLocation.getText().toString().trim();
        if (newLocation.isEmpty()) { etLocation.setError("Address cannot be empty"); return; }
        databaseUsers.child("location").setValue(newLocation);
        Toast.makeText(this, "Address Updated Successfully!", Toast.LENGTH_SHORT).show();
        enableEditing(false);
    }

    private void enableEditing(boolean enable) {
        etLocation.setEnabled(enable);
        if(enable) {
            btnSave.setVisibility(View.VISIBLE);
            btnEdit.setVisibility(View.GONE);
            etLocation.requestFocus();
            etLocation.setSelection(etLocation.getText().length());
            etLocation.setBackgroundResource(R.drawable.bg_button_white);
        } else {
            btnSave.setVisibility(View.GONE);
            btnEdit.setVisibility(View.VISIBLE);
        }
    }
}
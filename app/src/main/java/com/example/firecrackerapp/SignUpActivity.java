package com.example.firecrackerapp;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.IntentSender;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.auth.api.credentials.Credential;
import com.google.android.gms.auth.api.credentials.Credentials;
import com.google.android.gms.auth.api.credentials.HintRequest;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class SignUpActivity extends AppCompatActivity {

    private EditText etName, etMobile, etEmail, etLocation, etPassword;
    private Button btnSignUp;
    private ImageButton btnDetectLocation, btnGoogleSmart;
    private TextView tvGoToLogin;

    private FusedLocationProviderClient fusedLocationClient;
    private DatabaseReference databaseUsers;
    private FirebaseAuth mAuth;

    private static final int LOCATION_PERMISSION_REQUEST = 100;
    private static final int CREDENTIAL_PICKER_REQUEST = 101;
    private static final int RC_SIGN_IN = 102;

    // Flag to check if Google Verified the user
    private boolean isGmailVerified = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        // 1. Initialize Firebase
        databaseUsers = FirebaseDatabase.getInstance().getReference("users");
        mAuth = FirebaseAuth.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // 2. Link Views
        etName = findViewById(R.id.etSignName);
        etMobile = findViewById(R.id.etSignMobile);
        etEmail = findViewById(R.id.etSignEmail);
        etLocation = findViewById(R.id.etSignLocation);
        etPassword = findViewById(R.id.etSignPassword);
        btnSignUp = findViewById(R.id.btnSignUp);
        btnDetectLocation = findViewById(R.id.btnDetectLocation);
        tvGoToLogin = findViewById(R.id.tvGoToLogin);
        btnGoogleSmart = findViewById(R.id.btnGoogleSmart);

        // Animation
        Animation pulse = AnimationUtils.loadAnimation(this, R.anim.fire_pulse);
        btnSignUp.startAnimation(pulse);

        // 3. Listeners
        etMobile.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) requestPhoneHint();
        });
        etMobile.setOnClickListener(v -> requestPhoneHint());

        btnGoogleSmart.setOnClickListener(v -> signInWithGoogle());

        // If user manually types, remove "Verified" status
        etEmail.addTextChangedListener(new TextWatcher() {
            public void afterTextChanged(Editable s) { isGmailVerified = false; }
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
        });

        btnDetectLocation.setOnClickListener(v -> checkLocationPermission());
        btnSignUp.setOnClickListener(v -> handleRegistration());
        tvGoToLogin.setOnClickListener(v -> finish());
    }

    // --- GOOGLE SIGN IN (Opens the Account Selector) ---
    private void signInWithGoogle() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestProfile() // Get the name too
                .build();
        GoogleSignInClient client = GoogleSignIn.getClient(this, gso);

        // Sign out first to allow selecting a different account if needed
        client.signOut().addOnCompleteListener(task -> {
            startActivityForResult(client.getSignInIntent(), RC_SIGN_IN);
        });
    }

    // --- PHONE HINT (Sim Card Selector) ---
    private void requestPhoneHint() {
        HintRequest hintRequest = new HintRequest.Builder()
                .setPhoneNumberIdentifierSupported(true)
                .build();
        PendingIntent intent = Credentials.getClient(this).getHintPickerIntent(hintRequest);
        try {
            startIntentSenderForResult(intent.getIntentSender(), CREDENTIAL_PICKER_REQUEST, null, 0, 0, 0);
        } catch (IntentSender.SendIntentException e) { e.printStackTrace(); }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        // 1. Phone Hint Result
        if (requestCode == CREDENTIAL_PICKER_REQUEST && resultCode == RESULT_OK) {
            Credential credential = data.getParcelableExtra(Credential.EXTRA_KEY);
            if (credential != null) {
                String number = credential.getId();
                // Remove +91 or other codes for cleaner UI
                if (number.startsWith("+91")) number = number.replace("+91", "");
                etMobile.setText(number);
            }
        }

        // 2. Google Sign In Result
        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                if (account != null) {
                    // Success! Auto-fill and Verify
                    etEmail.setText(account.getEmail());
                    etName.setText(account.getDisplayName());
                    isGmailVerified = true;
                    etEmail.setError(null); // Clear errors
                    Toast.makeText(this, "Verified via Google!", Toast.LENGTH_SHORT).show();
                }
            } catch (ApiException e) {
                // If it fails, show the EXACT code so we know why
                Toast.makeText(this, "Google Error Code: " + e.getStatusCode(), Toast.LENGTH_LONG).show();
            }
        }
    }

    // --- REGISTRATION LOGIC ---
    private void handleRegistration() {
        String mobile = etMobile.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String name = etName.getText().toString().trim();
        String location = etLocation.getText().toString().trim();

        if (mobile.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all details", Toast.LENGTH_SHORT).show();
            return;
        }

        // 1. Attempt to Create User in Firebase
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Success: Save details
                        saveUserAndRedirect(mobile, name, email, location, password);
                    } else {
                        // Failed: Check why
                        try {
                            throw task.getException();
                        } catch (FirebaseAuthUserCollisionException e) {
                            // Email already exists!
                            Toast.makeText(this, "This email is already registered. Please Login.", Toast.LENGTH_LONG).show();
                        } catch (Exception e) {
                            Toast.makeText(this, "Registration Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private void saveUserAndRedirect(String mobile, String name, String email, String location, String pass) {
        FirebaseUser fUser = mAuth.getCurrentUser();
        User userData = new User(mobile, name, email, location, pass);

        // Save to Database
        databaseUsers.child(mobile).setValue(userData);

        // --- CHECK: TRUSTED OR MANUAL? ---
        if (isGmailVerified) {
            // Path A: Google Verified -> Go Home Directly
            Toast.makeText(this, "Welcome " + name + "!", Toast.LENGTH_SHORT).show();
            goToHome(mobile);
        } else {
            // Path B: Manual Typing -> Send Link
            if (fUser != null) {
                fUser.sendEmailVerification().addOnCompleteListener(task -> {
                    Toast.makeText(SignUpActivity.this, "Verification Link Sent to Email! Please Check Inbox.", Toast.LENGTH_LONG).show();
                    mAuth.signOut(); // Logout until verified
                    finish(); // Go to Login Screen
                });
            }
        }
    }

    private void goToHome(String mobile) {
        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        prefs.edit().putString("mobile", mobile).apply();
        Intent intent = new Intent(SignUpActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    // --- Location Permissions (Standard) ---
    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST);
        } else { getCurrentLocation(); }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            getCurrentLocation();
        }
    }

    private void getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
        Toast.makeText(this, "Detecting...", Toast.LENGTH_SHORT).show();
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                try {
                    Geocoder geocoder = new Geocoder(SignUpActivity.this, Locale.getDefault());
                    List<Address> addresses = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                    if (addresses != null && !addresses.isEmpty()) {
                        etLocation.setText(addresses.get(0).getAddressLine(0));
                    }
                } catch (IOException e) { e.printStackTrace(); }
            }
        });
    }
}
package com.example.firecrackerapp;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.*;

public class AdminNotificationActivity extends AppCompatActivity {

    private EditText etTitle, etMessage, etTargetMobile;
    private RadioGroup radioGroup;
    private RadioButton rbSingle;
    private Button btnSend;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_notification); // Links to the XML above

        etTitle = findViewById(R.id.etNotifTitle);
        etMessage = findViewById(R.id.etNotifMessage);
        etTargetMobile = findViewById(R.id.etTargetMobile);
        radioGroup = findViewById(R.id.radioGroupTarget);
        rbSingle = findViewById(R.id.rbSingleUser);
        btnSend = findViewById(R.id.btnSendNotif);

        // Toggle Input Visibility
        radioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbSingleUser) {
                etTargetMobile.setVisibility(View.VISIBLE);
            } else {
                etTargetMobile.setVisibility(View.GONE);
            }
        });

        btnSend.setOnClickListener(v -> sendNotification());
    }

    private void sendNotification() {
        String title = etTitle.getText().toString().trim();
        String message = etMessage.getText().toString().trim();

        if (title.isEmpty() || message.isEmpty()) {
            Toast.makeText(this, "Please enter Title and Message", Toast.LENGTH_SHORT).show();
            return;
        }

        if (rbSingle.isChecked()) {
            String mobile = etTargetMobile.getText().toString().trim();
            if (mobile.isEmpty()) {
                etTargetMobile.setError("Required");
                return;
            }
            pushNotification(mobile, title, message);
            Toast.makeText(this, "Sent to " + mobile, Toast.LENGTH_SHORT).show();
        } else {
            // Send to ALL
            DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");
            usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    for (DataSnapshot userSnap : snapshot.getChildren()) {
                        pushNotification(userSnap.getKey(), title, message);
                    }
                    Toast.makeText(AdminNotificationActivity.this, "Sent to Everyone!", Toast.LENGTH_SHORT).show();
                    finish();
                }
                @Override public void onCancelled(DatabaseError error) {}
            });
        }
    }

    private void pushNotification(String mobile, String title, String msg) {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("notifications").child(mobile);
        String id = String.valueOf(System.currentTimeMillis());
        NotificationModel notif = new NotificationModel(title, msg, System.currentTimeMillis(), "System");
        ref.child(id).setValue(notif);
    }
}
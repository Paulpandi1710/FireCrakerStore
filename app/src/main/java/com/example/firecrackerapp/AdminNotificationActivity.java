package com.example.firecrackerapp;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Locale;

public class AdminNotificationActivity extends AppCompatActivity {

    private EditText etTitle, etMessage, etTargetMobile;
    private RadioGroup radioGroup;
    private RadioButton rbSingle, rbAll;
    private Button btnSend, btnClearAlerts;

    private RecyclerView rvSupportMessages;
    private ArrayList<SupportMsg> supportList = new ArrayList<>();
    private SupportAdapter supportAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_notification);

        etTitle = findViewById(R.id.etNotifTitle);
        etMessage = findViewById(R.id.etNotifMessage);
        etTargetMobile = findViewById(R.id.etTargetMobile);
        radioGroup = findViewById(R.id.radioGroupTarget);
        rbSingle = findViewById(R.id.rbSingleUser);
        rbAll = findViewById(R.id.rbAllUsers);
        btnSend = findViewById(R.id.btnSendNotif);
        rvSupportMessages = findViewById(R.id.rvSupportMessages);

        // CLEAR TICKETS BUTTON - Add this to your XML if you want it on screen, otherwise it handles safely
        btnClearAlerts = findViewById(R.id.btnClearAlerts);

        rvSupportMessages.setLayoutManager(new LinearLayoutManager(this));
        supportAdapter = new SupportAdapter(supportList);
        rvSupportMessages.setAdapter(supportAdapter);

        radioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbSingleUser) etTargetMobile.setVisibility(View.VISIBLE);
            else etTargetMobile.setVisibility(View.GONE);
        });

        btnSend.setOnClickListener(v -> sendNotification());

        if(btnClearAlerts != null) {
            btnClearAlerts.setOnClickListener(v -> clearAllTickets());
        }

        loadCustomerMessagesAndMarkRead();
    }

    private void sendNotification() {
        String title = etTitle.getText().toString().trim();
        String message = etMessage.getText().toString().trim();

        if (title.isEmpty() || message.isEmpty()) { Toast.makeText(this, "Enter Title and Message", Toast.LENGTH_SHORT).show(); return; }

        if (rbSingle.isChecked()) {
            String mobile = etTargetMobile.getText().toString().trim();
            if (mobile.isEmpty()) { etTargetMobile.setError("Required"); return; }
            pushNotification(mobile, title, message);
            Toast.makeText(this, "Sent to " + mobile, Toast.LENGTH_SHORT).show();
            etTitle.setText(""); etMessage.setText("");
        } else {
            DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");
            usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                    for (DataSnapshot userSnap : snapshot.getChildren()) pushNotification(userSnap.getKey(), title, message);
                    Toast.makeText(AdminNotificationActivity.this, "Sent to Everyone!", Toast.LENGTH_SHORT).show();
                    etTitle.setText(""); etMessage.setText("");
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    private void pushNotification(String mobile, String title, String msg) {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("notifications").child(mobile);
        String id = String.valueOf(System.currentTimeMillis());
        NotificationModel notif = new NotificationModel(title, msg, System.currentTimeMillis(), "Support Desk");
        ref.child(id).setValue(notif);
    }

    private void loadCustomerMessagesAndMarkRead() {
        DatabaseReference adminRef = FirebaseDatabase.getInstance().getReference("admin_notifications");
        adminRef.addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                supportList.clear();
                for (DataSnapshot snap : snapshot.getChildren()) {
                    SupportMsg msg = snap.getValue(SupportMsg.class);
                    if (msg != null) {
                        msg.key = snap.getKey();
                        supportList.add(msg);
                        // Mark as read so the red badge disappears
                        if("unread".equals(msg.status) || "call_attempt".equals(msg.status)) {
                            snap.getRef().child("status").setValue("read");
                        }
                    }
                }
                Collections.reverse(supportList);
                supportAdapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void clearAllTickets() {
        new AlertDialog.Builder(this)
                .setTitle("Clear Alerts")
                .setMessage("Delete all support tickets and call alerts?")
                .setPositiveButton("Clear", (d, w) -> {
                    FirebaseDatabase.getInstance().getReference("admin_notifications").removeValue();
                    Toast.makeText(this, "History Cleared", Toast.LENGTH_SHORT).show();
                }).setNegativeButton("Cancel", null).show();
    }

    // --- ADAPTER ---
    class SupportAdapter extends RecyclerView.Adapter<SupportAdapter.ViewHolder> {
        private ArrayList<SupportMsg> list;
        public SupportAdapter(ArrayList<SupportMsg> list) { this.list = list; }

        @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_support_msg, parent, false);
            return new ViewHolder(v);
        }

        @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            SupportMsg msg = list.get(position);

            holder.tvMobile.setText("Mobile: " + msg.senderMobile);
            holder.tvMessage.setText(msg.message);

            if (msg.timestamp > 0) {
                Calendar cal = Calendar.getInstance(Locale.ENGLISH); cal.setTimeInMillis(msg.timestamp);
                holder.tvDate.setText(DateFormat.format("dd MMM, hh:mm a", cal).toString());
            }

            // FETCH FULL USER DETAILS
            FirebaseDatabase.getInstance().getReference("users").child(msg.senderMobile)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                            if(snapshot.exists()) {
                                holder.tvName.setText("Name: " + snapshot.child("name").getValue(String.class));
                                holder.tvEmail.setText("Email: " + snapshot.child("email").getValue(String.class));
                                holder.tvLocation.setText("Address: " + snapshot.child("location").getValue(String.class));
                            } else {
                                holder.tvName.setText("Name: Unknown User");
                            }
                        }
                        @Override public void onCancelled(@NonNull DatabaseError error) {}
                    });

            // REPLY BUTTON
            holder.btnReply.setOnClickListener(v -> {
                rbSingle.setChecked(true);
                etTargetMobile.setText(msg.senderMobile); etTargetMobile.setVisibility(View.VISIBLE);
                etTitle.setText("Reply from Customer Care"); etMessage.requestFocus();
            });

            // CALL BUTTON
            holder.btnCall.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + msg.senderMobile));
                startActivity(intent);
            });

            // VIEW ORDERS BUTTON (Filters specific user)
            holder.btnOrders.setOnClickListener(v -> {
                Intent intent = new Intent(AdminNotificationActivity.this, AdminOrdersActivity.class);
                intent.putExtra("filterMobile", msg.senderMobile);
                startActivity(intent);
            });
        }
        @Override public int getItemCount() { return list.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvMobile, tvEmail, tvLocation, tvDate, tvMessage;
            Button btnReply, btnCall, btnOrders;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvSupportName);
                tvMobile = itemView.findViewById(R.id.tvSupportMobile);
                tvEmail = itemView.findViewById(R.id.tvSupportEmail);
                tvLocation = itemView.findViewById(R.id.tvSupportLocation);
                tvDate = itemView.findViewById(R.id.tvSupportDate);
                tvMessage = itemView.findViewById(R.id.tvSupportMessage);
                btnReply = itemView.findViewById(R.id.btnSupportReply);
                btnCall = itemView.findViewById(R.id.btnSupportCall);
                btnOrders = itemView.findViewById(R.id.btnSupportViewOrders);
            }
        }
    }

    public static class SupportMsg {
        public String key, senderMobile, message, status;
        public long timestamp;
        public SupportMsg() {}
    }
}
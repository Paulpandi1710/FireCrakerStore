package com.example.firecrackerapp;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import com.google.firebase.database.*;

public class AdminDashboardActivity extends AppCompatActivity {

    private CardView cardAddProduct, cardViewOrders, cardSendNotif, cardLogout, cardManageProducts, cardPendingAlert, cardManageBanners;
    private TextView tvAdminName, tvPendingCount;
    private View badgeSupport; // The Red Dot

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        tvAdminName = findViewById(R.id.tvAdminName);
        tvPendingCount = findViewById(R.id.tvPendingCount);
        cardAddProduct = findViewById(R.id.cardAddProduct);
        cardManageProducts = findViewById(R.id.cardManageProducts);
        cardViewOrders = findViewById(R.id.cardViewOrders);
        cardSendNotif = findViewById(R.id.cardSendNotif);
        cardLogout = findViewById(R.id.cardLogout);
        cardPendingAlert = findViewById(R.id.cardPendingAlert);
        cardManageBanners = findViewById(R.id.cardManageBanners);
        badgeSupport = findViewById(R.id.badgeSupport); // Link the red badge

        if (tvAdminName != null) tvAdminName.setText("Welcome, Admin");

        loadPendingOrderCount();
        setupCustomerCareListener();

        if (cardAddProduct != null) cardAddProduct.setOnClickListener(v -> startActivity(new Intent(AdminDashboardActivity.this, AddProductActivity.class)));
        if (cardManageProducts != null) cardManageProducts.setOnClickListener(v -> startActivity(new Intent(AdminDashboardActivity.this, AdminProductActivity.class)));
        if (cardViewOrders != null) cardViewOrders.setOnClickListener(v -> startActivity(new Intent(AdminDashboardActivity.this, AdminOrdersActivity.class)));
        if (cardPendingAlert != null) cardPendingAlert.setOnClickListener(v -> startActivity(new Intent(AdminDashboardActivity.this, AdminOrdersActivity.class)));
        if (cardManageBanners != null) cardManageBanners.setOnClickListener(v -> startActivity(new Intent(AdminDashboardActivity.this, AdminBannerActivity.class)));

        if (cardSendNotif != null) {
            cardSendNotif.setOnClickListener(v -> {
                badgeSupport.setVisibility(View.GONE); // Hide badge when clicked
                startActivity(new Intent(AdminDashboardActivity.this, AdminNotificationActivity.class));
            });
        }

        if (cardLogout != null) {
            cardLogout.setOnClickListener(v -> {
                SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
                prefs.edit().clear().apply();
                startActivity(new Intent(AdminDashboardActivity.this, LoginActivity.class));
                finish();
            });
        }
    }

    private void loadPendingOrderCount() {
        FirebaseDatabase.getInstance().getReference("orders").addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                int pendingCount = 0;
                for (DataSnapshot userSnap : snapshot.getChildren()) {
                    for (DataSnapshot orderSnap : userSnap.getChildren()) {
                        if ("Placed".equals(orderSnap.child("status").getValue(String.class))) pendingCount++;
                    }
                }
                if (tvPendingCount != null) tvPendingCount.setText(pendingCount + " New Orders");
            }
            @Override public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    private void setupCustomerCareListener() {
        DatabaseReference adminNotifRef = FirebaseDatabase.getInstance().getReference("admin_notifications");

        // 1. Check for Unread Messages to show the Red Badge
        adminNotifRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                boolean hasUnread = false;
                for(DataSnapshot snap : snapshot.getChildren()){
                    String status = snap.child("status").getValue(String.class);
                    if("unread".equals(status) || "call_attempt".equals(status)) {
                        hasUnread = true;
                        break;
                    }
                }
                if(hasUnread && badgeSupport != null) {
                    badgeSupport.setVisibility(View.VISIBLE);
                } else if (badgeSupport != null) {
                    badgeSupport.setVisibility(View.GONE);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        // 2. Trigger System Notification Buzz for New Messages
        adminNotifRef.limitToLast(1).addChildEventListener(new ChildEventListener() {
            @Override public void onChildAdded(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
                Long timestamp = snapshot.child("timestamp").getValue(Long.class);
                String message = snapshot.child("message").getValue(String.class);
                String senderMobile = snapshot.child("senderMobile").getValue(String.class);
                if (timestamp != null && System.currentTimeMillis() - timestamp < 30000) {
                    showAdminAlertNotification(senderMobile, message);
                }
            }
            @Override public void onChildChanged(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {}
            @Override public void onChildRemoved(@NonNull DataSnapshot snapshot) {}
            @Override public void onChildMoved(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {}
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void showAdminAlertNotification(String senderMobile, String message) {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel("admin_alerts", "Customer Care", NotificationManager.IMPORTANCE_HIGH);
            manager.createNotificationChannel(channel);
        }
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "admin_alerts")
                .setSmallIcon(android.R.drawable.ic_dialog_email)
                .setContentTitle("Alert: " + senderMobile)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH).setAutoCancel(true);
        manager.notify((int) System.currentTimeMillis(), builder.build());
    }
}
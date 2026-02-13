package com.example.firecrackerapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class AdminDashboardActivity extends AppCompatActivity {

    // Added cardManageBanners to the list
    private CardView cardAddProduct, cardViewOrders, cardSendNotif, cardLogout, cardManageProducts, cardPendingAlert, cardManageBanners;
    private TextView tvAdminName, tvPendingCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        // Link Views
        tvAdminName = findViewById(R.id.tvAdminName);
        tvPendingCount = findViewById(R.id.tvPendingCount);

        cardAddProduct = findViewById(R.id.cardAddProduct);
        cardManageProducts = findViewById(R.id.cardManageProducts);
        cardViewOrders = findViewById(R.id.cardViewOrders);
        cardSendNotif = findViewById(R.id.cardSendNotif);
        cardLogout = findViewById(R.id.cardLogout);
        cardPendingAlert = findViewById(R.id.cardPendingAlert);

        // --- NEW: Link the Banner Card ---
        // Make sure you have a CardView with android:id="@+id/cardManageBanners" in your XML!
        cardManageBanners = findViewById(R.id.cardManageBanners);

        // Set Default Name
        if (tvAdminName != null) {
            tvAdminName.setText("Welcome, Admin");
        }

        // Load Pending Order Stats
        loadPendingOrderCount();

        // 1. Add Product
        if (cardAddProduct != null) {
            cardAddProduct.setOnClickListener(v ->
                    startActivity(new Intent(AdminDashboardActivity.this, AddProductActivity.class))
            );
        }

        // 2. Manage Products
        if (cardManageProducts != null) {
            cardManageProducts.setOnClickListener(v ->
                    startActivity(new Intent(AdminDashboardActivity.this, AdminProductActivity.class))
            );
        }

        // 3. Manage Orders
        if (cardViewOrders != null) {
            cardViewOrders.setOnClickListener(v ->
                    startActivity(new Intent(AdminDashboardActivity.this, AdminOrdersActivity.class))
            );
        }

        // 4. Pending Alert Card Click -> Also goes to Orders
        if (cardPendingAlert != null) {
            cardPendingAlert.setOnClickListener(v ->
                    startActivity(new Intent(AdminDashboardActivity.this, AdminOrdersActivity.class))
            );
        }

        // 5. Send Notification
        if (cardSendNotif != null) {
            cardSendNotif.setOnClickListener(v ->
                    startActivity(new Intent(AdminDashboardActivity.this, AdminNotificationActivity.class))
            );
        }

        // --- 6. NEW: Manage Banners Click Listener ---
        if (cardManageBanners != null) {
            cardManageBanners.setOnClickListener(v ->
                    startActivity(new Intent(AdminDashboardActivity.this, AdminBannerActivity.class))
            );
        } else {
            // Optional: Log if the button is missing in XML so you know to add it
            // System.out.println("Warning: cardManageBanners ID not found in XML");
        }

        // 7. Logout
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
        if (tvPendingCount == null) return;

        DatabaseReference ordersRef = FirebaseDatabase.getInstance().getReference("orders");
        ordersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int pendingCount = 0;
                // Loop through all users
                for (DataSnapshot userSnap : snapshot.getChildren()) {
                    // Loop through all orders for that user
                    for (DataSnapshot orderSnap : userSnap.getChildren()) {
                        String status = orderSnap.child("status").getValue(String.class);

                        // Only count orders that are "Placed" (Pending)
                        if ("Placed".equals(status)) {
                            pendingCount++;
                        }
                    }
                }
                tvPendingCount.setText(pendingCount + " New Orders");
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }
}
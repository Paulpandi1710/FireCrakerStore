package com.example.firecrackerapp;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class AdminOrdersActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AdminOrderAdapter adapter;
    private ArrayList<Order> orderList;
    private ProgressBar progressBar;
    private TextView tvNoOrders;

    // NEW CLEAR BUTTON
    private Button btnClearOrders;
    private String filterMobile = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_orders);

        recyclerView = findViewById(R.id.recyclerOrders);
        progressBar = findViewById(R.id.progressBar);
        tvNoOrders = findViewById(R.id.tvNoOrders);

        // Find clear button (Make sure to add it to activity_admin_orders.xml)
        btnClearOrders = findViewById(R.id.btnClearOrders);

        // Check if we came from Support Desk to filter a specific user
        Intent intent = getIntent();
        if(intent != null && intent.hasExtra("filterMobile")) {
            filterMobile = intent.getStringExtra("filterMobile");
            Toast.makeText(this, "Showing orders for " + filterMobile, Toast.LENGTH_SHORT).show();
        }

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        orderList = new ArrayList<>();
        adapter = new AdminOrderAdapter(this, orderList);
        recyclerView.setAdapter(adapter);

        loadOrders();

        if(btnClearOrders != null) {
            btnClearOrders.setOnClickListener(v -> showClearConfirmation());
        }
    }

    private void loadOrders() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoOrders.setVisibility(View.GONE);

        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("orders");

        ref.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                orderList.clear();

                for (DataSnapshot userSnap : snapshot.getChildren()) {
                    String userKey = userSnap.getKey();

                    // IF FILTER IS ACTIVE, SKIP OTHER USERS
                    if(filterMobile != null && !filterMobile.equals(userKey)) {
                        continue;
                    }

                    for (DataSnapshot orderSnap : userSnap.getChildren()) {
                        Order order = orderSnap.getValue(Order.class);
                        if (order != null) {
                            orderList.add(order);
                        }
                    }
                }

                Collections.sort(orderList, (o1, o2) -> Long.compare(o2.getOrderDate(), o1.getOrderDate()));

                adapter.notifyDataSetChanged();
                progressBar.setVisibility(View.GONE);

                if (orderList.isEmpty()) tvNoOrders.setVisibility(View.VISIBLE);
                else tvNoOrders.setVisibility(View.GONE);
            }

            @Override public void onCancelled(@NonNull DatabaseError error) { progressBar.setVisibility(View.GONE); }
        });
    }

    private void showClearConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Clear History")
                .setMessage("Do you want to delete ALL DELIVERED orders from history?")
                .setPositiveButton("Yes, Clear", (dialog, which) -> clearDeliveredOrders())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void clearDeliveredOrders() {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("orders");
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot userSnap : snapshot.getChildren()) {
                    for (DataSnapshot orderSnap : userSnap.getChildren()) {
                        String status = orderSnap.child("status").getValue(String.class);
                        if ("Delivered".equals(status)) {
                            // Delete from Database
                            orderSnap.getRef().removeValue();
                        }
                    }
                }
                Toast.makeText(AdminOrdersActivity.this, "Cleared Delivered Orders", Toast.LENGTH_SHORT).show();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
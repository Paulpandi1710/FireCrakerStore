package com.example.firecrackerapp;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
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
import java.util.Collections;

public class MyOrdersActivity extends AppCompatActivity {

    private RecyclerView recyclerOrders;
    private LinearLayout layoutNoOrders;
    private Button btnClearMyOrders;
    private OrderAdapter adapter;
    private ArrayList<Order> orderList;
    private DatabaseReference databaseOrders;
    private String userMobile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_orders);

        recyclerOrders = findViewById(R.id.recyclerOrders);
        layoutNoOrders = findViewById(R.id.layoutNoOrders);
        btnClearMyOrders = findViewById(R.id.btnClearMyOrders);

        orderList = new ArrayList<>();
        adapter = new OrderAdapter(this, orderList);
        recyclerOrders.setLayoutManager(new LinearLayoutManager(this));
        recyclerOrders.setAdapter(adapter);

        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        userMobile = prefs.getString("mobile", "");

        if (userMobile.isEmpty()) {
            Toast.makeText(this, "Please Login", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        databaseOrders = FirebaseDatabase.getInstance().getReference("orders").child(userMobile);
        loadOrders();

        btnClearMyOrders.setOnClickListener(v -> clearMyHistory());
    }

    private void loadOrders() {
        databaseOrders.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                orderList.clear();
                if (snapshot.exists()) {
                    for (DataSnapshot data : snapshot.getChildren()) {
                        Order order = data.getValue(Order.class);
                        if (order != null) orderList.add(order);
                    }
                    Collections.reverse(orderList);

                    recyclerOrders.setVisibility(View.VISIBLE);
                    layoutNoOrders.setVisibility(View.GONE);
                    adapter.notifyDataSetChanged();
                } else {
                    recyclerOrders.setVisibility(View.GONE);
                    layoutNoOrders.setVisibility(View.VISIBLE);
                }
            }

            @Override public void onCancelled(@NonNull DatabaseError error) { Toast.makeText(MyOrdersActivity.this, "Failed to load orders", Toast.LENGTH_SHORT).show(); }
        });
    }

    private void clearMyHistory() {
        new AlertDialog.Builder(this)
                .setTitle("Clear History")
                .setMessage("Do you want to clear your Delivered and Cancelled orders?")
                .setPositiveButton("Clear", (dialog, which) -> {
                    databaseOrders.addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                            for (DataSnapshot data : snapshot.getChildren()) {
                                String status = data.child("status").getValue(String.class);
                                if ("Delivered".equals(status) || "Cancelled".equals(status)) {
                                    data.getRef().removeValue();
                                }
                            }
                            Toast.makeText(MyOrdersActivity.this, "History Cleared", Toast.LENGTH_SHORT).show();
                        }
                        @Override public void onCancelled(@NonNull DatabaseError error) {}
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
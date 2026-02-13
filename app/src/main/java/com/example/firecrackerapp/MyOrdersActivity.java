package com.example.firecrackerapp;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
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
    private OrderAdapter adapter;
    private ArrayList<Order> orderList;
    private DatabaseReference databaseOrders;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_orders); // Ensure this matches your XML name

        // 1. Link Views
        recyclerOrders = findViewById(R.id.recyclerOrders);
        layoutNoOrders = findViewById(R.id.layoutNoOrders);

        // 2. Setup Recycler
        orderList = new ArrayList<>();
        adapter = new OrderAdapter(this, orderList);
        recyclerOrders.setLayoutManager(new LinearLayoutManager(this));
        recyclerOrders.setAdapter(adapter);

        // 3. Get User Mobile
        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        String userMobile = prefs.getString("mobile", "");

        if (userMobile.isEmpty()) {
            Toast.makeText(this, "Please Login", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // 4. Load Orders
        databaseOrders = FirebaseDatabase.getInstance().getReference("orders").child(userMobile);
        loadOrders();
    }

    private void loadOrders() {
        databaseOrders.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                orderList.clear();
                if (snapshot.exists()) {
                    for (DataSnapshot data : snapshot.getChildren()) {
                        Order order = data.getValue(Order.class);
                        if (order != null) {
                            orderList.add(order);
                        }
                    }
                    // Show newest orders first
                    Collections.reverse(orderList);

                    recyclerOrders.setVisibility(View.VISIBLE);
                    layoutNoOrders.setVisibility(View.GONE);
                    adapter.notifyDataSetChanged();
                } else {
                    recyclerOrders.setVisibility(View.GONE);
                    layoutNoOrders.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MyOrdersActivity.this, "Failed to load orders", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
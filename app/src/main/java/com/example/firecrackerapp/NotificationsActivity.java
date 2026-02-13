package com.example.firecrackerapp;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;

public class NotificationsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private LinearLayout layoutNoNotif; // New
    private TextView btnClearAll;       // New
    private ArrayList<NotificationModel> list;
    private NotifAdapter adapter;
    private String userMobile;          // Stored globally now

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        // Bind Views
        recyclerView = findViewById(R.id.recyclerNotifications);
        layoutNoNotif = findViewById(R.id.layoutNoNotif);
        btnClearAll = findViewById(R.id.btnClearAll);
        ImageView btnBack = findViewById(R.id.btnBack);

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        list = new ArrayList<>();
        adapter = new NotifAdapter(list);
        recyclerView.setAdapter(adapter);

        // Get User Mobile
        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        userMobile = prefs.getString("mobile", "");

        if (!userMobile.isEmpty()) {
            loadData(userMobile);
        }

        // --- NEW: CLEAR ALL BUTTON LOGIC ---
        btnClearAll.setOnClickListener(v -> {
            if (!userMobile.isEmpty() && !list.isEmpty()) {
                // Delete from Firebase
                DatabaseReference ref = FirebaseDatabase.getInstance().getReference("notifications").child(userMobile);
                ref.removeValue().addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "All notifications cleared", Toast.LENGTH_SHORT).show();
                    list.clear();
                    adapter.notifyDataSetChanged();
                    updateUI(); // Show empty state
                });
            } else {
                Toast.makeText(this, "Nothing to clear", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadData(String mobile) {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("notifications").child(mobile);
        ref.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                list.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    try {
                        NotificationModel model = data.getValue(NotificationModel.class);
                        if (model != null) list.add(model);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                Collections.reverse(list);
                adapter.notifyDataSetChanged();
                updateUI(); // Check if list is empty
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    // --- NEW: HANDLE EMPTY STATE ---
    private void updateUI() {
        if (list.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            layoutNoNotif.setVisibility(View.VISIBLE);
            btnClearAll.setAlpha(0.5f); // Dim the clear button
            btnClearAll.setEnabled(false);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            layoutNoNotif.setVisibility(View.GONE);
            btnClearAll.setAlpha(1.0f); // Brighten the clear button
            btnClearAll.setEnabled(true);
        }
    }

    // INTERNAL ADAPTER CLASS
    class NotifAdapter extends RecyclerView.Adapter<NotifAdapter.Holder> {
        ArrayList<NotificationModel> data;
        public NotifAdapter(ArrayList<NotificationModel> data) { this.data = data; }

        @NonNull @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification_row, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            NotificationModel m = data.get(position);
            holder.t1.setText(m.getTitle() != null ? m.getTitle() : "Notification");
            holder.t2.setText(m.getMessage() != null ? m.getMessage() : "");

            try {
                SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
                holder.t3.setText(sdf.format(new Date(m.getTimestamp())));
            } catch (Exception e) {
                holder.t3.setText("Recent");
            }
        }

        @Override public int getItemCount() { return data.size(); }

        class Holder extends RecyclerView.ViewHolder {
            TextView t1, t2, t3;
            public Holder(@NonNull View v) {
                super(v);
                t1 = v.findViewById(R.id.tvNotifTitle);
                t2 = v.findViewById(R.id.tvNotifMessage);
                t3 = v.findViewById(R.id.tvNotifDate);
            }
        }
    }
}
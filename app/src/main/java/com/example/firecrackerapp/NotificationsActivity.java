package com.example.firecrackerapp;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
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
    private ArrayList<NotificationModel> list;
    private NotifAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        recyclerView = findViewById(R.id.recyclerNotifications);
        ImageView btnBack = findViewById(R.id.btnBack);

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        if (recyclerView == null) {
            Toast.makeText(this, "Error: Layout Mismatch", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        list = new ArrayList<>();
        adapter = new NotifAdapter(list);
        recyclerView.setAdapter(adapter);

        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        String mobile = prefs.getString("mobile", "");

        if (!mobile.isEmpty()) {
            loadData(mobile);
        }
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
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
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
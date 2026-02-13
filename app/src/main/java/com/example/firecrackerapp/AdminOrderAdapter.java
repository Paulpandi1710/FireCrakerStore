package com.example.firecrackerapp;

import android.content.Context;
import android.graphics.Color;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class AdminOrderAdapter extends RecyclerView.Adapter<AdminOrderAdapter.ViewHolder> {

    private Context context;
    private ArrayList<Order> orderList;

    public AdminOrderAdapter(Context context, ArrayList<Order> orderList) {
        this.context = context;
        this.orderList = orderList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_admin_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        try {
            Order order = orderList.get(position);

            // 1. Order ID
            holder.tvOrderId.setText("ID: " + (order.getOrderId() != null ? order.getOrderId() : "N/A"));

            // 2. Date & Time Formatting
            if (order.getOrderDate() > 0) {
                Calendar cal = Calendar.getInstance(Locale.ENGLISH);
                cal.setTimeInMillis(order.getOrderDate());
                String date = DateFormat.format("dd MMM, hh:mm a", cal).toString();
                holder.tvDate.setText(date);
            } else {
                holder.tvDate.setText("Date Unknown");
            }

            // 3. Status & Amount
            holder.tvStatus.setText(order.getStatus() != null ? order.getStatus() : "Pending");
            holder.tvAmount.setText("₹" + order.getTotalAmount());

            // 4. User Details
            String name = order.getUserName() != null ? order.getUserName() : "Guest";
            String mobile = order.getUserMobile() != null ? order.getUserMobile() : "N/A";
            holder.tvUserDetails.setText(name + " | " + mobile);

            holder.tvAddress.setText(order.getAddress() != null ? order.getAddress() : "No Address");

            // 5. Product List Generation
            StringBuilder productBuilder = new StringBuilder();
            if (order.getItems() != null && !order.getItems().isEmpty()) {
                for (Product p : order.getItems()) {
                    productBuilder.append("- ").append(p.getName())
                            .append(" (x").append(p.getQuantity()).append(")\n");
                }
                holder.tvProductList.setText(productBuilder.toString().trim());
            } else {
                holder.tvProductList.setText("No items found.");
            }

            // 6. Payment Method & UPI Logic
            String method = order.getPaymentMethod();
            if ("UPI".equals(method)) {
                String txnId = order.getTransactionId() != null ? order.getTransactionId() : "N/A";
                holder.tvPayment.setText("UPI Ref: " + txnId);
                holder.tvPayment.setTextColor(Color.parseColor("#388E3C")); // Green
            } else {
                holder.tvPayment.setText("Cash on Delivery");
                holder.tvPayment.setTextColor(Color.parseColor("#F57C00")); // Orange
            }

            // 7. Status Styling & Button Logic
            if ("Delivered".equals(order.getStatus())) {
                holder.btnDeliver.setVisibility(View.GONE);
                holder.tvStatus.setBackgroundColor(Color.parseColor("#E8F5E9")); // Light Green Bg
                holder.tvStatus.setTextColor(Color.parseColor("#2E7D32")); // Dark Green Text
            } else {
                holder.btnDeliver.setVisibility(View.VISIBLE);
                holder.tvStatus.setBackgroundColor(Color.parseColor("#FFF3E0")); // Light Orange Bg
                holder.tvStatus.setTextColor(Color.parseColor("#EF6C00")); // Dark Orange Text

                holder.btnDeliver.setOnClickListener(v -> {
                    if (order.getUserMobile() != null && order.getOrderId() != null) {
                        markOrderDelivered(order);
                    } else {
                        Toast.makeText(context, "Error: Missing Order Data", Toast.LENGTH_SHORT).show();
                    }
                });
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // --- LOGIC TO UPDATE ORDER STATUS ---
    private void markOrderDelivered(Order order) {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("orders")
                .child(order.getUserMobile())
                .child(order.getOrderId());

        ref.child("status").setValue("Delivered").addOnSuccessListener(aVoid -> {
            Toast.makeText(context, "Order Delivered!", Toast.LENGTH_SHORT).show();

            // Trigger the notification immediately after status updates
            sendNotificationToUser(order.getUserMobile(), "Order Delivered! 📦",
                    "Your order #" + order.getOrderId() + " has been delivered.");
        }).addOnFailureListener(e -> {
            Toast.makeText(context, "Failed to update order status.", Toast.LENGTH_SHORT).show();
        });
    }

    // --- IMPROVED NOTIFICATION METHOD WITH SUCCESS CHECKER ---
    private void sendNotificationToUser(String mobile, String title, String message) {
        DatabaseReference notifRef = FirebaseDatabase.getInstance().getReference("notifications").child(mobile);
        String notifId = String.valueOf(System.currentTimeMillis());

        NotificationModel notif = new NotificationModel(title, message, System.currentTimeMillis(), "System");

        // Added Success and Failure Listeners to guarantee it is working
        notifRef.child(notifId).setValue(notif)
                .addOnSuccessListener(aVoid -> {
                    // This proves the notification was saved to Firebase!
                    Toast.makeText(context, "Notification sent to user!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    // If something goes wrong, it will tell you here
                    Toast.makeText(context, "Failed to send notification: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    @Override
    public int getItemCount() {
        return orderList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderId, tvDate, tvStatus, tvUserDetails, tvAddress, tvProductList, tvPayment, tvAmount;
        Button btnDeliver;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvDate = itemView.findViewById(R.id.tvOrderDate);
            tvStatus = itemView.findViewById(R.id.tvOrderStatus);
            tvUserDetails = itemView.findViewById(R.id.tvUserDetails);
            tvAddress = itemView.findViewById(R.id.tvUserAddress);
            tvProductList = itemView.findViewById(R.id.tvProductList);
            tvPayment = itemView.findViewById(R.id.tvPaymentDetails);
            tvAmount = itemView.findViewById(R.id.tvOrderAmount);
            btnDeliver = itemView.findViewById(R.id.btnMarkDelivered);
        }
    }
}
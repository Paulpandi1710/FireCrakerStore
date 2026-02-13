package com.example.firecrackerapp;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class CartActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private CartAdapter adapter;
    private ArrayList<Product> cartList = new ArrayList<>();

    private TextView tvTotal;
    private Button btnCheckout;
    private DatabaseReference databaseCart, databaseOrders, databaseUser;
    private String userMobile, userAddress = "Address not found", userName = "User";
    private double currentTotal = 0;

    private static final int UPI_PAYMENT_REQUEST = 123;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        recyclerView = findViewById(R.id.recyclerCart);
        tvTotal = findViewById(R.id.tvCartTotal);
        btnCheckout = findViewById(R.id.btnCheckout);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CartAdapter(this, cartList);
        recyclerView.setAdapter(adapter);

        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        userMobile = prefs.getString("mobile", "");

        if (userMobile.isEmpty()) { finish(); return; }

        databaseCart = FirebaseDatabase.getInstance().getReference("cart").child(userMobile);
        databaseOrders = FirebaseDatabase.getInstance().getReference("orders").child(userMobile);
        databaseUser = FirebaseDatabase.getInstance().getReference("users").child(userMobile);

        loadUserInfo();
        loadCartFromFirebase();

        btnCheckout.setOnClickListener(v -> {
            if (cartList.isEmpty()) {
                Toast.makeText(CartActivity.this, "Cart is Empty!", Toast.LENGTH_SHORT).show();
            } else {
                showPaymentBottomSheet();
            }
        });
    }

    private void loadUserInfo() {
        databaseUser.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    User user = snapshot.getValue(User.class);
                    if (user != null) {
                        userAddress = user.getAddress();
                        userName = user.getName();
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void showPaymentBottomSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(CartActivity.this);
        View view = LayoutInflater.from(CartActivity.this).inflate(R.layout.layout_payment_sheet, null);
        bottomSheetDialog.setContentView(view);

        TextView tvSheetTotal = view.findViewById(R.id.tvSheetTotal);
        TextView tvSheetAddress = view.findViewById(R.id.tvSheetAddress);
        LinearLayout btnPayUPI = view.findViewById(R.id.btnPayUPI);
        Button btnPayCOD = view.findViewById(R.id.btnPayCOD);

        tvSheetTotal.setText("Total to Pay: ₹" + currentTotal);
        tvSheetAddress.setText(userAddress);

        btnPayCOD.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            placeOrder("COD", "Pending", "NA");
        });

        btnPayUPI.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            initiateUpiPayment(String.valueOf(currentTotal));
        });

        bottomSheetDialog.show();
    }

    private void initiateUpiPayment(String amount) {
        String upiId = "k95946142@okicici";
        String name = "Firecracker Shop";
        String note = "Order Payment";

        Uri uri = Uri.parse("upi://pay").buildUpon()
                .appendQueryParameter("pa", upiId)
                .appendQueryParameter("pn", name)
                .appendQueryParameter("tn", note)
                .appendQueryParameter("am", amount)
                .appendQueryParameter("cu", "INR")
                .build();

        Intent upiPayIntent = new Intent(Intent.ACTION_VIEW);
        upiPayIntent.setData(uri);

        Intent chooser = Intent.createChooser(upiPayIntent, "Pay with");
        if (null != chooser.resolveActivity(getPackageManager())) {
            startActivityForResult(chooser, UPI_PAYMENT_REQUEST);
        } else {
            Toast.makeText(this, "No UPI App found", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == UPI_PAYMENT_REQUEST) {
            if (data != null && data.getStringExtra("response") != null) {
                String response = data.getStringExtra("response");
                String transactionId = extractTransactionId(response);

                if (response.toLowerCase().contains("success")) {
                    placeOrder("UPI", "Paid", transactionId);
                } else {
                    Toast.makeText(this, "Payment Failed", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Payment Cancelled", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private String extractTransactionId(String response) {
        String txnId = "UPI_REF_UNKNOWN";
        try {
            String[] parts = response.split("&");
            for (String part : parts) {
                if (part.toLowerCase().startsWith("txnid=")) {
                    txnId = part.substring(6);
                    break;
                }
            }
        } catch (Exception e) {
            txnId = "PARSE_ERROR_" + System.currentTimeMillis();
        }
        return txnId;
    }

    private void placeOrder(String method, String payStatus, String txnId) {
        String orderId = String.valueOf(System.currentTimeMillis());

        Order order = new Order(
                orderId, userMobile, userName, userMobile, userAddress,
                method, payStatus, txnId,
                currentTotal, System.currentTimeMillis(),
                "Placed", cartList
        );

        databaseOrders.child(orderId).setValue(order).addOnSuccessListener(unused -> {
            databaseCart.removeValue();

            saveNotificationToFirebase(orderId, currentTotal, method); // Pass Method

            // FIX: Pass the Payment Method here
            showOrderNotification(orderId, currentTotal, method);

            Toast.makeText(CartActivity.this, "Order Placed Successfully!", Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void saveNotificationToFirebase(String orderId, double amount, String method) {
        DatabaseReference notifRef = FirebaseDatabase.getInstance().getReference("notifications").child(userMobile);

        String notifId = String.valueOf(System.currentTimeMillis());
        String title = "Order Confirmed! \uD83D\uDE80";
        String message = "Your order #" + orderId + " for ₹" + amount + " has been placed.";

        NotificationModel notif = new NotificationModel(title, message, System.currentTimeMillis(), "Order");
        notifRef.child(notifId).setValue(notif);
    }

    // --- UPDATED NOTIFICATION LOGIC ---
    private void showOrderNotification(String orderId, double amount, String paymentMethod) {
        String channelId = "order_channel";
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Order Updates", NotificationManager.IMPORTANCE_HIGH);
            notificationManager.createNotificationChannel(channel);
        }

        // CONDITIONAL TEXT: Check if it is COD or UPI
        String paymentStatusText = "";
        if (paymentMethod.equals("COD")) {
            paymentStatusText = "Payment: Pay on Delivery";
        } else {
            paymentStatusText = "Payment: Paid Successfully (Online)";
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Order Confirmed! \uD83D\uDE80")
                .setContentText("Order #" + orderId + " has been placed.")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("Order #" + orderId + " confirmed.\nTotal: ₹" + amount + "\n" + paymentStatusText + "\n\nYour items will be packed shortly!"))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        notificationManager.notify(1, builder.build());
    }

    private void loadCartFromFirebase() {
        databaseCart.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                cartList.clear();
                currentTotal = 0;
                for (DataSnapshot data : snapshot.getChildren()) {
                    Product product = data.getValue(Product.class);
                    if (product != null) {
                        cartList.add(product);
                        currentTotal += (product.getPrice() * product.getQuantity());
                    }
                }
                adapter.notifyDataSetChanged();
                tvTotal.setText("Total: ₹" + currentTotal);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}
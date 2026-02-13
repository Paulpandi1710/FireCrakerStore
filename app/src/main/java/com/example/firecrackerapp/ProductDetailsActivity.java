package com.example.firecrackerapp;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class ProductDetailsActivity extends AppCompatActivity {

    private ViewPager2 viewPagerImages;
    private TextView tvImageCountBadge;
    private TextView tvName, tvPrice, tvOriginalPrice, tvOfferBadge, tvDesc, tvQty;
    private Button btnAddToCart, btnOrderNow;
    private ImageView btnPlus, btnMinus;

    private String productId = "";
    private Product currentProduct;
    private int quantity = 1;

    private String userMobile = "";
    private String userAddress = "Address Not Found";
    private String userName = "User";

    private static final int UPI_PAYMENT_REQUEST = 999;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_details);

        // Link Views
        viewPagerImages = findViewById(R.id.viewPagerImages);
        tvImageCountBadge = findViewById(R.id.tvImageCountBadge);
        tvName = findViewById(R.id.tvDetailName);
        tvPrice = findViewById(R.id.tvDetailPrice);
        tvOriginalPrice = findViewById(R.id.tvOriginalPrice);
        tvOfferBadge = findViewById(R.id.tvOfferBadge);
        tvDesc = findViewById(R.id.tvDetailDesc);
        btnAddToCart = findViewById(R.id.btnDetailAddToCart);
        btnOrderNow = findViewById(R.id.btnDetailOrderNow);
        tvQty = findViewById(R.id.tvQty);
        btnPlus = findViewById(R.id.btnPlus);
        btnMinus = findViewById(R.id.btnMinus);

        productId = getIntent().getStringExtra("productId");

        SharedPreferences prefs = getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        userMobile = prefs.getString("mobile", "");

        if (productId != null && !productId.isEmpty()) {
            loadProductData(productId);
            fetchUserDetails();
        } else {
            finish();
        }

        // Quantity Logic
        btnPlus.setOnClickListener(v -> {
            quantity++;
            tvQty.setText(String.valueOf(quantity));
        });

        btnMinus.setOnClickListener(v -> {
            if(quantity > 1) quantity--;
            tvQty.setText(String.valueOf(quantity));
        });

        btnAddToCart.setOnClickListener(v -> addToCart());
        btnOrderNow.setOnClickListener(v -> showDirectPaymentSheet());
    }

    private void loadProductData(String id) {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("products").child(id);
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    currentProduct = snapshot.getValue(Product.class);
                    if (currentProduct != null) {
                        currentProduct.setId(snapshot.getKey());

                        tvName.setText(currentProduct.getName());
                        tvDesc.setText(currentProduct.getDescription());
                        tvPrice.setText("₹" + currentProduct.getPrice());

                        // Offer Logic
                        if (currentProduct.getOfferPercentage() > 0) {
                            tvOriginalPrice.setText("₹" + currentProduct.getOriginalPrice());
                            tvOriginalPrice.setPaintFlags(tvOriginalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                            tvOriginalPrice.setVisibility(View.VISIBLE);
                            tvOfferBadge.setText(currentProduct.getOfferPercentage() + "% OFF");
                            tvOfferBadge.setVisibility(View.VISIBLE);
                        } else {
                            tvOriginalPrice.setVisibility(View.GONE);
                            tvOfferBadge.setVisibility(View.GONE);
                        }

                        // Image Logic
                        ArrayList<String> images = currentProduct.getImages();
                        if (images == null || images.isEmpty()) {
                            images = new ArrayList<>();
                            if (currentProduct.getImageUrl() != null) {
                                images.add(currentProduct.getImageUrl());
                            }
                        }

                        // Set Adapter
                        ImageSliderAdapter adapter = new ImageSliderAdapter(ProductDetailsActivity.this, images);
                        viewPagerImages.setAdapter(adapter);

                        if (images.size() > 1) {
                            tvImageCountBadge.setVisibility(View.VISIBLE);
                            tvImageCountBadge.setText("1/" + images.size());
                            ArrayList<String> finalImages = images;
                            viewPagerImages.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                                @Override
                                public void onPageSelected(int position) {
                                    tvImageCountBadge.setText((position + 1) + "/" + finalImages.size());
                                }
                            });
                        }
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    // --- ADAPTER FOR IMAGES (Handles Base64) ---
    class ImageSliderAdapter extends RecyclerView.Adapter<ImageSliderAdapter.SliderViewHolder> {
        private Context context;
        private ArrayList<String> imageUrls;

        public ImageSliderAdapter(Context context, ArrayList<String> imageUrls) {
            this.context = context;
            this.imageUrls = imageUrls;
        }

        @NonNull
        @Override
        public SliderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ImageView imageView = new ImageView(context);
            imageView.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            return new SliderViewHolder(imageView);
        }

        @Override
        public void onBindViewHolder(@NonNull SliderViewHolder holder, int position) {
            String imgPath = imageUrls.get(position);
            ImageView imgView = (ImageView) holder.itemView;

            try {
                if (imgPath.startsWith("http")) {
                    Glide.with(context).load(imgPath).into(imgView);
                } else {
                    byte[] decodedString = Base64.decode(imgPath, Base64.DEFAULT);
                    Glide.with(context)
                            .asBitmap()
                            .load(decodedString)
                            .placeholder(android.R.drawable.ic_menu_camera)
                            .into(imgView);
                }
            } catch (Exception e) {
                Glide.with(context).load(android.R.drawable.ic_menu_report_image).into(imgView);
            }
        }

        @Override
        public int getItemCount() { return imageUrls.size(); }

        class SliderViewHolder extends RecyclerView.ViewHolder {
            public SliderViewHolder(@NonNull View itemView) { super(itemView); }
        }
    }

    // --- USER DATA & CART LOGIC ---
    private void fetchUserDetails() {
        if(userMobile.isEmpty()) return;
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(userMobile);
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    userAddress = user.getAddress();
                    userName = user.getName();
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void addToCart() {
        if (currentProduct == null) return;
        if (userMobile.isEmpty()) {
            Toast.makeText(this, "Please Login First", Toast.LENGTH_SHORT).show();
            return;
        }
        currentProduct.setQuantity(quantity);
        FirebaseDatabase.getInstance().getReference("cart")
                .child(userMobile).child(currentProduct.getId()).setValue(currentProduct)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Added to Cart!", Toast.LENGTH_SHORT).show());
    }

    private void showDirectPaymentSheet() {
        if (currentProduct == null || userMobile.isEmpty()) {
            Toast.makeText(this, "Please Login First", Toast.LENGTH_SHORT).show();
            return;
        }

        // --- NEW: CHECK STOCK BEFORE SHOWING PAYMENT SHEET ---
        if (currentProduct.getStockCount() < quantity) {
            // If stock is 0 or less than requested quantity
            Toast.makeText(this, "Out of Stock! Only " + currentProduct.getStockCount() + " left.", Toast.LENGTH_LONG).show();
            return;
        }
        // -----------------------------------------------------

        double totalAmount = currentProduct.getPrice() * quantity;
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.layout_payment_sheet, null);
        bottomSheetDialog.setContentView(view);

        TextView tvSheetTotal = view.findViewById(R.id.tvSheetTotal);
        TextView tvSheetAddress = view.findViewById(R.id.tvSheetAddress);
        LinearLayout btnPayUPI = view.findViewById(R.id.btnPayUPI);
        Button btnPayCOD = view.findViewById(R.id.btnPayCOD);

        tvSheetTotal.setText("Total to Pay: ₹" + totalAmount);
        tvSheetAddress.setText(userAddress);

        btnPayCOD.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            placeDirectOrder("COD", "Pending", "NA", totalAmount);
        });

        btnPayUPI.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            initiateUpiPayment(String.valueOf(totalAmount));
        });
        bottomSheetDialog.show();
    }

    private void initiateUpiPayment(String amount) {
        String upiId = "k95946142@okicici";
        String name = "Firecracker Shop";
        String note = "Direct Order";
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
                    double totalAmount = currentProduct.getPrice() * quantity;
                    placeDirectOrder("UPI", "Paid", transactionId, totalAmount);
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

    // --- UPDATED: PLACE ORDER & REDUCE STOCK ---
    private void placeDirectOrder(String method, String payStatus, String txnId, double amount) {
        DatabaseReference orderRef = FirebaseDatabase.getInstance().getReference("orders").child(userMobile);
        String orderId = String.valueOf(System.currentTimeMillis());

        ArrayList<Product> singleItemList = new ArrayList<>();
        currentProduct.setQuantity(quantity);
        singleItemList.add(currentProduct);

        Order order = new Order(
                orderId, userMobile, userName, userMobile, userAddress,
                method, payStatus, txnId,
                amount, System.currentTimeMillis(),
                "Placed", singleItemList
        );

        orderRef.child(orderId).setValue(order).addOnSuccessListener(unused -> {

            // --- NEW: REDUCE STOCK IN FIREBASE ---
            int newStock = currentProduct.getStockCount() - quantity;
            if (newStock < 0) newStock = 0; // Prevent negative stock

            FirebaseDatabase.getInstance().getReference("products")
                    .child(currentProduct.getId())
                    .child("stockCount")
                    .setValue(newStock);
            // -------------------------------------

            saveNotificationToFirebase(orderId, amount);
            showOrderNotification(orderId, amount, method);
            Toast.makeText(this, "Order Placed Successfully!", Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void saveNotificationToFirebase(String orderId, double amount) {
        DatabaseReference notifRef = FirebaseDatabase.getInstance().getReference("notifications").child(userMobile);
        String notifId = String.valueOf(System.currentTimeMillis());
        String title = "Order Confirmed! \uD83D\uDE80";
        String message = "Your order #" + orderId + " for ₹" + amount + " has been placed.";
        NotificationModel notif = new NotificationModel(title, message, System.currentTimeMillis(), "Order");
        notifRef.child(notifId).setValue(notif);
    }

    private void showOrderNotification(String orderId, double amount, String paymentMethod) {
        String channelId = "order_channel";
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Order Updates", NotificationManager.IMPORTANCE_HIGH);
            notificationManager.createNotificationChannel(channel);
        }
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
}
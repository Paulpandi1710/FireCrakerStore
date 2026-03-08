package com.example.firecrackerapp;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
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
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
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
    private ImageView btnPlus, btnMinus, btnShare;

    private String productId = "";
    private Product currentProduct;
    private int quantity = 1;

    private String userMobile = "";
    private String userAddress = "Address Not Found";
    private String userName = "User";

    private static final int UPI_PAYMENT_REQUEST = 999;
    private static final int SHARE_PERMISSION_CODE = 100; // NEW: Permission Code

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
        btnShare = findViewById(R.id.btnShare);

        SharedPreferences prefs = getSharedPreferences("UserSession", Context.MODE_PRIVATE);
        userMobile = prefs.getString("mobile", "");

        Intent intent = getIntent();
        String action = intent.getAction();
        Uri data = intent.getData();

        if (Intent.ACTION_VIEW.equals(action) && data != null) {
            productId = data.getQueryParameter("id");
        } else {
            productId = intent.getStringExtra("productId");
        }

        if (productId != null && !productId.isEmpty()) {
            loadProductData(productId);
            fetchUserDetails();
        } else {
            Toast.makeText(this, "Product ID Missing", Toast.LENGTH_SHORT).show();
            finish();
        }

        btnPlus.setOnClickListener(v -> { quantity++; tvQty.setText(String.valueOf(quantity)); });
        btnMinus.setOnClickListener(v -> { if(quantity > 1) quantity--; tvQty.setText(String.valueOf(quantity)); });
        btnAddToCart.setOnClickListener(v -> addToCart());
        btnOrderNow.setOnClickListener(v -> showDirectPaymentSheet());

        // NEW: Calls permission check instead of directly sharing
        if (btnShare != null) {
            btnShare.setOnClickListener(v -> checkSharePermission());
        }
    }

    // --- NEW: Ask for Permission Popup ---
    private void checkSharePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_MEDIA_IMAGES}, SHARE_PERMISSION_CODE);
            } else {
                shareProductOnWhatsApp();
            }
        } else {
            // Android 12 and below
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE}, SHARE_PERMISSION_CODE);
            } else {
                shareProductOnWhatsApp();
            }
        }
    }

    // --- NEW: Handle User clicking "Allow" or "Deny" ---
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == SHARE_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                shareProductOnWhatsApp(); // User allowed
            } else {
                Toast.makeText(this, "Permission required to share.", Toast.LENGTH_SHORT).show(); // User denied
            }
        }
    }

    private void shareProductOnWhatsApp() {
        if (currentProduct == null) return;
        String fakeLink = "https://www.firecrackerapp.com/details?id=" + currentProduct.getId();
        String message = "🔥 *" + currentProduct.getName() + "*\n💰 ₹" + currentProduct.getPrice() + "\n👇 Buy here:\n" + fakeLink;
        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, message);
        sendIntent.setType("text/plain");
        sendIntent.setPackage("com.whatsapp");
        try { startActivity(sendIntent); }
        catch (Exception ex) { Toast.makeText(this, "WhatsApp is not installed.", Toast.LENGTH_SHORT).show(); }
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

                        ArrayList<String> images = currentProduct.getImages();
                        if (images == null || images.isEmpty()) {
                            images = new ArrayList<>();
                            if (currentProduct.getImageUrl() != null) images.add(currentProduct.getImageUrl());
                        }
                        ImageSliderAdapter adapter = new ImageSliderAdapter(ProductDetailsActivity.this, images);
                        viewPagerImages.setAdapter(adapter);

                        if (images.size() > 1) {
                            tvImageCountBadge.setVisibility(View.VISIBLE);
                            tvImageCountBadge.setText("1/" + images.size());
                            ArrayList<String> finalImages = images;
                            viewPagerImages.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                                @Override public void onPageSelected(int position) {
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

    class ImageSliderAdapter extends RecyclerView.Adapter<ImageSliderAdapter.SliderViewHolder> {
        private Context context; private ArrayList<String> imageUrls;
        public ImageSliderAdapter(Context context, ArrayList<String> imageUrls) { this.context = context; this.imageUrls = imageUrls; }
        @NonNull @Override public SliderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ImageView imageView = new ImageView(context);
            imageView.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            return new SliderViewHolder(imageView);
        }
        @Override public void onBindViewHolder(@NonNull SliderViewHolder holder, int position) {
            String imgPath = imageUrls.get(position);
            ImageView imgView = (ImageView) holder.itemView;
            try {
                if (imgPath.startsWith("http")) Glide.with(context).load(imgPath).into(imgView);
                else {
                    byte[] decodedString = Base64.decode(imgPath, Base64.DEFAULT);
                    Glide.with(context).asBitmap().load(decodedString).into(imgView);
                }
            } catch (Exception e) { Glide.with(context).load(android.R.drawable.ic_menu_report_image).into(imgView); }
        }
        @Override public int getItemCount() { return imageUrls.size(); }
        class SliderViewHolder extends RecyclerView.ViewHolder { public SliderViewHolder(@NonNull View itemView) { super(itemView); } }
    }

    private void fetchUserDetails() {
        if(userMobile.isEmpty()) return;
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(userMobile);
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) { userAddress = user.getAddress(); userName = user.getName(); }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void addToCart() {
        if (currentProduct == null || userMobile.isEmpty()) { Toast.makeText(this, "Login Required", Toast.LENGTH_SHORT).show(); return; }
        currentProduct.setQuantity(quantity);
        FirebaseDatabase.getInstance().getReference("cart").child(userMobile).child(currentProduct.getId()).setValue(currentProduct)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Added to Cart!", Toast.LENGTH_SHORT).show());
    }

    private void showDirectPaymentSheet() {
        if (currentProduct == null || userMobile.isEmpty()) { Toast.makeText(this, "Login Required", Toast.LENGTH_SHORT).show(); return; }
        if (currentProduct.getStockCount() < quantity) { Toast.makeText(this, "Out of Stock!", Toast.LENGTH_SHORT).show(); return; }

        double totalAmount = currentProduct.getPrice() * quantity;
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.layout_payment_sheet, null);
        sheet.setContentView(view);

        TextView tvTotal = view.findViewById(R.id.tvSheetTotal); tvTotal.setText("Pay: ₹" + totalAmount);
        TextView tvAddr = view.findViewById(R.id.tvSheetAddress); tvAddr.setText(userAddress);

        view.findViewById(R.id.btnPayCOD).setOnClickListener(v -> { sheet.dismiss(); placeDirectOrder("COD", "Pending", "NA", totalAmount); });
        view.findViewById(R.id.btnPayUPI).setOnClickListener(v -> { sheet.dismiss(); initiateUpiPayment(String.valueOf(totalAmount)); });
        sheet.show();
    }

    private void initiateUpiPayment(String amount) {
        Uri uri = Uri.parse("upi://pay").buildUpon().appendQueryParameter("pa", "k95946142@okicici")
                .appendQueryParameter("pn", "Firecrackers").appendQueryParameter("am", amount).appendQueryParameter("cu", "INR").build();
        Intent intent = new Intent(Intent.ACTION_VIEW); intent.setData(uri);
        Intent chooser = Intent.createChooser(intent, "Pay with");
        if (null != chooser.resolveActivity(getPackageManager())) startActivityForResult(chooser, UPI_PAYMENT_REQUEST);
        else Toast.makeText(this, "No UPI App found", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == UPI_PAYMENT_REQUEST) {
            if (data != null && data.getStringExtra("response") != null) {
                String response = data.getStringExtra("response");
                String transactionId = extractTransactionId(response);
                if (response.toLowerCase().contains("success")) {
                    double total = currentProduct.getPrice() * quantity;
                    placeDirectOrder("UPI", "Paid", transactionId, total);
                } else Toast.makeText(this, "Payment Failed", Toast.LENGTH_SHORT).show();
            } else Toast.makeText(this, "Payment Cancelled", Toast.LENGTH_SHORT).show();
        }
    }

    private String extractTransactionId(String response) {
        String txnId = "UPI_REF_UNKNOWN";
        try {
            String[] parts = response.split("&");
            for (String part : parts) {
                if (part.toLowerCase().startsWith("txnid=")) { txnId = part.substring(6); break; }
            }
        } catch (Exception e) { txnId = "PARSE_ERROR_" + System.currentTimeMillis(); }
        return txnId;
    }

    private void placeDirectOrder(String method, String payStatus, String txnId, double amount) {
        DatabaseReference orderRef = FirebaseDatabase.getInstance().getReference("orders").child(userMobile);
        String orderId = String.valueOf(System.currentTimeMillis());
        ArrayList<Product> items = new ArrayList<>();
        currentProduct.setQuantity(quantity);
        items.add(currentProduct);

        Order order = new Order(orderId, userMobile, userName, userMobile, userAddress, method, payStatus, txnId, amount, System.currentTimeMillis(), "Placed", items);

        orderRef.child(orderId).setValue(order).addOnSuccessListener(unused -> {
            int newStock = currentProduct.getStockCount() - quantity;
            if(newStock < 0) newStock = 0;
            FirebaseDatabase.getInstance().getReference("products").child(currentProduct.getId()).child("stockCount").setValue(newStock);

            saveNotificationToFirebase(orderId, amount);
            showOrderNotification(orderId, amount, method);

            Toast.makeText(this, "Order Confirmed!", Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void saveNotificationToFirebase(String orderId, double amount) {
        DatabaseReference notifRef = FirebaseDatabase.getInstance().getReference("notifications").child(userMobile);
        String notifId = String.valueOf(System.currentTimeMillis());
        String msg = "Your order #" + orderId + " for ₹" + amount + " is confirmed.";
        NotificationModel notif = new NotificationModel("Order Confirmed! 🚀", msg, System.currentTimeMillis(), "Order");
        notifRef.child(notifId).setValue(notif);
    }

    private void showOrderNotification(String orderId, double amount, String method) {
        String channelId = "order_channel";
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Orders", NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(channel);
        }
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Order Placed! 🎇")
                .setContentText("Order #" + orderId + " confirmed.")
                .setStyle(new NotificationCompat.BigTextStyle().bigText("Your order #" + orderId + " for ₹" + amount + " (" + method + ") is successful!"))
                .setPriority(NotificationCompat.PRIORITY_HIGH).setAutoCancel(true);
        nm.notify(1, builder.build());
    }
}
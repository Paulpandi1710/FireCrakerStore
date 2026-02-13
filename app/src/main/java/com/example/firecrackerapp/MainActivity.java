package com.example.firecrackerapp;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ArrayList<Product> masterList = new ArrayList<>();
    private ArrayList<Product> displayList = new ArrayList<>();
    private List<String> bannerList = new ArrayList<>();

    private RecyclerView recyclerView;
    private ProductAdapter productAdapter;
    private ViewPager2 viewPagerBanner;
    private EditText etSearch;
    private TextView tvAppTitle, tvNotificationBadge;

    private ImageButton btnProfile, btnCart, btnNotifications;
    private Button btnAll, btnGiftBoxes, btnSparklers, btnRockets, btnGarlands, btnFlowerPots, btnChakkars;
    private Button activeCategoryButton;

    private DatabaseReference dbRef;
    private Handler sliderHandler = new Handler(Looper.getMainLooper());
    private long totalNotificationCount = 0; // To track count

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        createNotificationChannel();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        dbRef = FirebaseDatabase.getInstance().getReference();

        etSearch = findViewById(R.id.etSearch);
        viewPagerBanner = findViewById(R.id.viewPagerBanner);
        recyclerView = findViewById(R.id.recyclerView);
        tvAppTitle = findViewById(R.id.tvAppTitle);
        tvNotificationBadge = findViewById(R.id.tvNotificationBadge);

        btnProfile = findViewById(R.id.action_profile);
        btnCart = findViewById(R.id.action_cart);
        btnNotifications = findViewById(R.id.action_notifications);

        btnAll = findViewById(R.id.btnCatAll);
        btnGiftBoxes = findViewById(R.id.btnCatGiftBoxes);
        btnSparklers = findViewById(R.id.btnCatSparklers);
        btnRockets = findViewById(R.id.btnCatRockets);
        btnGarlands = findViewById(R.id.btnCatGarlands);
        btnFlowerPots = findViewById(R.id.btnCatFlowerPots);
        btnChakkars = findViewById(R.id.btnCatChakkars);

        activeCategoryButton = btnAll;

        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        productAdapter = new ProductAdapter(this, displayList);
        recyclerView.setAdapter(productAdapter);

        applyFireTextEffect();

        Animation pulse = AnimationUtils.loadAnimation(this, R.anim.fire_pulse);
        btnProfile.startAnimation(pulse);
        btnCart.startAnimation(pulse);
        if(btnNotifications != null) btnNotifications.startAnimation(pulse);

        setupListeners();
        loadBanners();
        loadProducts();
        setupNotificationSystem();
    }

    private void setupNotificationSystem() {
        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        String mobile = prefs.getString("mobile", "");
        if(mobile.isEmpty()) return;

        DatabaseReference notifRef = FirebaseDatabase.getInstance().getReference("notifications").child(mobile);

        // 1. CALCULATE UNSEEN COUNT
        notifRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                totalNotificationCount = snapshot.getChildrenCount();

                // Get the count user has already seen
                long seenCount = prefs.getLong("seen_notif_count", 0);
                long unseen = totalNotificationCount - seenCount;

                // Handle case where notifications were deleted (unseen shouldn't be negative)
                if (unseen < 0) {
                    unseen = 0;
                    prefs.edit().putLong("seen_notif_count", totalNotificationCount).apply();
                }

                if (unseen > 0) {
                    tvNotificationBadge.setText(String.valueOf(unseen));
                    tvNotificationBadge.setVisibility(View.VISIBLE);
                } else {
                    tvNotificationBadge.setVisibility(View.GONE);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        // 2. SOUND & POPUP
        notifRef.limitToLast(1).addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
                Long timestamp = snapshot.child("timestamp").getValue(Long.class);
                // Only alert if notification is less than 30 seconds old
                if (timestamp != null && System.currentTimeMillis() - timestamp < 30000) {
                    String title = snapshot.child("title").getValue(String.class);
                    String msg = snapshot.child("message").getValue(String.class);
                    showHeadsUpNotification(title, msg);
                }
            }
            @Override public void onChildChanged(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {}
            @Override public void onChildRemoved(@NonNull DataSnapshot snapshot) {}
            @Override public void onChildMoved(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {}
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void showHeadsUpNotification(String title, String message) {
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        Intent intent = new Intent(this, NotificationsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "firecracker_channel")
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title != null ? title : "New Alert")
                .setContentText(message != null ? message : "New notification received")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        manager.notify((int) System.currentTimeMillis(), builder.build());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel("firecracker_channel", "Alerts", NotificationManager.IMPORTANCE_HIGH);
            channel.enableLights(true);
            channel.setLightColor(Color.RED);
            channel.enableVibration(true);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private void applyFireTextEffect() {
        Shader textShader = new LinearGradient(0, 0, 0, tvAppTitle.getTextSize(),
                new int[]{Color.parseColor("#FFFF00"), Color.parseColor("#FF5722")},
                new float[]{0, 1}, Shader.TileMode.CLAMP);
        tvAppTitle.getPaint().setShader(textShader);
    }

    private void loadProducts() {
        dbRef.child("products").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                masterList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Product product = data.getValue(Product.class);
                    if (product != null) {
                        product.setId(data.getKey());
                        masterList.add(product);
                    }
                }
                updateDisplayList(masterList);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadBanners() {
        dbRef.child("banners").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                bannerList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    String url = data.getValue(String.class);
                    if (url != null) bannerList.add(url);
                }
                if (!bannerList.isEmpty()) {
                    viewPagerBanner.setAdapter(new BannerAdapter(MainActivity.this, bannerList));
                    viewPagerBanner.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                        @Override public void onPageSelected(int position) {
                            super.onPageSelected(position);
                            sliderHandler.removeCallbacks(sliderRunnable);
                            sliderHandler.postDelayed(sliderRunnable, 3000);
                        }
                    });
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void setupListeners() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void afterTextChanged(Editable s) { filter(s.toString()); }
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
        });

        btnAll.setOnClickListener(v -> { updateCategoryUI(btnAll); updateDisplayList(masterList); });
        btnGiftBoxes.setOnClickListener(v -> { updateCategoryUI(btnGiftBoxes); filterCategory("Gift"); });
        btnSparklers.setOnClickListener(v -> { updateCategoryUI(btnSparklers); filterCategory("Sparklers"); });
        btnRockets.setOnClickListener(v -> { updateCategoryUI(btnRockets); filterCategory("Rockets"); });
        btnGarlands.setOnClickListener(v -> { updateCategoryUI(btnGarlands); filterCategory("Garlands"); });
        btnFlowerPots.setOnClickListener(v -> { updateCategoryUI(btnFlowerPots); filterCategory("Flower Pots"); });
        btnChakkars.setOnClickListener(v -> { updateCategoryUI(btnChakkars); filterCategory("Chakkars"); });

        btnProfile.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, ProfileActivity.class)));
        btnCart.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, CartActivity.class)));

        if(btnNotifications != null) {
            btnNotifications.setOnClickListener(v -> {
                // MARK ALL AS SEEN
                tvNotificationBadge.setVisibility(View.GONE);
                tvNotificationBadge.setText("0");

                SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
                prefs.edit().putLong("seen_notif_count", totalNotificationCount).apply();

                startActivity(new Intent(MainActivity.this, NotificationsActivity.class));
            });
        }
        Animation pulse = AnimationUtils.loadAnimation(this, R.anim.fire_pulse);
        btnAll.startAnimation(pulse);
    }

    private void updateCategoryUI(Button clickedButton) {
        if (activeCategoryButton == clickedButton) return;
        activeCategoryButton.setBackgroundResource(R.drawable.bg_button_white);
        activeCategoryButton.setTextColor(Color.parseColor("#212121"));
        activeCategoryButton.clearAnimation();
        clickedButton.setBackgroundResource(R.drawable.bg_gradient_fire);
        clickedButton.setTextColor(Color.WHITE);
        Animation pulse = AnimationUtils.loadAnimation(this, R.anim.fire_pulse);
        clickedButton.startAnimation(pulse);
        activeCategoryButton = clickedButton;
    }

    private void filter(String text) {
        ArrayList<Product> temp = new ArrayList<>();
        if (text.isEmpty()) temp.addAll(masterList);
        else for (Product item : masterList) if (item.getName().toLowerCase().contains(text.toLowerCase())) temp.add(item);
        updateDisplayList(temp);
    }

    private void filterCategory(String category) {
        ArrayList<Product> temp = new ArrayList<>();
        for (Product item : masterList) if (item.getCategory() != null && item.getCategory().toLowerCase().contains(category.toLowerCase())) temp.add(item);
        updateDisplayList(temp);
    }

    private void updateDisplayList(ArrayList<Product> list) {
        displayList.clear();
        displayList.addAll(list);
        productAdapter.notifyDataSetChanged();
    }

    private final Runnable sliderRunnable = new Runnable() {
        @Override public void run() {
            if (viewPagerBanner.getAdapter() != null && viewPagerBanner.getAdapter().getItemCount() > 0) {
                int next = (viewPagerBanner.getCurrentItem() + 1) % viewPagerBanner.getAdapter().getItemCount();
                viewPagerBanner.setCurrentItem(next);
            }
        }
    };

    @Override protected void onPause() { super.onPause(); sliderHandler.removeCallbacks(sliderRunnable); }
    @Override protected void onResume() { super.onResume(); sliderHandler.postDelayed(sliderRunnable, 3000); }
}
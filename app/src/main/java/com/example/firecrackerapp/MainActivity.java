package com.example.firecrackerapp;

import android.Manifest;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.verify.domain.DomainVerificationManager;
import android.content.pm.verify.domain.DomainVerificationUserState;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private ArrayList<Product> masterList = new ArrayList<>();
    private ArrayList<Product> displayList = new ArrayList<>();
    private List<String> bannerList = new ArrayList<>();

    private RecyclerView recyclerView;
    private ProductAdapter productAdapter;
    private ViewPager2 viewPagerBanner;
    private EditText etSearch;
    private TextView tvAppTitle;
    private View tvMenuBadgeDot;

    private ImageButton btnMainMenu;
    private Button btnAll, btnGiftBoxes, btnSparklers, btnRockets, btnGarlands, btnFlowerPots, btnChakkars;
    private Button activeCategoryButton;

    private DatabaseReference dbRef;
    private Handler sliderHandler = new Handler(Looper.getMainLooper());
    private long totalNotificationCount = 0;
    private long currentUnseenCount = 0;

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
        tvMenuBadgeDot = findViewById(R.id.tvMenuBadgeDot);

        btnMainMenu = findViewById(R.id.action_main_menu);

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
        if(btnMainMenu != null) btnMainMenu.startAnimation(pulse);

        setupListeners();
        loadBanners();
        loadProducts();
        setupNotificationSystem();

        // --- NEW: Ask for Deep Link Permission on Android 12+ ---
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            checkDeepLinkPermission();
        }
    }

    private void setupNotificationSystem() {
        SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
        String mobile = prefs.getString("mobile", "");
        if(mobile.isEmpty()) return;

        DatabaseReference notifRef = FirebaseDatabase.getInstance().getReference("notifications").child(mobile);
        notifRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                totalNotificationCount = snapshot.getChildrenCount();
                long seenCount = prefs.getLong("seen_notif_count", 0);
                long unseen = totalNotificationCount - seenCount;
                if (unseen < 0) { unseen = 0; prefs.edit().putLong("seen_notif_count", totalNotificationCount).apply(); }
                currentUnseenCount = unseen;
                if (currentUnseenCount > 0) tvMenuBadgeDot.setVisibility(View.VISIBLE);
                else tvMenuBadgeDot.setVisibility(View.GONE);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        notifRef.limitToLast(1).addChildEventListener(new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
                Long timestamp = snapshot.child("timestamp").getValue(Long.class);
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
                .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(title != null ? title : "New Alert")
                .setContentText(message != null ? message : "New notification").setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL).setContentIntent(pendingIntent).setAutoCancel(true);
        manager.notify((int) System.currentTimeMillis(), builder.build());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel("firecracker_channel", "Alerts", NotificationManager.IMPORTANCE_HIGH);
            channel.enableLights(true); channel.setLightColor(Color.RED); channel.enableVibration(true);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private void applyFireTextEffect() {
        Shader textShader = new LinearGradient(0, 0, 0, tvAppTitle.getTextSize(), new int[]{Color.parseColor("#FFFF00"), Color.parseColor("#FF5722")}, new float[]{0, 1}, Shader.TileMode.CLAMP);
        tvAppTitle.getPaint().setShader(textShader);
    }

    private void loadProducts() {
        dbRef.child("products").addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                masterList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Product product = data.getValue(Product.class);
                    if (product != null) { product.setId(data.getKey()); masterList.add(product); }
                }
                updateDisplayList(masterList);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadBanners() {
        dbRef.child("banners").addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                bannerList.clear();
                for (DataSnapshot data : snapshot.getChildren()) { String url = data.getValue(String.class); if (url != null) bannerList.add(url); }
                if (!bannerList.isEmpty()) {
                    viewPagerBanner.setAdapter(new BannerAdapter(MainActivity.this, bannerList));
                    viewPagerBanner.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                        @Override public void onPageSelected(int position) { super.onPageSelected(position); sliderHandler.removeCallbacks(sliderRunnable); sliderHandler.postDelayed(sliderRunnable, 3000); }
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

        if(btnMainMenu != null) { btnMainMenu.setOnClickListener(v -> showMainMenuSheet()); }
        Animation pulse = AnimationUtils.loadAnimation(this, R.anim.fire_pulse); btnAll.startAnimation(pulse);
    }

    // --- FEATURE: TOP DROPDOWN MENU ---
    private void showMainMenuSheet() {
        Dialog menuDialog = new Dialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.layout_main_menu, null);
        menuDialog.setContentView(view);

        Window window = menuDialog.getWindow();
        if(window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.TOP);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.getAttributes().windowAnimations = android.R.style.Animation_Toast;
        }

        TextView tvMenuNotifBadge = view.findViewById(R.id.tvMenuNotifBadge);
        if(currentUnseenCount > 0) { tvMenuNotifBadge.setText(String.valueOf(currentUnseenCount)); tvMenuNotifBadge.setVisibility(View.VISIBLE); }

        view.findViewById(R.id.menuProfile).setOnClickListener(v -> { menuDialog.dismiss(); startActivity(new Intent(MainActivity.this, ProfileActivity.class)); });
        view.findViewById(R.id.menuOrders).setOnClickListener(v -> { menuDialog.dismiss(); startActivity(new Intent(MainActivity.this, MyOrdersActivity.class)); });
        view.findViewById(R.id.menuCart).setOnClickListener(v -> { menuDialog.dismiss(); startActivity(new Intent(MainActivity.this, CartActivity.class)); });

        view.findViewById(R.id.menuNotifications).setOnClickListener(v -> {
            menuDialog.dismiss();
            SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
            prefs.edit().putLong("seen_notif_count", totalNotificationCount).apply();
            startActivity(new Intent(MainActivity.this, NotificationsActivity.class));
        });

        view.findViewById(R.id.menuCustomerCare).setOnClickListener(v -> { menuDialog.dismiss(); showCustomerCareBottomSheet(); });

        view.findViewById(R.id.menuLogout).setOnClickListener(v -> {
            menuDialog.dismiss();
            SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
            prefs.edit().clear().apply();
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        });

        menuDialog.show();
    }

    private void showCustomerCareBottomSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.layout_help_bottom_sheet, null);
        bottomSheetDialog.setContentView(view);

        EditText etHelpMessage = view.findViewById(R.id.etHelpMessage);
        Button btnSendMessage = view.findViewById(R.id.btnSendMessage);
        Button btnCallAdmin = view.findViewById(R.id.btnCallAdmin);

        btnSendMessage.setOnClickListener(v -> {
            String msgText = etHelpMessage.getText().toString().trim();
            if(msgText.isEmpty()) { etHelpMessage.setError("Please type a message"); return; }

            SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
            String userMobile = prefs.getString("mobile", "Unknown Mobile");

            HashMap<String, Object> adminMsgMap = new HashMap<>();
            adminMsgMap.put("senderMobile", userMobile);
            adminMsgMap.put("message", msgText);
            adminMsgMap.put("timestamp", System.currentTimeMillis());

            FirebaseDatabase.getInstance().getReference("admin_notifications").push().setValue(adminMsgMap).addOnSuccessListener(aVoid -> {
                Toast.makeText(MainActivity.this, "Message sent to Customer Care!", Toast.LENGTH_SHORT).show();
                bottomSheetDialog.dismiss();
            });
        });

        btnCallAdmin.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            SharedPreferences prefs = getSharedPreferences("UserSession", MODE_PRIVATE);
            String userMobile = prefs.getString("mobile", "Unknown Mobile");

            HashMap<String, Object> adminMsgMap = new HashMap<>();
            adminMsgMap.put("senderMobile", userMobile);
            adminMsgMap.put("message", "User clicked Call Support to reach you.");
            adminMsgMap.put("timestamp", System.currentTimeMillis());
            FirebaseDatabase.getInstance().getReference("admin_notifications").push().setValue(adminMsgMap);

            String customerCareNumber = "+919943540549";
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + customerCareNumber));
            startActivity(intent);
        });

        bottomSheetDialog.show();
    }

    private void updateCategoryUI(Button clickedButton) {
        if (activeCategoryButton == clickedButton) return;
        activeCategoryButton.setBackgroundResource(R.drawable.bg_button_white); activeCategoryButton.setTextColor(Color.parseColor("#212121")); activeCategoryButton.clearAnimation();
        clickedButton.setBackgroundResource(R.drawable.bg_gradient_fire); clickedButton.setTextColor(Color.WHITE);
        Animation pulse = AnimationUtils.loadAnimation(this, R.anim.fire_pulse); clickedButton.startAnimation(pulse);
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
    private void updateDisplayList(ArrayList<Product> list) { displayList.clear(); displayList.addAll(list); productAdapter.notifyDataSetChanged(); }

    private final Runnable sliderRunnable = new Runnable() {
        @Override public void run() {
            if (viewPagerBanner.getAdapter() != null && viewPagerBanner.getAdapter().getItemCount() > 0) {
                int next = (viewPagerBanner.getCurrentItem() + 1) % viewPagerBanner.getAdapter().getItemCount(); viewPagerBanner.setCurrentItem(next);
            }
        }
    };
    @Override protected void onPause() { super.onPause(); sliderHandler.removeCallbacks(sliderRunnable); }
    @Override protected void onResume() { super.onResume(); sliderHandler.postDelayed(sliderRunnable, 3000); }

    // --- NEW: AUTOMATIC POPUP FOR SHARED LINKS (Android 12+) ---
    private void checkDeepLinkPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            DomainVerificationManager manager = getSystemService(DomainVerificationManager.class);
            try {
                DomainVerificationUserState userState = manager.getDomainVerificationUserState(getPackageName());
                boolean isApproved = false;

                // Check if the user has already allowed our firecracker link
                Map<String, Integer> hostStateMap = userState.getHostToStateMap();
                for (String host : hostStateMap.keySet()) {
                    if (host.contains("firecrackerapp.com")) {
                        int state = hostStateMap.get(host);
                        if (state == DomainVerificationUserState.DOMAIN_STATE_VERIFIED ||
                                state == DomainVerificationUserState.DOMAIN_STATE_SELECTED) {
                            isApproved = true;
                            break;
                        }
                    }
                }

                // If not approved, show our custom Allow/Deny popup
                if (!isApproved) {
                    new AlertDialog.Builder(this)
                            .setTitle("Enable Shared Links 🔗")
                            .setMessage("To open shared products from WhatsApp directly inside the app, please click 'ALLOW' and turn on 'Open supported links' on the next screen.")
                            .setPositiveButton("ALLOW", (dialog, which) -> {
                                // Instantly opens the exact settings page for the user!
                                Intent intent = new Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS);
                                intent.setData(Uri.parse("package:" + getPackageName()));
                                startActivity(intent);
                            })
                            .setNegativeButton("DENY", null)
                            .setCancelable(false)
                            .show();
                }
            } catch (PackageManager.NameNotFoundException e) {
                e.printStackTrace();
            }
        }
    }
}
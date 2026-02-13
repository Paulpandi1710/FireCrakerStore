package com.example.firecrackerapp;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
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
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;

public class AdminBannerActivity extends AppCompatActivity {

    private ImageView imgPreview;
    private Button btnSelect, btnUpload;
    private ProgressBar progressBar;
    private RecyclerView recyclerBanners;
    private Uri imageUri;
    private DatabaseReference bannerRef;
    private ArrayList<String> bannerList = new ArrayList<>();
    private ArrayList<String> bannerKeys = new ArrayList<>();
    private BannerListAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_banner);

        imgPreview = findViewById(R.id.imgBannerPreview);
        btnSelect = findViewById(R.id.btnSelectBanner);
        btnUpload = findViewById(R.id.btnUploadBanner);
        progressBar = findViewById(R.id.progressBanner);
        recyclerBanners = findViewById(R.id.recyclerCurrentBanners);

        bannerRef = FirebaseDatabase.getInstance().getReference("banners");

        recyclerBanners.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        adapter = new BannerListAdapter();
        recyclerBanners.setAdapter(adapter);

        btnSelect.setOnClickListener(v -> openGallery());
        btnUpload.setOnClickListener(v -> uploadBanner());

        loadBanners();
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(intent, 101);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 101 && resultCode == RESULT_OK && data != null) {
            imageUri = data.getData();
            imgPreview.setImageURI(imageUri);
            btnUpload.setVisibility(View.VISIBLE);
        }
    }

    private void uploadBanner() {
        if (imageUri == null) return;
        progressBar.setVisibility(View.VISIBLE);
        new Thread(() -> {
            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                // Lower quality to prevent crashes (Quality 40)
                Bitmap resized = Bitmap.createScaledBitmap(bitmap, 600, 300, true);
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                resized.compress(Bitmap.CompressFormat.JPEG, 40, baos);
                String base64 = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);

                runOnUiThread(() -> {
                    String key = bannerRef.push().getKey();
                    bannerRef.child(key).setValue(base64).addOnSuccessListener(a -> {
                        progressBar.setVisibility(View.GONE);
                        imgPreview.setImageResource(android.R.drawable.ic_menu_gallery);
                        btnUpload.setVisibility(View.GONE);
                        Toast.makeText(this, "Banner Added!", Toast.LENGTH_SHORT).show();
                    });
                });
            } catch (IOException e) { e.printStackTrace(); }
        }).start();
    }

    private void loadBanners() {
        bannerRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                bannerList.clear();
                bannerKeys.clear();
                for (DataSnapshot d : snapshot.getChildren()) {
                    String img = d.getValue(String.class);
                    if(img != null) {
                        bannerList.add(img);
                        bannerKeys.add(d.getKey());
                    }
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    // UPDATED ADAPTER: Decodes Base64 Manually (Fixes White Square Issue)
    class BannerListAdapter extends RecyclerView.Adapter<BannerListAdapter.Holder> {
        @NonNull @Override public Holder onCreateViewHolder(@NonNull android.view.ViewGroup p, int t) {
            View v = android.view.LayoutInflater.from(p.getContext()).inflate(R.layout.item_banner_image, p, false);
            return new Holder(v);
        }
        @Override public void onBindViewHolder(@NonNull Holder h, int i) {
            try {
                // Decode Base64 string to bytes
                byte[] decodedString = Base64.decode(bannerList.get(i), Base64.DEFAULT);
                // Convert bytes to Bitmap
                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                // Set to ImageView
                h.img.setImageBitmap(decodedByte);
            } catch (Exception e) {
                h.img.setImageResource(android.R.drawable.ic_menu_report_image); // Error Icon
            }

            h.itemView.setOnClickListener(v -> deleteBanner(bannerKeys.get(i)));
        }
        @Override public int getItemCount() { return bannerList.size(); }
        class Holder extends RecyclerView.ViewHolder {
            ImageView img;
            public Holder(@NonNull View v) { super(v); img = v.findViewById(R.id.imgBannerItem); }
        }
    }

    private void deleteBanner(String key) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Delete Banner?")
                .setPositiveButton("Yes", (d, w) -> bannerRef.child(key).removeValue())
                .setNegativeButton("No", null).show();
    }
}
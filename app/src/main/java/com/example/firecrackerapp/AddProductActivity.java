package com.example.firecrackerapp;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;

public class AddProductActivity extends AppCompatActivity {

    private EditText etName, etOriginalPrice, etOfferPercentage, etCategory, etDescription;
    private ImageView imgProduct;
    private TextView tvImageCount;
    private Button btnUpload;
    private ProgressBar progressBar;

    private ArrayList<String> imageBase64Strings = new ArrayList<>();
    private ArrayList<Uri> tempUris = new ArrayList<>();

    private DatabaseReference databaseProducts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_product);

        databaseProducts = FirebaseDatabase.getInstance().getReference("products");

        etName = findViewById(R.id.etProductName);
        etOriginalPrice = findViewById(R.id.etOriginalPrice);
        etOfferPercentage = findViewById(R.id.etOfferPercentage);
        etCategory = findViewById(R.id.etProductCategory);
        etDescription = findViewById(R.id.etProductDesc);
        imgProduct = findViewById(R.id.imgProductPreview);
        tvImageCount = findViewById(R.id.tvImageCount);
        btnUpload = findViewById(R.id.btnUploadProduct);
        progressBar = findViewById(R.id.progressBar);

        imgProduct.setOnClickListener(v -> openGallery());
        btnUpload.setOnClickListener(v -> processImagesAndSave());
    }

    private void openGallery() {
        Intent intent = new Intent();
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.setAction(Intent.ACTION_GET_CONTENT);
        startActivityForResult(Intent.createChooser(intent, "Select Pictures"), 1);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1 && resultCode == RESULT_OK && data != null) {
            tempUris.clear();
            if (data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                for (int i = 0; i < count; i++) {
                    tempUris.add(data.getClipData().getItemAt(i).getUri());
                }
                tvImageCount.setText(count + " Images Selected");
                imgProduct.setImageURI(tempUris.get(0));
            } else if (data.getData() != null) {
                tempUris.add(data.getData());
                tvImageCount.setText("1 Image Selected");
                imgProduct.setImageURI(data.getData());
            }
        }
    }

    private void processImagesAndSave() {
        String name = etName.getText().toString().trim();
        String originalPriceStr = etOriginalPrice.getText().toString().trim();

        if (name.isEmpty() || originalPriceStr.isEmpty() || tempUris.isEmpty()) {
            Toast.makeText(this, "Please enter details and select images", Toast.LENGTH_SHORT).show();
            return;
        }

        btnUpload.setEnabled(false);
        btnUpload.setText("Compressing..."); // Show status
        progressBar.setVisibility(View.VISIBLE);

        new Thread(() -> {
            imageBase64Strings.clear();
            for (Uri uri : tempUris) {
                try {
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), uri);

                    // --- JET SPEED SETTINGS ---
                    // 1. Resize to 300px (Thumbnail size, very fast)
                    Bitmap resizedBitmap = getResizedBitmap(bitmap, 300);

                    // 2. Compress with Low Quality (30%)
                    String base64 = bitmapToString(resizedBitmap);
                    imageBase64Strings.add(base64);

                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            runOnUiThread(this::saveProductToDatabase);
        }).start();
    }

    private void saveProductToDatabase() {
        try {
            btnUpload.setText("Uploading..."); // Update status

            String name = etName.getText().toString().trim();
            double originalPrice = Double.parseDouble(etOriginalPrice.getText().toString().trim());
            int offer = 0;
            if (!etOfferPercentage.getText().toString().isEmpty()) {
                offer = Integer.parseInt(etOfferPercentage.getText().toString().trim());
            }
            String category = etCategory.getText().toString().trim();
            String desc = etDescription.getText().toString().trim();

            double discountAmount = (originalPrice * offer) / 100;
            double sellingPrice = originalPrice - discountAmount;

            String productId = databaseProducts.push().getKey();
            String mainImage = "";
            if (!imageBase64Strings.isEmpty()) {
                mainImage = imageBase64Strings.get(0);
            }

            Product newProduct = new Product(
                    productId, name, sellingPrice, originalPrice, offer,
                    mainImage, imageBase64Strings, category, desc
            );

            if (productId != null) {
                databaseProducts.child(productId).setValue(newProduct)
                        .addOnSuccessListener(unused -> {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(this, "Uploaded Instantly!", Toast.LENGTH_LONG).show();
                            finish();
                        })
                        .addOnFailureListener(e -> {
                            progressBar.setVisibility(View.GONE);
                            btnUpload.setEnabled(true);
                            btnUpload.setText("Upload Product");
                            Toast.makeText(this, "DB Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        });
            }
        } catch (Exception e) {
            progressBar.setVisibility(View.GONE);
            btnUpload.setEnabled(true);
            btnUpload.setText("Upload Product");
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // --- JET SPEED HELPER: 30% Quality ---
    public String bitmapToString(Bitmap bitmap) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        // Quality 30 = Very small size, very fast upload
        bitmap.compress(Bitmap.CompressFormat.JPEG, 30, baos);
        byte[] b = baos.toByteArray();
        return Base64.encodeToString(b, Base64.DEFAULT);
    }

    // --- JET SPEED HELPER: Resize Logic ---
    public Bitmap getResizedBitmap(Bitmap image, int maxSize) {
        int width = image.getWidth();
        int height = image.getHeight();

        float bitmapRatio = (float) width / (float) height;
        if (bitmapRatio > 1) {
            width = maxSize;
            height = (int) (width / bitmapRatio);
        } else {
            height = maxSize;
            width = (int) (height * bitmapRatio);
        }
        return Bitmap.createScaledBitmap(image, width, height, true);
    }
}
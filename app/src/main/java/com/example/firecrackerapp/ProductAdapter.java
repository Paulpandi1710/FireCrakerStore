package com.example.firecrackerapp;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    private Context context;
    private ArrayList<Product> productList;
    private DatabaseReference databaseCart;
    private int lastPosition = -1; // For Animation tracking

    public ProductAdapter(Context context, ArrayList<Product> productList) {
        this.context = context;
        this.productList = productList;
        databaseCart = FirebaseDatabase.getInstance().getReference("cart");
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflate the new CardView layout
        View view = LayoutInflater.from(context).inflate(R.layout.item_product_card, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = productList.get(position);
        holder.tvName.setText(product.getName());
        holder.tvPrice.setText("₹" + product.getPrice());

        // --- IMAGE LOADING LOGIC (Base64 + URL Support) ---
        String imageString = product.getImageUrl();

        if (imageString != null && !imageString.isEmpty()) {
            try {
                if (imageString.startsWith("http")) {
                    // Load normal URL
                    Glide.with(context)
                            .load(imageString)
                            .placeholder(android.R.drawable.ic_menu_camera)
                            .into(holder.imgProduct);
                } else {
                    // Decode Base64 String to Image
                    byte[] decodedString = Base64.decode(imageString, Base64.DEFAULT);
                    Glide.with(context)
                            .asBitmap()
                            .load(decodedString)
                            .placeholder(android.R.drawable.ic_menu_camera)
                            .error(android.R.drawable.ic_menu_report_image)
                            .into(holder.imgProduct);
                }
            } catch (Exception e) {
                holder.imgProduct.setImageResource(android.R.drawable.ic_menu_report_image);
            }
        } else {
            holder.imgProduct.setImageResource(android.R.drawable.ic_menu_camera);
        }
        // -------------------------------------------------------

        // --- NEW FADE-IN ANIMATION ---
        // This makes the cards slide/fade in smoothly as you scroll
        if (holder.getAdapterPosition() > lastPosition) {
            Animation animation = AnimationUtils.loadAnimation(context, android.R.anim.fade_in);
            holder.itemView.startAnimation(animation);
            lastPosition = holder.getAdapterPosition();
        }

        // Add to Cart Button Click
        holder.btnAdd.setOnClickListener(v -> {
            SharedPreferences prefs = context.getSharedPreferences("UserSession", Context.MODE_PRIVATE);
            String userMobile = prefs.getString("mobile", "");

            if (userMobile.isEmpty()) {
                Toast.makeText(context, "Please Login First", Toast.LENGTH_SHORT).show();
                return;
            }

            DatabaseReference itemRef = databaseCart.child(userMobile).child(product.getId());
            itemRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (snapshot.exists()) {
                        Product existing = snapshot.getValue(Product.class);
                        if(existing != null) {
                            existing.setQuantity(existing.getQuantity() + 1);
                            itemRef.setValue(existing);
                            Toast.makeText(context, "Quantity Updated +1", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        product.setQuantity(1);
                        itemRef.setValue(product);
                        Toast.makeText(context, "Added to Cart!", Toast.LENGTH_SHORT).show();
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        });

        // Click on Card to open Details
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, ProductDetailsActivity.class);
            intent.putExtra("productId", product.getId());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() { return productList.size(); }

    // Clean up animation on detach to prevent memory leaks
    @Override
    public void onViewDetachedFromWindow(@NonNull ProductViewHolder holder) {
        holder.itemView.clearAnimation();
    }

    public static class ProductViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvPrice;
        ImageView imgProduct;
        Button btnAdd;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            // Matches IDs in item_product_card.xml
            tvName = itemView.findViewById(R.id.tvProductName);
            tvPrice = itemView.findViewById(R.id.tvProductPrice);
            imgProduct = itemView.findViewById(R.id.imgProduct);
            btnAdd = itemView.findViewById(R.id.btnAddToCart);
        }
    }
}
package com.example.firecrackerapp;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {

    private Context context;
    private ArrayList<Product> cartList;

    public CartAdapter(Context context, ArrayList<Product> cartList) {
        this.context = context;
        this.cartList = cartList;
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_cart_row, parent, false);
        return new CartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CartViewHolder holder, int position) {
        Product product = cartList.get(position);
        holder.tvName.setText(product.getName());
        holder.tvPrice.setText("₹" + product.getPrice());
        holder.tvQty.setText("Qty: " + product.getQuantity());

        Glide.with(context).load(product.getImageUrl()).into(holder.imgProduct);

        // --- DELETE BUTTON LOGIC ---
        holder.btnDelete.setOnClickListener(v -> {
            // 1. Get User Mobile
            SharedPreferences prefs = context.getSharedPreferences("UserSession", Context.MODE_PRIVATE);
            String userMobile = prefs.getString("mobile", "");

            if (!userMobile.isEmpty() && product.getId() != null) {
                // 2. Remove ONLY this product from Firebase
                DatabaseReference ref = FirebaseDatabase.getInstance().getReference("cart")
                        .child(userMobile)
                        .child(product.getId());

                ref.removeValue()
                        .addOnSuccessListener(aVoid -> Toast.makeText(context, "Item Removed", Toast.LENGTH_SHORT).show())
                        .addOnFailureListener(e -> Toast.makeText(context, "Error removing item", Toast.LENGTH_SHORT).show());
            }
        });
    }

    @Override
    public int getItemCount() {
        return cartList.size();
    }

    public static class CartViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvPrice, tvQty;
        ImageView imgProduct, btnDelete;

        public CartViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvCartName);
            tvPrice = itemView.findViewById(R.id.tvCartPrice);
            tvQty = itemView.findViewById(R.id.tvCartQty);
            imgProduct = itemView.findViewById(R.id.imgCartProduct);
            btnDelete = itemView.findViewById(R.id.btnDelete); // New ID
        }
    }
}
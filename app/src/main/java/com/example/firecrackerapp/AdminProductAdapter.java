package com.example.firecrackerapp;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.text.InputType;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;

public class AdminProductAdapter extends RecyclerView.Adapter<AdminProductAdapter.ViewHolder> {

    private Context context;
    private ArrayList<Product> productList;
    private DatabaseReference databaseRef;

    public AdminProductAdapter(Context context, ArrayList<Product> productList) {
        this.context = context;
        this.productList = productList;
        this.databaseRef = FirebaseDatabase.getInstance().getReference("products");
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_admin_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = productList.get(position);

        holder.tvName.setText(product.getName());
        holder.tvPrice.setText("₹" + product.getPrice());
        holder.tvStock.setText("Stock: " + product.getStockCount());

        // --- IMAGE DECODING (Standard + Base64 Support) ---
        String imageString = product.getImageUrl();
        try {
            if (imageString != null && imageString.startsWith("http")) {
                Glide.with(context).load(imageString).into(holder.imgProduct);
            } else if (imageString != null) {
                byte[] decodedString = Base64.decode(imageString, Base64.DEFAULT);
                Glide.with(context).asBitmap().load(decodedString).into(holder.imgProduct);
            }
        } catch (Exception e) {
            holder.imgProduct.setImageResource(android.R.drawable.ic_menu_report_image);
        }

        // --- DELETE BUTTON CLICK ---
        holder.btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(context)
                    .setTitle("Delete Product")
                    .setMessage("Are you sure you want to delete this product?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        // Remove from Firebase
                        databaseRef.child(product.getId()).removeValue()
                                .addOnSuccessListener(aVoid -> Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show());
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // --- EDIT STOCK BUTTON CLICK ---
        holder.btnEdit.setOnClickListener(v -> {
            AlertDialog.Builder builder = new AlertDialog.Builder(context);
            builder.setTitle("Update Stock");

            final EditText input = new EditText(context);
            input.setInputType(InputType.TYPE_CLASS_NUMBER);
            input.setHint("Enter new stock count");
            builder.setView(input);

            builder.setPositiveButton("Update", (dialog, which) -> {
                String newStockStr = input.getText().toString();
                if (!newStockStr.isEmpty()) {
                    int newStock = Integer.parseInt(newStockStr);
                    // Update Firebase
                    databaseRef.child(product.getId()).child("stockCount").setValue(newStock);
                    Toast.makeText(context, "Stock Updated!", Toast.LENGTH_SHORT).show();
                }
            });
            builder.setNegativeButton("Cancel", null);
            builder.show();
        });
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvPrice, tvStock;
        ImageView imgProduct, btnDelete, btnEdit;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvAdminName);
            tvPrice = itemView.findViewById(R.id.tvAdminPrice);
            tvStock = itemView.findViewById(R.id.tvAdminStock);
            imgProduct = itemView.findViewById(R.id.imgAdminProduct);
            btnDelete = itemView.findViewById(R.id.btnDeleteProduct);
            btnEdit = itemView.findViewById(R.id.btnEditStock);
        }
    }
}
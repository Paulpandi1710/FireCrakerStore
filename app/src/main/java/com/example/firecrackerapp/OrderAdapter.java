package com.example.firecrackerapp;

import android.content.Context;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.OrderViewHolder> {

    private Context context;
    private ArrayList<Order> orderList;

    public OrderAdapter(Context context, ArrayList<Order> orderList) {
        this.context = context;
        this.orderList = orderList;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_order, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Order order = orderList.get(position);

        // Set ID
        holder.tvOrderId.setText("Order #" + order.getOrderId());

        // Set Total
        holder.tvTotal.setText("Total: ₹" + order.getTotalAmount());

        // Set Status
        holder.tvStatus.setText(order.getStatus());

        // Set Date (Convert timestamp to readable date)
        Calendar cal = Calendar.getInstance(Locale.ENGLISH);
        cal.setTimeInMillis(order.getDate());
        String date = DateFormat.format("dd MMM yyyy hh:mm a", cal).toString();
        holder.tvDate.setText(date);

        // Set Item Count
        if (order.getItems() != null) {
            holder.tvItemsCount.setText(order.getItems().size() + " Items");
        } else {
            holder.tvItemsCount.setText("0 Items");
        }
    }

    @Override
    public int getItemCount() {
        return orderList.size();
    }

    public static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderId, tvStatus, tvDate, tvItemsCount, tvTotal;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvStatus = itemView.findViewById(R.id.tvOrderStatus);
            tvDate = itemView.findViewById(R.id.tvOrderDate);
            tvItemsCount = itemView.findViewById(R.id.tvOrderItemsCount);
            tvTotal = itemView.findViewById(R.id.tvOrderTotal);
        }
    }
}
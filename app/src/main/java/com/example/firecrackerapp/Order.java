package com.example.firecrackerapp;

import java.util.ArrayList;

public class Order {
    private String orderId;
    private String userId;
    private String userName;
    private String userMobile;
    private String address;
    private String paymentMethod; // "COD" or "UPI"
    private String paymentStatus; // "Paid" or "Pending"
    private String transactionId; // NEW: Stores GPay/PhonePe Transaction ID
    private double totalAmount;
    private long orderDate;
    private String status; // "Placed", "Packed", "Shipped"
    private ArrayList<Product> items;

    // Empty Constructor for Firebase
    public Order() { }

    public Order(String orderId, String userId, String userName, String userMobile,
                 String address, String paymentMethod, String paymentStatus, String transactionId,
                 double totalAmount, long orderDate, String status, ArrayList<Product> items) {
        this.orderId = orderId;
        this.userId = userId;
        this.userName = userName;
        this.userMobile = userMobile;
        this.address = address;
        this.paymentMethod = paymentMethod;
        this.paymentStatus = paymentStatus;
        this.transactionId = transactionId; // Saved here
        this.totalAmount = totalAmount;
        this.orderDate = orderDate;
        this.status = status;
        this.items = items;
    }

    // --- GETTERS ---
    public String getOrderId() { return orderId; }
    public String getUserId() { return userId; }
    public String getUserName() { return userName; }
    public String getUserMobile() { return userMobile; }
    public String getAddress() { return address; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getPaymentStatus() { return paymentStatus; }
    public String getTransactionId() { return transactionId; } // New Getter
    public double getTotalAmount() { return totalAmount; }
    public String getStatus() { return status; }
    public ArrayList<Product> getItems() { return items; }

    // Date Getters (Both names to keep code safe)
    public long getOrderDate() { return orderDate; }
    public long getDate() { return orderDate; }
}
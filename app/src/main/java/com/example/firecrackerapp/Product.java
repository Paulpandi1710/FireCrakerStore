package com.example.firecrackerapp;

import java.util.ArrayList;

public class Product {
    private String id;
    private String name;
    private double price;           // FINAL SELLING PRICE
    private double originalPrice;   // MRP
    private int offerPercentage;    // Discount %
    private String imageUrl;        // Thumbnail (Base64 or URL)
    private ArrayList<String> images; // List of all images
    private String category;
    private String description;
    private int quantity = 1;       // For User Cart (User side)

    // --- NEW: STOCK MANAGEMENT (Admin side) ---
    private int stockCount = 0;

    public Product() { }

    // Constructor used by AddProductActivity (Kept same to prevent errors)
    public Product(String id, String name, double price, double originalPrice, int offerPercentage,
                   String imageUrl, ArrayList<String> images, String category, String description) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.originalPrice = originalPrice;
        this.offerPercentage = offerPercentage;
        this.imageUrl = imageUrl;
        this.images = images;
        this.category = category;
        this.description = description;
        this.stockCount = 0; // Default to 0 for new products
    }

    // --- Getters & Setters ---

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public double getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(double originalPrice) { this.originalPrice = originalPrice; }

    public int getOfferPercentage() { return offerPercentage; }
    public void setOfferPercentage(int offerPercentage) { this.offerPercentage = offerPercentage; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public ArrayList<String> getImages() { return images; }
    public void setImages(ArrayList<String> images) { this.images = images; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    // --- NEW STOCK GETTERS/SETTERS ---
    public int getStockCount() { return stockCount; }
    public void setStockCount(int stockCount) { this.stockCount = stockCount; }
}
package com.example.firecrackerapp;

public class User {
    public String mobile;
    public String name;
    public String email;
    public String location; // In DB it is "location"
    public String password;

    public User() { } // Required for Firebase

    public User(String mobile, String name, String email, String location, String password) {
        this.mobile = mobile;
        this.name = name;
        this.email = email;
        this.location = location;
        this.password = password;
    }

    // --- NEW HELPER METHODS (GETTERS) ---
    // These fix the "Cannot find symbol" error
    public String getName() { return name; }

    // This allows the app to ask for "Address" and get the "Location"
    public String getAddress() { return location; }

    public String getMobile() { return mobile; }
    public String getEmail() { return email; }
}
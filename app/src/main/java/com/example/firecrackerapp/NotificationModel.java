package com.example.firecrackerapp;

public class NotificationModel {
    private String title;
    private String message;
    private long timestamp;
    private String type;

    public NotificationModel() { } // Empty constructor

    public NotificationModel(String title, String message, long timestamp, String type) {
        this.title = title;
        this.message = message;
        this.timestamp = timestamp;
        this.type = type;
    }

    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public long getTimestamp() { return timestamp; }
    public String getType() { return type; }
}
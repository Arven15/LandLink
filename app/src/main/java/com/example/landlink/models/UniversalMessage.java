package com.example.landlink.models;

public class UniversalMessage {
    public String senderId;    public String text;
    public String senderRole; // "Buyer", "Seller", or "Admin"
    public long timestamp;

    public UniversalMessage() {} // Required for Firebase

    public UniversalMessage(String senderId, String text, String senderRole, long timestamp) {
        this.senderId = senderId;
        this.text = text;
        this.senderRole = senderRole;
        this.timestamp = timestamp;
    }
}
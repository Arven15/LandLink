package com.example.landlink.models;

import com.google.firebase.firestore.Exclude;

public class LandListing {
    @Exclude
    public String documentId;

    private String title;
    private double price;
    private boolean is_verified_listing;
    private String location;
    private String description;
    private String imageUrl;
    private double lot_size;
    private String seller_id;
    private String seller_name; // ADDED THIS
    private String landType;
    private String status;
    private boolean isFlagged;

    public Double latitude;
    public Double longitude;

    public LandListing() {}

    // Getters and Setters
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getSeller_id() { return seller_id; }
    public void setSeller_id(String seller_id) { this.seller_id = seller_id; }

    // ADDED: Getter and Setter for Seller Name
    public String getSeller_name() {
        return (seller_name == null || seller_name.isEmpty()) ? "Seller" : seller_name;
    }
    public void setSeller_name(String seller_name) { this.seller_name = seller_name; }
    public double getLot_size() {    return lot_size;
    }

    public String getLandType() { return landType; }
    public void setLandType(String landType) { this.landType = landType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isFlagged() {
        return isFlagged;
    }
    public void setFlagged(boolean flagged) {
        isFlagged = flagged;
    }
}
package com.example.landlink.activities;

import android.os.Bundle;
import android.util.Log;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.landlink.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class BuyerAddFavoriteActivity extends AppCompatActivity {

    private ImageButton btnHeart; // Changed to ImageButton to handle the heart icon
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String listingId;
    private boolean isFavorite = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Setup UI (Assuming you have an ImageButton in a layout,
        // or we can create it programmatically like your previous version)
        btnHeart = new ImageButton(this);
        btnHeart.setImageResource(R.drawable.ic_heart_outline);
        btnHeart.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        setContentView(btnHeart);

        // 2. Initialize Firebase
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // 3. GET THE REAL ID from the Intent
        listingId = getIntent().getStringExtra("landId");

        if (listingId == null || listingId.isEmpty()) {
            Toast.makeText(this, "Error: Listing ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // 4. Check if this item is ALREADY favorited to set the initial heart color
        checkIfAlreadyFavorited();

        btnHeart.setOnClickListener(v -> toggleFavorite());
    }

    private void checkIfAlreadyFavorited() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        // Check if a document exists in favorites collection for this user and this land
        db.collection("favorites")
                .whereEqualTo("buyer_id", user.getUid())
                .whereEqualTo("listing_id", listingId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        isFavorite = true;
                        updateHeartUI();
                    }
                });
    }

    private void toggleFavorite() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        String buyerId = currentUser.getUid();

        // We use a specific ID format "buyerId_listingId" to make it easy to delete/toggle
        DocumentReference favDocRef = db.collection("favorites").document(buyerId + "_" + listingId);

        if (isFavorite) {
            // UN-FAVORITE: Remove from Firestore
            favDocRef.delete()
                    .addOnSuccessListener(aVoid -> {
                        isFavorite = false;
                        updateHeartUI();
                        Toast.makeText(this, "Removed from Favorites", Toast.LENGTH_SHORT).show();
                    });
        } else {
            // FAVORITE: Add to Firestore
            Map<String, Object> favorite = new HashMap<>();
            favorite.put("buyer_id", buyerId);
            favorite.put("listing_id", listingId);
            favorite.put("timestamp", System.currentTimeMillis());

            favDocRef.set(favorite)
                    .addOnSuccessListener(aVoid -> {
                        isFavorite = true;
                        updateHeartUI();
                        Toast.makeText(this, "Added to Favorites!", Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> Log.e("FIRESTORE", "Error", e));
        }
    }

    private void updateHeartUI() {
        if (isFavorite) {
            btnHeart.setImageResource(R.drawable.ic_heart_red);
            // If you want to change the tint specifically via code:
            btnHeart.setColorFilter(ContextCompat.getColor(this, android.R.color.holo_red_dark));
        } else {
            btnHeart.setImageResource(R.drawable.ic_heart_outline);
            btnHeart.setColorFilter(ContextCompat.getColor(this, android.R.color.darker_gray));
        }
    }
}
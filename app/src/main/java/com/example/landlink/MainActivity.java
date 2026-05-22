package com.example.landlink;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.landlink.activities.BuyerMainActivity;
import com.example.landlink.activities.SellerMainActivity;
import com.example.landlink.activities.SellerComplianceActivity;
import com.example.landlink.activities.LoginActivity; // Added LoginActivity import
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    // --- BUYER FLOW (GUEST ALLOWED) ---
    public void goToBuyerDashboard(View view) {
        // Direct access: BuyerMainActivity handles the isGuest logic internally
        startActivity(new Intent(this, BuyerMainActivity.class));
    }

    // --- SELLER FLOW (LOGIN REQUIRED) ---
    public void goToSellerDashboard(View view) {
        FirebaseUser user = mAuth.getCurrentUser();

        // Check if user is logged in
        if (user == null) {
            // Guest access is NOT allowed for sellers. Redirect to Login.
            Toast.makeText(this, "Please login to access Seller Dashboard", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }

        // Logic for authenticated users
        String userId = user.getUid();
        db.collection("users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Boolean isVerified = documentSnapshot.getBoolean("is_verified_seller");

                        if (isVerified != null && isVerified) {
                            // User is verified, go to Seller Main
                            startActivity(new Intent(this, SellerMainActivity.class));
                        } else {
                            // User needs to complete Compliance/KYC first
                            startActivity(new Intent(this, SellerComplianceActivity.class));
                        }
                    } else {
                        Toast.makeText(this, "User profile not found.", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error checking verification: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
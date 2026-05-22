package com.example.landlink.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.landlink.R;

// Firebase Imports
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RoleSelectionActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role_selection);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        Button btnBuyer = findViewById(R.id.btnBuyer);
        Button btnSeller = findViewById(R.id.btnSeller);

        btnBuyer.setOnClickListener(v -> updateUserRole("buyer"));
        btnSeller.setOnClickListener(v -> updateUserRole("seller"));
    }

    private void updateUserRole(String role) {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = currentUser.getUid();

        // Prepare the update map
        Map<String, Object> updates = new HashMap<>();
        updates.put("role", role);

        // Update the user's document in the "users" collection
        db.collection("users").document(userId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(RoleSelectionActivity.this, "Role saved: " + role, Toast.LENGTH_SHORT).show();

                    // Navigate based on role
                    if (role.equals("seller")) {
                        startActivity(new Intent(RoleSelectionActivity.this, SellerAddLandActivity.class));
                    } else {
                        startActivity(new Intent(RoleSelectionActivity.this, BuyerMainActivity.class));
                    }
                    finish();
                })
                .addOnFailureListener(e -> {
                    // If the document doesn't exist yet, we use set() with merge instead of update()
                    db.collection("users").document(userId)
                            .set(updates, com.google.firebase.firestore.SetOptions.merge())
                            .addOnSuccessListener(aVoid -> {
                                if (role.equals("seller")) {
                                    startActivity(new Intent(RoleSelectionActivity.this, SellerAddLandActivity.class));
                                } else {
                                    startActivity(new Intent(RoleSelectionActivity.this, BuyerMainActivity.class));
                                }
                                finish();
                            })
                            .addOnFailureListener(error ->
                                    Toast.makeText(RoleSelectionActivity.this, "Error saving role", Toast.LENGTH_SHORT).show());
                });
    }
}

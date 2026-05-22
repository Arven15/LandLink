package com.example.landlink.activities;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.landlink.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class SellerProfileActivity extends AppCompatActivity {

    // UI Components
    private ImageView ivProfilePic;
    private EditText etFullName, etEmail, etPhone;
    private TextView tvVerificationStatus, tvVerificationDate;
    private Button btnEditSave;
    private ImageButton btnBack;

    // Firebase
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_seller_profile);

        // Link UI components to the XML IDs
        ivProfilePic = findViewById(R.id.ivProfilePic);
        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        tvVerificationStatus = findViewById(R.id.tvVerificationStatus);
        tvVerificationDate = findViewById(R.id.tvVerificationDate);
        btnEditSave = findViewById(R.id.btnEditSave);
        btnBack = findViewById(R.id.btnBack);

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Simple Back Button
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // Retrieve and display user information
        loadUserData();
    }

    private void loadUserData() {
        FirebaseUser user = mAuth.getCurrentUser();

        if (user != null) {
            String userId = user.getUid();

            db.collection("users").document(userId).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            // 1. Retrieve the fields
                            String fullName = documentSnapshot.getString("full_name");
                            String email = documentSnapshot.getString("email");
                            String phone = documentSnapshot.getString("phone");

                            // 2. Display Full Name
                            if (fullName != null) {
                                etFullName.setText(fullName);
                            }

                            // 3. Display Email
                            if (email != null) {
                                etEmail.setText(email);
                            }

                            // 4. Display Phone
                            if (phone != null && phone.length() > 2) {
                                // Shows the first two digits and then asterisks
                                etPhone.setText(phone.substring(0, 2) + "********");
                            } else if (phone != null) {
                                etPhone.setText(phone);
                            }

                        } else {
                            Toast.makeText(this, "Profile not found", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        } else {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
        }
    }
}
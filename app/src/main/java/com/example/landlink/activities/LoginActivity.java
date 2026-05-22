package com.example.landlink.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton; // Added
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.landlink.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private EditText email, password;
    private Button loginBtn;
    private TextView tvRegister;
    private ImageButton btnBack; // Added

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        loginBtn = findViewById(R.id.loginBtn);
        tvRegister = findViewById(R.id.tvRegister);
        btnBack = findViewById(R.id.btnBack); // Added

        // Back Button Logic
        btnBack.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, GatewayActivity.class));
            finish();
        });

        loginBtn.setOnClickListener(v -> loginUser());
        tvRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void loginUser() {
        String userEmail = email.getText().toString().trim();
        String userPass = password.getText().toString().trim();

        if (userEmail.isEmpty() || userPass.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.signInWithEmailAndPassword(userEmail, userPass)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String userId = mAuth.getCurrentUser().getUid();
                        checkUserRoleAndAdminStatus(userId);
                    } else {
                        Toast.makeText(LoginActivity.this, "Authentication Failed: " +
                                task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void checkUserRoleAndAdminStatus(String userId) {
        db.collection("users").document(userId).get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        DocumentSnapshot document = task.getResult();
                        if (document != null && document.exists()) {
                            String role = document.getString("role");
                            Boolean isAdmin = document.getBoolean("is_admin");
                            boolean adminStatus = (isAdmin != null && isAdmin);

                            if (adminStatus) {
                                startActivity(new Intent(LoginActivity.this, AdminDashboardActivity.class));
                            } else if (role == null || role.isEmpty()) {
                                startActivity(new Intent(LoginActivity.this, RoleSelectionActivity.class));
                            } else {
                                redirectByRole(role);
                            }
                            finish();
                        } else {
                            startActivity(new Intent(LoginActivity.this, RoleSelectionActivity.class));
                            finish();
                        }
                    } else {
                        Toast.makeText(LoginActivity.this, "Error fetching user data", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void redirectByRole(String role) {
        if ("seller".equalsIgnoreCase(role)) {
            startActivity(new Intent(LoginActivity.this, SellerMainActivity.class));
        } else {
            startActivity(new Intent(LoginActivity.this, BuyerMainActivity.class));
        }
    }
}

package com.example.landlink.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton; // Added this import
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.landlink.R;
import com.google.firebase.auth.FirebaseAuth;

public class VerifyOtpActivity extends AppCompatActivity {

    private EditText etOtpCode;
    private Button btnVerify;
    private ImageButton btnBack; // Added this variable
    private String sentCode;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_verify_otp);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();

        // Initialize UI Views
        etOtpCode = findViewById(R.id.etOtpCode);
        btnVerify = findViewById(R.id.btnVerify);
        btnBack = findViewById(R.id.btnBack); // Added initialization

        // Back Button logic - Closes the activity and returns to Register
        btnBack.setOnClickListener(v -> finish());

        // FIX: Ensure we get the code passed from RegisterActivity
        if (getIntent() != null) {
            sentCode = getIntent().getStringExtra("OTP_CODE");
        }

        btnVerify.setOnClickListener(v -> {
            String inputCode = etOtpCode.getText().toString().trim();

            if (inputCode.isEmpty()) {
                Toast.makeText(this, "Please enter the code", Toast.LENGTH_SHORT).show();
                return;
            }

            // Verify logic
            if (sentCode != null && inputCode.equals(sentCode)) {
                Toast.makeText(this, "Verified Successfully!", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, RoleSelectionActivity.class));
                finish();
            } else {
                Toast.makeText(this, "Invalid Code. Please check your Gmail.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}

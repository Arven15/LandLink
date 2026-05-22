package com.example.landlink.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.landlink.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class SellerComplianceActivity extends AppCompatActivity {

    private CheckBox cbOwnership, cbAntiFraud, cbMortgaged, cbRightOfWay;
    private Spinner spinnerTitleStatus;
    private Button btnSubmit;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_seller_compliance);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        cbOwnership = findViewById(R.id.cbOwnership);
        cbAntiFraud = findViewById(R.id.cbAntiFraud);
        cbMortgaged = findViewById(R.id.cbMortgaged);
        cbRightOfWay = findViewById(R.id.cbRightOfWay);
        spinnerTitleStatus = findViewById(R.id.spinnerTitleStatus);
        btnSubmit = findViewById(R.id.btnSubmitVerification);

        btnSubmit.setOnClickListener(v -> validateAndSubmit());
    }

    private void validateAndSubmit() {
        if (!cbOwnership.isChecked() || !cbAntiFraud.isChecked()) {
            Toast.makeText(this, "Please accept the legal declarations", Toast.LENGTH_SHORT).show();
            return;
        }

        if (spinnerTitleStatus.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Please select the Title Status", Toast.LENGTH_SHORT).show();
            return;
        }

        saveComplianceData();
    }

    private void saveComplianceData() {
        String userId = mAuth.getCurrentUser().getUid();

        Map<String, Object> compliance = new HashMap<>();
        compliance.put("is_verified_seller", true);
        compliance.put("title_status", spinnerTitleStatus.getSelectedItem().toString());
        compliance.put("is_mortgaged", cbMortgaged.isChecked());
        compliance.put("has_right_of_way", cbRightOfWay.isChecked());
        compliance.put("verification_date", com.google.firebase.Timestamp.now());

        db.collection("users").document(userId)
                .update(compliance)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Profile Updated!", Toast.LENGTH_SHORT).show();
                    // Now proceed to the actual Add Land Activity
                    startActivity(new Intent(this, SellerAddLandActivity.class));
                    finish();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}
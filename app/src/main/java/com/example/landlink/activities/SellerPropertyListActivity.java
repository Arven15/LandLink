package com.example.landlink.activities;

import android.os.Bundle;
import android.util.Log;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.landlink.R;
import com.example.landlink.adapters.PropertyAdapter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.List;

public class SellerPropertyListActivity extends AppCompatActivity {

    private RecyclerView rvProperties;
    private PropertyAdapter adapter;
    private List<DocumentSnapshot> propertyList;
    private FirebaseFirestore db;
    private String userId, statusFilter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_seller_property_list);

        statusFilter = getIntent().getStringExtra("status_filter");
        userId = FirebaseAuth.getInstance().getUid();
        db = FirebaseFirestore.getInstance();

        TextView tvTitle = findViewById(R.id.tvToolbarTitle);
        ImageButton btnBack = findViewById(R.id.btnBack);

        if (statusFilter != null) tvTitle.setText(statusFilter);
        btnBack.setOnClickListener(v -> finish());

        rvProperties = findViewById(R.id.rvProperties);
        rvProperties.setLayoutManager(new LinearLayoutManager(this));
        propertyList = new ArrayList<>();
        adapter = new PropertyAdapter(this, propertyList);
        rvProperties.setAdapter(adapter);

        loadProperties();
    }

    private void loadProperties() {
        if (userId == null || statusFilter == null) return;

        db.collection("land_listings")
                .whereEqualTo("seller_id", userId)
                .whereEqualTo("status", statusFilter)
                // orderBy removed to ensure it works without manual indexes
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e("PROPERTIES", "Error: " + error.getMessage());
                        Toast.makeText(this, "Failed to load land listings", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (value != null) {
                        propertyList.clear();
                        propertyList.addAll(value.getDocuments());
                        adapter.notifyDataSetChanged();
                    }
                });
    }
}
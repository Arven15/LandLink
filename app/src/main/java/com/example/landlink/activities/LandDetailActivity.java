package com.example.landlink.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.example.landlink.R;
import com.example.landlink.models.LandListing;
import com.google.firebase.firestore.FirebaseFirestore;
import org.osmdroid.config.Configuration;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

public class LandDetailActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private String landId, sellerId, sellerName, landTitle;
    private ImageView ivLand;
    private TextView tvPrice, tvTitle, tvLocation, tvDescription, tvDetailSellerName;
    private MapView map;
    private Button btnInquire;
    private ImageButton btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE));
        setContentView(R.layout.activity_land_detail);

        db = FirebaseFirestore.getInstance();
        landId = getIntent().getStringExtra("landId");

        ivLand = findViewById(R.id.ivDetailLand);
        tvPrice = findViewById(R.id.tvDetailPrice);
        tvTitle = findViewById(R.id.tvDetailTitle);
        tvLocation = findViewById(R.id.tvDetailLocation);
        tvDescription = findViewById(R.id.tvDetailDescription);
        tvDetailSellerName = findViewById(R.id.tvDetailSellerName);
        map = findViewById(R.id.detailMap);
        btnInquire = findViewById(R.id.btnContactSeller);
        btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());

        if (landId != null) {
            loadLandDetails();
        }

        btnInquire.setOnClickListener(v -> {
            if (sellerId != null) {
                Intent intent = new Intent(this, ChatActivity.class);
                intent.putExtra("sellerId", sellerId);
                intent.putExtra("sellerName", sellerName);
                intent.putExtra("landTitle", landTitle);
                startActivity(intent);
            } else {
                Toast.makeText(this, "Seller info not available", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadLandDetails() {
        db.collection("land_listings").document(landId).get()
                .addOnSuccessListener(doc -> {
                    LandListing land = doc.toObject(LandListing.class);
                    if (land != null) {
                        sellerId = land.getSeller_id();
                        landTitle = land.getTitle();
                        tvTitle.setText(landTitle);
                        tvPrice.setText("₱" + String.format("%,.0f", land.getPrice()));
                        tvLocation.setText(land.getLocation());
                        tvDescription.setText(land.getDescription());
                        fetchSellerName(sellerId);

                        String imageSource = land.getImageUrl();
                        if (imageSource != null && !imageSource.isEmpty()) {
                            if (imageSource.startsWith("http")) {
                                Glide.with(this).load(imageSource).into(ivLand);
                            } else {
                                try {
                                    if (imageSource.contains(",")) imageSource = imageSource.split(",")[1];
                                    byte[] decodedString = Base64.decode(imageSource, Base64.DEFAULT);
                                    Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                                    ivLand.setImageBitmap(decodedByte);
                                } catch (Exception e) { ivLand.setImageResource(R.drawable.placeholder_land); }
                            }
                        }
                        if (land.latitude != null && land.longitude != null) {
                            setupMap(land.latitude, land.longitude, landTitle);
                        }
                    }
                });
    }

    private void fetchSellerName(String sId) {
        db.collection("users").document(sId).get().addOnSuccessListener(userDoc -> {
            if (userDoc.exists()) {
                sellerName = userDoc.getString("full_name");
                tvDetailSellerName.setText("Owner: " + sellerName);
            }
        });
    }

    private void setupMap(double lat, double lon, String title) {
        map.setMultiTouchControls(true);
        GeoPoint startPoint = new GeoPoint(lat, lon);
        map.getController().setZoom(16.0);
        map.getController().setCenter(startPoint);
        Marker marker = new Marker(map);
        marker.setPosition(startPoint);
        marker.setTitle(title);
        map.getOverlays().add(marker);
        map.invalidate();
    }

    @Override public void onResume() { super.onResume(); map.onResume(); }
    @Override public void onPause() { super.onPause(); map.onPause(); }
}
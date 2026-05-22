package com.example.landlink.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.landlink.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SellerAddLandActivity extends AppCompatActivity {

    private EditText etTitle, etDescription, etLocation, etPrice, etLotSize;
    private Button btnPostLand, btnSelectImage, btnSelectTCT, btnSelectTaxDec;
    private ImageView ivLandImage, ivTCTPreview, ivTaxDecPreview;
    private MapView mapPicker;
    private Marker selectedMarker;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    // Document Vault URIs
    private Uri landUri, tctUri, taxDecUri;
    private Double selectedLat = null;
    private Double selectedLng = null;

    // Tracker for which button was clicked
    private int currentPickerRequest = 0; // 1: Land, 2: TCT, 3: Tax Dec

    private final ActivityResultLauncher<Intent> pickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (currentPickerRequest == 1) {
                        landUri = uri;
                        ivLandImage.setImageURI(uri);
                    } else if (currentPickerRequest == 2) {
                        tctUri = uri;
                        ivTCTPreview.setImageURI(uri);
                        ivTCTPreview.setVisibility(View.VISIBLE);
                    } else if (currentPickerRequest == 3) {
                        taxDecUri = uri;
                        ivTaxDecPreview.setImageURI(uri);
                        ivTaxDecPreview.setVisibility(View.VISIBLE);
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        setContentView(R.layout.activity_seller_add_land);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        initUI();
        setupMap();
        checkComplianceStatus();

        btnSelectImage.setOnClickListener(v -> openPicker(1));
        btnSelectTCT.setOnClickListener(v -> openPicker(2));
        btnSelectTaxDec.setOnClickListener(v -> openPicker(3));

        btnPostLand.setOnClickListener(v -> processAndPost());
    }

    private void openPicker(int type) {
        currentPickerRequest = type;
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        pickerLauncher.launch(Intent.createChooser(intent, "Select Document"));
    }

    private void initUI() {
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etLocation = findViewById(R.id.etLocation);
        etPrice = findViewById(R.id.etPrice);
        etLotSize = findViewById(R.id.etLotSize);
        btnPostLand = findViewById(R.id.btnPostLand);

        btnSelectImage = findViewById(R.id.btnSelectImage);
        btnSelectTCT = findViewById(R.id.btnSelectTCT); // Ensure this ID is in XML
        btnSelectTaxDec = findViewById(R.id.btnSelectTaxDec); // Ensure this ID is in XML

        ivLandImage = findViewById(R.id.ivLandImage);
        ivTCTPreview = findViewById(R.id.ivTCTPreview); // Ensure this ID is in XML
        ivTaxDecPreview = findViewById(R.id.ivTaxDecPreview); // Ensure this ID is in XML

        mapPicker = findViewById(R.id.mapPicker);
    }

    private void setupMap() {
        mapPicker.setMultiTouchControls(true);
        GeoPoint startPoint = new GeoPoint(14.1133, 122.9556);
        mapPicker.getController().setZoom(15.0);
        mapPicker.getController().setCenter(startPoint);

        MapEventsReceiver mReceive = new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                if (selectedMarker != null) mapPicker.getOverlays().remove(selectedMarker);
                selectedMarker = new Marker(mapPicker);
                selectedMarker.setPosition(p);
                selectedMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                selectedMarker.setTitle("Pinned Location");
                mapPicker.getOverlays().add(selectedMarker);
                selectedLat = p.getLatitude();
                selectedLng = p.getLongitude();
                updateAddressFromLatLng(selectedLat, selectedLng);
                mapPicker.invalidate();
                return true;
            }
            @Override public boolean longPressHelper(GeoPoint p) { return false; }
        };
        mapPicker.getOverlays().add(new MapEventsOverlay(mReceive));
    }

    private void updateAddressFromLatLng(double lat, double lng) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                etLocation.setText(addresses.get(0).getAddressLine(0));
            }
        } catch (Exception e) { Log.e("GEO", "Error", e); }
    }

    private void processAndPost() {
        if (landUri == null || tctUri == null || taxDecUri == null) {
            Toast.makeText(this, "Document Vault: Please upload Land Photo, TCT, and Tax Dec", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedLat == null) {
            Toast.makeText(this, "Please pin the location", Toast.LENGTH_SHORT).show();
            return;
        }

        btnPostLand.setEnabled(false);
        btnPostLand.setText("Verifying Documents...");

        // Encode all images to Base64
        String base64Land = encodeImage(landUri);
        String base64TCT = encodeImage(tctUri);
        String base64TaxDec = encodeImage(taxDecUri);

        postLandToFirestore(base64Land, base64TCT, base64TaxDec);
    }

    private String encodeImage(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            // Resize to keep Base64 strings small for Firestore
            Bitmap resized = Bitmap.createScaledBitmap(bitmap, 500, 500, true);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            resized.compress(Bitmap.CompressFormat.JPEG, 60, baos);
            return Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);
        } catch (Exception e) { return null; }
    }

    private void postLandToFirestore(String land, String tct, String tax) {
        try {
            FirebaseUser user = mAuth.getCurrentUser();
            Map<String, Object> landListing = new HashMap<>();
            landListing.put("title", etTitle.getText().toString().trim());
            landListing.put("description", etDescription.getText().toString().trim());
            landListing.put("location", etLocation.getText().toString().trim());
            landListing.put("price", Double.parseDouble(etPrice.getText().toString()));
            landListing.put("lot_size", Double.parseDouble(etLotSize.getText().toString()));
            landListing.put("seller_id", user.getUid());

            // Image URL (Public) and Document Vault (Private)
            landListing.put("imageUrl", land);
            landListing.put("tct_document", tct);
            landListing.put("tax_declaration", tax);

            landListing.put("latitude", selectedLat);
            landListing.put("longitude", selectedLng);
            landListing.put("timestamp", System.currentTimeMillis());

            // STATUS: Pending Verification
            landListing.put("status", "Pending Verification");
            landListing.put("is_verified_listing", false);

            db.collection("land_listings").add(landListing)
                    .addOnSuccessListener(ref -> {
                        Toast.makeText(this, "Listing submitted! Pending Admin Review.", Toast.LENGTH_LONG).show();

                        Intent intent = new Intent(SellerAddLandActivity.this, SellerMainActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        btnPostLand.setEnabled(true);
                        btnPostLand.setText("POST LAND LISTING");
                    });
        } catch (Exception e) {
            btnPostLand.setEnabled(true);
        }
    }

    private void checkComplianceStatus() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;
        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Boolean verified = doc.getBoolean("is_verified_seller");
                        if (verified == null || !verified) {
                            startActivity(new Intent(this, SellerComplianceActivity.class));
                            finish();
                        }
                    }
                });
    }
}
package com.example.landlink.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.util.Base64;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.landlink.R;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SellerEditLandActivity extends AppCompatActivity {

    private static final String TAG = "DEBUG_EDIT";
    private EditText etTitle, etLocation, etPrice, etDescription, etLotSize;
    private ImageView ivLand, ivTCT, ivTaxDec;
    private Button btnUpdate, btnDelete, btnEditLand, btnEditTCT, btnEditTaxDec;
    private ImageButton btnBack;
    private MapView mapEdit;
    private Marker selectedMarker;

    private FirebaseFirestore db;
    private String propertyId;

    private Uri newLandUri, newTctUri, newTaxDecUri;
    private String curLandB64, curTctB64, curTaxB64;
    private Double selectedLat, selectedLng;

    private int pickerType = 0;

    // Executor for background tasks (Geocoder and Image processing)
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<Intent> pickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (pickerType == 1) { newLandUri = uri; ivLand.setImageURI(uri); }
                    else if (pickerType == 2) { newTctUri = uri; ivTCT.setImageURI(uri); }
                    else if (pickerType == 3) { newTaxDecUri = uri; ivTaxDec.setImageURI(uri); }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // OSMDroid configuration
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        setContentView(R.layout.activity_seller_edit_land);

        db = FirebaseFirestore.getInstance();
        propertyId = getIntent().getStringExtra("PROPERTY_ID");

        initUI();
        setupMapInteractions();

        if (propertyId != null) {
            loadData();
        } else {
            Toast.makeText(this, "Error: Listing ID not found", Toast.LENGTH_SHORT).show();
            finish();
        }

        btnBack.setOnClickListener(v -> finish());
        btnEditLand.setOnClickListener(v -> openPicker(1));
        btnEditTCT.setOnClickListener(v -> openPicker(2));
        btnEditTaxDec.setOnClickListener(v -> openPicker(3));
        btnUpdate.setOnClickListener(v -> updateFirestore());
        btnDelete.setOnClickListener(v -> showDeleteConfirmation());
    }

    private void initUI() {
        etTitle = findViewById(R.id.etEditTitle);
        etPrice = findViewById(R.id.etEditPrice);
        etLotSize = findViewById(R.id.etEditLotSize);
        etLocation = findViewById(R.id.etEditLocation);
        etDescription = findViewById(R.id.etEditDescription);
        ivLand = findViewById(R.id.ivEditPreview);
        ivTCT = findViewById(R.id.ivEditTCT);
        ivTaxDec = findViewById(R.id.ivEditTaxDec);
        btnEditLand = findViewById(R.id.btnEditImage);
        btnEditTCT = findViewById(R.id.btnEditTCT);
        btnEditTaxDec = findViewById(R.id.btnEditTaxDec);
        btnUpdate = findViewById(R.id.btnUpdateProperty);
        btnDelete = findViewById(R.id.btnDeleteProperty);
        btnBack = findViewById(R.id.btnBack);
        mapEdit = findViewById(R.id.mapEdit);
    }

    private void setupMapInteractions() {
        mapEdit.setMultiTouchControls(true);
        MapEventsReceiver mReceive = new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                updateMarkerPosition(p);
                return true;
            }
            @Override public boolean longPressHelper(GeoPoint p) { return false; }
        };
        mapEdit.getOverlays().add(new MapEventsOverlay(mReceive));
    }

    private void updateMarkerPosition(GeoPoint p) {
        if (selectedMarker != null) mapEdit.getOverlays().remove(selectedMarker);
        selectedMarker = new Marker(mapEdit);
        selectedMarker.setPosition(p);
        selectedMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mapEdit.getOverlays().add(selectedMarker);

        selectedLat = p.getLatitude();
        selectedLng = p.getLongitude();

        // Run Geocoder in background to prevent ANR
        executor.execute(() -> {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            try {
                List<Address> addresses = geocoder.getFromLocation(p.getLatitude(), p.getLongitude(), 1);
                if (addresses != null && !addresses.isEmpty()) {
                    String addressStr = addresses.get(0).getAddressLine(0);
                    mainHandler.post(() -> etLocation.setText(addressStr));
                }
            } catch (Exception e) {
                Log.e(TAG, "Geocoder error: " + e.getMessage());
            }
        });

        mapEdit.invalidate();
    }

    private void loadData() {
        db.collection("land_listings").document(propertyId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        etTitle.setText(doc.getString("title"));
                        etPrice.setText(String.valueOf(doc.get("price")));
                        etLotSize.setText(String.valueOf(doc.get("lot_size")));
                        etLocation.setText(doc.getString("location"));
                        etDescription.setText(doc.getString("description"));

                        curLandB64 = doc.getString("imageUrl");
                        curTctB64 = doc.getString("tct_document");
                        curTaxB64 = doc.getString("tax_declaration");

                        loadImageSource(curLandB64, ivLand);
                        loadImageSource(curTctB64, ivTCT);
                        loadImageSource(curTaxB64, ivTaxDec);

                        selectedLat = doc.getDouble("latitude");
                        selectedLng = doc.getDouble("longitude");

                        if (selectedLat != null && selectedLng != null) {
                            GeoPoint gp = new GeoPoint(selectedLat, selectedLng);
                            mapEdit.getController().setZoom(17.0);
                            mapEdit.getController().setCenter(gp);
                            updateMarkerPosition(gp);
                        }
                    }
                });
    }

    private void loadImageSource(String source, ImageView view) {
        if (source == null || source.isEmpty()) return;
        if (source.startsWith("http")) {
            Glide.with(this).load(source).placeholder(R.drawable.placeholder_land).into(view);
        } else {
            // Processing Base64 can be heavy, but small resizes (done during upload) help
            Bitmap bmp = decode(source);
            if (bmp != null) view.setImageBitmap(bmp);
        }
    }

    private void updateFirestore() {
        String title = etTitle.getText().toString();
        String price = etPrice.getText().toString();

        if (title.isEmpty() || price.isEmpty()) {
            Toast.makeText(this, "Title and Price required", Toast.LENGTH_SHORT).show();
            return;
        }

        btnUpdate.setEnabled(false);
        btnUpdate.setText("Processing...");

        // Move Image encoding to background thread to prevent ANR
        executor.execute(() -> {
            String land = (newLandUri != null) ? encode(newLandUri) : curLandB64;
            String tct = (newTctUri != null) ? encode(newTctUri) : curTctB64;
            String tax = (newTaxDecUri != null) ? encode(newTaxDecUri) : curTaxB64;

            mainHandler.post(() -> {
                Map<String, Object> map = new HashMap<>();
                map.put("title", title);
                try {
                    map.put("price", Double.parseDouble(price));
                    map.put("lot_size", Double.parseDouble(etLotSize.getText().toString()));
                } catch (Exception ignored) {}

                map.put("location", etLocation.getText().toString());
                map.put("description", etDescription.getText().toString());
                map.put("imageUrl", land);
                map.put("tct_document", tct);
                map.put("tax_declaration", tax);
                map.put("latitude", selectedLat);
                map.put("longitude", selectedLng);
                map.put("status", "Pending Verification");

                db.collection("land_listings").document(propertyId).update(map)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(this, "Updated!", Toast.LENGTH_SHORT).show();
                            finish();
                        })
                        .addOnFailureListener(e -> {
                            btnUpdate.setEnabled(true);
                            btnUpdate.setText("SAVE CHANGES");
                            Toast.makeText(this, "Update failed", Toast.LENGTH_SHORT).show();
                        });
            });
        });
    }

    // --- OSMDroid Lifecycle Support ---
    @Override
    public void onResume() {
        super.onResume();
        mapEdit.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        mapEdit.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown(); // Clean up threads
    }

    // Helper methods
    private void openPicker(int type) {
        pickerType = type;
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        pickerLauncher.launch(intent);
    }

    private String encode(Uri uri) {
        try {
            InputStream is = getContentResolver().openInputStream(uri);
            Bitmap b = BitmapFactory.decodeStream(is);
            // Smaller resize for Firestore safety (Limit is 1MB total per document)
            Bitmap res = Bitmap.createScaledBitmap(b, 500, 500, true);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            res.compress(Bitmap.CompressFormat.JPEG, 70, baos);
            return Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);
        } catch (Exception e) {
            return null;
        }
    }

    private Bitmap decode(String s) {
        try {
            if (s.contains(",")) s = s.substring(s.indexOf(",") + 1);
            byte[] b = Base64.decode(s, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(b, 0, b.length);
        } catch (Exception e) {
            return null;
        }
    }

    private void showDeleteConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Listing")
                .setMessage("Are you sure?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    db.collection("land_listings").document(propertyId).delete()
                            .addOnSuccessListener(aVoid -> finish());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
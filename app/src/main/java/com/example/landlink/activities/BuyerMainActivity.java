package com.example.landlink.activities;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.landlink.R;
import com.example.landlink.adapters.LandAdapter;
import com.example.landlink.adapters.ChatHistoryAdapter;
import com.example.landlink.models.LandListing;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import java.util.*;

public class BuyerMainActivity extends AppCompatActivity implements LandAdapter.OnLandClickListener {

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private FirebaseStorage storage;
    private StorageReference storageRef;

    private RecyclerView rvLand, rvChatHistory;
    private LandAdapter adapter;
    private ChatHistoryAdapter chatHistoryAdapter;
    private DrawerLayout drawerLayout;

    private List<LandListing> allLands = new ArrayList<>();
    private List<LandListing> filteredList = new ArrayList<>();
    private Set<String> favoriteIds = new HashSet<>();
    private List<Map<String, Object>> chatHistoryList = new ArrayList<>();

    private LinearLayout layoutFavorites, layoutMessages, layoutNotifications;
    private View header;
    private BottomNavigationView bottomNav;

    private TextView tvDrawerName, tvDrawerEmail, tvDrawerPhone;
    private ImageView drawerProfileImage;

    // --- FILTER STATES ---
    private String currentSearchText = "";
    private String selectedCategory = "All";
    private String filterLocation = "";
    private double minPrice = 0, maxPrice = Double.MAX_VALUE;
    private double minLotSize = 0, maxLotSize = Double.MAX_VALUE;

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> { if (result.getResultCode() == RESULT_OK && result.getData() != null) uploadImage(result.getData().getData()); }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.parseColor("#2E7D32"));
        }
        setContentView(R.layout.activity_buyer_main);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        storage = FirebaseStorage.getInstance();
        storageRef = storage.getReference();

        if (mAuth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Initialize Views
        drawerLayout = findViewById(R.id.drawer_layout);
        rvLand = findViewById(R.id.rvFeaturedLand);
        rvChatHistory = findViewById(R.id.rvChatHistory);
        layoutFavorites = findViewById(R.id.layoutFavorites);
        layoutMessages = findViewById(R.id.layoutMessages);
        layoutNotifications = findViewById(R.id.layoutNotifications);
        header = findViewById(R.id.header);
        bottomNav = findViewById(R.id.bottomNav);

        tvDrawerName = findViewById(R.id.drawerName);
        tvDrawerEmail = findViewById(R.id.drawerEmail);
        tvDrawerPhone = findViewById(R.id.drawerPhone);
        drawerProfileImage = findViewById(R.id.drawerProfileImage);

        // Update FCM Token for Notifications
        updateFCMToken();

        // Button Listeners
        findViewById(R.id.btnMenu).setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        findViewById(R.id.btnFilter).setOnClickListener(v -> showFilterDialog());
        findViewById(R.id.btnEditProfile).setOnClickListener(v -> showEditDialog());
        findViewById(R.id.btnDrawerLogout).setOnClickListener(v -> showLogoutConfirmationDialog());

        SearchView searchView = findViewById(R.id.searchView);
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String q) { currentSearchText = q; applyFilters(); return false; }
            @Override public boolean onQueryTextChange(String q) { currentSearchText = q; applyFilters(); return false; }
        });

        bottomNav.setOnItemSelectedListener(item -> {
            hideAllScreens();
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                header.setVisibility(View.VISIBLE);
                rvLand.setVisibility(View.VISIBLE);
                applyFilters();
            } else if (id == R.id.nav_favorites) {
                header.setVisibility(View.GONE);
                showFavoritesOnly();
            } else if (id == R.id.nav_notifications) {
                header.setVisibility(View.GONE);
                layoutNotifications.setVisibility(View.VISIBLE);
            } else if (id == R.id.nav_messages) {
                header.setVisibility(View.GONE);
                layoutMessages.setVisibility(View.VISIBLE);
                loadChatHistory();
            }
            return true;
        });

        // Setup Adapters
        rvLand.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new LandAdapter(filteredList, favoriteIds, this);
        rvLand.setAdapter(adapter);

        rvChatHistory.setLayoutManager(new LinearLayoutManager(this));
        chatHistoryAdapter = new ChatHistoryAdapter(chatHistoryList);
        rvChatHistory.setAdapter(chatHistoryAdapter);

        // Load Data
        loadUserFavorites();
        loadAllLandData();
        loadUserProfile();

        // Handle intent if coming from a notification click
        if (getIntent().hasExtra("notif_title")) {
            bottomNav.setSelectedItemId(R.id.nav_notifications);
        }
    }

    private void updateFCMToken() {
        FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token -> {
            if (mAuth.getUid() != null) {
                db.collection("users").document(mAuth.getUid()).update("fcmToken", token);
            }
        });
    }

    @Override
    public void onFlagClick(LandListing l) {
        if (l.documentId == null) return;

        new AlertDialog.Builder(this)
                .setTitle("Report Listing")
                .setMessage("Are you sure you want to flag this property as fake or inaccurate? The Admin will review this report.")
                .setPositiveButton("Report", (dialog, which) -> {
                    db.collection("land_listings").document(l.documentId)
                            .update("isFlagged", true)
                            .addOnSuccessListener(aVoid -> {
                                l.setFlagged(true);
                                adapter.notifyDataSetChanged();
                                Toast.makeText(this, "Listing Reported to Admin.", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> Log.e("FlagError", "Failed: " + e.getMessage()));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            showLogoutConfirmationDialog();
        }
    }

    private void showLogoutConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to Log Out?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    mAuth.signOut();
                    Intent intent = new Intent(BuyerMainActivity.this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void applyFilters() {
        filteredList.clear();
        String searchQ = currentSearchText.toLowerCase().trim();
        String locQ = filterLocation.toLowerCase().trim();

        for (LandListing land : allLands) {
            boolean matchesSearch = searchQ.isEmpty() ||
                    (land.getTitle() != null && land.getTitle().toLowerCase().contains(searchQ)) ||
                    (land.getLocation() != null && land.getLocation().toLowerCase().contains(searchQ));

            boolean matchesCategory = selectedCategory.equals("All") ||
                    (land.getLandType() != null && land.getLandType().equalsIgnoreCase(selectedCategory));

            boolean matchesLocation = locQ.isEmpty() ||
                    (land.getLocation() != null && land.getLocation().toLowerCase().contains(locQ));

            boolean matchesPrice = land.getPrice() >= minPrice && land.getPrice() <= maxPrice;
            boolean matchesLotSize = land.getLot_size() >= minLotSize && land.getLot_size() <= maxLotSize;

            if (matchesSearch && matchesCategory && matchesLocation && matchesPrice && matchesLotSize) {
                filteredList.add(land);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void showFilterDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Filter Properties");
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(50, 40, 50, 10);

        final EditText etLoc = new EditText(this);
        etLoc.setHint("Location (e.g. Cavite)");
        etLoc.setText(filterLocation);
        container.addView(etLoc);

        builder.setView(container);
        builder.setPositiveButton("Apply", (dialog, which) -> {
            filterLocation = etLoc.getText().toString().trim();
            applyFilters();
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void loadChatHistory() {
        String currentUid = mAuth.getUid();
        if (currentUid == null) return;
        db.collection("chats")
                .whereArrayContains("participants", currentUid)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;
                    chatHistoryList.clear();
                    for (DocumentSnapshot doc : value.getDocuments()) {
                        Map<String, Object> data = doc.getData();
                        if (data != null) {
                            data.put("chatId", doc.getId());
                            chatHistoryList.add(data);
                        }
                    }
                    if (chatHistoryAdapter != null) chatHistoryAdapter.notifyDataSetChanged();
                    rvChatHistory.setVisibility(chatHistoryList.isEmpty() ? View.GONE : View.VISIBLE);
                });
    }

    @Override public void onLandClick(LandListing l) {
        Intent intent = new Intent(this, LandDetailActivity.class);
        intent.putExtra("landId", l.documentId);
        startActivity(intent);
    }

    @Override public void onFavoriteToggle(LandListing l, boolean isFav) {
        String uid = mAuth.getUid();
        String id = uid + "_" + l.documentId;
        if (isFav) {
            Map<String, Object> f = new HashMap<>();
            f.put("buyer_id", uid);
            f.put("listing_id", l.documentId);
            db.collection("favorites").document(id).set(f);
        } else { db.collection("favorites").document(id).delete(); }
    }

    private void hideAllScreens() {
        rvLand.setVisibility(View.GONE);
        layoutFavorites.setVisibility(View.GONE);
        layoutMessages.setVisibility(View.GONE);
        layoutNotifications.setVisibility(View.GONE);
    }

    private void loadUserProfile() {
        db.collection("users").document(mAuth.getUid()).addSnapshotListener((doc, e) -> {
            if (doc != null && doc.exists()) {
                tvDrawerName.setText(doc.getString("full_name"));
                tvDrawerEmail.setText(doc.getString("email"));
                tvDrawerPhone.setText(doc.getString("phone"));
                String url = doc.getString("profileImageUrl");
                if (url != null && !url.isEmpty()) Glide.with(this).load(url).circleCrop().into(drawerProfileImage);
            }
        });
    }

    private void loadAllLandData() {
        db.collection("land_listings").whereEqualTo("status", "Active").addSnapshotListener((v, e) -> {
            if (v == null) return;
            allLands.clear();
            for (DocumentSnapshot d : v.getDocuments()) {
                LandListing l = d.toObject(LandListing.class);
                if (l != null) { l.documentId = d.getId(); allLands.add(l); }
            }
            applyFilters();
        });
    }

    private void loadUserFavorites() {
        db.collection("favorites").whereEqualTo("buyer_id", mAuth.getUid()).addSnapshotListener((v, e) -> {
            if (v == null) return;
            favoriteIds.clear();
            for (DocumentSnapshot d : v.getDocuments()) favoriteIds.add(d.getString("listing_id"));
            adapter.notifyDataSetChanged();
        });
    }

    private void showFavoritesOnly() {
        filteredList.clear();
        for (LandListing l : allLands) if (favoriteIds.contains(l.documentId)) filteredList.add(l);
        layoutFavorites.setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
        rvLand.setVisibility(filteredList.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.notifyDataSetChanged();
    }

    private void uploadImage(Uri uri) {
        StorageReference ref = storageRef.child("profile_pics/" + mAuth.getUid() + ".jpg");
        ref.putFile(uri).addOnSuccessListener(t -> ref.getDownloadUrl().addOnSuccessListener(url ->
                db.collection("users").document(mAuth.getUid()).update("profileImageUrl", url.toString())
        ));
    }

    private void showEditDialog() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("Edit Profile");
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(50, 20, 50, 0);
        final EditText n = new EditText(this); n.setText(tvDrawerName.getText());
        final EditText p = new EditText(this); p.setText(tvDrawerPhone.getText());
        l.addView(n); l.addView(p); b.setView(l);
        b.setPositiveButton("Save", (d, w) -> {
            Map<String, Object> up = new HashMap<>();
            up.put("full_name", n.getText().toString());
            up.put("phone", p.getText().toString());
            db.collection("users").document(mAuth.getUid()).update(up);
        });
        b.setNegativeButton("Cancel", null); b.show();
    }
}
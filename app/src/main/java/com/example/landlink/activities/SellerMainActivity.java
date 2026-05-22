package com.example.landlink.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.landlink.R;
import com.example.landlink.adapters.ChatListAdapter;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.ArrayList;
import java.util.List;

public class SellerMainActivity extends AppCompatActivity {

    private TextView tvActiveCount, tvPendingCount;
    private FirebaseFirestore db;
    private String userId;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private RecyclerView rvSellerChats;
    private ChatListAdapter chatAdapter;
    private List<DocumentSnapshot> chatList = new ArrayList<>();

    private static final int NOTIF_PERMISSION_CODE = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_seller_main);

        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getUid();

        if (userId == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // 1. Request Permission for Android 13+
        requestNotificationPermission();

        // 2. Register this device for FCM Notifications
        updateFCMToken();

        Toolbar toolbar = findViewById(R.id.sellerToolbar);
        setSupportActionBar(toolbar);
        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.sellerNav);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, drawerLayout, toolbar,
                R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_profile) {
                startActivity(new Intent(this, SellerProfileActivity.class));
            } else if (id == R.id.nav_notifications_list) {
                Intent intent = new Intent(this, NotificationDisplayActivity.class);
                intent.putExtra("notif_title", "System Notifications");
                intent.putExtra("notif_message", "No property updates and messages this time.");
                startActivity(intent);
            } else if (id == R.id.nav_logout) {
                showLogoutConfirmationDialog();
            }
            drawerLayout.closeDrawers();
            return true;
        });

        tvActiveCount = findViewById(R.id.tvActiveCount);
        tvPendingCount = findViewById(R.id.tvPendingCount);

        tvActiveCount.setOnClickListener(v -> {
            Intent intent = new Intent(this, SellerPropertyListActivity.class);
            intent.putExtra("status_filter", "Active");
            startActivity(intent);
        });

        tvPendingCount.setOnClickListener(v -> {
            Intent intent = new Intent(this, SellerPropertyListActivity.class);
            intent.putExtra("status_filter", "Pending Verification");
            startActivity(intent);
        });

        findViewById(R.id.fabAddProperty).setOnClickListener(v ->
                startActivity(new Intent(this, SellerAddLandActivity.class)));

        rvSellerChats = findViewById(R.id.rvSellerChats);
        rvSellerChats.setLayoutManager(new LinearLayoutManager(this));
        chatAdapter = new ChatListAdapter(chatList);
        rvSellerChats.setAdapter(chatAdapter);

        loadStats();
        loadMessages();
    }

    /**
     * Intercept the physical back button.
     * 1. If the sidebar (drawer) is open, close it.
     * 2. If the drawer is already closed, show the Logout/Exit prompt.
     */
    @Override
    public void onBackPressed() {
        super.onBackPressed();
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            showLogoutConfirmationDialog();
        }
    }

    /**
     * Shows confirmation dialog for Logout/Exit.
     */
    private void showLogoutConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to Log Out?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    Intent intent = new Intent(this, LoginActivity.class);
                    // Ensure the user cannot go back to the dashboard after logging out
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void updateFCMToken() {
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                Log.w("FCM", "Fetching FCM registration token failed", task.getException());
                return;
            }
            String token = task.getResult();
            db.collection("users").document(userId).update("fcmToken", token)
                    .addOnSuccessListener(aVoid -> Log.d("FCM", "Token updated in Firestore"))
                    .addOnFailureListener(e -> Log.e("FCM", "Failed to update token: " + e.getMessage()));
        });
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIF_PERMISSION_CODE);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == NOTIF_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Notifications Enabled", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Notifications Disabled.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void loadStats() {
        db.collection("land_listings").whereEqualTo("seller_id", userId).whereEqualTo("status", "Active")
                .addSnapshotListener((v, e) -> { if (v != null) tvActiveCount.setText("Active Listings: " + v.size()); });
        db.collection("land_listings").whereEqualTo("seller_id", userId).whereEqualTo("status", "Pending Verification")
                .addSnapshotListener((v, e) -> { if (v != null) tvPendingCount.setText("Pending Verification: " + v.size()); });
    }

    private void loadMessages() {
        db.collection("chats")
                .whereArrayContains("participants", userId)
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING) // ORDER BY NEWEST
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        android.util.Log.e("ChatList", "Error: " + error.getMessage());
                        return;
                    }
                    if (value != null) {
                        chatList.clear();
                        chatList.addAll(value.getDocuments());
                        chatAdapter.notifyDataSetChanged();
                    }
                });
    }
}
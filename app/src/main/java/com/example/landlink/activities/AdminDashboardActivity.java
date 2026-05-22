package com.example.landlink.activities;import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.landlink.R;
import com.example.landlink.adapters.AdminReportAdapter;
import com.example.landlink.adapters.AdminReviewAdapter;
import com.example.landlink.adapters.AdminUserAdapter;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.property.UnitValue;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminDashboardActivity extends AppCompatActivity {

    private RecyclerView rvMain;
    private AdminReviewAdapter landAdapter;
    private AdminUserAdapter userAdapter;
    private AdminReportAdapter reportAdapter;

    private List<DocumentSnapshot> landList = new ArrayList<>();
    private List<DocumentSnapshot> userList = new ArrayList<>();
    private List<File> reportFiles = new ArrayList<>();

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private ListenerRegistration listListener;

    private TextView tvActiveCount, tvPendingCount, tvFlaggedCount, tvRejectedCount, tvListHeader;
    private CardView cardActive, cardPending, cardFlagged, cardRejected;
    private View scrollStats;
    private ExtendedFloatingActionButton btnGenerateReport;
    private BottomNavigationView bottomNav;
    private ImageButton btnLogout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        initUI();
        loadDashboardStats();

        // Default: Show Pending Listings
        loadListData("Pending Verification", "Pending Verification Tasks");
    }

    private void initUI() {
        tvActiveCount = findViewById(R.id.tvActiveCount);
        tvPendingCount = findViewById(R.id.tvPendingCount);
        tvFlaggedCount = findViewById(R.id.tvFlaggedCount);
        tvRejectedCount = findViewById(R.id.tvRejectedCount);
        tvListHeader = findViewById(R.id.tvListHeader);
        scrollStats = findViewById(R.id.scrollStats);
        btnGenerateReport = findViewById(R.id.btnGenerateReport);
        bottomNav = findViewById(R.id.adminBottomNav);
        btnLogout = findViewById(R.id.btnLogoutAdmin);

        cardActive = findViewById(R.id.cardActive);
        cardPending = findViewById(R.id.cardPending);
        cardFlagged = findViewById(R.id.cardFlagged);
        cardRejected = findViewById(R.id.cardRejected);

        rvMain = findViewById(R.id.rvPendingLands);
        rvMain.setLayoutManager(new LinearLayoutManager(this));

        landAdapter = new AdminReviewAdapter(landList);
        userAdapter = new AdminUserAdapter(userList);
        reportAdapter = new AdminReportAdapter(reportFiles);

        rvMain.setAdapter(landAdapter);

        // Logout Button Click
        btnLogout.setOnClickListener(v -> showLogoutDialog());

        cardPending.setOnClickListener(v -> loadListData("Pending Verification", "Pending Verification Tasks"));
        cardActive.setOnClickListener(v -> loadListData("Active", "Accepted Listings"));
        cardRejected.setOnClickListener(v -> loadListData("Rejected", "Rejected Listings"));
        cardFlagged.setOnClickListener(v -> loadFlaggedData());

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            btnGenerateReport.setVisibility(View.GONE);

            if (id == R.id.admin_home) {
                scrollStats.setVisibility(View.VISIBLE);
                tvListHeader.setVisibility(View.VISIBLE);
                rvMain.setAdapter(landAdapter);
                loadListData("Pending Verification", "Pending Verification Tasks");
                return true;
            } else if (id == R.id.admin_users) {
                scrollStats.setVisibility(View.GONE);
                tvListHeader.setText("User Management");
                rvMain.setAdapter(userAdapter);
                loadUsersData();
                return true;
            } else if (id == R.id.admin_reports) {
                scrollStats.setVisibility(View.GONE);
                tvListHeader.setText("Generated Report History");
                btnGenerateReport.setVisibility(View.VISIBLE);
                rvMain.setAdapter(reportAdapter);
                loadReportsData();
                return true;
            }
            return false;
        });

        btnGenerateReport.setOnClickListener(v -> generatePDFReport());
    }

    // Intercept Back Button
    @Override
    public void onBackPressed() {
        showLogoutDialog();
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to Log Out?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    mAuth.signOut();
                    Intent intent = new Intent(AdminDashboardActivity.this, LoginActivity.class);
                    // Clear the task stack so the admin cannot go back into the dashboard
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("No", null)
                .show();
    }

    public void sendStatusNotification(String sellerId, String landTitle, String status) {
        Map<String, Object> notification = new HashMap<>();
        notification.put("sellerId", sellerId);
        notification.put("isRead", false);
        notification.put("timestamp", Timestamp.now());

        if ("Active".equals(status)) {
            notification.put("title", "Property Approved!");
            notification.put("message", "Great news! Your listing '" + landTitle + "' has been approved and is now Active.");
        } else if ("Rejected".equals(status)) {
            notification.put("title", "Property Rejected");
            notification.put("message", "Your listing '" + landTitle + "' was rejected. Please check your property details.");
        }

        db.collection("notifications").add(notification)
                .addOnSuccessListener(doc -> Log.d("AdminNotif", "Notification document created"))
                .addOnFailureListener(e -> Log.e("AdminNotif", "Error: " + e.getMessage()));
    }

    private void generatePDFReport() {
        String active = tvActiveCount.getText().toString();
        String pending = tvPendingCount.getText().toString();
        String flagged = tvFlaggedCount.getText().toString();
        String rejected = tvRejectedCount.getText().toString();

        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String fileName = "LandLink_Report_" + timeStamp + ".pdf";

        File reportFile = new File(getExternalCacheDir(), fileName);

        try {
            PdfWriter writer = new PdfWriter(new FileOutputStream(reportFile));
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            document.add(new Paragraph("LandLink System Summary").setBold().setFontSize(22));
            document.add(new Paragraph("Generated: " + new SimpleDateFormat("MMMM dd, yyyy HH:mm", Locale.getDefault()).format(new Date())));
            document.add(new Paragraph("\nAdministrative Summary Table:").setBold());

            Table table = new Table(UnitValue.createPercentArray(new float[]{3, 1})).useAllAvailableWidth();
            table.addHeaderCell("Category");
            table.addHeaderCell("Total Count");

            table.addCell("Active Land Listings"); table.addCell(active);
            table.addCell("Pending Verifications"); table.addCell(pending);
            table.addCell("Flagged Items"); table.addCell(flagged);
            table.addCell("Rejected Listings"); table.addCell(rejected);

            document.add(table);
            document.close();

            Toast.makeText(this, "New Report Generated", Toast.LENGTH_SHORT).show();
            loadReportsData();

            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", reportFile);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Open New Report"));

        } catch (Exception e) {
            Log.e("PDF_ERROR", "Error: " + e.getMessage());
            Toast.makeText(this, "Export Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void loadListData(String status, String headerTitle) {
        tvListHeader.setText(headerTitle);
        if (listListener != null) listListener.remove();

        listListener = db.collection("land_listings")
                .whereEqualTo("status", status)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        landList.clear();
                        landList.addAll(value.getDocuments());
                        landAdapter.notifyDataSetChanged();
                    }
                });
    }

    private void loadUsersData() {
        if (listListener != null) listListener.remove();

        listListener = db.collection("users")
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        userList.clear();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            String role = doc.getString("role");
                            if (role != null && !role.equalsIgnoreCase("Admin")) {
                                userList.add(doc);
                            }
                        }
                        userAdapter.notifyDataSetChanged();
                    }
                });
    }

    private void loadReportsData() {
        reportFiles.clear();
        File folder = getExternalCacheDir();
        if (folder != null && folder.exists()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.getName().endsWith(".pdf")) reportFiles.add(file);
                }
            }
        }
        Collections.sort(reportFiles, (f1, f2) -> Long.compare(f2.lastModified(), f1.lastModified()));
        reportAdapter.notifyDataSetChanged();
    }

    private void loadFlaggedData() {
        tvListHeader.setText("Flagged for Review");
        if (listListener != null) listListener.remove();
        listListener = db.collection("land_listings")
                .whereEqualTo("isFlagged", true)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        landList.clear();
                        landList.addAll(value.getDocuments());
                        landAdapter.notifyDataSetChanged();
                    }
                });
    }

    private void loadDashboardStats() {
        db.collection("land_listings").addSnapshotListener((value, e) -> {
            if (e != null || value == null) return;
            int a=0, p=0, r=0, f=0;
            for (DocumentSnapshot d : value) {
                String s = d.getString("status");
                if ("Active".equals(s)) a++;
                else if ("Rejected".equals(s)) r++;
                else if ("Pending Verification".equals(s)) p++;
                if (Boolean.TRUE.equals(d.getBoolean("isFlagged"))) f++;
            }
            tvActiveCount.setText(String.valueOf(a));
            tvPendingCount.setText(String.valueOf(p));
            tvRejectedCount.setText(String.valueOf(r));
            tvFlaggedCount.setText(String.valueOf(f));
        });
    }

    @Override
    protected void onDestroy() {
        if (listListener != null) listListener.remove();
        super.onDestroy();
    }
}
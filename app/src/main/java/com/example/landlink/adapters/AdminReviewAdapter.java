package com.example.landlink.adapters;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.landlink.R;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class AdminReviewAdapter extends RecyclerView.Adapter<AdminReviewAdapter.ViewHolder> {

    private List<DocumentSnapshot> list;
    private FirebaseFirestore db = FirebaseFirestore.getInstance();

    public AdminReviewAdapter(List<DocumentSnapshot> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_review, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DocumentSnapshot doc = list.get(position);
        if (doc == null) return;

        String status = doc.getString("status");
        boolean isFlagged = Boolean.TRUE.equals(doc.getBoolean("isFlagged"));

        holder.tvTitle.setText(doc.getString("title"));
        holder.tvLocation.setText(doc.getString("location"));

        // Thumbnails for documents
        String tctBase64 = doc.getString("tct_document");
        String taxBase64 = doc.getString("tax_declaration");
        loadSafeImage(holder.itemView.getContext(), tctBase64, holder.ivTCT);
        loadSafeImage(holder.itemView.getContext(), taxBase64, holder.ivTax);

        // Click to view full details
        holder.itemView.setOnClickListener(v -> showFullDetailDialog(v.getContext(), doc));

        // Quick actions buttons
        if ("Pending Verification".equals(status) || isFlagged) {
            holder.btnApprove.setVisibility(View.VISIBLE);
            holder.btnReject.setVisibility(View.VISIBLE);
        } else {
            holder.btnApprove.setVisibility(View.GONE);
            holder.btnReject.setVisibility(View.GONE);
        }

        holder.btnApprove.setOnClickListener(v -> updateLandStatus(doc, "Active", v.getContext()));
        holder.btnReject.setOnClickListener(v -> showRejectDialog(v.getContext(), doc));
    }

    private void showFullDetailDialog(Context context, DocumentSnapshot doc) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context, android.R.style.Theme_Light_NoTitleBar_Fullscreen);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_admin_land_details, null);

        // Bind Views
        ImageView ivMain = view.findViewById(R.id.ivDetailLandImage);
        TextView tvTitle = view.findViewById(R.id.tvDetailTitle);
        TextView tvSeller = view.findViewById(R.id.tvDetailSellerName);
        TextView tvPrice = view.findViewById(R.id.tvDetailPrice);
        TextView tvSize = view.findViewById(R.id.tvDetailSize);
        TextView tvLocation = view.findViewById(R.id.tvDetailLocation);
        TextView tvDescription = view.findViewById(R.id.tvDetailDescription);
        ImageView ivTct = view.findViewById(R.id.ivDetailTct);
        ImageView ivTax = view.findViewById(R.id.ivDetailTax);
        Button btnClose = view.findViewById(R.id.btnDetailClose);

        // Set Data from Firestore document
        tvTitle.setText(doc.getString("title"));
        tvPrice.setText("Price: ₱" + doc.get("price"));
        tvSize.setText("Size: " + doc.get("lot_size") + " sqm");
        tvLocation.setText("Location: " + doc.getString("location"));
        tvDescription.setText(doc.getString("description"));

        // Load Main Property Image
        String mainImageUrl = doc.getString("imageUrl");
        Glide.with(context).load(mainImageUrl).placeholder(R.drawable.ic_menu_gallery).into(ivMain);

        // Load Documents into the detail view
        String tctBase64 = doc.getString("tct_document");
        String taxBase64 = doc.getString("tax_declaration");
        loadSafeImage(context, tctBase64, ivTct);
        loadSafeImage(context, taxBase64, ivTax);

        // Fetch Seller Name from "users" collection
        String sellerId = doc.getString("seller_id");
        if (sellerId != null) {
            db.collection("users").document(sellerId).get().addOnSuccessListener(userDoc -> {
                if (userDoc.exists()) {
                    tvSeller.setText("Seller: " + userDoc.getString("full_name"));
                }
            });
        }

        AlertDialog dialog = builder.setView(view).create();
        btnClose.setOnClickListener(v -> dialog.dismiss());

        // Zoom logic for documents inside the detail view
        ivTct.setOnClickListener(v -> showZoomDialog(context, tctBase64, "TCT Document"));
        ivTax.setOnClickListener(v -> showZoomDialog(context, taxBase64, "Tax Declaration"));

        dialog.show();
    }

    // Reuse your existing Zoom logic
    private void showZoomDialog(Context context, String base64, String title) {
        if (base64 == null || base64.isEmpty()) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_zoom_image, null);
        ImageView ivLarge = dialogView.findViewById(R.id.ivZoomLarge);
        TextView tvLabel = dialogView.findViewById(R.id.tvZoomLabel);
        Button btnClose = dialogView.findViewById(R.id.btnZoomClose);
        tvLabel.setText(title);
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            Glide.with(context).asBitmap().load(bytes).into(ivLarge);
        } catch (Exception e) { e.printStackTrace(); }
        AlertDialog dialog = builder.setView(dialogView).create();
        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void loadSafeImage(Context context, String base64, ImageView iv) {
        if (base64 == null || base64.isEmpty()) {
            iv.setImageResource(android.R.drawable.ic_menu_gallery);
            return;
        }
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            Glide.with(context).asBitmap().load(bytes).into(iv);
        } catch (Exception e) {
            iv.setImageResource(android.R.drawable.ic_menu_report_image);
        }
    }

    private void updateLandStatus(DocumentSnapshot doc, String status, Context context) {
        doc.getReference().update(
                "status", status,
                "is_verified_listing", status.equals("Active"),
                "isFlagged", false
        ).addOnSuccessListener(aVoid -> Toast.makeText(context, "Listing " + status, Toast.LENGTH_SHORT).show());
    }

    private void showRejectDialog(Context context, DocumentSnapshot doc) {
        EditText input = new EditText(context);
        input.setHint("Enter reason for rejection");
        new AlertDialog.Builder(context)
                .setTitle("Reject Listing")
                .setView(input)
                .setPositiveButton("Reject", (d, w) -> {
                    String reason = input.getText().toString();
                    doc.getReference().update("status", "Rejected", "rejectionReason", reason);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public int getItemCount() { return list.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvLocation;
        ImageView ivTCT, ivTax;
        Button btnApprove, btnReject;
        public ViewHolder(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvReviewTitle);
            tvLocation = v.findViewById(R.id.tvReviewLocation);
            ivTCT = v.findViewById(R.id.ivReviewTCT);
            ivTax = v.findViewById(R.id.ivReviewTax);
            btnApprove = v.findViewById(R.id.btnApprove);
            btnReject = v.findViewById(R.id.btnReject);
        }
    }
}

package com.example.landlink.adapters;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.landlink.R;
import com.example.landlink.models.LandListing;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.List;
import java.util.Set;

public class LandAdapter extends RecyclerView.Adapter<LandAdapter.ViewHolder> {
    private List<LandListing> landList;
    private OnLandClickListener listener;
    private Set<String> favoriteIds;

    public interface OnLandClickListener {
        void onLandClick(LandListing land);
        void onFavoriteToggle(LandListing land, boolean isFavorite);
        void onFlagClick(LandListing land); // ADDED THIS
    }

    public LandAdapter(List<LandListing> landList, Set<String> favoriteIds, OnLandClickListener listener) {
        this.landList = landList;
        this.favoriteIds = favoriteIds;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_land_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LandListing land = landList.get(position);

        holder.title.setText(land.getTitle());
        holder.price.setText("₱" + String.format("%,.0f", land.getPrice()));

        // --- FETCH FULL NAME FROM USERS COLLECTION ---
        holder.tvSellerName.setText("Loading...");
        if (land.getSeller_id() != null) {
            FirebaseFirestore.getInstance().collection("users")
                    .document(land.getSeller_id())
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String fullName = documentSnapshot.getString("full_name");
                            holder.tvSellerName.setText(fullName != null ? fullName : "Unknown Seller");
                        } else {
                            holder.tvSellerName.setText("Unknown Seller");
                        }
                    })
                    .addOnFailureListener(e -> holder.tvSellerName.setText("Seller info error"));
        }

        // --- IMAGE LOADING ---
        String imageSource = land.getImageUrl();
        if (imageSource != null && !imageSource.isEmpty()) {
            if (imageSource.startsWith("http")) {
                Glide.with(holder.itemView.getContext())
                        .load(imageSource)
                        .placeholder(R.drawable.placeholder_land)
                        .into(holder.image);
            } else {
                try {
                    String pureBase64 = imageSource.contains(",") ? imageSource.split(",")[1] : imageSource;
                    byte[] decodedString = Base64.decode(pureBase64, Base64.DEFAULT);
                    Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                    holder.image.setImageBitmap(decodedByte);
                } catch (Exception e) {
                    holder.image.setImageResource(R.drawable.placeholder_land);
                }
            }
        }

        // --- FAVORITE TOGGLE ---
        boolean isFav = (land.documentId != null) && favoriteIds.contains(land.documentId);
        if (isFav) {
            holder.btnFavorite.setImageResource(R.drawable.ic_heart_red);
            holder.btnFavorite.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.holo_red_dark));
        } else {
            holder.btnFavorite.setImageResource(R.drawable.ic_heart_outline);
            holder.btnFavorite.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.white));
        }

        // --- FLAG / REPORT BUTTON LOGIC ---
        // If the listing is already flagged, you might want to change the icon color
        if (land.isFlagged()) {
            holder.btnFlag.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.holo_orange_dark));
        } else {
            holder.btnFlag.setColorFilter(null);
        }

        // --- CLICK LISTENERS ---
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onLandClick(land);
        });

        holder.btnFavorite.setOnClickListener(v -> {
            if (land.documentId == null) return;
            boolean currentlyFav = favoriteIds.contains(land.documentId);
            if (currentlyFav) favoriteIds.remove(land.documentId);
            else favoriteIds.add(land.documentId);
            notifyItemChanged(position);
            listener.onFavoriteToggle(land, !currentlyFav);
        });

        // ADDED: Flag Button Listener
        holder.btnFlag.setOnClickListener(v -> {
            if (listener != null) listener.onFlagClick(land);
        });
    }

    @Override
    public int getItemCount() { return landList.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, price, tvSellerName;
        ImageView image;
        ImageButton btnFavorite, btnFlag; // ADDED btnFlag

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tvTitle);
            price = itemView.findViewById(R.id.tvPrice);
            tvSellerName = itemView.findViewById(R.id.tvSellerName);
            image = itemView.findViewById(R.id.ivLand);
            btnFavorite = itemView.findViewById(R.id.btnFavoriteItem);
            btnFlag = itemView.findViewById(R.id.btnFlag); // Ensure this ID exists in item_land_card.xml

            itemView.setClickable(true);
            itemView.setFocusable(true);
        }
    }
}

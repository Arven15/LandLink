package com.example.landlink.adapters;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.landlink.R;
import com.example.landlink.activities.SellerEditLandActivity;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.List;

public class PropertyAdapter extends RecyclerView.Adapter<PropertyAdapter.ViewHolder> {
    private Context context;
    private List<DocumentSnapshot> list;

    public PropertyAdapter(Context context, List<DocumentSnapshot> list) {
        this.context = context;
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(context).inflate(R.layout.item_property, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DocumentSnapshot doc = list.get(position);

        // Display basic info
        holder.tvTitle.setText(doc.getString("title"));
        holder.tvLocation.setText(doc.getString("location"));
        holder.tvPrice.setText("₱ " + doc.get("price"));

        // Set Click Listener to open Edit/Delete Activity
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, SellerEditLandActivity.class);

            // Pass the Firestore Document ID to the Edit Activity
            intent.putExtra("PROPERTY_ID", doc.getId());

            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvLocation, tvPrice;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvPropertyTitle);
            tvLocation = itemView.findViewById(R.id.tvPropertyLocation);
            tvPrice = itemView.findViewById(R.id.tvPropertyPrice);
        }
    }
}
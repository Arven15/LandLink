package com.example.landlink.adapters;

import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.landlink.R;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.List;

public class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.ViewHolder> {
    private List<DocumentSnapshot> list;

    public AdminUserAdapter(List<DocumentSnapshot> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_user, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DocumentSnapshot doc = list.get(position);
        String fullName = doc.getString("full_name");

        holder.tvName.setText(fullName);
        holder.tvEmail.setText(doc.getString("email"));
        holder.tvRole.setText(doc.getString("role"));

        // CONFIRMATION AND PERMANENT DELETE LOGIC
        holder.btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(v.getContext())
                    .setTitle("Delete User")
                    .setMessage("Are you sure you want to permanently delete " + fullName + "? This action cannot be undone.")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        // This performs the permanent deletion in Firestore
                        doc.getReference().delete()
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(v.getContext(), "User deleted successfully", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> {
                                    // This will trigger if your Firebase Rules "deny" the delete
                                    Toast.makeText(v.getContext(), "Permission Denied: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                });
                    })
                    .setNegativeButton("Cancel", null)
                    .setIcon(android.R.drawable.ic_dialog_alert)
                    .show();
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvEmail, tvRole;
        Button btnDelete;
        public ViewHolder(@NonNull View v) {
            super(v);
            tvName = v.findViewById(R.id.tvUserName);
            tvEmail = v.findViewById(R.id.tvUserEmail);
            tvRole = v.findViewById(R.id.tvUserRole);
            btnDelete = v.findViewById(R.id.btnDeleteUser);
        }
    }
}

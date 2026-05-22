package com.example.landlink.adapters;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.RecyclerView;
import com.example.landlink.R;
import java.io.File;
import java.util.List;

public class AdminReportAdapter extends RecyclerView.Adapter<AdminReportAdapter.ViewHolder> {
    private List<File> reportFiles;

    public AdminReportAdapter(List<File> reportFiles) {
        this.reportFiles = reportFiles;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        File file = reportFiles.get(position);
        holder.tvName.setText(file.getName());
        holder.tvDate.setText("Generated: " + new java.util.Date(file.lastModified()).toString());

        holder.itemView.setOnClickListener(v -> {
            Context context = v.getContext();
            Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".provider", file);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(Intent.createChooser(intent, "Open Report"));
        });
    }

    @Override
    public int getItemCount() { return reportFiles.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvDate;
        public ViewHolder(@NonNull View v) {
            super(v);
            tvName = v.findViewById(android.R.id.text1);
            tvDate = v.findViewById(android.R.id.text2);
        }
    }
}
package com.example.landlink.adapters;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.landlink.R;
import com.example.landlink.activities.ChatActivity;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.List;
import java.util.Map;

public class ChatHistoryAdapter extends RecyclerView.Adapter<ChatHistoryAdapter.ViewHolder> {

    private List<Map<String, Object>> chatList;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public ChatHistoryAdapter(List<Map<String, Object>> chatList) {
        this.chatList = chatList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map<String, Object> chat = chatList.get(position);

        final String chatId = (String) chat.get("chatId");
        String sellerName = (String) chat.get("sellerName");
        String lastMsg = (String) chat.get("lastMessage");
        String sellerId = (String) chat.get("sellerId");
        String landTitle = (String) chat.get("landTitle");

        holder.tvName.setText(sellerName != null ? sellerName : "Unknown Seller");
        holder.tvMessage.setText(lastMsg != null ? lastMsg : "No messages yet");

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), ChatActivity.class);
            intent.putExtra("sellerId", sellerId);
            intent.putExtra("sellerName", sellerName);
            intent.putExtra("landTitle", landTitle);
            v.getContext().startActivity(intent);
        });

        // 3-dot Menu
        holder.btnMenu.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(v.getContext(), holder.btnMenu);
            popup.getMenu().add("Delete Chat");
            popup.setOnMenuItemClickListener(item -> {
                if (item.getTitle().equals("Delete Chat")) {
                    confirmDeletion(v.getContext(), chatId, holder.getAdapterPosition());
                }
                return true;
            });
            popup.show();
        });
    }

    private void confirmDeletion(Context context, String chatId, int position) {
        if (chatId == null) return;

        new AlertDialog.Builder(context)
                .setTitle("Delete Conversation")
                .setMessage("This will permanently delete all messages for both you and the other party. Proceed?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    deleteChatAndMessages(context, chatId, position);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Deletes the messages sub-collection and the parent chat document.
     */
    private void deleteChatAndMessages(Context context, String chatId, int position) {
        // 1. Get all messages in the sub-collection
        db.collection("chats").document(chatId).collection("messages")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    WriteBatch batch = db.batch();

                    // 2. Add each message deletion to the batch
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        batch.delete(doc.getReference());
                    }

                    // 3. Add the parent chat document deletion to the batch
                    batch.delete(db.collection("chats").document(chatId));

                    // 4. Commit the batch
                    batch.commit().addOnSuccessListener(aVoid -> {
                        // Successfully deleted from Firebase, now update UI
                        if (position != RecyclerView.NO_POSITION && position < chatList.size()) {
                            chatList.remove(position);
                            notifyItemRemoved(position);
                            notifyItemRangeChanged(position, chatList.size());
                        }
                        Toast.makeText(context, "Conversation permanently deleted", Toast.LENGTH_SHORT).show();
                    }).addOnFailureListener(e -> {
                        Toast.makeText(context, "Failed to delete: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(context, "Error accessing messages: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public int getItemCount() {
        return chatList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvMessage;
        ImageButton btnMenu;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvName);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            btnMenu = itemView.findViewById(R.id.btnMenu);
        }
    }
}

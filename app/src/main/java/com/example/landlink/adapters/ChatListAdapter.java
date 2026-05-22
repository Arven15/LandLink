package com.example.landlink.adapters;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.landlink.activities.SellerChatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.List;

public class ChatListAdapter extends RecyclerView.Adapter<ChatListAdapter.ViewHolder> {

    private final List<DocumentSnapshot> chatList;
    private final String currentUserId;
    private final FirebaseFirestore db; // Added Firestore instance

    public ChatListAdapter(List<DocumentSnapshot> chatList) {
        this.chatList = chatList;
        this.currentUserId = FirebaseAuth.getInstance().getUid();
        this.db = FirebaseFirestore.getInstance();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DocumentSnapshot doc = chatList.get(position);

        String lastMsg = doc.getString("lastMessage");
        holder.text2.setText(lastMsg != null ? lastMsg : "No messages yet");

        // 1. Identify the OTHER user (the Buyer)
        List<String> participants = (List<String>) doc.get("participants");
        String otherUserId = "";
        if (participants != null && participants.size() >= 2) {
            otherUserId = participants.get(0).equals(currentUserId) ? participants.get(1) : participants.get(0);
        }

        // 2. Fetch the Buyer's Full Name from the 'users' collection
        if (!otherUserId.isEmpty()) {
            final String finalOtherId = otherUserId; // Needed for the click listener
            db.collection("users").document(otherUserId).get().addOnSuccessListener(userDoc -> {
                if (userDoc.exists()) {
                    String fullName = userDoc.getString("full_name");
                    holder.text1.setText(fullName != null ? fullName : "Unknown Buyer");
                } else {
                    holder.text1.setText("Unknown Buyer");
                }
            });

            // 3. Set Click Listener to open chat
            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(v.getContext(), SellerChatActivity.class);
                intent.putExtra("chatId", doc.getId());
                intent.putExtra("otherUserId", finalOtherId);
                v.getContext().startActivity(intent);
            });
        }
    }

    @Override
    public int getItemCount() {
        return chatList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView text1, text2;
        public ViewHolder(@NonNull View v) {
            super(v);
            text1 = v.findViewById(android.R.id.text1);
            text2 = v.findViewById(android.R.id.text2);
        }
    }
}
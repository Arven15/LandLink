package com.example.landlink.adapters;

import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.landlink.R;
import com.example.landlink.models.ChatMessage;
import com.google.firebase.auth.FirebaseAuth;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {
    private List<ChatMessage> messages;
    private String currentUserId = FirebaseAuth.getInstance().getUid();

    public ChatAdapter(List<ChatMessage> messages) { this.messages = messages; }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_bubble, parent, false);
        return new ChatViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatMessage msg = messages.get(position);
        holder.text.setText(msg.text);

        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) holder.bubble.getLayoutParams();

        // ALIGNMENT LOGIC: Buyer (Current User) on LEFT, Seller on RIGHT
        if (msg.senderId != null && msg.senderId.equals(currentUserId)) {
            // ME (Buyer) - Align START (Left)
            params.gravity = Gravity.START;
            holder.bubble.setBackgroundResource(R.drawable.bg_bubble_buyer);
        } else {
            // SELLER - Align END (Right)
            params.gravity = Gravity.END;
            holder.bubble.setBackgroundResource(R.drawable.bg_bubble_seller);
        }

        holder.bubble.setLayoutParams(params);
    }

    @Override
    public int getItemCount() { return messages.size(); }

    static class ChatViewHolder extends RecyclerView.ViewHolder {
        TextView text;
        LinearLayout bubble;
        ChatViewHolder(View v) {
            super(v);
            text = v.findViewById(R.id.tvMessageText);
            bubble = v.findViewById(R.id.bubbleLayout);
        }
    }
}

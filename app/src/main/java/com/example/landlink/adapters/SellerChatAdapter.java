package com.example.landlink.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.landlink.R;
import com.example.landlink.models.UniversalMessage;
import java.util.List;

public class SellerChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final List<UniversalMessage> messageList;
    private final String currentUserId;
    private static final int TYPE_SENT = 1;
    private static final int TYPE_RECEIVED = 2;

    public SellerChatAdapter(List<UniversalMessage> messageList, String currentUserId) {
        this.messageList = messageList;
        this.currentUserId = currentUserId;
    }

    @Override
    public int getItemViewType(int position) {
        return messageList.get(position).senderId.equals(currentUserId) ? TYPE_SENT : TYPE_RECEIVED;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_SENT) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_sent, parent, false);
            return new SentViewHolder(v);
        } else {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_received, parent, false);
            return new ReceivedViewHolder(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        UniversalMessage msg = messageList.get(position);
        if (holder instanceof SentViewHolder) {
            ((SentViewHolder) holder).tvMessage.setText(msg.text);
        } else {
            ReceivedViewHolder rvh = (ReceivedViewHolder) holder;
            rvh.tvMessage.setText(msg.text);
            // Display Role Label (Admin/Buyer)
            if (msg.senderRole != null) {
                rvh.tvRoleLabel.setVisibility(View.VISIBLE);
                rvh.tvRoleLabel.setText(msg.senderRole.toUpperCase());
            }
        }
    }

    @Override
    public int getItemCount() { return messageList.size(); }

    static class SentViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessage;
        SentViewHolder(View v) { super(v); tvMessage = v.findViewById(R.id.tvSentMessage); }
    }

    static class ReceivedViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessage, tvRoleLabel;
        ReceivedViewHolder(View v) {
            super(v);
            tvMessage = v.findViewById(R.id.tvReceivedMessage);
            tvRoleLabel = v.findViewById(R.id.tvRoleLabel);
        }
    }
}
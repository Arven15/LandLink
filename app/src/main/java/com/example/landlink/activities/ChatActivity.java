package com.example.landlink.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.landlink.R;
import com.example.landlink.adapters.ChatAdapter;
import com.example.landlink.models.ChatMessage;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import java.util.*;

public class ChatActivity extends AppCompatActivity {

    private String sellerId, sellerName, landTitle, buyerId, chatId;
    private FirebaseFirestore db;
    private RecyclerView rvMessages;
    private ChatAdapter adapter;
    private List<ChatMessage> messageList;
    private EditText etMessage;
    private ImageView ivSellerProfile;
    private TextView tvSellerName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        db = FirebaseFirestore.getInstance();
        buyerId = FirebaseAuth.getInstance().getUid();

        // Data from Intent
        sellerId = getIntent().getStringExtra("sellerId");
        sellerName = getIntent().getStringExtra("sellerName");
        landTitle = getIntent().getStringExtra("landTitle");

        // Unique Chat ID
        String[] ids = {buyerId, sellerId};
        Arrays.sort(ids);
        chatId = ids[0] + "_" + ids[1];

        // Header Views
        ivSellerProfile = findViewById(R.id.chatSellerImage);
        tvSellerName = findViewById(R.id.tvChatSellerName);
        tvSellerName.setText(sellerName != null ? sellerName : "Seller");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Chat Views
        etMessage = findViewById(R.id.etMessage);
        rvMessages = findViewById(R.id.rvMessages);

        messageList = new ArrayList<>();
        adapter = new ChatAdapter(messageList);
        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        rvMessages.setAdapter(adapter);

        findViewById(R.id.btnSend).setOnClickListener(v -> sendMessage());

        loadSellerHeader();
        listenForMessages();
    }

    private void loadSellerHeader() {
        db.collection("users").document(sellerId).get().addOnSuccessListener(doc -> {
            String url = doc.getString("profileImageUrl");
            if (url != null && !url.isEmpty()) {
                Glide.with(this).load(url).circleCrop().into(ivSellerProfile);
            }
        });
    }

    private void sendMessage() {
        String text = etMessage.getText().toString().trim();
        if (text.isEmpty()) return;

        long time = System.currentTimeMillis();
        ChatMessage msg = new ChatMessage(buyerId, text, time);

        // 1. Add to messages sub-collection
        db.collection("chats").document(chatId).collection("messages").add(msg);

        // 2. Update Chat Metadata (for the Messenger list)
        Map<String, Object> meta = new HashMap<>();
        meta.put("lastMessage", text);
        meta.put("timestamp", time);
        meta.put("participants", Arrays.asList(buyerId, sellerId));
        meta.put("sellerName", sellerName);
        meta.put("landTitle", landTitle);
        meta.put("sellerId", sellerId);

        db.collection("chats").document(chatId).set(meta, SetOptions.merge());

        etMessage.setText("");
    }

    private void listenForMessages() {
        db.collection("chats").document(chatId).collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (value == null) return;
                    messageList.clear();
                    for (DocumentSnapshot doc : value.getDocuments()) {
                        messageList.add(doc.toObject(ChatMessage.class));
                    }
                    adapter.notifyDataSetChanged();
                    rvMessages.scrollToPosition(messageList.size() - 1);
                });
    }
}
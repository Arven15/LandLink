package com.example.landlink.activities;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.landlink.R;
import com.example.landlink.adapters.SellerChatAdapter;
import com.example.landlink.models.UniversalMessage;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

import java.util.ArrayList;
import java.util.List;

public class SellerChatActivity extends AppCompatActivity {

    private String chatId, currentUserId;
    private FirebaseFirestore db;
    private EditText etMessage;
    private List<UniversalMessage> messageList;
    private SellerChatAdapter adapter;

    // Header Views
    private TextView tvChatPartnerName;
    private ImageView ivChatPartnerProfile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        chatId = getIntent().getStringExtra("chatId");
        if (chatId == null || chatId.isEmpty()) {
            Toast.makeText(this, "Error: Chat ID not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        // --- FIXED: INITIALIZE HEADER VIEWS ---
        tvChatPartnerName = findViewById(R.id.tvChatSellerName); // This is the ID in activity_chat
        ivChatPartnerProfile = findViewById(R.id.chatSellerImage);

        etMessage = findViewById(R.id.etMessage);
        RecyclerView rvMessages = findViewById(R.id.rvMessages);

        messageList = new ArrayList<>();
        adapter = new SellerChatAdapter(messageList, currentUserId);
        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        rvMessages.setAdapter(adapter);

        findViewById(R.id.btnSend).setOnClickListener(v -> sendMessage());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // --- FIXED: LOAD THE BUYER'S ACTUAL NAME ---
        loadChatPartnerInfo();

        listenForMessages();
    }

    private void loadChatPartnerInfo() {
        // 1. Get the chat document to find who the participants are
        db.collection("chats").document(chatId).get().addOnSuccessListener(chatDoc -> {
            if (chatDoc.exists()) {
                List<String> participants = (List<String>) chatDoc.get("participants");
                if (participants != null) {
                    // Identify which participant is NOT the current seller
                    String partnerId = "";
                    for (String uid : participants) {
                        if (!uid.equals(currentUserId)) {
                            partnerId = uid;
                            break;
                        }
                    }

                    // 2. Fetch that person's full_name from the 'users' collection
                    if (!partnerId.isEmpty()) {
                        db.collection("users").document(partnerId).get().addOnSuccessListener(userDoc -> {
                            if (userDoc.exists()) {
                                String fullName = userDoc.getString("full_name");
                                String profileUrl = userDoc.getString("profileImageUrl");

                                // Set the Buyer's name in the header
                                if (fullName != null) {
                                    tvChatPartnerName.setText(fullName);
                                }

                                // Set the Buyer's profile image
                                if (profileUrl != null && !profileUrl.isEmpty()) {
                                    Glide.with(this).load(profileUrl).circleCrop().into(ivChatPartnerProfile);
                                }
                            }
                        });
                    }
                }
            }
        });
    }

    private void sendMessage() {
        String text = etMessage.getText().toString().trim();
        if (text.isEmpty()) return;

        long time = System.currentTimeMillis();
        UniversalMessage msg = new UniversalMessage(currentUserId, text, "Seller", time);

        db.collection("chats").document(chatId).collection("messages").add(msg);

        db.collection("chats").document(chatId).update(
                "lastMessage", text,
                "timestamp", time
        );
        etMessage.setText("");
    }

    private void listenForMessages() {
        db.collection("chats").document(chatId).collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (value == null) return;
                    messageList.clear();
                    for (DocumentSnapshot doc : value.getDocuments()) {
                        messageList.add(doc.toObject(UniversalMessage.class));
                    }
                    adapter.notifyDataSetChanged();

                    // Scroll to bottom
                    if (!messageList.isEmpty()) {
                        RecyclerView rvMessages = findViewById(R.id.rvMessages);
                        rvMessages.scrollToPosition(messageList.size() - 1);
                    }
                });
    }
}
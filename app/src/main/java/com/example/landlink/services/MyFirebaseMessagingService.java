package com.example.landlink.services;

import android.util.Log;
import com.example.landlink.utils.NotificationHelper;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        String title = "System Alert";
        String message = "You have a new update.";

        // 1. Handle "Notification" payload (Sent from Firebase Console)
        if (remoteMessage.getNotification() != null) {
            title = remoteMessage.getNotification().getTitle();
            message = remoteMessage.getNotification().getBody();
            Log.d("FCM_RECEIVE", "Notification Payload: " + title);
        }

        // 2. Handle "Data" payload (Sent from Admin Triggers/API)
        // We check for both "title" and "notif_title" to be safe
        if (remoteMessage.getData().size() > 0) {
            Map<String, String> data = remoteMessage.getData();

            if (data.containsKey("notif_title")) title = data.get("notif_title");
            else if (data.containsKey("title")) title = data.get("title");

            if (data.containsKey("notif_message")) message = data.get("notif_message");
            else if (data.containsKey("message")) message = data.get("message");

            Log.d("FCM_RECEIVE", "Data Payload: " + title);
        }

        // 3. Pass to your Helper to show the banner and link to NotificationDisplayActivity
        NotificationHelper.showNotification(getApplicationContext(), title, message);
    }

    @Override
    public void onNewToken(String token) {
        super.onNewToken(token);
        Log.d("FCM", "New Token: " + token);
    }
}
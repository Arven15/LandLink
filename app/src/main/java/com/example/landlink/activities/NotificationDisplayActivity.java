package com.example.landlink.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log; // Added for debugging
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.landlink.R;

public class NotificationDisplayActivity extends AppCompatActivity {

    private TextView tvTitle, tvMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_display);

        tvTitle = findViewById(R.id.tvNotifTitle);
        tvMessage = findViewById(R.id.tvNotifMessage);
        Button btnClose = findViewById(R.id.btnNotifClose);

        // Debug log to check if onCreate is called
        Log.d("NotifDisplay", "onCreate called");

        displayIntentData(getIntent());

        btnClose.setOnClickListener(v -> finish());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        Log.d("NotifDisplay", "onNewIntent called");
        displayIntentData(intent);
    }

    private void displayIntentData(Intent intent) {
        if (intent != null) {
            String title = intent.getStringExtra("notif_title");
            String message = intent.getStringExtra("notif_message");

            // LOGGING THE RECEIVED DATA
            Log.d("NotifDisplay", "Received Title: " + title);
            Log.d("NotifDisplay", "Received Message: " + message);

            tvTitle.setText(title != null ? title : "System Alert");
            tvMessage.setText(message != null ? message : "You have a new update.");
        } else {
            Log.e("NotifDisplay", "Intent was null!");
        }
    }
}
package com.example.landlink.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import androidx.appcompat.app.AppCompatActivity;
import com.example.landlink.R;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // 3000 milliseconds = 3 seconds
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                // After 3 seconds, start the Register/Login Activity
// Inside your run() method in SplashActivity
                Intent intent = new Intent(SplashActivity.this, OnboardingActivity.class);
                startActivity(intent);
                finish();
            }
        }, 3000);
    }
}
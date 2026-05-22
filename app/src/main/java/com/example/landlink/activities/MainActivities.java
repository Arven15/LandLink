package com.example.landlink.activities;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.landlink.R;

public class MainActivities extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }
    public void goToAddLand(android.view.View view) {
        startActivity(new Intent(this, SellerAddLandActivity.class));
    }
}

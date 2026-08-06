package com.fatima.surakshanet01;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;

public class ModeSelectionActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mode_selection);

        LinearLayout cardOffline = findViewById(R.id.cardOffline);
        LinearLayout cardOnline  = findViewById(R.id.cardOnline);

        cardOffline.setOnClickListener(v -> {
            startActivity(new Intent(this, OfflineDashboardActivity.class));
        });

        cardOnline.setOnClickListener(v -> {
            startActivity(new Intent(this, OnlineDashboardActivity.class));
        });
    }
}

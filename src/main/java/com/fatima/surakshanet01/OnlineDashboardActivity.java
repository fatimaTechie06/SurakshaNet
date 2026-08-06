package com.fatima.surakshanet01;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class OnlineDashboardActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_online_dashboard);


        LinearLayout cardScamDetector = findViewById(R.id.cardScamDetector);
        cardScamDetector.setOnClickListener(v ->
                startActivity(new Intent(this, ScamDetectorActivity.class)));
    }
}

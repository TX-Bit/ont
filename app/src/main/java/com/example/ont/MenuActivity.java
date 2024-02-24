package com.example.ont;

import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class MenuActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        // Etsi TextView resursseista
        TextView titleTextView = findViewById(R.id.title);

        // Tarkista, onko extra-tietoa "deviceName" välitetty intentistä

        if (getIntent().hasExtra("deviceName")) {
            // Jos extra-tieto on välitetty, aseta se TextView-näkymään

            String deviceName = getIntent().getStringExtra("deviceName");
            titleTextView.setText(deviceName);
        }
    }
}

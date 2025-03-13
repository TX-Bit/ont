package com.example.ont;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class MenuActivity extends AppCompatActivity {

    Button startButton;
    Button exitButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        // Alustetaan nappit
        startButton = findViewById(R.id.startButton);
        exitButton = findViewById(R.id.exitButton);

        // Avaa MainActivity
        startButton.setOnClickListener(view -> {
            Intent intent = new Intent(MenuActivity.this, MainActivity.class);
            startActivity(intent);
        });

        // Sulje sovellus
        exitButton.setOnClickListener(view -> {
            finish();
        });
    }
}
